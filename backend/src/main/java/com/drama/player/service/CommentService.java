package com.drama.player.service;

import com.drama.player.entity.Comment;
import com.drama.player.entity.Drama;
import com.drama.player.entity.User;
import com.drama.player.repository.CommentRepository;
import com.drama.player.repository.DramaRepository;
import com.drama.player.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepo;
    private final DramaRepository dramaRepo;
    private final UserRepository userRepo;

    public List<Map<String, Object>> getComments(Long dramaId) {
        List<Comment> comments = commentRepo.findByDramaIdAndParentCommentIdOrderByCreatedAtDesc(
                dramaId, 0L, PageRequest.of(0, 50));
        return comments.stream().map(c -> {
            Map<String, Object> m = toMap(c);
            m.put("replyCount", commentRepo.countByParentCommentId(c.getId()));
            return m;
        }).toList();
    }

    public Map<String, Object> createComment(Long dramaId, Long userId, String content, Long parentCommentId) {
        Drama drama = dramaRepo.findById(dramaId).orElseThrow(() -> new RuntimeException("Drama not found"));
        User user = userRepo.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        Comment c = new Comment();
        c.setDrama(drama);
        c.setUser(user);
        c.setUsername(user.getNickname());
        c.setContent(content);
        c.setParentCommentId(parentCommentId != null ? parentCommentId : 0L);
        c = commentRepo.save(c);
        return toMap(c);
    }

    public void likeComment(Long id) {
        Comment c = commentRepo.findById(id).orElseThrow(() -> new RuntimeException("Comment not found"));
        c.setLikeCount(c.getLikeCount() == null ? 1 : c.getLikeCount() + 1);
        commentRepo.save(c);
    }

    public List<Map<String, Object>> getReplies(Long commentId) {
        return commentRepo.findByDramaIdAndParentCommentIdOrderByCreatedAtDesc(null, commentId, PageRequest.of(0, 50))
                .stream().map(this::toMap).toList();
    }

    private Map<String, Object> toMap(Comment c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("username", c.getUsername());
        m.put("content", c.getContent());
        m.put("likeCount", c.getLikeCount());
        m.put("createdAt", c.getCreatedAt() != null ? c.getCreatedAt().toString() : null);
        m.put("parentCommentId", c.getParentCommentId());
        return m;
    }
}
