package musinsa.test.service;

import musinsa.test.domain.Department;
import musinsa.test.domain.Student;
import musinsa.test.dto.response.StudentResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.DepartmentRepository;
import musinsa.test.repository.StudentRepository;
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
class StudentServiceTest {

    @Autowired private StudentService studentService;
    @Autowired private StudentRepository studentRepository;
    @Autowired private DepartmentRepository departmentRepository;

    private Department department;

    @BeforeEach
    void setUp() {
        department = departmentRepository.save(new Department("컴퓨터공학과"));
    }

    @Test
    @DisplayName("학생 목록 조회")
    void getStudents() {
        studentRepository.save(new Student("김민준", "2024010001", department));
        studentRepository.save(new Student("이서윤", "2024010002", department));

        Page<StudentResponse> result = studentService.getStudents(PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("학생 상세 조회")
    void getStudent() {
        Student student = studentRepository.save(new Student("김민준", "2024010001", department));

        StudentResponse result = studentService.getStudent(student.getId());

        assertThat(result.getName()).isEqualTo("김민준");
        assertThat(result.getStudentNumber()).isEqualTo("2024010001");
        assertThat(result.getDepartmentName()).isEqualTo("컴퓨터공학과");
    }

    @Test
    @DisplayName("존재하지 않는 학생 조회 시 실패")
    void getStudent_notFound() {
        assertThatThrownBy(() -> studentService.getStudent(9999L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.STUDENT_NOT_FOUND));
    }

    @Test
    @DisplayName("페이징 동작 확인")
    void getStudents_paging() {
        for (int i = 0; i < 25; i++) {
            studentRepository.save(new Student("학생" + i, "202401" + String.format("%04d", i), department));
        }

        Page<StudentResponse> page1 = studentService.getStudents(PageRequest.of(0, 10));
        Page<StudentResponse> page2 = studentService.getStudents(PageRequest.of(1, 10));
        Page<StudentResponse> page3 = studentService.getStudents(PageRequest.of(2, 10));

        assertThat(page1.getContent()).hasSize(10);
        assertThat(page2.getContent()).hasSize(10);
        assertThat(page3.getContent()).hasSize(5);
        assertThat(page1.getTotalPages()).isEqualTo(3);
    }
}
