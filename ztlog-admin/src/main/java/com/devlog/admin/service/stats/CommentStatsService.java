package com.devlog.admin.service.stats;

import com.devlog.admin.component.GiscusComponent;
import com.devlog.admin.service.stats.dto.request.CommentStatsReqDto;
import com.devlog.admin.service.stats.dto.response.CommentStatsResDto;
import com.devlog.admin.service.stats.dto.response.GiscusDataResDto;
import com.devlog.admin.mapper.stats.CommentStatsMapper;
import com.devlog.admin.service.noti.NotiService;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.content.Content;
import com.devlog.core.repository.content.ContentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class CommentStatsService {

    private final CommentStatsMapper commentStatsMapper;
    private final GiscusComponent giscusComponent;
    private final ContentRepository contentRepository;
    private final NotiService notiService;

    public void syncCommentStats(CommentStatsReqDto reqDto) {
        GiscusDataResDto.Node node = giscusComponent.fetchCommentCount(reqDto.getCtntNo());

        // null check
        Optional.ofNullable(node).orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_COMMENT));

        // 통계 테이블 업데이트 (Upsert), 댓글이 늘었으면 알림
        saveCommentCount(reqDto.getCtntNo(), node.getComments().getTotalCount());

    }

    public void syncAllCommentStats() {
        List<GiscusDataResDto.Node> nodes = giscusComponent.fetchAllCommentCount();
        // 스트림 안에서 변환과 필터링을 한꺼번에 처리 (가장 권장되는 방식)
        List<CommentStatsReqDto> nodeList = nodes.stream()
                .map(CommentStatsReqDto::convertToDto)
                .flatMap(Optional::stream) // ID 추출 성공한 것만 통과
                .toList();
        // 통계 테이블 업데이트 (Upsert), 댓글이 늘었으면 알림
        nodeList.forEach(dto -> saveCommentCount(dto.getCtntNo(), dto.getCommentCnt()));
    }

    /**
     * 댓글 수를 저장하고, 저장돼 있던 값보다 늘었으면 새 댓글 알림을 만든다.
     */
    private void saveCommentCount(Long ctntNo, int commentCnt) {
        Integer previousCnt = commentStatsMapper.selectCommentCount(ctntNo);
        commentStatsMapper.upsertCommentCount(ctntNo, commentCnt);

        if (previousCnt == null || commentCnt <= previousCnt) {
            return;
        }
        contentRepository.findById(ctntNo)
                .map(Content::getCtntTitle)
                .ifPresent(title -> notiService.notifyNewComment(ctntNo, title, commentCnt - previousCnt));
    }

    /**
     * 현재 댓글 통계 요약 조회
     */
    @Transactional(readOnly = true)
    public CommentStatsResDto getCommentStatsSummary() {
        return commentStatsMapper.selectCommentStatsSummary()
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_STATS));
    }
}
