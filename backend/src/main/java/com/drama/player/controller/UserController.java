package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;

    @PostMapping("/update")
    public ApiResponse<?> update(@RequestBody Map<String, Object> body) {
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        String nickname = body.containsKey("nickname") ? body.get("nickname").toString() : null;
        return ApiResponse.ok(service.updateProfile(userId, nickname));
    }

    @GetMapping("/{userId}/medals")
    public ApiResponse<?> medals(@PathVariable Long userId) {
        return ApiResponse.ok(service.getMedals(userId));
    }
}
