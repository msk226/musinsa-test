package musinsa.test.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class CourseScheduleTest {

    private Department dept = new Department("컴퓨터공학과");
    private Professor prof = new Professor("김교수", dept);
    private Course course1 = new Course("자료구조", 3, 30, dept, prof);
    private Course course2 = new Course("알고리즘", 3, 30, dept, prof);

    @Test
    @DisplayName("같은 요일, 같은 교시 → 충돌")
    void conflictsWith_sameSlot() {
        CourseSchedule s1 = new CourseSchedule(course1, DayOfWeek.MON, 1);
        CourseSchedule s2 = new CourseSchedule(course2, DayOfWeek.MON, 1);

        assertThat(s1.conflictsWith(s2)).isTrue();
    }

    @Test
    @DisplayName("같은 요일, 다른 교시 → 충돌 없음")
    void conflictsWith_sameDayDifferentPeriod() {
        CourseSchedule s1 = new CourseSchedule(course1, DayOfWeek.MON, 1);
        CourseSchedule s2 = new CourseSchedule(course2, DayOfWeek.MON, 2);

        assertThat(s1.conflictsWith(s2)).isFalse();
    }

    @Test
    @DisplayName("다른 요일, 같은 교시 → 충돌 없음")
    void conflictsWith_differentDaySamePeriod() {
        CourseSchedule s1 = new CourseSchedule(course1, DayOfWeek.MON, 1);
        CourseSchedule s2 = new CourseSchedule(course2, DayOfWeek.TUE, 1);

        assertThat(s1.conflictsWith(s2)).isFalse();
    }

    @Test
    @DisplayName("요일별 연속 교시가 문자열로 합쳐짐")
    void toScheduleStrings_mergesByDay() {
        Course course = new Course("테스트", 3, 30, dept, prof);
        course.addSchedule(DayOfWeek.MON, 1);
        course.addSchedule(DayOfWeek.MON, 2);
        course.addSchedule(DayOfWeek.MON, 3);

        assertThat(CourseSchedule.toScheduleStrings(course.getSchedules()))
                .containsExactly("월 09:00-11:50");
    }

    @Test
    @DisplayName("여러 요일은 각각 별도 문자열로 반환")
    void toScheduleStrings_multiDay() {
        Course course = new Course("테스트2", 3, 30, dept, prof);
        course.addSchedule(DayOfWeek.MON, 1);
        course.addSchedule(DayOfWeek.MON, 2);
        course.addSchedule(DayOfWeek.WED, 3);

        assertThat(CourseSchedule.toScheduleStrings(course.getSchedules()))
                .containsExactlyInAnyOrder("월 09:00-10:50", "수 11:00-11:50");
    }
}
