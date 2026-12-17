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
     * 파일(썸네일) 정보 변경
     */
    public void updateFile(String path, String name, String ext) {
        this.ctntPath = blankToNull(path);
        this.ctntName = blankToNull(name);
        this.ctntExt = blankToNull(ext);
    }

    /** 빈 문자열은 null로 맞추기 */
    static String blankToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value;
    }

}
