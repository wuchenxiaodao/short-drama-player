package com.drama.player.service;

import com.drama.player.entity.Danmaku;
import com.drama.player.entity.Episode;
import com.drama.player.entity.User;
import com.drama.player.repository.DanmakuRepository;
import com.drama.player.repository.EpisodeRepository;
import com.drama.player.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DanmakuService {
    private final DanmakuRepository danmakuRepo;
    private final EpisodeRepository episodeRepo;
    private final UserRepository userRepo;

    public List<Map<String, Object>> getByEpisode(Long episodeId) {
        return danmakuRepo.findByEpisodeIdOrderByPositionMs(episodeId).stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("content", d.getContent());
            m.put("positionMs", d.getPositionMs());
            m.put("color", d.getColor());
            return m;
        }).toList();
    }

    public Map<String, Object> send(Long episodeId, Long userId, String content, Integer positionMs, String color) {
        Episode ep = episodeRepo.findById(episodeId).orElseThrow();
        User user = userRepo.findById(userId).orElseThrow();
        Danmaku d = new Danmaku();
        d.setEpisode(ep);
        d.setUser(user);
        d.setContent(content);
        d.setPositionMs(positionMs != null ? positionMs : 0);
        d.setColor(color != null ? color : "#FFFFFF");
        d = danmakuRepo.save(d);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("content", d.getContent());
        m.put("positionMs", d.getPositionMs());
        m.put("color", d.getColor());
        return m;
    }
}
