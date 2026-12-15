package com.devlog.admin.mapper.content;

import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.core.common.enumulation.SearchType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface ContentMapper {
    // cateNos가 null이면 카테고리 조건 없이 전체 조회
    Integer selectCountContentList(@Param("cateNos") List<Long> cateNos, @Param("tagNo") Long tagNo, @Param("deleted") boolean deleted);

    List<ContentResDto> selectContentList(@Param("cateNos") List<Long> cateNos, @Param("tagNo") Long tagNo, @Param("deleted") boolean deleted,
                                          @Param("offset") int offset, @Param("limit") int limit);

    Integer selectCountSearchContentList(@Param("type") SearchType type, @Param("param") String param,
                                         @Param("cateNos") List<Long> cateNos, @Param("tagNo") Long tagNo);

    List<ContentResDto> selectSearchContentList(@Param("type") SearchType type, @Param("param") String param,
                                                @Param("cateNos") List<Long> cateNos, @Param("tagNo") Long tagNo,
                                                @Param("offset") int offset, @Param("limit") int limit);

    Optional<ContentResDto> selectContent(Long ctntNo);

    boolean existsDeletedContent(Long ctntNo);

    Optional<Long> selectCateNoOfContent(Long ctntNo);

    int restoreDeletedContent(@Param("ctntNo") Long ctntNo, @Param("cateNo") Long cateNo);

    void deleteContentTagsByCtntNo(Long ctntNo);

    void deleteContentViewStatsByCtntNo(Long ctntNo);

    void deleteContentCmmtStatsByCtntNo(Long ctntNo);

    void deleteContentDtlByCtntNo(Long ctntNo);

    int deleteDeletedContentMst(Long ctntNo);
}
