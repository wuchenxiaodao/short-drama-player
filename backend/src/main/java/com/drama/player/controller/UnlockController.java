package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.entity.EpisodeUnlock;
import com.drama.player.security.AuthUtils;
import com.drama.player.service.UnlockService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/unlock")
@RequiredArgsConstructor
public class UnlockController {
    private final UnlockService unlockService;

    @GetMapping("/check")
    public ApiResponse<Map<String, Object>> check(
            @RequestParam Long dramaId,
            @RequestParam Long episodeId) {
        Long userId = AuthUtils.getCurrentUserId();
        boolean unlocked = unlockService.hasAccess(userId, episodeId);
        return ApiResponse.ok(Map.of("unlocked", unlocked, "dramaId", dramaId, "episodeId", episodeId));
    }

    @PostMapping("/episode")
    public ApiResponse<EpisodeUnlock> unlockEpisode(@RequestBody Map<String, Long> body) {
        Long userId = AuthUtils.requireUserId();
        Long episodeId = body.get("episodeId");
        return ApiResponse.ok(unlockService.unlockByCoin(userId, episodeId));
    }

    @PostMapping("/drama")
    public ApiResponse<List<EpisodeUnlock>> unlockDrama(@RequestBody Map<String, Long> body) {
        Long userId = AuthUtils.requireUserId();
        Long dramaId = body.get("dramaId");
        return ApiResponse.ok(unlockService.unlockDramaByCoin(userId, dramaId));
    }

    @PostMapping("/ad")
    public ApiResponse<EpisodeUnlock> unlockByAd(@RequestBody Map<String, Long> body) {
        Long userId = AuthUtils.requireUserId();
        Long episodeId = body.get("episodeId");
        return ApiResponse.ok(unlockService.unlockByAd(userId, episodeId));
    }
}
