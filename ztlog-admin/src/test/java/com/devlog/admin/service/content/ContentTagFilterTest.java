package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.core.common.enumulation.SearchType;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 게시물 목록·검색의 태그 필터(tagNo)가 이름이 비슷한 다른 태그 글은 빼고, 정확히 그 태그가 달린 글만 돌려주는지 확인한다.
 * 태그명 부분 일치 검색(type=TAG)은 그대로 유지되는지도 함께 확인한다.
 * <p>
 * 태그 구조: java, javascript(이름에 java 포함) / 게시물: javaOnly(java), scriptOnly(javascript), both(java + javascript)
 */
@DisplayName("게시물 목록·검색 - 태그 필터")
class ContentTagFilterTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "tag-filter-test-user";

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
    private Tag java;
    private Content javaOnly;
    private Content scriptOnly;
    private Content both;

    @BeforeEach
    void setUp() {
        category = categoryRepository.save(Category.created("tf-cate-" + uid, 1, 999, USER_ID, null));
        Category otherCategory = categoryRepository.save(Category.created("tf-other-" + uid, 1, 999, USER_ID, null));
        java = tagRepository.save(Tag.created("tf-java-" + uid));
        Tag javascript = tagRepository.save(Tag.created("tf-java-" + uid + "-script"));

        String title = "tf-" + uid;
        javaOnly = contentRepository.save(Content.created(title + "-java", "sub", "body", category, USER_ID));
        scriptOnly = contentRepository.save(Content.created(title + "-script", "sub", "body", category, USER_ID));
        both = contentRepository.save(Content.created(title + "-both", "sub", "body", otherCategory, USER_ID));
        contentTagRepository.saveAll(List.of(
                ContentTag.created(java, 1, javaOnly),
                ContentTag.created(javascript, 1, scriptOnly),
                ContentTag.created(java, 1, both),
                ContentTag.created(javascript, 2, both)));
        flushAndClear();
    }

    @Test
    @DisplayName("태그 번호로 목록을 거르면 이름이 비슷한 다른 태그 글은 빠진다")
    void listByTagNoIsExactMatch() {
        ContentListResDto result = contentService.getContentList(1, null, java.getTagNo());

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(both.getCtntNo(), javaOnly.getCtntNo());
    }

    @Test
    @DisplayName("태그명 검색(type=TAG)은 기존처럼 부분 일치로 이름이 비슷한 태그 글까지 나온다")
    void tagSearchIsStillPartialMatch() {
        ContentListResDto result = contentService.searchContentList(SearchType.TAG, java.getTagName(), 1);

        assertThat(result.getTotalCount()).isEqualTo(3);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(both.getCtntNo(), scriptOnly.getCtntNo(), javaOnly.getCtntNo());
    }

    @Test
    @DisplayName("태그 필터로 고른 글도 달린 태그는 모두 내려간다")
    void filteredContentKeepsAllTags() {
        ContentListResDto result = contentService.getContentList(1, null, java.getTagNo());

        ContentResDto bothRes = result.getList().stream()
                .filter(c -> c.getCtntNo().equals(both.getCtntNo()))
                .findFirst().orElseThrow();
        assertThat(bothRes.getTags()).hasSize(2);
    }

    @Test
    @DisplayName("태그 필터와 카테고리 필터를 함께 쓰면 두 조건을 모두 만족하는 글만 나온다")
    void listByTagNoAndCategory() {
        ContentListResDto result = contentService.getContentList(1, category.getCateNo(), java.getTagNo());

        assertThat(result.getTotalCount()).isEqualTo(1);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(javaOnly.getCtntNo());
    }

    @Test
    @DisplayName("검색과 태그 필터를 함께 쓰면 두 조건을 모두 만족하는 글만 나온다")
    void searchWithTagNo() {
        ContentListResDto result = contentService.searchContentList(SearchType.TITLE, "tf-" + uid + "-java", 1, null, java.getTagNo());

        assertThat(result.getTotalCount()).isEqualTo(1);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo)
                .containsExactly(javaOnly.getCtntNo());
    }

    @Test
    @DisplayName("없는 태그 번호로 거르면 DataNotFoundException")
    void unknownTag() {
        assertThatThrownBy(() -> contentService.getContentList(1, null, -1L))
                .isInstanceOf(DataNotFoundException.class);
    }
}
