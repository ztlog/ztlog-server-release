package com.devlog.core.entity.content;

import jakarta.persistence.*;
import lombok.*;

import org.springframework.util.StringUtils;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
@Table(name = "contents_dtl")
public class ContentDetail {

    @OneToOne
    @MapsId
    @JoinColumn(name = "CTNT_NO")
    Content content;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CTNT_NO", nullable = false)
    private Long ctntNo;

    @Column(name = "CTNT_TITLE", nullable = false)
    private String ctntTitle;

    @Column(name = "CTNT_BODY", nullable = false)
    private String ctntBody;

    @Column(name = "CTNT_PATH")
    private String ctntPath;

    @Column(name = "CTNT_NAME")
    private String ctntName;

    @Column(name = "CTNT_EXT")
    private String ctntExt;

    @Column(name = "INP_USER", nullable = false)
    private String inpUser;

    public static ContentDetail created(String title, String body, String inpUser, Content content) {
        return ContentDetail.builder()
                .ctntTitle(title)
                .ctntBody(body)
                .inpUser(inpUser)
                .content(content)
                .build();
    }

    public void updated(String title, String body, Content content, String inpUser) {
        this.ctntTitle = title;
        this.ctntBody = body;
        this.content = content;
        this.inpUser = inpUser;
    }

    /**
     * 파일(썸네일) 정보 변경. 요청 값을 최종 상태로 보고 그대로 덮어쓴다.
     * null·빈 문자열은 "썸네일 없음"으로 보고 null로 저장한다. (초안 저장과 같은 규칙)
     */
    public void updateFile(String path, String name, String ext) {
        this.ctntPath = blankToNull(path);
        this.ctntName = blankToNull(name);
        this.ctntExt = blankToNull(ext);
    }

    /** 파일 정보 저장 규칙: 빈 문자열은 null로 맞춘다. 초안(ContentDraft)도 같은 규칙을 쓴다. */
    static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

}
