package com.drama.player.service;

import com.drama.player.entity.*;
import com.drama.player.enums.InteractionType;
import com.drama.player.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InteractionService {
    private final InteractionPointRepository interactionRepo;
    private final UserRepository userRepo;
    private final PointsHistoryRepository pointsHistoryRepo;
    private final EggCollectionRepository eggRepo;

    public List<Map<String, Object>> getByEpisode(Long episodeId) {
        return interactionRepo.findByEpisodeIdOrderByTimestampMs(episodeId).stream().map(ip -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ip.getId());
            m.put("episode_id", ip.getEpisode().getId());
            m.put("timestamp_ms", ip.getTimestampMs());
            m.put("type", ip.getType().name());
            m.put("question_text", ip.getQuestionText());
            m.put("options_json", ip.getOptionsJson());
            m.put("correct_answer", ip.getCorrectAnswer());
            m.put("points", ip.getPoints());
            return m;
        }).toList();
    }

    public Map<String, Object> answer(Long interactionId, String answer, Long userId) {
        InteractionPoint ip = interactionRepo.findById(interactionId).orElseThrow();
        User user = userRepo.findById(userId).orElseThrow();

        boolean correct = false;
        int pointsEarned = 0;

        if (ip.getType() == InteractionType.QUIZ) {
            correct = answer != null && answer.equals(ip.getCorrectAnswer());
            if (correct) {
                pointsEarned = ip.getPoints();
            }
        } else if (ip.getType() == InteractionType.CHOICE || ip.getType() == InteractionType.VOTE) {
            pointsEarned = 5;
            correct = true;
        } else if (ip.getType() == InteractionType.EGG) {
            pointsEarned = ip.getPoints();
            correct = true;
            EggCollection ec = new EggCollection();
            ec.setUser(user);
            ec.setEggId(ip.getId());
            ec.setDrama(ip.getEpisode().getDrama());
            ec.setEggName(ip.getQuestionText());
            ec.setCollectedAt(LocalDateTime.now());
            eggRepo.save(ec);
        }

        if (pointsEarned > 0) {
            user.setPoints(user.getPoints() + pointsEarned);
            userRepo.save(user);
            PointsHistory ph = new PointsHistory();
            ph.setUser(user);
            ph.setAmount(pointsEarned);
            ph.setReason("interaction_" + ip.getType().name().toLowerCase());
            pointsHistoryRepo.save(ph);
        }

        return Map.of("correct", correct, "pointsEarned", pointsEarned);
    }
}
