package com.drama.player.repository;

import com.drama.player.entity.CoinTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CoinTransactionRepository extends JpaRepository<CoinTransaction, Long> {
    List<CoinTransaction> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<CoinTransaction> findByUserIdAndType(Long userId, String type);
}
