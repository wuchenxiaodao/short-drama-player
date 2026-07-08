package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.EggService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eggs")
@RequiredArgsConstructor
public class EggController {
    private final EggService service;

    @GetMapping("/catalog")
    public ApiResponse<?> catalog() {
        return ApiResponse.ok(service.catalog());
    }

    @GetMapping("/collection")
    public ApiResponse<?> collection(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.collection(userId));
    }
}
