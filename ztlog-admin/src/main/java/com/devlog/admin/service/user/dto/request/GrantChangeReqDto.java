package com.devlog.admin.service.user.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class GrantChangeReqDto {

    @Schema(description = "변경할 권한 (ADMIN / USER)")
    @NotBlank(message = "권한은 필수입니다.")
    @Pattern(regexp = "ADMIN|USER", message = "권한은 ADMIN 또는 USER만 가능합니다.")
    private String grant;

}
