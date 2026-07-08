package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.entity.User;
import com.drama.player.exception.BusinessException;
import com.drama.player.repository.UserRepository;
import com.drama.player.security.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vip")
@RequiredArgsConstructor
public class VipController {
    private final UserRepository userRepo;

    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        Long userId = AuthUtils.requireUserId();
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        boolean active = Boolean.TRUE.equals(user.getIsVip())
                && user.getVipExpireAt() != null
                && user.getVipExpireAt().isAfter(LocalDateTime.now());
        return ApiResponse.ok(Map.of(
                "isVip", active,
                "expireAt", user.getVipExpireAt() != null ? user.getVipExpireAt().toString() : ""
        ));
    }

    @GetMapping("/plans")
    public ApiResponse<List<Map<String, Object>>> plans() {
        return ApiResponse.ok(List.of(
                Map.of("id", "monthly", "name", "月卡", "price", 30, "days", 30, "desc", "30元/月·全站免费看"),
                Map.of("id", "quarterly", "name", "季卡", "price", 78, "days", 90, "desc", "78元/季·省12元"),
                Map.of("id", "yearly", "name", "年卡", "price", 198, "days", 365, "desc", "198元/年·省162元")
        ));
    }

    @PostMapping("/subscribe")
    @Transactional
    public ApiResponse<Map<String, Object>> subscribe(@RequestBody Map<String, String> body) {
        Long userId = AuthUtils.requireUserId();
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        String plan = body.getOrDefault("plan", "monthly");
        int days = switch (plan) {
            case "monthly" -> 30;
            case "quarterly" -> 90;
            case "yearly" -> 365;
            default -> throw new BusinessException(400, "无效套餐");
        };
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime currentExpire = user.getVipExpireAt();
        LocalDateTime base = (currentExpire != null && currentExpire.isAfter(now)) ? currentExpire : now;
        user.setIsVip(true);
        user.setVipExpireAt(base.plusDays(days));
        userRepo.save(user);
        return ApiResponse.ok(Map.of("isVip", true, "expireAt", user.getVipExpireAt().toString()));
    }
}
