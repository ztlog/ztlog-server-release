-- =============================================================================
-- ZTLOG DB 세팅 스크립트 (MySQL 8.0)
--
-- 사용법: 대상 DB를 먼저 선택한 뒤 실행한다. DB 이름은 스크립트에 고정돼 있지 않다.
--   mysql -u<user> -p --default-character-set=utf8mb4 ztlog     < sql/setup.sql   # local
--   mysql -u<user> -p --default-character-set=utf8mb4 ztlog_dev < sql/setup.sql   # dev
--   mysql -u<user> -p --default-character-set=utf8mb4 ztlog_prd < sql/setup.sql   # prd
--
-- 어떤 상태의 DB에서 실행해도 결과는 아래 1단계 정의와 같아진다. 여러 번 실행해도 안전하다(idempotent).
--   1단계: 없는 테이블 생성 (빈 DB면 여기서 끝)
--   2단계: 기존 테이블 보정 (빠진 컬럼 추가, 타입·길이·NULL·기본값·코멘트·순서·collation 통일)
--   3단계: 빠진 PK·인덱스 추가
--   4단계: 더 이상 쓰지 않는 컬럼·테이블 정리
--
-- 주의
--   - 기존 데이터가 새 정의를 어기면(길이 초과, NULL, 중복) STRICT 모드에서 해당 ALTER가 오류로 멈춘다.
--     운영 DB는 실행 전에 백업하고, 필요하면 아래 쿼리로 먼저 확인한다.
--       SELECT USER_ID, COUNT(*) FROM user_mst GROUP BY USER_ID HAVING COUNT(*) > 1;
--       SELECT TAG_NAME, COUNT(*) FROM tags_mst GROUP BY TAG_NAME HAVING COUNT(*) > 1;
--   - 4단계는 컬럼·테이블을 삭제한다(데이터 복구 불가).
--   - DB 레벨 FK는 두지 않는다. 참조 무결성은 애플리케이션(JPA)에서 보장한다.
-- =============================================================================

SET NAMES utf8mb4;

-- #############################################################################
-- 1단계: 테이블 생성
-- #############################################################################

-- =============================================================================
-- 1. user_mst (사용자)
-- =============================================================================
CREATE TABLE IF NOT EXISTS user_mst
(
    USER_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '사용자 번호',
    USER_ID   VARCHAR(100) NOT NULL COMMENT '사용자 ID',
    USERNAME  VARCHAR(100) NOT NULL COMMENT '사용자명',
    PASSWORD  VARCHAR(300) NOT NULL COMMENT '암호화된 비밀번호',
    `GRANT`   VARCHAR(50)  NOT NULL COMMENT '권한 (ROLE_ADMIN 등)',
    STATUS    VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT '계정 상태 (PENDING/ACTIVE)',
    INP_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (USER_NO),
    UNIQUE KEY uq_user_id (USER_ID)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '사용자 마스터';

-- =============================================================================
-- 2. cate_mst (카테고리)
-- =============================================================================
CREATE TABLE IF NOT EXISTS cate_mst
(
    CATE_NO       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '카테고리 번호',
    CATE_NM       VARCHAR(100) NOT NULL COMMENT '카테고리명',
    CATE_DEPTH    INT          NOT NULL COMMENT '카테고리 깊이 (1: 최상위)',
    DISP_ORD      INT          NOT NULL DEFAULT 0 COMMENT '표시 순서',
    USE_YN        CHAR(1)      NOT NULL DEFAULT 'Y' COMMENT '사용 여부 (Y/N)',
    INP_USER      VARCHAR(100) NULL COMMENT '등록자',
    UPPER_CATE_NO BIGINT       NULL COMMENT '상위 카테고리 번호 (self-ref)',
    INP_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (CATE_NO),
    KEY idx_upper_cate_no (UPPER_CATE_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '카테고리 마스터';

-- =============================================================================
-- 3. tags_mst (태그)
-- =============================================================================
CREATE TABLE IF NOT EXISTS tags_mst
(
    TAG_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '태그 번호',
    TAG_NAME VARCHAR(100) NOT NULL COMMENT '태그명',
    INP_DTTM DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (TAG_NO),
    UNIQUE KEY uq_tag_name (TAG_NAME)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '태그 마스터';

-- =============================================================================
-- 4. contents_mst (게시물)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_mst
(
    CTNT_NO      BIGINT        NOT NULL AUTO_INCREMENT COMMENT '게시물 번호',
    CTNT_TITLE   VARCHAR(500)  NOT NULL COMMENT '게시물 제목',
    CTNT_SUBTITLE VARCHAR(500) NOT NULL COMMENT '게시물 부제목',
    CATE_NO      BIGINT        NULL COMMENT '카테고리 번호',
    INP_USER     VARCHAR(100)  NOT NULL COMMENT '등록자',
    DELETED_YN   CHAR(1)       NOT NULL DEFAULT 'N' COMMENT '삭제 여부 (Y/N, Hibernate SoftDelete)',
    INP_DTTM     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (CTNT_NO),
    KEY idx_cate_no (CATE_NO),
    KEY idx_deleted_yn (DELETED_YN)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '게시물 마스터';

-- =============================================================================
-- 5. contents_dtl (게시물 상세)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_dtl
(
    CTNT_NO    BIGINT       NOT NULL COMMENT '게시물 번호 (PK, FK → contents_mst)',
    CTNT_TITLE VARCHAR(500) NOT NULL COMMENT '게시물 제목',
    CTNT_BODY  LONGTEXT     NOT NULL COMMENT '게시물 본문',
    CTNT_PATH  VARCHAR(500) NULL COMMENT '파일 경로',
    CTNT_NAME  VARCHAR(300) NULL COMMENT '파일명',
    CTNT_EXT   VARCHAR(20)  NULL COMMENT '파일 확장자',
    INP_USER   VARCHAR(100) NOT NULL COMMENT '등록자',
    PRIMARY KEY (CTNT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '게시물 상세 (1:1 with contents_mst via @MapsId)';

-- =============================================================================
-- 6. contents_tags (게시물-태그 연결)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_tags
(
    TAG_NO  BIGINT NOT NULL COMMENT '태그 번호 (FK → tags_mst)',
    CTNT_NO BIGINT NOT NULL COMMENT '게시물 번호 (FK → contents_mst)',
    SORT    INT    NOT NULL DEFAULT 0 COMMENT '태그 표시 순서',
    PRIMARY KEY (TAG_NO, CTNT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '게시물-태그 연결 (N:M)';

-- =============================================================================
-- 7. file_mst (파일)
-- =============================================================================
CREATE TABLE IF NOT EXISTS file_mst
(
    FILE_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '파일 번호',
    FILE_PATH VARCHAR(500) NULL COMMENT 'S3 파일 URL',
    FILE_NAME VARCHAR(300) NULL COMMENT '파일명',
    FILE_EXT  VARCHAR(20)  NULL COMMENT '파일 확장자',
    CTNT_NO   VARCHAR(50)  NULL COMMENT '연결된 게시물 번호',
    INP_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (FILE_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '파일 마스터 (S3 업로드 파일)';

-- =============================================================================
-- 8. contents_view_stats (게시물 누적 조회수)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_view_stats
(
    CTNT_NO  BIGINT NOT NULL COMMENT '게시물 번호 (PK, FK → contents_mst)',
    VIEW_CNT BIGINT NOT NULL DEFAULT 0 COMMENT '누적 조회수',
    PRIMARY KEY (CTNT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '게시물 누적 조회수 통계';

-- =============================================================================
-- 9. contents_daily_stats (일별 조회수)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_daily_stats
(
    STAT_DATE DATE   NOT NULL COMMENT '통계 날짜',
    CTNT_NO   BIGINT NOT NULL COMMENT '게시물 번호 (FK → contents_mst)',
    VIEW_CNT  INT    NOT NULL DEFAULT 0 COMMENT '해당 날짜 조회수',
    PRIMARY KEY (STAT_DATE, CTNT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '일별 게시물 조회수 통계 (Google Search Console 기반)';

-- =============================================================================
-- 10. contents_cmmt_stats (게시물 댓글수)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_cmmt_stats
(
    CTNT_NO  BIGINT   NOT NULL COMMENT '게시물 번호 (PK, FK → contents_mst)',
    CMMT_CNT INT      NOT NULL DEFAULT 0 COMMENT '댓글 수 (Giscus 기반)',
    INP_DTTM DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (CTNT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '게시물 댓글수 통계 (Giscus/GitHub Discussions 기반)';

-- =============================================================================
-- 11. contents_draft (게시물 초안)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_draft
(
    DRAFT_NO      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '초안 번호',
    CTNT_NO       BIGINT       NULL COMMENT '연결된 발행글 번호 (신규 글 초안이면 NULL, FK 없음)',
    CTNT_TITLE    VARCHAR(500) NULL COMMENT '초안 제목',
    CTNT_SUBTITLE VARCHAR(500) NULL COMMENT '초안 부제목',
    CTNT_BODY     LONGTEXT     NULL COMMENT '초안 본문',
    CATE_NO       BIGINT       NULL COMMENT '카테고리 번호',
    CTNT_PATH     VARCHAR(500) NULL COMMENT '파일 경로',
    CTNT_NAME     VARCHAR(300) NULL COMMENT '파일명',
    CTNT_EXT      VARCHAR(20)  NULL COMMENT '파일 확장자',
    INP_USER      VARCHAR(100) NOT NULL COMMENT '등록자',
    INP_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (DRAFT_NO),
    KEY idx_ctnt_no (CTNT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '게시물 초안 (발행본과 분리 관리, 발행 완료 시 삭제)';

-- =============================================================================
-- 12. contents_draft_tags (초안-태그 연결)
-- =============================================================================
CREATE TABLE IF NOT EXISTS contents_draft_tags
(
    DRAFT_TAG_NO BIGINT       NOT NULL AUTO_INCREMENT COMMENT '초안-태그 연결 번호',
    DRAFT_NO     BIGINT       NOT NULL COMMENT '초안 번호 (FK → contents_draft)',
    TAG_NO       BIGINT       NULL COMMENT '태그 번호 (FK → tags_mst, 아직 생성 안 된 새 태그명이면 NULL)',
    TAG_NAME     VARCHAR(100) NOT NULL COMMENT '태그명 (TAG_NO 미확정 상태에서도 표시용으로 항상 저장)',
    SORT         INT          NOT NULL DEFAULT 0 COMMENT '태그 표시 순서',
    PRIMARY KEY (DRAFT_TAG_NO),
    KEY idx_draft_no (DRAFT_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '초안-태그 연결 (N:M, 초안 저장 시점엔 새 태그를 tags_mst에 생성하지 않으므로 TAG_NO는 nullable)';

-- =============================================================================
-- 13. noti_mst (알림)
-- =============================================================================
CREATE TABLE IF NOT EXISTS noti_mst
(
    NOTI_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '알림 번호',
    USER_NO   BIGINT       NOT NULL COMMENT '받는 사용자 번호 (FK 없음)',
    NOTI_TYPE VARCHAR(20)  NOT NULL COMMENT '알림 종류 (SIGNUP/COMMENT/BATCH)',
    MESSAGE   VARCHAR(500) NOT NULL COMMENT '알림 메시지',
    LINK      VARCHAR(500) NULL COMMENT '알림 클릭 시 이동할 어드민 경로',
    READ_YN   CHAR(1)      NOT NULL DEFAULT 'N' COMMENT '읽음 여부 (Y/N)',
    INP_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    UPD_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    PRIMARY KEY (NOTI_NO),
    KEY idx_user_no (USER_NO)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '알림 (받는 사용자별로 저장, 30일 지나면 삭제)';

-- #############################################################################
-- 2단계: 기존 테이블 보정
--   (1단계에서 새로 만든 테이블에는 변화 없음)
-- #############################################################################

-- 2-1. 나중에 추가된 컬럼: 없으면 추가
--   user_mst.STATUS (회원가입 승인 기능, 기존 사용자는 'ACTIVE')
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_mst' AND COLUMN_NAME = 'STATUS') = 0,
               'ALTER TABLE user_mst ADD COLUMN STATUS VARCHAR(20) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''계정 상태 (PENDING/ACTIVE)'' AFTER `GRANT`',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2-2. 문자셋·collation 통일 (utf8mb4 / utf8mb4_unicode_ci)
ALTER TABLE user_mst CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE cate_mst CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE tags_mst CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_mst CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_dtl CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_tags CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE file_mst CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_view_stats CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_daily_stats CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_cmmt_stats CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_draft CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE contents_draft_tags CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE noti_mst CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2-3. 컬럼·테이블 정의를 1단계와 동일하게 맞춤 (타입·길이·NULL·기본값·코멘트·순서)

ALTER TABLE user_mst
    MODIFY COLUMN USER_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '사용자 번호' FIRST,
    MODIFY COLUMN USER_ID   VARCHAR(100) NOT NULL COMMENT '사용자 ID' AFTER `USER_NO`,
    MODIFY COLUMN USERNAME  VARCHAR(100) NOT NULL COMMENT '사용자명' AFTER `USER_ID`,
    MODIFY COLUMN PASSWORD  VARCHAR(300) NOT NULL COMMENT '암호화된 비밀번호' AFTER `USERNAME`,
    MODIFY COLUMN `GRANT`   VARCHAR(50)  NOT NULL COMMENT '권한 (ROLE_ADMIN 등)' AFTER `PASSWORD`,
    MODIFY COLUMN STATUS    VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT '계정 상태 (PENDING/ACTIVE)' AFTER `GRANT`,
    MODIFY COLUMN INP_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `STATUS`,
    MODIFY COLUMN UPD_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '사용자 마스터';

ALTER TABLE cate_mst
    MODIFY COLUMN CATE_NO       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '카테고리 번호' FIRST,
    MODIFY COLUMN CATE_NM       VARCHAR(100) NOT NULL COMMENT '카테고리명' AFTER `CATE_NO`,
    MODIFY COLUMN CATE_DEPTH    INT          NOT NULL COMMENT '카테고리 깊이 (1: 최상위)' AFTER `CATE_NM`,
    MODIFY COLUMN DISP_ORD      INT          NOT NULL DEFAULT 0 COMMENT '표시 순서' AFTER `CATE_DEPTH`,
    MODIFY COLUMN USE_YN        CHAR(1)      NOT NULL DEFAULT 'Y' COMMENT '사용 여부 (Y/N)' AFTER `DISP_ORD`,
    MODIFY COLUMN INP_USER      VARCHAR(100) NULL COMMENT '등록자' AFTER `USE_YN`,
    MODIFY COLUMN UPPER_CATE_NO BIGINT       NULL COMMENT '상위 카테고리 번호 (self-ref)' AFTER `INP_USER`,
    MODIFY COLUMN INP_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `UPPER_CATE_NO`,
    MODIFY COLUMN UPD_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '카테고리 마스터';

ALTER TABLE tags_mst
    MODIFY COLUMN TAG_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '태그 번호' FIRST,
    MODIFY COLUMN TAG_NAME VARCHAR(100) NOT NULL COMMENT '태그명' AFTER `TAG_NO`,
    MODIFY COLUMN INP_DTTM DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `TAG_NAME`,
    MODIFY COLUMN UPD_DTTM DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '태그 마스터';

ALTER TABLE contents_mst
    MODIFY COLUMN CTNT_NO      BIGINT        NOT NULL AUTO_INCREMENT COMMENT '게시물 번호' FIRST,
    MODIFY COLUMN CTNT_TITLE   VARCHAR(500)  NOT NULL COMMENT '게시물 제목' AFTER `CTNT_NO`,
    MODIFY COLUMN CTNT_SUBTITLE VARCHAR(500) NOT NULL COMMENT '게시물 부제목' AFTER `CTNT_TITLE`,
    MODIFY COLUMN CATE_NO      BIGINT        NULL COMMENT '카테고리 번호' AFTER `CTNT_SUBTITLE`,
    MODIFY COLUMN INP_USER     VARCHAR(100)  NOT NULL COMMENT '등록자' AFTER `CATE_NO`,
    MODIFY COLUMN DELETED_YN   CHAR(1)       NOT NULL DEFAULT 'N' COMMENT '삭제 여부 (Y/N, Hibernate SoftDelete)' AFTER `INP_USER`,
    MODIFY COLUMN INP_DTTM     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `DELETED_YN`,
    MODIFY COLUMN UPD_DTTM     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '게시물 마스터';

ALTER TABLE contents_dtl
    MODIFY COLUMN CTNT_NO    BIGINT       NOT NULL COMMENT '게시물 번호 (PK, FK → contents_mst)' FIRST,
    MODIFY COLUMN CTNT_TITLE VARCHAR(500) NOT NULL COMMENT '게시물 제목' AFTER `CTNT_NO`,
    MODIFY COLUMN CTNT_BODY  LONGTEXT     NOT NULL COMMENT '게시물 본문' AFTER `CTNT_TITLE`,
    MODIFY COLUMN CTNT_PATH  VARCHAR(500) NULL COMMENT '파일 경로' AFTER `CTNT_BODY`,
    MODIFY COLUMN CTNT_NAME  VARCHAR(300) NULL COMMENT '파일명' AFTER `CTNT_PATH`,
    MODIFY COLUMN CTNT_EXT   VARCHAR(20)  NULL COMMENT '파일 확장자' AFTER `CTNT_NAME`,
    MODIFY COLUMN INP_USER   VARCHAR(100) NOT NULL COMMENT '등록자' AFTER `CTNT_EXT`,
    COMMENT = '게시물 상세 (1:1 with contents_mst via @MapsId)';

ALTER TABLE contents_tags
    MODIFY COLUMN TAG_NO  BIGINT NOT NULL COMMENT '태그 번호 (FK → tags_mst)' FIRST,
    MODIFY COLUMN CTNT_NO BIGINT NOT NULL COMMENT '게시물 번호 (FK → contents_mst)' AFTER `TAG_NO`,
    MODIFY COLUMN SORT    INT    NOT NULL DEFAULT 0 COMMENT '태그 표시 순서' AFTER `CTNT_NO`,
    COMMENT = '게시물-태그 연결 (N:M)';

ALTER TABLE file_mst
    MODIFY COLUMN FILE_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '파일 번호' FIRST,
    MODIFY COLUMN FILE_PATH VARCHAR(500) NULL COMMENT 'S3 파일 URL' AFTER `FILE_NO`,
    MODIFY COLUMN FILE_NAME VARCHAR(300) NULL COMMENT '파일명' AFTER `FILE_PATH`,
    MODIFY COLUMN FILE_EXT  VARCHAR(20)  NULL COMMENT '파일 확장자' AFTER `FILE_NAME`,
    MODIFY COLUMN CTNT_NO   VARCHAR(50)  NULL COMMENT '연결된 게시물 번호' AFTER `FILE_EXT`,
    MODIFY COLUMN INP_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `CTNT_NO`,
    MODIFY COLUMN UPD_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '파일 마스터 (S3 업로드 파일)';

ALTER TABLE contents_view_stats
    MODIFY COLUMN CTNT_NO  BIGINT NOT NULL COMMENT '게시물 번호 (PK, FK → contents_mst)' FIRST,
    MODIFY COLUMN VIEW_CNT BIGINT NOT NULL DEFAULT 0 COMMENT '누적 조회수' AFTER `CTNT_NO`,
    COMMENT = '게시물 누적 조회수 통계';

ALTER TABLE contents_daily_stats
    MODIFY COLUMN STAT_DATE DATE   NOT NULL COMMENT '통계 날짜' FIRST,
    MODIFY COLUMN CTNT_NO   BIGINT NOT NULL COMMENT '게시물 번호 (FK → contents_mst)' AFTER `STAT_DATE`,
    MODIFY COLUMN VIEW_CNT  INT    NOT NULL DEFAULT 0 COMMENT '해당 날짜 조회수' AFTER `CTNT_NO`,
    COMMENT = '일별 게시물 조회수 통계 (Google Search Console 기반)';

ALTER TABLE contents_cmmt_stats
    MODIFY COLUMN CTNT_NO  BIGINT   NOT NULL COMMENT '게시물 번호 (PK, FK → contents_mst)' FIRST,
    MODIFY COLUMN CMMT_CNT INT      NOT NULL DEFAULT 0 COMMENT '댓글 수 (Giscus 기반)' AFTER `CTNT_NO`,
    MODIFY COLUMN INP_DTTM DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `CMMT_CNT`,
    MODIFY COLUMN UPD_DTTM DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '게시물 댓글수 통계 (Giscus/GitHub Discussions 기반)';

ALTER TABLE contents_draft
    MODIFY COLUMN DRAFT_NO      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '초안 번호' FIRST,
    MODIFY COLUMN CTNT_NO       BIGINT       NULL COMMENT '연결된 발행글 번호 (신규 글 초안이면 NULL, FK 없음)' AFTER `DRAFT_NO`,
    MODIFY COLUMN CTNT_TITLE    VARCHAR(500) NULL COMMENT '초안 제목' AFTER `CTNT_NO`,
    MODIFY COLUMN CTNT_SUBTITLE VARCHAR(500) NULL COMMENT '초안 부제목' AFTER `CTNT_TITLE`,
    MODIFY COLUMN CTNT_BODY     LONGTEXT     NULL COMMENT '초안 본문' AFTER `CTNT_SUBTITLE`,
    MODIFY COLUMN CATE_NO       BIGINT       NULL COMMENT '카테고리 번호' AFTER `CTNT_BODY`,
    MODIFY COLUMN CTNT_PATH     VARCHAR(500) NULL COMMENT '파일 경로' AFTER `CATE_NO`,
    MODIFY COLUMN CTNT_NAME     VARCHAR(300) NULL COMMENT '파일명' AFTER `CTNT_PATH`,
    MODIFY COLUMN CTNT_EXT      VARCHAR(20)  NULL COMMENT '파일 확장자' AFTER `CTNT_NAME`,
    MODIFY COLUMN INP_USER      VARCHAR(100) NOT NULL COMMENT '등록자' AFTER `CTNT_EXT`,
    MODIFY COLUMN INP_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `INP_USER`,
    MODIFY COLUMN UPD_DTTM      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '게시물 초안 (발행본과 분리 관리, 발행 완료 시 삭제)';

ALTER TABLE contents_draft_tags
    MODIFY COLUMN DRAFT_TAG_NO BIGINT       NOT NULL AUTO_INCREMENT COMMENT '초안-태그 연결 번호' FIRST,
    MODIFY COLUMN DRAFT_NO     BIGINT       NOT NULL COMMENT '초안 번호 (FK → contents_draft)' AFTER `DRAFT_TAG_NO`,
    MODIFY COLUMN TAG_NO       BIGINT       NULL COMMENT '태그 번호 (FK → tags_mst, 아직 생성 안 된 새 태그명이면 NULL)' AFTER `DRAFT_NO`,
    MODIFY COLUMN TAG_NAME     VARCHAR(100) NOT NULL COMMENT '태그명 (TAG_NO 미확정 상태에서도 표시용으로 항상 저장)' AFTER `TAG_NO`,
    MODIFY COLUMN SORT         INT          NOT NULL DEFAULT 0 COMMENT '태그 표시 순서' AFTER `TAG_NAME`,
    COMMENT = '초안-태그 연결 (N:M, 초안 저장 시점엔 새 태그를 tags_mst에 생성하지 않으므로 TAG_NO는 nullable)';

ALTER TABLE noti_mst
    MODIFY COLUMN NOTI_NO   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '알림 번호' FIRST,
    MODIFY COLUMN USER_NO   BIGINT       NOT NULL COMMENT '받는 사용자 번호 (FK 없음)' AFTER `NOTI_NO`,
    MODIFY COLUMN NOTI_TYPE VARCHAR(20)  NOT NULL COMMENT '알림 종류 (SIGNUP/COMMENT/BATCH)' AFTER `USER_NO`,
    MODIFY COLUMN MESSAGE   VARCHAR(500) NOT NULL COMMENT '알림 메시지' AFTER `NOTI_TYPE`,
    MODIFY COLUMN LINK      VARCHAR(500) NULL COMMENT '알림 클릭 시 이동할 어드민 경로' AFTER `MESSAGE`,
    MODIFY COLUMN READ_YN   CHAR(1)      NOT NULL DEFAULT 'N' COMMENT '읽음 여부 (Y/N)' AFTER `LINK`,
    MODIFY COLUMN INP_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시' AFTER `READ_YN`,
    MODIFY COLUMN UPD_DTTM  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시' AFTER `INP_DTTM`,
    COMMENT = '알림 (받는 사용자별로 저장, 30일 지나면 삭제)';

-- #############################################################################
-- 3단계: 빠진 PK·인덱스 추가
-- #############################################################################

-- 3-1. PK가 없는 테이블에 PK 추가
-- user_mst
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_mst' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE user_mst ADD PRIMARY KEY (USER_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- cate_mst
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cate_mst' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE cate_mst ADD PRIMARY KEY (CATE_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- tags_mst
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tags_mst' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE tags_mst ADD PRIMARY KEY (TAG_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_mst
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_mst' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_mst ADD PRIMARY KEY (CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_dtl
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_dtl' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_dtl ADD PRIMARY KEY (CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_tags
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_tags' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_tags ADD PRIMARY KEY (TAG_NO, CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- file_mst
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'file_mst' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE file_mst ADD PRIMARY KEY (FILE_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_view_stats
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_view_stats' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_view_stats ADD PRIMARY KEY (CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_daily_stats
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_daily_stats' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_daily_stats ADD PRIMARY KEY (STAT_DATE, CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_cmmt_stats
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_cmmt_stats' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_cmmt_stats ADD PRIMARY KEY (CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_draft
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_draft' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_draft ADD PRIMARY KEY (DRAFT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_draft_tags
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_draft_tags' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE contents_draft_tags ADD PRIMARY KEY (DRAFT_TAG_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- noti_mst
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'noti_mst' AND CONSTRAINT_TYPE = 'PRIMARY KEY') = 0,
               'ALTER TABLE noti_mst ADD PRIMARY KEY (NOTI_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3-2. 인덱스 추가
-- user_mst.uq_user_id
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_mst' AND INDEX_NAME = 'uq_user_id') = 0,
               'ALTER TABLE user_mst ADD UNIQUE KEY uq_user_id (USER_ID)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- cate_mst.idx_upper_cate_no
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cate_mst' AND INDEX_NAME = 'idx_upper_cate_no') = 0,
               'ALTER TABLE cate_mst ADD KEY idx_upper_cate_no (UPPER_CATE_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- tags_mst.uq_tag_name
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tags_mst' AND INDEX_NAME = 'uq_tag_name') = 0,
               'ALTER TABLE tags_mst ADD UNIQUE KEY uq_tag_name (TAG_NAME)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_mst.idx_cate_no
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_mst' AND INDEX_NAME = 'idx_cate_no') = 0,
               'ALTER TABLE contents_mst ADD KEY idx_cate_no (CATE_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_mst.idx_deleted_yn
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_mst' AND INDEX_NAME = 'idx_deleted_yn') = 0,
               'ALTER TABLE contents_mst ADD KEY idx_deleted_yn (DELETED_YN)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_draft.idx_ctnt_no
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_draft' AND INDEX_NAME = 'idx_ctnt_no') = 0,
               'ALTER TABLE contents_draft ADD KEY idx_ctnt_no (CTNT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_draft_tags.idx_draft_no
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_draft_tags' AND INDEX_NAME = 'idx_draft_no') = 0,
               'ALTER TABLE contents_draft_tags ADD KEY idx_draft_no (DRAFT_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- noti_mst.idx_user_no
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'noti_mst' AND INDEX_NAME = 'idx_user_no') = 0,
               'ALTER TABLE noti_mst ADD KEY idx_user_no (USER_NO)',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- #############################################################################
-- 4단계: 더 이상 쓰지 않는 컬럼·테이블 정리
--   2026-03 통계 기능 개발 중 만들었다가 현재 테이블로 대체된 것들. 코드에서 참조하지 않음.
-- #############################################################################

-- 4-1. 컬럼
-- contents_daily_stats.CMMT_CNT
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_daily_stats' AND COLUMN_NAME = 'CMMT_CNT') > 0,
               'ALTER TABLE contents_daily_stats DROP COLUMN `CMMT_CNT`',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_view_stats.INP_DTTM
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_view_stats' AND COLUMN_NAME = 'INP_DTTM') > 0,
               'ALTER TABLE contents_view_stats DROP COLUMN `INP_DTTM`',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- contents_view_stats.UPD_DTTM
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contents_view_stats' AND COLUMN_NAME = 'UPD_DTTM') > 0,
               'ALTER TABLE contents_view_stats DROP COLUMN `UPD_DTTM`',
               'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4-2. 테이블
--   contents_reply_stats → contents_cmmt_stats 로 대체
--   contents_view_log, contents_views_log → contents_daily_stats (Google Search Console) 로 대체
DROP TABLE IF EXISTS contents_reply_stats;
DROP TABLE IF EXISTS contents_view_log;
DROP TABLE IF EXISTS contents_views_log;
