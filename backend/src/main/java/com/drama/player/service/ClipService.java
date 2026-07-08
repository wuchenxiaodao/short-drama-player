package com.drama.player.service;

import com.drama.player.entity.HighlightClip;
import com.drama.player.enums.ClipTag;
import com.drama.player.repository.HighlightClipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ClipService {
    private final HighlightClipRepository clipRepo;

    public Map<String, Object> flow(int page, int size, String tag) {
        List<HighlightClip> clips;
        if (tag == null || tag.isEmpty() || "全部".equals(tag)) {
            clips = clipRepo.findAllByOrderByHeatScoreDesc(PageRequest.of(page, size));
        } else {
            clips = clipRepo.findByTagOrderByHeatScoreDesc(ClipTag.valueOf(tag), PageRequest.of(page, size));
        }
        List<Map<String, Object>> content = clips.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("title", c.getTitle());
            m.put("startTime", c.getStartTime());
            m.put("endTime", c.getEndTime());
            m.put("tag", c.getTag().name());
            m.put("heatScore", c.getHeatScore());
            m.put("playCount", c.getPlayCount());
            m.put("clickCount", c.getClickCount());
            m.put("clipUrl", c.getClipUrl());
            m.put("coverUrl", c.getCoverUrl());
            m.put("dramaTitle", c.getDramaTitle());
            m.put("dramaCoverUrl", c.getDramaCoverUrl());
            m.put("dramaEpisodeCount", c.getDramaEpisodeCount());
            m.put("dramaId", c.getDrama().getId());
            return m;
        }).toList();
        return Map.of("content", content, "totalElements", content.size());
    }

    public void recordPlay(Long id) {
        HighlightClip c = clipRepo.findById(id).orElseThrow();
        c.setPlayCount(c.getPlayCount() == null ? 1 : c.getPlayCount() + 1);
        clipRepo.save(c);
    }

    public void recordClick(Long id) {
        HighlightClip c = clipRepo.findById(id).orElseThrow();
        c.setClickCount(c.getClickCount() == null ? 1 : c.getClickCount() + 1);
        clipRepo.save(c);
    }

    public void recordLike(Long id) {
        HighlightClip c = clipRepo.findById(id).orElseThrow();
        c.setHeatScore(c.getHeatScore() == null ? 1 : c.getHeatScore() + 1);
        clipRepo.save(c);
    }
}
