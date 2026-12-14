package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 게시물 목록·검색의 카테고리 필터(cateNo)가 고른 카테고리와 그 하위 카테고리 글만 돌려주는지 확인한다.
 * <p>
 * 카테고리 구조: parent ─ child ─ grandChild, other(별도 최상위)
 */
@DisplayName("게시물 목록·검색 - 카테고리 필터")
class ContentCategoryFilterTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "cate-filter-test-user";

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category parent;
    private Category child;
    private Content parentContent;
    private Content childContent;
    private Content grandChildContent;
    private Content otherContent;

    @BeforeEach
    void setUp() {
        parent = categoryRepository.save(Category.created("cf-parent-" + uid, 1, 999, USER_ID, null));
        child = categoryRepository.save(Category.created("cf-child-" + uid, 2, 1, USER_ID, parent));
        Category grandChild = categoryRepository.save(Category.created("cf-grand-" + uid, 3, 1, USER_ID, child));
        Category other = categoryRepository.save(Category.created("cf-other-" + uid, 1, 999, USER_ID, null));

        String title = "cf-" + uid;
        parentContent = contentRepository.save(Content.created(title + "-parent", "sub", "body", parent, USER_ID));
        childContent = contentRepository.save(Content.created(title + "-child", "sub", "body", child, USER_ID));
        grandChildContent = contentRepository.save(Content.created(title + "-grand", "sub", "body", grandChild, USER_ID));
        otherContent = contentRepository.save(Content.created(title + "-other", "sub", "body", other, USER_ID));
        flushAndClear();
    }

    @Test
    @DisplayName("상위 카테고리로 목록을 거르면 하위 카테고리 글까지 포함된다")
    void listIncludesDescendants() {
        ContentListResDto result = contentService.getContentList(1, parent.getCateNo());

        assertThat(result.getTotalCount()).isEqualTo(3);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(grandChildContent.getCtntNo(), childContent.getCtntNo(), parentContent.getCtntNo());
    }

    @Test
    @DisplayName("중간 카테고리로 거르면 상위 카테고리 글은 빠진다")
    void listExcludesAncestors() {
        ContentListResDto result = contentService.getContentList(1, child.getCateNo());

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(grandChildContent.getCtntNo(), childContent.getCtntNo());
    }

    @Test
    @DisplayName("검색과 카테고리 필터를 함께 쓰면 두 조건을 모두 만족하는 글만 나온다")
    void searchWithCategory() {
        ContentListResDto result = contentService.searchContentList(SearchType.TITLE, "cf-" + uid, 1, parent.getCateNo());

        assertThat(result.getTotalCount()).isEqualTo(3);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .doesNotContain(otherContent.getCtntNo())
                .containsExactly(grandChildContent.getCtntNo(), childContent.getCtntNo(), parentContent.getCtntNo());
    }

    @Test
    @DisplayName("카테고리를 지정하지 않으면 기존처럼 카테고리 조건 없이 검색된다")
    void searchWithoutCategory() {
        ContentListResDto result = contentService.searchContentList(SearchType.TITLE, "cf-" + uid, 1, null);

        assertThat(result.getTotalCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("없는 카테고리 번호로 거르면 DataNotFoundException")
    void unknownCategory() {
        assertThatThrownBy(() -> contentService.getContentList(1, -1L))
                .isInstanceOf(DataNotFoundException.class);
    }
}
