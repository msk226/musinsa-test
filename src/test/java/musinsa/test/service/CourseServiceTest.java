package musinsa.test.service;

import musinsa.test.domain.*;
import musinsa.test.domain.DayOfWeek;
import musinsa.test.dto.response.CourseResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.CourseRepository;
import musinsa.test.repository.DepartmentRepository;
import musinsa.test.repository.ProfessorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CourseServiceTest {

    @Autowired private CourseService courseService;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private CourseRepository courseRepository;

    private Department dept1;
    private Department dept2;
    private Professor professor;

    @BeforeEach
    void setUp() {
        dept1 = departmentRepository.save(new Department("컴퓨터공학과"));
        dept2 = departmentRepository.save(new Department("경영학과"));
        professor = professorRepository.save(new Professor("김교수", dept1));
    }

    @Test
    @DisplayName("전체 강좌 목록 조회")
    void getCourses() {
        Course c1 = new Course("자료구조", 3, 30, dept1, professor);
        c1.addSchedule(DayOfWeek.MON, 1);
        Course c2 = new Course("알고리즘", 3, 30, dept1, professor);
        c2.addSchedule(DayOfWeek.TUE, 1);
        courseRepository.save(c1);
        courseRepository.save(c2);

        Page<CourseResponse> result = courseService.getCourses(PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("여러 시간표 슬롯을 가진 강좌도 totalElements는 강좌 수 기준으로 계산")
    void getCourses_totalElementsCountsCoursesNotScheduleSlots() {
        Course c1 = new Course("자료구조", 3, 30, dept1, professor);
        c1.addSchedule(DayOfWeek.MON, 1);
        c1.addSchedule(DayOfWeek.MON, 2);
        c1.addSchedule(DayOfWeek.MON, 3);

        Course c2 = new Course("알고리즘", 3, 30, dept1, professor);
        c2.addSchedule(DayOfWeek.TUE, 1);
        c2.addSchedule(DayOfWeek.TUE, 2);
        c2.addSchedule(DayOfWeek.TUE, 3);

        courseRepository.save(c1);
        courseRepository.save(c2);

        Page<CourseResponse> result = courseService.getCourses(PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("학과별 강좌 목록 조회")
    void getCoursesByDepartment() {
        Professor prof2 = professorRepository.save(new Professor("이교수", dept2));

        Course c1 = new Course("자료구조", 3, 30, dept1, professor);
        c1.addSchedule(DayOfWeek.MON, 1);
        Course c2 = new Course("마케팅원론", 3, 30, dept2, prof2);
        c2.addSchedule(DayOfWeek.TUE, 1);
        courseRepository.save(c1);
        courseRepository.save(c2);

        Page<CourseResponse> result = courseService.getCoursesByDepartment(dept1.getId(), PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().getFirst().getDepartmentName()).isEqualTo("컴퓨터공학과");
    }

    @Test
    @DisplayName("강좌 상세 조회")
    void getCourse() {
        Course c = new Course("자료구조", 3, 30, dept1, professor);
        c.addSchedule(DayOfWeek.MON, 1);
        c.addSchedule(DayOfWeek.MON, 2);
        c.addSchedule(DayOfWeek.MON, 3);
        c = courseRepository.save(c);

        CourseResponse result = courseService.getCourse(c.getId());

        assertThat(result.getName()).isEqualTo("자료구조");
        assertThat(result.getCredits()).isEqualTo(3);
        assertThat(result.getCapacity()).isEqualTo(30);
        assertThat(result.getProfessorName()).isEqualTo("김교수");
        assertThat(result.getSchedule()).isNotEmpty();
    }

    @Test
    @DisplayName("존재하지 않는 강좌 조회 시 실패")
    void getCourse_notFound() {
        assertThatThrownBy(() -> courseService.getCourse(9999L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.COURSE_NOT_FOUND));
    }

    @Test
    @DisplayName("강좌 응답에 필수 필드 포함 확인")
    void courseResponse_containsRequiredFields() {
        Course c = new Course("자료구조", 3, 30, dept1, professor);
        c.addSchedule(DayOfWeek.MON, 1);
        c = courseRepository.save(c);

        CourseResponse result = courseService.getCourse(c.getId());

        assertThat(result.getId()).isNotNull();
        assertThat(result.getName()).isNotBlank();
        assertThat(result.getCredits()).isGreaterThan(0);
        assertThat(result.getCapacity()).isGreaterThan(0);
        assertThat(result.getEnrolled()).isGreaterThanOrEqualTo(0);
        assertThat(result.getSchedule()).isNotEmpty();
    }
}
