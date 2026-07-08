package com.drama.player.service;

import com.drama.player.entity.Drama;
import com.drama.player.entity.Favorite;
import com.drama.player.entity.User;
import com.drama.player.repository.DramaRepository;
import com.drama.player.repository.FavoriteRepository;
import com.drama.player.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteRepository favRepo;
    private final DramaRepository dramaRepo;
    private final UserRepository userRepo;

    public Map<String, Boolean> toggle(Long dramaId, Long userId) {
        var existing = favRepo.findByUserIdAndDramaId(userId, dramaId);
        if (existing.isPresent()) {
            favRepo.delete(existing.get());
            return Map.of("favorited", false);
        }
        Drama drama = dramaRepo.findById(dramaId).orElseThrow();
        User user = userRepo.findById(userId).orElseThrow();
        Favorite f = new Favorite();
        f.setDrama(drama);
        f.setUser(user);
        favRepo.save(f);
        return Map.of("favorited", true);
    }

    public Map<String, Object> list(Long userId) {
        List<Map<String, Object>> content = favRepo.findByUserIdOrderByCreatedAtDesc(userId).stream().map(f -> {
            Map<String, Object> m = new LinkedHashMap<>();
            Drama d = f.getDrama();
            m.put("id", d.getId());
            m.put("title", d.getTitle());
            m.put("coverUrl", d.getCoverUrl());
            m.put("category", d.getCategory());
            m.put("totalEpisodes", d.getTotalEpisodes());
            m.put("rating", d.getRating());
            return m;
        }).toList();
        return Map.of("content", content, "totalElements", content.size());
    }

    public Map<String, Boolean> check(Long dramaId, Long userId) {
        return Map.of("favorited", favRepo.existsByUserIdAndDramaId(userId, dramaId));
    }
}
