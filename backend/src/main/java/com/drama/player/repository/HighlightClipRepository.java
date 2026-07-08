package com.drama.player.repository;

import com.drama.player.entity.HighlightClip;
import com.drama.player.enums.ClipTag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HighlightClipRepository extends JpaRepository<HighlightClip, Long> {
    List<HighlightClip> findAllByOrderByHeatScoreDesc(Pageable pageable);
    List<HighlightClip> findByTagOrderByHeatScoreDesc(ClipTag tag, Pageable pageable);
}
