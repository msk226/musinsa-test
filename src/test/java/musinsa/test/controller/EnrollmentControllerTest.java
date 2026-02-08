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
import org.junit.jupiter.api.AfterEach;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnrollmentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;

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

    @AfterEach
    void tearDown() {
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        studentRepository.deleteAll();
        professorRepository.deleteAll();
        departmentRepository.deleteAll();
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
    @DisplayName("POST /api/enrollments 동시 요청 → 중복 신청은 409 1회만 성공")
    void enroll_concurrentDuplicate_returns409() throws Exception {
        EnrollmentRequest request = new EnrollmentRequest(student.getId(), course.getId());
        String body = objectMapper.writeValueAsString(request);

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        Queue<Integer> statuses = new ConcurrentLinkedQueue<>();

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    int status = mockMvc.perform(post("/api/enrollments")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                            .andReturn().getResponse().getStatus();
                    statuses.add(status);
                } catch (Exception e) {
                    statuses.add(500);
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        org.assertj.core.api.Assertions.assertThat(statuses).hasSize(threadCount);

        long created = statuses.stream().filter(s -> s == 201).count();
        long conflicts = statuses.stream().filter(s -> s == 409).count();
        long serverErrors = statuses.stream().filter(s -> s >= 500).count();

        org.assertj.core.api.Assertions.assertThat(created).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(conflicts).isEqualTo(threadCount - 1);
        org.assertj.core.api.Assertions.assertThat(serverErrors).isZero();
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
