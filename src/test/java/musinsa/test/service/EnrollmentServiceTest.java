package musinsa.test.service;

import musinsa.test.domain.*;
import musinsa.test.domain.DayOfWeek;
import musinsa.test.dto.request.EnrollmentRequest;
import musinsa.test.dto.response.EnrollmentResponse;
import musinsa.test.dto.response.ScheduleResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EnrollmentServiceTest {

    @Autowired private EnrollmentService enrollmentService;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;

    private Department department;
    private Professor professor;
    private Student student;

    @BeforeEach
    void setUp() {
        department = departmentRepository.save(new Department("컴퓨터공학과"));
        professor = professorRepository.save(new Professor("김교수", department));
        student = studentRepository.save(new Student("이학생", "2024010001", department));
    }

    private Course createCourse(String name, int credits, int capacity, DayOfWeek day, int startPeriod) {
        Course course = new Course(name, credits, capacity, department, professor);
        for (int i = 0; i < credits; i++) {
            course.addSchedule(day, startPeriod + i);
        }
        return courseRepository.save(course);
    }

    @Nested
    @DisplayName("수강신청")
    class Enroll {

        @Test
        @DisplayName("정상 수강신청 성공")
        void success() {
            Course course = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);

            EnrollmentResponse response = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId()));

            assertThat(response.getStudentId()).isEqualTo(student.getId());
            assertThat(response.getCourseId()).isEqualTo(course.getId());
            assertThat(response.getCourseName()).isEqualTo("자료구조");
            assertThat(response.getCredits()).isEqualTo(3);

            // enrolled 수 증가 확인
            Course updated = courseRepository.findById(course.getId()).orElseThrow();
            assertThat(updated.getEnrolled()).isEqualTo(1);
        }

        @Test
        @DisplayName("존재하지 않는 학생으로 신청 시 실패")
        void fail_studentNotFound() {
            Course course = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);

            assertThatThrownBy(() -> enrollmentService.enroll(
                    new EnrollmentRequest(9999L, course.getId())))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.STUDENT_NOT_FOUND));
        }

        @Test
        @DisplayName("존재하지 않는 강좌로 신청 시 실패")
        void fail_courseNotFound() {
            assertThatThrownBy(() -> enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), 9999L)))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.COURSE_NOT_FOUND));
        }

        @Test
        @DisplayName("정원 초과 시 실패")
        void fail_courseFull() {
            Course course = createCourse("자료구조", 3, 1, DayOfWeek.MON, 1);

            // 다른 학생이 먼저 신청
            Student other = studentRepository.save(new Student("박학생", "2024010002", department));
            enrollmentService.enroll(new EnrollmentRequest(other.getId(), course.getId()));

            assertThatThrownBy(() -> enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId())))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.COURSE_FULL));
        }

        @Test
        @DisplayName("중복 신청 시 실패")
        void fail_duplicate() {
            Course course = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), course.getId()));

            assertThatThrownBy(() -> enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId())))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.DUPLICATE_ENROLLMENT));
        }

        @Test
        @DisplayName("18학점 초과 시 실패")
        void fail_creditLimit() {
            // 3학점 × 6 = 18학점 채우기
            for (int i = 0; i < 6; i++) {
                Course c = createCourse("과목" + i, 3, 30, DayOfWeek.values()[i % 5], (i / 5) * 3 + 1);
                enrollmentService.enroll(new EnrollmentRequest(student.getId(), c.getId()));
            }

            // 1학점 추가 시도 → 19학점 → 실패
            Course extra = createCourse("추가과목", 1, 30, DayOfWeek.FRI, 9);

            assertThatThrownBy(() -> enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), extra.getId())))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.CREDIT_LIMIT_EXCEEDED));
        }

        @Test
        @DisplayName("정확히 18학점까지는 신청 가능")
        void success_exactlyMaxCredits() {
            // 3학점 × 5 = 15학점
            for (int i = 0; i < 5; i++) {
                Course c = createCourse("과목" + i, 3, 30, DayOfWeek.values()[i], 1);
                enrollmentService.enroll(new EnrollmentRequest(student.getId(), c.getId()));
            }

            // 3학점 추가 → 정확히 18학점 → 성공
            Course last = createCourse("마지막과목", 3, 30, DayOfWeek.MON, 7);
            EnrollmentResponse response = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), last.getId()));

            assertThat(response).isNotNull();
        }

        @Test
        @DisplayName("시간 충돌 시 실패")
        void fail_scheduleConflict() {
            Course course1 = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), course1.getId()));

            // 월요일 2교시 겹침
            Course course2 = createCourse("알고리즘", 3, 30, DayOfWeek.MON, 2);

            assertThatThrownBy(() -> enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course2.getId())))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.SCHEDULE_CONFLICT));
        }

        @Test
        @DisplayName("같은 요일 다른 시간대는 신청 가능")
        void success_sameDayDifferentTime() {
            Course course1 = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1); // 월 1-3교시
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), course1.getId()));

            Course course2 = createCourse("알고리즘", 3, 30, DayOfWeek.MON, 4); // 월 4-6교시
            EnrollmentResponse response = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course2.getId()));

            assertThat(response).isNotNull();
        }

        @Test
        @DisplayName("다른 요일 같은 시간대는 신청 가능")
        void success_differentDaySameTime() {
            Course course1 = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), course1.getId()));

            Course course2 = createCourse("알고리즘", 3, 30, DayOfWeek.TUE, 1);
            EnrollmentResponse response = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course2.getId()));

            assertThat(response).isNotNull();
        }
    }

    @Nested
    @DisplayName("수강취소")
    class Cancel {

        @Test
        @DisplayName("정상 수강취소 성공")
        void success() {
            Course course = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            EnrollmentResponse enrolled = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId()));

            enrollmentService.cancel(enrolled.getId(), student.getId());

            // enrolled 수 감소 확인
            Course updated = courseRepository.findById(course.getId()).orElseThrow();
            assertThat(updated.getEnrolled()).isEqualTo(0);

            // enrollment 삭제 확인
            assertThat(enrollmentRepository.findById(enrolled.getId())).isEmpty();
        }

        @Test
        @DisplayName("존재하지 않는 수강 내역 취소 시 실패")
        void fail_notFound() {
            assertThatThrownBy(() -> enrollmentService.cancel(9999L, student.getId()))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.ENROLLMENT_NOT_FOUND));
        }

        @Test
        @DisplayName("다른 학생의 수강 내역 취소 시 실패")
        void fail_otherStudentEnrollment() {
            Course course = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            EnrollmentResponse enrolled = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId()));

            Student other = studentRepository.save(new Student("박학생", "2024010002", department));

            assertThatThrownBy(() -> enrollmentService.cancel(enrolled.getId(), other.getId()))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.ENROLLMENT_NOT_FOUND));
        }

        @Test
        @DisplayName("취소 후 재신청 가능")
        void success_reEnrollAfterCancel() {
            Course course = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            EnrollmentResponse enrolled = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId()));

            enrollmentService.cancel(enrolled.getId(), student.getId());

            // 재신청
            EnrollmentResponse reEnrolled = enrollmentService.enroll(
                    new EnrollmentRequest(student.getId(), course.getId()));

            assertThat(reEnrolled).isNotNull();
            assertThat(reEnrolled.getCourseId()).isEqualTo(course.getId());
        }
    }

    @Nested
    @DisplayName("시간표 조회")
    class Schedule {

        @Test
        @DisplayName("수강 내역이 없는 학생 시간표 조회")
        void emptySchedule() {
            ScheduleResponse response = enrollmentService.getSchedule(student.getId());

            assertThat(response.getStudentId()).isEqualTo(student.getId());
            assertThat(response.getTotalCredits()).isEqualTo(0);
            assertThat(response.getCourses()).isEmpty();
        }

        @Test
        @DisplayName("수강 내역이 있는 학생 시간표 조회")
        void withCourses() {
            Course course1 = createCourse("자료구조", 3, 30, DayOfWeek.MON, 1);
            Course course2 = createCourse("알고리즘", 3, 30, DayOfWeek.TUE, 1);
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), course1.getId()));
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), course2.getId()));

            ScheduleResponse response = enrollmentService.getSchedule(student.getId());

            assertThat(response.getTotalCredits()).isEqualTo(6);
            assertThat(response.getCourses()).hasSize(2);
        }

        @Test
        @DisplayName("존재하지 않는 학생 시간표 조회 시 실패")
        void fail_studentNotFound() {
            assertThatThrownBy(() -> enrollmentService.getSchedule(9999L))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                            .isEqualTo(ErrorCode.STUDENT_NOT_FOUND));
        }
    }
}
