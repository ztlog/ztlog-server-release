package com.devlog.core.config.exception;

import com.devlog.core.common.enumulation.ResponseCode;
import lombok.Getter;

import java.io.Serial;

@Getter
public abstract class CoreException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = -5973020248307001293L;
    private final ResponseCode responseCode;

    // 응답 message는 생성자로 받은 문구를 그대로 쓴다. (getMessage를 ResponseCode 문구로 덮어쓰면 개별 문구가 버려진다)
    public CoreException(String message, ResponseCode responseCode) {
        super(message);
        this.responseCode = responseCode;
    }

    // 케이스별로 정의한 ResponseCode의 문구를 그대로 쓴다.
    public CoreException(ResponseCode responseCode) {
        this(responseCode.getMessage(), responseCode);
    }

    public int getStatus() {
        return this.responseCode.getStatus();
    }

}
