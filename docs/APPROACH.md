# 수강신청 시스템 구현 접근 전략

## 1. 현재 상태 분석

| 항목 | 상태 |
|------|------|
| 프레임워크 | Spring Boot 3.5.10 |
| 언어 | Java 21 |
| 빌드 | Gradle 8.14.4 |
| 의존성 | `spring-boot-starter`만 존재 (web, JPA, DB 없음) |
| 소스 코드 | TestApplication.java 하나만 존재 |

---

## 2. 기술 스택 결정

### 2-1. 추가해야 할 의존성

| 의존성 | 용도 | 선택 근거 |
|--------|------|-----------|
| `spring-boot-starter-web` | REST API 서버 | 필수 |
| `spring-boot-starter-data-jpa` | ORM / 데이터 접근 | 엔티티 관리 + 쿼리 편의성 |
| `H2 Database` | 인메모리 DB | 별도 설치 불필요, 평가자 환경에서 바로 실행 가능 |
| `spring-boot-starter-validation` | 요청 검증 | 입력값 유효성 검사 |
| `Lombok` | 보일러플레이트 제거 | 생산성 향상 (선택) |

### 2-2. DB 선택: H2 인메모리

**결정 근거:**
- 평가자가 별도 DB 설치 없이 `./gradlew bootRun`만으로 실행 가능
- 서버 시작 시 데이터 동적 생성 요구사항과 부합
- JPA + H2 조합으로 동시성 제어(비관적 락)를 DB 레벨에서 처리 가능

---

## 3. 핵심 결정 포인트 (명시되지 않은 요구사항)

### 3-1. 동시성 제어 전략 ⭐ (최우선)

**문제:** 정원 1명 남은 강좌에 100명 동시 신청 → 정확히 1명만 성공

**선택지:**
| 전략 | 장점 | 단점 |
|------|------|------|
| **비관적 락 (Pessimistic Lock)** | 확실한 정합성 보장, 구현 직관적 | 락 대기로 처리량 저하 |
| 낙관적 락 (Optimistic Lock) | 충돌 적을 때 성능 우수 | 재시도 로직 필요, 100명 동시면 대부분 실패 |
| DB Unique Constraint | 간단 | 비즈니스 로직과 분리 어려움 |

**권장: 비관적 락 (`SELECT ... FOR UPDATE`)**
- 수강신청은 충돌 확률이 매우 높은 시나리오 → 비관적 락이 적합
- JPA `@Lock(LockModeType.PESSIMISTIC_WRITE)` 으로 Course 엔티티 조회 시 행 잠금
- 트랜잭션 격리 수준: `READ_COMMITTED` (H2 기본값, 충분)

### 3-2. 인증/인가

**선택지:**
| 전략 | 설명 |
|------|------|
| **인증 없음 (학생 ID를 요청 파라미터로 전달)** | 구현 단순, 핵심 기능에 집중 가능 |
| 간단한 토큰 인증 | 현실적이나 구현 시간 소요 |
| Spring Security 풀 세팅 | 과도한 엔지니어링 |

**권장: 인증 없이 학생 ID를 요청에 포함**
- 과제 핵심은 동시성 제어와 비즈니스 로직이지 인증이 아님
- 프론트팀 연동 시 헤더 기반 인증으로 확장 가능하도록 서비스 레이어 분리만 해두기
- REQUIREMENTS.md에 "인증은 별도 인증 시스템 도입 시 확장 가능하도록 설계" 명시

### 3-3. 시간표 슬롯 정의

**결정:**
- 요일: 월~금 (5일)
- 교시: 1~9교시 (09:00~17:30, 각 50분 수업 + 10분 쉬는시간)
- 강의 시간: 1학점 = 1교시(50분), 3학점 강의 = 연속 3교시

| 교시 | 시간 |
|------|------|
| 1 | 09:00-09:50 |
| 2 | 10:00-10:50 |
| 3 | 11:00-11:50 |
| 4 | 12:00-12:50 |
| 5 | 13:00-13:50 |
| 6 | 14:00-14:50 |
| 7 | 15:00-15:50 |
| 8 | 16:00-16:50 |
| 9 | 17:00-17:50 |

**시간 충돌 판별:** 같은 요일 + 교시 겹침 여부로 단순 비교 (슬롯 기반)

### 3-4. 학점 분포

| 학점 | 비율(대략) | 예시 |
|------|------------|------|
| 1학점 | 10% | 체육, 세미나 |
| 2학점 | 30% | 실험, 실습 |
| 3학점 | 50% | 대부분의 전공/교양 |
| 4학점 | 10% | 설계 과목 |

### 3-5. 수강신청 비즈니스 규칙

**명시된 규칙:**
- 최대 18학점
- 시간 충돌 불가
- 정원 초과 불가

**추가 결정 필요:**
| 규칙 | 결정 | 근거 |
|------|------|------|
| 동일 강좌 중복 신청 | 불가 | 상식적으로 같은 강좌 두 번 수강 불가 |
| 수강 취소 제한 | 없음 (자유 취소) | 수강신청 기간 중이라고 가정 |
| 동일 학생 동시 요청 | 순차 처리 | 학생별 락 또는 트랜잭션 직렬화 |
| 선수과목/학년 제한 | 미구현 | 핵심 기능 아님, REQUIREMENTS에 향후 확장으로 기록 |

### 3-6. 데이터 생성 전략

**규모:** 10개 학과, 500+ 강좌, 10,000+ 학생, 100+ 교수

**생성 방식:**
- 학과명: 한국 대학 실제 학과명 토큰 목록 (컴퓨터공학과, 경영학과 등)
- 교수명/학생명: 한국 성(김,이,박...) + 이름(민준,서연...) 토큰 조합
- 강좌명: 학과별 현실적 강좌명 토큰 목록 + 번호 조합
- 학번: 연도 + 학과코드 + 순번 패턴
- 강의 시간: 랜덤 요일 + 교시 배정 (교수 시간 충돌 방지 필요)

**주의:**
- 교수 1인당 여러 강좌 담당 가능, 단 교수의 시간표도 충돌 없어야 함
- 강좌 정원: 20~50명 범위에서 랜덤

---

## 4. 구현 순서 (단계별)

### Phase 0: 프로젝트 기반 세팅 (가장 먼저)
- [ ] build.gradle에 의존성 추가 (web, jpa, h2, validation, lombok)
- [ ] application.properties 설정 (H2 콘솔, JPA 설정)
- [ ] 패키지 구조 설계 및 생성
- [ ] 빌드 확인 (`./gradlew build`)

### Phase 1: 도메인 모델 & 엔티티 설계
- [ ] Department (학과)
- [ ] Professor (교수)
- [ ] Course (강좌) - 정원, 현재인원, 시간, 학점 포함
- [ ] CourseSchedule (강의 시간 슬롯) - 요일 + 교시
- [ ] Student (학생)
- [ ] Enrollment (수강신청 내역) - Student ↔ Course 중간 테이블

**엔티티 관계:**
```
Department 1 --- N Professor
Department 1 --- N Course
Department 1 --- N Student
Professor  1 --- N Course
Course     1 --- N CourseSchedule
Student    N --- N Course (via Enrollment)
```

### Phase 2: 헬스체크 + 데이터 생성 (동작 확인 최우선)
- [ ] `GET /health` 엔드포인트 구현
- [ ] 서버 기동 확인
- [ ] DataInitializer (ApplicationRunner) 구현
  - 학과 생성 (10개+)
  - 교수 생성 (100명+)
  - 강좌 생성 (500개+, 시간 배정 포함)
  - 학생 생성 (10,000명+)
- [ ] 1분 이내 생성 확인

### Phase 3: 조회 API 구현
- [ ] `GET /api/students` - 학생 목록 (페이징)
- [ ] `GET /api/courses` - 강좌 목록 (전체)
- [ ] `GET /api/courses?department={id}` - 학과별 강좌 목록
- [ ] `GET /api/professors` - 교수 목록
- [ ] 응답에 필수 필드 포함 확인 (id, name, credits, capacity, enrolled, schedule)

### Phase 4: 수강신청/취소 핵심 로직 ⭐
- [ ] `POST /api/enrollments` - 수강신청
  - 정원 초과 검증
  - 최대 학점(18) 검증
  - 시간 충돌 검증
  - 동일 강좌 중복 신청 검증
  - **비관적 락 적용**
- [ ] `DELETE /api/enrollments/{id}` - 수강취소
  - enrolled 카운트 감소
- [ ] `GET /api/students/{studentId}/schedule` - 내 시간표 조회

### Phase 5: 동시성 테스트 & 검증
- [ ] 동시 수강신청 통합 테스트 (100 concurrent threads)
- [ ] 정원 초과 방지 검증
- [ ] 동일 학생 동시 신청 검증
- [ ] 비즈니스 규칙 단위 테스트

### Phase 6: 문서화
- [ ] `docs/REQUIREMENTS.md` - 요구사항 분석 + 설계 결정
- [ ] `docs/API.md` - API 명세 (요청/응답/에러)
- [ ] `README.md` - 빌드 및 실행 방법
- [ ] `CLAUDE.md` - AI 에이전트 지침

### Phase 7: 마무리 & 품질
- [ ] 에러 응답 일관성 (GlobalExceptionHandler)
- [ ] 입력값 검증 (@Valid)
- [ ] Git 커밋 이력 정리 (의미 있는 단위)
- [ ] 최종 빌드 & 실행 테스트

---

## 5. 패키지 구조 (안)

```
musinsa.test
├── TestApplication.java
├── config/                    # 설정
│   └── DataInitializer.java   # 초기 데이터 생성
├── domain/                    # 엔티티
│   ├── Department.java
│   ├── Professor.java
│   ├── Course.java
│   ├── CourseSchedule.java
│   ├── Student.java
│   └── Enrollment.java
├── repository/                # JPA Repository
├── service/                   # 비즈니스 로직
│   ├── CourseService.java
│   ├── EnrollmentService.java
│   └── StudentService.java
├── controller/                # REST Controller
│   ├── HealthController.java
│   ├── CourseController.java
│   ├── EnrollmentController.java
│   ├── StudentController.java
│   └── ProfessorController.java
├── dto/                       # 요청/응답 DTO
│   ├── request/
│   └── response/
└── exception/                 # 예외 처리
    ├── GlobalExceptionHandler.java
    └── BusinessException.java
```

---

## 6. API 엔드포인트 설계 (초안)

| Method | URI | 설명 | 비고 |
|--------|-----|------|------|
| GET | `/health` | 헬스체크 | 필수 |
| GET | `/api/students` | 학생 목록 | 페이징 |
| GET | `/api/students/{id}` | 학생 상세 | |
| GET | `/api/courses` | 강좌 목록 | ?departmentId= 필터 |
| GET | `/api/courses/{id}` | 강좌 상세 | |
| GET | `/api/professors` | 교수 목록 | |
| POST | `/api/enrollments` | 수강신청 | 동시성 제어 핵심 |
| DELETE | `/api/enrollments/{id}` | 수강취소 | |
| GET | `/api/students/{id}/schedule` | 내 시간표 | 이번 학기 |

---

## 7. 리스크 & 주의사항

| 리스크 | 대응 |
|--------|------|
| 데이터 10,000건 생성 시간 초과 | JPA batch insert 설정, `saveAll` 사용 |
| 동시성 테스트 시 데드락 | 락 획득 순서 일관성 유지, 타임아웃 설정 |
| H2 인메모리 동시성 한계 | H2의 MVCC 모드 활용, 필요시 `FOR UPDATE` |
| 교수 시간표 충돌 데이터 생성 | 교수별 사용 슬롯 추적하며 생성 |
| 강좌 500개 시간 슬롯 배분 | 요일 5 × 교시 9 = 45 슬롯, 학과별/교수별 분산 |

---

## 8. 작업 시간 배분 가이드

| 단계 | 비중 |
|------|------|
| Phase 0~1 (기반+모델) | 15% |
| Phase 2 (헬스체크+데이터) | 20% |
| Phase 3 (조회 API) | 15% |
| Phase 4 (신청/취소) | 25% |
| Phase 5 (동시성 테스트) | 10% |
| Phase 6~7 (문서+마무리) | 15% |
