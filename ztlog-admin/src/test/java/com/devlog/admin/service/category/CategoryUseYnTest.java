package com.devlog.admin.service.category;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.category.dto.request.CategorySaveReqDto;
import com.devlog.admin.service.category.dto.request.CategoryUpdateReqDto;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.config.exception.DataConflictException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.repository.category.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("카테고리 사용 여부 - 하위 카테고리 반영")
class CategoryUseYnTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "cate-use-yn-test-user";

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CategoryRepository categoryRepository;

    private MockHttpServletRequest request;
    private Category root;
    private Category child;
    private Category grandChild;

    @BeforeEach
    void setUp() {
        request = requestAs(USER_ID);
        root = categoryRepository.save(Category.created("root-" + uid, 1, 999, USER_ID, null));
        child = categoryRepository.save(Category.created("child-" + uid, 2, 1, USER_ID, root));
        grandChild = categoryRepository.save(Category.created("grand-" + uid, 3, 1, USER_ID, child));
        flushAndClear();
    }

    @Test
    @DisplayName("상위를 사용 안 함으로 바꾸면 손자까지 사용 안 함이 된다")
    void disableCascadesToDescendants() {
        categoryService.updateCategoryDetail(request, updateReq(root, null, UseYN.N));
        flushAndClear();

        assertThat(useYn(root)).isEqualTo(UseYN.N);
        assertThat(useYn(child)).isEqualTo(UseYN.N);
        assertThat(useYn(grandChild)).isEqualTo(UseYN.N);
    }

    @Test
    @DisplayName("상위를 다시 사용으로 바꾸면 손자까지 사용이 된다")
    void enableCascadesToDescendants() {
        categoryService.updateCategoryDetail(request, updateReq(root, null, UseYN.N));
        flushAndClear();

        categoryService.updateCategoryDetail(request, updateReq(root, null, UseYN.Y));
        flushAndClear();

        assertThat(useYn(child)).isEqualTo(UseYN.Y);
        assertThat(useYn(grandChild)).isEqualTo(UseYN.Y);
    }

    @Test
    @DisplayName("사용 여부를 바꾸지 않고 저장하면 따로 꺼 둔 하위는 그대로다")
    void unchangedUseYnKeepsChildren() {
        categoryService.updateCategoryDetail(request, updateReq(child, root, UseYN.N));
        flushAndClear();

        categoryService.updateCategoryDetail(request, updateReq(root, null, UseYN.Y));
        flushAndClear();

        assertThat(useYn(child)).isEqualTo(UseYN.N);
        assertThat(useYn(grandChild)).isEqualTo(UseYN.N);
    }

    @Test
    @DisplayName("사용 안 함 상위 아래의 하위는 사용으로 바꿀 수 없다")
    void cannotEnableUnderDisabledUpper() {
        categoryService.updateCategoryDetail(request, updateReq(root, null, UseYN.N));
        flushAndClear();

        assertThatThrownBy(() -> categoryService.updateCategoryDetail(request, updateReq(child, root, UseYN.Y)))
                .isInstanceOf(DataConflictException.class)
                .extracting("responseCode")
                .isEqualTo(ResponseCode.CONFLICT_UPPER_CATEGORY_NOT_IN_USE);
    }

    @Test
    @DisplayName("사용 중인 카테고리는 사용 안 함 상위 밑으로 옮길 수 없다")
    void cannotMoveEnabledUnderDisabledUpper() {
        Category other = disabledRoot();

        assertThatThrownBy(() -> categoryService.updateCategoryDetail(request, updateReq(child, other, UseYN.Y)))
                .isInstanceOf(DataConflictException.class)
                .extracting("responseCode")
                .isEqualTo(ResponseCode.CONFLICT_UPPER_CATEGORY_NOT_IN_USE);
    }

    @Test
    @DisplayName("사용 안 함으로 바꾸면서 옮기면 자신과 하위가 사용 안 함이 된다")
    void moveWithDisableUnderDisabledUpper() {
        Category other = disabledRoot();

        categoryService.updateCategoryDetail(request, updateReq(child, other, UseYN.N));
        flushAndClear();

        assertThat(useYn(child)).isEqualTo(UseYN.N);
        assertThat(useYn(grandChild)).isEqualTo(UseYN.N);
    }

    @Test
    @DisplayName("사용 안 함 상위 아래에 등록하면 사용 안 함으로 등록된다")
    void createUnderDisabledUpperDisables() {
        categoryService.updateCategoryDetail(request, updateReq(root, null, UseYN.N));
        flushAndClear();

        String cateNm = "new-" + uid;
        categoryService.createCategoryDetail(request, saveReq(cateNm, root));
        flushAndClear();

        Category created = categoryRepository.findAll().stream()
                .filter(category -> cateNm.equals(category.getCateNm()))
                .findFirst()
                .orElseThrow();
        assertThat(created.getUseYn()).isEqualTo(UseYN.N);
    }

    private Category disabledRoot() {
        Category other = categoryRepository.save(Category.created("other-" + uid, 1, 999, USER_ID, null));
        flushAndClear();
        categoryService.updateCategoryDetail(request, updateReq(other, null, UseYN.N));
        flushAndClear();
        return other;
    }

    private UseYN useYn(Category category) {
        return categoryRepository.findById(category.getCateNo()).orElseThrow().getUseYn();
    }

    private CategoryUpdateReqDto updateReq(Category category, Category upperCategory, UseYN useYn) {
        Map<String, Object> map = new HashMap<>();
        map.put("cateNo", category.getCateNo());
        map.put("cateNm", category.getCateNm());
        map.put("cateDepth", category.getCateDepth());
        map.put("upperCateNo", Optional.ofNullable(upperCategory).map(Category::getCateNo).orElse(null));
        map.put("dispOrd", category.getDispOrd());
        map.put("useYn", useYn.name());
        return objectMapper.convertValue(map, CategoryUpdateReqDto.class);
    }

    private CategorySaveReqDto saveReq(String cateNm, Category upperCategory) {
        Map<String, Object> map = new HashMap<>();
        map.put("cateNm", cateNm);
        map.put("cateDepth", upperCategory.getCateDepth() + 1);
        map.put("upperCateNo", upperCategory.getCateNo());
        map.put("dispOrd", 1);
        map.put("useYn", UseYN.Y.name());
        return objectMapper.convertValue(map, CategorySaveReqDto.class);
    }
}
