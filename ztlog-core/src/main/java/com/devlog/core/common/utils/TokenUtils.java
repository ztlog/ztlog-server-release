package com.devlog.core.common.utils;

import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.common.dto.TokenInfo;
import com.devlog.core.repository.user.UserRepository;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.DecodingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;


@Slf4j
@Component
@RequiredArgsConstructor
public class TokenUtils {

    private static final String USER_ID = "USER_ID";
    // 리프레시 토큰에 넣는 비밀번호 지문 클레임
    private static final String PASSWORD_FINGERPRINT = "PWF";
    // 토큰 종류 클레임
    private static final String TOKEN_TYPE = "TYP";
    private static final String ACCESS_TYPE = "ACCESS";
    private static final String REFRESH_TYPE = "REFRESH";

    private final UserRepository userRepository;

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.access-token-expire-time}")
    private long accessTokenExpireTime;

    @Value("${jwt.refresh-token-expire-time}")
    private long refreshTokenExpireTime;

    private Key key;

    @jakarta.annotation.PostConstruct
    public void init() {
        this.key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(secretKey.getBytes());
    }


    /**
     * JWT 토큰 생성
     *
     * @param userId 유저 ID
     * @return JWT 토큰
     */
    public TokenInfo generateToken(String userId) {
        long now = (new Date()).getTime();
        Date accessTokenExpires = new Date(now + accessTokenExpireTime);
        Date refreshTokenExpires = new Date(now + refreshTokenExpireTime);

        // Access Token 생성
        String accessToken = Jwts.builder()
                .setSubject(userId)
                .claim(USER_ID, userId)
                .claim(TOKEN_TYPE, ACCESS_TYPE)
                .setExpiration(accessTokenExpires)
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();

        // Refresh Token 생성 (비밀번호 지문 포함)
        JwtBuilder refreshTokenBuilder = Jwts.builder()
                .setSubject(userId)
                .claim(USER_ID, userId)
                .claim(TOKEN_TYPE, REFRESH_TYPE)
                .setExpiration(refreshTokenExpires);
        String fingerprint = findPasswordFingerprint(userId);
        if (StringUtils.hasText(fingerprint)) {
            refreshTokenBuilder.claim(PASSWORD_FINGERPRINT, fingerprint);
        }
        String refreshToken = refreshTokenBuilder
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();

        return TokenInfo.builder()
                .grantType(CommonConstants.BEARER_TYPE)
                .authorizationType(CommonConstants.AUTHORIZATION_HEADER)
                .accessToken(accessToken)
                .accessTokenExpiresIn(accessTokenExpires.getTime())
                .refreshToken(refreshToken)
                .build();
    }

    /**
     * 토큰에서 userId 추출
     *
     * @param token 토큰
     * @return userId
     */
    public String getUserIdFromToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .setAllowedClockSkewSeconds(60) // 60초 clock skew 허용
                .build()
                .parseClaimsJws(token)
                .getBody();
        return claims.getSubject();
    }

    /**
     * 헤더에서 userId 추출
     *
     * @param request 요청
     * @return userId
     */
    public String getUserIdFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader(CommonConstants.AUTHORIZATION_HEADER);

        // 1. 유효성 검증
        if (!StringUtils.hasText(bearerToken) || !bearerToken.startsWith(CommonConstants.BEARER_PREFIX)) {
            log.warn("[TokenUtils] INVALID TOKEN ERROR: Bearer prefix missing or empty");
            throw new JwtException("INVALID_TOKEN");
        }

        // Prefix 제거
        String token = bearerToken.substring(CommonConstants.BEARER_PREFIX.length());
        log.info("[TokenUtils] Bearer Token : {}", maskString(bearerToken));
        log.info("[TokenUtils] JWT Token : {}", maskString(token));

        // 2. JWT 파싱 및 Subject 반환
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .setAllowedClockSkewSeconds(60)
                    .build()
                    .parseClaimsJws(token)
                    .getBody()
                    .getSubject();

        } catch (ExpiredJwtException e) {
            return handleJwtException("Expired", "EXPIRED_TOKEN", e);
        } catch (SecurityException | MalformedJwtException | DecodingException e) {
            return handleJwtException("Invalid", "INVALID_TOKEN", e);
        } catch (UnsupportedJwtException e) {
            return handleJwtException("Unsupported", "UNSUPPORTED_TOKEN", e);
        } catch (IllegalArgumentException e) {
            return handleJwtException("Empty", "EMPTY_TOKEN", e);
        } catch (Exception e) {
            log.error("[TokenUtils] Unhandled JWT exception", e);
            throw new JwtException("UNKNOWN_ERROR");
        }

    }

    /**
     * 토큰 검증
     *
     * @param token 토큰
     */
    public void validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(key)
                    .setAllowedClockSkewSeconds(60)
                    .build()
                    .parseClaimsJws(token);
        } catch (ExpiredJwtException e) {
            log.warn("[TokenUtils] Expired JWT Token: {}", e.getMessage());
            throw new JwtException("EXPIRED_TOKEN");
        } catch (SecurityException | MalformedJwtException | DecodingException e) {
            log.warn("[TokenUtils] Invalid JWT Token: {}", e.getMessage());
            throw new JwtException("INVALID_TOKEN");
        } catch (UnsupportedJwtException e) {
            log.warn("[TokenUtils] Unsupported JWT Token: {}", e.getMessage());
            throw new JwtException("UNSUPPORTED_TOKEN");
        } catch (IllegalArgumentException e) {
            log.warn("[TokenUtils] JWT claims string is empty: {}", e.getMessage());
            throw new JwtException("EMPTY_TOKEN");
        } catch (Exception e) {
            log.error("[TokenUtils] Unhandled JWT exception", e);
            throw new JwtException("UNKNOWN_ERROR");
        }
    }

    /**
     * access 토큰 헤더에 세팅
     *
     * @param accessToken 액세스 토큰
     * @param response    응답
     */
    public void accessTokenSetHeader(String accessToken, HttpServletResponse response) {
        String headerValue = CommonConstants.BEARER_PREFIX + accessToken;
        response.setHeader(CommonConstants.AUTHORIZATION_HEADER, headerValue);
    }

    /**
     * refresh 토큰 헤더에 세팅
     *
     * @param refreshToken refresh 토큰
     * @param response     응답
     */
    public void refreshTokenSetHeader(String refreshToken, HttpServletResponse response) {
        response.setHeader("Refresh", refreshToken);
    }

    /**
     * 리프레시 토큰으로 새 토큰 발급 후 응답 헤더에 세팅
     *
     * @param request  요청
     * @param response 응답
     * @return 재발급 성공 여부
     */
    public boolean reissue(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = request.getHeader("Refresh");
        if (!StringUtils.hasText(refreshToken)) {
            return false;
        }
        try {
            validateToken(refreshToken);
            String userId = getUserIdFromToken(refreshToken);
            if (!isPasswordUnchanged(refreshToken, userId)) {
                log.warn("[TokenUtils] Refresh token reissue rejected: password changed after token was issued");
                return false;
            }
            TokenInfo tokenInfo = generateToken(userId);
            accessTokenSetHeader(tokenInfo.getAccessToken(), response);
            refreshTokenSetHeader(tokenInfo.getRefreshToken(), response);
            return true;
        } catch (Exception e) {
            log.warn("[TokenUtils] Refresh token reissue failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Request 헤더에 세팅된 Access Token 추출
     *
     * @param request 요청
     * @return 토큰 정보
     */
    public String resolveAccessToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(CommonConstants.AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(CommonConstants.BEARER_PREFIX)) {
            return bearerToken.substring(CommonConstants.BEARER_PREFIX.length());
        }
        return null;
    }

    /**
     * 리프레시 토큰인지 확인하기
     *
     * @param token 토큰
     * @return 리프레시 토큰 여부
     */
    public boolean isRefreshToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .setAllowedClockSkewSeconds(60)
                .build()
                .parseClaimsJws(token)
                .getBody();
        // 종류 클레임이 없는 토큰은 지문 클레임 유무로 판단
        return REFRESH_TYPE.equals(claims.get(TOKEN_TYPE, String.class)) || claims.containsKey(PASSWORD_FINGERPRINT);
    }

    /**
     * 리프레시 토큰의 비밀번호 지문이 현재 비밀번호의 지문과 같은지 확인.
     */
    private boolean isPasswordUnchanged(String refreshToken, String userId) {
        String tokenFingerprint = Jwts.parserBuilder()
                .setSigningKey(key)
                .setAllowedClockSkewSeconds(60)
                .build()
                .parseClaimsJws(refreshToken)
                .getBody()
                .get(PASSWORD_FINGERPRINT, String.class);
        String currentFingerprint = findPasswordFingerprint(userId);
        if (!StringUtils.hasText(tokenFingerprint) || !StringUtils.hasText(currentFingerprint)) {
            return false;
        }
        return MessageDigest.isEqual(tokenFingerprint.getBytes(StandardCharsets.UTF_8), currentFingerprint.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 사용자의 현재 비밀번호(암호화된 값)로 지문 생성. 사용자가 없으면 null.
     */
    private String findPasswordFingerprint(String userId) {
        return userRepository.findOptionalByUserId(userId)
                .map(user -> hmac(user.getPassword()))
                .orElse(null);
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest).substring(0, 22);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("비밀번호 지문 생성 실패", e);
        }
    }

    // 로그 기록 및 예외 발생을 공통화
    private String handleJwtException(String type, String message, Exception e) {
        log.warn("[TokenUtils] {} JWT Token - {}", type, e.getMessage());
        throw new JwtException(message);
    }

    public String maskString(String str) {
        if (str == null || str.isBlank()) return "";
        if (str.length() <= 8) return "***";
        return str.substring(0, 8) + "***(len=" + str.length() + ")";
    }
}

