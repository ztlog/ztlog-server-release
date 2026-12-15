package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.category.CategoryService;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.config.exception.DataConflictException;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.config.exception.ValidationException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 휴지통(소프트 삭제된) 글 복구: 태그와 함께 돌아오는지, 카테고리가 없으면 새 카테고리를 지정해야 하는지,
 * 휴지통 글이 남은 카테고리는 삭제할 수 없는지 확인한다.
 */
@DisplayName("게시물 복구")
class ContentRestoreTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "restore-test-user";

    @Autowired
    private ContentService contentService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TagRepository tagRepository;

    private Category category;
    private Content content;

    @BeforeEach
    void setUp() {
        category = categoryRepository.save(Category.created("rs-cate-" + uid, 1, 999, USER_ID, null));
        Tag tag = tagRepository.save(Tag.created("rs-tag-" + uid));
        content = contentRepository.save(Content.created("rs-" + uid, "sub", "body", category, USER_ID));
        contentTagRepository.save(ContentTag.created(tag, 1, content));
        flushAndClear();

        contentService.deleteContentDetail(content.getCtntNo());
        flushAndClear();
    }

    private String deletedYn() {
        return jdbcTemplate.queryForObject("select DELETED_YN from contents_mst where CTNT_NO = ?", String.class, content.getCtntNo());
    }

    private Long cateNo() {
        return jdbcTemplate.queryForObject("select CATE_NO from contents_mst where CTNT_NO = ?", Long.class, content.getCtntNo());
    }

    @Test
    @DisplayName("복구하면 기존 카테고리·태그 그대로 다시 조회된다")
    void restoreWithTags() {
        contentService.restoreContent(content.getCtntNo(), null);
        flushAndClear();

        Content restored = contentRepository.findById(content.getCtntNo()).orElseThrow();
        assertThat(restored.getCategory().getCateNo()).isEqualTo(category.getCateNo());
        assertThat(restored.getContentTags()).hasSize(1);
    }

    @Test
    @DisplayName("카테고리를 지정하면 그 카테고리로 옮겨서 복구한다")
    void restoreToOtherCategory() {
        Category other = categoryRepository.save(Category.created("rs-other-" + uid, 1, 999, USER_ID, null));
        flushAndClear();

        contentService.restoreContent(content.getCtntNo(), other.getCateNo());

        assertThat(deletedYn()).isEqualTo("N");
        assertThat(cateNo()).isEqualTo(other.getCateNo());
    }

    @Test
    @DisplayName("기존 카테고리가 없으면 카테고리를 지정해야 하고, 지정하면 복구된다")
    void restoreRequiresCategoryWhenMissing() {
        // 휴지통 글이 있는 카테고리는 API로 삭제할 수 없으므로, 이전에 이미 지워진 경우를 DB에서 직접 만든다
        jdbcTemplate.update("delete from cate_mst where CATE_NO = ?", category.getCateNo());

        assertThatThrownBy(() -> contentService.restoreContent(content.getCtntNo(), null))
                .isInstanceOf(ValidationException.class)
                .hasMessage(ResponseCode.INVALID_REQUIRED_RESTORE_CATEGORY.getMessage());
        assertThat(deletedYn()).isEqualTo("Y");

        Category other = categoryRepository.save(Category.created("rs-new-" + uid, 1, 999, USER_ID, null));
        flushAndClear();
        contentService.restoreContent(content.getCtntNo(), other.getCateNo());

        assertThat(deletedYn()).isEqualTo("N");
        assertThat(cateNo()).isEqualTo(other.getCateNo());
    }

    @Test
    @DisplayName("없는 카테고리 번호를 지정하면 복구되지 않는다")
    void restoreToUnknownCategory() {
        assertThatThrownBy(() -> contentService.restoreContent(content.getCtntNo(), -1L))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_CATEGORY.getMessage());
        assertThat(deletedYn()).isEqualTo("Y");
    }

    @Test
    @DisplayName("삭제되지 않은 글이나 없는 글은 복구할 수 없다")
    void restoreNotDeleted() {
        contentService.restoreContent(content.getCtntNo(), null);

        assertThatThrownBy(() -> contentService.restoreContent(content.getCtntNo(), null))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_DELETED_CONTENT.getMessage());
        assertThatThrownBy(() -> contentService.restoreContent(-1L, null))
                .isInstanceOf(DataNotFoundException.class);
    }

    @Test
    @DisplayName("휴지통 글이 남은 카테고리는 삭제할 수 없다")
    void cannotDeleteCategoryWithTrashedContent() {
        assertThatThrownBy(() -> categoryService.deleteCategoryDetail(category.getCateNo()))
                .isInstanceOf(DataConflictException.class)
                .hasMessage(ResponseCode.CONFLICT_CATEGORY_IN_TRASH.getMessage());
    }
}
