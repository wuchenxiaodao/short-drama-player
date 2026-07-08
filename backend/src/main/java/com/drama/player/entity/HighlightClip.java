package com.drama.player.entity;

import com.drama.player.enums.ClipTag;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "highlight_clips")
@Getter
@Setter
public class HighlightClip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drama_id")
    private Drama drama;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "episode_id")
    private Episode episode;

    private String title;
    private Integer startTime;
    private Integer endTime;

    @Enumerated(EnumType.STRING)
    private ClipTag tag;

    private Integer heatScore;
    private Integer playCount;
    private Integer clickCount = 0;
    private String clipUrl;
    private String coverUrl;
    private String dramaTitle;
    private String dramaCoverUrl;
    private Integer dramaEpisodeCount;
}
