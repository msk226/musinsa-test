package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Student;
import io.swagger.v3.oas.annotations.media.Schema;

@Getter
@Builder
@AllArgsConstructor
@Schema(name = "StudentResponse", description = "학생 응답")
public class StudentResponse {

    @Schema(description = "학생 ID", example = "1")
    private Long id;
    @Schema(description = "학생명", example = "이학생")
    private String name;
    @Schema(description = "학번", example = "2024010001")
    private String studentNumber;
    @Schema(description = "학과명", example = "컴퓨터공학과")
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
