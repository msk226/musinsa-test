# 대학교 수강신청 시스템

## 목차
- [기술 스택](#기술-스택)
- [빌드 및 실행](#빌드-및-실행)
- [초기 데이터](#초기-데이터)
- [API 문서](#api-문서)
- [주요 설계 결정](#주요-설계-결정)

## 기술 스택

| 항목 | 기술 |
|------|------|
| 언어 | Java 21 |
| 프레임워크 | Spring Boot 3.5.10 |
| 빌드 | Gradle 8.14 |
| 데이터베이스 | H2 (인메모리) |
| ORM | Spring Data JPA |
| 테스트 | JUnit 5, AssertJ, MockMvc |
| 커버리지 | JaCoCo |

## 빌드 및 실행

### 사전 요구사항

- Java 21 이상

### 빌드

```bash
./gradlew build
```

### 서버 실행

```bash
./gradlew bootRun
```

서버가 시작되면 초기 데이터가 자동 생성됩니다 (약 수 초 소요).

### 접속 정보

| 항목 | URL |
|------|-----|
| API 서버 | http://localhost:8080 |
| 헬스체크 | http://localhost:8080/health |
| H2 콘솔 | http://localhost:8080/h2-console |

H2 콘솔 접속 시: JDBC URL = `jdbc:h2:mem:coursedb`, Username = `sa`, Password = (비워두기)

### 테스트 실행

```bash
./gradlew test
```

커버리지 리포트는 `build/reports/jacoco/test/html/index.html`에서 확인할 수 있습니다.

## 초기 데이터

서버 시작 시 아래 데이터가 자동 생성됩니다:

| 항목 | 수량 |
|------|------|
| 학과 | 13개 |
| 교수 | 126명 |
| 강좌 | 500개 |
| 학생 | 10,000명 |

## API 문서

상세 API 명세는 [docs/API.md](docs/API.md)를 참조하세요.
목록 조회 API는 `page`, `size` 쿼리 파라미터를 사용합니다.

## 주요 설계 결정

- **동시성 제어**: 학생 → 강좌 순서의 비관적 락(`SELECT FOR UPDATE`)으로 정원 초과 및 동일 학생 동시 요청 직렬화
- **인증**: 미구현 (학생 ID를 요청 파라미터로 전달)
- **시간표**: 교시 기반 (`1 ~ 9교시, 월 ~ 금`)

상세 요구사항 분석 및 설계 결정은 [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)를 참조하세요.

<p align="right"><a href="https://hits.sh/github.com/msk226/musinsa-test/"><img alt="방문자 수" src="https://hits.sh/github.com/msk226/musinsa-test.svg?label=%EB%B0%A9%EB%AC%B8%EC%9E%90&amp;color=FF6B6B&amp;labelColor=555555&amp;style=flat-square"></a></p>
