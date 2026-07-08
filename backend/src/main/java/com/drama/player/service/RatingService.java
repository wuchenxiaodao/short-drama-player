package com.drama.player.service;

import com.drama.player.entity.Drama;
import com.drama.player.entity.Rating;
import com.drama.player.entity.User;
import com.drama.player.repository.DramaRepository;
import com.drama.player.repository.RatingRepository;
import com.drama.player.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RatingService {
    private final RatingRepository ratingRepo;
    private final DramaRepository dramaRepo;
    private final UserRepository userRepo;

    public void submit(Long dramaId, Long userId, Integer score) {
        Drama drama = dramaRepo.findById(dramaId).orElseThrow();
        User user = userRepo.findById(userId).orElseThrow();
        Rating r = ratingRepo.findByDramaIdAndUserId(dramaId, userId).orElse(new Rating());
        r.setDrama(drama);
        r.setUser(user);
        r.setScore(score);
        ratingRepo.save(r);
    }

    public Map<String, Object> getStats(Long dramaId) {
        List<Rating> ratings = ratingRepo.findByDramaId(dramaId);
        DoubleSummaryStatistics stats = ratings.stream().mapToDouble(Rating::getScore).summaryStatistics();
        return Map.of("averageScore", stats.getCount() > 0 ? Math.round(stats.getAverage() * 10) / 10.0 : 0,
                "totalRatings", stats.getCount());
    }

    public Integer getUserRating(Long dramaId, Long userId) {
        return ratingRepo.findByDramaIdAndUserId(dramaId, userId).map(Rating::getScore).orElse(null);
    }
}
