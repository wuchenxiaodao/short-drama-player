package com.drama.player.repository;

import com.drama.player.entity.EpisodeUnlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EpisodeUnlockRepository extends JpaRepository<EpisodeUnlock, Long> {
    Optional<EpisodeUnlock> findByUserIdAndEpisodeId(Long userId, Long episodeId);
    List<EpisodeUnlock> findByUserIdAndEpisodeIdIn(Long userId, List<Long> episodeIds);
    long countByUserIdAndUnlockType(Long userId, String unlockType);
}
