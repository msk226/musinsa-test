package musinsa.test.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import musinsa.test.domain.*;
import musinsa.test.domain.DayOfWeek;
import musinsa.test.dto.request.EnrollmentRequest;
import musinsa.test.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EnrollmentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private StudentRepository studentRepository;

    private Student student;
    private Course course;

    @BeforeEach
    void setUp() {
        Department dept = departmentRepository.save(new Department("컴퓨터공학과"));
        Professor prof = professorRepository.save(new Professor("김교수", dept));
        student = studentRepository.save(new Student("이학생", "2024010001", dept));
        course = new Course("자료구조", 3, 30, dept, prof);
        course.addSchedule(DayOfWeek.MON, 1);
        course.addSchedule(DayOfWeek.MON, 2);
        course.addSchedule(DayOfWeek.MON, 3);
        course = courseRepository.save(course);
    }

    @Test
    @DisplayName("POST /api/enrollments → 201 Created")
    void enroll_success() throws Exception {
        EnrollmentRequest request = new EnrollmentRequest(student.getId(), course.getId());

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(student.getId()))
                .andExpect(jsonPath("$.courseId").value(course.getId()))
                .andExpect(jsonPath("$.courseName").value("자료구조"));
    }

    @Test
    @DisplayName("POST /api/enrollments → 404 학생 없음")
    void enroll_studentNotFound() throws Exception {
        EnrollmentRequest request = new EnrollmentRequest(9999L, course.getId());

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("STUDENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("POST /api/enrollments → 400 유효성 검증 실패")
    void enroll_validationFail() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("DELETE /api/enrollments/{id} → 204 No Content")
    void cancel_success() throws Exception {
        // 먼저 수강신청
        EnrollmentRequest request = new EnrollmentRequest(student.getId(), course.getId());
        String response = mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getContentAsString();

        Long enrollmentId = objectMapper.readTree(response).get("id").asLong();

        // 수강취소
        mockMvc.perform(delete("/api/enrollments/" + enrollmentId)
                        .param("studentId", student.getId().toString()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/enrollments/{id} → 404 없는 수강내역")
    void cancel_notFound() throws Exception {
        mockMvc.perform(delete("/api/enrollments/9999")
                        .param("studentId", student.getId().toString()))
                .andExpect(status().isNotFound());
    }
}
