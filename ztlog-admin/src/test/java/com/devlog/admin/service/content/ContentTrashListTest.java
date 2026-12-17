package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.core.common.enumulation.DeletedYN;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 목록 API의 deleted=true(휴지통)가 소프트 삭제된 글만 삭제일 최신순으로 돌려주고, 태그도 함께 내려주는지 확인한다.
 * <p>
 * 구조: 같은 카테고리에 alive, older(먼저 삭제), newer(나중에 삭제). older가 게시물 번호는 더 크다.
 */
@DisplayName("게시물 목록 - 휴지통(deleted=true)")
class ContentTrashListTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "trash-list-test-user";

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

    private Category category;
    private Content alive;
    private Content newer;
    private Content older;

    @BeforeEach
    void setUp() {
        category = categoryRepository.save(Category.created("tl-cate-" + uid, 1, 999, USER_ID, null));
        Tag tag = tagRepository.save(Tag.created("tl-tag-" + uid));
        alive = contentRepository.save(Content.created("tl-" + uid + "-alive", "sub", "body", category, USER_ID));
        newer = contentRepository.save(Content.created("tl-" + uid + "-newer", "sub", "body", category, USER_ID));
        older = contentRepository.save(Content.created("tl-" + uid + "-older", "sub", "body", category, USER_ID));
        contentTagRepository.save(ContentTag.created(tag, 1, newer));
        flushAndClear();

        contentService.deleteContentDetail(newer.getCtntNo());
        contentService.deleteContentDetail(older.getCtntNo());
        flushAndClear();
        jdbcTemplate.update("update contents_mst set UPD_DTTM = now() - interval 1 day where CTNT_NO = ?", older.getCtntNo());
        jdbcTemplate.update("update contents_mst set UPD_DTTM = now() where CTNT_NO = ?", newer.getCtntNo());
    }

    @Test
    @DisplayName("휴지통 목록은 삭제된 글만 삭제일 최신순으로 나오고, 태그도 함께 내려간다")
    void trashList() {
        ContentListResDto result = contentService.getContentList(1, category.getCateNo(), null, true);

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(newer.getCtntNo(), older.getCtntNo());
        assertThat(result.getList()).extracting(ContentResDto::getDeletedYn).containsOnly(DeletedYN.Y);
        assertThat(result.getList().get(0).getTags()).hasSize(1);
    }

    @Test
    @DisplayName("기본 목록(deleted=false)에는 삭제된 글이 나오지 않는다")
    void normalListExcludesDeleted() {
        ContentListResDto result = contentService.getContentList(1, category.getCateNo(), null, false);

        assertThat(result.getTotalCount()).isEqualTo(1);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo).containsExactly(alive.getCtntNo());
    }

    @Test
    @DisplayName("기존 3개 인자 메서드는 일반 목록과 같다")
    void legacyOverloadIsNormalList() {
        assertThat(contentService.getContentList(1, category.getCateNo(), null).getList())
                .extracting(ContentResDto::getCtntNo)
                .isEqualTo(List.of(alive.getCtntNo()));
    }
}
