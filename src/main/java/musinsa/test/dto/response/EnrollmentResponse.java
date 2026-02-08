package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Enrollment;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor
@Schema(name = "EnrollmentResponse", description = "수강 신청 응답")
public class EnrollmentResponse {

    @Schema(description = "수강신청 ID", example = "50")
    private Long id;
    @Schema(description = "학생 ID", example = "1")
    private Long studentId;
    @Schema(description = "강의 ID", example = "100")
    private Long courseId;
    @Schema(description = "강의명", example = "자료구조")
    private String courseName;
    @Schema(description = "학점", example = "3")
    private int credits;
    @Schema(description = "수강 신청 시각(ISO-8601)", example = "2026-02-08T12:34:56")
    private LocalDateTime enrolledAt;

    public static EnrollmentResponse from(Enrollment enrollment) {
        return EnrollmentResponse.builder()
                .id(enrollment.getId())
                .studentId(enrollment.getStudent().getId())
                .courseId(enrollment.getCourse().getId())
                .courseName(enrollment.getCourse().getName())
                .credits(enrollment.getCourse().getCredits())
                .enrolledAt(enrollment.getEnrolledAt())
                .build();
    }
}
