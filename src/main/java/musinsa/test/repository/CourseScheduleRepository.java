package musinsa.test.repository;

import musinsa.test.domain.CourseSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CourseScheduleRepository extends JpaRepository<CourseSchedule, Long> {

    @Query("SELECT cs FROM CourseSchedule cs WHERE cs.course.id IN :courseIds")
    List<CourseSchedule> findByCourseIdIn(@Param("courseIds") List<Long> courseIds);
}
