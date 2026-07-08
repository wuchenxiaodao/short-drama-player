package com.drama.player.service;

import com.drama.player.entity.Episode;
import com.drama.player.entity.InteractionPoint;
import com.drama.player.entity.WatchHistory;
import com.drama.player.repository.EpisodeRepository;
import com.drama.player.repository.InteractionPointRepository;
import com.drama.player.repository.WatchHistoryRepository;
import com.drama.player.security.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class EpisodeService {
    private final EpisodeRepository episodeRepo;
    private final InteractionPointRepository interactionRepo;
    private final WatchHistoryRepository historyRepo;
    private final UnlockService unlockService;
    private final VideoSignService videoSignService;

    public List<Episode> getEpisodes(Long dramaId) {
        return episodeRepo.findByDramaIdOrderByEpisodeNumber(dramaId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPlayInfo(Long episodeId, Long dramaId, Integer epNumber, Long userId) {
        Episode ep;
        if (dramaId != null && epNumber != null) {
            ep = episodeRepo.findByDramaIdAndEpisodeNumber(dramaId, epNumber)
                    .orElseThrow(() -> new RuntimeException("Episode not found"));
        } else {
            ep = episodeRepo.findById(episodeId)
                    .orElseThrow(() -> new RuntimeException("Episode not found"));
        }

        List<InteractionPoint> interactions = interactionRepo.findByEpisodeIdOrderByTimestampMs(ep.getId());

        Long lastPosMs = 0L;
        if (userId != null) {
            Optional<WatchHistory> hist = historyRepo.findByUserIdAndDramaId(userId, ep.getDrama().getId());
            if (hist.isPresent() && Objects.equals(hist.get().getEpisodeNumber(), ep.getEpisodeNumber())) {
                lastPosMs = hist.get().getPositionMs().longValue();
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("episodeId", ep.getId());
        result.put("dramaId", ep.getDrama().getId());
        result.put("episodeNumber", ep.getEpisodeNumber());
        result.put("title", ep.getTitle());
        Long currentUserId = AuthUtils.getCurrentUserId();
        String signedVideoUrl = videoSignService.signUrl(ep.getVideoUrl(), currentUserId != null ? currentUserId : 0L);
        result.put("videoUrl", signedVideoUrl);
        result.put("durationSeconds", ep.getDurationSeconds());
        result.put("lastPositionMs", lastPosMs);
        result.put("isFree", Boolean.TRUE.equals(ep.getIsFree()));
        result.put("coinPrice", ep.getCoinPrice() != null ? ep.getCoinPrice() : 0);
        result.put("unlocked", userId != null ? unlockService.hasAccess(userId, ep.getId()) : Boolean.TRUE.equals(ep.getIsFree()));
        result.put("interactions", interactions.stream().map(ip -> {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", ip.getId());
            im.put("episode_id", ip.getEpisode().getId());
            im.put("timestamp_ms", ip.getTimestampMs());
            im.put("type", ip.getType().name());
            im.put("question_text", ip.getQuestionText());
            im.put("options_json", ip.getOptionsJson());
            im.put("correct_answer", ip.getCorrectAnswer());
            im.put("points", ip.getPoints());
            return im;
        }).toList());
        return result;
    }
}
