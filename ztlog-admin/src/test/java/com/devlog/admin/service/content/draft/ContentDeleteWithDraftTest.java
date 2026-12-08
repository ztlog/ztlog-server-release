package com.devlog.admin.service.content.draft;

import com.devlog.admin.service.content.ContentService;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.tag.Tag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("게시물 삭제 - 수정 초안 함께 삭제")
class ContentDeleteWithDraftTest extends ContentDraftIntegrationTestSupport {

    @Autowired
    private ContentService contentService;

    @Test
    @DisplayName("게시물을 삭제하면 그 글의 수정 초안과 초안 태그도 함께 삭제된다")
    void deleteContentRemovesEditDraft() {
        Tag tag = tagRepository.save(Tag.created("del-" + uid));
        Content content = savePublishedContent("del-" + uid, List.of(tag));
        Long draftNo = createDraft(draftReq(null, content.getCtntNo(), "del-edit-" + uid, "body", category.getCateNo(),
                List.of(tagReq(tag.getTagNo(), tag.getTagName(), 1), tagReq(null, "del-new-" + uid, 2))));
        flushAndClear();
        assertThat(countDraftTags(draftNo)).isEqualTo(2);

        contentService.deleteContentDetail(content.getCtntNo());
        flushAndClear();

        assertThat(contentDraftRepository.findById(draftNo)).isEmpty();
        assertThat(countDraftTags(draftNo)).isZero();
    }

    @Test
    @DisplayName("다른 글의 수정 초안과 신규 글 초안은 남는다")
    void deleteContentKeepsOtherDrafts() {
        Content target = savePublishedContent("del-target-" + uid, List.of());
        Content other = savePublishedContent("del-other-" + uid, List.of());
        createDraft(draftReq(null, target.getCtntNo(), "target-edit-" + uid, "body", category.getCateNo(), List.of()));
        Long otherEditDraftNo = createDraft(draftReq(null, other.getCtntNo(), "other-edit-" + uid, "body", category.getCateNo(), List.of()));
        Long newDraftNo = createDraft(draftReq(null, null, "new-" + uid, "body", category.getCateNo(), List.of()));
        flushAndClear();

        contentService.deleteContentDetail(target.getCtntNo());
        flushAndClear();

        assertThat(contentDraftRepository.findById(otherEditDraftNo)).isPresent();
        assertThat(contentDraftRepository.findById(newDraftNo)).isPresent();
    }
}
