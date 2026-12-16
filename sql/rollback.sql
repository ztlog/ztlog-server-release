-- =============================================================================
-- ZTLOG DB 롤백 스크립트 (MySQL 8.0)
--
-- setup.sql이 만드는 테이블을 전부 삭제한다. 데이터도 모두 지워지며 복구할 수 없다.
-- DB(스키마) 자체와 그 안의 다른 객체(프로시저·함수 등)는 남겨 둔다.
-- 다시 쓰려면 sql/setup.sql을 실행하면 빈 테이블로 새로 만들어진다.
--
-- 사용법: 대상 DB를 먼저 선택한 뒤 실행한다. DB 이름은 스크립트에 고정돼 있지 않다.
--   mysql -u<user> -p ztlog     < sql/rollback.sql   # local
--   mysql -u<user> -p ztlog_dev < sql/rollback.sql   # dev
--   mysql -u<user> -p ztlog_prd < sql/rollback.sql   # prd  ← 실행 전 반드시 백업
--
-- 여러 번 실행해도 안전하다(IF EXISTS).
-- =============================================================================

-- 알림
DROP TABLE IF EXISTS noti_mst;

-- 초안
DROP TABLE IF EXISTS contents_draft_tags;
DROP TABLE IF EXISTS contents_draft;

-- 통계
DROP TABLE IF EXISTS contents_cmmt_stats;
DROP TABLE IF EXISTS contents_daily_stats;
DROP TABLE IF EXISTS contents_view_stats;

-- 게시물·파일
DROP TABLE IF EXISTS file_mst;
DROP TABLE IF EXISTS contents_tags;
DROP TABLE IF EXISTS contents_dtl;
DROP TABLE IF EXISTS contents_mst;

-- 마스터
DROP TABLE IF EXISTS tags_mst;
DROP TABLE IF EXISTS cate_mst;
DROP TABLE IF EXISTS user_mst;

-- 예전 통계 테이블 (setup.sql 4단계에서도 정리하지만, 남아 있는 환경을 위해 함께 삭제)
DROP TABLE IF EXISTS contents_reply_stats;
DROP TABLE IF EXISTS contents_view_log;
DROP TABLE IF EXISTS contents_views_log;
