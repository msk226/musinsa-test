package musinsa.test.controller;

import lombok.RequiredArgsConstructor;
import musinsa.test.dto.response.ProfessorResponse;
import musinsa.test.service.ProfessorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import musinsa.test.dto.response.ErrorResponse;

@RestController
@RequestMapping("/api/professors")
@RequiredArgsConstructor
@Tag(name = "교수", description = "교수 조회 API")
public class ProfessorController {

    private final ProfessorService professorService;

    @GetMapping
    @Operation(summary = "교수 목록 조회", description = "페이지네이션된 교수 목록을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "요청 오류",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<ProfessorResponse>> getProfessors(
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(professorService.getProfessors(pageable));
    }
}
