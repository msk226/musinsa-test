# AI 에이전트 지침

## 프로젝트 개요

대학교 수강신청 REST API 시스템. Spring Boot + JPA + H2 인메모리 DB 기반.

## 빌드 & 실행

```bash
./gradlew build        # 빌드
./gradlew bootRun      # 서버 실행 (포트 8080)
./gradlew test         # 테스트 실행
```

## 코드 구조

```
src/main/java/musinsa/test/
├── domain/         # 엔티티 (Course, Student, Enrollment 등)
├── repository/     # JPA Repository
├── service/        # 비즈니스 로직 (EnrollmentService가 핵심)
├── controller/     # REST API 엔드포인트
├── dto/            # 요청/응답 DTO
├── exception/      # 예외 처리 (ErrorCode, BusinessException)
└── config/         # DataInitializer (초기 데이터 생성)
```

## 핵심 비즈니스 규칙

1. 수강신청 시 비관적 락으로 정원 초과 방지 (`CourseRepository.findByIdWithLock`)
2. 최대 18학점 제한
3. 시간표 충돌 방지 (교시 기반 비교)
4. 동일 강좌 중복 신청 불가

## 코드 수정 시 주의사항

- `EnrollmentService.enroll()` 메서드의 락 순서를 변경하지 말 것 (데드락 방지)
- 테스트 커버리지 80% 이상 유지 (현재 97%)
- 테스트 프로파일(`application-test.properties`)에서 DataInitializer 비활성화
