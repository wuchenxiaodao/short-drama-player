package com.drama.player.repository;

import com.drama.player.entity.EggCollection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EggCollectionRepository extends JpaRepository<EggCollection, Long> {
    List<EggCollection> findByUserId(Long userId);
}
