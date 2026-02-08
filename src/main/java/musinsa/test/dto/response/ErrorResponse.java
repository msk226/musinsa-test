package musinsa.test.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
@Schema(name = "ErrorResponse", description = "공통 에러 응답")
public class ErrorResponse {

    @Schema(description = "에러 코드", example = "STUDENT_NOT_FOUND")
    private String error;

    @Schema(description = "에러 메시지", example = "학생을 찾을 수 없습니다.")
    private String message;

    @Schema(description = "에러 발생 시각(ISO-8601)", example = "2026-02-08T12:34:56")
    private String timestamp;
}
