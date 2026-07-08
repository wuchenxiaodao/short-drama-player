package com.drama.player.controller;

import com.drama.player.dto.ApiResponse;
import com.drama.player.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService service;

    @GetMapping("/drama/{dramaId}")
    public ApiResponse<?> getComments(@PathVariable Long dramaId) {
        return ApiResponse.ok(service.getComments(dramaId));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody Map<String, Object> body) {
        Long dramaId = Long.valueOf(body.get("dramaId").toString());
        Long userId = body.containsKey("userId") ? Long.valueOf(body.get("userId").toString()) : 1L;
        String content = body.get("content").toString();
        Long parentCommentId = body.containsKey("parentCommentId") ? Long.valueOf(body.get("parentCommentId").toString()) : 0L;
        return ApiResponse.ok(service.createComment(dramaId, userId, content, parentCommentId));
    }

    @PostMapping("/{id}/like")
    public ApiResponse<?> like(@PathVariable Long id) {
        service.likeComment(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/replies/{commentId}")
    public ApiResponse<?> replies(@PathVariable Long commentId) {
        return ApiResponse.ok(service.getReplies(commentId));
    }
}
