package musinsa.test.service;

import musinsa.test.domain.*;
import musinsa.test.domain.DayOfWeek;
import musinsa.test.dto.request.EnrollmentRequest;
import musinsa.test.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class EnrollmentConcurrencyTest {

    @Autowired private EnrollmentService enrollmentService;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;

    private Department department;
    private Professor professor;

    @BeforeEach
    void setUp() {
        department = departmentRepository.save(new Department("테스트학과"));
        professor = professorRepository.save(new Professor("테스트교수", department));
    }

    @AfterEach
    void tearDown() {
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        studentRepository.deleteAll();
        professorRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    @Test
    @DisplayName("정원 1명인 강좌에 100명 동시 신청 시 정확히 1명만 성공")
    void concurrentEnrollment_capacity1_100threads() throws InterruptedException {
        // 정원 1명 강좌
        Course course = new Course("동시성테스트강좌", 3, 1, department, professor);
        course.addSchedule(DayOfWeek.MON, 1);
        course.addSchedule(DayOfWeek.MON, 2);
        course.addSchedule(DayOfWeek.MON, 3);
        course = courseRepository.save(course);

        // 100명 학생 생성
        List<Student> students = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            students.add(new Student("학생" + i, "TEST" + String.format("%04d", i), department));
        }
        students = studentRepository.saveAll(students);

        final Long courseId = course.getId();
        int threadCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();

        for (Student s : students) {
            final Long studentId = s.getId();
            futures.add(executor.submit(() -> {
                try {
                    latch.await(); // 모든 스레드가 동시에 시작
                    enrollmentService.enroll(new EnrollmentRequest(studentId, courseId));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            }));
        }

        latch.countDown(); // 동시 시작
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);

        // 정확히 1명만 성공
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failCount.get()).isEqualTo(99);

        // DB에서도 enrolled = 1 확인
        Course result = courseRepository.findById(courseId).orElseThrow();
        assertThat(result.getEnrolled()).isEqualTo(1);

        // enrollment 레코드도 1개
        assertThat(enrollmentRepository.findAll().stream()
                .filter(e -> e.getCourse().getId().equals(courseId))
                .count()).isEqualTo(1);
    }

    @Test
    @DisplayName("정원 10명인 강좌에 50명 동시 신청 시 정확히 10명만 성공")
    void concurrentEnrollment_capacity10_50threads() throws InterruptedException {
        Course course = new Course("인기강좌", 3, 10, department, professor);
        course.addSchedule(DayOfWeek.WED, 1);
        course.addSchedule(DayOfWeek.WED, 2);
        course.addSchedule(DayOfWeek.WED, 3);
        course = courseRepository.save(course);

        List<Student> students = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            students.add(new Student("학생" + i, "CAP10_" + String.format("%04d", i), department));
        }
        students = studentRepository.saveAll(students);

        final Long courseId = course.getId();
        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (Student s : students) {
            final Long studentId = s.getId();
            executor.submit(() -> {
                try {
                    latch.await();
                    enrollmentService.enroll(new EnrollmentRequest(studentId, courseId));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);

        assertThat(successCount.get()).isEqualTo(10);
        assertThat(failCount.get()).isEqualTo(40);

        Course result = courseRepository.findById(courseId).orElseThrow();
        assertThat(result.getEnrolled()).isEqualTo(10);
    }

    @Test
    @DisplayName("같은 학생이 같은 강좌를 동시에 2번 신청 시 1번만 성공")
    void concurrentDuplicateEnrollment() throws InterruptedException {
        Course course = new Course("중복테스트강좌", 3, 30, department, professor);
        course.addSchedule(DayOfWeek.TUE, 4);
        course.addSchedule(DayOfWeek.TUE, 5);
        course.addSchedule(DayOfWeek.TUE, 6);
        course = courseRepository.save(course);

        Student singleStudent = studentRepository.save(
                new Student("중복학생", "DUP0001", department));

        final Long courseId = course.getId();
        final Long studentId = singleStudent.getId();
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    enrollmentService.enroll(new EnrollmentRequest(studentId, courseId));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);

        assertThat(successCount.get()).isEqualTo(1);

        Course result = courseRepository.findById(courseId).orElseThrow();
        assertThat(result.getEnrolled()).isEqualTo(1);
    }
}
