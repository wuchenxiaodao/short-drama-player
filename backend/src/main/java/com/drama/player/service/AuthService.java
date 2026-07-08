package com.drama.player.service;

import com.drama.player.entity.User;
import com.drama.player.repository.UserRepository;
import com.drama.player.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Map<String, Object> login(String username, String password) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }
        return buildLoginResponse(user);
    }

    public Map<String, Object> register(String username, String password, String nickname) {
        if (userRepo.existsByUsername(username)) {
            throw new RuntimeException("Username already exists");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setPoints(100);
        user = userRepo.save(user);
        return buildLoginResponse(user);
    }

    public User getUserInfo(Long userId) {
        return userRepo.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
    }

    private Map<String, Object> buildLoginResponse(User user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", jwtUtil.generateToken(user.getId(), user.getUsername()));
        m.put("userId", user.getId());
        m.put("username", user.getUsername());
        m.put("nickname", user.getNickname());
        m.put("points", user.getPoints());
        m.put("avatar", user.getAvatar());
        return m;
    }
}
