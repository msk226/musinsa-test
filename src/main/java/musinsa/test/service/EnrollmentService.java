package musinsa.test.service;

import lombok.RequiredArgsConstructor;
import musinsa.test.domain.*;
import musinsa.test.dto.request.EnrollmentRequest;
import musinsa.test.dto.response.EnrollmentResponse;
import musinsa.test.dto.response.ScheduleResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private static final int DEFAULT_MAX_CREDITS = 18;

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final CourseScheduleRepository courseScheduleRepository;

    @Transactional
    public EnrollmentResponse enroll(EnrollmentRequest request) {
        // 1. 학생을 비관적 락으로 조회 (동일 학생의 동시 요청 직렬화)
        Student student = studentRepository.findByIdWithLock(request.getStudentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));

        // 2. 강좌를 비관적 락으로 조회 (정원 초과 방지)
        // 락 획득 순서: 항상 Student → Course (데드락 방지)
        Course course = courseRepository.findByIdWithLock(request.getCourseId())
                .orElseThrow(() -> new BusinessException(ErrorCode.COURSE_NOT_FOUND));

        // 3. 정원 확인
        if (course.isFull()) {
            throw new BusinessException(ErrorCode.COURSE_FULL);
        }

        // 4. 중복 신청 확인
        if (enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENROLLMENT);
        }

        // 5. 학점 제한 확인
        int maxCredits = getMaxCredits(student);
        int currentCredits = enrollmentRepository.sumCreditsByStudentId(student.getId());
        if (currentCredits + course.getCredits() > maxCredits) {
            throw new BusinessException(ErrorCode.CREDIT_LIMIT_EXCEEDED,
                    String.format("현재 %d학점 수강 중이며, %d학점 강좌 신청 시 최대 %d학점을 초과합니다.",
                            currentCredits, course.getCredits(), maxCredits));
        }

        // 6. 시간 충돌 확인
        checkScheduleConflict(student.getId(), course);

        // 7. 수강 등록
        course.incrementEnrolled();
        Enrollment enrollment = new Enrollment(student, course);
        enrollmentRepository.save(enrollment);

        return EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void cancel(Long enrollmentId, Long studentId) {
        // Enrollment을 비관적 락으로 조회 (동일 취소 요청 직렬화)
        Enrollment enrollment = enrollmentRepository.findByIdAndStudentIdWithLock(enrollmentId, studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ENROLLMENT_NOT_FOUND));

        // 강좌를 비관적 락으로 조회하여 enrolled 감소
        Course course = courseRepository.findByIdWithLock(enrollment.getCourse().getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.COURSE_NOT_FOUND));

        course.decrementEnrolled();
        enrollmentRepository.delete(enrollment);
    }

    @Transactional(readOnly = true)
    public ScheduleResponse getSchedule(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));

        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdWithCourse(studentId);

        int totalCredits = enrollments.stream()
                .mapToInt(e -> e.getCourse().getCredits())
                .sum();

        List<ScheduleResponse.ScheduleItem> items = enrollments.stream()
                .map(e -> {
                    Course course = e.getCourse();
                    List<String> scheduleStrings = course.getSchedules().stream()
                            .collect(Collectors.groupingBy(CourseSchedule::getDayOfWeek))
                            .entrySet().stream()
                            .map(entry -> {
                                String day = entry.getKey().getKorean();
                                List<CourseSchedule> slots = entry.getValue();
                                slots.sort((a, b) -> Integer.compare(a.getPeriod(), b.getPeriod()));
                                int startPeriod = slots.getFirst().getPeriod();
                                int endPeriod = slots.getLast().getPeriod();
                                int startHour = 8 + startPeriod;
                                int endHour = 8 + endPeriod;
                                return String.format("%s %02d:00-%02d:50", day, startHour, endHour);
                            })
                            .sorted()
                            .toList();

                    return ScheduleResponse.ScheduleItem.builder()
                            .enrollmentId(e.getId())
                            .courseId(course.getId())
                            .courseName(course.getName())
                            .professorName(course.getProfessor().getName())
                            .credits(course.getCredits())
                            .schedule(scheduleStrings)
                            .build();
                })
                .toList();

        return ScheduleResponse.builder()
                .studentId(student.getId())
                .studentName(student.getName())
                .totalCredits(totalCredits)
                .courses(items)
                .build();
    }

    private void checkScheduleConflict(Long studentId, Course newCourse) {
        // 학생의 기존 수강 강좌 ID 목록
        List<Enrollment> existingEnrollments = enrollmentRepository.findByStudentIdWithCourse(studentId);
        List<Long> enrolledCourseIds = existingEnrollments.stream()
                .map(e -> e.getCourse().getId())
                .toList();

        if (enrolledCourseIds.isEmpty()) {
            return;
        }

        // 기존 수강 강좌들의 스케줄
        List<CourseSchedule> existingSchedules = courseScheduleRepository.findByCourseIdIn(enrolledCourseIds);

        // 신규 강좌 스케줄과 충돌 확인
        for (CourseSchedule newSlot : newCourse.getSchedules()) {
            for (CourseSchedule existingSlot : existingSchedules) {
                if (newSlot.conflictsWith(existingSlot)) {
                    throw new BusinessException(ErrorCode.SCHEDULE_CONFLICT,
                            String.format("'%s' 강좌와 %s %d교시가 충돌합니다.",
                                    existingSlot.getCourse().getName(),
                                    newSlot.getDayOfWeek().getKorean(),
                                    newSlot.getPeriod()));
                }
            }
        }
    }

    /**
     * 학생의 최대 수강 가능 학점을 반환한다.
     * 현재는 모든 학생에게 동일한 상한(18학점)을 적용한다.
     * 향후 학생 상태(졸업예정, 성적우수 등)에 따라 분기가 필요할 때 이 메서드만 수정하면 된다.
     */
    private int getMaxCredits(Student student) {
        return DEFAULT_MAX_CREDITS;
    }
}
