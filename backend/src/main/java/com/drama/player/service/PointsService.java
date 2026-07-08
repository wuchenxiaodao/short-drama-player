package com.drama.player.service;

import com.drama.player.entity.PointsHistory;
import com.drama.player.entity.User;
import com.drama.player.repository.PointsHistoryRepository;
import com.drama.player.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PointsService {
    private final PointsHistoryRepository pointsRepo;
    private final UserRepository userRepo;

    public Map<String, Object> balance(Long userId) {
        User user = userRepo.findById(userId).orElseThrow();
        return Map.of("balance", user.getPoints());
    }

    public List<Map<String, Object>> history(Long userId) {
        return pointsRepo.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 50)).stream().map(ph -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ph.getId());
            m.put("amount", ph.getAmount());
            m.put("reason", ph.getReason());
            m.put("createdAt", ph.getCreatedAt() != null ? ph.getCreatedAt().toString() : null);
            return m;
        }).toList();
    }

    public Map<String, Object> checkin(Long userId) {
        User user = userRepo.findById(userId).orElseThrow();
        user.setPoints(user.getPoints() + 10);
        userRepo.save(user);
        PointsHistory ph = new PointsHistory();
        ph.setUser(user);
        ph.setAmount(10);
        ph.setReason("checkin");
        pointsRepo.save(ph);
        return Map.of("pointsEarned", 10, "message", "签到成功");
    }
}
