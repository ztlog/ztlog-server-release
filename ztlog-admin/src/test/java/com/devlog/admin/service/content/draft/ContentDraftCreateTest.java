package com.devlog.admin.service.content.draft;

import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.config.exception.ValidationException;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.content.ContentDraft;
import com.devlog.core.entity.tag.Tag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * 구현 계획 4번 — 초안 생성 (임시저장 — 신규)
 */
@DisplayName("초안 생성")
class ContentDraftCreateTest extends ContentDraftIntegrationTestSupport {

    @Test
    @DisplayName("초안을 만들면 생성된 초안 번호를 반환한다")
    void createReturnsDraftNo() {
        String title = "created-" + uid;
        Long draftNo = contentDraftService.createDraft(request, draftReq(null, null, title, "body", category.getCateNo(), List.of()));
        flushAndClear();

        assertThat(draftNo).isEqualTo(latestDraftNo());
        assertThat(contentDraftRepository.findById(draftNo))
                .get()
                .extracting(ContentDraft::getCtntTitle)
                .isEqualTo(title);
    }

    @Test
    @DisplayName("제목/본문/카테고리 없이도 임시저장된다")
    void createIncompleteDraft() {
        Long draftNo = createDraft(draftReq(null, null, "only-title-" + uid, null, null, null));
        flushAndClear();

        ContentDraft draft = contentDraftRepository.findById(draftNo).orElseThrow();
        assertThat(draft.getCtntNo()).isNull();
        assertThat(draft.getCtntBody()).isNull();
        assertThat(draft.getCategory()).isNull();
        assertThat(draft.getInpUser()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("새 태그명은 초안 저장 시 tags_mst에 생성되지 않고 이름만 저장된다")
    void newTagNameNotCreatedOnDraftSave() {
        String newTagName = "new-tag-" + uid;
        Long draftNo = createDraft(draftReq(null, null, "t-" + uid, null, null, List.of(tagReq(null, newTagName, 1))));
        flushAndClear();

        assertThat(countTagsByName(newTagName)).isZero();
        assertThat(contentDraftRepository.findById(draftNo).orElseThrow().getDraftTags())
                .extracting(t -> t.getTags(), t -> t.getTagName(), t -> t.getSort())
                .containsExactly(tuple(null, newTagName, 1));
    }

    @Test
    @DisplayName("tagNo가 있는 기존 태그는 Tag 엔티티와 연결된다")
    void existingTagLinked() {
        Tag tag = tagRepository.save(Tag.created("exist-tag-" + uid));
        Long draftNo = createDraft(draftReq(null, null, "t-" + uid, null, null,
                List.of(tagReq(tag.getTagNo(), tag.getTagName(), 1))));
        flushAndClear();

        assertThat(contentDraftRepository.findById(draftNo).orElseThrow().getDraftTags())
                .extracting(t -> t.getTags().getTagNo())
                .containsExactly(tag.getTagNo());
    }

    @Test
    @DisplayName("완전히 같은 태그명이 중복으로 오면 첫 항목만 저장된다")
    void duplicateTagNamesDeduplicated() {
        String name = "dup-" + uid;
        Long draftNo = createDraft(draftReq(null, null, "t-" + uid, null, null,
                List.of(tagReq(null, name, 1), tagReq(null, name, 2))));
        flushAndClear();

        assertThat(contentDraftRepository.findById(draftNo).orElseThrow().getDraftTags())
                .extracting(t -> t.getTagName(), t -> t.getSort())
                .containsExactly(tuple(name, 1));
    }

    @Test
    @DisplayName("태그명 없이 tagNo만 와도 기존 태그가 모두 저장되고 태그명은 DB 값으로 채워진다")
    void existingTagsWithoutNameAllSaved() {
        Tag tag1 = tagRepository.save(Tag.created("no-name-1-" + uid));
        Tag tag2 = tagRepository.save(Tag.created("no-name-2-" + uid));
        Long draftNo = createDraft(draftReq(null, null, "t-" + uid, null, null,
                List.of(tagReq(tag1.getTagNo(), null, 1), tagReq(tag2.getTagNo(), "", 2))));
        flushAndClear();

        assertThat(contentDraftRepository.findById(draftNo).orElseThrow().getDraftTags())
                .extracting(t -> t.getTags().getTagNo(), t -> t.getTagName(), t -> t.getSort())
                .containsExactlyInAnyOrder(
                        tuple(tag1.getTagNo(), tag1.getTagName(), 1),
                        tuple(tag2.getTagNo(), tag2.getTagName(), 2));
    }

    @Test
    @DisplayName("같은 tagNo가 중복으로 오면 첫 항목만 저장된다")
    void duplicateTagNosDeduplicated() {
        Tag tag = tagRepository.save(Tag.created("dup-no-" + uid));
        Long draftNo = createDraft(draftReq(null, null, "t-" + uid, null, null,
                List.of(tagReq(tag.getTagNo(), tag.getTagName(), 1), tagReq(tag.getTagNo(), "other-" + uid, 2))));
        flushAndClear();

        assertThat(contentDraftRepository.findById(draftNo).orElseThrow().getDraftTags())
                .extracting(t -> t.getTags().getTagNo(), t -> t.getTagName(), t -> t.getSort())
                .containsExactly(tuple(tag.getTagNo(), tag.getTagName(), 1));
    }

    @Test
    @DisplayName("기존 태그도 아니고 태그명도 없는 항목은 저장하지 않는다")
    void tagWithoutNoAndNameSkipped() {
        String name = "keep-" + uid;
        Long draftNo = createDraft(draftReq(null, null, "t-" + uid, null, null,
                List.of(tagReq(null, null, 1), tagReq(null, " ", 2), tagReq(null, name, 3))));
        flushAndClear();

        assertThat(contentDraftRepository.findById(draftNo).orElseThrow().getDraftTags())
                .extracting(t -> t.getTagName(), t -> t.getSort())
                .containsExactly(tuple(name, 3));
    }

    @Test
    @DisplayName("없는 ctntNo로 수정 초안을 만들면 DataNotFoundException")
    void createWithUnknownCtntNo() {
        assertThatThrownBy(() -> contentDraftService.createDraft(request,
                draftReq(null, Long.MAX_VALUE, "t-" + uid, null, null, null)))
                .isInstanceOf(DataNotFoundException.class);
    }

    @Test
    @DisplayName("같은 글의 수정 초안이 이미 있으면 ValidationException이고 초안은 하나만 남는다")
    void createDuplicateEditDraft() {
        Content origin = savePublishedContent("origin-" + uid, List.of());
        createDraft(draftReq(null, origin.getCtntNo(), "edit-1-" + uid, null, null, null));
        flushAndClear();

        assertThatThrownBy(() -> contentDraftService.createDraft(request,
                draftReq(null, origin.getCtntNo(), "edit-2-" + uid, null, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThat(countDraftsByTitleSuffix(uid)).isEqualTo(1);
    }

    @Test
    @DisplayName("신규 글 초안은 여러 개 만들 수 있다")
    void createMultipleNewDrafts() {
        createDraft(draftReq(null, null, "new-1-" + uid, null, null, null));
        createDraft(draftReq(null, null, "new-2-" + uid, null, null, null));
        flushAndClear();

        assertThat(countDraftsByTitleSuffix(uid)).isEqualTo(2);
    }

    @Test
    @DisplayName("없는 cateNo로 만들면 DataNotFoundException")
    void createWithUnknownCateNo() {
        assertThatThrownBy(() -> contentDraftService.createDraft(request,
                draftReq(null, null, "t-" + uid, null, Long.MAX_VALUE, null)))
                .isInstanceOf(DataNotFoundException.class);
    }
}