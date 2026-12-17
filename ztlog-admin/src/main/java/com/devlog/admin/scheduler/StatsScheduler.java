package com.devlog.admin.scheduler;

import com.devlog.admin.service.content.ContentService;
import com.devlog.admin.service.noti.NotiService;
import com.devlog.admin.service.stats.CommentStatsService;
import com.devlog.admin.service.stats.ViewStatsService;
import com.devlog.core.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StatsScheduler {

    private final ViewStatsService viewStatsService;
    private final CommentStatsService commentStatsService;
    private final NotiService notiService;
    private final ContentService contentService;

    /**
     * 매일 새벽 2시 - 전날 일별 조회수 통계 수집
     */
    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Seoul")
    public void collectDailyGrowthStats() {
        runBatch("일별 조회수 통계 수집", viewStatsService::collectDailyGrowthStats);
    }

    /**
     * 매일 새벽 3시 - 전날 댓글 수 전체 동기화
     */
    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Seoul")
    public void syncAllCommentStats() {
        runBatch("댓글 수 동기화", commentStatsService::syncAllCommentStats);
    }

    /**
     * 매주 월요일 새벽 4시 - 전주 로우 데이터 배치 적재
     */
    @Scheduled(cron = "0 0 4 * * MON", zone = "Asia/Seoul")
    public void collectWeeklyViewRawLogs() {
        String endDate = DateUtils.dateToString(DateUtils.yesterdayLocalDate());
        String startDate = DateUtils.dateToString(DateUtils.yesterdayLocalDate().minusDays(6));
        runBatch("조회수 로우 데이터 적재(" + startDate + " ~ " + endDate + ")",
                () -> viewStatsService.collectViewRawLogs(startDate, endDate));
    }

    /**
     * 매일 새벽 5시 - 보관 기간(30일)이 지난 알림 삭제
     */
    @Scheduled(cron = "0 0 5 * * *", zone = "Asia/Seoul")
    public void deleteExpiredNoti() {
        try {
            int deleted = notiService.deleteExpiredNoti();
            log.info("[Scheduler] 지난 알림 삭제 완료: {}건", deleted);
        } catch (Exception e) {
            log.error("[Scheduler] 지난 알림 삭제 실패", e);
        }
    }

    /**
     * 매일 새벽 5시 30분 - 보관 기간(30일)이 지난 휴지통 게시물 완전 삭제
     */
    @Scheduled(cron = "0 30 5 * * *", zone = "Asia/Seoul")
    public void deleteExpiredContents() {
        try {
            int deleted = contentService.deleteExpiredContents();
            log.info("[Scheduler] 지난 휴지통 게시물 삭제 완료: {}건", deleted);
        } catch (Exception e) {
            log.error("[Scheduler] 지난 휴지통 게시물 삭제 실패", e);
        }
    }

    /**
     * 통계 배치를 실행하고, 실패하면 로그를 남기고 BATCH 알림을 만든다.
     */
    private void runBatch(String jobName, Runnable job) {
        log.info("[Scheduler] {} 시작", jobName);
        try {
            job.run();
            log.info("[Scheduler] {} 완료", jobName);
        } catch (Exception e) {
            log.error("[Scheduler] {} 실패", jobName, e);
            try {
                notiService.notifyBatchFailure(jobName);
            } catch (Exception notiException) {
                log.error("[Scheduler] {} 실패 알림 생성 실패", jobName, notiException);
            }
        }
    }

}
