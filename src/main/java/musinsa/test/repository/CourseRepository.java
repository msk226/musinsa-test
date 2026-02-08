package musinsa.test.repository;

import jakarta.persistence.LockModeType;
import musinsa.test.domain.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @Query(
            value = "SELECT DISTINCT c FROM Course c JOIN FETCH c.professor JOIN FETCH c.department LEFT JOIN FETCH c.schedules",
            countQuery = "SELECT COUNT(c) FROM Course c"
    )
    Page<Course> findAllWithDetails(Pageable pageable);

    @Query(
            value = "SELECT DISTINCT c FROM Course c JOIN FETCH c.professor JOIN FETCH c.department LEFT JOIN FETCH c.schedules WHERE c.department.id = :departmentId",
            countQuery = "SELECT COUNT(c) FROM Course c WHERE c.department.id = :departmentId"
    )
    Page<Course> findByDepartmentIdWithDetails(@Param("departmentId") Long departmentId, Pageable pageable);

    @Query("SELECT DISTINCT c FROM Course c JOIN FETCH c.professor JOIN FETCH c.department LEFT JOIN FETCH c.schedules WHERE c.id = :id")
    Optional<Course> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Course c WHERE c.id = :id")
    Optional<Course> findByIdWithLock(@Param("id") Long id);
}
