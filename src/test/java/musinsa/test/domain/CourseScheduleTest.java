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
    @DisplayName("시간 문자열 반환")
    void getTimeString() {
        CourseSchedule s = new CourseSchedule(course1, DayOfWeek.MON, 1);

        assertThat(s.getTimeString()).isEqualTo("09:00-09:50");
    }

    @Test
    @DisplayName("9교시 시간 문자열")
    void getTimeString_period9() {
        CourseSchedule s = new CourseSchedule(course1, DayOfWeek.FRI, 9);

        assertThat(s.getTimeString()).isEqualTo("17:00-17:50");
    }
}
