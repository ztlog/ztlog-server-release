package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.utils.PageUtils;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.content.ContentTag;
import com.devlog.core.entity.tag.Tag;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import com.devlog.core.repository.content.ContentTagRepository;
import com.devlog.core.repository.tag.TagRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("공개 게시물 조회 - 사용 안 함 카테고리 제외")
class HiddenCategoryContentFilterTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "hidden-cate-test-user";

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private PageUtils pageUtils;

    @Test
    @DisplayName("사용 여부 조건 검색은 사용 안 함 카테고리의 글을 뺀다")
    void searchExcludesHiddenCategory() {
        String keyword = "hidden-cate-" + uid;
        Category shown = categoryRepository.save(Category.created("shown-" + uid, 1, 999, USER_ID, null));
        Category hidden = hiddenCategory();
        Content shownContent = contentRepository.save(Content.created(keyword + "-shown", "sub", "body", shown, USER_ID));
        contentRepository.save(Content.created(keyword + "-hidden", "sub", "body", hidden, USER_ID));
        flushAndClear();

        var result = contentRepository.findContentsByCondition(SearchType.TITLE, keyword, 1, UseYN.Y);

        assertThat(result.getContent()).extracting(Content::getCtntNo).containsExactly(shownContent.getCtntNo());
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("기존 검색은 사용 안 함 카테고리의 글도 조회한다")
    void existingSearchReturnsAll() {
        String keyword = "hidden-cate-" + uid;
        Category shown = categoryRepository.save(Category.created("shown-" + uid, 1, 999, USER_ID, null));
        Category hidden = hiddenCategory();
        contentRepository.save(Content.created(keyword + "-shown", "sub", "body", shown, USER_ID));
        contentRepository.save(Content.created(keyword + "-hidden", "sub", "body", hidden, USER_ID));
        flushAndClear();

        var result = contentRepository.findContentsByCondition(SearchType.TITLE, keyword, 1);

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("공개 태그별 글 목록은 사용 안 함 카테고리의 글을 뺀다")
    void publicTagListExcludesHiddenCategory() {
        Category shown = categoryRepository.save(Category.created("shown-" + uid, 1, 999, USER_ID, null));
        Category hidden = hiddenCategory();
        Content shownContent = contentRepository.save(Content.created("tag-shown-" + uid, "sub", "body", shown, USER_ID));
        Content hiddenContent = contentRepository.save(Content.created("tag-hidden-" + uid, "sub", "body", hidden, USER_ID));
        Tag tag = tagRepository.save(Tag.created("hidden-cate-tag-" + uid));
        contentTagRepository.saveAll(List.of(
                ContentTag.created(tag, 1, shownContent),
                ContentTag.created(tag, 1, hiddenContent)));
        flushAndClear();

        var result = contentRepository.findContentsByTagNo(tag.getTagNo(), UseYN.Y, pageUtils.getPageable(1, Content.class));

        assertThat(result.getContent()).extracting(Content::getCtntNo).containsExactly(shownContent.getCtntNo());
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("공개 전체 목록은 사용 안 함 카테고리의 글을 뺀다")
    void publicListExcludesHiddenCategory() {
        Category hidden = hiddenCategory();
        Content hiddenContent = contentRepository.save(Content.created("list-hidden-" + uid, "sub", "body", hidden, USER_ID));
        flushAndClear();

        var result = contentRepository.findAllByCategoryUseYn(UseYN.Y, pageUtils.getPageable(1, Content.class));

        assertThat(result.getContent()).extracting(Content::getCtntNo).doesNotContain(hiddenContent.getCtntNo());
    }

    private Category hiddenCategory() {
        Category hidden = Category.created("hidden-" + uid, 1, 999, USER_ID, null);
        hidden.updatedUseYn(UseYN.N);
        return categoryRepository.save(hidden);
    }
}
