package com.devlog.admin.controller.user;

import com.devlog.admin.service.user.dto.request.GrantChangeReqDto;
import com.devlog.admin.service.user.dto.request.PasswordChangeReqDto;
import com.devlog.admin.service.user.dto.request.SignupReqDto;
import com.devlog.admin.service.user.dto.response.ActiveUserResDto;
import com.devlog.admin.service.user.dto.response.PendingUserResDto;
import com.devlog.admin.service.user.dto.response.UserResDto;
import com.devlog.admin.service.user.UserService;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.dto.Response;
import com.devlog.core.common.dto.TokenInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.*;
import com.devlog.admin.service.user.dto.request.LoginReqDto;

import java.util.List;

@Tag(name = "유저 컨트롤러", description = "유저 컨트롤러")
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1")
public class UserController {

    private final UserService userService;

    /**
     * 어드민 정보 조회
     *
     * @param request HTTP 요청 객체
     * @return 어드민 정보 반환
     */
    @Operation(summary = "어드민 정보 조회", description = "어드민 정보 조회")
    @GetMapping("/user/info")
    public ResponseEntity<Response<UserResDto>> getUserInfo(HttpServletRequest request) {
        return Response.success(ResponseCode.OK_SUCCESS, userService.getUserInfo(request));
    }

    /**
     * 회원가입하기
     *
     * @param reqDto 회원가입 요청 객체
     * @return 성공 응답
     */
    @Operation(summary = "회원가입하기", description = "회원가입하기")
    @PostMapping("/user/signup")
    public ResponseEntity<Response<String>> signupUser(@RequestBody @Valid SignupReqDto reqDto) {
        userService.signupUser(reqDto);
        return Response.success(ResponseCode.CREATED_SUCCESS);
    }

    /**
     * 로그인하기
     *
     * @param reqDto 로그인 요청 객체
     * @return JWT 토큰 정보
     */
    @Operation(summary = "로그인하기", description = "로그인하기")
    @PostMapping("/user/login")
    public ResponseEntity<Response<TokenInfo>> loginUser(@RequestBody @Valid LoginReqDto reqDto) {
        TokenInfo tokenInfo = userService.loginUser(reqDto);
        return Response.success(ResponseCode.OK_SUCCESS, tokenInfo);
    }

    /**
     * 로그아웃하기
     *
     * @param request HTTP 요청
     * @return 성공 응답
     */
    @Operation(summary = "로그아웃하기", description = "로그아웃하기")
    @PostMapping("/user/logout")
    public ResponseEntity<Response<String>> logoutUser(HttpServletRequest request) {
        userService.logoutUser(request);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 계정 승인하기
     *
     * @param userNo 승인할 사용자 번호
     * @return 성공 응답
     */
    @Secured("ADMIN")
    @Operation(summary = "회원가입 승인하기", description = "회원가입 승인하기")
    @PatchMapping("/user/{userNo}/approve")
    public ResponseEntity<Response<String>> approveUser(@PathVariable Long userNo) {
        userService.approveUser(userNo);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 승인 대기 사용자 목록 조회하기
     *
     * @return 승인 대기 사용자 목록
     */
    @Secured("ADMIN")
    @Operation(summary = "승인 대기 사용자 목록 조회", description = "회원가입 후 승인 대기(PENDING) 중인 사용자 목록 조회")
    @GetMapping("/user/pending")
    public ResponseEntity<Response<List<PendingUserResDto>>> getPendingUserList() {
        return Response.success(ResponseCode.OK_SUCCESS, userService.getPendingUserList());
    }

    /**
     * 가입 거절하기
     *
     * @param userNo 거절할 사용자 번호
     * @return 성공 응답
     */
    @Secured("ADMIN")
    @Operation(summary = "회원가입 거절하기", description = "승인 대기(PENDING) 계정을 삭제한다. 같은 ID로 다시 가입할 수 있다.")
    @DeleteMapping("/user/{userNo}/reject")
    public ResponseEntity<Response<String>> rejectUser(@PathVariable Long userNo) {
        userService.rejectUser(userNo);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 승인된 사용자 목록 조회하기
     *
     * @return 승인된 사용자 목록
     */
    @Operation(summary = "승인된 사용자 목록 조회", description = "승인된(ACTIVE) 사용자 목록 조회 (로그인한 계정이면 조회 가능)")
    @GetMapping("/user/list")
    public ResponseEntity<Response<List<ActiveUserResDto>>> getActiveUserList() {
        return Response.success(ResponseCode.OK_SUCCESS, userService.getActiveUserList());
    }

    /**
     * 권한 변경하기
     * 1인 운영이라 간소화해 권한 검사 없이 로그인한 계정이면 호출할 수 있다. 단, 본인의 권한은 바꿀 수 없다.
     *
     * @param userNo 권한을 바꿀 사용자 번호
     * @param reqDto 권한 변경 요청 객체
     * @return 성공 응답
     */
    @Operation(summary = "권한 변경하기", description = "사용자 권한을 ADMIN 또는 USER로 변경 (로그인한 계정이면 호출 가능, 본인 권한은 변경 불가)")
    @PatchMapping("/user/{userNo}/grant")
    public ResponseEntity<Response<String>> changeGrant(@PathVariable Long userNo, @RequestBody @Valid GrantChangeReqDto reqDto) {
        userService.changeGrant(userNo, reqDto);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 비밀번호 변경하기
     *
     * @param request HTTP 요청
     * @param reqDto  비밀번호 변경 요청 객체
     * @return 성공 응답
     */
    @Operation(summary = "비밀번호 변경하기", description = "현재 비밀번호 확인 후 새 비밀번호로 변경")
    @PatchMapping("/user/password")
    public ResponseEntity<Response<String>> changePassword(HttpServletRequest request, @RequestBody @Valid PasswordChangeReqDto reqDto) {
        userService.changePassword(request, reqDto);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 회원탈퇴하기
     *
     * @param request HTTP 요청
     * @return 성공 응답
     */
    @Operation(summary = "회원탈퇴하기", description = "회원탈퇴하기")
    @DeleteMapping("/user/withdraw")
    public ResponseEntity<Response<String>> withdrawUser(HttpServletRequest request) {
        userService.withdrawUser(request);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

}
