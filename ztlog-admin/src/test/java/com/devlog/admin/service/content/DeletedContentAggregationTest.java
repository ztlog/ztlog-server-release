package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.category.CategoryService;
import com.devlog.admin.service.category.dto.response.CategoryListResDto;
import com.devlog.admin.service.stats.CommentStatsService;
import com.devlog.admin.service.stats.MainStatsService;
import com.devlog.admin.service.stats.ViewStatsService;
import com.devlog.admin.service.stats.dto.response.DailyGrowthResDto;
import com.devlog.admin.service.stats.dto.response.ViewRankingResDto;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 소프트 삭제된 글이 카테고리 글 수, 조회수 랭킹, 대시보드 총 조회수·댓글 수, 댓글 통계 요약에서 빠지는지 확인한다.
 * <p>
 * 구조: 같은 카테고리에 alive, deleted 두 글. deleted를 소프트 삭제한다.
 * 랭킹은 상위 10개만 돌려주므로 기존 데이터보다 확실히 큰 조회수를 넣는다.
 */
@DisplayName("소프트 삭제된 글 - 집계 제외")
class DeletedContentAggregationTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "deleted-agg-test-user";
    private static final long ALIVE_VIEWS = 9_000_000_000_000L;
    private static final long DELETED_VIEWS = 9_500_000_000_000L;
    private static final int ALIVE_COMMENTS = 7;
    private static final int DELETED_COMMENTS = 1_000_000;

    @Autowired
    private ContentService contentService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ViewStatsService viewStatsService;

    @Autowired
    private MainStatsService mainStatsService;

    @Autowired
    private CommentStatsService commentStatsService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category category;
    private Content alive;
    private Content deleted;

    @BeforeEach
    void setUp() {
        category = categoryRepository.save(Category.created("agg-cate-" + uid, 1, 999, USER_ID, null));
        alive = contentRepository.save(Content.created("agg-" + uid + "-alive", "sub", "body", category, USER_ID));
        deleted = contentRepository.save(Content.created("agg-" + uid + "-deleted", "sub", "body", category, USER_ID));
        flushAndClear();

        jdbcTemplate.update("insert into contents_view_stats (CTNT_NO, VIEW_CNT) values (?, ?), (?, ?)",
                alive.getCtntNo(), ALIVE_VIEWS, deleted.getCtntNo(), DELETED_VIEWS);
        jdbcTemplate.update("insert into contents_cmmt_stats (CTNT_NO, CMMT_CNT, INP_DTTM, UPD_DTTM) values (?, ?, now(), now()), (?, ?, now(), now())",
                alive.getCtntNo(), ALIVE_COMMENTS, deleted.getCtntNo(), DELETED_COMMENTS);

        contentService.deleteContentDetail(deleted.getCtntNo());
        flushAndClear();
    }

    /** 삭제 여부와 상관없이 전체 합계 (MyBatis 캐시를 피하려고 JdbcTemplate으로 직접 조회) */
    private long rawSum(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    @Test
    @DisplayName("카테고리 글 수에 삭제된 글이 들어가지 않는다")
    void categoryCountExcludesDeleted() {
        CategoryListResDto res = categoryService.getCategoryList().stream()
                .filter(c -> c.getCateNo().equals(category.getCateNo()))
                .findFirst().orElseThrow();
        assertThat(res.getContentCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("조회수 랭킹에 삭제된 글이 나오지 않고, 순위는 남은 글 기준으로 매겨진다")
    void rankingExcludesDeleted() {
        var ranking = viewStatsService.getViewRankingStats();

        assertThat(ranking).extracting(ViewRankingResDto::getCtntNo).doesNotContain(deleted.getCtntNo());
        ViewRankingResDto first = ranking.get(0);
        assertThat(first.getCtntNo()).isEqualTo(alive.getCtntNo());
        assertThat(first.getRankNo()).isEqualTo(1);
    }

    @Test
    @DisplayName("일별 성장 통계에 삭제된 글의 조회수가 들어가지 않는다")
    void dailyGrowthExcludesDeleted() {
        // 기존 데이터와 겹치지 않는 날짜 사용
        LocalDate day1 = LocalDate.of(2099, 1, 1);
        LocalDate day2 = LocalDate.of(2099, 1, 2);
        jdbcTemplate.update("insert into contents_daily_stats (STAT_DATE, CTNT_NO, VIEW_CNT) values (?, ?, ?), (?, ?, ?), (?, ?, ?), (?, ?, ?)",
                day1, alive.getCtntNo(), 10, day1, deleted.getCtntNo(), 1000,
                day2, alive.getCtntNo(), 15, day2, deleted.getCtntNo(), 5000);

        List<DailyGrowthResDto> res = viewStatsService.getDailyGrowthStats(day1, day2);

        assertThat(res).extracting(DailyGrowthResDto::getTotalViewCnt).containsExactly(10L, 15L);
        assertThat(res.get(1).getDailyGrowth()).isEqualTo(5L);
    }

    @Test
    @DisplayName("대시보드 총 조회수·댓글 수에 삭제된 글이 들어가지 않는다")
    void mainStatsExcludeDeleted() {
        long allViews = rawSum("select coalesce(sum(VIEW_CNT), 0) from contents_view_stats");
        long allComments = rawSum("select coalesce(sum(CMMT_CNT), 0) from contents_cmmt_stats");

        var res = mainStatsService.getMainStatisticsInfo();

        assertThat(res.getTotalViewCount()).isLessThanOrEqualTo(allViews - DELETED_VIEWS);
        assertThat(res.getTotalCommentCount()).isLessThanOrEqualTo(allComments - DELETED_COMMENTS);
    }

    @Test
    @DisplayName("댓글 통계 요약에 삭제된 글이 들어가지 않는다")
    void commentSummaryExcludesDeleted() {
        var res = commentStatsService.getCommentStatsSummary();

        assertThat(res.getMaxCommentCnt()).isLessThan(DELETED_COMMENTS);
        assertThat(res.getTotalCommentCnt())
                .isLessThanOrEqualTo(rawSum("select coalesce(sum(CMMT_CNT), 0) from contents_cmmt_stats") - DELETED_COMMENTS);
    }
}
