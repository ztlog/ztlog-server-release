package com.devlog.api.service.tag.dto;

import com.devlog.core.common.constants.CommonConstants;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.entity.content.ContentTag;
import com.devlog.core.entity.tag.Tag;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class TagResDto {

    @Schema(description = "태그 번호")
    private Long tagNo;

    @Schema(description = "태그 이름")
    @NotNull(message = "tag name can not be null!!")
    @Size(max = CommonConstants.TAG_NAME_SIZE, message = "tag name length is too long!!")
    private String tagName;

    @Schema(description = "태그된 게시물 갯수")
    private Integer count;

    public static TagResDto of(Tag tag) {
        return TagResDto.builder()
                .tagNo(tag.getTagNo())
                .tagName(tag.getTagName())
                .count(tag.getContentTags().size())
                .build();
    }

    /**
     * 카테고리 사용 여부 기준 태그 정보 만들기
     *
     * @param tag   태그 엔티티
     * @param useYn 카테고리 사용 여부
     * @return 태그 정보
     */
    public static TagResDto of(Tag tag, UseYN useYn) {
        return TagResDto.builder()
                .tagNo(tag.getTagNo())
                .tagName(tag.getTagName())
                .count((int) tag.getContentTags().stream()
                        .map(ContentTag::getContents)
                        .filter(content -> content.isCategoryUseYn(useYn))
                        .count())
                .build();
    }

}
