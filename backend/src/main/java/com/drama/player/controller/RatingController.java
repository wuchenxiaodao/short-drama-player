package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rating")
@RequiredArgsConstructor
public class RatingController {
    private final RatingService service;

    @PostMapping("/submit")
    public ApiResponse<?> submit(@RequestBody Map<String, Object> body) {
        Long dramaId = Long.valueOf(body.get("dramaId").toString());
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        Integer score = Integer.valueOf(body.get("score").toString());
        service.submit(dramaId, userId, score);
        return ApiResponse.ok(null);
    }

    @GetMapping("/stats")
    public ApiResponse<?> stats(@RequestParam(defaultValue = "1") Long dramaId) {
        return ApiResponse.ok(service.getStats(dramaId));
    }

    @GetMapping("/user")
    public ApiResponse<?> userRating(@RequestParam(defaultValue = "1") Long dramaId,
                                     @RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.getUserRating(dramaId, userId));
    }
}
