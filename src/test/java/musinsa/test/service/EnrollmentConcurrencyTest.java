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
        assertThat(failCount.get()).isEqualTo(threadCount - 1);

        Course result = courseRepository.findById(courseId).orElseThrow();
        assertThat(result.getEnrolled()).isEqualTo(1);

        long enrollmentCount = enrollmentRepository.findAll().stream()
                .filter(e -> e.getCourse().getId().equals(courseId))
                .count();
        assertThat(enrollmentCount).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 학생이 시간 충돌 강좌 2개를 동시에 신청 시 1개만 성공")
    void concurrentEnrollment_sameStudent_scheduleConflict() throws InterruptedException {
        // 같은 시간대(월 1-3교시) 강좌 2개
        Course course1 = new Course("강좌A", 3, 30, department, professor);
        course1.addSchedule(DayOfWeek.MON, 1);
        course1.addSchedule(DayOfWeek.MON, 2);
        course1.addSchedule(DayOfWeek.MON, 3);
        course1 = courseRepository.save(course1);

        Course course2 = new Course("강좌B", 3, 30, department, professor);
        course2.addSchedule(DayOfWeek.MON, 2);
        course2.addSchedule(DayOfWeek.MON, 3);
        course2.addSchedule(DayOfWeek.MON, 4);
        course2 = courseRepository.save(course2);

        Student student = studentRepository.save(new Student("충돌학생", "CONFLICT01", department));
        final Long studentId = student.getId();
        final Long courseId1 = course1.getId();
        final Long courseId2 = course2.getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);

        executor.submit(() -> {
            try {
                latch.await();
                enrollmentService.enroll(new EnrollmentRequest(studentId, courseId1));
                successCount.incrementAndGet();
            } catch (Exception ignored) {}
        });
        executor.submit(() -> {
            try {
                latch.await();
                enrollmentService.enroll(new EnrollmentRequest(studentId, courseId2));
                successCount.incrementAndGet();
            } catch (Exception ignored) {}
        });

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        // Student 락에 의해 직렬화되므로, 시간 충돌로 1개만 성공
        assertThat(successCount.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 학생이 시간 충돌 없는 강좌 2개를 동시에 신청 시 2개 모두 성공")
    void concurrentEnrollment_sameStudent_noConflict() throws InterruptedException {
        Course course1 = new Course("무충돌A", 3, 30, department, professor);
        course1.addSchedule(DayOfWeek.MON, 1);
        course1.addSchedule(DayOfWeek.MON, 2);
        course1.addSchedule(DayOfWeek.MON, 3);
        course1 = courseRepository.save(course1);

        Course course2 = new Course("무충돌B", 3, 30, department, professor);
        course2.addSchedule(DayOfWeek.TUE, 1);
        course2.addSchedule(DayOfWeek.TUE, 2);
        course2.addSchedule(DayOfWeek.TUE, 3);
        course2 = courseRepository.save(course2);

        Student student = studentRepository.save(new Student("동시학생", "CONCURRENT01", department));
        final Long studentId = student.getId();
        final Long courseId1 = course1.getId();
        final Long courseId2 = course2.getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);

        executor.submit(() -> {
            try {
                latch.await();
                enrollmentService.enroll(new EnrollmentRequest(studentId, courseId1));
                successCount.incrementAndGet();
            } catch (Exception ignored) {}
        });
        executor.submit(() -> {
            try {
                latch.await();
                enrollmentService.enroll(new EnrollmentRequest(studentId, courseId2));
                successCount.incrementAndGet();
            } catch (Exception ignored) {}
        });

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        assertThat(successCount.get()).isEqualTo(2);
        assertThat(enrollmentRepository.findByStudentId(studentId)).hasSize(2);
    }

    @Test
    @DisplayName("같은 학생이 학점 합계 18 초과하는 강좌 2개를 동시에 신청 시 1개만 성공")
    void concurrentEnrollment_sameStudent_creditExceeded() throws InterruptedException {
        // 각 15학점 강좌 (둘 다 성공하면 30학점 → 18 초과)
        // 충돌 안 하도록 서로 다른 시간대
        Course course1 = new Course("고학점A", 3, 30, department, professor);
        course1.addSchedule(DayOfWeek.MON, 1);
        course1.addSchedule(DayOfWeek.MON, 2);
        course1.addSchedule(DayOfWeek.MON, 3);
        course1 = courseRepository.save(course1);

        Course course2 = new Course("고학점B", 3, 30, department, professor);
        course2.addSchedule(DayOfWeek.TUE, 1);
        course2.addSchedule(DayOfWeek.TUE, 2);
        course2.addSchedule(DayOfWeek.TUE, 3);
        course2 = courseRepository.save(course2);

        // 학생에게 미리 15학점 채움 (3학점 × 5강좌, 시간 충돌 안 되게)
        Student student = studentRepository.save(new Student("학점학생", "CREDIT01", department));
        DayOfWeek[] days = {DayOfWeek.WED, DayOfWeek.THU, DayOfWeek.FRI, DayOfWeek.MON, DayOfWeek.TUE};
        int[][] periods = {{1,2,3}, {1,2,3}, {1,2,3}, {4,5,6}, {4,5,6}};
        for (int i = 0; i < 5; i++) {
            Course filler = new Course("채움" + i, 3, 30, department, professor);
            for (int p : periods[i]) {
                filler.addSchedule(days[i], p);
            }
            filler = courseRepository.save(filler);
            enrollmentService.enroll(new EnrollmentRequest(student.getId(), filler.getId()));
        }
        // 현재 15학점. 3학점 2개 동시 신청 → 하나만 성공해야 (15+3=18 OK, 15+3+3=21 초과)

        final Long studentId = student.getId();
        final Long courseId1 = course1.getId();
        final Long courseId2 = course2.getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);

        executor.submit(() -> {
            try {
                latch.await();
                enrollmentService.enroll(new EnrollmentRequest(studentId, courseId1));
                successCount.incrementAndGet();
            } catch (Exception ignored) {}
        });
        executor.submit(() -> {
            try {
                latch.await();
                enrollmentService.enroll(new EnrollmentRequest(studentId, courseId2));
                successCount.incrementAndGet();
            } catch (Exception ignored) {}
        });

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        // Student 락에 의해 직렬화, 18학점까지만 허용이므로 1개만 성공
        assertThat(successCount.get()).isEqualTo(1);

        int totalCredits = enrollmentRepository.sumCreditsByStudentId(studentId);
        assertThat(totalCredits).isEqualTo(18);
    }
}
