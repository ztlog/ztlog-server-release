package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.content.dto.request.ContentDraftReqDto;
import com.devlog.admin.service.content.dto.request.ContentReqDto;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("게시물 - 삭제글 제외 / 파일 정보 저장 / 상세 응답")
class ContentServiceTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "content-test-user";

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentDraftService contentDraftService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private MockHttpServletRequest request;
    private Category category;

    @BeforeEach
    void setUp() {
        request = requestAs(USER_ID);
        category = categoryRepository.save(Category.created("content-test-cate-" + uid, 1, 999, USER_ID, null));
        flushAndClear();
    }

    @Test
    @DisplayName("검색 결과와 건수에서 소프트 삭제된 게시물은 빠진다")
    void searchExcludesDeletedContent() {
        Content alive = contentRepository.save(Content.created("search-" + uid + "-alive", "sub", "body", category, USER_ID));
        Content deleted = contentRepository.save(Content.created("search-" + uid + "-deleted", "sub", "body", category, USER_ID));
        flushAndClear();
        softDelete(deleted.getCtntNo());

        ContentListResDto result = contentService.searchContentList(SearchType.TITLE, "search-" + uid, 1);

        assertThat(result.getTotalCount()).isEqualTo(1);
        assertThat(result.getCount()).isEqualTo(1);
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo).containsExactly(alive.getCtntNo());
    }

    @Test
    @DisplayName("목록 전체 건수와 목록에서 소프트 삭제된 게시물은 빠진다")
    void listExcludesDeletedContent() {
        Content deleted = contentRepository.save(Content.created("list-" + uid + "-deleted", "sub", "body", category, USER_ID));
        flushAndClear();
        softDelete(deleted.getCtntNo());
        int expectedTotal = jdbcTemplate.queryForObject("select count(*) from contents_mst where DELETED_YN = 'N'", Integer.class);

        ContentListResDto result = contentService.getContentList(1);

        assertThat(result.getTotalCount()).isEqualTo(expectedTotal);
        assertThat(result.getCount()).isEqualTo(result.getList().size());
        // 가장 최근 글이라 1페이지에 있었을 것이므로, 빠졌는지 확인할 수 있다
        assertThat(result.getList()).extracting(ContentResDto::getCtntNo).doesNotContain(deleted.getCtntNo());
    }

    @Test
    @DisplayName("게시물을 등록하면 파일 정보가 저장되고 상세 응답에 카테고리 번호와 함께 내려간다")
    void createSavesFileInfo() {
        String title = "file-" + uid;
        contentService.createContentDetail(request, contentReq(null, title, "/images", "thumb", "png"));
        flushAndClear();

        Long ctntNo = findCtntNo(title);
        ContentResDto detail = contentService.getContentDetail(ctntNo);

        assertThat(detail.getPath()).isEqualTo("/images");
        assertThat(detail.getName()).isEqualTo("thumb");
        assertThat(detail.getExt()).isEqualTo("png");
        assertThat(detail.getCateNo()).isEqualTo(category.getCateNo());
    }

    @Test
    @DisplayName("수정하면 요청한 파일 정보로 그대로 바뀐다")
    void updateReplacesFileInfo() {
        String title = "file-" + uid;
        contentService.createContentDetail(request, contentReq(null, title, "/images", "thumb", "png"));
        flushAndClear();
        Long ctntNo = findCtntNo(title);

        contentService.updateContentDetail(request, contentReq(ctntNo, title, "/images-v2", "thumb-v2", "webp"));
        flushAndClear();

        Map<String, Object> row = fileInfo(ctntNo);
        assertThat(row.get("CTNT_PATH")).isEqualTo("/images-v2");
        assertThat(row.get("CTNT_NAME")).isEqualTo("thumb-v2");
        assertThat(row.get("CTNT_EXT")).isEqualTo("webp");
    }

    @Test
    @DisplayName("수정할 때 파일 정보가 null이나 빈 문자열이면 썸네일이 지워지고 null로 저장된다")
    void updateClearsFileInfoWhenNullOrBlank() {
        String nullTitle = "file-null-" + uid;
        String blankTitle = "file-blank-" + uid;
        contentService.createContentDetail(request, contentReq(null, nullTitle, "/images", "thumb", "png"));
        contentService.createContentDetail(request, contentReq(null, blankTitle, "/images", "thumb", "png"));
        flushAndClear();
        Long nullCtntNo = findCtntNo(nullTitle);
        Long blankCtntNo = findCtntNo(blankTitle);

        contentService.updateContentDetail(request, contentReq(nullCtntNo, nullTitle, null, null, null));
        contentService.updateContentDetail(request, contentReq(blankCtntNo, blankTitle, "", "", ""));
        flushAndClear();

        assertThat(fileInfo(nullCtntNo)).allSatisfy((k, v) -> assertThat(v).isNull());
        assertThat(fileInfo(blankCtntNo)).allSatisfy((k, v) -> assertThat(v).isNull());
    }

    @Test
    @DisplayName("초안을 빈 문자열 파일 정보로 저장하면 null로 저장된다")
    void draftSavesBlankFileInfoAsNull() {
        Long draftNo = createDraft(draftReq(null, "draft-blank-" + uid, "", "", ""));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "select CTNT_PATH, CTNT_NAME, CTNT_EXT from contents_draft where DRAFT_NO = ?", draftNo);
        assertThat(row).allSatisfy((k, v) -> assertThat(v).isNull());
    }

    @Test
    @DisplayName("신규 초안을 발행하면 초안의 파일 정보가 게시물로 옮겨진다")
    void publishNewDraftCopiesFileInfo() {
        String title = "draft-file-" + uid;
        Long draftNo = createDraft(draftReq(null, title, "/draft", "cover", "jpg"));

        contentDraftService.publish(request, draftNo);
        flushAndClear();

        Map<String, Object> row = fileInfo(findCtntNo(title));
        assertThat(row.get("CTNT_PATH")).isEqualTo("/draft");
        assertThat(row.get("CTNT_NAME")).isEqualTo("cover");
        assertThat(row.get("CTNT_EXT")).isEqualTo("jpg");
    }

    @Test
    @DisplayName("수정 초안을 발행하면 초안의 파일 정보로 그대로 바뀐다 (초안에 없는 항목은 비워진다)")
    void publishEditDraftCopiesFileInfo() {
        String title = "draft-file-" + uid;
        contentService.createContentDetail(request, contentReq(null, title, "/images", "thumb", "png"));
        flushAndClear();
        Long ctntNo = findCtntNo(title);

        Long draftNo = createDraft(draftReq(ctntNo, title, null, "cover", "jpg"));
        contentDraftService.publish(request, draftNo);
        flushAndClear();

        Map<String, Object> row = fileInfo(ctntNo);
        assertThat(row.get("CTNT_PATH")).isNull();
        assertThat(row.get("CTNT_NAME")).isEqualTo("cover");
        assertThat(row.get("CTNT_EXT")).isEqualTo("jpg");
    }

    private ContentReqDto.ContentReqInfoDto contentReq(Long ctntNo, String title, String path, String name, String ext) {
        Map<String, Object> map = new HashMap<>();
        map.put("ctntNo", ctntNo);
        map.put("title", title);
        map.put("subTitle", "sub");
        map.put("body", "body");
        map.put("cateNo", category.getCateNo());
        map.put("tags", List.of());
        map.put("path", path);
        map.put("name", name);
        map.put("ext", ext);
        return objectMapper.convertValue(map, ContentReqDto.ContentReqInfoDto.class);
    }

    private ContentDraftReqDto draftReq(Long ctntNo, String title, String path, String name, String ext) {
        Map<String, Object> map = new HashMap<>();
        map.put("ctntNo", ctntNo);
        map.put("title", title);
        map.put("body", "draft-body");
        map.put("cateNo", category.getCateNo());
        map.put("tags", List.of());
        map.put("path", path);
        map.put("name", name);
        map.put("ext", ext);
        return objectMapper.convertValue(map, ContentDraftReqDto.class);
    }

    private Long createDraft(ContentDraftReqDto reqDto) {
        Long draftNo = contentDraftService.createDraft(request, reqDto);
        flushAndClear();
        return draftNo;
    }

    private Long findCtntNo(String title) {
        return jdbcTemplate.queryForObject(
                "select CTNT_NO from contents_mst where CTNT_TITLE = ? and DELETED_YN = 'N'", Long.class, title);
    }

    private Map<String, Object> fileInfo(Long ctntNo) {
        return jdbcTemplate.queryForMap("select CTNT_PATH, CTNT_NAME, CTNT_EXT from contents_dtl where CTNT_NO = ?", ctntNo);
    }

    private void softDelete(Long ctntNo) {
        // ContentDetail이 cascade ALL이라 repository.delete()는 상세를 물리 삭제할 수 있어 컬럼만 직접 갱신
        jdbcTemplate.update("update contents_mst set DELETED_YN = 'Y' where CTNT_NO = ?", ctntNo);
    }
}
