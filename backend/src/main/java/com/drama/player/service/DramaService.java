package com.drama.player.service;

import com.drama.player.entity.Drama;
import com.drama.player.entity.Episode;
import com.drama.player.repository.DramaRepository;
import com.drama.player.repository.EpisodeRepository;
import com.drama.player.security.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DramaService {
    private final DramaRepository repo;
    private final EpisodeRepository episodeRepo;
    private final UnlockService unlockService;

    public Page<Drama> recommend(int page, int size) {
        return repo.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "viewCount")));
    }

    public Drama detail(Long id) {
        Drama d = repo.findById(id).orElseThrow(() -> new RuntimeException("Drama not found"));
        d.setViewCount(d.getViewCount() == null ? 1 : d.getViewCount() + 1);
        return repo.save(d);
    }

    public Map<String, Object> detailWithEpisodes(Long id) {
        Drama d = detail(id);
        Long userId = AuthUtils.getCurrentUserId();
        List<Episode> episodes = episodeRepo.findByDramaIdOrderByEpisodeNumber(id);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", d.getId());
        result.put("title", d.getTitle());
        result.put("description", d.getDescription());
        result.put("coverUrl", d.getCoverUrl());
        result.put("category", d.getCategory());
        result.put("totalEpisodes", d.getTotalEpisodes());
        result.put("rating", d.getRating());
        result.put("viewCount", d.getViewCount());
        result.put("isHot", d.getIsHot());
        result.put("isNew", d.getIsNew());
        result.put("status", d.getStatus());

        result.put("episodes", episodes.stream().map(ep -> {
            Map<String, Object> em = new LinkedHashMap<>();
            em.put("id", ep.getId());
            em.put("episodeNumber", ep.getEpisodeNumber());
            em.put("title", ep.getTitle());
            em.put("durationSeconds", ep.getDurationSeconds());
            em.put("isFree", Boolean.TRUE.equals(ep.getIsFree()));
            em.put("coinPrice", ep.getCoinPrice() != null ? ep.getCoinPrice() : 0);
            em.put("unlocked", userId != null
                    ? unlockService.hasAccess(userId, ep.getId())
                    : Boolean.TRUE.equals(ep.getIsFree()));
            return em;
        }).toList());

        return result;
    }

    public Page<Drama> search(String keyword, int size) {
        return repo.findByTitleContaining(keyword, PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "viewCount")));
    }

    public List<String> categories() {
        return List.of("全部", "悬疑", "古装", "都市", "甜宠");
    }

    public Page<Drama> byCategory(String category, int size) {
        if ("全部".equals(category)) return repo.findAll(PageRequest.of(0, size));
        return repo.findByCategory(category, PageRequest.of(0, size));
    }

    public List<Drama> ranking(String type) {
        return "rating".equals(type) ? repo.findTop20ByOrderByRatingDescViewCountDesc() : repo.findTop20ByOrderByViewCountDesc();
    }

    public List<Drama> related(Long id) {
        Drama d = repo.findById(id).orElseThrow();
        return repo.findByCategoryAndIdNot(d.getCategory(), id, PageRequest.of(0, 4));
    }

    public Map<String, Object> toPageResponse(Page<Drama> page) {
        return Map.of("content", page.getContent(), "totalElements", page.getTotalElements(),
                "totalPages", page.getTotalPages(), "number", page.getNumber(), "size", page.getSize());
    }
}
