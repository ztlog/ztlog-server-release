package com.devlog.core.repository.content;

import com.devlog.core.entity.content.ContentDraft;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContentDraftRepository extends JpaRepository<ContentDraft, Long> {

    boolean existsByCtntNo(Long ctntNo);

    List<ContentDraft> findAllByCtntNo(Long ctntNo);

}