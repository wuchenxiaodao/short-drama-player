package com.drama.player.repository;

import com.drama.player.entity.Danmaku;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DanmakuRepository extends JpaRepository<Danmaku, Long> {
    List<Danmaku> findByEpisodeIdOrderByPositionMs(Long episodeId);
}
