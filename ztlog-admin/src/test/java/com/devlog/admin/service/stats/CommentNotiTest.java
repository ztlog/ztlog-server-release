package com.devlog.admin.service.stats;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.component.GiscusComponent;
import com.devlog.admin.service.content.ContentService;
import com.devlog.admin.service.stats.dto.request.CommentStatsReqDto;
import com.devlog.admin.service.stats.dto.response.GiscusDataResDto;
import com.devlog.core.common.enumulation.NotiType;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.noti.Noti;
import com.devlog.core.entity.user.User;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import com.devlog.core.repository.noti.NotiRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;

@DisplayName("댓글 수 동기화 - 새 댓글 알림")
class CommentNotiTest extends AdminIntegrationTestSupport {

    private static final String USER_ID = "comment-noti-test-user";

    @MockBean
    private GiscusComponent giscusComponent;

    @Autowired
    private CommentStatsService commentStatsService;

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private NotiRepository notiRepository;

    private User receiver;
    private Content content;

    @BeforeEach
    void setUp() {
        receiver = saveUser("cn-" + uid, "pw", UserStatus.ACTIVE);
        Category category = categoryRepository.save(Category.created("cn-cate-" + uid, 1, 999, USER_ID, null));
        content = contentRepository.save(Content.created("cn-" + uid, "sub", "body", category, USER_ID));
        flushAndClear();
    }

    @Test
    @DisplayName("통계 행이 없던 게시물의 첫 동기화는 알림을 만들지 않는다")
    void firstSyncDoesNotNotify() {
        sync(3);

        assertThat(notisOfReceiver()).isEmpty();
        assertThat(savedCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("저장된 값보다 댓글이 늘면 늘어난 수로 COMMENT 알림을 만든다")
    void increaseNotifies() {
        sync(1);
        sync(3);

        List<Noti> notis = notisOfReceiver();
        assertThat(notis).hasSize(1);
        assertThat(notis.get(0).getNotiType()).isEqualTo(NotiType.COMMENT);
        assertThat(notis.get(0).getMessage()).contains(content.getCtntTitle()).contains("2개");
        assertThat(notis.get(0).getLink()).isEqualTo("/admin/contents/" + content.getCtntNo());
    }

    @Test
    @DisplayName("댓글 수가 같거나 줄면 알림을 만들지 않는다")
    void sameOrDecreaseDoesNotNotify() {
        sync(3);
        sync(3);
        sync(2);

        assertThat(notisOfReceiver()).isEmpty();
        assertThat(savedCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("전체 동기화도 늘어난 게시물에 알림을 만든다")
    void syncAllNotifies() {
        sync(1);
        given(giscusComponent.fetchAllCommentCount()).willReturn(List.of(node(content.getCtntNo(), 4)));

        commentStatsService.syncAllCommentStats();
        flushAndClear();

        assertThat(notisOfReceiver()).extracting(Noti::getNotiType).containsExactly(NotiType.COMMENT);
    }

    @Test
    @DisplayName("삭제된 게시물은 댓글이 늘어도 알림을 만들지 않는다")
    void deletedContentDoesNotNotify() {
        sync(1);
        contentService.deleteContentDetail(content.getCtntNo());
        flushAndClear();

        sync(5);

        assertThat(notisOfReceiver()).isEmpty();
    }

    private void sync(int commentCnt) {
        given(giscusComponent.fetchCommentCount(anyLong())).willReturn(node(content.getCtntNo(), commentCnt));
        commentStatsService.syncCommentStats(objectMapper.convertValue(
                Map.of("ctntNo", content.getCtntNo(), "commentCnt", commentCnt), CommentStatsReqDto.class));
        flushAndClear();
    }

    private GiscusDataResDto.Node node(Long ctntNo, int commentCnt) {
        GiscusDataResDto.Comments comments = new GiscusDataResDto.Comments();
        comments.setTotalCount(commentCnt);
        GiscusDataResDto.Node node = new GiscusDataResDto.Node();
        node.setTitle("/contents/" + ctntNo);
        node.setComments(comments);
        return node;
    }

    private Integer savedCount() {
        return jdbcTemplate.queryForObject("select CMMT_CNT from contents_cmmt_stats where CTNT_NO = ?", Integer.class, content.getCtntNo());
    }

    private List<Noti> notisOfReceiver() {
        return notiRepository.findAllByUserNoOrderByNotiNoDesc(receiver.getUserNo(), Pageable.unpaged());
    }
}
