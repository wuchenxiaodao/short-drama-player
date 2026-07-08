package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.PointsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointsController {
    private final PointsService service;

    @GetMapping("/balance")
    public ApiResponse<?> balance(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.balance(userId));
    }

    @GetMapping("/history")
    public ApiResponse<?> history(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.history(userId));
    }

    @PostMapping("/checkin")
    public ApiResponse<?> checkin(@RequestBody Map<String, Object> body) {
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        return ApiResponse.ok(service.checkin(userId));
    }
}
