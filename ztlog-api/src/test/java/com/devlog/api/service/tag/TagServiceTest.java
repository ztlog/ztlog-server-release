package com.devlog.api.service.tag;

import com.devlog.api.service.tag.dto.TagResDto;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.utils.PageUtils;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.content.ContentTag;
import com.devlog.core.entity.tag.Tag;
import com.devlog.core.repository.content.ContentRepository;
import com.devlog.core.repository.tag.TagRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("공개 태그 - 사용 안 함 카테고리 글 숨김")
class TagServiceTest {

    private final TagRepository tagRepository = mock(TagRepository.class);
    private final ContentRepository contentRepository = mock(ContentRepository.class);
    private final PageUtils pageUtils = mock(PageUtils.class);
    private final TagService tagService = new TagService(tagRepository, contentRepository, pageUtils);

    @Test
    @DisplayName("태그 글 수는 사용 안 함 카테고리의 글을 빼고 세며 그 수로 정렬한다")
    void tagCountExcludesHiddenCategories() {
        Category shown = category(1L);
        Category hidden = category(2L);
        hidden.updatedUseYn(UseYN.N);
        Tag mostlyHidden = tag(10L, content(shown), content(hidden), content(hidden));
        Tag allShown = tag(20L, content(shown), content(null));
        when(tagRepository.findAllOrderByContentCount()).thenReturn(List.of(mostlyHidden, allShown));

        List<TagResDto> list = tagService.getTagList();

        assertThat(list).extracting(TagResDto::getTagNo).containsExactly(20L, 10L);
        assertThat(list).extracting(TagResDto::getCount).containsExactly(2, 1);
    }

    @Test
    @DisplayName("태그별 글 목록은 공개 태그 조회를 쓴다")
    void tagContentListExcludesHiddenCategories() {
        when(tagRepository.existsById(10L)).thenReturn(true);
        PageRequest pageable = PageRequest.of(0, 5);
        when(pageUtils.getPageable(1, Content.class)).thenReturn(pageable);
        when(contentRepository.findContentsByTagNo(10L, UseYN.Y, pageable)).thenReturn(Page.empty());

        tagService.getTagContentList(10, 1);

        verify(contentRepository).findContentsByTagNo(10L, UseYN.Y, pageable);
    }

    private Category category(Long cateNo) {
        Category category = Category.created("cate-" + cateNo, 1, 1, "admin", null);
        ReflectionTestUtils.setField(category, "cateNo", cateNo);
        return category;
    }

    private Content content(Category category) {
        return Content.created("title", "sub", "body", category, "admin");
    }

    private Tag tag(Long tagNo, Content... contents) {
        Tag tag = Tag.created("tag-" + tagNo);
        ReflectionTestUtils.setField(tag, "tagNo", tagNo);
        for (Content content : contents) {
            tag.getContentTags().add(ContentTag.created(tag, 1, content));
        }
        return tag;
    }
}
