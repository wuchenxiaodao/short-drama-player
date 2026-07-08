package com.drama.player.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "episode_unlocks")
@Getter
@Setter
public class EpisodeUnlock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long episodeId;
    private String unlockType;
    private Integer coinsPaid;

    @CreationTimestamp
    private LocalDateTime unlockedAt;
}
