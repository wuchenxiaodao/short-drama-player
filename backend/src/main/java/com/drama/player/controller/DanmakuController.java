package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.DanmakuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/danmaku")
@RequiredArgsConstructor
public class DanmakuController {
    private final DanmakuService service;

    @GetMapping("/episode/{episodeId}")
    public ApiResponse<?> getByEpisode(@PathVariable Long episodeId) {
        return ApiResponse.ok(service.getByEpisode(episodeId));
    }

    @PostMapping("/send")
    public ApiResponse<?> send(@RequestBody Map<String, Object> body) {
        Long episodeId = Long.valueOf(body.get("episodeId").toString());
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        String content = body.get("content").toString();
        Integer positionMs = body.containsKey("positionMs") ? Integer.valueOf(body.get("positionMs").toString()) : 0;
        String color = body.containsKey("color") ? body.get("color").toString() : "#FFFFFF";
        return ApiResponse.ok(service.send(episodeId, userId, content, positionMs, color));
    }
}
