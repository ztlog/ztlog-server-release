# ERD-DIAGRAM.md — 데이터베이스 구조

> 물리적 FK 제약 없음. 참조 무결성은 애플리케이션(JPA) 레이어에서 관리.
> `BaseTimeEntity` 상속 테이블은 `INP_DTTM`, `UPD_DTTM` 컬럼을 공통으로 가짐.
> 전체 DDL은 `sql/setup.sql`(여러 번 실행해도 안전). `sql/rollback.sql`은 테이블을 데이터와 함께 모두 삭제한다.

---

## 테이블 목록

| 테이블 | 엔티티 클래스 | 설명 |
|---|---|---|
| `user_mst` | `User` | 관리자 계정 |
| `cate_mst` | `Category` | 카테고리 (계층형 자기참조) |
| `contents_mst` | `Content` | 게시글 메타데이터 |
| `contents_dtl` | `ContentDetail` | 게시글 본문 (`@MapsId`) |
| `tags_mst` | `Tag` | 태그 마스터 |
| `contents_tags` | `ContentTag` | 게시글-태그 N:M 매핑 |
| `file_mst` | `File` | 첨부 파일 이력 |
| `contents_view_stats` | — (MyBatis) | 게시글 누적 조회수 |
| `contents_daily_stats` | — (MyBatis) | 게시글 일별 조회수 |
| `contents_cmmt_stats` | — (MyBatis) | 게시글 댓글 수 |
| `contents_draft` | `ContentDraft` | 게시글 초안 (발행 시 삭제) |
| `contents_draft_tags` | `ContentDraftTag` | 초안-태그 연결 |
| `noti_mst` | `Noti` | 알림 |

---

## 테이블 상세

### user_mst

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `USER_NO` | BIGINT | PK, AUTO_INCREMENT | 사용자 번호 |
| `USER_ID` | VARCHAR | UNIQUE | 로그인 아이디 |
| `USERNAME` | VARCHAR | | 표시명 |
| `PASSWORD` | VARCHAR | | Pbkdf2 암호화 비밀번호 |
| `GRANT` | VARCHAR | | 권한 (`ADMIN` / `USER`) |
| `STATUS` | VARCHAR(20) | NOT NULL | 계정 상태 (`PENDING` / `ACTIVE`) |
| `INP_DTTM` | DATETIME | | 생성일시 |
| `UPD_DTTM` | DATETIME | | 수정일시 |

---

### cate_mst

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `CATE_NO` | BIGINT | PK, AUTO_INCREMENT | 카테고리 번호 |
| `CATE_NM` | VARCHAR | NOT NULL | 카테고리명 |
| `CATE_DEPTH` | INT | NOT NULL | 계층 깊이 (1: 최상위) |
| `DISP_ORD` | INT | NOT NULL | 표시 순서 |
| `USE_YN` | VARCHAR | | 사용 여부 (`Y` / `N`) |
| `UPPER_CATE_NO` | BIGINT | | 상위 카테고리 번호 (자기참조) |
| `INP_USER` | VARCHAR | | 등록자 |
| `INP_DTTM` | DATETIME | | 생성일시 |
| `UPD_DTTM` | DATETIME | | 수정일시 |

> 자기참조 계층 구조: `UPPER_CATE_NO` → `CATE_NO`

---

### contents_mst

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `CTNT_NO` | BIGINT | PK, AUTO_INCREMENT | 게시글 번호 |
| `CTNT_TITLE` | VARCHAR | NOT NULL | 제목 |
| `CTNT_SUBTITLE` | VARCHAR | NOT NULL | 부제목 |
| `CATE_NO` | BIGINT | | 카테고리 번호 (앱 레벨 참조) |
| `INP_USER` | VARCHAR | NOT NULL | 등록자 |
| `DELETED_YN` | CHAR(1) | | 소프트 삭제 (`Y` / `N`) |
| `INP_DTTM` | DATETIME | | 생성일시 |
| `UPD_DTTM` | DATETIME | | 수정일시 (소프트 삭제 시 삭제일시) |

> `@SoftDelete(columnName = "DELETED_YN")` — 일반 삭제는 `DELETED_YN = 'Y'`, `UPD_DTTM = now()`로 갱신하는 소프트 삭제(휴지통 이동).
> 소프트 삭제 시 태그 연결(`contents_tags`)과 본문(`contents_dtl`)은 복구를 위해 남기고, 조회·집계에서는 `DELETED_YN = 'N'`인 글만 쓴다.
> 물리 삭제는 휴지통의 완전 삭제에서만 하며, 이때 `contents_dtl`·`contents_tags`·`contents_view_stats`·`contents_cmmt_stats`·수정 초안을 함께 지운다. `contents_daily_stats`·`tags_mst`·`file_mst`는 남긴다.
> 삭제한 지 30일이 지난 휴지통 글은 `StatsScheduler`가 매일 05:30에 같은 방식으로 완전 삭제한다(`UPD_DTTM` 기준).

---

### contents_dtl

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `CTNT_NO` | BIGINT | PK (`@MapsId`) | `contents_mst.CTNT_NO` 공유 |
| `CTNT_TITLE` | VARCHAR | NOT NULL | 제목 (마스터와 동기화) |
| `CTNT_BODY` | LONGTEXT | NOT NULL | 본문 내용 |
| `CTNT_PATH` | VARCHAR | | 파일 경로 |
| `CTNT_NAME` | VARCHAR | | 파일명 |
| `CTNT_EXT` | VARCHAR | | 파일 확장자 |
| `INP_USER` | VARCHAR | NOT NULL | 등록자 |

> `@MapsId`: `contents_mst`와 PK를 공유. 1:1 관계이며 별도 JOIN 키 없음.
> 파일(썸네일) 정보는 등록·수정·초안 발행 시 요청 값으로 덮어쓰며, null·빈 문자열은 썸네일 없음으로 보고 null로 저장한다.

---

### tags_mst

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `TAG_NO` | BIGINT | PK, AUTO_INCREMENT | 태그 번호 |
| `TAG_NAME` | VARCHAR | NOT NULL, UNIQUE | 태그명 |
| `INP_DTTM` | DATETIME | | 생성일시 |
| `UPD_DTTM` | DATETIME | | 수정일시 |

---

### contents_tags

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `CTNT_NO` | BIGINT | PK (복합) | 게시글 번호 |
| `TAG_NO` | BIGINT | PK (복합) | 태그 번호 |
| `SORT` | INT | NOT NULL | 태그 표시 순서 |

> `@IdClass(ContentTagPK)` 복합 PK. `@EqualsAndHashCode` 적용으로 컬렉션 비교 보장.

---

### file_mst

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `FILE_NO` | BIGINT | PK, AUTO_INCREMENT | 파일 번호 |
| `FILE_PATH` | VARCHAR | | S3 파일 URL |
| `FILE_NAME` | VARCHAR | | 파일명 |
| `FILE_EXT` | VARCHAR | | 확장자 |
| `CTNT_NO` | VARCHAR | | 연결된 게시글 번호 (앱 레벨 참조) |
| `INP_DTTM` | DATETIME | | 생성일시 |
| `UPD_DTTM` | DATETIME | | 수정일시 |

---

### contents_view_stats

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `CTNT_NO` | BIGINT | PK | 게시글 번호 (앱 레벨 참조) |
| `VIEW_CNT` | BIGINT | NOT NULL | 누적 조회수 |

> 스케줄러로 갱신하지 않는다. `POST /api/v1/stats/views/total` 호출 시 해당 게시글의 작성일~오늘 Google Search Console 클릭수 합계로 갱신한다.

---

### contents_daily_stats

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `STAT_DATE` | DATE | PK (복합) | 통계 날짜 |
| `CTNT_NO` | BIGINT | PK (복합) | 게시글 번호 (앱 레벨 참조) |
| `VIEW_CNT` | INT | NOT NULL | 해당 날짜 조회수 |

> Google Search Console 데이터를 `StatsScheduler`가 수집한다.
> - 매일 02:00: 전날 조회수 저장 (이미 있으면 갱신)
> - 매주 월요일 04:00: 지난 7일 데이터 보정 (없는 행만 추가)

---

### contents_cmmt_stats

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `CTNT_NO` | BIGINT | PK | 게시글 번호 (앱 레벨 참조) |
| `CMMT_CNT` | INT | NOT NULL | 댓글 수 |
| `INP_DTTM` | DATETIME | NOT NULL | 생성일시 |
| `UPD_DTTM` | DATETIME | NOT NULL | 수정일시 |

> `StatsScheduler`가 매일 03:00에 Giscus(GitHub Discussions) 댓글 수를 동기화한다.
> 통계 테이블 3개는 엔티티 없이 MyBatis 매퍼로만 접근한다.

---

### contents_draft

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `DRAFT_NO` | BIGINT | PK, AUTO_INCREMENT | 초안 번호 |
| `CTNT_NO` | BIGINT | | 연결된 게시글 번호 (신규 글 초안이면 NULL, 앱 레벨 참조) |
| `CTNT_TITLE` | VARCHAR(500) | | 제목 |
| `CTNT_SUBTITLE` | VARCHAR(500) | | 부제목 |
| `CTNT_BODY` | LONGTEXT | | 본문 |
| `CATE_NO` | BIGINT | | 카테고리 번호 (앱 레벨 참조) |
| `CTNT_PATH` | VARCHAR(500) | | 파일 경로 |
| `CTNT_NAME` | VARCHAR(300) | | 파일명 |
| `CTNT_EXT` | VARCHAR(20) | | 파일 확장자 |
| `INP_USER` | VARCHAR(100) | NOT NULL | 등록자 |
| `INP_DTTM` | DATETIME | NOT NULL | 생성일시 |
| `UPD_DTTM` | DATETIME | NOT NULL | 수정일시 |

> 임시저장이라 제목·본문·카테고리 없이도 저장된다. 필수값은 발행 시점에 검증한다.
> 발행하면 `contents_mst`/`contents_dtl`로 옮겨지고 초안은 삭제된다. 게시글을 삭제하면 그 글의 수정 초안도 함께 삭제된다.
> 글당 수정 초안은 1개로 제한한다 (코드에서 검증, `idx_ctnt_no`는 UNIQUE 아님).

---

### contents_draft_tags

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `DRAFT_TAG_NO` | BIGINT | PK, AUTO_INCREMENT | 초안-태그 연결 번호 |
| `DRAFT_NO` | BIGINT | NOT NULL | 초안 번호 (앱 레벨 참조) |
| `TAG_NO` | BIGINT | | 태그 번호 (아직 생성 안 된 새 태그명이면 NULL) |
| `TAG_NAME` | VARCHAR(100) | NOT NULL | 태그명 (`TAG_NO`가 없어도 표시용으로 항상 저장) |
| `SORT` | INT | NOT NULL | 태그 표시 순서 |

> 새 태그명은 초안 저장 시 `tags_mst`에 만들지 않고, 발행 시점에 생성(또는 같은 이름 태그 재사용)한다.

---

### noti_mst

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| `NOTI_NO` | BIGINT | PK, AUTO_INCREMENT | 알림 번호 |
| `USER_NO` | BIGINT | NOT NULL | 받는 사용자 번호 (앱 레벨 참조) |
| `NOTI_TYPE` | VARCHAR(20) | NOT NULL | 알림 종류 (`SIGNUP` / `COMMENT` / `BATCH`) |
| `MESSAGE` | VARCHAR(500) | NOT NULL | 알림 메시지 |
| `LINK` | VARCHAR(500) | | 클릭 시 이동할 어드민 경로 |
| `READ_YN` | CHAR(1) | NOT NULL | 읽음 여부 (`Y` / `N`) |
| `INP_DTTM` | DATETIME | NOT NULL | 생성일시 |
| `UPD_DTTM` | DATETIME | NOT NULL | 수정일시 |

> 받는 사용자마다 한 행씩 저장해 읽음 상태를 사용자별로 관리한다. `StatsScheduler`가 매일 05:00에 30일 지난 알림을 삭제한다.

---

## 관계도 (텍스트 ERD)

```
user_mst
  └── (앱 레벨) contents_mst.INP_USER

cate_mst ──┐ (자기참조 계층)
           └── cate_mst.UPPER_CATE_NO

cate_mst ──── contents_mst (CATE_NO, 앱 레벨)

contents_mst (1) ──── (1) contents_dtl   [@MapsId, PK 공유]
contents_mst (1) ──── (N) contents_tags
tags_mst     (1) ──── (N) contents_tags

contents_mst ──── (앱 레벨) file_mst.CTNT_NO

contents_mst (1) ──── (1) contents_view_stats   (CTNT_NO, 앱 레벨)
contents_mst (1) ──── (N) contents_daily_stats  (CTNT_NO, 앱 레벨)
contents_mst (1) ──── (1) contents_cmmt_stats   (CTNT_NO, 앱 레벨)

contents_mst   (1) ──── (0..1) contents_draft  (CTNT_NO, 앱 레벨, 신규 글 초안은 NULL)
cate_mst       ──── contents_draft (CATE_NO, 앱 레벨)
contents_draft (1) ──── (N) contents_draft_tags
tags_mst       (1) ──── (N) contents_draft_tags (TAG_NO, nullable)

user_mst (1) ──── (N) noti_mst (USER_NO, 앱 레벨)
```

---

*작성일: 2026-05-18 / 수정일: 2026-12-17*
