package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import org.springframework.web.bind.annotation.*;

import java.util.Random;

@RestController
@RequestMapping("/api/online")
public class OnlineController {
    private final Random random = new Random();

    @GetMapping("/episode/{episodeId}/count")
    public ApiResponse<?> count(@PathVariable Long episodeId) {
        return ApiResponse.ok(50 + random.nextInt(200));
    }

    @PostMapping("/heartbeat")
    public ApiResponse<?> heartbeat() {
        return ApiResponse.ok(null);
    }
}
