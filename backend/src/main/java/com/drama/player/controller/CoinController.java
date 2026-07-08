package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.entity.CoinTransaction;
import com.drama.player.entity.User;
import com.drama.player.exception.BusinessException;
import com.drama.player.repository.CoinTransactionRepository;
import com.drama.player.repository.UserRepository;
import com.drama.player.security.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coins")
@RequiredArgsConstructor
public class CoinController {
    private final UserRepository userRepo;
    private final CoinTransactionRepository coinTxRepo;

    @GetMapping("/balance")
    public ApiResponse<Map<String, Object>> balance() {
        Long userId = AuthUtils.requireUserId();
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        boolean vipActive = Boolean.TRUE.equals(user.getIsVip())
                && user.getVipExpireAt() != null
                && user.getVipExpireAt().isAfter(LocalDateTime.now());
        return ApiResponse.ok(Map.of(
                "coins", user.getCoins() != null ? user.getCoins() : 0,
                "points", user.getPoints() != null ? user.getPoints() : 0,
                "isVip", vipActive,
                "vipExpireAt", user.getVipExpireAt() != null ? user.getVipExpireAt().toString() : ""
        ));
    }

    @PostMapping("/purchase")
    @Transactional
    public ApiResponse<Map<String, Object>> purchase(@RequestBody Map<String, String> body) {
        Long userId = AuthUtils.requireUserId();
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        String pkg = body.getOrDefault("packageId", "coins_100");
        int coins;
        switch (pkg) {
            case "coins_50" -> coins = 50;
            case "coins_100" -> coins = 100;
            case "coins_500" -> coins = 500;
            case "coins_1000" -> coins = 1000;
            default -> throw new BusinessException(400, "无效的金币包");
        }
        user.setCoins((user.getCoins() != null ? user.getCoins() : 0) + coins);
        userRepo.save(user);

        CoinTransaction tx = new CoinTransaction();
        tx.setUserId(userId);
        tx.setType("PURCHASE");
        tx.setAmount(coins);
        tx.setDescription("购买" + coins + "金币");
        coinTxRepo.save(tx);

        return ApiResponse.ok(Map.of("coins", user.getCoins(), "added", coins));
    }

    @PostMapping("/daily-reward")
    @Transactional
    public ApiResponse<Map<String, Object>> dailyReward() {
        Long userId = AuthUtils.requireUserId();
        List<CoinTransaction> today = coinTxRepo.findByUserIdAndType(userId, "DAILY");
        boolean already = today.stream().anyMatch(t ->
                t.getCreatedAt() != null
                        && t.getCreatedAt().toLocalDate().equals(LocalDateTime.now().toLocalDate()));
        if (already) throw new BusinessException(400, "今日已签到");

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        int reward = 5;
        user.setCoins((user.getCoins() != null ? user.getCoins() : 0) + reward);
        userRepo.save(user);

        CoinTransaction tx = new CoinTransaction();
        tx.setUserId(userId);
        tx.setType("DAILY");
        tx.setAmount(reward);
        tx.setDescription("每日签到奖励");
        coinTxRepo.save(tx);

        return ApiResponse.ok(Map.of("coins", user.getCoins(), "reward", reward));
    }

    @GetMapping("/transactions")
    public ApiResponse<List<CoinTransaction>> transactions() {
        Long userId = AuthUtils.requireUserId();
        return ApiResponse.ok(coinTxRepo.findByUserIdOrderByCreatedAtDesc(userId));
    }
}
