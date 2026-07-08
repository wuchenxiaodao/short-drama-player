package com.drama.player.config;

import com.drama.player.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/drama/recommend", "/api/drama/hot", "/api/drama/new",
                        "/api/drama/categories", "/api/drama/ranking", "/api/drama/search",
                        "/api/drama/*/detail", "/api/drama/category/**", "/api/drama/*/related",
                        "/api/episode/*/playinfo", "/api/clips/flow", "/api/comment/drama/**",
                        "/api/comment/replies/**", "/api/danmaku/episode/**", "/api/interaction/episode/**",
                        "/api/rating/stats", "/api/rating/user", "/api/eggs/catalog",
                        "/api/online/**",
                        "/api/coins/balance", "/api/coins/daily-reward", "/api/coins/transactions",
                        "/api/unlock/check", "/api/vip/plans").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
