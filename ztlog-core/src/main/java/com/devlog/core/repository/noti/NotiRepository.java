package com.devlog.core.repository.noti;

import com.devlog.core.common.enumulation.UseYN;
import com.devlog.core.entity.noti.Noti;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotiRepository extends JpaRepository<Noti, Long> {

    List<Noti> findAllByUserNoOrderByNotiNoDesc(Long userNo, Pageable pageable);

    long countByUserNoAndReadYn(Long userNo, UseYN readYn);

    Optional<Noti> findByNotiNoAndUserNo(Long notiNo, Long userNo);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Noti n set n.readYn = com.devlog.core.common.enumulation.UseYN.Y, n.updDttm = CURRENT_TIMESTAMP"
            + " where n.userNo = :userNo and n.readYn = com.devlog.core.common.enumulation.UseYN.N")
    int readAllByUserNo(@Param("userNo") Long userNo);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Noti n where n.inpDttm < :before")
    int deleteAllByInpDttmBefore(@Param("before") LocalDateTime before);
}
