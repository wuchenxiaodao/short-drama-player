package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;

    @PostMapping("/login")
    public ApiResponse<?> login(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(service.login(body.get("username"), body.get("password")));
    }

    @PostMapping("/register")
    public ApiResponse<?> register(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(service.register(body.get("username"), body.get("password"), body.get("nickname")));
    }

    @GetMapping("/me")
    public ApiResponse<?> me(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(service.getUserInfo(userId));
    }
}
