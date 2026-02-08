package musinsa.test.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int credits;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int enrolled;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CourseSchedule> schedules = new ArrayList<>();

    public Course(String name, int credits, int capacity, Department department, Professor professor) {
        this.name = name;
        this.credits = credits;
        this.capacity = capacity;
        this.enrolled = 0;
        this.department = department;
        this.professor = professor;
    }

    public void addSchedule(DayOfWeek dayOfWeek, int period) {
        this.schedules.add(new CourseSchedule(this, dayOfWeek, period));
    }

    public boolean isFull() {
        return enrolled >= capacity;
    }

    public void incrementEnrolled() {
        if (isFull()) {
            throw new IllegalStateException("강좌 정원이 초과되었습니다.");
        }
        this.enrolled++;
    }

    public void decrementEnrolled() {
        if (this.enrolled <= 0) {
            throw new IllegalStateException("수강 인원이 0명 이하입니다.");
        }
        this.enrolled--;
    }
}
