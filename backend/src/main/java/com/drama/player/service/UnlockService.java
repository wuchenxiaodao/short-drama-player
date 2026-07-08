package com.drama.player.service;

import com.drama.player.entity.*;
import com.drama.player.exception.BusinessException;
import com.drama.player.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UnlockService {
    private final EpisodeUnlockRepository unlockRepo;
    private final EpisodeRepository episodeRepo;
    private final UserRepository userRepo;
    private final CoinTransactionRepository coinTxRepo;

    public boolean hasAccess(Long userId, Long episodeId) {
        if (userId == null) return false;
        Episode ep = episodeRepo.findById(episodeId)
                .orElseThrow(() -> new BusinessException(404, "剧集不存在"));
        if (Boolean.TRUE.equals(ep.getIsFree())) return true;
        if (unlockRepo.findByUserIdAndEpisodeId(userId, episodeId).isPresent()) return true;
        return userRepo.findById(userId)
                .map(u -> Boolean.TRUE.equals(u.getIsVip())
                        && u.getVipExpireAt() != null
                        && u.getVipExpireAt().isAfter(LocalDateTime.now()))
                .orElse(false);
    }

    @Transactional
    public EpisodeUnlock unlockByCoin(Long userId, Long episodeId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        Episode ep = episodeRepo.findById(episodeId)
                .orElseThrow(() -> new BusinessException(404, "剧集不存在"));
        if (Boolean.TRUE.equals(ep.getIsFree()))
            throw new BusinessException(400, "免费集无需解锁");
        if (unlockRepo.findByUserIdAndEpisodeId(userId, episodeId).isPresent())
            throw new BusinessException(400, "已解锁");
        int price = ep.getCoinPrice() != null ? ep.getCoinPrice() : 10;
        if (user.getCoins() == null || user.getCoins() < price)
            throw new BusinessException(400, "金币不足，需要" + price + "币");
        user.setCoins(user.getCoins() - price);
        userRepo.save(user);

        CoinTransaction tx = new CoinTransaction();
        tx.setUserId(userId);
        tx.setType("UNLOCK");
        tx.setAmount(-price);
        tx.setDramaId(ep.getDrama().getId());
        tx.setEpisodeId(episodeId);
        tx.setDescription("解锁" + ep.getDrama().getTitle() + " 第" + ep.getEpisodeNumber() + "集");
        coinTxRepo.save(tx);

        EpisodeUnlock unlock = new EpisodeUnlock();
        unlock.setUserId(userId);
        unlock.setEpisodeId(episodeId);
        unlock.setUnlockType("COIN");
        unlock.setCoinsPaid(price);
        return unlockRepo.save(unlock);
    }

    @Transactional
    public List<EpisodeUnlock> unlockDramaByCoin(Long userId, Long dramaId) {
        List<Episode> episodes = episodeRepo.findByDramaIdOrderByEpisodeNumber(dramaId);
        List<Long> epIds = episodes.stream().map(Episode::getId).toList();
        List<EpisodeUnlock> existing = unlockRepo.findByUserIdAndEpisodeIdIn(userId, epIds);
        var unlockedIds = existing.stream().map(EpisodeUnlock::getEpisodeId).collect(java.util.stream.Collectors.toSet());

        List<Episode> locked = episodes.stream()
                .filter(ep -> !Boolean.TRUE.equals(ep.getIsFree()))
                .filter(ep -> !unlockedIds.contains(ep.getId()))
                .toList();
        if (locked.isEmpty())
            throw new BusinessException(400, "全部已解锁");

        int totalCost = locked.stream()
                .mapToInt(ep -> ep.getCoinPrice() != null ? ep.getCoinPrice() : 10)
                .sum();
        int discounted = (int) (totalCost * 0.8);

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        if (user.getCoins() == null || user.getCoins() < discounted)
            throw new BusinessException(400, "金币不足，需要" + discounted + "币(8折)");
        user.setCoins(user.getCoins() - discounted);
        userRepo.save(user);

        CoinTransaction tx = new CoinTransaction();
        tx.setUserId(userId);
        tx.setType("UNLOCK");
        tx.setAmount(-discounted);
        tx.setDramaId(dramaId);
        tx.setDescription("全剧解锁(8折)");
        coinTxRepo.save(tx);

        List<EpisodeUnlock> unlocks = new ArrayList<>();
        for (Episode ep : locked) {
            EpisodeUnlock unlock = new EpisodeUnlock();
            unlock.setUserId(userId);
            unlock.setEpisodeId(ep.getId());
            unlock.setUnlockType("COIN");
            unlock.setCoinsPaid(ep.getCoinPrice());
            unlocks.add(unlockRepo.save(unlock));
        }
        return unlocks;
    }

    @Transactional
    public EpisodeUnlock unlockByAd(Long userId, Long episodeId) {
        Episode ep = episodeRepo.findById(episodeId)
                .orElseThrow(() -> new BusinessException(404, "剧集不存在"));
        if (Boolean.TRUE.equals(ep.getIsFree()))
            throw new BusinessException(400, "免费集无需解锁");
        if (unlockRepo.findByUserIdAndEpisodeId(userId, episodeId).isPresent())
            throw new BusinessException(400, "已解锁");

        EpisodeUnlock unlock = new EpisodeUnlock();
        unlock.setUserId(userId);
        unlock.setEpisodeId(episodeId);
        unlock.setUnlockType("AD");
        unlock.setCoinsPaid(0);
        return unlockRepo.save(unlock);
    }
}
