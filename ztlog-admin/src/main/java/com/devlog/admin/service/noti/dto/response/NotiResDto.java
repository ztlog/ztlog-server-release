package com.devlog.admin.service.noti.dto.response;

import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.common.enumulation.NotiType;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.entity.noti.Noti;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class NotiResDto {

    @Schema(description = "알림 번호 (읽음 처리 API에 사용)")
    private Long notiNo;

    @Schema(description = "알림 종류 (SIGNUP / COMMENT / BATCH)")
    private NotiType notiType;

    @Schema(description = "알림 메시지")
    private String message;

    @Schema(description = "알림 클릭 시 이동할 어드민 경로")
    private String link;

    @Schema(description = "읽음 여부 (Y / N)")
    private UseYN readYn;

    @Schema(description = "알림 생성일시")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = CommonConstants.DEFAULT_DATETIME_FORMAT, timezone = "Asia/Seoul")
    private LocalDateTime inpDttm;

    public static NotiResDto of(Noti noti) {
        return NotiResDto.builder()
                .notiNo(noti.getNotiNo())
                .notiType(noti.getNotiType())
                .message(noti.getMessage())
                .link(noti.getLink())
                .readYn(noti.getReadYn())
                .inpDttm(noti.getInpDttm())
                .build();
    }
}
