package com.devlog.admin.service.noti.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class NotiListResDto {

    @Schema(description = "안 읽은 알림 수 (목록에 없는 오래된 알림 포함)")
    private Long unreadCount;

    @Schema(description = "최근 알림 목록 (최신순)")
    private List<NotiResDto> list;

    public static NotiListResDto of(long unreadCount, List<NotiResDto> list) {
        return NotiListResDto.builder()
                .unreadCount(unreadCount)
                .list(list)
                .build();
    }
}
