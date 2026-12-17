package com.devlog.admin.service.user.dto.response;

import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.entity.user.User;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class ActiveUserResDto {

    @Schema(description = "사용자 번호 (권한 변경 API에 사용)")
    private Long userNo;

    @Schema(description = "사용자 ID")
    private String userId;

    @Schema(description = "사용자명")
    private String username;

    @Schema(description = "권한 (ADMIN / USER)")
    private String grant;

    @Schema(description = "가입일시")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = CommonConstants.DEFAULT_DATETIME_FORMAT, timezone = "Asia/Seoul")
    private LocalDateTime inpDttm;

    public static ActiveUserResDto of(User user) {
        return ActiveUserResDto.builder()
                .userNo(user.getUserNo())
                .userId(user.getUserId())
                .username(user.getUsername())
                .grant(user.getGrant())
                .inpDttm(user.getInpDttm())
                .build();
    }
}
