package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 게시물 검색(findContentsByCondition) 결과가 일반 목록과 같이 최신순(CTNT_NO 내림차순)으로 나오는지 확인한다.
 * 어드민 검색·태그 필터와 블로그 검색 화면이 이 조회를 쓴다.
 */
@DisplayName("게시물 검색 - 최신순 정렬")
class ContentSearchOrderTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "search-order-test-user";

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    @DisplayName("제목 검색 결과가 게시물 번호 내림차순으로 정렬된다")
    void searchResultsAreOrderedByCtntNoDesc() {
        Category category = categoryRepository.save(Category.created("search-order-cate-" + uid, 1, 999, USER_ID, null));
        String keyword = "search-order-" + uid;
        for (int i = 1; i <= 3; i++) {
            contentRepository.save(Content.created(keyword + "-" + i, "sub", "body", category, USER_ID));
        }
        flushAndClear();

        List<Long> ctntNos = contentRepository.findContentsByCondition(SearchType.TITLE, keyword, 1)
                .getContent().stream()
                .map(Content::getCtntNo)
                .toList();

        assertThat(ctntNos).hasSize(3);
        assertThat(ctntNos).isSortedAccordingTo(Comparator.reverseOrder());
    }
}
