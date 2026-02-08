package musinsa.test.controller;

import lombok.RequiredArgsConstructor;
import musinsa.test.dto.response.ScheduleResponse;
import musinsa.test.dto.response.StudentResponse;
import musinsa.test.service.EnrollmentService;
import musinsa.test.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import musinsa.test.dto.response.ErrorResponse;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@Tag(name = "학생", description = "학생 조회 API")
public class StudentController {

    private final StudentService studentService;
    private final EnrollmentService enrollmentService;

    @GetMapping
    @Operation(summary = "학생 목록 조회", description = "페이지네이션된 학생 목록을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "요청 오류",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<StudentResponse>> getStudents(
            @Parameter(description = "페이지 번호(0부터 시작)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "페이지 크기", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(studentService.getStudents(PageRequest.of(page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "학생 단건 조회", description = "학생 ID로 학생 정보를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "404", description = "학생 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<StudentResponse> getStudent(
            @Parameter(description = "학생 ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudent(id));
    }

    @GetMapping("/{id}/schedule")
    @Operation(summary = "학생 시간표 조회", description = "학생의 수강 시간표를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "404", description = "학생 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ScheduleResponse> getSchedule(
            @Parameter(description = "학생 ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(enrollmentService.getSchedule(id));
    }
}
