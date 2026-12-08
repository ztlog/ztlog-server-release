package com.devlog.admin.service.user;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.user.dto.request.PasswordChangeReqDto;
import com.devlog.admin.service.user.dto.response.PendingUserResDto;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.config.exception.ValidationException;
import com.devlog.core.entity.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("사용자 - 승인 대기 목록 / 비밀번호 변경")
class UserServiceTest extends AdminIntegrationTestSupport {

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("승인 대기 목록에는 PENDING 사용자만 사용자 번호와 함께 나온다")
    void pendingUserListContainsOnlyPendingUsers() {
        User pending = saveUser("pending-" + uid, "password-1234", UserStatus.PENDING);
        User active = saveUser("active-" + uid, "password-1234", UserStatus.ACTIVE);

        List<PendingUserResDto> list = userService.getPendingUserList();

        assertThat(list).extracting(PendingUserResDto::getUserNo)
                .contains(pending.getUserNo())
                .doesNotContain(active.getUserNo());
        PendingUserResDto found = list.stream()
                .filter(dto -> dto.getUserNo().equals(pending.getUserNo()))
                .findFirst().orElseThrow();
        assertThat(found.getUserId()).isEqualTo("pending-" + uid);
        assertThat(found.getUsername()).isEqualTo("name-" + uid);
    }

    @Test
    @DisplayName("현재 비밀번호가 맞으면 새 비밀번호로 바뀐다")
    void changePassword() {
        String userId = "pw-" + uid;
        saveUser(userId, "old-password", UserStatus.ACTIVE);

        userService.changePassword(requestAs(userId), passwordReq("old-password", "new-password"));
        flushAndClear();

        String saved = userRepository.findByUserId(userId).getPassword();
        assertThat(passwordEncoder.matches("new-password", saved)).isTrue();
        assertThat(passwordEncoder.matches("old-password", saved)).isFalse();
    }

    @Test
    @DisplayName("현재 비밀번호가 틀리면 ValidationException이고 비밀번호는 그대로다")
    void changePasswordWithWrongCurrentPassword() {
        String userId = "pw-" + uid;
        saveUser(userId, "old-password", UserStatus.ACTIVE);

        assertThatThrownBy(() -> userService.changePassword(requestAs(userId), passwordReq("wrong-password", "new-password")))
                .isInstanceOf(ValidationException.class);
        flushAndClear();

        assertThat(passwordEncoder.matches("old-password", userRepository.findByUserId(userId).getPassword())).isTrue();
    }

    @Test
    @DisplayName("새 비밀번호가 현재 비밀번호와 같으면 ValidationException")
    void changePasswordToSamePassword() {
        String userId = "pw-" + uid;
        saveUser(userId, "old-password", UserStatus.ACTIVE);

        assertThatThrownBy(() -> userService.changePassword(requestAs(userId), passwordReq("old-password", "old-password")))
                .isInstanceOf(ValidationException.class);
    }

    private PasswordChangeReqDto passwordReq(String currentPassword, String newPassword) {
        return objectMapper.convertValue(Map.of("currentPassword", currentPassword, "newPassword", newPassword), PasswordChangeReqDto.class);
    }
}
