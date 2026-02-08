package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class ScheduleResponse {

    private Long studentId;
    private String studentName;
    private int totalCredits;
    private List<ScheduleItem> courses;

    @Getter
    @Builder
    @AllArgsConstructor
    public static class ScheduleItem {
        private Long enrollmentId;
        private Long courseId;
        private String courseName;
        private String professorName;
        private int credits;
        private List<String> schedule;
    }
}
