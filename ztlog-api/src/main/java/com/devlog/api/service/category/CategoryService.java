package com.devlog.api.service.category;

import com.devlog.api.service.category.dto.CategoryResDto;
import com.devlog.api.service.content.dto.ContentListResDto;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.utils.PageUtils;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ContentRepository contentRepository;
    private final PageUtils pageUtils;

    /**
     * 카테고리 목록 조회하기
     *
     * @return 카테고리 리스트
     */
    public List<CategoryResDto> getCategoryList() {
        List<Category> list = categoryRepository.findAllByUseYnIs(UseYN.Y);
        // 필터 - 리스트 최상위만 루트로 잡음, 재귀 호출해서 하위 depth를 채움
        return list.stream().filter(category -> ObjectUtils.isEmpty(category.getUpperCategory()))
                .map(category -> CategoryResDto.of(category, contentRepository::countByCategoryCateNo))
                .collect(Collectors.toList());
    }

    /**
     * 카테고리 게시물 목록 조회하기
     *
     * @param cateNo 카테고리 번호
     * @param page   페이지 번호 (기본값 = 1)
     * @return 카테고리 게시물 리스트
     */
    public ContentListResDto getCategoryContentList(Integer cateNo, Integer page) {
        // 사용 안 함 카테고리(상위 포함)는 없는 카테고리로 처리
        final var category = categoryRepository.findById(Long.valueOf(cateNo))
                .filter(this::isVisible)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CATEGORY));
        Page<Content> contentPage = contentRepository.findAllByCategoryCateNo(category.getCateNo(), pageUtils.getPageable(page, Content.class));
        return ContentListResDto.of(contentPage);
    }

    /**
     * 카테고리와 상위 카테고리가 모두 사용 중인지 확인하기
     *
     * @param category 카테고리
     * @return 공개 여부
     */
    private boolean isVisible(Category category) {
        Set<Long> visited = new HashSet<>();
        Category current = category;
        while (Objects.nonNull(current) && visited.add(current.getCateNo())) {
            if (!UseYN.Y.equals(current.getUseYn())) {
                return false;
            }
            current = current.getUpperCategory();
        }
        return Objects.isNull(current);
    }
}
