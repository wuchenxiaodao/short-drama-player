package com.drama.player.repository;

import com.drama.player.entity.Episode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EpisodeRepository extends JpaRepository<Episode, Long> {
    List<Episode> findByDramaIdOrderByEpisodeNumber(Long dramaId);
    Optional<Episode> findByDramaIdAndEpisodeNumber(Long dramaId, Integer episodeNumber);
}
