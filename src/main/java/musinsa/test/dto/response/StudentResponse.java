package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Student;

@Getter
@Builder
@AllArgsConstructor
public class StudentResponse {

    private Long id;
    private String name;
    private String studentNumber;
    private String departmentName;

    public static StudentResponse from(Student student) {
        return StudentResponse.builder()
                .id(student.getId())
                .name(student.getName())
                .studentNumber(student.getStudentNumber())
                .departmentName(student.getDepartment().getName())
                .build();
    }
}
