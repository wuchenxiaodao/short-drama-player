package com.drama.player.service;

import com.drama.player.entity.User;
import com.drama.player.entity.UserMedal;
import com.drama.player.repository.UserMedalRepository;
import com.drama.player.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepo;
    private final UserMedalRepository medalRepo;

    public User updateProfile(Long userId, String nickname) {
        User user = userRepo.findById(userId).orElseThrow();
        if (nickname != null) user.setNickname(nickname);
        return userRepo.save(user);
    }

    public List<Map<String, Object>> getMedals(Long userId) {
        return medalRepo.findByUserIdOrderByEarnedAtDesc(userId).stream().map(m -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", m.getId());
            map.put("medalType", m.getMedalType().name());
            map.put("medalName", m.getMedalName());
            map.put("description", m.getDescription());
            map.put("earnedAt", m.getEarnedAt() != null ? m.getEarnedAt().toString() : null);
            return map;
        }).toList();
    }
}
