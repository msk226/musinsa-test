package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Course;
import musinsa.test.domain.CourseSchedule;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
@Schema(name = "CourseResponse", description = "강의 응답")
public class CourseResponse {

    @Schema(description = "강의 ID", example = "100")
    private Long id;
    @Schema(description = "강의명", example = "자료구조")
    private String name;
    @Schema(description = "학점", example = "3")
    private int credits;
    @Schema(description = "정원", example = "30")
    private int capacity;
    @Schema(description = "현재 수강 인원", example = "12")
    private int enrolled;
    @Schema(description = "담당 교수명", example = "김교수")
    private String professorName;
    @Schema(description = "학과명", example = "컴퓨터공학과")
    private String departmentName;
    @Schema(description = "강의 시간표", example = "[\"월 09:00-10:50\",\"수 13:00-14:50\"]")
    private List<String> schedule;

    public static CourseResponse from(Course course) {
        List<String> scheduleStrings = CourseSchedule.toScheduleStrings(course.getSchedules());

        return CourseResponse.builder()
                .id(course.getId())
                .name(course.getName())
                .credits(course.getCredits())
                .capacity(course.getCapacity())
                .enrolled(course.getEnrolled())
                .professorName(course.getProfessor().getName())
                .departmentName(course.getDepartment().getName())
                .schedule(scheduleStrings)
                .build();
    }
}
