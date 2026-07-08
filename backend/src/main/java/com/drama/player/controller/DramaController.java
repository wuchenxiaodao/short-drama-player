package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.DramaService;
import com.drama.player.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/drama")
@RequiredArgsConstructor
public class DramaController {
    private final DramaService service;
    private final ProgressService progressService;

    @GetMapping("/recommend")
    public ApiResponse<?> recommend(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.toPageResponse(service.recommend(page, size)));
    }

    @GetMapping("/hot")
    public ApiResponse<?> hot(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.toPageResponse(service.recommend(page, size)));
    }

    @GetMapping("/new")
    public ApiResponse<?> newest(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.toPageResponse(service.recommend(page, size)));
    }

    @GetMapping("/{id}/detail")
    public ApiResponse<?> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detailWithEpisodes(id));
    }

    @GetMapping("/search")
    public ApiResponse<?> search(@RequestParam(defaultValue = "") String keyword) {
        return ApiResponse.ok(service.toPageResponse(service.search(keyword, 20)));
    }

    @GetMapping("/categories")
    public ApiResponse<?> categories() {
        return ApiResponse.ok(service.categories());
    }

    @GetMapping("/category/{category}")
    public ApiResponse<?> byCategory(@PathVariable String category, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.toPageResponse(service.byCategory(category, size)));
    }

    @GetMapping("/ranking")
    public ApiResponse<?> ranking(@RequestParam(defaultValue = "hot") String type) {
        return ApiResponse.ok(service.ranking(type));
    }

    @GetMapping("/{id}/related")
    public ApiResponse<?> related(@PathVariable Long id) {
        return ApiResponse.ok(service.related(id));
    }

    @GetMapping("/continue")
    public ApiResponse<?> continueWatching(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok(progressService.continueWatching(userId));
    }
}
