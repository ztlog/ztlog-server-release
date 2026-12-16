package com.devlog.core.entity.noti;

import com.devlog.core.common.enumulation.NotiType;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * 알림. 받는 사용자마다 한 행씩 저장해 읽음 상태를 사용자별로 관리한다.
 * 사용자와의 물리 FK·연관관계는 두지 않고 USER_NO만 저장한다.
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
@Table(name = "noti_mst")
public class Noti extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "NOTI_NO", nullable = false)
    private Long notiNo;

    @Column(name = "USER_NO", nullable = false)
    private Long userNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "NOTI_TYPE", nullable = false)
    private NotiType notiType;

    @Column(name = "MESSAGE", nullable = false)
    private String message;

    @Column(name = "LINK")
    private String link;

    @Enumerated(EnumType.STRING)
    @Column(name = "READ_YN", nullable = false)
    private UseYN readYn;

    public static Noti created(Long userNo, NotiType notiType, String message, String link) {
        return Noti.builder()
                .userNo(userNo)
                .notiType(notiType)
                .message(message)
                .link(link)
                .readYn(UseYN.N)
                .build();
    }

    public void read() {
        this.readYn = UseYN.Y;
    }
}
