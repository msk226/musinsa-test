package musinsa.test.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "course_schedules")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DayOfWeek dayOfWeek;

    @Column(nullable = false)
    private int period; // 1~9교시

    public CourseSchedule(Course course, DayOfWeek dayOfWeek, int period) {
        this.course = course;
        this.dayOfWeek = dayOfWeek;
        this.period = period;
    }

    /**
     * 시간 형식 반환 (예: "09:00-09:50")
     */
    public String getTimeString() {
        int startHour = 8 + period;
        return String.format("%02d:00-%02d:50", startHour, startHour);
    }

    public boolean conflictsWith(CourseSchedule other) {
        return this.dayOfWeek == other.dayOfWeek && this.period == other.period;
    }
}
