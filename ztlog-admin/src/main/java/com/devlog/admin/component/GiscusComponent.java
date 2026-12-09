package com.devlog.admin.component;

import com.devlog.admin.service.stats.dto.response.GiscusDataResDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Map;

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

    // 프론트(ztlog-web-ui Comments.tsx)가 게시물마다 만드는 Discussion 제목. CommonConstants.POST_ID_PATTERN과 형식을 맞춘다.
    private static final String DISCUSSION_TITLE_FORMAT = "/contents/%d";

    private static final String SEARCH_DISCUSSION_QUERY =
            "query($q: String!) { search(query: $q, type: DISCUSSION, first: 20) { nodes { ... on Discussion { title comments { totalCount } } } } }";

    /**
     * 특정 게시물의 Discussion 댓글 총합 조회
     * Discussion 번호는 게시물 번호와 무관하므로 제목('/contents/{게시물 번호}')으로 검색하고,
     * 검색은 부분 일치(예: /contents/1 검색 시 /contents/12)도 돌려주므로 제목이 정확히 같은 것만 쓴다.
     *
     * @param ctntNo 게시물 번호
     * @return 게시물의 Discussion (아직 댓글 Discussion이 없으면 null)
     */
    public GiscusDataResDto.Node fetchCommentCount(Long ctntNo) {
        String title = String.format(DISCUSSION_TITLE_FORMAT, ctntNo);
        String searchQuery = String.format("repo:%s/%s in:title \"%s\"", userName, commentRepo, title);
        Map<String, Object> body = Map.of(
                "query", SEARCH_DISCUSSION_QUERY,
                "variables", Map.of("q", searchQuery)
        );

        return webClient.post()
                .uri(githubUrl)
                .header(HttpHeaders.AUTHORIZATION, "bearer " + githubToken)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(GiscusDataResDto.class)
                .blockOptional()
                .map(GiscusDataResDto::getSearchNodes)
                .orElse(Collections.emptyList())
                .stream()
                .filter(node -> title.equals(node.getTitle()))
                .findFirst()
                .orElse(null);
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
                .map(GiscusDataResDto::getNodes) // DTO에 작성하신 getNodes() 호출
                .orElse(Collections.emptyList());
    }

}
