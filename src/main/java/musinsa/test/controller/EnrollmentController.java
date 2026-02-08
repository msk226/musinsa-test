package musinsa.test.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import musinsa.test.dto.request.EnrollmentRequest;
import musinsa.test.dto.response.EnrollmentResponse;
import musinsa.test.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping
    public ResponseEntity<EnrollmentResponse> enroll(@Valid @RequestBody EnrollmentRequest request) {
        EnrollmentResponse response = enrollmentService.enroll(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{enrollmentId}")
    public ResponseEntity<Void> cancel(
            @PathVariable Long enrollmentId,
            @RequestParam Long studentId) {
        enrollmentService.cancel(enrollmentId, studentId);
        return ResponseEntity.noContent().build();
    }
}
