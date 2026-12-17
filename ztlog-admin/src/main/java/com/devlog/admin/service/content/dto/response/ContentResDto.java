package com.devlog.admin.service.content.dto.response;

import com.devlog.admin.service.tag.dto.request.TagInfoReqDto;
import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.common.enumulation.DeletedYN;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.content.ContentDetail;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class ContentResDto {

    @Schema(description = "게시물 번호")
    private Long ctntNo;

    @Schema(description = "게시물 제목")
    @Size(max = CommonConstants.TITLE_SIZE, message = "content title length is too long!!")
    private String title;

    @Schema(description = "게시물 부제목")
    @Size(max = CommonConstants.SUBTITLE_SIZE, message = "content title length is too long!!")
    private String subTitle;

    @Schema(description = "카테고리 번호")
    private Long cateNo;

    @Schema(description = "게시물 내용")
    private String body;

    @Schema(description = "게시물 태그 목록")
    private List<TagInfoReqDto> tags;

    @Schema(description = "게시물 경로")
    private String path;

    @Schema(description = "게시물 이름")
    private String name;

    @Schema(description = "게시물 파일 확장자")
    private String ext;

    @Schema(description = "게시물 삭제 여부")
    private DeletedYN deletedYn;

    @Schema(description = "게시물 생성자", defaultValue = CommonConstants.ADMIN_NAME)
    private String inpUser;

    @Schema(description = "게시물 생성일시")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = CommonConstants.DEFAULT_DATETIME_FORMAT, timezone = "Asia/Seoul")
    private LocalDateTime inpDttm;

    @Schema(description = "게시물 수정일시")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = CommonConstants.DEFAULT_DATETIME_FORMAT, timezone = "Asia/Seoul")
    private LocalDateTime updDttm;

    public static ContentResDto of(Content content) {
        ContentDetail contentDetail = content.getContentDetail();
        return ContentResDto.builder()
                .ctntNo(content.getCtntNo())
                .title(content.getCtntTitle())
                .cateNo(Optional.ofNullable(content.getCategory()).map(Category::getCateNo).orElse(null))
                .body(contentDetail.getCtntBody())
                .tags(TagInfoReqDto.toTagInfoList(content.getContentTags()))
                .path(contentDetail.getCtntPath())
                .name(contentDetail.getCtntName())
                .ext(contentDetail.getCtntExt())
                .inpUser(content.getInpUser())
                .inpDttm(content.getInpDttm())
                .updDttm(content.getUpdDttm())
                .build();
    }

}
