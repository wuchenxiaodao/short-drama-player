package com.drama.player.repository;

import com.drama.player.entity.UserMedal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserMedalRepository extends JpaRepository<UserMedal, Long> {
    List<UserMedal> findByUserIdOrderByEarnedAtDesc(Long userId);
}
