package com.drama.player.repository;

import com.drama.player.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByDramaIdAndUserId(Long dramaId, Long userId);
    List<Rating> findByDramaId(Long dramaId);
}
