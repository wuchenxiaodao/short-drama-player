package com.drama.player.service;

import com.drama.player.entity.Drama;
import com.drama.player.entity.User;
import com.drama.player.entity.WatchHistory;
import com.drama.player.repository.DramaRepository;
import com.drama.player.repository.UserRepository;
import com.drama.player.repository.WatchHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProgressService {
    private final WatchHistoryRepository historyRepo;
    private final DramaRepository dramaRepo;
    private final UserRepository userRepo;

    public void report(Long dramaId, Long userId, Integer episodeNumber, Integer positionMs) {
        Drama drama = dramaRepo.findById(dramaId).orElseThrow();
        User user = userRepo.findById(userId).orElseThrow();
        WatchHistory h = historyRepo.findByUserIdAndDramaId(userId, dramaId).orElse(new WatchHistory());
        h.setDrama(drama);
        h.setUser(user);
        h.setEpisodeNumber(episodeNumber);
        h.setPositionMs(positionMs != null ? positionMs : 0);
        historyRepo.save(h);
    }

    public List<Map<String, Object>> history(Long userId) {
        return historyRepo.findByUserIdOrderByLastWatchedAtDesc(userId, PageRequest.of(0, 50))
                .stream().map(this::toMap).toList();
    }

    public List<Map<String, Object>> continueWatching(Long userId) {
        return historyRepo.findByUserIdOrderByLastWatchedAtDesc(userId, PageRequest.of(0, 6))
                .stream().map(this::toMap).toList();
    }

    private Map<String, Object> toMap(WatchHistory h) {
        Map<String, Object> m = new LinkedHashMap<>();
        Drama d = h.getDrama();
        m.put("drama_id", d.getId());
        m.put("drama_title", d.getTitle());
        m.put("cover_url", d.getCoverUrl());
        m.put("category", d.getCategory());
        m.put("total_episodes", d.getTotalEpisodes());
        m.put("rating", d.getRating());
        m.put("episode_number", h.getEpisodeNumber());
        m.put("position_ms", h.getPositionMs());
        m.put("last_watched_at", h.getLastWatchedAt() != null ? h.getLastWatchedAt().toString() : null);
        return m;
    }
}
