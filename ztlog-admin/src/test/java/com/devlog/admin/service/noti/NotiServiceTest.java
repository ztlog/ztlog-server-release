package com.devlog.admin.service.noti;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.noti.dto.response.NotiListResDto;
import com.devlog.admin.service.noti.dto.response.NotiResDto;
import com.devlog.admin.service.user.UserService;
import com.devlog.admin.service.user.dto.request.SignupReqDto;
import com.devlog.admin.service.user.dto.response.UserDetailDto;
import com.devlog.core.common.enumulation.NotiType;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.common.enumulation.UserRole;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.entity.noti.Noti;
import com.devlog.core.entity.user.User;
import com.devlog.core.repository.noti.NotiRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("알림 - 가입 신청 알림 / 목록 / 읽음 처리 / 보관 기간 정리")
class NotiServiceTest extends AdminIntegrationTestSupport {

    @Autowired
    private NotiService notiService;

    @Autowired
    private NotiRepository notiRepository;

    @Autowired
    private UserService userService;

    @AfterEach
    void clearLogin() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("가입 신청 시 ACTIVE인 ADMIN에게만 SIGNUP 알림이 생긴다")
    void signupNotifiesActiveAdminsOnly() {
        User admin = saveUser("noti-admin-" + uid, "pw", UserStatus.ACTIVE);
        User normal = saveUserWithGrant("noti-user-" + uid, UserRole.USER, UserStatus.ACTIVE);
        User pendingAdmin = saveUser("noti-pending-" + uid, "pw", UserStatus.PENDING);

        userService.signupUser(objectMapper.convertValue(
                Map.of("userId", "noti-new-" + uid, "username", "name-" + uid, "password", "password-1234"), SignupReqDto.class));
        flushAndClear();

        List<Noti> adminNotis = notisOf(admin);
        assertThat(adminNotis).hasSize(1);
        assertThat(adminNotis.get(0).getNotiType()).isEqualTo(NotiType.SIGNUP);
        assertThat(adminNotis.get(0).getLink()).isEqualTo("/admin/settings");
        assertThat(adminNotis.get(0).getReadYn()).isEqualTo(UseYN.N);
        assertThat(notisOf(normal)).isEmpty();
        assertThat(notisOf(pendingAdmin)).isEmpty();
    }

    @Test
    @DisplayName("배치 실패 알림은 ACTIVE 계정 전부에게 생긴다")
    void batchFailureNotifiesAllActiveUsers() {
        User admin = saveUser("noti-admin-" + uid, "pw", UserStatus.ACTIVE);
        User normal = saveUserWithGrant("noti-user-" + uid, UserRole.USER, UserStatus.ACTIVE);

        notiService.notifyBatchFailure("댓글 수 동기화");
        flushAndClear();

        assertThat(notisOf(admin)).extracting(Noti::getNotiType).containsExactly(NotiType.BATCH);
        assertThat(notisOf(normal)).extracting(Noti::getNotiType).containsExactly(NotiType.BATCH);
        assertThat(notisOf(normal).get(0).getLink()).isEqualTo("/admin/stats");
    }

    @Test
    @DisplayName("목록은 본인 알림만 최신순으로, 안 읽은 수와 함께 조회한다")
    void listReturnsOwnNotisOnly() {
        User me = saveUser("noti-me-" + uid, "pw", UserStatus.ACTIVE);
        User other = saveUser("noti-other-" + uid, "pw", UserStatus.ACTIVE);
        Noti first = notiRepository.save(Noti.created(me.getUserNo(), NotiType.BATCH, "first-" + uid, "/admin/stats"));
        Noti second = notiRepository.save(Noti.created(me.getUserNo(), NotiType.SIGNUP, "second-" + uid, "/admin/settings"));
        notiRepository.save(Noti.created(other.getUserNo(), NotiType.BATCH, "other-" + uid, "/admin/stats"));
        flushAndClear();

        loginAs(me);
        NotiListResDto result = notiService.getNotiList();

        assertThat(result.getUnreadCount()).isEqualTo(2);
        assertThat(result.getList()).extracting(NotiResDto::getNotiNo)
                .containsExactly(second.getNotiNo(), first.getNotiNo());
    }

    @Test
    @DisplayName("단건 읽음 처리하면 안 읽은 수가 줄어든다")
    void readOne() {
        User me = saveUser("noti-me-" + uid, "pw", UserStatus.ACTIVE);
        Noti noti = notiRepository.save(Noti.created(me.getUserNo(), NotiType.BATCH, "msg-" + uid, "/admin/stats"));
        notiRepository.save(Noti.created(me.getUserNo(), NotiType.BATCH, "msg2-" + uid, "/admin/stats"));
        flushAndClear();

        loginAs(me);
        notiService.readNoti(noti.getNotiNo());
        flushAndClear();

        assertThat(notiRepository.findById(noti.getNotiNo()).orElseThrow().getReadYn()).isEqualTo(UseYN.Y);
        assertThat(notiService.getNotiList().getUnreadCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("다른 사용자의 알림은 읽음 처리할 수 없다")
    void cannotReadOthersNoti() {
        User me = saveUser("noti-me-" + uid, "pw", UserStatus.ACTIVE);
        User other = saveUser("noti-other-" + uid, "pw", UserStatus.ACTIVE);
        Noti othersNoti = notiRepository.save(Noti.created(other.getUserNo(), NotiType.BATCH, "msg-" + uid, "/admin/stats"));
        flushAndClear();

        loginAs(me);
        assertThatThrownBy(() -> notiService.readNoti(othersNoti.getNotiNo()))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_NOTI.getMessage());
        flushAndClear();

        assertThat(notiRepository.findById(othersNoti.getNotiNo()).orElseThrow().getReadYn()).isEqualTo(UseYN.N);
    }

    @Test
    @DisplayName("전체 읽음 처리는 본인 알림만 읽음으로 바꾼다")
    void readAllOwnOnly() {
        User me = saveUser("noti-me-" + uid, "pw", UserStatus.ACTIVE);
        User other = saveUser("noti-other-" + uid, "pw", UserStatus.ACTIVE);
        notiRepository.save(Noti.created(me.getUserNo(), NotiType.BATCH, "a-" + uid, "/admin/stats"));
        notiRepository.save(Noti.created(me.getUserNo(), NotiType.SIGNUP, "b-" + uid, "/admin/settings"));
        notiRepository.save(Noti.created(other.getUserNo(), NotiType.BATCH, "c-" + uid, "/admin/stats"));
        flushAndClear();

        loginAs(me);
        notiService.readAllNoti();

        assertThat(notisOf(me)).extracting(Noti::getReadYn).containsOnly(UseYN.Y);
        assertThat(notisOf(other)).extracting(Noti::getReadYn).containsOnly(UseYN.N);
    }

    @Test
    @DisplayName("30일이 지난 알림만 삭제한다")
    void deleteExpired() {
        User me = saveUser("noti-me-" + uid, "pw", UserStatus.ACTIVE);
        Noti old = notiRepository.save(Noti.created(me.getUserNo(), NotiType.BATCH, "old-" + uid, "/admin/stats"));
        Noti recent = notiRepository.save(Noti.created(me.getUserNo(), NotiType.BATCH, "recent-" + uid, "/admin/stats"));
        flushAndClear();
        jdbcTemplate.update("update noti_mst set INP_DTTM = now() - interval 31 day where NOTI_NO = ?", old.getNotiNo());
        jdbcTemplate.update("update noti_mst set INP_DTTM = now() - interval 29 day where NOTI_NO = ?", recent.getNotiNo());

        notiService.deleteExpiredNoti();

        assertThat(notiRepository.findById(old.getNotiNo())).isEmpty();
        assertThat(notiRepository.findById(recent.getNotiNo())).isPresent();
    }

    private List<Noti> notisOf(User user) {
        return notiRepository.findAllByUserNoOrderByNotiNoDesc(user.getUserNo(), Pageable.unpaged());
    }

    private User saveUserWithGrant(String userId, UserRole role, UserStatus status) {
        User user = userRepository.save(User.created(userId, "name-" + uid, passwordEncoder.encode("pw"), role.value(), status));
        flushAndClear();
        return user;
    }

    private void loginAs(User user) {
        UserDetailDto principal = UserDetailDto.of(user, List.of(new SimpleGrantedAuthority(user.getGrant())));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
