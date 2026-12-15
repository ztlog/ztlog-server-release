package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.content.ContentTag;
import com.devlog.core.entity.tag.Tag;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import com.devlog.core.repository.content.ContentTagRepository;
import com.devlog.core.repository.tag.TagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 완전 삭제는 휴지통에 있는(소프트 삭제된) 글만 대상이며,
 * 본문·태그 연결·누적 조회수·댓글 수를 함께 지우고 태그 자체와 일별 조회수는 남기는지 확인한다.
 */
@DisplayName("게시물 완전 삭제")
class ContentPermanentDeleteTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "permanent-delete-test-user";

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TagRepository tagRepository;

    private Tag tag;
    private Content content;

    @BeforeEach
    void setUp() {
        Category category = categoryRepository.save(Category.created("pd-cate-" + uid, 1, 999, USER_ID, null));
        tag = tagRepository.save(Tag.created("pd-tag-" + uid));
        content = contentRepository.save(Content.created("pd-" + uid, "sub", "body", category, USER_ID));
        contentTagRepository.save(ContentTag.created(tag, 1, content));
        flushAndClear();

        Long ctntNo = content.getCtntNo();
        jdbcTemplate.update("insert into contents_view_stats (CTNT_NO, VIEW_CNT) values (?, 10)", ctntNo);
        jdbcTemplate.update("insert into contents_daily_stats (STAT_DATE, CTNT_NO, VIEW_CNT) values (?, ?, 3)", LocalDate.of(2000, 1, 1), ctntNo);
        jdbcTemplate.update("insert into contents_cmmt_stats (CTNT_NO, CMMT_CNT, INP_DTTM, UPD_DTTM) values (?, 2, now(), now())", ctntNo);
    }

    private int count(String table, Long ctntNo) {
        return jdbcTemplate.queryForObject("select count(*) from " + table + " where CTNT_NO = ?", Integer.class, ctntNo);
    }

    @Test
    @DisplayName("휴지통에 있는 글을 완전 삭제하면 본문·태그 연결·누적 조회수·댓글 수가 지워지고 태그와 일별 조회수는 남는다")
    void permanentDelete() {
        Long ctntNo = content.getCtntNo();
        contentService.deleteContentDetail(ctntNo);
        flushAndClear();

        contentService.deleteContentPermanently(ctntNo);

        assertThat(count("contents_mst", ctntNo)).isZero();
        assertThat(count("contents_dtl", ctntNo)).isZero();
        assertThat(count("contents_tags", ctntNo)).isZero();
        assertThat(count("contents_view_stats", ctntNo)).isZero();
        assertThat(count("contents_cmmt_stats", ctntNo)).isZero();
        assertThat(count("contents_daily_stats", ctntNo)).isEqualTo(1);
        assertThat(tagRepository.findById(tag.getTagNo())).isPresent();
    }

    @Test
    @DisplayName("삭제되지 않은 글은 완전 삭제할 수 없고 데이터도 그대로다")
    void notDeletedContentCannotBePurged() {
        Long ctntNo = content.getCtntNo();

        assertThatThrownBy(() -> contentService.deleteContentPermanently(ctntNo))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_DELETED_CONTENT.getMessage());

        assertThat(count("contents_mst", ctntNo)).isEqualTo(1);
        assertThat(count("contents_tags", ctntNo)).isEqualTo(1);
    }

    @Test
    @DisplayName("없는 글 번호는 완전 삭제할 수 없다")
    void unknownContent() {
        assertThatThrownBy(() -> contentService.deleteContentPermanently(-1L))
                .isInstanceOf(DataNotFoundException.class);
    }
}
