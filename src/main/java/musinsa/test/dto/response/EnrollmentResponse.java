package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Enrollment;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor
public class EnrollmentResponse {

    private Long id;
    private Long studentId;
    private Long courseId;
    private String courseName;
    private int credits;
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
