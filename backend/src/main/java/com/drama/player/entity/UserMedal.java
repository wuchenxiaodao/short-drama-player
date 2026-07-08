package com.drama.player.entity;

import com.drama.player.enums.MedalType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_medals")
@Getter
@Setter
public class UserMedal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    private MedalType medalType;

    private String medalName;
    private String description;
    private LocalDateTime earnedAt;
}
