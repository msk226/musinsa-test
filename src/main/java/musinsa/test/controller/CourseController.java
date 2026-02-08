package musinsa.test.controller;

import lombok.RequiredArgsConstructor;
import musinsa.test.dto.response.CourseResponse;
import musinsa.test.service.CourseService;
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
@RequestMapping("/api/courses")
@RequiredArgsConstructor
@Tag(name = "강의", description = "강의 조회 API")
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    @Operation(summary = "강의 목록 조회", description = "강의 목록을 조회합니다. 학과 ID로 필터링할 수 있습니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "요청 오류",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<CourseResponse>> getCourses(
            @Parameter(description = "학과 ID", example = "10") @RequestParam(required = false) Long departmentId,
            @Parameter(description = "페이지 번호(0부터 시작)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "페이지 크기", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<CourseResponse> courses;
        if (departmentId != null) {
            courses = courseService.getCoursesByDepartment(departmentId, pageable);
        } else {
            courses = courseService.getCourses(pageable);
        }
        return ResponseEntity.ok(courses);
    }

    @GetMapping("/{id}")
    @Operation(summary = "강의 단건 조회", description = "강의 ID로 강의 정보를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "404", description = "강의 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CourseResponse> getCourse(
            @Parameter(description = "강의 ID", example = "100") @PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourse(id));
    }
}
