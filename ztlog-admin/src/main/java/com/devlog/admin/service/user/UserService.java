package com.devlog.admin.service.user;

import com.devlog.admin.service.noti.NotiService;
import com.devlog.admin.service.user.dto.request.GrantChangeReqDto;
import com.devlog.admin.service.user.dto.request.LoginReqDto;
import com.devlog.admin.service.user.dto.request.PasswordChangeReqDto;
import com.devlog.admin.service.user.dto.request.SignupReqDto;
import com.devlog.admin.service.user.dto.response.ActiveUserResDto;
import com.devlog.admin.service.user.dto.response.PendingUserResDto;
import com.devlog.admin.service.user.dto.response.UserDetailDto;
import com.devlog.admin.service.user.dto.response.UserResDto;
import com.devlog.core.common.dto.TokenInfo;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.UserRole;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.common.utils.TokenUtils;
import com.devlog.core.config.exception.CoreException;
import com.devlog.core.config.exception.DataConflictException;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.config.exception.InternalServerException;
import com.devlog.core.config.exception.ValidationException;
import com.devlog.core.entity.user.User;
import com.devlog.core.repository.user.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final TokenUtils tokenUtils;
    private final PasswordEncoder passwordEncoder;
    private final NotiService notiService;


    /**
     * 사용자 정보 조회
     *
     * @param request HTTP 요청 객체
     * @return UserResDto
     */
    @Transactional(readOnly = true)
    public UserResDto getUserInfo(HttpServletRequest request) {
        try {
            // 2. 헤더에서 유저 ID 추출 (내부에서 인코딩 문제 여부 확인 필요)
            String userId = tokenUtils.getUserIdFromHeader(request);

            // 3. 유저 조회 및 DTO 변환 (Optional 사용 최적화)
            return userRepository.findOptionalByUserId(userId)
                    .map(UserResDto::of)
                    .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_USER));

        } catch (JwtException e) {
            log.error("[TokenService] JWT exception in service layer: {}", e.getMessage());
            throw e;
        } catch (CoreException e) {
            // 사용자 없음(404) 등 케이스별로 정의한 예외는 그대로 응답한다.
            throw e;
        } catch (Exception e) {
            log.error("[TokenService] Unexpected error while retrieving user info", e);
            throw new InternalServerException(ResponseCode.USER_INFO_ERROR);
        }

    }

    /**
     * 회원가입
     *
     * @param reqDto 회원가입 요청 정보
     */
    public void signupUser(SignupReqDto reqDto) {
        // 중복 사용자 검증
        if (userRepository.existsByUserId(reqDto.getUserId())) {
            throw new DataConflictException(ResponseCode.CONFLICT_USER_ERROR);
        }

        // 비밀번호 암호화 및 사용자 생성
        String encodedPassword = passwordEncoder.encode(reqDto.getPassword());
        User user = User.created(reqDto.getUserId(), reqDto.getUsername(), encodedPassword, UserRole.USER.value(), UserStatus.PENDING);

        userRepository.save(user);
        notiService.notifySignup(user);
    }

    /**
     * 로그인
     *
     * @param reqDto 로그인 요청 정보
     * @return TokenInfo JWT 토큰 정보
     */
    public TokenInfo loginUser(LoginReqDto reqDto) {
        try {
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(reqDto.getUserId(), reqDto.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            if (authentication.getPrincipal() instanceof UserDetailDto userDetailDto) {
                return tokenUtils.generateToken(userDetailDto.getUserId());
            }

            throw new InternalServerException(ResponseCode.INTERNAL_SERVER_ERROR);
        } catch (DisabledException e) {
            throw new DataNotFoundException(ResponseCode.NOT_FOUND_APPROVED_USER);
        } catch (AuthenticationException e) {
            throw new DataNotFoundException(ResponseCode.NOT_FOUND_LOGIN_USER);
        }
    }

    /**
     * 로그아웃
     *
     * @param request HTTP 요청
     */
    public void logoutUser(HttpServletRequest request) {
        // SecurityContext 초기화
        SecurityContextHolder.clearContext();

        // 세션 무효화
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /**
     * 계정 승인
     *
     * @param userNo 승인할 사용자 번호
     */
    public void approveUser(Long userNo) {
        User user = userRepository.findById(userNo).orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_USER));
        user.approve();
    }

    /**
     * 승인 대기 사용자 목록 조회
     *
     * @return 승인 대기(PENDING) 사용자 리스트
     */
    @Transactional(readOnly = true)
    public List<PendingUserResDto> getPendingUserList() {
        return userRepository.findAllByStatusOrderByUserNoDesc(UserStatus.PENDING).stream()
                .map(PendingUserResDto::of)
                .toList();
    }

    /**
     * 가입 거절
     * 승인 대기(PENDING) 계정만 대상이며, 같은 ID로 다시 가입할 수 있도록 계정을 삭제한다.
     *
     * @param userNo 거절할 사용자 번호
     */
    public void rejectUser(Long userNo) {
        User user = userRepository.findById(userNo)
                .filter(found -> UserStatus.PENDING.equals(found.getStatus()))
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_PENDING_USER));
        userRepository.delete(user);
    }

    /**
     * 승인된 사용자 목록 조회
     *
     * @return 승인된(ACTIVE) 사용자 리스트
     */
    @Transactional(readOnly = true)
    public List<ActiveUserResDto> getActiveUserList() {
        return userRepository.findAllByStatusOrderByUserNoDesc(UserStatus.ACTIVE).stream()
                .map(ActiveUserResDto::of)
                .toList();
    }

    /**
     * 권한 변경
     * 권한은 다른 계정이 부여해야 하므로 본인의 권한은 바꿀 수 없다.
     *
     * @param userNo 권한을 바꿀 사용자 번호
     * @param reqDto 권한 변경 요청 정보
     */
    public void changeGrant(Long userNo, GrantChangeReqDto reqDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserDetailDto loginUser
                && loginUser.getUserNo().equals(userNo)) {
            throw new ValidationException(ResponseCode.INVALID_SELF_GRANT_CHANGE);
        }
        User user = userRepository.findById(userNo)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_USER));
        user.changeGrant(UserRole.valueOf(reqDto.getGrant()).value());
    }

    /**
     * 비밀번호 변경
     *
     * @param request HTTP 요청 객체
     * @param reqDto  비밀번호 변경 요청 정보
     */
    public void changePassword(HttpServletRequest request, PasswordChangeReqDto reqDto) {
        String userId = tokenUtils.getUserIdFromHeader(request);
        User user = userRepository.findOptionalByUserId(userId)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_USER));

        if (!passwordEncoder.matches(reqDto.getCurrentPassword(), user.getPassword())) {
            throw new ValidationException(ResponseCode.INVALID_CURRENT_PASSWORD);
        }
        if (reqDto.getCurrentPassword().equals(reqDto.getNewPassword())) {
            throw new ValidationException(ResponseCode.INVALID_SAME_PASSWORD);
        }

        user.changePassword(passwordEncoder.encode(reqDto.getNewPassword()));
    }

    /**
     * 회원탈퇴
     *
     * @param request HTTP 요청 객체
     */
    public void withdrawUser(HttpServletRequest request) {
        // 현재 인증된 사용자 정보 조회
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserDetailDto loginUser)) {
            throw new InternalServerException(ResponseCode.UNAUTHORIZED_USER_GRANT);
        }

        // authentication.getName()은 UserDetailDto.getUsername(), 곧 표시명이라 로그인 ID로 쓸 수 없다.
        String userId = loginUser.getUserId();
        User user = userRepository.findOptionalByUserId(userId)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_USER));

        // 사용자 삭제
        userRepository.delete(user);

        // 로그아웃 처리
        logoutUser(request);
    }

}
