package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {
    private final ProgressService service;

    @PostMapping("/report")
    public ApiResponse<?> report(@RequestBody Map<String, Object> body) {
        Long dramaId = Long.valueOf(body.get("dramaId").toString());
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        Integer episodeNumber = Integer.valueOf(body.get("episodeNumber").toString());
        Integer positionMs = body.containsKey("positionMs") ? Integer.valueOf(body.get("positionMs").toString()) : 0;
        service.report(dramaId, userId, episodeNumber, positionMs);
        return ApiResponse.ok(null);
    }

    @GetMapping("/history")
    public ApiResponse<?> history(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.history(userId));
    }

    @GetMapping("/continue")
    public ApiResponse<?> continueWatching(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.continueWatching(userId));
    }
}
