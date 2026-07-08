package com.drama.player.entity;

import com.drama.player.enums.InteractionType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "interaction_points")
@Getter
@Setter
public class InteractionPoint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "episode_id")
    private Episode episode;

    private Integer timestampMs;

    @Enumerated(EnumType.STRING)
    private InteractionType type;

    @Column(columnDefinition = "TEXT")
    private String questionText;

    @Column(columnDefinition = "TEXT")
    private String optionsJson;

    private String correctAnswer;
    private Integer points = 10;
    private String branchGroupId;
    private Long prerequisiteId = 0L;
}
