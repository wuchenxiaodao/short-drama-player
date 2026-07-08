package com.drama.player.repository;

import com.drama.player.entity.WatchHistory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WatchHistoryRepository extends JpaRepository<WatchHistory, Long> {
    List<WatchHistory> findByUserIdOrderByLastWatchedAtDesc(Long userId, Pageable pageable);
    Optional<WatchHistory> findByUserIdAndDramaId(Long userId, Long dramaId);
}
