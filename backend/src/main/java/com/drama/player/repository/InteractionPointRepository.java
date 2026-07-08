package com.drama.player.repository;

import com.drama.player.entity.InteractionPoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InteractionPointRepository extends JpaRepository<InteractionPoint, Long> {
    List<InteractionPoint> findByEpisodeIdOrderByTimestampMs(Long episodeId);
}
