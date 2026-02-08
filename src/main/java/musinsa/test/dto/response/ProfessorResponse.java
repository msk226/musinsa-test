package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Professor;

@Getter
@Builder
@AllArgsConstructor
public class ProfessorResponse {

    private Long id;
    private String name;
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
