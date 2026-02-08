package musinsa.test.controller;

import musinsa.test.domain.*;
import musinsa.test.domain.DayOfWeek;
import musinsa.test.repository.CourseRepository;
import musinsa.test.repository.DepartmentRepository;
import musinsa.test.repository.ProfessorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CourseControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private CourseRepository courseRepository;

    private Department dept;

    @BeforeEach
    void setUp() {
        dept = departmentRepository.save(new Department("컴퓨터공학과"));
        Professor prof = professorRepository.save(new Professor("김교수", dept));
        Course c = new Course("자료구조", 3, 30, dept, prof);
        c.addSchedule(DayOfWeek.MON, 1);
        courseRepository.save(c);
    }

    @Test
    @DisplayName("GET /api/courses → 전체 목록")
    void getCourses() throws Exception {
        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("자료구조"))
                .andExpect(jsonPath("$.content[0].credits").value(3))
                .andExpect(jsonPath("$.content[0].capacity").value(30))
                .andExpect(jsonPath("$.content[0].enrolled").value(0))
                .andExpect(jsonPath("$.content[0].schedule").isArray());
    }

    @Test
    @DisplayName("GET /api/courses → 다중 시간표 슬롯이어도 totalElements는 강좌 수")
    void getCourses_totalElementsCountsCoursesNotScheduleSlots() throws Exception {
        Long courseId = courseRepository.findAll().getFirst().getId();
        Course course = courseRepository.findById(courseId).orElseThrow();
        course.addSchedule(DayOfWeek.MON, 2);
        course.addSchedule(DayOfWeek.MON, 3);

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /api/courses?departmentId= → 학과별 필터")
    void getCoursesByDepartment() throws Exception {
        mockMvc.perform(get("/api/courses").param("departmentId", dept.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].departmentName").value("컴퓨터공학과"));
    }

    @Test
    @DisplayName("GET /api/courses/{id} → 상세 조회")
    void getCourse() throws Exception {
        Long courseId = courseRepository.findAll().getFirst().getId();

        mockMvc.perform(get("/api/courses/" + courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("자료구조"));
    }

    @Test
    @DisplayName("GET /api/courses/{id} → 404")
    void getCourse_notFound() throws Exception {
        mockMvc.perform(get("/api/courses/9999"))
                .andExpect(status().isNotFound());
    }
}
