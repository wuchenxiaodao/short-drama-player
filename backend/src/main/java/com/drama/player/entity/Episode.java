package com.drama.player.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "episodes")
@Getter
@Setter
public class Episode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drama_id")
    private Drama drama;

    private Integer episodeNumber;
    private String title;
    private String videoUrl;
    private Integer durationSeconds;

    @Column(columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean isFree = true;

    @Column(columnDefinition = "INTEGER DEFAULT 0")
    private Integer coinPrice = 0;
}
