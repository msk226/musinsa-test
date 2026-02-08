# API 명세서

## 목차
- [Base URL](#base-url)
- [공통 응답 형식](#공통-응답-형식)
- [1. 헬스체크](#1-헬스체크)
- [2. 학생 API](#2-학생-api)
- [3. 강좌 API](#3-강좌-api)
- [4. 교수 API](#4-교수-api)
- [5. 수강신청 API](#5-수강신청-api)
- [6. 시간표 스케줄 형식](#6-시간표-스케줄-형식)

## Base URL

```
http://localhost:8080
```

## 공통 응답 형식

### 에러 응답

모든 에러는 아래 형식으로 반환됩니다.

```json
{
  "error": "ERROR_CODE",
  "message": "에러 설명",
  "timestamp": "2024-01-15T10:30:00"
}
```

참고: 비즈니스 예외/유효성 오류 및 처리되지 않은 서버 오류(500)는 모두 위 형식으로 반환됩니다.

### 에러 코드 목록

| HTTP 상태 | 에러 코드 | 설명 |
|-----------|-----------|------|
| 400 | INVALID_REQUEST | 잘못된 요청 (현재 미사용) |
| 400 | VALIDATION_ERROR | 입력값 유효성 검증 실패 |
| 404 | STUDENT_NOT_FOUND | 학생을 찾을 수 없음 |
| 404 | COURSE_NOT_FOUND | 강좌를 찾을 수 없음 |
| 404 | ENROLLMENT_NOT_FOUND | 수강 내역을 찾을 수 없음 |
| 409 | COURSE_FULL | 강좌 정원 초과 |
| 409 | CREDIT_LIMIT_EXCEEDED | 최대 학점(18학점) 초과 |
| 409 | SCHEDULE_CONFLICT | 시간표 충돌 |
| 409 | DUPLICATE_ENROLLMENT | 동일 강좌 중복 신청 |
| 500 | INTERNAL_SERVER_ERROR | 처리되지 않은 서버 오류 |

### 페이징 응답

목록 조회 API는 Spring Data의 `Page` 형식으로 반환됩니다.

```json
{
  "content": [...],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20
  },
  "totalElements": 100,
  "totalPages": 5,
  "first": true,
  "last": false
}
```

참고: 실제 응답에는 `number`, `size`, `sort`, `offset`, `paged` 등 Spring `Page` 기본 필드들이 추가로 포함될 수 있습니다.
테스트 시에는 최소한 아래 필드가 존재함을 기준으로 검증할 수 있습니다:
- `content`
- `totalElements`
- `totalPages`
- `number`
- `size`

페이징 파라미터:
- `page` (기본값: 0): 페이지 번호 (0부터 시작)
- `size` (기본값: 20): 페이지 크기

---

## 1. 헬스체크

### `GET /health`

서버 정상 구동 확인

**응답**

```
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "status": "OK"
}
```

---

## 2. 학생 API

### `GET /api/students`

학생 목록 조회 (페이징)

**요청 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|----------|------|------|--------|------|
| page | int | N | 0 | 페이지 번호 |
| size | int | N | 20 | 페이지 크기 |

**요청 예시**

```
GET /api/students?page=0&size=10
```

**응답 예시**

```json
{
  "content": [
    {
      "id": 1,
      "name": "김민준",
      "studentNumber": "2024010001",
      "departmentName": "컴퓨터공학과"
    }
  ],
  "totalElements": 10000,
  "totalPages": 1000,
  "number": 0,
  "size": 10
}
```

### `GET /api/students/{id}`

학생 상세 조회

**요청 예시**

```
GET /api/students/1
```

**응답 예시**

```json
{
  "id": 1,
  "name": "김민준",
  "studentNumber": "2024010001",
  "departmentName": "컴퓨터공학과"
}
```

**에러 응답**

| 상황 | HTTP 상태 | 에러 코드 |
|------|-----------|-----------|
| 학생 ID가 존재하지 않음 | 404 | STUDENT_NOT_FOUND |

### `GET /api/students/{id}/schedule`

학생의 이번 학기 시간표 조회

**요청 예시**

```
GET /api/students/1/schedule
```

**응답 예시**

```json
{
  "studentId": 1,
  "studentName": "김민준",
  "totalCredits": 15,
  "courses": [
    {
      "enrollmentId": 1,
      "courseId": 10,
      "courseName": "자료구조",
      "professorName": "김교수",
      "credits": 3,
      "schedule": ["월 09:00-11:50"]
    },
    {
      "enrollmentId": 2,
      "courseId": 20,
      "courseName": "알고리즘",
      "professorName": "이교수",
      "credits": 3,
      "schedule": ["화 09:00-11:50"]
    }
  ]
}
```

**에러 응답**

| 상황 | HTTP 상태 | 에러 코드 |
|------|-----------|-----------|
| 학생 ID가 존재하지 않음 | 404 | STUDENT_NOT_FOUND |

---

## 3. 강좌 API

### `GET /api/courses`

강좌 목록 조회 (전체 또는 학과별, 페이징)

**요청 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|----------|------|------|--------|------|
| departmentId | long | N | - | 학과 ID (없으면 전체 조회) |
| page | int | N | 0 | 페이지 번호 |
| size | int | N | 20 | 페이지 크기 |

**요청 예시**

```
GET /api/courses?departmentId=1&page=0&size=10
```

**응답 예시**

```json
{
  "content": [
    {
      "id": 1,
      "name": "자료구조",
      "credits": 3,
      "capacity": 30,
      "enrolled": 25,
      "professorName": "김교수",
      "departmentName": "컴퓨터공학과",
      "schedule": ["월 09:00-11:50"]
    }
  ],
  "totalElements": 500,
  "totalPages": 50
}
```

**비고**
- 존재하지 않는 `departmentId`를 요청하면 `content`가 비어 있는 페이지가 반환됩니다.

### `GET /api/courses/{id}`

강좌 상세 조회

**요청 예시**

```
GET /api/courses/1
```

**응답 예시**

```json
{
  "id": 1,
  "name": "자료구조",
  "credits": 3,
  "capacity": 30,
  "enrolled": 25,
  "professorName": "김교수",
  "departmentName": "컴퓨터공학과",
  "schedule": ["월 09:00-11:50"]
}
```

**에러 응답**

| 상황 | HTTP 상태 | 에러 코드 |
|------|-----------|-----------|
| 강좌 ID가 존재하지 않음 | 404 | COURSE_NOT_FOUND |

---

## 4. 교수 API

### `GET /api/professors`

교수 목록 조회 (페이징)

**요청 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|----------|------|------|--------|------|
| page | int | N | 0 | 페이지 번호 |
| size | int | N | 20 | 페이지 크기 |

**요청 예시**

```
GET /api/professors?page=0&size=10
```

**응답 예시**

```json
{
  "content": [
    {
      "id": 1,
      "name": "김교수",
      "departmentName": "컴퓨터공학과"
    }
  ],
  "totalElements": 126,
  "totalPages": 13
}
```

---

## 5. 수강신청 API

### `POST /api/enrollments`

수강신청

**요청 Body**

```json
{
  "studentId": 1,
  "courseId": 10
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| studentId | long | Y | 학생 ID |
| courseId | long | Y | 강좌 ID |

**성공 응답**

```
HTTP/1.1 201 Created
Content-Type: application/json
```

```json
{
  "id": 1,
  "studentId": 1,
  "courseId": 10,
  "courseName": "자료구조",
  "credits": 3,
  "enrolledAt": "2024-01-15T10:30:00"
}
```

**에러 응답**

| 상황 | HTTP 상태 | 에러 코드 | 에러 메시지 예시 |
|------|-----------|-----------|------------------|
| 필수 필드 누락 | 400 | VALIDATION_ERROR | "studentId: 학생 ID는 필수입니다." |
| 학생 ID가 존재하지 않음 | 404 | STUDENT_NOT_FOUND | "학생을 찾을 수 없습니다." |
| 강좌 ID가 존재하지 않음 | 404 | COURSE_NOT_FOUND | "강좌를 찾을 수 없습니다." |
| 강좌 정원 초과 | 409 | COURSE_FULL | "강좌 정원이 초과되었습니다." |
| 이미 신청한 강좌 | 409 | DUPLICATE_ENROLLMENT | "이미 수강신청한 강좌입니다." |
| 18학점 초과 | 409 | CREDIT_LIMIT_EXCEEDED | "현재 15학점 수강 중이며, 4학점 강좌 신청 시 최대 18학점을 초과합니다." |
| 시간표 충돌 | 409 | SCHEDULE_CONFLICT | "'자료구조' 강좌와 월 2교시가 충돌합니다." |

**에러 우선순위(경합 시)**
- 정원 초과(COURSE_FULL) 확인 후 중복/학점/시간표 충돌을 검사합니다.
- 중복 신청은 최종 등록 시 유니크 제약으로도 방지됩니다.

### `DELETE /api/enrollments/{enrollmentId}?studentId={studentId}`

수강취소

**요청 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| enrollmentId (path) | long | Y | 수강 내역 ID |
| studentId (query) | long | Y | 학생 ID (본인 확인) |

**요청 예시**

```
DELETE /api/enrollments/1?studentId=1
```

**성공 응답**

```
HTTP/1.1 204 No Content
```

**에러 응답**

| 상황 | HTTP 상태 | 에러 코드 |
|------|-----------|-----------|
| 수강 내역이 없거나 본인 것이 아님 | 404 | ENROLLMENT_NOT_FOUND |

---

## 6. 시간표 스케줄 형식

강좌의 시간 정보는 다음 형식의 문자열 배열로 반환됩니다:

```
"{요일} {시작시간}-{종료시간}"
```

예시:
- `"월 09:00-11:50"` → 월요일 1~3교시 (3학점)
- `"화 14:00-14:50"` → 화요일 6교시 (1학점)
- `["수 09:00-10:50", "금 09:00-09:50"]` → 수요일 1~2교시 + 금요일 1교시 (3학점, 2일 분산)

교시-시간 매핑:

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

**시간표 문자열 생성 규칙**
- 같은 요일에 연속된 교시들은 하나의 문자열로 합쳐서 반환됩니다.
- 요일이 다르면 각각 별도의 문자열로 반환됩니다.
