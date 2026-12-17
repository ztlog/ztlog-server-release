package com.devlog.admin.component;

import com.devlog.admin.service.stats.dto.response.GiscusDataResDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class GiscusComponent {

    private final WebClient webClient;

    @Value("${github.url}")
    private String githubUrl;

    @Value("${github.token}")
    private String githubToken;

    @Value("${github.user.name}")
    private String userName;

    @Value("${github.user.comment-repo}")
    private String commentRepo;

    // 게시물마다 만드는 Discussion 제목 형식
    private static final String DISCUSSION_TITLE_FORMAT = "/contents/%d";

    private static final String DISCUSSION_PAGE_QUERY =
            "query($owner: String!, $name: String!, $cursor: String) { repository(owner: $owner, name: $name) { discussions(first: 100, after: $cursor) { pageInfo { hasNextPage endCursor } nodes { title comments { totalCount } } } } }";

    /**
     * 특정 게시물의 Discussion 댓글 총합 조회
     *
     * @param ctntNo 게시물 번호
     * @return 게시물의 Discussion (아직 댓글 Discussion이 없으면 null)
     */
    public GiscusDataResDto.Node fetchCommentCount(Long ctntNo) {
        String title = String.format(DISCUSSION_TITLE_FORMAT, ctntNo);
        String cursor = null;

        do {
            GiscusDataResDto page = fetchDiscussionPage(cursor);
            Optional<GiscusDataResDto.Node> found = page.getNodes().stream()
                    .filter(node -> title.equals(node.getTitle()))
                    .findFirst();
            if (found.isPresent()) {
                return found.get();
            }

            GiscusDataResDto.PageInfo pageInfo = page.getPageInfo();
            cursor = null;
            if (Objects.nonNull(pageInfo) && pageInfo.isHasNextPage()) {
                cursor = pageInfo.getEndCursor();
            }
        } while (Objects.nonNull(cursor));

        return null;
    }

    private GiscusDataResDto fetchDiscussionPage(String cursor) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("owner", userName);
        variables.put("name", commentRepo);
        variables.put("cursor", cursor);

        return webClient.post()
                .uri(githubUrl)
                .header(HttpHeaders.AUTHORIZATION, "bearer " + githubToken)
                .bodyValue(Map.of("query", DISCUSSION_PAGE_QUERY, "variables", variables))
                .retrieve()
                .bodyToMono(GiscusDataResDto.class)
                .blockOptional()
                .orElseGet(GiscusDataResDto::new);
    }

    public List<GiscusDataResDto.Node> fetchAllCommentCount() {
        String query = String.format("{ \"query\": \"query { repository(owner: \\\"%s\\\", name: \\\"%s\\\") { discussions(first: 100) { nodes { title comments { totalCount } } } } }\" }",
                userName, commentRepo);

        return webClient.post()
                .uri(githubUrl)
                .header(HttpHeaders.AUTHORIZATION, "bearer " + githubToken)
                .bodyValue(query)
                .retrieve()
                .bodyToMono(GiscusDataResDto.class)
                .blockOptional()
                .map(GiscusDataResDto::getNodes)
                .orElse(Collections.emptyList());
    }

}
