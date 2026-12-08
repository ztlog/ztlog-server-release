package com.devlog.admin.service.content;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.content.dto.request.ContentDraftReqDto;
import com.devlog.admin.service.content.dto.request.ContentReqDto;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 본문(contents_dtl)만 바뀌어도 게시물 수정일(contents_mst.UPD_DTTM)이 갱신되는지 확인한다.
 * 블로그 사이트맵의 lastmod가 이 값을 쓴다.
 */
@DisplayName("게시물 수정일 - 본문만 수정해도 갱신")
class ContentUpdDttmTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "upd-dttm-test-user";

    /** 수정 전 수정일을 이 값으로 돌려놓고, 수정 후 이보다 뒤인지 비교한다 (같은 초 안에 끝나는 테스트에서도 구분되도록) */
    private static final LocalDateTime PAST = LocalDateTime.of(2000, 1, 1, 0, 0, 0);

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
    private Content content;

    @BeforeEach
    void setUp() {
        request = requestAs(USER_ID);
        category = categoryRepository.save(Category.created("upd-dttm-cate-" + uid, 1, 999, USER_ID, null));
        content = contentRepository.save(Content.created("upd-dttm-" + uid, "sub", "body-v1", category, USER_ID));
        flushAndClear();
        jdbcTemplate.update("update contents_mst set UPD_DTTM = ? where CTNT_NO = ?", PAST, content.getCtntNo());
    }

    @Test
    @DisplayName("수정 API로 본문만 바꿔도 게시물 수정일이 갱신된다")
    void updateBodyOnlyRefreshesUpdDttm() {
        contentService.updateContentDetail(request, contentReq("body-v2"));
        flushAndClear();

        assertThat(body()).isEqualTo("body-v2");
        assertThat(updDttm()).isAfter(PAST);
    }

    @Test
    @DisplayName("수정 초안을 발행해 본문만 바꿔도 게시물 수정일이 갱신된다")
    void publishEditBodyOnlyRefreshesUpdDttm() {
        Long draftNo = contentDraftService.createDraft(request, draftReq("body-v2"));
        flushAndClear();

        contentDraftService.publish(request, draftNo);
        flushAndClear();

        assertThat(body()).isEqualTo("body-v2");
        assertThat(updDttm()).isAfter(PAST);
    }

    /** 제목·부제목·카테고리·작성자·태그는 그대로 두고 본문만 바꾼 수정 요청 */
    private ContentReqDto.ContentReqInfoDto contentReq(String body) {
        Map<String, Object> map = new HashMap<>();
        map.put("ctntNo", content.getCtntNo());
        map.put("title", content.getCtntTitle());
        map.put("subTitle", content.getCtntSubTitle());
        map.put("body", body);
        map.put("cateNo", category.getCateNo());
        map.put("tags", List.of());
        return objectMapper.convertValue(map, ContentReqDto.ContentReqInfoDto.class);
    }

    /** 제목·부제목·카테고리·태그는 그대로 두고 본문만 바꾼 수정 초안 */
    private ContentDraftReqDto draftReq(String body) {
        Map<String, Object> map = new HashMap<>();
        map.put("ctntNo", content.getCtntNo());
        map.put("title", content.getCtntTitle());
        map.put("subTitle", content.getCtntSubTitle());
        map.put("body", body);
        map.put("cateNo", category.getCateNo());
        map.put("tags", List.of());
        return objectMapper.convertValue(map, ContentDraftReqDto.class);
    }

    private LocalDateTime updDttm() {
        return jdbcTemplate.queryForObject("select UPD_DTTM from contents_mst where CTNT_NO = ?", LocalDateTime.class, content.getCtntNo());
    }

    private String body() {
        return jdbcTemplate.queryForObject("select CTNT_BODY from contents_dtl where CTNT_NO = ?", String.class, content.getCtntNo());
    }
}
