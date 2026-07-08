package com.drama.player.service;

import com.drama.player.repository.EggCollectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EggService {
    private final EggCollectionRepository eggRepo;

    public List<Map<String, Object>> catalog() {
        return List.of(
                Map.of("eggId", 1, "eggName", "古墓密道", "description", "北派寻宝笔记隐藏密道", "dramaId", 1),
                Map.of("eggId", 2, "eggName", "神秘图腾", "description", "北派寻宝笔记神秘图腾", "dramaId", 1),
                Map.of("eggId", 3, "eggName", "时空裂缝", "description", "十八岁太奶奶时空裂缝", "dramaId", 2),
                Map.of("eggId", 4, "eggName", "家族秘宝", "description", "十八岁太奶奶家族秘宝", "dramaId", 2),
                Map.of("eggId", 5, "eggName", "纨绔暗号", "description", "天下第一纨绔暗号", "dramaId", 3),
                Map.of("eggId", 6, "eggName", "荒年奇遇", "description", "荒年全村奇遇", "dramaId", 6)
        );
    }

    public List<Map<String, Object>> collection(Long userId) {
        return eggRepo.findByUserId(userId).stream().map(ec -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ec.getId());
            m.put("eggId", ec.getEggId());
            m.put("dramaId", ec.getDrama().getId());
            m.put("eggName", ec.getEggName());
            m.put("collectedAt", ec.getCollectedAt() != null ? ec.getCollectedAt().toString() : null);
            return m;
        }).toList();
    }
}
