package musinsa.test.service;

import lombok.RequiredArgsConstructor;
import musinsa.test.dto.response.StudentResponse;
import musinsa.test.exception.BusinessException;
import musinsa.test.exception.ErrorCode;
import musinsa.test.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;

    public Page<StudentResponse> getStudents(Pageable pageable) {
        return studentRepository.findAll(pageable).map(StudentResponse::from);
    }

    public StudentResponse getStudent(Long id) {
        return studentRepository.findById(id)
                .map(StudentResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));
    }
}
