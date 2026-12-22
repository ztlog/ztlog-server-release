package com.devlog.api.service.category;

import com.devlog.api.service.category.dto.CategoryResDto;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.utils.PageUtils;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("공개 카테고리 - 사용 안 함 카테고리 숨김")
class CategoryServiceTest {

    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final ContentRepository contentRepository = mock(ContentRepository.class);
    private final PageUtils pageUtils = mock(PageUtils.class);
    private final CategoryService categoryService = new CategoryService(categoryRepository, contentRepository, pageUtils);

    @Test
    @DisplayName("카테고리 목록에서 사용 안 함 하위 카테고리는 빠진다")
    void hiddenChildExcludedFromList() {
        Category root = category(1L, "root", UseYN.Y, null);
        Category shown = category(2L, "shown", UseYN.Y, root);
        category(3L, "hidden", UseYN.N, root);
        when(categoryRepository.findAllByUseYnIs(UseYN.Y)).thenReturn(List.of(root, shown));
        when(contentRepository.countByCategoryCateNo(anyLong())).thenReturn(0);

        List<CategoryResDto> list = categoryService.getCategoryList();

        assertThat(list).extracting(CategoryResDto::getCateNo).containsExactly(1L);
        assertThat(list.get(0).getCategories()).extracting(CategoryResDto::getCateNo).containsExactly(2L);
    }

    @Test
    @DisplayName("사용 중인 카테고리의 게시물 목록은 조회된다")
    void visibleCategoryContentList() {
        Category root = category(1L, "root", UseYN.Y, null);
        Category child = category(2L, "child", UseYN.Y, root);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(child));
        when(pageUtils.getPageable(anyInt(), eq(Content.class))).thenReturn(PageRequest.of(0, 5));
        when(contentRepository.findAllByCategoryCateNo(eq(2L), any())).thenReturn(Page.empty());

        assertThat(categoryService.getCategoryContentList(2, 1).getTotalCount()).isZero();
    }

    @Test
    @DisplayName("사용 안 함 카테고리의 게시물 목록은 없는 카테고리로 응답한다")
    void hiddenCategoryContentListNotFound() {
        Category hidden = category(3L, "hidden", UseYN.N, null);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(hidden));

        assertNotFound(3);
    }

    @Test
    @DisplayName("상위 카테고리가 사용 안 함이면 하위 카테고리의 게시물 목록도 없는 카테고리로 응답한다")
    void childOfHiddenCategoryContentListNotFound() {
        Category hiddenRoot = category(1L, "root", UseYN.N, null);
        Category child = category(2L, "child", UseYN.Y, hiddenRoot);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(child));

        assertNotFound(2);
    }

    private void assertNotFound(int cateNo) {
        assertThatThrownBy(() -> categoryService.getCategoryContentList(cateNo, 1))
                .isInstanceOf(DataNotFoundException.class)
                .extracting("responseCode")
                .isEqualTo(ResponseCode.NOT_FOUND_CATEGORY);
    }

    private Category category(Long cateNo, String name, UseYN useYn, Category upper) {
        Category category = Category.created(name, 1, 1, "admin", upper);
        category.updated(name, 1, 1, useYn, "admin", upper);
        ReflectionTestUtils.setField(category, "cateNo", cateNo);
        // 저장 시 Auditing이 채우는 값을 직접 넣음
        ReflectionTestUtils.setField(category, "updDttm", LocalDateTime.of(2026, 12, 21, 10, 0, 0));
        if (Objects.nonNull(upper)) {
            upper.getCategories().add(category);
        }
        return category;
    }
}
