package musinsa.test.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    // 400 Bad Request
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),

    // 404 Not Found
    STUDENT_NOT_FOUND(HttpStatus.NOT_FOUND, "학생을 찾을 수 없습니다."),
    COURSE_NOT_FOUND(HttpStatus.NOT_FOUND, "강좌를 찾을 수 없습니다."),
    ENROLLMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "수강 내역을 찾을 수 없습니다."),

    // 409 Conflict
    COURSE_FULL(HttpStatus.CONFLICT, "강좌 정원이 초과되었습니다."),
    CREDIT_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "최대 학점(18학점)을 초과합니다."),
    SCHEDULE_CONFLICT(HttpStatus.CONFLICT, "시간표가 충돌합니다."),
    DUPLICATE_ENROLLMENT(HttpStatus.CONFLICT, "이미 수강신청한 강좌입니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
