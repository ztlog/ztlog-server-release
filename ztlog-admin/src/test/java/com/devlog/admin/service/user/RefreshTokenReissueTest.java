package com.devlog.admin.service.user;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.user.dto.request.PasswordChangeReqDto;
import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.common.enumulation.UserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("리프레시 토큰 재발급 - 비밀번호 변경 시 무효화")
class RefreshTokenReissueTest extends AdminIntegrationTestSupport {

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("비밀번호를 바꾸지 않았으면 리프레시 토큰으로 재발급된다")
    void reissueWithValidRefreshToken() {
        String userId = "rt-" + uid;
        saveUser(userId, "old-password", UserStatus.ACTIVE);
        String refreshToken = tokenUtils.generateToken(userId).getRefreshToken();

        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThat(reissue(refreshToken, response)).isTrue();
        assertThat(response.getHeader(CommonConstants.REFRESH_HEADER)).isNotBlank();
    }

    @Test
    @DisplayName("재발급받은 리프레시 토큰으로도 다시 재발급된다")
    void reissueWithReissuedRefreshToken() {
        String userId = "rt-" + uid;
        saveUser(userId, "old-password", UserStatus.ACTIVE);
        MockHttpServletResponse first = new MockHttpServletResponse();
        reissue(tokenUtils.generateToken(userId).getRefreshToken(), first);

        assertThat(reissue(first.getHeader(CommonConstants.REFRESH_HEADER), new MockHttpServletResponse())).isTrue();
    }

    @Test
    @DisplayName("비밀번호를 바꾸면 그 전에 발급된 리프레시 토큰으로는 재발급되지 않는다")
    void reissueRejectedAfterPasswordChange() {
        String userId = "rt-" + uid;
        saveUser(userId, "old-password", UserStatus.ACTIVE);
        String oldRefreshToken = tokenUtils.generateToken(userId).getRefreshToken();

        userService.changePassword(requestAs(userId), objectMapper.convertValue(
                Map.of("currentPassword", "old-password", "newPassword", "new-password"), PasswordChangeReqDto.class));
        flushAndClear();

        assertThat(reissue(oldRefreshToken, new MockHttpServletResponse())).isFalse();
        // 비밀번호 변경 후 새로 발급된 토큰은 재발급 가능
        assertThat(reissue(tokenUtils.generateToken(userId).getRefreshToken(), new MockHttpServletResponse())).isTrue();
    }

    @Test
    @DisplayName("비밀번호 지문이 없는 리프레시 토큰(기능 도입 전 발급분)은 재발급되지 않는다")
    void reissueRejectedWithoutFingerprint() {
        String userId = "rt-" + uid;
        // 사용자가 없을 때 발급하면 지문 클레임이 빠진 토큰이 만들어진다
        String tokenWithoutFingerprint = tokenUtils.generateToken(userId).getRefreshToken();
        saveUser(userId, "old-password", UserStatus.ACTIVE);

        assertThat(reissue(tokenWithoutFingerprint, new MockHttpServletResponse())).isFalse();
    }

    private boolean reissue(String refreshToken, MockHttpServletResponse response) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CommonConstants.REFRESH_HEADER, refreshToken);
        return tokenUtils.reissue(request, response);
    }
}
