package musinsa.test.service;

import lombok.RequiredArgsConstructor;
import musinsa.test.domain.*;
import musinsa.test.dto.request.EnrollmentRequest;
import musinsa.test.dto.response.EnrollmentResponse;
import musinsa.test.dto.response.ScheduleResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        Student student = loadStudentWithLock(request.getStudentId());
        Course course = loadCourseWithLock(request.getCourseId());

        ensureNotFull(course);
        ensureNotDuplicate(student, course);
        ensureCreditLimit(student, course);
        ensureNoScheduleConflict(student, course);

        Enrollment enrollment = createEnrollment(student, course);
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void cancel(Long enrollmentId, Long studentId) {
        Enrollment enrollment = loadEnrollmentWithLock(enrollmentId, studentId);
        Course course = loadCourseWithLock(enrollment.getCourse().getId());

        course.decrementEnrolled();
        enrollmentRepository.delete(enrollment);
    }

    @Transactional(readOnly = true)
    public ScheduleResponse getSchedule(Long studentId) {
        Student student = loadStudent(studentId);
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdWithCourse(studentId);

        return buildScheduleResponse(student, enrollments);
    }

    /**
     * 학생의 최대 수강 가능 학점을 반환한다.
     * 현재는 모든 학생에게 동일한 상한(18학점)을 적용한다.
     * 향후 학생 상태(졸업예정, 성적우수 등)에 따라 분기가 필요할 때 이 메서드만 수정하면 된다.
     */
    private int getMaxCredits(Student student) {
        return DEFAULT_MAX_CREDITS;
    }

    private Student loadStudent(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));
    }

    private Student loadStudentWithLock(Long studentId) {
        // 동일 학생의 동시 요청 직렬화
        return studentRepository.findByIdWithLock(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));
    }

    private Course loadCourseWithLock(Long courseId) {
        // 정원 초과 방지를 위한 락 (락 순서: Student → Course)
        return courseRepository.findByIdWithLock(courseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COURSE_NOT_FOUND));
    }

    private Enrollment loadEnrollmentWithLock(Long enrollmentId, Long studentId) {
        // 동일 취소 요청 직렬화
        return enrollmentRepository.findByIdAndStudentIdWithLock(enrollmentId, studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ENROLLMENT_NOT_FOUND));
    }

    private void ensureNotFull(Course course) {
        if (course.isFull()) {
            throw new BusinessException(ErrorCode.COURSE_FULL);
        }
    }

    private void ensureNotDuplicate(Student student, Course course) {
        if (enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENROLLMENT);
        }
    }

    private void ensureCreditLimit(Student student, Course course) {
        int maxCredits = getMaxCredits(student);
        int currentCredits = enrollmentRepository.sumCreditsByStudentId(student.getId());
        if (currentCredits + course.getCredits() > maxCredits) {
            throw new BusinessException(ErrorCode.CREDIT_LIMIT_EXCEEDED,
                    String.format("현재 %d학점 수강 중이며, %d학점 강좌 신청 시 최대 %d학점을 초과합니다.",
                            currentCredits, course.getCredits(), maxCredits));
        }
    }

    private void ensureNoScheduleConflict(Student student, Course newCourse) {
        List<Enrollment> existingEnrollments = enrollmentRepository.findByStudentIdWithCourse(student.getId());
        List<Long> enrolledCourseIds = existingEnrollments.stream()
                .map(e -> e.getCourse().getId())
                .toList();

        if (enrolledCourseIds.isEmpty()) {
            return;
        }

        List<CourseSchedule> existingSchedules = courseScheduleRepository.findByCourseIdIn(enrolledCourseIds);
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

    private Enrollment createEnrollment(Student student, Course course) {
        course.incrementEnrolled();
        Enrollment enrollment = new Enrollment(student, course);
        try {
            return enrollmentRepository.save(enrollment);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENROLLMENT);
        }
    }

    private ScheduleResponse buildScheduleResponse(Student student, List<Enrollment> enrollments) {
        int totalCredits = enrollments.stream()
                .mapToInt(e -> e.getCourse().getCredits())
                .sum();

        List<ScheduleResponse.ScheduleItem> items = enrollments.stream()
                .map(e -> toScheduleItem(e.getCourse(), e.getId()))
                .toList();

        return ScheduleResponse.builder()
                .studentId(student.getId())
                .studentName(student.getName())
                .totalCredits(totalCredits)
                .courses(items)
                .build();
    }

    private ScheduleResponse.ScheduleItem toScheduleItem(Course course, Long enrollmentId) {
        List<String> scheduleStrings = CourseSchedule.toScheduleStrings(course.getSchedules());
        return ScheduleResponse.ScheduleItem.builder()
                .enrollmentId(enrollmentId)
                .courseId(course.getId())
                .courseName(course.getName())
                .professorName(course.getProfessor().getName())
                .credits(course.getCredits())
                .schedule(scheduleStrings)
                .build();
    }
}
