package com.devlog.api.service.content;

import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.utils.PageUtils;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("공개 게시물 - 사용 안 함 카테고리 글 숨김")
class ContentServiceTest {

    private final ContentRepository contentRepository = mock(ContentRepository.class);
    private final PageUtils pageUtils = mock(PageUtils.class);
    private final ContentService contentService = new ContentService(contentRepository, pageUtils);

    private final PageRequest pageable = PageRequest.of(0, 5);

    @Test
    @DisplayName("전체 목록은 공개 목록 조회를 쓴다")
    void listUsesPublicQuery() {
        when(pageUtils.getPageable(1, Content.class)).thenReturn(pageable);
        when(contentRepository.findAllByCategoryUseYn(UseYN.Y, pageable)).thenReturn(Page.empty());

        contentService.getContentsList(1);

        verify(contentRepository).findAllByCategoryUseYn(UseYN.Y, pageable);
    }

    @Test
    @DisplayName("검색은 공개 검색 조회를 쓴다")
    void searchUsesPublicQuery() {
        when(contentRepository.findContentsByCondition(SearchType.TITLE, "java", 1, UseYN.Y)).thenReturn(Page.empty());

        contentService.searchContentList(SearchType.TITLE, "java", 1);

        verify(contentRepository).findContentsByCondition(SearchType.TITLE, "java", 1, UseYN.Y);
    }

    @Test
    @DisplayName("숨긴 카테고리의 글 상세는 없는 글로 응답한다")
    void hiddenCategoryDetailNotFound() {
        Category hidden = Category.created("hidden", 1, 1, "admin", null);
        hidden.updatedUseYn(UseYN.N);
        Content content = Content.created("title", "sub", "body", hidden, "admin");
        when(contentRepository.findById(10L)).thenReturn(Optional.of(content));

        assertThatThrownBy(() -> contentService.getContentsDetail(10L))
                .isInstanceOf(DataNotFoundException.class)
                .extracting("responseCode")
                .isEqualTo(ResponseCode.NOT_FOUND_CONTENT);
    }
}
