package com.devlog.core.entity;

import com.devlog.core.common.constants.CommonConstants;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDateTime;

@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseTimeEntity {

    @CreatedDate
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = CommonConstants.DEFAULT_DATETIME_FORMAT, timezone = "Asia/Seoul")
    @Column(name = "INP_DTTM", nullable = false, updatable = false)
    private LocalDateTime inpDttm;

    @LastModifiedDate
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = CommonConstants.DEFAULT_DATETIME_FORMAT, timezone = "Asia/Seoul")
    @Column(name = "UPD_DTTM", nullable = false)
    private LocalDateTime updDttm;

    /**
     * 이 엔티티의 컬럼이 바뀌지 않아도 수정일을 갱신한다.
     * 연관 엔티티(본문 등)만 바뀐 경우 UPDATE가 나가지 않아 {@link LastModifiedDate}가 갱신되지 않으므로,
     * 수정일 값을 바꿔 UPDATE가 나가게 한다. (UPDATE 직전에 Auditing이 현재 시각으로 다시 채움)
     */
    protected void markModified() {
        this.updDttm = LocalDateTime.now();
    }

}
