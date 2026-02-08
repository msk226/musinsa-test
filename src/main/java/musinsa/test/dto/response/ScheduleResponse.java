package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
@Schema(name = "ScheduleResponse", description = "학생 시간표 응답")
public class ScheduleResponse {

    @Schema(description = "학생 ID", example = "1")
    private Long studentId;
    @Schema(description = "학생 이름", example = "이학생")
    private String studentName;
    @Schema(description = "총 신청 학점", example = "12")
    private int totalCredits;
    @Schema(description = "수강 강좌 목록")
    private List<ScheduleItem> courses;

    @Getter
    @Builder
    @AllArgsConstructor
    @Schema(name = "ScheduleItem", description = "시간표 항목")
    public static class ScheduleItem {
        @Schema(description = "수강신청 ID", example = "50")
        private Long enrollmentId;
        @Schema(description = "강의 ID", example = "100")
        private Long courseId;
        @Schema(description = "강의명", example = "자료구조")
        private String courseName;
        @Schema(description = "담당 교수명", example = "김교수")
        private String professorName;
        @Schema(description = "학점", example = "3")
        private int credits;
        @Schema(description = "강의 시간표", example = "[\"월 09:00-10:50\",\"수 13:00-14:50\"]")
        private List<String> schedule;
    }
}
