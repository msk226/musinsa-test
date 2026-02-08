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
        return courseRepository.findAllWithDetails(pageable).map(CourseResponse::from);
    }

    public Page<CourseResponse> getCoursesByDepartment(Long departmentId, Pageable pageable) {
        return courseRepository.findByDepartmentIdWithDetails(departmentId, pageable).map(CourseResponse::from);
    }

    public CourseResponse getCourse(Long id) {
        Course course = courseRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.COURSE_NOT_FOUND));
        return CourseResponse.from(course);
    }
}
