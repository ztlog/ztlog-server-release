package com.devlog.admin.mapper.tag;

import com.devlog.admin.service.tag.dto.response.TagCountResDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TagMapper {
    Integer selectCountTagList();

    List<TagCountResDto> selectTagList(@Param("offset") int offset, @Param("limit") int limit);
}
