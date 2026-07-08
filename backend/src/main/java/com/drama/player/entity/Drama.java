package com.drama.player.entity;

import com.drama.player.enums.DramaStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "dramas")
@Getter
@Setter
public class Drama {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String coverUrl;
    private String category;
    private Integer totalEpisodes;
    private Double rating;
    private Integer viewCount;

    @Column(columnDefinition = "TINYINT")
    private Boolean isHot;

    @Column(columnDefinition = "TINYINT")
    private Boolean isNew;

    @Enumerated(EnumType.STRING)
    private DramaStatus status;
}
