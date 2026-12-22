package com.devlog.core.repository.content;

import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.entity.content.Content;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ContentRepository extends JpaRepository<Content, Long>, ContentRepositoryCustom {

    Page<Content> findAllByCtntTitleContaining(String ctntTitle, Pageable pageable);

    Page<Content> findAllByCategoryUseYn(UseYN useYn, Pageable pageable);

    Page<Content> findAllByCategoryCateNo(Long categoryCateNo, Pageable pageable);

    Integer countByCategoryCateNo(Long categoryCateNo);

    // soft delete: DELETED_YN·UPD_DTTM 직접 갱신
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "update contents_mst set DELETED_YN = 'Y', UPD_DTTM = now() where CTNT_NO = :ctntNo and DELETED_YN = 'N'",
            nativeQuery = true)
    int softDeleteByCtntNo(@Param("ctntNo") Long ctntNo);

}
