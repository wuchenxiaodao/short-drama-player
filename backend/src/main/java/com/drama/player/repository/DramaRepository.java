package com.drama.player.repository;

import com.drama.player.entity.Drama;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DramaRepository extends JpaRepository<Drama, Long> {
    Page<Drama> findByTitleContaining(String keyword, Pageable pageable);
    Page<Drama> findByCategory(String category, Pageable pageable);
    List<Drama> findTop20ByOrderByViewCountDesc();
    List<Drama> findTop20ByOrderByRatingDescViewCountDesc();
    List<Drama> findByCategoryAndIdNot(String category, Long id, Pageable pageable);
}
