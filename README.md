
# ztlog-server-release

개발 블로그의 백엔드 시스템입니다. Spring Boot 기반의 **멀티 모듈 아키텍처**로 설계되었으며, 관리자 설정 및 블로그 콘텐츠 제공을 위한 REST API를 지원합니다.

![Spring](https://img.shields.io/badge/Spring_Boot-3.2.2-6DB33F?style=flat-square&logo=spring&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-007396?style=flat-square&logo=java&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)

---

## 기술 스택 (Tech Stack)

| 분류 | 기술 |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.2.2 |
| Database | MySQL 8.0 |
| ORM | Spring Data JPA + QueryDSL, MyBatis (Hybrid) |
| Security | Spring Security, JWT (JJWT 0.11.5) |
| Build | Gradle (Multi-module) |
| Documentation | Swagger (OpenAPI 3.0) |

---

## 프로젝트 구조 (Project Structure)

```text
ztlog-server-release/
├── ztlog-core/           # 공통 모듈 (no boot JAR)
│   ├── entity/           # JPA 엔티티 (@MapsId, @IdClass 구조)
│   ├── repository/       # QueryDSL 기반 데이터 접근 계층
│   └── common/           # 공통 유틸리티, 예외 계층, 응답 코드
├── ztlog-admin/          # 관리자 서비스 (Port: 8089, context: /admin)
│   ├── controller/       # 게시글·초안·휴지통·카테고리·태그·파일·사용자 관리, 통계, 알림
│   ├── mapper/           # MyBatis 기반 통계/대시보드 쿼리
│   ├── scheduler/        # 통계 수집·알림·휴지통 정리 배치
│   └── config/security/  # JWT 인증 및 권한 제어
└── ztlog-api/            # 사용자 서비스 (Port: 8086, context: /front)
    ├── controller/       # 게시글 조회 및 태그 검색
    └── config/swagger/   # API 명세 자동화 설정
```

### 계층 구조

```
controller → service → repository (core) → entity (core)
```

---

## 데이터베이스 구조 (Database Design)

물리적 외래 키(FK) 제약을 제거하여 유연성을 확보하고, 정합성은 애플리케이션 계층(JPA)에서 관리합니다.

| 테이블 | 설명 |
| --- | --- |
| `user_mst` | 사용자 계정 및 권한 관리 (`ADMIN` / `USER`) |
| `cate_mst` | 카테고리 (계층형 자기참조) |
| `contents_mst` | 게시글 메타데이터 (제목, 부제목 등, 소프트 삭제) |
| `contents_dtl` | 게시글 상세 본문 (`@MapsId`를 통한 마스터 PK 공유) |
| `tags_mst` | 태그 마스터 정보 |
| `contents_tags` | 게시글-태그 다대다(N:M) 매핑 테이블 |
| `file_mst` | 첨부 파일 이력 관리 |
| `contents_view_stats` | 게시글 누적 조회수 (Google Search Console) |
| `contents_daily_stats` | 게시글 일별 조회수 (Google Search Console) |
| `contents_cmmt_stats` | 게시글 댓글 수 (Giscus) |
| `contents_draft` | 게시글 초안 (임시저장, 발행 시 삭제) |
| `contents_draft_tags` | 초안-태그 연결 |
| `noti_mst` | 알림 (받는 사용자별 저장, 30일 보관) |

> 스키마 생성·변경은 `sql/setup.sql`(여러 번 실행해도 안전)로 한다. `sql/rollback.sql`은 테이블을 데이터와 함께 모두 삭제하는 스크립트다.

> 테이블 컬럼 상세 및 관계도 → [docs/ERD-DIAGRAM.md](docs/ERD-DIAGRAM.md)

---

## 빌드 및 실행 (Build & Run)

### Gradle로 실행

```bash
# 전체 빌드
./gradlew build

# 모듈별 빌드
./gradlew :ztlog-api:build
./gradlew :ztlog-admin:build
./gradlew :ztlog-core:build

# 서버 실행
./gradlew :ztlog-admin:bootRun   # 관리자 서비스 (8089)
./gradlew :ztlog-api:bootRun     # 사용자 서비스 (8086)

# 테스트
./gradlew test
./gradlew :ztlog-admin:test
./gradlew :ztlog-api:test

# 클린 빌드
./gradlew clean build
```

### 🐳 Docker 배포 (수동 실행)

**GitHub Actions `Run workflow`로 수동 배포** (push·PR 머지로는 배포되지 않음)
- `dev` 브랜치 선택 → dev 환경 (포트: ADM 9089 / API 9088)
- `main` 브랜치 선택 → prd 환경 (포트: ADM 8089 / API 8088)
- 그 외 브랜치(`develop` 등)를 선택하면 실행되지 않음
- Docker 이미지 빌드 → DockerHub push → EC2 배포

**프로파일**: `local`, `dev`, `prd` (공통 설정은 `common` 프로파일로 관리)

> 배포 절차 상세 → [docs/DEPLOY-MANUAL.md](docs/DEPLOY-MANUAL.md)

---

## API 문서 (API Documentation)

| 서비스 | URL |
| --- | --- |
| Admin Swagger UI | `http://localhost:8089/admin/swagger-ui/index.html` |
| Front Swagger UI | `http://localhost:8086/front/swagger-ui/index.html` |

> 전체 엔드포인트 목록 → [docs/API-LIST.md](docs/API-LIST.md)

---

## 보안 (Security)

### 인증 / 인가

| 항목 | 설명 |
| --- | --- |
| 인증 방식 | JWT Bearer 토큰 (`Authorization` 헤더) |
| 액세스 토큰 | 유효 기간 10분. 만료 시 자동 재발급 (아래 참고) |
| 리프레시 토큰 | 유효 기간 180일. `Refresh` 헤더로 전달. 비밀번호를 변경하면 이전에 발급된 리프레시 토큰은 재발급에 쓸 수 없음 |
| 비밀번호 해시 | `Pbkdf2PasswordEncoder` (PBKDF2WithHmacSHA512, 310,000 iterations) |
| 메서드 권한 | `@EnableMethodSecurity` + `@Secured("ADMIN")` |

### 토큰 자동 재발급 흐름

액세스 토큰이 만료된 요청이 들어오면 `JwtAuthenticationFilter`가 `Refresh` 헤더의 리프레시 토큰을 검증하고, 유효하면 새 토큰을 응답 헤더에 세팅하여 요청을 정상 처리합니다. 리프레시 토큰도 무효한 경우에만 401을 반환합니다.

```
요청 (만료된 액세스 토큰)
  → JwtAuthenticationFilter: EXPIRED_TOKEN 감지
  → Refresh 헤더 검증
  → 성공: 새 Access/Refresh 토큰 응답 헤더 세팅 → 요청 정상 처리
  → 실패: 401 반환
```

리프레시 토큰에는 발급 시점 비밀번호의 지문(`PWF` 클레임, JWT 서명 키로 계산한 HMAC)이 들어 있습니다. 재발급할 때 현재 비밀번호의 지문과 다르거나 지문이 없으면 거부하므로, 비밀번호를 변경하면 기존 리프레시 토큰은 더 이상 쓸 수 없습니다.

### 예외 처리

| HTTP 상태 | 예외 | 처리 클래스 |
| --- | --- | --- |
| 401 | 미인증 / 유효하지 않은 토큰 | `JwtAuthenticationEntryPoint` |
| 403 | 권한 부족 (`@Secured` 실패) | `CustomExceptionHandler` (`AccessDeniedException` 핸들러) |
| 403 | 권한 부족 (필터 단계) | `CustomAuthenticationEntryPoint` (AccessDeniedHandler) |
| 405 | 지원하지 않는 HTTP 메서드 | `CustomExceptionHandler` |
| 413 | 파일 크기 초과 (multipart) | `CustomExceptionHandler` |

### 공개 엔드포인트

`/api/v1/user/login`, `/api/v1/user/signup`, `/main/**`, Swagger 경로 (`/swagger-ui/**`, `/v3/api-docs/**`)

---

## 회원 관리 (User Management)

### 계정 상태 (UserStatus)

| 상태 | 설명 |
| --- | --- |
| `PENDING` | 회원가입 후 관리자 승인 대기 상태 |
| `ACTIVE` | 승인 완료, 정상 로그인 가능 상태 |

### 회원 승인 플로우

```
회원가입 (/signup) → PENDING 상태로 생성
         ↓
관리자 승인 (PATCH /api/v1/user/{userNo}/approve)
         ↓
ACTIVE 상태로 전환 → 로그인 가능
```

미승인 계정(`PENDING`)으로 로그인 시도 시 `DisabledException`이 발생하며, 클라이언트에 승인 대기 안내 메시지가 반환됩니다.

승인할 사용자 번호(`userNo`)는 `GET /api/v1/user/pending`(ADMIN)으로 조회합니다. 가입을 거절하면(`DELETE /api/v1/user/{userNo}/reject`, ADMIN) 승인 대기 계정이 삭제되어 같은 ID로 다시 가입할 수 있습니다.

### 권한 (UserRole)

| 권한 | 설명 |
| --- | --- |
| `ADMIN` | 가입 승인·거절, 승인 대기 목록 조회 가능. 슈퍼유저는 `ADMIN`으로 생성 |
| `USER` | 회원가입으로 만든 계정의 기본 권한 |

- 승인된 사용자 목록: `GET /api/v1/user/list` (로그인한 계정이면 조회 가능)
- 권한 변경: `PATCH /api/v1/user/{userNo}/grant`. 본인 권한은 바꿀 수 없어, `ADMIN` 권한은 다른 계정이 부여해야 합니다.

### 비밀번호 변경

`PATCH /api/v1/user/password`로 현재 비밀번호를 확인한 뒤 새 비밀번호(8~100자)로 변경합니다. 변경 후에는 기존 리프레시 토큰으로 재발급할 수 없어 다시 로그인해야 합니다.

### 슈퍼유저 자동 생성 (SuperUserInitializer)

서버 기동 시 `SuperUserInitializer`가 실행되어, 등록된 슈퍼유저 계정이 없으면 자동으로 생성합니다.

환경 변수로 계정 정보를 주입할 수 있습니다:

```yaml
# application.yml
admin:
  super-user:
    id: ${SUPER_USER_ID}
    password: ${SUPER_USER_PASSWORD}
```

---

## 게시물 삭제 (휴지통)

| 동작 | API | 설명 |
| --- | --- | --- |
| 삭제 | `DELETE /api/v1/contents/{ctntNo}` | 소프트 삭제(`DELETED_YN = 'Y'`). 태그 연결은 복구를 위해 남김 |
| 휴지통 목록 | `GET /api/v1/contents?deleted=true` | 삭제된 글만 삭제일 최신순으로 조회 |
| 복구 | `PATCH /api/v1/contents/{ctntNo}/restore` | 카테고리가 삭제된 글은 `cateNo`로 새 카테고리를 지정해야 복구됨 |
| 완전 삭제 | `DELETE /api/v1/contents/{ctntNo}/permanent` | 휴지통 글만 물리 삭제 |

삭제된 글은 목록·검색·태그·카테고리 글 수·조회수 랭킹·대시보드·댓글 통계에서 제외됩니다(일별 조회수 추이는 방문 기록이라 포함). 휴지통 글이 남은 카테고리는 삭제할 수 없습니다. 휴지통 글은 삭제한 지 30일이 지나면 매일 05:30 배치로 완전 삭제됩니다.

---

## 알림 (Notification)

| 종류 | 생성 시점 | 받는 사람 |
| --- | --- | --- |
| `SIGNUP` | 회원가입 신청 | `ACTIVE`인 `ADMIN` 계정 |
| `COMMENT` | 댓글 수 동기화에서 댓글이 늘어난 게시물 | `ACTIVE` 계정 전부 |
| `BATCH` | 통계 배치 실패 | `ACTIVE` 계정 전부 |

알림은 받는 계정마다 저장되어 읽음 상태를 계정별로 관리하며, 30일이 지나면 매일 05:00 배치로 삭제됩니다.
