package com.devlog.admin.component;

import com.devlog.admin.service.stats.dto.response.DailyStatsResDto;
import com.google.api.services.searchconsole.v1.SearchConsole;
import com.google.api.services.searchconsole.v1.model.ApiDataRow;
import com.google.api.services.searchconsole.v1.model.SearchAnalyticsQueryRequest;
import com.google.api.services.searchconsole.v1.model.SearchAnalyticsQueryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Google Search Console - 게시물별 조회수 조회")
class GoogleSearchConsoleTest {

    private final GoogleSearchConsole googleSearchConsole = new GoogleSearchConsole();
    private final SearchConsole searchConsole = mock(SearchConsole.class, RETURNS_DEEP_STUBS);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(googleSearchConsole, "siteUrl", "sc-domain:example.com");
        ReflectionTestUtils.setField(googleSearchConsole, "searchConsole", searchConsole);
    }

    @Test
    @DisplayName("번호 앞부분만 같은 다른 게시물(/contents/10, /contents/105)의 행은 빠진다")
    void excludesOtherContentsWithSamePrefix() throws Exception {
        SearchAnalyticsQueryResponse response = new SearchAnalyticsQueryResponse().setRows(List.of(
                row("https://example.com/contents/1", 3),
                row("https://example.com/contents/10", 50),
                row("https://example.com/contents/105", 70),
                row("https://example.com/contents/1?ref=home", 2)));
        when(searchConsole.searchanalytics().query(anyString(), any()).execute()).thenReturn(response);

        List<DailyStatsResDto> result = googleSearchConsole.fetchContentViews("2026-12-01", "2026-12-20", 1L);

        assertThat(result).extracting(DailyStatsResDto::getCtntNo).containsOnly(1L);
        assertThat(result.stream().mapToLong(DailyStatsResDto::getViewCnt).sum()).isEqualTo(5L);
    }

    @Test
    @DisplayName("조회 행 수를 10개로 자르지 않는다")
    void requestsMoreThanTenRows() throws Exception {
        when(searchConsole.searchanalytics().query(anyString(), any()).execute())
                .thenReturn(new SearchAnalyticsQueryResponse());

        googleSearchConsole.fetchContentViews("2026-12-01", "2026-12-20", 1L);

        ArgumentCaptor<SearchAnalyticsQueryRequest> captor = ArgumentCaptor.forClass(SearchAnalyticsQueryRequest.class);
        // 스텁 설정 호출도 한 번으로 세므로 마지막 호출(실제 조회)의 요청을 확인
        verify(searchConsole.searchanalytics(), atLeastOnce()).query(anyString(), captor.capture());
        assertThat(captor.getValue().getRowLimit()).isGreaterThan(10);
    }

    private ApiDataRow row(String pageUrl, double clicks) {
        return new ApiDataRow()
                .setKeys(List.of(pageUrl))
                .setClicks(clicks)
                .setImpressions(clicks * 10)
                .setCtr(0.1)
                .setPosition(1.0);
    }
}
