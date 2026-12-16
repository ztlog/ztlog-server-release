package com.devlog.admin.service.noti;

import com.devlog.admin.service.noti.dto.response.NotiListResDto;
import com.devlog.admin.service.noti.dto.response.NotiResDto;
import com.devlog.admin.service.user.dto.response.UserDetailDto;
import com.devlog.core.common.enumulation.NotiType;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.enumulation.UserRole;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.config.exception.InternalServerException;
import com.devlog.core.entity.noti.Noti;
import com.devlog.core.entity.user.User;
import com.devlog.core.repository.noti.NotiRepository;
import com.devlog.core.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Predicate;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class NotiService {

    /** 목록에 내려주는 최근 알림 수 */
    private static final int LIST_SIZE = 20;
    /** 알림 보관 기간(일). 지나면 스케줄러가 삭제한다. */
    private static final int RETENTION_DAYS = 30;

    private static final String LINK_SETTINGS = "/admin/settings";
    private static final String LINK_STATS = "/admin/stats";
    private static final String LINK_CONTENT = "/admin/contents/";

    private final NotiRepository notiRepository;
    private final UserRepository userRepository;

    /**
     * 가입 신청 알림 생성 (ACTIVE인 ADMIN 계정에게)
     *
     * @param pendingUser 가입 신청한(PENDING) 사용자
     */
    public void notifySignup(User pendingUser) {
        String message = String.format("%s(%s) 님이 가입을 신청했습니다.", pendingUser.getUsername(), pendingUser.getUserId());
        createForActiveUsers(user -> UserRole.ADMIN.value().equals(user.getGrant()), NotiType.SIGNUP, message, LINK_SETTINGS);
    }

    /**
     * 새 댓글 알림 생성 (ACTIVE 계정 전부에게)
     *
     * @param ctntNo     게시물 번호
     * @param title      게시물 제목
     * @param addedCount 늘어난 댓글 수
     */
    public void notifyNewComment(Long ctntNo, String title, int addedCount) {
        String message = String.format("'%s'에 새 댓글 %d개가 달렸습니다.", title, addedCount);
        createForActiveUsers(user -> true, NotiType.COMMENT, message, LINK_CONTENT + ctntNo);
    }

    /**
     * 통계 배치 실패 알림 생성 (ACTIVE 계정 전부에게)
     *
     * @param jobName 실패한 배치 이름
     */
    public void notifyBatchFailure(String jobName) {
        String message = String.format("%s 배치가 실패했습니다. 서버 로그를 확인하세요.", jobName);
        createForActiveUsers(user -> true, NotiType.BATCH, message, LINK_STATS);
    }

    /**
     * 로그인한 사용자의 최근 알림 목록과 안 읽은 수 조회
     *
     * @return 알림 목록
     */
    @Transactional(readOnly = true)
    public NotiListResDto getNotiList() {
        Long userNo = currentUserNo();
        List<NotiResDto> list = notiRepository.findAllByUserNoOrderByNotiNoDesc(userNo, PageRequest.of(0, LIST_SIZE)).stream()
                .map(NotiResDto::of)
                .toList();
        return NotiListResDto.of(notiRepository.countByUserNoAndReadYn(userNo, UseYN.N), list);
    }

    /**
     * 알림 한 건 읽음 처리 (본인 알림만)
     *
     * @param notiNo 알림 번호
     */
    public void readNoti(Long notiNo) {
        Noti noti = notiRepository.findByNotiNoAndUserNo(notiNo, currentUserNo())
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_NOTI));
        noti.read();
    }

    /**
     * 로그인한 사용자의 알림 전체 읽음 처리
     */
    public void readAllNoti() {
        notiRepository.readAllByUserNo(currentUserNo());
    }

    /**
     * 보관 기간이 지난 알림 삭제
     *
     * @return 삭제한 알림 수
     */
    public int deleteExpiredNoti() {
        return notiRepository.deleteAllByInpDttmBefore(LocalDateTime.now().minusDays(RETENTION_DAYS));
    }

    private void createForActiveUsers(Predicate<User> target, NotiType notiType, String message, String link) {
        List<Noti> notis = userRepository.findAllByStatusOrderByUserNoDesc(UserStatus.ACTIVE).stream()
                .filter(target)
                .map(user -> Noti.created(user.getUserNo(), notiType, message, link))
                .toList();
        notiRepository.saveAll(notis);
    }

    // authentication.getName()은 표시명이라 쓰지 않고 principal의 userNo를 쓴다.
    private Long currentUserNo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetailDto loginUser)) {
            throw new InternalServerException(ResponseCode.UNAUTHORIZED_USER_GRANT);
        }
        return loginUser.getUserNo();
    }
}
