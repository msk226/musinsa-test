package musinsa.test.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import musinsa.test.domain.Course;
import musinsa.test.domain.CourseSchedule;

import java.util.List;
import java.util.stream.Collectors;

@Getter
@Builder
@AllArgsConstructor
public class CourseResponse {

    private Long id;
    private String name;
    private int credits;
    private int capacity;
    private int enrolled;
    private String professorName;
    private String departmentName;
    private List<String> schedule;

    public static CourseResponse from(Course course) {
        List<String> scheduleStrings = course.getSchedules().stream()
                .collect(Collectors.groupingBy(CourseSchedule::getDayOfWeek))
                .entrySet().stream()
                .map(entry -> {
                    String day = entry.getKey().getKorean();
                    List<CourseSchedule> slots = entry.getValue();
                    slots.sort((a, b) -> Integer.compare(a.getPeriod(), b.getPeriod()));
                    int startPeriod = slots.getFirst().getPeriod();
                    int endPeriod = slots.getLast().getPeriod();
                    int startHour = 8 + startPeriod;
                    int endHour = 8 + endPeriod;
                    return String.format("%s %02d:00-%02d:50", day, startHour, endHour);
                })
                .sorted()
                .toList();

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
