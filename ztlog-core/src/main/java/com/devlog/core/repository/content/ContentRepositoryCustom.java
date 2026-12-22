package com.devlog.core.repository.content;

import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.entity.content.Content;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ContentRepositoryCustom {

    Page<Content> findContentsByCondition(SearchType type, String param, int page);

    Page<Content> findContentsByCondition(SearchType type, String param, int page, UseYN useYn);

    Page<Content> findContentsByTagNo(Long tagNo, UseYN useYn, Pageable pageable);
}
