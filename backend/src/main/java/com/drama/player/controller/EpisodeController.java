package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.EpisodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/episode")
@RequiredArgsConstructor
public class EpisodeController {
    private final EpisodeService service;

    @GetMapping("/{id}/playinfo")
    public ApiResponse<?> playInfo(@PathVariable Long id,
                                   @RequestParam(required = false) Long dramaId,
                                   @RequestParam(required = false, name = "ep") Integer epNumber,
                                   @RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.getPlayInfo(id, dramaId, epNumber, userId));
    }
}
