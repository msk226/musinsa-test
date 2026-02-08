package musinsa.test.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class CourseTest {

    private Department dept = new Department("컴퓨터공학과");
    private Professor prof = new Professor("김교수", dept);

    @Test
    @DisplayName("정원 미달 시 수강 인원 증가 성공")
    void incrementEnrolled_success() {
        Course course = new Course("자료구조", 3, 30, dept, prof);

        course.incrementEnrolled();

        assertThat(course.getEnrolled()).isEqualTo(1);
    }

    @Test
    @DisplayName("정원 초과 시 수강 인원 증가 실패")
    void incrementEnrolled_full() {
        Course course = new Course("자료구조", 3, 1, dept, prof);
        course.incrementEnrolled(); // 1/1

        assertThatThrownBy(course::incrementEnrolled)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("수강 인원 감소 성공")
    void decrementEnrolled_success() {
        Course course = new Course("자료구조", 3, 30, dept, prof);
        course.incrementEnrolled();

        course.decrementEnrolled();

        assertThat(course.getEnrolled()).isEqualTo(0);
    }

    @Test
    @DisplayName("수강 인원 0명에서 감소 실패")
    void decrementEnrolled_zero() {
        Course course = new Course("자료구조", 3, 30, dept, prof);

        assertThatThrownBy(course::decrementEnrolled)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("정원 확인 - 가득 찬 경우")
    void isFull_true() {
        Course course = new Course("자료구조", 3, 1, dept, prof);
        course.incrementEnrolled();

        assertThat(course.isFull()).isTrue();
    }

    @Test
    @DisplayName("정원 확인 - 여유 있는 경우")
    void isFull_false() {
        Course course = new Course("자료구조", 3, 30, dept, prof);

        assertThat(course.isFull()).isFalse();
    }
}
