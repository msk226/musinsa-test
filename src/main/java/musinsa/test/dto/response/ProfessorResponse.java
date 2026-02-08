package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Professor;
import io.swagger.v3.oas.annotations.media.Schema;

@Getter
@Builder
@AllArgsConstructor
@Schema(name = "ProfessorResponse", description = "교수 응답")
public class ProfessorResponse {

    @Schema(description = "교수 ID", example = "10")
    private Long id;
    @Schema(description = "교수명", example = "김교수")
    private String name;
    @Schema(description = "학과명", example = "컴퓨터공학과")
    private String departmentName;

    public static Professor from(Professor professor) {
        return professor;
    }

    public static ProfessorResponse fromEntity(Professor professor) {
        return ProfessorResponse.builder()
                .id(professor.getId())
                .name(professor.getName())
                .departmentName(professor.getDepartment().getName())
                .build();
    }
}
