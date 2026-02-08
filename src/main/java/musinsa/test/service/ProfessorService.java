package musinsa.test.service;

import lombok.RequiredArgsConstructor;
import musinsa.test.dto.response.ProfessorResponse;
import musinsa.test.repository.ProfessorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfessorService {

    private final ProfessorRepository professorRepository;

    public Page<ProfessorResponse> getProfessors(Pageable pageable) {
        return professorRepository.findAll(pageable).map(ProfessorResponse::fromEntity);
    }
}
