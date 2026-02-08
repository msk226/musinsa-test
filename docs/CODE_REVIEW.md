# 코드 리뷰 요약 (PROBLEM.md 기준)

## 치명적/높음
1. 동일 학생의 동시 수강신청에서 학점/시간표 충돌이 깨질 수 있음
   - 서로 다른 강좌에 동시에 신청 시, 학생의 기존 수강/학점 계산이 락 없이 수행되어 18학점 초과나 시간 충돌이 통과될 가능성
   - 관련: `src/main/java/musinsa/test/service/EnrollmentService.java`
2. 중복 신청 경쟁 상태에서 500 응답 가능성
   - `existsByStudentIdAndCourseId` 통과 후 DB 유니크 제약 충돌 시 `DataIntegrityViolationException`이 발생하면 500으로 노출 가능
   - 관련: `src/main/java/musinsa/test/service/EnrollmentService.java`, `src/main/java/musinsa/test/exception/GlobalExceptionHandler.java`
3. 수강취소 동시 요청 시 `enrolled` 과감소 가능성
   - 동일 Enrollment 동시 취소로 두 번 감소될 가능성
   - 관련: `src/main/java/musinsa/test/service/EnrollmentService.java`

## 중간
1. 목록 조회 N+1 가능성
   - `CourseResponse`에서 교수/학과/시간표 접근 시 fetch join 없이 다수 추가 쿼리 발생
   - 관련: `src/main/java/musinsa/test/service/CourseService.java`, `src/main/java/musinsa/test/dto/response/CourseResponse.java`
2. 제출물 구조 요건 불일치 가능성
   - 요구사항은 `prompts/` 디렉토리인데 현재 `prompt/`만 존재
   - 관련: `prompt`

## 낮음/정보
1. 에러 응답 스키마 통일
   - DTO 기반 에러 응답(`ErrorResponse`)으로 통일됨
   - API 문서/Swagger 반영 여부 확인 필요

## 테스트 갭
1. 동일 학생이 서로 다른 강좌를 동시에 신청하는 시나리오 누락
   - 학점/시간표 충돌 경합 케이스 필요
2. 중복 신청 동시 요청이 409로 처리되는지 API 레벨 테스트 누락

