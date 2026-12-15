package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.content.dto.request.ContentReqDto;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.admin.service.tag.TagService;
import com.devlog.admin.service.tag.dto.response.TagCountResDto;
import com.devlog.core.common.enumulation.SearchType;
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

/**
 * 게시물을 소프트 삭제해도 태그 연결(contents_tags)은 남고,
 * 태그 조회·글 수·필터·검색에서는 삭제된 글이 빠지는지 확인한다.
 * <p>
 * 구조: 태그 tag 하나에 게시물 alive, deleted 두 개가 달려 있고, deleted를 삭제한다.
 */
@DisplayName("게시물 소프트 삭제 - 태그 연결 유지와 조회 제외")
class ContentSoftDeleteTagTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "soft-delete-tag-test-user";

    @Autowired
    private ContentService contentService;

    @Autowired
    private TagService tagService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TagRepository tagRepository;

    private Tag tag;
    private Content alive;
    private Content deleted;

    @BeforeEach
    void setUp() {
        Category category = categoryRepository.save(Category.created("sdt-cate-" + uid, 1, 999, USER_ID, null));
        tag = tagRepository.save(Tag.created("sdt-tag-" + uid));
        alive = contentRepository.save(Content.created("sdt-" + uid + "-alive", "sub", "body", category, USER_ID));
        deleted = contentRepository.save(Content.created("sdt-" + uid + "-deleted", "sub", "body", category, USER_ID));
        contentTagRepository.saveAll(List.of(
                ContentTag.created(tag, 1, alive),
                ContentTag.created(tag, 1, deleted)));
        flushAndClear();

        contentService.deleteContentDetail(deleted.getCtntNo());
        flushAndClear();
    }

    private int countLinks(Long ctntNo) {
        return jdbcTemplate.queryForObject("select count(*) from contents_tags where CTNT_NO = ?", Integer.class, ctntNo);
    }

    @Test
    @DisplayName("소프트 삭제해도 태그 연결은 DB에 남는다")
    void linkIsKept() {
        assertThat(countLinks(deleted.getCtntNo())).isEqualTo(1);
    }

    @Test
    @DisplayName("태그 상세의 글 목록에 삭제된 글이 나오지 않는다")
    void tagDetailExcludesDeleted() {
        assertThat(tagService.getTagDetail(tag.getTagNo()).getContents())
                .extracting(ContentReqDto::getCtntNo)
                .containsExactly(alive.getCtntNo());
    }

    @Test
    @DisplayName("태그 목록의 글 수에 삭제된 글이 들어가지 않는다")
    void tagListCountExcludesDeleted() {
        TagCountResDto res = tagService.getTagList(1).getList().stream()
                .filter(t -> t.getTagNo().equals(tag.getTagNo()))
                .findFirst().orElseThrow();
        assertThat(res.getTagCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("글 수 순 태그 목록(JPA)에도 삭제된 글이 들어가지 않는다")
    void tagOrderByCountExcludesDeleted() {
        Tag found = tagRepository.findAllOrderByContentCount().stream()
                .filter(t -> t.getTagNo().equals(tag.getTagNo()))
                .findFirst().orElseThrow();
        assertThat(found.getContentTags()).hasSize(1);
    }

    @Test
    @DisplayName("태그 필터와 태그명 검색에 삭제된 글이 나오지 않는다")
    void filterAndSearchExcludeDeleted() {
        ContentListResDto byTagNo = contentService.getContentList(1, null, tag.getTagNo());
        assertThat(byTagNo.getTotalCount()).isEqualTo(1);
        assertThat(byTagNo.getList()).extracting(ContentResDto::getCtntNo).containsExactly(alive.getCtntNo());

        ContentListResDto byTagName = contentService.searchContentList(SearchType.TAG, tag.getTagName(), 1);
        assertThat(byTagName.getTotalCount()).isEqualTo(1);
        assertThat(byTagName.getList()).extracting(ContentResDto::getCtntNo).containsExactly(alive.getCtntNo());
    }

    @Test
    @DisplayName("태그를 삭제하면 삭제된 글의 연결까지 모두 지워진다")
    void deleteTagRemovesAllLinks() {
        tagService.deleteTagDetail(tag.getTagNo());
        flushAndClear();

        assertThat(countLinks(alive.getCtntNo())).isZero();
        assertThat(countLinks(deleted.getCtntNo())).isZero();
    }
}
