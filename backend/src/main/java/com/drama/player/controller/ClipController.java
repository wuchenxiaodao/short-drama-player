package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.ClipService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clips")
@RequiredArgsConstructor
public class ClipController {
    private final ClipService service;

    @GetMapping("/flow")
    public ApiResponse<?> flow(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               @RequestParam(defaultValue = "") String tag) {
        return ApiResponse.ok(service.flow(page, size, tag));
    }

    @PostMapping("/{id}/play")
    public ApiResponse<?> play(@PathVariable Long id) {
        service.recordPlay(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/click")
    public ApiResponse<?> click(@PathVariable Long id) {
        service.recordClick(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/like")
    public ApiResponse<?> like(@PathVariable Long id) {
        service.recordLike(id);
        return ApiResponse.ok(null);
    }
}
