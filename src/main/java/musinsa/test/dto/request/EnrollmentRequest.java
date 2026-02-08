package musinsa.test.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "EnrollmentRequest", description = "수강 신청 요청")
public class EnrollmentRequest {

    @NotNull(message = "학생 ID는 필수입니다.")
    @Schema(description = "학생 ID", example = "1")
    private Long studentId;

    @NotNull(message = "강좌 ID는 필수입니다.")
    @Schema(description = "강의 ID", example = "100")
    private Long courseId;
}
