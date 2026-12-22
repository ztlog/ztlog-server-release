package com.devlog.admin.config.security;

import com.devlog.admin.AdminIntegrationTestSupport;
import com.devlog.admin.service.user.dto.response.UserDetailDto;
import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.common.enumulation.UserStatus;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JWT 토큰 종류 - 리프레시 토큰으로는 인증되지 않는다")
class JwtTokenTypeTest extends AdminIntegrationTestSupport {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${jwt.secret}")
    private String secretKey;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("액세스 토큰으로는 인증된다")
    void accessTokenAuthenticates() throws Exception {
        String userId = "tt-" + uid;
        saveUser(userId, "password-1234", UserStatus.ACTIVE);

        MockHttpServletRequest request = filter(tokenUtils.generateToken(userId).getAccessToken());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(((UserDetailDto) authentication.getPrincipal()).getUserId()).isEqualTo(userId);
        assertThat(request.getAttribute("exception")).isNull();
    }

    @Test
    @DisplayName("리프레시 토큰을 Authorization 헤더에 넣으면 인증되지 않는다")
    void refreshTokenDoesNotAuthenticate() throws Exception {
        String userId = "tt-" + uid;
        saveUser(userId, "password-1234", UserStatus.ACTIVE);

        MockHttpServletRequest request = filter(tokenUtils.generateToken(userId).getRefreshToken());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(request.getAttribute("exception")).isEqualTo("INVALID_TOKEN");
    }

    @Test
    @DisplayName("종류 클레임이 없는 기존 리프레시 토큰(지문 클레임 있음)도 인증되지 않는다")
    void legacyRefreshTokenDoesNotAuthenticate() throws Exception {
        String userId = "tt-" + uid;
        saveUser(userId, "password-1234", UserStatus.ACTIVE);
        String legacyRefreshToken = Jwts.builder()
                .setSubject(userId)
                .claim("USER_ID", userId)
                .claim("PWF", "legacy-fingerprint")
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(secretKey.getBytes()), SignatureAlgorithm.HS512)
                .compact();

        MockHttpServletRequest request = filter(legacyRefreshToken);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(request.getAttribute("exception")).isEqualTo("INVALID_TOKEN");
    }

    @Test
    @DisplayName("종류 클레임이 없는 기존 액세스 토큰은 계속 인증된다")
    void legacyAccessTokenAuthenticates() throws Exception {
        String userId = "tt-" + uid;
        saveUser(userId, "password-1234", UserStatus.ACTIVE);
        String legacyAccessToken = Jwts.builder()
                .setSubject(userId)
                .claim("USER_ID", userId)
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(secretKey.getBytes()), SignatureAlgorithm.HS512)
                .compact();

        filter(legacyAccessToken);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    private MockHttpServletRequest filter(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CommonConstants.AUTHORIZATION_HEADER, CommonConstants.BEARER_PREFIX + token);
        jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return request;
    }
}
