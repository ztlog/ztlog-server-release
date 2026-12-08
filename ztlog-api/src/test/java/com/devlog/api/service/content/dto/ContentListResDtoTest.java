package com.devlog.api.service.content.dto;

import com.devlog.core.entity.content.Content;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 공개 게시물 목록 응답(컨텐츠 목록·검색·카테고리별·태그별 공통) 형식 확인.
 * 블로그 프론트가 기존 응답 형식에 맞춰 동작 중이므로, 기존 필드는 그대로 두고 수정일(updDttm)만 추가됐는지 본다.
 */
@DisplayName("공개 게시물 목록 응답")
class ContentListResDtoTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    @DisplayName("목록 항목에 수정일(updDttm)이 작성일과 같은 형식으로 들어간다")
    void listItemHasUpdDttm() {
        Content content = content(LocalDateTime.of(2026, 11, 1, 9, 0, 0), LocalDateTime.of(2026, 12, 8, 10, 30, 15));

        JsonNode item = firstItem(content);

        assertThat(item.get("inpDttm").asText()).isEqualTo("2026-11-01 09:00:00");
        assertThat(item.get("updDttm").asText()).isEqualTo("2026-12-08 10:30:15");
    }

    @Test
    @DisplayName("목록 항목의 기존 필드는 그대로이고 updDttm만 추가된다")
    void listItemKeepsExistingFields() {
        JsonNode item = firstItem(content(LocalDateTime.of(2026, 11, 1, 9, 0, 0), LocalDateTime.of(2026, 11, 1, 9, 0, 0)));

        assertThat(fieldNames(item)).containsExactlyInAnyOrder(
                "ctntNo", "title", "subTitle", "category", "tags", "inpUser", "inpDttm", "updDttm");
    }

    private Content content(LocalDateTime inpDttm, LocalDateTime updDttm) {
        Content content = Content.created("title", "sub", "body", null, "admin");
        ReflectionTestUtils.setField(content, "ctntNo", 1L);
        // 저장 시 Auditing이 채우는 값을 직접 넣음 (BaseTimeEntity의 private 필드)
        ReflectionTestUtils.setField(content, "inpDttm", inpDttm);
        ReflectionTestUtils.setField(content, "updDttm", updDttm);
        return content;
    }

    private JsonNode firstItem(Content content) {
        ContentListResDto dto = ContentListResDto.of(new PageImpl<>(List.of(content), PageRequest.of(0, 10), 1));
        return objectMapper.valueToTree(dto).get("list").get(0);
    }

    private List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        Iterator<String> it = node.fieldNames();
        it.forEachRemaining(names::add);
        return names;
    }
}
