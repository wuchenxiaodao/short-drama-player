package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.InteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/interaction")
@RequiredArgsConstructor
public class InteractionController {
    private final InteractionService service;

    @GetMapping("/episode/{episodeId}")
    public ApiResponse<?> getByEpisode(@PathVariable Long episodeId) {
        return ApiResponse.ok(service.getByEpisode(episodeId));
    }

    @PostMapping("/answer")
    public ApiResponse<?> answer(@RequestBody Map<String, Object> body) {
        Long interactionId = Long.valueOf(body.get("interactionId").toString());
        String answer = body.get("answer") != null ? body.get("answer").toString() : null;
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        return ApiResponse.ok(service.answer(interactionId, answer, userId));
    }
}
