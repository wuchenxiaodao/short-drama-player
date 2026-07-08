package com.drama.player.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String username;

    private String password;
    private String nickname;
    private String avatar;
    private Integer points = 0;
    private Integer coins = 0;

    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isVip = false;

    private LocalDateTime vipExpireAt;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
