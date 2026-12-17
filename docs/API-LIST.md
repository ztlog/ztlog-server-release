# API-LIST.md — API 엔드포인트 목록

> **인증**: `🔒` 표시 엔드포인트는 JWT Bearer 토큰 필요  
> Admin base URL: `http://localhost:8089/admin`  
> API base URL: `http://localhost:8086/front`

---

## Admin 서비스 (`ztlog-admin`, port 8089)

### 유저 (`/api/v1/user`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/user/info` | 🔒 | 어드민 정보 조회 |
| `POST` | `/api/v1/user/signup` | - | 회원가입 |
| `POST` | `/api/v1/user/login` | - | 로그인 → JWT 토큰 반환 |
| `POST` | `/api/v1/user/logout` | 🔒 | 로그아웃 |
| `GET` | `/api/v1/user/pending` | 🔒 ADMIN | 승인 대기(PENDING) 사용자 목록 조회 |
| `PATCH` | `/api/v1/user/{userNo}/approve` | 🔒 ADMIN | 회원가입 승인 (PENDING → ACTIVE) |
| `DELETE` | `/api/v1/user/{userNo}/reject` | 🔒 ADMIN | 회원가입 거절 |
| `GET` | `/api/v1/user/list` | 🔒 | 승인된 사용자 목록 조회 |
| `PATCH` | `/api/v1/user/{userNo}/grant` | 🔒 | 사용자 권한 변경 |
| `PATCH` | `/api/v1/user/password` | 🔒 | 비밀번호 변경 (현재 비밀번호 확인) |
| `DELETE` | `/api/v1/user/withdraw` | 🔒 | 회원탈퇴 |

---

### 컨텐츠 (`/api/v1/contents`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/contents` | 🔒 | 컨텐츠 목록 조회 (`?page=1&cateNo=&tagNo=&deleted=`) |
| `GET` | `/api/v1/contents/{ctntNo}` | 🔒 | 컨텐츠 상세 조회 |
| `GET` | `/api/v1/contents/search` | 🔒 | 컨텐츠 검색 (`?type=&param=&page=1&cateNo=&tagNo=`) |
| `POST` | `/api/v1/contents` | 🔒 | 컨텐츠 등록 |
| `PUT` | `/api/v1/contents` | 🔒 | 컨텐츠 수정 |
| `DELETE` | `/api/v1/contents/{ctntNo}` | 🔒 | 컨텐츠 삭제 (소프트 삭제) |
| `PATCH` | `/api/v1/contents/{ctntNo}/restore` | 🔒 | 컨텐츠 복구 (`?cateNo=`) |
| `DELETE` | `/api/v1/contents/{ctntNo}/permanent` | 🔒 | 컨텐츠 완전 삭제 |

**검색 타입 (`type`)**: `TITLE` / `TITLE_CONTENT` / `CONTENT` / `TAG`

---

### 컨텐츠 초안 (`/api/v1/contents/drafts`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/contents/drafts` | 🔒 | 초안 목록 조회 (`?type=NEW\|EDIT&page=1`) |
| `GET` | `/api/v1/contents/drafts/{draftNo}` | 🔒 | 초안 상세 조회 |
| `POST` | `/api/v1/contents/drafts` | 🔒 | 초안 생성 (임시저장) — `ctntNo` 없으면 신규 글 초안, 있으면 발행글 수정 초안 (글당 수정 초안 1개, 이미 있으면 400). 응답 `data`에 생성된 `draftNo` |
| `PUT` | `/api/v1/contents/drafts` | 🔒 | 초안 수정 (같은 `draftNo`로 덮어쓰기) |
| `DELETE` | `/api/v1/contents/drafts/{draftNo}` | 🔒 | 초안 삭제 (물리 삭제) |
| `POST` | `/api/v1/contents/drafts/{draftNo}/publish` | 🔒 | 초안 발행 — `ctntNo` 없으면 신규 발행, 있으면 기존 글 덮어쓰기. 발행 후 초안 삭제 |

**초안 유형 (`type`)**: `NEW` (신규 글 초안) / `EDIT` (발행글 수정 초안)  
초안 저장 시 필수값 검증 없음(미완성 저장 허용). 발행 시 제목·본문·카테고리 필수. 새 태그명은 발행 시점에 생성됨.

---

### 카테고리 (`/api/v1/categories`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/categories` | 🔒 | 카테고리 목록 조회 |
| `GET` | `/api/v1/categories/{cateNo}` | 🔒 | 카테고리 상세 조회 |
| `POST` | `/api/v1/categories` | 🔒 | 카테고리 등록 |
| `PUT` | `/api/v1/categories` | 🔒 | 카테고리 수정 |
| `DELETE` | `/api/v1/categories/{cateNo}` | 🔒 | 카테고리 삭제 |

---

### 태그 (`/api/v1/tags`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/tags` | 🔒 | 태그 목록 조회 (`?page=1`, 페이지당 10건) |
| `GET` | `/api/v1/tags/{tagNo}` | 🔒 | 태그 상세 조회 |
| `POST` | `/api/v1/tags` | 🔒 | 태그 등록 |
| `PUT` | `/api/v1/tags` | 🔒 | 태그 수정 |
| `DELETE` | `/api/v1/tags/{tagNo}` | 🔒 | 태그 삭제 |

---

### 파일 (`/api/v1/file`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `POST` | `/api/v1/file/upload` | 🔒 | 이미지 파일 S3 업로드 (`multipart/form-data`) |

**파라미터**:
- `file` (required): 이미지 파일 (JPEG, PNG, GIF, WebP, 최대 10MB)
- `directory` (optional, default: `images/content`): S3 디렉토리 경로
- `ctntNo` (optional): 연결할 게시글 번호

---

### 대시보드 / 통계

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/main` | 🔒 | 메인 대시보드 통계 조회 |
| `GET` | `/api/v1/stats/daily-growth` | 🔒 | 일별 성장 통계 (`?startDate=&endDate=`, 형식 `yyyy-MM-dd`) |
| `GET` | `/api/v1/stats/comments/current` | 🔒 | 실시간 댓글 통계 현황 |
| `GET` | `/api/v1/stats/views/ranking` | 🔒 | 누적 조회수 랭킹 |
| `POST` | `/api/v1/stats/daily` | 🔒 | 일별 통계 수동 수집 실행 |
| `POST` | `/api/v1/stats/comments/sync` | 🔒 | 실시간 댓글 통계 업데이트 |
| `POST` | `/api/v1/stats/views/total` | 🔒 | 누적 조회수 합산 업데이트 |
| `POST` | `/api/v1/stats/views/raw` | 🔒 | 조회수 로우 데이터 추출 |

---

### 알림 (`/api/v1/noti`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/noti` | 🔒 | 알림 목록 조회 |
| `PATCH` | `/api/v1/noti/{notiNo}/read` | 🔒 | 알림 읽음 처리 |
| `PATCH` | `/api/v1/noti/read` | 🔒 | 알림 전체 읽음 처리 |

---

## API 서비스 (`ztlog-api`, port 8086)

### 유저 (`/api/v1/user`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/user/info` | - | 블로그 운영자 정보 조회 |

---

### 컨텐츠 (`/api/v1/contents`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/contents` | - | 컨텐츠 목록 조회 (`?page=1`) |
| `GET` | `/api/v1/contents/{ctntNo}` | - | 컨텐츠 상세 조회 |
| `GET` | `/api/v1/contents/search` | - | 컨텐츠 검색 (`?type=&param=&page=1`) |

**게시물 목록 항목 필드** (컨텐츠 목록·검색, 카테고리별·태그별 컨텐츠 목록 공통)

| 필드 | 설명 |
|---|---|
| `ctntNo` | 게시물 번호 |
| `title` / `subTitle` | 제목 / 부제목 |
| `category` | 카테고리 (`cateNo`, `cateNm`) |
| `tags` | 태그 목록 |
| `inpUser` | 작성자 |
| `inpDttm` | 작성일시 (`yyyy-MM-dd HH:mm:ss`) |
| `updDttm` | 수정일시 (`yyyy-MM-dd HH:mm:ss`). 본문만 수정하거나 수정 초안을 발행한 경우에도 갱신된다. 블로그 사이트맵 `lastmod`에 사용 |

---

### 카테고리 (`/api/v1/categories`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/categories` | - | 카테고리 목록 조회 |
| `GET` | `/api/v1/categories/{cateNo}` | - | 카테고리별 컨텐츠 목록 (`?page=1`) |

---

### 태그 (`/api/v1/tags`)

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| `GET` | `/api/v1/tags` | - | 태그 목록 조회 |
| `GET` | `/api/v1/tags/{tagNo}` | - | 태그별 컨텐츠 목록 (`?page=1`) |

---

## 공통 응답 형식

```json
{
  "status": 200,
  "code": "SUCCESS",
  "message": "성공입니다.",
  "data": { ... }
}
```

- `status`: HTTP 상태 코드와 같은 값
- `code`: `SUCCESS` 또는 `FAIL`
- 목록 응답의 `data`에는 `count`(현재 페이지 건수), `totalCount`, `totalPages`, `currentPage`, `pageSize`, `hasNext`, `hasPrevious`, `list`가 들어간다.

## 인증 토큰

- 로그인 응답으로 액세스 토큰(10분)과 리프레시 토큰(180일)을 받는다.
- 액세스 토큰이 만료된 요청에 `Refresh` 헤더로 리프레시 토큰을 함께 보내면, 응답 헤더(`Authorization`, `Refresh`)로 새 토큰이 내려오고 요청은 그대로 처리된다.
- 비밀번호를 변경하면 그 전에 발급된 리프레시 토큰으로는 재발급되지 않는다 (다시 로그인 필요).

## 에러 코드

| HTTP | 설명 |
|---|---|
| `200` | 성공 |
| `201` | 생성 성공 |
| `400` | 잘못된 요청 / 유효성 검사 실패 |
| `401` | 인증 실패 (JWT 없음 또는 만료) |
| `403` | 권한 없음 (인증은 됐으나 접근 불가) |
| `404` | 리소스 없음 |
| `405` | 지원하지 않는 HTTP 메서드 |
| `409` | 중복 데이터 (e.g. 이미 존재하는 아이디) |
| `413` | 파일 크기 초과 (최대 10MB) |
| `500` | 서버 내부 오류 |

---

*작성일: 2026-05-18 / 수정일: 2026-12-16*
