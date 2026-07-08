package com.drama.player.config;

import com.drama.player.entity.*;
import com.drama.player.enums.*;
import com.drama.player.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Component
@RequiredArgsConstructor
public class DataInitializer {
    private final DramaRepository dramaRepo;
    private final EpisodeRepository episodeRepo;
    private final UserRepository userRepo;
    private final CommentRepository commentRepo;
    private final DanmakuRepository danmakuRepo;
    private final InteractionPointRepository interactionRepo;
    private final HighlightClipRepository clipRepo;
    private final UserMedalRepository medalRepo;
    private final EggCollectionRepository eggRepo;
    private final PointsHistoryRepository pointsRepo;
    private final WatchHistoryRepository historyRepo;
    private final PasswordEncoder passwordEncoder;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void init() {
        if (dramaRepo.count() > 0) return;

        // Dramas
        String[][] dramaData = {
                {"1", "北派寻宝笔记", "民国年间，北派传人踏上寻宝之旅", "/covers/clean_beipai.webp", "悬疑", "81", "9.2", "150000", "true", "false", "ongoing"},
                {"2", "十八岁太奶奶驾到，重整家族荣耀第三部", "太奶奶穿越归来，重振家族", "/covers/clean_shiba.webp", "古装", "26", "9.0", "120000", "true", "false", "completed"},
                {"3", "天下第一纨绔", "纨绔子弟的逆袭之路", "/covers/clean_tianxia.webp", "都市", "20", "8.8", "80000", "false", "true", "completed"},
                {"4", "家里家外", "家庭温情故事", "/covers/clean_jiali.webp", "都市", "18", "8.5", "60000", "false", "true", "completed"},
                {"5", "幸得相遇离婚时", "离婚后的意外邂逅", "/covers/clean_xingde.webp", "甜宠", "22", "9.1", "95000", "true", "false", "completed"},
                {"6", "荒年全村啃树皮，我有系统满仓肉", "穿越荒年，系统在手", "/covers/clean_huangnian.webp", "古装", "24", "8.9", "70000", "false", "true", "completed"}
        };
        for (String[] d : dramaData) {
            Drama drama = new Drama();
            drama.setId(Long.parseLong(d[0]));
            drama.setTitle(d[1]);
            drama.setDescription(d[2]);
            drama.setCoverUrl(d[3]);
            drama.setCategory(d[4]);
            drama.setTotalEpisodes(Integer.parseInt(d[5]));
            drama.setRating(Double.parseDouble(d[6]));
            drama.setViewCount(Integer.parseInt(d[7]));
            drama.setIsHot(Boolean.parseBoolean(d[8]));
            drama.setIsNew(Boolean.parseBoolean(d[9]));
            drama.setStatus(DramaStatus.valueOf(d[10]));
            dramaRepo.save(drama);
        }

        // Episodes
        Random rng = new Random(42);
        int[] epCounts = {24, 24, 19, 18, 22, 24};
        for (int d = 0; d < 6; d++) {
            for (int e = 1; e <= epCounts[d]; e++) {
                Episode ep = new Episode();
                ep.setDrama(dramaRepo.findById((long) (d + 1)).orElseThrow());
                ep.setEpisodeNumber(e);
                ep.setTitle("第" + e + "集");
                ep.setVideoUrl("/videos/drama" + (d + 1) + "/ep" + e + ".mp4");
                ep.setDurationSeconds(90 + rng.nextInt(60));
                ep.setIsFree(e <= 5);
                ep.setCoinPrice(e <= 5 ? 0 : 10);
                episodeRepo.save(ep);
            }
        }

        // Demo user
        User user = new User();
        user.setUsername("demo");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setNickname("短剧达人");
        user.setPoints(100);
        user.setCoins(50);
        userRepo.save(user);

        // Comments
        String[][] commentData = {
                {"1", "1", "剧情太精彩了！"},
                {"1", "1", "男主好帅，追定了"},
                {"2", "1", "太奶奶太厉害了"},
                {"2", "1", "家族荣耀感满满"},
                {"3", "1", "纨绔逆袭看得爽"},
                {"4", "1", "家庭剧很温馨"},
                {"5", "1", "甜到齁，爱了"},
                {"5", "1", "离婚后更甜"},
                {"6", "1", "系统文yyds"},
                {"6", "1", "荒年生存不容易"}
        };
        for (String[] cd : commentData) {
            Comment c = new Comment();
            c.setDrama(dramaRepo.findById(Long.parseLong(cd[0])).orElseThrow());
            c.setUser(user);
            c.setUsername(user.getNickname());
            c.setContent(cd[2]);
            c.setParentCommentId(0L);
            commentRepo.save(c);
        }

        // Danmaku
        String[] dmTexts = {"太精彩了！", "啊啊啊好看", "男主好帅", "下一集！！", "泪目了", "反转太牛了", "神仙剧情", "追定了"};
        for (int i = 0; i < 16; i++) {
            Danmaku dm = new Danmaku();
            dm.setEpisode(episodeRepo.findById((long) (rng.nextInt(6) + 1)).orElseThrow());
            dm.setUser(user);
            dm.setContent(dmTexts[i % dmTexts.length]);
            dm.setPositionMs(rng.nextInt(120000));
            dm.setColor("#FFFFFF");
            danmakuRepo.save(dm);
        }

        // Interaction points
        Object[][] ipData = {
                {1L, 30000, InteractionType.QUIZ, "北派寻宝的暗号是什么？", "[\"天王盖地虎\",\"宝塔镇河妖\",\"芝麻开门\",\"寻龙分金\"]", "宝塔镇河妖", 10},
                {1L, 60000, InteractionType.VOTE, "你觉得男主应该怎么做？", "[\"继续前进\",\"先撤退\",\"找帮手\"]", null, 5},
                {1L, 90000, InteractionType.EGG, "发现隐藏密道", "[]", null, 20},
                {2L, 25000, InteractionType.CHOICE, "太奶奶的第一个选择？", "[\"振兴家族\",\"外出闯荡\",\"隐居山林\"]", null, 5},
                {2L, 55000, InteractionType.QUIZ, "家族秘宝在哪里？", "[\"地下室\",\"阁楼\",\"后花园\",\"祠堂\"]", "祠堂", 10},
                {3L, 20000, InteractionType.VOTE, "纨绔该不该原谅对手？", "[\"原谅\",\"不原谅\"]", null, 5},
                {4L, 40000, InteractionType.INFO, "家庭聚餐小贴士", "[]", null, 0},
                {5L, 35000, InteractionType.EMOJI, "此刻的心情", "[]", null, 5},
                {6L, 45000, InteractionType.QUIZ, "系统给了什么奖励？", "[\"满仓肉\",\"金银珠宝\",\"武功秘籍\",\"领地\"]", "满仓肉", 10},
        };
        for (Object[] ip : ipData) {
            InteractionPoint p = new InteractionPoint();
            p.setEpisode(episodeRepo.findById((Long) ip[0]).orElseThrow());
            p.setTimestampMs((Integer) ip[1]);
            p.setType((InteractionType) ip[2]);
            p.setQuestionText((String) ip[3]);
            p.setOptionsJson((String) ip[4]);
            p.setCorrectAnswer((String) ip[5]);
            p.setPoints((Integer) ip[6]);
            interactionRepo.save(p);
        }

        // Highlight clips
        Object[][] clipData = {
                {1L, 1L, "古墓惊魂", 10, 45, ClipTag.THRILL, 95, 5000},
                {1L, 3L, "密道探险", 20, 60, ClipTag.SHOCK, 88, 4200},
                {2L, 5L, "太奶奶发飙", 5, 30, ClipTag.FUNNY, 92, 6000},
                {3L, 1L, "纨绔登场", 0, 25, ClipTag.FUNNY, 85, 3800},
                {4L, 2L, "家庭温馨", 15, 50, ClipTag.SWEET, 78, 3000},
                {5L, 1L, "意外重逢", 8, 35, ClipTag.SWEET, 90, 5500},
                {6L, 3L, "系统觉醒", 12, 40, ClipTag.SHOCK, 87, 4500},
                {1L, 5L, "古墓机关", 30, 65, ClipTag.THRILL, 82, 3500},
                {2L, 10L, "家族会议", 0, 40, ClipTag.FUNNY, 75, 2800},
                {5L, 8L, "甜蜜告白", 20, 55, ClipTag.SWEET, 93, 6200},
        };
        for (Object[] cd : clipData) {
            HighlightClip c = new HighlightClip();
            c.setDrama(dramaRepo.findById((Long) cd[0]).orElseThrow());
            c.setEpisode(episodeRepo.findById((Long) cd[1]).orElseThrow());
            c.setTitle((String) cd[2]);
            c.setStartTime((Integer) cd[3]);
            c.setEndTime((Integer) cd[4]);
            c.setTag((ClipTag) cd[5]);
            c.setHeatScore((Integer) cd[6]);
            c.setPlayCount((Integer) cd[7]);
            c.setClickCount(0);
            c.setClipUrl("/videos/clips/clip" + clipRepo.count() + ".mp4");
            c.setCoverUrl(dramaRepo.findById((Long) cd[0]).orElseThrow().getCoverUrl());
            c.setDramaTitle(dramaRepo.findById((Long) cd[0]).orElseThrow().getTitle());
            c.setDramaCoverUrl(dramaRepo.findById((Long) cd[0]).orElseThrow().getCoverUrl());
            c.setDramaEpisodeCount(dramaRepo.findById((Long) cd[0]).orElseThrow().getTotalEpisodes());
            clipRepo.save(c);
        }

        // Medals
        Object[][] medalData = {
                {MedalType.FIRST_LOGIN, "初来乍到", "首次登录"},
                {MedalType.FIRST_WATCH, "开追", "首次观看"},
                {MedalType.COLLECTOR, "收藏家", "收藏10部剧"},
                {MedalType.COMMENTATOR, "话痨", "发表10条评论"}
        };
        for (Object[] md : medalData) {
            UserMedal m = new UserMedal();
            m.setUser(user);
            m.setMedalType((MedalType) md[0]);
            m.setMedalName((String) md[1]);
            m.setDescription((String) md[2]);
            m.setEarnedAt(LocalDateTime.now().minusDays(rng.nextInt(30)));
            medalRepo.save(m);
        }

        // Egg collection
        for (int i = 1; i <= 6; i++) {
            EggCollection ec = new EggCollection();
            ec.setUser(user);
            ec.setEggId((long) i);
            ec.setDrama(dramaRepo.findById((long) ((i % 3) + 1)).orElseThrow());
            ec.setEggName("彩蛋" + i);
            ec.setCollectedAt(LocalDateTime.now().minusDays(rng.nextInt(14)));
            eggRepo.save(ec);
        }

        // Points history
        int[] amounts = {10, 10, 5, 10, 5, -20};
        String[] reasons = {"checkin", "checkin", "interaction_vote", "checkin", "interaction_choice", "redeem"};
        for (int i = 0; i < amounts.length; i++) {
            PointsHistory ph = new PointsHistory();
            ph.setUser(user);
            ph.setAmount(amounts[i]);
            ph.setReason(reasons[i]);
            pointsRepo.save(ph);
        }

        // Watch history
        long[][] histData = {{1, 3, 45000}, {2, 5, 12000}, {5, 1, 80000}};
        for (long[] h : histData) {
            WatchHistory wh = new WatchHistory();
            wh.setUser(user);
            wh.setDrama(dramaRepo.findById(h[0]).orElseThrow());
            wh.setEpisodeNumber((int) h[1]);
            wh.setPositionMs((int) h[2]);
            historyRepo.save(wh);
        }
    }
}
