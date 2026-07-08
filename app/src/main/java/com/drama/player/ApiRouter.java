package com.drama.player;

import android.content.ContentValues;
import android.content.Context;
import com.google.gson.Gson;
import java.util.*;

public class ApiRouter {
    private final DatabaseHelper db;
    private final Gson gson = new Gson();

    public ApiRouter(Context ctx) { this.db = DatabaseHelper.getInstance(ctx); }

    public String handle(String method, String path, String body, Map<String, String> params) {
        try {
            android.util.Log.d("ApiRouter", "handle: " + method + " " + path);

            // 短剧列表
            if (path.equals("/api/drama/recommend") || path.equals("/api/drama/hot") || path.equals("/api/drama/new")) {
                return dramaList(params);
            }
            // 短剧详情
            if (path.matches("/api/drama/\\d+/detail")) {
                return dramaDetail(path);
            }
            // 剧集列表
            if (path.matches("/api/drama/\\d+/episodes")) {
                return dramaEpisodes(path);
            }
            // 搜索
            if (path.equals("/api/drama/search")) {
                return dramaSearch(params);
            }
            // 分类列表
            if (path.equals("/api/drama/categories")) {
                return categories();
            }
            // 按分类查询
            if (path.matches("/api/drama/category/.+")) {
                return dramaByCategory(path, params);
            }
            // 排行榜
            if (path.equals("/api/drama/ranking")) {
                return ranking(params);
            }
            // 剧集播放信息
            if (path.matches("/api/episode/\\d+/playinfo")) {
                return episodePlayInfo(path, params);
            }
            // 登录
            if (path.equals("/api/auth/login")) {
                return login(body);
            }
            // 注册
            if (path.equals("/api/auth/register")) {
                return register(body);
            }
            // 获取当前用户
            if (path.equals("/api/auth/me")) {
                return authMe(params);
            }
            // 评论列表
            if (path.matches("/api/comment/drama/\\d+")) {
                return comments(path);
            }
            // 发表评论
            if (path.equals("/api/comment") && method.equals("POST")) {
                return createComment(body);
            }
            // 点赞评论
            if (path.matches("/api/comment/\\d+/like")) {
                return likeComment(path);
            }
            // 评论回复列表
            if (path.matches("/api/comment/replies/\\d+")) {
                return commentReplies(path);
            }
            // 提交评分
            if (path.equals("/api/rating/submit") && method.equals("POST")) {
                return submitRating(body);
            }
            // 评分统计
            if (path.equals("/api/rating/stats")) {
                return ratingStats(params);
            }
            // 用户评分
            if (path.equals("/api/rating/user")) {
                return userRating(params);
            }
            // 收藏切换
            if (path.equals("/api/favorite/toggle") && method.equals("POST")) {
                return toggleFavorite(body);
            }
            // 收藏列表
            if (path.equals("/api/favorite/list")) {
                return favoriteList(params);
            }
            // 检查收藏
            if (path.equals("/api/favorite/check")) {
                return favoriteCheck(params);
            }
            // 弹幕列表
            if (path.matches("/api/danmaku/episode/\\d+")) {
                return danmakuList(path);
            }
            // 发送弹幕
            if (path.equals("/api/danmaku/send") && method.equals("POST")) {
                return sendDanmaku(body);
            }
            // 短视频流
            if (path.equals("/api/clips/flow")) {
                return clipFlow(params);
            }
            // 片段播放记录
            if (path.matches("/api/clips/\\d+/play") && method.equals("POST")) {
                return clipPlay(path);
            }
            // 片段点击记录
            if (path.matches("/api/clips/\\d+/click") && method.equals("POST")) {
                return clipClick(path);
            }
            // 片段点赞
            if (path.matches("/api/clips/\\d+/like") && method.equals("POST")) {
                return clipLike(path);
            }
            // 互动点
            if (path.matches("/api/interaction/episode/\\d+")) {
                return interactionPoints(path);
            }
            // 提交互动答案
            if (path.equals("/api/interaction/answer") && method.equals("POST")) {
                return interactionAnswer(body);
            }
            // 观看进度上报
            if (path.equals("/api/progress/report") && method.equals("POST")) {
                return reportProgress(body);
            }
            // 观看历史
            if (path.equals("/api/progress/history")) {
                return watchHistory(params);
            }
            // 继续观看
            if (path.equals("/api/drama/continue")) {
                return continueWatching(params);
            }
            // 彩蛋目录
            if (path.equals("/api/eggs/catalog")) {
                return eggCatalog();
            }
            // 已收集彩蛋
            if (path.equals("/api/eggs/collection")) {
                return eggCollection(params);
            }
            // 积分余额
            if (path.equals("/api/points/balance")) {
                return pointsBalance(params);
            }
            // 积分历史
            if (path.equals("/api/points/history")) {
                return pointsHistory(params);
            }
            // 用户勋章
            if (path.matches("/api/user/\\d+/medals")) {
                return userMedals(path);
            }
            // 在线人数
            if (path.matches("/api/online/episode/\\d+/count")) {
                return "{\"code\":200,\"data\":" + (50 + (int)(Math.random() * 200)) + "}";
            }
            // 心跳
            if (path.equals("/api/online/heartbeat")) {
                return wrap(null);
            }
            // 签到
            if (path.equals("/api/points/checkin") && method.equals("POST")) {
                return checkin(body);
            }
            // 更新用户资料
            if (path.equals("/api/user/update") && method.equals("POST")) {
                return updateUser(body);
            }
            // 相关推荐
            if (path.matches("/api/drama/\\d+/related")) {
                return relatedDramas(path);
            }
            // 短剧最新
            if (path.equals("/api/drama/new")) {
                return dramaList(params);
            }

            return "{\"code\":200,\"message\":\"ok\",\"data\":{}}";
        } catch (Exception e) {
            return "{\"code\":500,\"message\":\"" + e.getMessage().replace("\"", "'") + "\"}";
        }
    }

    private String dramaList(Map<String, String> params) {
        try {
            int size = Integer.parseInt(params.getOrDefault("size", "10"));
            List<Map<String, Object>> dramas = db.query("dramas", null, null, null, "view_count DESC", size);
            return wrap(dramas);
        } catch (Exception e) {
            return wrap(null, e.getMessage());
        }
    }

    private String dramaDetail(String path) {
        long id = Long.parseLong(path.replaceAll(".*/api/drama/(\\d+)/detail", "$1"));
        Map<String, Object> drama = db.queryOne("dramas", null, "id=?", new String[]{String.valueOf(id)});
        if (drama == null) return wrap(null, "短剧不存在");
        return wrap(drama);
    }

    private String dramaEpisodes(String path) {
        long dramaId = Long.parseLong(path.replaceAll(".*/api/drama/(\\d+)/episodes", "$1"));
        List<Map<String, Object>> episodes = db.query("episodes", null, "drama_id=?", new String[]{String.valueOf(dramaId)}, "episode_number ASC", 0);
        return wrap(episodes);
    }

    private String dramaSearch(Map<String, String> params) {
        String keyword = params.getOrDefault("keyword", "");
        List<Map<String, Object>> dramas = db.query("dramas", null, "title LIKE ?", new String[]{"%" + keyword + "%"}, "view_count DESC", 20);
        Map<String, Object> result = new HashMap<>();
        result.put("content", dramas);
        result.put("totalElements", dramas.size());
        return wrap(result);
    }

    private String categories() {
        return wrap(Arrays.asList("全部", "悬疑", "古装", "都市", "甜宠"));
    }

    private String dramaByCategory(String path, Map<String, String> params) {
        String category = path.replace("/api/drama/category/", "");
        int size = Integer.parseInt(params.getOrDefault("size", "20"));
        List<Map<String, Object>> dramas;
        if (category.equals("全部")) {
            dramas = db.query("dramas", null, null, null, "view_count DESC", size);
        } else {
            dramas = db.query("dramas", null, "category=?", new String[]{category}, "view_count DESC", size);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("content", dramas);
        result.put("totalElements", dramas.size());
        return wrap(result);
    }

    private String ranking(Map<String, String> params) {
        String type = params.getOrDefault("type", "hot");
        List<Map<String, Object>> dramas;
        if (type.equals("rating")) {
            dramas = db.query("dramas", null, null, null, "rating DESC, view_count DESC", 20);
        } else {
            dramas = db.query("dramas", null, null, null, "view_count DESC", 20);
        }
        return wrap(dramas);
    }

    private String episodePlayInfo(String path, Map<String, String> params) {
        // 优先按 dramaId + episodeNumber 查找，再按 id 查找
        String dramaIdParam = params.getOrDefault("dramaId", "");
        String epNumParam = params.getOrDefault("ep", "");
        Map<String, Object> ep = null;
        if (!dramaIdParam.isEmpty() && !epNumParam.isEmpty()) {
            ep = db.queryOne("episodes", null, "drama_id=? AND episode_number=?", new String[]{dramaIdParam, epNumParam});
        }
        if (ep == null) {
            long id = Long.parseLong(path.replaceAll(".*/api/episode/(\\d+)/playinfo", "$1"));
            ep = db.queryOne("episodes", null, "id=?", new String[]{String.valueOf(id)});
        }
        if (ep == null) return wrap(null, "剧集不存在");

        Map<String, Object> data = new HashMap<>();
        data.put("episodeId", ep.get("id"));
        data.put("dramaId", ep.get("drama_id"));
        data.put("episodeNumber", ep.get("episode_number"));
        data.put("title", ep.get("title"));
        data.put("videoUrl", ep.get("video_url"));
        data.put("durationSeconds", ep.get("duration_seconds"));

        // HLS 支持：检查 streams 字段或根据 videoUrl 推导 HLS 路径
        String hlsUrl = "";
        String videoType = "mp4";
        String streamsJson = ep.get("streams") != null ? ep.get("streams").toString() : null;
        if (streamsJson != null && streamsJson.contains("m3u8")) {
            try {
                List<Map> streams = gson.fromJson(streamsJson, List.class);
                for (Map s : streams) {
                    if ("hls".equals(s.get("type"))) {
                        hlsUrl = (String) s.get("url");
                        videoType = "hls";
                        break;
                    }
                }
            } catch (Exception ignored) {}
        }
        if (hlsUrl.isEmpty() && ep.get("video_url") != null) {
            String videoUrl = ep.get("video_url").toString();
            if (videoUrl.endsWith(".mp4")) {
                String hlsPath = videoUrl.replace("/videos/", "/hls/").replace(".mp4", "/master.m3u8");
                hlsUrl = hlsPath;
            }
        }
        data.put("hlsUrl", hlsUrl);
        data.put("videoType", videoType);

        // 获取观看进度
        long userId = 1;
        long dramaId = ((Number)ep.get("drama_id")).longValue();
        Map<String, Object> history = db.queryOne("watch_history", null, "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
        data.put("lastPositionMs", history != null ? history.get("position_ms") : 0);

        // 获取互动点
        long epId = ((Number)ep.get("id")).longValue();
        List<Map<String, Object>> interactions = db.query("interaction_points", null, "episode_id=?", new String[]{String.valueOf(epId)}, "timestamp_ms ASC", 0);
        data.put("interactions", interactions);

        return wrap(data);
    }

    private String login(String body) {
        Map<String, String> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        String username = req.get("username");
        String password = req.get("password");
        Map<String, Object> user = db.queryOne("users", null, "username=? AND password=?", new String[]{username, password});
        if (user == null) return wrap(null, "用户名或密码错误");
        Map<String, Object> data = new HashMap<>();
        data.put("token", "demo_token_" + user.get("id"));
        data.put("userId", user.get("id"));
        data.put("username", user.get("username"));
        data.put("nickname", user.get("nickname"));
        data.put("points", user.get("points"));
        data.put("avatar", user.get("avatar"));
        return wrap(data);
    }

    private String register(String body) {
        Map<String, String> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        ContentValues v = new ContentValues();
        v.put("username", req.get("username"));
        v.put("password", req.get("password"));
        v.put("nickname", req.getOrDefault("nickname", req.get("username")));
        v.put("avatar", "");
        v.put("points", 100);
        v.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        long id = db.insert("users", v);
        if (id < 0) return wrap(null, "用户名已存在");
        Map<String, Object> data = new HashMap<>();
        data.put("token", "demo_token_" + id);
        data.put("userId", id);
        data.put("username", req.get("username"));
        data.put("nickname", req.getOrDefault("nickname", req.get("username")));
        data.put("points", 100);
        return wrap(data);
    }

    private String authMe(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        Map<String, Object> user = db.queryOne("users", null, "id=?", new String[]{userId});
        if (user == null) return wrap(null, "用户不存在");
        return wrap(user);
    }

    private String comments(String path) {
        long dramaId = Long.parseLong(path.replaceAll(".*/api/comment/drama/(\\d+)", "$1"));
        List<Map<String, Object>> list = db.query("comments", null, "drama_id=? AND (parent_comment_id=0 OR parent_comment_id IS NULL)", new String[]{String.valueOf(dramaId)}, "created_at DESC", 50);
        // Add reply count for each comment
        for (Map<String, Object> comment : list) {
            long commentId = ((Number)comment.get("id")).longValue();
            Map<String, Object> countResult = db.queryOne("comments", new String[]{"COUNT(*) as count"}, "parent_comment_id=?", new String[]{String.valueOf(commentId)});
            long replyCount = countResult != null ? ((Number)countResult.get("count")).longValue() : 0;
            comment.put("replyCount", replyCount);
        }
        return wrap(list);
    }

    private String createComment(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        if (req.get("dramaId") == null) return wrap(null, "dramaId不能为空");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        Map<String, Object> user = db.queryOne("users", new String[]{"nickname"}, "id=?", new String[]{String.valueOf(userId)});
        String username = user != null ? (String)user.get("nickname") : "用户" + userId;

        ContentValues v = new ContentValues();
        v.put("drama_id", ((Number)req.get("dramaId")).longValue());
        v.put("user_id", userId);
        v.put("username", username);
        v.put("content", req.get("content") != null ? req.get("content").toString() : "");
        v.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        v.put("like_count", 0);
        v.put("parent_comment_id", req.get("parentCommentId") != null ? ((Number)req.get("parentCommentId")).longValue() : 0);
        long id = db.insert("comments", v);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("username", username);
        data.put("content", req.get("content"));
        data.put("likeCount", 0);
        data.put("createdAt", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        return wrap(data);
    }

    private String likeComment(String path) {
        long id = Long.parseLong(path.replaceAll(".*/api/comment/(\\d+)/like", "$1"));
        // Increment like_count
        db.getWritableDatabase().execSQL("UPDATE comments SET like_count = like_count + 1 WHERE id=?", new Object[]{id});
        return wrap(null);
    }

    private String commentReplies(String path) {
        long parentCommentId = Long.parseLong(path.replaceAll(".*/api/comment/replies/(\\d+)", "$1"));
        List<Map<String, Object>> list = db.query("comments", null, "parent_comment_id=?", new String[]{String.valueOf(parentCommentId)}, "created_at ASC", 50);
        return wrap(list);
    }

    private String submitRating(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        if (req.get("dramaId") == null || req.get("score") == null) return wrap(null, "参数不完整");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        long dramaId = ((Number)req.get("dramaId")).longValue();
        int score = ((Number)req.get("score")).intValue();

        // Check existing rating
        Map<String, Object> existing = db.queryOne("ratings", null, "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
        if (existing != null) {
            ContentValues v = new ContentValues();
            v.put("score", score);
            db.update("ratings", v, "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
        } else {
            ContentValues v = new ContentValues();
            v.put("drama_id", dramaId);
            v.put("user_id", userId);
            v.put("score", score);
            v.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
            db.insert("ratings", v);
        }
        return wrap(null);
    }

    private String ratingStats(Map<String, String> params) {
        String dramaId = params.getOrDefault("dramaId", "1");
        List<Map<String, Object>> ratings = db.rawQuery("SELECT AVG(score) as avg, COUNT(*) as cnt FROM ratings WHERE drama_id=?", new String[]{dramaId});
        Map<String, Object> data = new HashMap<>();
        if (ratings != null && !ratings.isEmpty()) {
            Map<String, Object> r = ratings.get(0);
            data.put("averageScore", r.get("avg") != null ? r.get("avg") : 4.5);
            data.put("totalRatings", r.get("cnt") != null ? ((Number)r.get("cnt")).intValue() : 0);
        } else {
            data.put("averageScore", 4.5);
            data.put("totalRatings", 0);
        }
        return wrap(data);
    }

    private String userRating(Map<String, String> params) {
        String dramaId = params.getOrDefault("dramaId", "1");
        String userId = params.getOrDefault("userId", "1");
        Map<String, Object> rating = db.queryOne("ratings", null, "user_id=? AND drama_id=?", new String[]{userId, dramaId});
        if (rating == null) return wrap(null);
        return wrap(rating.get("score"));
    }

    private String toggleFavorite(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        if (req.get("dramaId") == null) return wrap(null, "dramaId不能为空");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        long dramaId = ((Number)req.get("dramaId")).longValue();
        Map<String, Object> existing = db.queryOne("favorites", null, "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
        Map<String, Object> data = new HashMap<>();
        if (existing != null) {
            db.delete("favorites", "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
            data.put("favorited", false);
        } else {
            ContentValues v = new ContentValues();
            v.put("user_id", userId);
            v.put("drama_id", dramaId);
            v.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
            db.insert("favorites", v);
            data.put("favorited", true);
        }
        return wrap(data);
    }

    private String favoriteList(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        List<Map<String, Object>> list = db.rawQuery(
            "SELECT d.* FROM favorites f JOIN dramas d ON f.drama_id=d.id WHERE f.user_id=? ORDER BY f.created_at DESC",
            new String[]{userId}
        );
        Map<String, Object> result = new HashMap<>();
        result.put("content", list);
        result.put("totalElements", list.size());
        return wrap(result);
    }

    private String favoriteCheck(Map<String, String> params) {
        String dramaId = params.getOrDefault("dramaId", "1");
        String userId = params.getOrDefault("userId", "1");
        Map<String, Object> existing = db.queryOne("favorites", null, "user_id=? AND drama_id=?", new String[]{userId, dramaId});
        Map<String, Object> data = new HashMap<>();
        data.put("favorited", existing != null);
        return wrap(data);
    }

    private String danmakuList(String path) {
        long episodeId = Long.parseLong(path.replaceAll(".*/api/danmaku/episode/(\\d+)", "$1"));
        List<Map<String, Object>> list = db.query("danmaku", null, "episode_id=?", new String[]{String.valueOf(episodeId)}, "position_ms ASC", 0);
        return wrap(list);
    }

    private String sendDanmaku(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        if (req.get("episodeId") == null || req.get("content") == null) return wrap(null, "参数不完整");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        ContentValues v = new ContentValues();
        v.put("episode_id", ((Number)req.get("episodeId")).longValue());
        v.put("user_id", userId);
        v.put("content", req.get("content").toString());
        v.put("position_ms", req.get("positionMs") != null ? ((Number)req.get("positionMs")).longValue() : 0);
        v.put("color", req.getOrDefault("color", "#FFFFFF").toString());
        v.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        long id = db.insert("danmaku", v);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("content", req.get("content"));
        data.put("positionMs", req.get("positionMs"));
        data.put("color", req.getOrDefault("color", "#FFFFFF"));
        return wrap(data);
    }

    private String clipFlow(Map<String, String> params) {
        int page = Integer.parseInt(params.getOrDefault("page", "0"));
        int size = Integer.parseInt(params.getOrDefault("size", "10"));
        String tag = params.getOrDefault("tag", "");
        List<Map<String, Object>> clips;
        if (!tag.isEmpty() && !tag.equals("全部")) {
            clips = db.query("highlight_clips", null, "tag=?", new String[]{tag}, "heat_score DESC", size);
        } else {
            clips = db.query("highlight_clips", null, null, null, "heat_score DESC", size);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("content", clips);
        result.put("totalElements", clips.size());
        return wrap(result);
    }

    private String clipPlay(String path) {
        long clipId = Long.parseLong(path.replaceAll(".*/api/clips/(\\d+)/play", "$1"));
        db.getWritableDatabase().execSQL("UPDATE highlight_clips SET play_count = play_count + 1 WHERE id=?", new Object[]{clipId});
        return wrap(null);
    }

    private String clipClick(String path) {
        long clipId = Long.parseLong(path.replaceAll(".*/api/clips/(\\d+)/click", "$1"));
        db.getWritableDatabase().execSQL("UPDATE highlight_clips SET click_count = click_count + 1 WHERE id=?", new Object[]{clipId});
        return wrap(null);
    }

    private String clipLike(String path) {
        long clipId = Long.parseLong(path.replaceAll(".*/api/clips/(\\d+)/like", "$1"));
        db.getWritableDatabase().execSQL("UPDATE highlight_clips SET heat_score = heat_score + 1 WHERE id=?", new Object[]{clipId});
        return wrap(null);
    }

    private String interactionPoints(String path) {
        long episodeId = Long.parseLong(path.replaceAll(".*/api/interaction/episode/(\\d+)", "$1"));
        List<Map<String, Object>> list = db.query("interaction_points", null, "episode_id=?", new String[]{String.valueOf(episodeId)}, "timestamp_ms ASC", 0);
        return wrap(list);
    }

    private String interactionAnswer(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        if (req.get("interactionId") == null) return wrap(null, "interactionId不能为空");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        long interactionId = ((Number)req.get("interactionId")).longValue();
        String answer = req.get("answer") != null ? req.get("answer").toString() : "";

        Map<String, Object> interaction = db.queryOne("interaction_points", null, "id=?", new String[]{String.valueOf(interactionId)});
        Map<String, Object> data = new HashMap<>();
        data.put("correct", false);
        data.put("pointsEarned", 0);

        if (interaction != null) {
            String correctAnswer = (String)interaction.get("correct_answer");
            int points = interaction.get("points") != null ? ((Number)interaction.get("points")).intValue() : 0;
            String type = (String)interaction.get("type");

            if (type.equals("QUIZ") && correctAnswer != null && !correctAnswer.isEmpty()) {
                if (answer.equals(correctAnswer)) {
                    data.put("correct", true);
                    data.put("pointsEarned", points);
                    // Add points
                    db.getWritableDatabase().execSQL("UPDATE users SET points = points + ? WHERE id=?", new Object[]{points, userId});
                    ContentValues ph = new ContentValues();
                    ph.put("user_id", userId);
                    ph.put("amount", points);
                    ph.put("reason", "回答问题正确");
                    ph.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
                    db.insert("points_history", ph);
                }
            } else if (type.equals("CHOICE") || type.equals("VOTE")) {
                data.put("pointsEarned", 5);
                db.getWritableDatabase().execSQL("UPDATE users SET points = points + 5 WHERE id=?", new Object[]{userId});
            } else if (type.equals("EGG")) {
                data.put("pointsEarned", points);
                // Collect egg
                ContentValues ev = new ContentValues();
                ev.put("user_id", userId);
                ev.put("egg_id", interactionId);
                ev.put("drama_id", interaction.get("episode_id") != null ? String.valueOf(interaction.get("episode_id")) : "0");
                ev.put("egg_name", interaction.get("question_text") != null ? String.valueOf(interaction.get("question_text")) : "");
                ev.put("collected_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
                db.insert("egg_collection", ev);
            }
        }
        return wrap(data);
    }

    private String reportProgress(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        if (req.get("dramaId") == null) return wrap(null, "dramaId不能为空");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        long dramaId = ((Number)req.get("dramaId")).longValue();
        int epNum = req.get("episodeNumber") != null ? ((Number)req.get("episodeNumber")).intValue() : 1;
        long positionMs = req.get("positionMs") != null ? ((Number)req.get("positionMs")).longValue() : 0;
        String now = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date());

        // Upsert watch history
        Map<String, Object> existing = db.queryOne("watch_history", null, "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
        if (existing != null) {
            ContentValues v = new ContentValues();
            v.put("episode_number", epNum);
            v.put("position_ms", positionMs);
            v.put("last_watched_at", now);
            db.update("watch_history", v, "user_id=? AND drama_id=?", new String[]{String.valueOf(userId), String.valueOf(dramaId)});
        } else {
            ContentValues v = new ContentValues();
            v.put("user_id", userId);
            v.put("drama_id", dramaId);
            v.put("episode_number", epNum);
            v.put("position_ms", positionMs);
            v.put("last_watched_at", now);
            db.insert("watch_history", v);
        }
        return wrap(null);
    }

    private String watchHistory(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        List<Map<String, Object>> list = db.rawQuery(
            "SELECT h.*, d.title as drama_title, d.cover_url, d.category, d.total_episodes, d.rating FROM watch_history h JOIN dramas d ON h.drama_id=d.id WHERE h.user_id=? ORDER BY h.last_watched_at DESC",
            new String[]{userId}
        );
        return wrap(list);
    }

    private String continueWatching(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        List<Map<String, Object>> list = db.rawQuery(
            "SELECT h.*, d.title as drama_title, d.cover_url, d.category, d.total_episodes, d.rating FROM watch_history h JOIN dramas d ON h.drama_id=d.id WHERE h.user_id=? ORDER BY h.last_watched_at DESC LIMIT 6",
            new String[]{userId}
        );
        return wrap(list);
    }

    private String eggCatalog() {
        // All possible eggs grouped by drama
        List<Map<String, Object>> catalog = new ArrayList<>();
        String[][] eggs = {
            {"1", "古墓密道", "北派寻宝笔记隐藏密道"},
            {"2", "神秘符文", "北派寻宝笔记神秘符文"},
            {"3", "纨绔密室", "天下第一纨绔隐藏密室"},
            {"4", "绝世武功", "天下第一纨绔绝世武功秘籍"},
            {"5", "太奶奶的日记", "十八岁太奶奶驾到隐藏日记"},
            {"6", "穿越密码", "十八岁太奶奶驾到穿越密码"},
        };
        for (String[] e : eggs) {
            Map<String, Object> item = new HashMap<>();
            item.put("eggId", Integer.parseInt(e[0]));
            item.put("eggName", e[1]);
            item.put("description", e[2]);
            item.put("dramaId", (Integer.parseInt(e[0]) <= 2) ? 1 : (Integer.parseInt(e[0]) <= 4) ? 2 : 3);
            catalog.add(item);
        }
        return wrap(catalog);
    }

    private String eggCollection(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        List<Map<String, Object>> list = db.query("egg_collection", null, "user_id=?", new String[]{userId}, "collected_at DESC", 0);
        return wrap(list);
    }

    private String pointsBalance(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        Map<String, Object> user = db.queryOne("users", new String[]{"points"}, "id=?", new String[]{userId});
        Map<String, Object> data = new HashMap<>();
        data.put("balance", user != null ? user.get("points") : 0);
        return wrap(data);
    }

    private String pointsHistory(Map<String, String> params) {
        String userId = params.getOrDefault("userId", "1");
        List<Map<String, Object>> list = db.query("points_history", null, "user_id=?", new String[]{userId}, "created_at DESC", 50);
        return wrap(list);
    }

    private String userMedals(String path) {
        long userId = Long.parseLong(path.replaceAll(".*/api/user/(\\d+)/medals", "$1"));
        List<Map<String, Object>> list = db.query("user_medals", null, "user_id=?", new String[]{String.valueOf(userId)}, "earned_at DESC", 0);
        return wrap(list);
    }

    private String checkin(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        long userId = req != null && req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        int points = 10;
        db.getWritableDatabase().execSQL("UPDATE users SET points = points + ? WHERE id=?", new Object[]{points, userId});
        ContentValues ph = new ContentValues();
        ph.put("user_id", userId);
        ph.put("amount", points);
        ph.put("reason", "每日签到");
        ph.put("created_at", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        db.insert("points_history", ph);
        Map<String, Object> data = new HashMap<>();
        data.put("pointsEarned", points);
        data.put("message", "签到成功");
        return wrap(data);
    }

    private String updateUser(String body) {
        Map<String, Object> req = gson.fromJson(body, Map.class);
        if (req == null) return wrap(null, "参数错误");
        long userId = req.get("userId") != null ? ((Number)req.get("userId")).longValue() : 1;
        ContentValues v = new ContentValues();
        if (req.get("nickname") != null) v.put("nickname", (String)req.get("nickname"));
        if (v.size() > 0) db.update("users", v, "id=?", new String[]{String.valueOf(userId)});
        Map<String, Object> user = db.queryOne("users", null, "id=?", new String[]{String.valueOf(userId)});
        return wrap(user);
    }

    private String relatedDramas(String path) {
        long dramaId = Long.parseLong(path.replaceAll(".*/api/drama/(\\d+)/related", "$1"));
        Map<String, Object> drama = db.queryOne("dramas", null, "id=?", new String[]{String.valueOf(dramaId)});
        if (drama == null) return wrap(Collections.emptyList());
        String category = (String)drama.get("category");
        List<Map<String, Object>> related = db.query("dramas", null, "category=? AND id!=?", new String[]{category, String.valueOf(dramaId)}, "rating DESC", 4);
        return wrap(related);
    }

    private String wrap(Object data) { return wrap(data, "success"); }
    private String wrap(Object data, String msg) {
        Map<String, Object> resp = new HashMap<>();
        resp.put("code", 200);
        resp.put("message", msg);
        resp.put("data", data);
        return gson.toJson(resp);
    }
}
