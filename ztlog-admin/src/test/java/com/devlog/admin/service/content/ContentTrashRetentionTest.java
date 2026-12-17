package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("휴지통 보관 기간")
class ContentTrashRetentionTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "trash-retention-test-user";

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category category;

    @BeforeEach
    void setUp() {
        category = categoryRepository.save(Category.created("tr-cate-" + uid, 1, 999, USER_ID, null));
        flushAndClear();
    }

    private Long createDeletedContent(int deletedDaysAgo) {
        Content content = contentRepository.save(Content.created("tr-" + uid, "sub", "body", category, USER_ID));
        flushAndClear();
        Long ctntNo = content.getCtntNo();
        contentService.deleteContentDetail(ctntNo);
        jdbcTemplate.update("update contents_mst set UPD_DTTM = ? where CTNT_NO = ?", LocalDateTime.now().minusDays(deletedDaysAgo), ctntNo);
        return ctntNo;
    }

    private int count(Long ctntNo) {
        return jdbcTemplate.queryForObject("select count(*) from contents_mst where CTNT_NO = ?", Integer.class, ctntNo);
    }

    @Test
    @DisplayName("삭제한 지 30일이 지난 휴지통 글은 완전 삭제된다")
    void expiredContentIsPurged() {
        Long ctntNo = createDeletedContent(31);

        int deleted = contentService.deleteExpiredContents();

        assertThat(deleted).isGreaterThanOrEqualTo(1);
        assertThat(count(ctntNo)).isZero();
    }

    @Test
    @DisplayName("삭제한 지 30일이 지나지 않은 휴지통 글은 남는다")
    void recentContentRemains() {
        Long ctntNo = createDeletedContent(29);

        contentService.deleteExpiredContents();

        assertThat(count(ctntNo)).isEqualTo(1);
    }

    @Test
    @DisplayName("삭제되지 않은 글은 오래돼도 지워지지 않는다")
    void notDeletedContentRemains() {
        Content content = contentRepository.save(Content.created("tr-live-" + uid, "sub", "body", category, USER_ID));
        flushAndClear();
        Long ctntNo = content.getCtntNo();
        jdbcTemplate.update("update contents_mst set UPD_DTTM = ? where CTNT_NO = ?", LocalDateTime.now().minusDays(100), ctntNo);

        contentService.deleteExpiredContents();

        assertThat(count(ctntNo)).isEqualTo(1);
    }
}
