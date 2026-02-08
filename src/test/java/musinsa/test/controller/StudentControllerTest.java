package musinsa.test.controller;

import musinsa.test.domain.Department;
import musinsa.test.domain.Student;
import musinsa.test.repository.DepartmentRepository;
import musinsa.test.repository.StudentRepository;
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
class StudentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private StudentRepository studentRepository;

    private Student student;

    @BeforeEach
    void setUp() {
        Department dept = departmentRepository.save(new Department("컴퓨터공학과"));
        student = studentRepository.save(new Student("김민준", "2024010001", dept));
    }

    @Test
    @DisplayName("GET /api/students → 목록 조회")
    void getStudents() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].name").value("김민준"));
    }

    @Test
    @DisplayName("GET /api/students/{id} → 상세 조회")
    void getStudent() throws Exception {
        mockMvc.perform(get("/api/students/" + student.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("김민준"))
                .andExpect(jsonPath("$.studentNumber").value("2024010001"));
    }

    @Test
    @DisplayName("GET /api/students/{id}/schedule → 시간표 조회")
    void getSchedule() throws Exception {
        mockMvc.perform(get("/api/students/" + student.getId() + "/schedule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(student.getId()))
                .andExpect(jsonPath("$.totalCredits").value(0))
                .andExpect(jsonPath("$.courses").isArray());
    }

    @Test
    @DisplayName("GET /api/students/9999 → 404")
    void getStudent_notFound() throws Exception {
        mockMvc.perform(get("/api/students/9999"))
                .andExpect(status().isNotFound());
    }
}
