package com.devlog.admin.controller.noti;

import com.devlog.admin.service.noti.NotiService;
import com.devlog.admin.service.noti.dto.response.NotiListResDto;
import com.devlog.core.common.dto.Response;
import com.devlog.core.common.enumulation.ResponseCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "알림 컨트롤러", description = "로그인한 사용자의 알림 조회·읽음 처리")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/noti")
public class NotiController {

    private final NotiService notiService;

    /**
     * 알림 목록 조회하기
     *
     * @return 최근 알림 목록과 안 읽은 알림 수
     */
    @Operation(summary = "알림 목록 조회", description = "로그인한 사용자의 최근 알림 목록과 안 읽은 알림 수 조회")
    @GetMapping
    public ResponseEntity<Response<NotiListResDto>> getNotiList() {
        return Response.success(ResponseCode.OK_SUCCESS, notiService.getNotiList());
    }

    /**
     * 알림 읽음 처리하기
     *
     * @param notiNo 알림 번호
     * @return 성공 응답
     */
    @Operation(summary = "알림 읽음 처리", description = "로그인한 사용자의 알림 한 건 읽음 처리")
    @PatchMapping("/{notiNo}/read")
    public ResponseEntity<Response<String>> readNoti(@PathVariable Long notiNo) {
        notiService.readNoti(notiNo);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 알림 전체 읽음 처리하기
     *
     * @return 성공 응답
     */
    @Operation(summary = "알림 전체 읽음 처리", description = "로그인한 사용자의 알림 전체 읽음 처리")
    @PatchMapping("/read")
    public ResponseEntity<Response<String>> readAllNoti() {
        notiService.readAllNoti();
        return Response.success(ResponseCode.OK_SUCCESS);
    }
}
