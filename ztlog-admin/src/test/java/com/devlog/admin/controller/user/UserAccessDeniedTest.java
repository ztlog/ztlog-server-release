package com.devlog.admin.controller.user;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UserRole;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.entity.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@DisplayName("사용자 - API 권한별 응답 (ADMIN 전용 거부 403, 사용자 목록은 USER도 조회)")
class UserAccessDeniedTest extends AdminIntegrationTestSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("USER 권한으로 ADMIN 전용 API를 호출하면 500이 아닌 403 FORBIDDEN")
    void userGrantGetsForbidden() throws Exception {
        String userId = "ur-" + uid;
        saveUserWithGrant(userId, UserRole.USER);

        mockMvc.perform(get("/api/v1/user/pending").header("Authorization", bearer(userId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ResponseCode.FORBIDDEN.getMessage()));
    }

    @Test
    @DisplayName("승인된 사용자 목록은 USER 권한으로도 조회할 수 있다")
    void userGrantCanReadUserList() throws Exception {
        String userId = "ur-" + uid;
        saveUserWithGrant(userId, UserRole.USER);

        mockMvc.perform(get("/api/v1/user/list").header("Authorization", bearer(userId)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("ADMIN 권한이면 ADMIN 전용 API를 호출할 수 있다")
    void adminGrantIsAllowed() throws Exception {
        String userId = "ad-" + uid;
        saveUserWithGrant(userId, UserRole.ADMIN);

        mockMvc.perform(get("/api/v1/user/pending").header("Authorization", bearer(userId)))
                .andExpect(status().isOk());
    }

    private void saveUserWithGrant(String userId, UserRole role) {
        userRepository.save(User.created(userId, "name-" + uid, passwordEncoder.encode("password-1234"), role.value(), UserStatus.ACTIVE));
        flushAndClear();
    }

    private String bearer(String userId) {
        return "Bearer " + tokenUtils.generateToken(userId).getAccessToken();
    }
}
