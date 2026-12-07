package com.devlog.admin.service.tag;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.tag.dto.response.TagCountResDto;
import com.devlog.admin.service.tag.dto.response.TagListResDto;
import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.entity.tag.Tag;
import com.devlog.core.repository.tag.TagRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("태그 목록 페이징")
class TagListPagingTest extends AdminIntegrationTestSupport {

    @Autowired
    private TagService tagService;

    @Autowired
    private TagRepository tagRepository;

    @Test
    @DisplayName("전체 건수는 페이지 크기가 아니라 tags_mst 전체 건수이고, 다음 페이지를 조회할 수 있다")
    void totalCountIsWholeTableCount() {
        // 한 페이지를 넘도록 태그를 추가
        List<Tag> tags = new ArrayList<>();
        for (int i = 0; i < CommonConstants.PAGE_LIST_SIZE + 1; i++) {
            tags.add(Tag.created("paging-" + uid + "-" + i));
        }
        tagRepository.saveAll(tags);
        flushAndClear();
        int expectedTotal = jdbcTemplate.queryForObject("select count(*) from tags_mst", Integer.class);

        TagListResDto page1 = tagService.getTagList(1);
        TagListResDto page2 = tagService.getTagList(2);

        assertThat(page1.getTotalCount()).isEqualTo(expectedTotal);
        assertThat(page1.getTotalPages()).isEqualTo((int) Math.ceil((double) expectedTotal / CommonConstants.PAGE_LIST_SIZE));
        assertThat(page1.getHasNext()).isTrue();
        assertThat(page1.getList()).hasSize(CommonConstants.PAGE_LIST_SIZE);
        assertThat(page1.getCount()).isEqualTo(page1.getList().size());

        assertThat(page2.getList()).isNotEmpty();
        assertThat(page2.getCount()).isEqualTo(page2.getList().size());
        assertThat(page2.getList()).extracting(TagCountResDto::getTagNo)
                .doesNotContainAnyElementsOf(page1.getList().stream().map(TagCountResDto::getTagNo).toList());
    }

    @Test
    @DisplayName("마지막 페이지의 count는 실제로 내려간 건수다")
    void lastPageCountIsActualSize() {
        tagRepository.save(Tag.created("paging-" + uid));
        flushAndClear();
        int total = jdbcTemplate.queryForObject("select count(*) from tags_mst", Integer.class);
        int lastPage = (int) Math.ceil((double) total / CommonConstants.PAGE_LIST_SIZE);
        int expectedSize = total - (lastPage - 1) * CommonConstants.PAGE_LIST_SIZE;

        TagListResDto result = tagService.getTagList(lastPage);

        assertThat(result.getList()).hasSize(expectedSize);
        assertThat(result.getCount()).isEqualTo(expectedSize);
        assertThat(result.getHasNext()).isFalse();
    }
}
