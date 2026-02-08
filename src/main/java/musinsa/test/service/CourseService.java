package musinsa.test.service;

import lombok.RequiredArgsConstructor;
import musinsa.test.domain.Course;
import musinsa.test.dto.response.CourseResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;

    public Page<CourseResponse> getCourses(Pageable pageable) {
        return courseRepository.findAllWithDetails(pageable).map(this::toResponse);
    }

    public Page<CourseResponse> getCoursesByDepartment(Long departmentId, Pageable pageable) {
        return courseRepository.findByDepartmentIdWithDetails(departmentId, pageable).map(this::toResponse);
    }

    public CourseResponse getCourse(Long id) {
        return toResponse(loadCourse(id));
    }

    private Course loadCourse(Long id) {
        return courseRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.COURSE_NOT_FOUND));
    }

    private CourseResponse toResponse(Course course) {
        return CourseResponse.from(course);
    }
}
