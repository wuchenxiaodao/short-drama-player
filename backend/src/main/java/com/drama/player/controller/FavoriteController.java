package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
public class FavoriteController {
    private final FavoriteService service;

    @PostMapping("/toggle")
    public ApiResponse<?> toggle(@RequestBody Map<String, Object> body) {
        Long dramaId = Long.valueOf(body.get("dramaId").toString());
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        return ApiResponse.ok(service.toggle(dramaId, userId));
    }

    @GetMapping("/list")
    public ApiResponse<?> list(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.list(userId));
    }

    @GetMapping("/check")
    public ApiResponse<?> check(@RequestParam(defaultValue = "1") Long dramaId,
                                @RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.check(dramaId, userId));
    }
}
