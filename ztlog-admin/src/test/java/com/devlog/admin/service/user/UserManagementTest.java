package com.devlog.admin.service.user;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.user.dto.request.GrantChangeReqDto;
import com.devlog.admin.service.user.dto.request.SignupReqDto;
import com.devlog.admin.service.user.dto.response.ActiveUserResDto;
import com.devlog.admin.service.user.dto.response.UserDetailDto;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UserRole;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.config.exception.DataConflictException;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.config.exception.ValidationException;
import com.devlog.core.entity.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("사용자 관리 - 가입 권한 / 가입 거절 / 승인된 사용자 목록 / 권한 변경 / 회원탈퇴")
class UserManagementTest extends AdminIntegrationTestSupport {

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("회원가입한 계정은 USER 권한, 승인 대기 상태로 만들어진다")
    void signupCreatesPendingUser() {
        String userId = "su-" + uid;

        userService.signupUser(objectMapper.convertValue(
                Map.of("userId", userId, "username", "name-" + uid, "password", "password-1234"), SignupReqDto.class));
        flushAndClear();

        User saved = userRepository.findByUserId(userId);
        assertThat(saved.getGrant()).isEqualTo(UserRole.USER.value());
        assertThat(saved.getStatus()).isEqualTo(UserStatus.PENDING);
    }

    @Test
    @DisplayName("이미 있는 사용자명으로는 회원가입할 수 없다")
    void signupWithDuplicateUsernameFails() {
        // saveUser는 사용자명을 "name-" + uid로 저장
        saveUser("du-" + uid, "password-1234", UserStatus.ACTIVE);

        assertThatThrownBy(() -> userService.signupUser(objectMapper.convertValue(
                Map.of("userId", "du2-" + uid, "username", "name-" + uid, "password", "password-1234"), SignupReqDto.class)))
                .isInstanceOf(DataConflictException.class)
                .extracting("responseCode")
                .isEqualTo(ResponseCode.CONFLICT_USERNAME);
        assertThat(userRepository.existsByUserId("du2-" + uid)).isFalse();
    }

    @Test
    @DisplayName("승인 대기 계정을 거절하면 삭제되어 같은 ID로 다시 가입할 수 있다")
    void rejectPendingUser() {
        String userId = "rj-" + uid;
        User pending = saveUser(userId, "password-1234", UserStatus.PENDING);

        userService.rejectUser(pending.getUserNo());
        flushAndClear();

        assertThat(userRepository.existsByUserId(userId)).isFalse();
    }

    @Test
    @DisplayName("승인된 계정은 거절할 수 없고(NOT_FOUND_PENDING_USER) 계정이 그대로 남는다")
    void rejectActiveUserFails() {
        String userId = "rj-" + uid;
        User active = saveUser(userId, "password-1234", UserStatus.ACTIVE);

        assertThatThrownBy(() -> userService.rejectUser(active.getUserNo()))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_PENDING_USER.getMessage());
        flushAndClear();

        assertThat(userRepository.existsByUserId(userId)).isTrue();
    }

    @Test
    @DisplayName("없는 사용자 번호를 거절하면 NOT_FOUND_PENDING_USER")
    void rejectUnknownUserFails() {
        assertThatThrownBy(() -> userService.rejectUser(Long.MAX_VALUE))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_PENDING_USER.getMessage());
    }

    @Test
    @DisplayName("승인된 사용자 목록에는 ACTIVE 사용자만 권한과 함께 나온다")
    void activeUserListContainsOnlyActiveUsers() {
        User pending = saveUser("pd-" + uid, "password-1234", UserStatus.PENDING);
        User active = saveUser("ac-" + uid, "password-1234", UserStatus.ACTIVE);

        List<ActiveUserResDto> list = userService.getActiveUserList();

        assertThat(list).extracting(ActiveUserResDto::getUserNo)
                .contains(active.getUserNo())
                .doesNotContain(pending.getUserNo());
        ActiveUserResDto found = list.stream()
                .filter(dto -> dto.getUserNo().equals(active.getUserNo()))
                .findFirst().orElseThrow();
        assertThat(found.getUserId()).isEqualTo("ac-" + uid);
        assertThat(found.getGrant()).isEqualTo(UserRole.ADMIN.value());
    }

    @Test
    @DisplayName("권한을 USER와 ADMIN 사이에서 바꿀 수 있다")
    void changeGrant() {
        String userId = "gr-" + uid;
        User user = saveUser(userId, "password-1234", UserStatus.ACTIVE);

        userService.changeGrant(user.getUserNo(), grantReq("USER"));
        flushAndClear();
        assertThat(userRepository.findByUserId(userId).getGrant()).isEqualTo(UserRole.USER.value());

        userService.changeGrant(user.getUserNo(), grantReq("ADMIN"));
        flushAndClear();
        assertThat(userRepository.findByUserId(userId).getGrant()).isEqualTo(UserRole.ADMIN.value());
    }

    @Test
    @DisplayName("본인의 권한은 바꿀 수 없고(INVALID_SELF_GRANT_CHANGE) 권한이 그대로다")
    void changeOwnGrantFails() {
        String userId = "me-" + uid;
        User me = saveUser(userId, "password-1234", UserStatus.ACTIVE);
        loginAs(me);

        try {
            assertThatThrownBy(() -> userService.changeGrant(me.getUserNo(), grantReq("USER")))
                    .isInstanceOf(ValidationException.class)
                    .hasMessage(ResponseCode.INVALID_SELF_GRANT_CHANGE.getMessage());
        } finally {
            SecurityContextHolder.clearContext();
        }
        flushAndClear();

        assertThat(userRepository.findByUserId(userId).getGrant()).isEqualTo(UserRole.ADMIN.value());
    }

    @Test
    @DisplayName("로그인한 계정이 다른 계정의 권한은 바꿀 수 있다")
    void changeOtherUsersGrant() {
        User me = saveUser("me-" + uid, "password-1234", UserStatus.ACTIVE);
        String otherId = "ot-" + uid;
        User other = saveUser(otherId, "password-1234", UserStatus.ACTIVE);
        loginAs(me);

        try {
            userService.changeGrant(other.getUserNo(), grantReq("USER"));
        } finally {
            SecurityContextHolder.clearContext();
        }
        flushAndClear();

        assertThat(userRepository.findByUserId(otherId).getGrant()).isEqualTo(UserRole.USER.value());
    }

    @Test
    @DisplayName("없는 사용자의 권한을 바꾸면 NOT_FOUND_USER")
    void changeGrantOfUnknownUserFails() {
        assertThatThrownBy(() -> userService.changeGrant(Long.MAX_VALUE, grantReq("ADMIN")))
                .isInstanceOf(DataNotFoundException.class)
                .hasMessage(ResponseCode.NOT_FOUND_USER.getMessage());
    }

    @Test
    @DisplayName("표시명과 로그인 ID가 다른 계정도 회원탈퇴하면 삭제된다")
    void withdrawUserWithDifferentUsername() {
        String userId = "wd-" + uid;
        User me = saveUser(userId, "password-1234", UserStatus.ACTIVE);
        assertThat(me.getUsername()).isNotEqualTo(userId);
        loginAs(me);

        try {
            userService.withdrawUser(new MockHttpServletRequest());
        } finally {
            SecurityContextHolder.clearContext();
        }
        flushAndClear();

        assertThat(userRepository.existsByUserId(userId)).isFalse();
    }

    /** 필터를 거치지 않는 서비스 테스트라, JWT 필터가 하는 것처럼 로그인 사용자를 SecurityContext에 넣는다. */
    private void loginAs(User user) {
        UserDetailDto principal = UserDetailDto.of(user, List.of(new SimpleGrantedAuthority(user.getGrant())));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private GrantChangeReqDto grantReq(String grant) {
        return objectMapper.convertValue(Map.of("grant", grant), GrantChangeReqDto.class);
    }
}
