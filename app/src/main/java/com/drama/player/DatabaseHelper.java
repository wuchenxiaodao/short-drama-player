package com.drama.player;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.*;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "drama.db";
    private static final int DB_VERSION = 8;
    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context ctx) {
        if (instance == null) instance = new DatabaseHelper(ctx.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context ctx) { super(ctx, DB_NAME, null, DB_VERSION); }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE dramas (id INTEGER PRIMARY KEY, title TEXT, description TEXT, cover_url TEXT, category TEXT, total_episodes INTEGER, rating REAL, view_count INTEGER, is_hot INTEGER, is_new INTEGER, status TEXT)");
        db.execSQL("CREATE TABLE episodes (id INTEGER PRIMARY KEY AUTOINCREMENT, drama_id INTEGER, episode_number INTEGER, title TEXT, video_url TEXT, duration_seconds INTEGER, streams TEXT)");
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE, password TEXT, nickname TEXT, avatar TEXT, points INTEGER DEFAULT 0, created_at TEXT)");
        db.execSQL("CREATE TABLE comments (id INTEGER PRIMARY KEY AUTOINCREMENT, drama_id INTEGER, user_id INTEGER, username TEXT, content TEXT, created_at TEXT, like_count INTEGER DEFAULT 0, is_liked INTEGER DEFAULT 0, parent_comment_id INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE ratings (id INTEGER PRIMARY KEY AUTOINCREMENT, drama_id INTEGER, user_id INTEGER, score INTEGER, created_at TEXT)");
        db.execSQL("CREATE TABLE favorites (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, drama_id INTEGER, created_at TEXT)");
        db.execSQL("CREATE TABLE danmaku (id INTEGER PRIMARY KEY AUTOINCREMENT, episode_id INTEGER, user_id INTEGER, content TEXT, position_ms INTEGER, color TEXT, created_at TEXT)");
        db.execSQL("CREATE TABLE interaction_points (id INTEGER PRIMARY KEY AUTOINCREMENT, episode_id INTEGER, timestamp_ms INTEGER, type TEXT, question_text TEXT, options_json TEXT, correct_answer TEXT, points INTEGER DEFAULT 10, branch_group_id TEXT, prerequisite_id INTEGER)");
        db.execSQL("CREATE TABLE highlight_clips (id INTEGER PRIMARY KEY AUTOINCREMENT, drama_id INTEGER, episode_id INTEGER, title TEXT, start_time INTEGER, end_time INTEGER, tag TEXT, heat_score INTEGER, play_count INTEGER, click_count INTEGER DEFAULT 0, clip_url TEXT, cover_url TEXT, drama_title TEXT, drama_cover_url TEXT, drama_episode_count INTEGER)");
        db.execSQL("CREATE TABLE watch_history (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, drama_id INTEGER, episode_number INTEGER, position_ms INTEGER DEFAULT 0, last_watched_at TEXT)");
        db.execSQL("CREATE TABLE user_medals (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, medal_type TEXT, medal_name TEXT, description TEXT, earned_at TEXT)");
        db.execSQL("CREATE TABLE egg_collection (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, egg_id INTEGER, drama_id INTEGER, egg_name TEXT, collected_at TEXT)");
        db.execSQL("CREATE TABLE points_history (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, amount INTEGER, reason TEXT, created_at TEXT)");
        seedData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        String[] tables = {"dramas","episodes","users","comments","ratings","favorites","danmaku","interaction_points","highlight_clips","watch_history","user_medals","egg_collection","points_history"};
        for (String t : tables) {
            try { db.execSQL("DROP TABLE IF EXISTS " + t); } catch (Exception e) {}
        }
        onCreate(db);
    }

    private void seedData(SQLiteDatabase db) {
        // 短剧数据
        insertDrama(db, 1, "北派寻宝笔记", "一本神秘的寻宝笔记，引出了一段跨越百年的传奇故事。跟随主角深入古墓，揭开尘封已久的秘密，每一步都充满惊险与未知。", "/covers/clean_beipai.webp", "悬疑", 19, 4.8, 125800, 1, 0, "ongoing");
        insertDrama(db, 2, "天下第一纨绔", "一个被所有人看不起的纨绔子弟，却有着不为人知的惊人才华。当家族遭遇危机，他挺身而出，展现出惊人的实力。", "/covers/clean_wanku.webp", "古装", 24, 4.6, 89200, 1, 1, "completed");
        insertDrama(db, 3, "十八岁太奶奶驾到", "太奶奶穿越回现代，凭借过人的智慧和胆识，带领家族走向新的辉煌。老祖宗的气场，谁敢不服？", "/covers/clean_grandma.webp", "都市", 20, 4.9, 156000, 1, 1, "ongoing");
        insertDrama(db, 4, "幸得相遇离婚时", "一场离婚，让两个人重新认识了彼此。当失去后才懂得珍惜，他们能否重新走到一起？", "/covers/clean_xingde.webp", "甜宠", 20, 4.5, 67500, 0, 1, "completed");
        insertDrama(db, 5, "荒年全村啃树皮", "穿越到饥荒年代，获得囤货系统的她，凭借一己之力带领全村人度过荒年。看现代女如何在古代逆袭！", "/covers/clean_huangnian_v2.webp", "古装", 20, 4.7, 112000, 1, 0, "ongoing");
        insertDrama(db, 6, "家里家外", "一个普通家庭的喜怒哀乐，婆媳关系、夫妻相处、子女教育。生活就是柴米油盐中的酸甜苦辣。", "/covers/clean_jiali.webp", "都市", 20, 4.4, 54300, 0, 1, "completed");

        // 剧集数据 - 映射剧名到视频文件夹
        String[][] dramaVideoDirs = {
            {"1", "北派寻宝笔记"},
            {"2", "天下第一纨绔"},
            {"3", "十八岁太奶奶驾到，重整家族荣耀第三部"},
            {"4", "幸得相遇离婚时"},
            {"5", "荒年全村啃树皮，我有系统满仓肉"},
            {"6", "家里家外"},
        };
        java.util.Map<String, String> videoDirMap = new java.util.HashMap<>();
        for (String[] d : dramaVideoDirs) videoDirMap.put(d[0], d[1]);

        for (int dramaId = 1; dramaId <= 6; dramaId++) {
            Cursor epCursor = db.rawQuery("SELECT total_episodes FROM dramas WHERE id=?", new String[]{String.valueOf(dramaId)});
            int total = 20;
            if (epCursor.moveToFirst()) total = epCursor.getInt(0);
            epCursor.close();
            String videoDir = videoDirMap.getOrDefault(String.valueOf(dramaId), "");
            // 北派寻宝笔记的视频文件从第63集开始
            int videoStart = dramaId == 1 ? 63 : 1;
            for (int i = 1; i <= total; i++) {
                ContentValues ep = new ContentValues();
                ep.put("drama_id", dramaId);
                ep.put("episode_number", i);
                ep.put("title", "第" + i + "集");
                ep.put("video_url", "/videos/" + videoDir + "/第" + (videoStart + i - 1) + "集.mp4");
                ep.put("duration_seconds", 90 + (int)(Math.random() * 60));
                db.insert("episodes", null, ep);
            }
        }

        // 演示用户
        ContentValues user = new ContentValues();
        user.put("username", "demo");
        user.put("password", "123456");
        user.put("nickname", "演示用户");
        user.put("avatar", "");
        user.put("points", 100);
        user.put("created_at", "2024-01-01T00:00:00");
        db.insert("users", null, user);

        // 评论数据
        String[][] demoComments = {
            {"1", "观众小王", "好看！剧情太精彩了，根本停不下来"},
            {"1", "追剧达人", "演员演技在线，每个角色都很立体"},
            {"1", "夜猫子", "这集太刺激了，古墓机关设计得太巧妙了"},
            {"2", "古装控", "终于更新了！等了好久"},
            {"2", "小甜甜", "纨绔少爷太帅了，反转不断"},
            {"3", "都市丽人", "太奶奶太飒了！看得我热血沸腾"},
            {"3", "追剧小能手", "穿越题材拍出了新意，推荐！"},
            {"4", "甜宠爱好者", "甜到掉牙了，太好磕了"},
            {"5", "历史迷", "囤货系统太有意思了，设定新颖"},
            {"6", "家庭主妇", "太真实了，看哭了好多回"},
        };
        for (String[] c : demoComments) {
            ContentValues cv = new ContentValues();
            cv.put("drama_id", Integer.parseInt(c[0]));
            cv.put("user_id", 1);
            cv.put("username", c[1]);
            cv.put("content", c[2]);
            cv.put("created_at", "2024-01-" + (10 + (int)(Math.random() * 20)) + "T12:00:00");
            cv.put("like_count", (int)(Math.random() * 100));
            db.insert("comments", null, cv);
        }

        // 弹幕数据
        String[][] demoDanmaku = {
            {"1", "太精彩了！", "5000"},
            {"1", "前方高能预警！", "12000"},
            {"1", "哈哈哈哈笑死", "20000"},
            {"1", "这演技绝了", "30000"},
            {"1", "不敢眨眼", "45000"},
            {"1", "反转来了！", "55000"},
            {"1", "666666", "65000"},
            {"1", "泪目了", "75000"},
            {"2", "好帅！", "8000"},
            {"2", "这是什么操作", "18000"},
            {"2", "太奶奶威武", "28000"},
            {"2", "笑不活了", "40000"},
            {"2", "催更催更！", "50000"},
            {"3", "甜到我了", "6000"},
            {"3", "在一起在一起", "15000"},
            {"3", "啊啊啊啊啊", "25000"},
        };
        for (String[] d : demoDanmaku) {
            ContentValues dv = new ContentValues();
            dv.put("episode_id", Integer.parseInt(d[0]));
            dv.put("user_id", 1);
            dv.put("content", d[1]);
            dv.put("position_ms", Integer.parseInt(d[2]));
            dv.put("color", "#FFFFFF");
            dv.put("created_at", "2024-01-15T12:00:00");
            db.insert("danmaku", null, dv);
        }

        // 互动点数据
        String[][] interactions = {
            // drama 1, episode 1
            {"1", "15000", "CHOICE", "主角发现了两条通道，你选择哪条？", "[{\"id\":\"A\",\"text\":\"走左边的暗道\",\"branch\":\"left\"},{\"id\":\"B\",\"text\":\"走右边的石门\",\"branch\":\"right\"}]", "", "20", "path_choice_1", ""},
            {"1", "35000", "QUIZ", "古墓中的青铜器最可能属于哪个朝代？", "[{\"id\":\"A\",\"text\":\"商朝\"},{\"id\":\"B\",\"text\":\"唐朝\"},{\"id\":\"C\",\"text\":\"明朝\"}]", "A", "15", "", ""},
            {"1", "55000", "VOTE", "你觉得笔记中记载的宝藏是真的吗？", "[{\"id\":\"A\",\"text\":\"一定是真的\"},{\"id\":\"B\",\"text\":\"可能是陷阱\"},{\"id\":\"C\",\"text\":\"半真半假\"}]", "", "10", "", ""},
            {"1", "70000", "EGG", "发现隐藏彩蛋！", "", "1", "5", "", ""},
            {"1", "40000", "INFO", "寻宝笔记小知识：古代墓葬通常设有防盗机关", "", "", "0", "", ""},
            // drama 1, episode 2
            {"2", "10000", "CHOICE", "暗道中传来异响，你选择？", "[{\"id\":\"A\",\"text\":\"继续前进\",\"branch\":\"forward\"},{\"id\":\"B\",\"text\":\"原地等待\",\"branch\":\"wait\"}]", "", "20", "path_choice_2", "1"},
            {"2", "30000", "EMOJI", "", "", "", "0", "", ""},
            {"2", "50000", "QUIZ", "盗墓贼最忌讳什么？", "[{\"id\":\"A\",\"text\":\"开棺见光\"},{\"id\":\"B\",\"text\":\"触碰陪葬品\"},{\"id\":\"C\",\"text\":\"说脏话\"}]", "A", "15", "", ""},
            {"2", "65000", "LINK", "想了解更多古墓知识？", "[{\"text\":\"古墓探秘专题\",\"url\":\"#/drama/1\"}]", "", "0", "", ""},
            // drama 2, episode 1
            {"3", "20000", "CHOICE", "纨绔少爷被挑衅，你选择？", "[{\"id\":\"A\",\"text\":\"忍气吞声\",\"branch\":\"endure\"},{\"id\":\"B\",\"text\":\"霸气反击\",\"branch\":\"fight\"}]", "", "20", "wanku_choice_1", ""},
            {"3", "45000", "VOTE", "你觉得纨绔少爷的真实身份是？", "[{\"id\":\"A\",\"text\":\"隐藏的武林高手\"},{\"id\":\"B\",\"text\":\"落魄的皇子\"},{\"id\":\"C\",\"text\":\"商业天才\"}]", "", "10", "", ""},
            {"3", "60000", "EGG", "发现隐藏彩蛋：纨绔少爷的密室！", "", "2", "5", "", ""},
            // drama 3, episode 1
            {"4", "15000", "CHOICE", "太奶奶穿越后第一件事？", "[{\"id\":\"A\",\"text\":\"先吃顿好的\",\"branch\":\"eat\"},{\"id\":\"B\",\"text\":\"整顿家风\",\"branch\":\"discipline\"}]", "", "20", "grandma_choice_1", ""},
            {"4", "40000", "QUIZ", "太奶奶说的'洋火'是指什么？", "[{\"id\":\"A\",\"text\":\"火柴\"},{\"id\":\"B\",\"text\":\"打火机\"},{\"id\":\"C\",\"text\":\"鞭炮\"}]", "A", "15", "", ""},
            {"4", "55000", "EMOJI", "", "", "", "0", "", ""},
            // drama 4, episode 1
            {"5", "25000", "CHOICE", "面对前任的挽留，你选择？", "[{\"id\":\"A\",\"text\":\"给彼此一次机会\",\"branch\":\"retry\"},{\"id\":\"B\",\"text\":\"坚决离开\",\"branch\":\"leave\"}]", "", "20", "love_choice_1", ""},
            {"5", "50000", "VOTE", "你觉得他们应该复合吗？", "[{\"id\":\"A\",\"text\":\"应该，真爱难寻\"},{\"id\":\"B\",\"text\":\"不应该，破镜难圆\"}]", "", "10", "", ""},
            // drama 5, episode 1
            {"6", "20000", "CHOICE", "饥荒来袭，你选择先囤什么？", "[{\"id\":\"A\",\"text\":\"粮食\",\"branch\":\"food\"},{\"id\":\"B\",\"text\":\"药品\",\"branch\":\"medicine\"}]", "", "20", "huangnian_choice_1", ""},
            {"6", "45000", "QUIZ", "古代饥荒时人们最常吃的替代食物是？", "[{\"id\":\"A\",\"text\":\"树皮草根\"},{\"id\":\"B\",\"text\":\"观音土\"},{\"id\":\"C\",\"text\":\"以上都是\"}]", "C", "15", "", ""},
        };
        for (String[] i : interactions) {
            ContentValues iv = new ContentValues();
            iv.put("episode_id", Integer.parseInt(i[0]));
            iv.put("timestamp_ms", Integer.parseInt(i[1]));
            iv.put("type", i[2]);
            iv.put("question_text", i[3]);
            iv.put("options_json", i[4]);
            iv.put("correct_answer", i[5]);
            iv.put("points", Integer.parseInt(i[6]));
            iv.put("branch_group_id", i[7]);
            iv.put("prerequisite_id", i[8].isEmpty() ? 0 : Integer.parseInt(i[8]));
            db.insert("interaction_points", null, iv);
        }

        // 高光片段数据
        String[][] clipsData = {
            {"1", "63", "古墓惊现神秘机关", "30", "90", "THRILL", "2500", "1200", "/videos/北派寻宝笔记/第63集.mp4", "/covers/clean_beipai.webp", "北派寻宝笔记", "/covers/clean_beipai.webp", "19"},
            {"1", "64", "寻宝笔记首次揭秘", "20", "80", "SHOCK", "2200", "980", "/videos/北派寻宝笔记/第64集.mp4", "/covers/clean_beipai.webp", "北派寻宝笔记", "/covers/clean_beipai.webp", "19"},
            {"1", "65", "密室逃脱惊险一刻", "45", "120", "THRILL", "1800", "850", "/videos/北派寻宝笔记/第65集.mp4", "/covers/clean_beipai.webp", "北派寻宝笔记", "/covers/clean_beipai.webp", "19"},
            {"2", "1", "纨绔少爷霸气反击", "15", "60", "FUNNY", "2100", "1100", "/videos/天下第一纨绔/第1集.mp4", "/covers/clean_wanku.webp", "天下第一纨绔", "/covers/clean_wanku.webp", "24"},
            {"2", "2", "朝堂辩论舌战群儒", "25", "90", "SHOCK", "1900", "900", "/videos/天下第一纨绔/第2集.mp4", "/covers/clean_wanku.webp", "天下第一纨绔", "/covers/clean_wanku.webp", "24"},
            {"3", "1", "太奶奶驾到名场面", "10", "50", "FUNNY", "2800", "1500", "/videos/十八岁太奶奶驾到，重整家族荣耀第三部/第1集.mp4", "/covers/clean_grandma.webp", "十八岁太奶奶驾到", "/covers/clean_grandma.webp", "20"},
            {"3", "2", "太奶奶怒怼不孝子", "20", "70", "SWEET", "2400", "1300", "/videos/十八岁太奶奶驾到，重整家族荣耀第三部/第2集.mp4", "/covers/clean_grandma.webp", "十八岁太奶奶驾到", "/covers/clean_grandma.webp", "20"},
            {"4", "1", "雨中重逢泪目瞬间", "30", "80", "SWEET", "1600", "750", "/videos/幸得相遇离婚时/第1集.mp4", "/covers/clean_xingde.webp", "幸得相遇离婚时", "/covers/clean_xingde.webp", "20"},
            {"5", "1", "囤货系统首次激活", "15", "55", "SHOCK", "1700", "800", "/videos/荒年全村啃树皮，我有系统满仓肉/第1集.mp4", "/covers/clean_huangnian_v2.webp", "荒年全村啃树皮", "/covers/clean_huangnian_v2.webp", "20"},
            {"6", "1", "婆媳大战名场面", "20", "65", "FUNNY", "1400", "650", "/videos/家里家外/第1集.mp4", "/covers/clean_jiali.webp", "家里家外", "/covers/clean_jiali.webp", "20"},
        };
        for (String[] cl : clipsData) {
            ContentValues cv = new ContentValues();
            cv.put("drama_id", Integer.parseInt(cl[0]));
            cv.put("episode_id", Integer.parseInt(cl[1]));
            cv.put("title", cl[2]);
            cv.put("start_time", Integer.parseInt(cl[3]));
            cv.put("end_time", Integer.parseInt(cl[4]));
            cv.put("tag", cl[5]);
            cv.put("heat_score", Integer.parseInt(cl[6]));
            cv.put("play_count", Integer.parseInt(cl[7]));
            cv.put("clip_url", cl[8]);
            cv.put("cover_url", cl[9]);
            cv.put("drama_title", cl[10]);
            cv.put("drama_cover_url", cl[11]);
            cv.put("drama_episode_count", Integer.parseInt(cl[12]));
            db.insert("highlight_clips", null, cv);
        }

        // 用户勋章
        String[][] medals = {
            {"1", "FIRST_LOGIN", "初来乍到", "首次登录短剧TV", "2024-01-01T00:00:00"},
            {"1", "FIRST_WATCH", "追剧新手", "观看第一个短剧", "2024-01-02T00:00:00"},
            {"1", "COLLECTOR", "收藏达人", "收藏3部短剧", "2024-01-05T00:00:00"},
            {"1", "COMMENTATOR", "评论家", "发表5条评论", "2024-01-10T00:00:00"},
        };
        for (String[] m : medals) {
            ContentValues mv = new ContentValues();
            mv.put("user_id", Integer.parseInt(m[0]));
            mv.put("medal_type", m[1]);
            mv.put("medal_name", m[2]);
            mv.put("description", m[3]);
            mv.put("earned_at", m[4]);
            db.insert("user_medals", null, mv);
        }

        // 彩蛋目录
        String[][] eggs = {
            {"1", "1", "古墓密道", "北派寻宝笔记隐藏密道"},
            {"2", "1", "神秘符文", "北派寻宝笔记神秘符文"},
            {"3", "2", "纨绔密室", "天下第一纨绔隐藏密室"},
            {"4", "2", "绝世武功", "天下第一纨绔绝世武功秘籍"},
            {"5", "3", "太奶奶的日记", "十八岁太奶奶驾到隐藏日记"},
            {"6", "3", "穿越密码", "十八岁太奶奶驾到穿越密码"},
        };
        for (String[] e : eggs) {
            ContentValues ev = new ContentValues();
            ev.put("user_id", 1);
            ev.put("egg_id", Integer.parseInt(e[0]));
            ev.put("drama_id", Integer.parseInt(e[1]));
            ev.put("egg_name", e[2]);
            ev.put("collected_at", "2024-01-" + (5 + Integer.parseInt(e[0])) + "T12:00:00");
            db.insert("egg_collection", null, ev);
        }

        // 积分历史
        String[][] pointsHist = {
            {"1", "10", "每日签到", "2024-01-01T08:00:00"},
            {"1", "20", "观看短剧奖励", "2024-01-02T10:00:00"},
            {"1", "15", "回答问题正确", "2024-01-03T14:00:00"},
            {"1", "5", "收藏短剧", "2024-01-05T16:00:00"},
            {"1", "10", "发表评论", "2024-01-10T20:00:00"},
            {"1", "-5", "购买提示", "2024-01-12T11:00:00"},
        };
        for (String[] p : pointsHist) {
            ContentValues pv = new ContentValues();
            pv.put("user_id", Integer.parseInt(p[0]));
            pv.put("amount", Integer.parseInt(p[1]));
            pv.put("reason", p[2]);
            pv.put("created_at", p[3]);
            db.insert("points_history", null, pv);
        }

        // 观看历史
        String[][] history = {
            {"1", "1", "5", "120000", "2024-01-15T20:00:00"},
            {"1", "2", "3", "80000", "2024-01-14T19:00:00"},
            {"1", "3", "1", "45000", "2024-01-13T21:00:00"},
        };
        for (String[] h : history) {
            ContentValues hv = new ContentValues();
            hv.put("user_id", Integer.parseInt(h[0]));
            hv.put("drama_id", Integer.parseInt(h[1]));
            hv.put("episode_number", Integer.parseInt(h[2]));
            hv.put("position_ms", Integer.parseInt(h[3]));
            hv.put("last_watched_at", h[4]);
            db.insert("watch_history", null, hv);
        }
    }

    private void insertDrama(SQLiteDatabase db, int id, String title, String desc, String cover, String cat, int eps, double rating, int views, int hot, int isNew, String status) {
        ContentValues v = new ContentValues();
        v.put("id", id); v.put("title", title); v.put("description", desc);
        v.put("cover_url", cover); v.put("category", cat); v.put("total_episodes", eps);
        v.put("rating", rating); v.put("view_count", views);
        v.put("is_hot", hot); v.put("is_new", isNew); v.put("status", status);
        db.insert("dramas", null, v);
    }

    public List<Map<String, Object>> query(String table, String[] columns, String selection, String[] args, String orderBy, int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(table, columns, selection, args, null, null, orderBy, limit > 0 ? String.valueOf(limit) : null);
        try {
            while (c.moveToNext()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 0; i < c.getColumnCount(); i++) {
                    try {
                        int type = c.getType(i);
                        if (type == Cursor.FIELD_TYPE_INTEGER) row.put(c.getColumnName(i), c.getLong(i));
                        else if (type == Cursor.FIELD_TYPE_FLOAT) row.put(c.getColumnName(i), c.getDouble(i));
                        else if (type == Cursor.FIELD_TYPE_NULL) row.put(c.getColumnName(i), null);
                        else row.put(c.getColumnName(i), c.getString(i));
                    } catch (Exception e) { /* skip */ }
                }
                list.add(row);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public Map<String, Object> queryOne(String table, String[] columns, String selection, String[] args) {
        List<Map<String, Object>> list = query(table, columns, selection, args, null, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Map<String, Object>> rawQuery(String sql, String[] args) {
        List<Map<String, Object>> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 0; i < c.getColumnCount(); i++) {
                    try {
                        int type = c.getType(i);
                        if (type == Cursor.FIELD_TYPE_INTEGER) row.put(c.getColumnName(i), c.getLong(i));
                        else if (type == Cursor.FIELD_TYPE_FLOAT) row.put(c.getColumnName(i), c.getDouble(i));
                        else if (type == Cursor.FIELD_TYPE_NULL) row.put(c.getColumnName(i), null);
                        else row.put(c.getColumnName(i), c.getString(i));
                    } catch (Exception e) { /* skip */ }
                }
                list.add(row);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public long insert(String table, ContentValues values) {
        return getWritableDatabase().insert(table, null, values);
    }

    public int update(String table, ContentValues values, String selection, String[] args) {
        return getWritableDatabase().update(table, values, selection, args);
    }

    public int delete(String table, String selection, String[] args) {
        return getWritableDatabase().delete(table, selection, args);
    }
}
