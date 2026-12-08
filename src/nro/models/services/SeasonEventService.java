package nro.models.services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import nro.models.boss.Boss;
import nro.models.boss.Boss_Manager.BossManager;
import nro.models.boss.Boss_Manager.ChristmasEventManager;
import nro.models.boss.Boss_Manager.HalloweenEventManager;
import nro.models.boss.Boss_Manager.HungVuongEventManager;
import nro.models.boss.Boss_Manager.LunarNewYearEventManager;
import nro.models.boss.Boss_Manager.TrungThuEventManager;
import nro.models.consts.ConstFont;
import nro.models.data.LocalManager;
import nro.models.item.Item;
import nro.models.map.ItemMap;
import nro.models.map.Zone;
import nro.models.map.service.ChangeMapService;
import nro.models.map.service.NpcService;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.server.Client;
import nro.models.server.ServerManager;
import nro.models.server.ServerNotify;
import nro.models.utils.Logger;
import nro.models.utils.LunarCalendar;
import nro.models.utils.Util;

/**
 * Sự kiện theo mùa (Tết, Valentine, 8/3, Cá tháng 4, Giỗ tổ, Hè, Trung Thu, Halloween, 20/11, Giáng sinh...).
 * Lịch, vật phẩm rơi, công thức đổi quà và đua top nằm trong các bảng season_event*, quà trong hộp
 * nằm ở item_box_reward. Sự kiện tự bật/tắt theo ngày (dương lịch hoặc âm lịch), admin bật/tắt tay
 * bằng lệnh "sukien". Tất cả nằm ở NPC Santa (Đảo Kamê, Đảo Guru, Vách núi đen).
 */
public class SeasonEventService implements Runnable {

    private static SeasonEventService instance;

    public static SeasonEventService gI() {
        if (instance == null) {
            instance = new SeasonEventService();
        }
        return instance;
    }

    // mã sự kiện đã đánh lại theo ngày (Dot141): 1 Halloween, 2 Nhà giáo 20/11, 3 Black Friday, 4 Giáng sinh; -1 = sự kiện đã xoá
    public static final int GIO_TO = -1;
    public static final int SUMMER = -1;
    public static final int TEACHERS_DAY = 2; // Nhà giáo Việt Nam 20/11
    public static final int SUMMER_1 = -1, SUMMER_2 = -1, SUMMER_3 = -1; // Sự kiện hè 2025 (đã xoá): Ẩm thực mùa hè / Vi vu bãi biển / Săn thú cưng (gộp Pokémon)

    // chỉ số menu ở NPC Santa
    public static final int MENU_LIST = 83000;
    public static final int MENU_EVENT = 83100; // + id sự kiện
    public static final int MENU_EXCHANGE = 84000; // + id công thức
    public static final int MENU_GROUP = 86000; // + id sự kiện * 50 + nhóm
    public static final int MENU_NPC = 97000; // menu sự kiện ở NPC khác Santa
    public static final int MENU_TEA = 97001; // Bà Hạt Mít: sấy nhanh Túi trà khô

    public static class Season {

        public int id;
        public String name, description;
        public boolean lunar, enabled;
        public int month, day, daysBefore, daysAfter;
        public int[][] bosses = new int[0][];
        public List<int[]> npcSpawns = new ArrayList<>(); // {npcTempId, mapId, x, y}; x = 0 tự chọn chỗ trống
        public List<int[]> mobSpawns = new ArrayList<>(); // {mobTempId, mapId, hp, respawnMinutes}
        public List<Drop> drops = new ArrayList<>();
        public List<Exchange> exchanges = new ArrayList<>();
        public List<String> groups = new ArrayList<>();
        public List<Top> tops = new ArrayList<>();
        public LocalDate start, end;
        public boolean sub; // sự kiện phụ: chỉ chạy khi admin bật tay, trong khoảng from - to (để trống = không giới hạn)
        public LocalDate from, to;
        volatile boolean active;
        final List<Boss> spawned = new CopyOnWriteArrayList<>();
    }

    public static class Drop {

        int itemId, itemTo, rate, qtyMin, qtyMax, dailyMax, needItem;
        boolean fromBoss;
        Set<Integer> mobs = new HashSet<>(), maps = new HashSet<>();
    }

    public static class Exchange {

        int id, gem, ruby, costPoint, rewardItem, rewardQty, rewardQtyMax, permRate, bonusItem, bonusRate, eventPoint, topId, topPoint;
        String name, group;
        int[][] need;
        int[] rewardDays, npcs;
        long gold;
        boolean openNow;
        Season season;
    }

    public static class Top {

        int id;
        String name;
        Season season;
        List<int[]> rewards = new ArrayList<>(); // {rankFrom, rankTo, itemId, qty, điểm tối thiểu (0 = không cần)}
        List<int[]> rewardDays = new ArrayList<>();
    }

    private final Map<Integer, Season> seasons = new LinkedHashMap<>();
    private final Map<Integer, Exchange> exchanges = new ConcurrentHashMap<>();
    private final Map<Integer, Top> tops = new ConcurrentHashMap<>();
    /** id sự kiện -> true bật tay / false tắt tay; không có = theo lịch */
    private final Map<Integer, Boolean> forced = new ConcurrentHashMap<>();
    /** số vật phẩm đã nhặt trong ngày: "playerId:itemId" */
    private final Map<String, Integer> daily = new ConcurrentHashMap<>();
    /** NPC sự kiện đang được đặt thêm vào bản đồ: "mapId:tempId" -> npc */
    private final Map<String, Npc> eventNpcs = new ConcurrentHashMap<>();
    /** quái to sự kiện đang được thả: "mapId:mobTempId" -> các con (mỗi khu một con) */
    private final Map<String, List<nro.models.mob.Mob>> eventMobs = new ConcurrentHashMap<>();
    private final Map<String, int[]> eventMobCfg = new ConcurrentHashMap<>();
    private volatile LocalDate dailyDate;
    private volatile LocalDate testDate;

    // ------------------------------------------------------------------ nạp dữ liệu
    public synchronized void load() {
        if (cooking.isEmpty()) {
            loadCook();
        }
        Map<Integer, Season> map = new LinkedHashMap<>();
        Map<Integer, Exchange> exMap = new LinkedHashMap<>();
        Map<Integer, Top> topMap = new LinkedHashMap<>();
        try (Connection con = LocalManager.getConnection()) {
            loadForced(con); // bật / tắt tay đã lưu
            try (PreparedStatement ps = con.prepareStatement("select * from season_event order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Season s = new Season();
                    s.id = rs.getInt("id");
                    s.name = rs.getString("name");
                    s.description = rs.getString("description");
                    s.lunar = rs.getInt("lunar") == 1;
                    s.month = rs.getInt("month");
                    s.day = rs.getInt("day");
                    s.daysBefore = rs.getInt("days_before");
                    s.daysAfter = rs.getInt("days_after");
                    s.enabled = rs.getInt("enabled") == 1;
                    s.bosses = parsePairs(rs.getString("bosses"));
                    try { // cột sự kiện phụ (Dot141); DB cũ chưa có thì bỏ qua
                        s.sub = rs.getInt("phu") == 1;
                        java.sql.Date fd = rs.getDate("start_at"), td = rs.getDate("end_at");
                        s.from = fd == null ? null : fd.toLocalDate();
                        s.to = td == null ? null : td.toLocalDate();
                    } catch (java.sql.SQLException ignored) {
                    }
                    map.put(s.id, s);
                }
            }
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_drop order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Season s = map.get(rs.getInt("event_id"));
                    Drop d = new Drop();
                    d.itemId = rs.getInt("item_id");
                    d.rate = rs.getInt("rate");
                    d.qtyMin = Math.max(1, rs.getInt("qty_min"));
                    d.qtyMax = Math.max(d.qtyMin, rs.getInt("qty_max"));
                    d.fromBoss = "boss".equals(rs.getString("source"));
                    d.dailyMax = rs.getInt("daily_max");
                    d.itemTo = rs.getInt("item_to");
                    d.needItem = rs.getInt("need_item");
                    d.mobs = parseSet(rs.getString("mobs"));
                    d.maps = parseSet(rs.getString("maps"));
                    if (s != null && validItem(d.itemId)) {
                        s.drops.add(d);
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_top order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Season s = map.get(rs.getInt("event_id"));
                    Top t = new Top();
                    t.id = rs.getInt("id");
                    t.name = rs.getString("name");
                    t.season = s;
                    if (s != null) {
                        s.tops.add(t);
                        topMap.put(t.id, t);
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_top_reward order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Top t = topMap.get(rs.getInt("top_id"));
                    int item = rs.getInt("item_id");
                    if (t != null && (item < 0 || validItem(item))) {
                        int minPoint = 0;
                        try {
                            minPoint = rs.getInt("min_point");
                        } catch (Exception noColumn) {
                        }
                        t.rewards.add(new int[]{rs.getInt("rank_from"), rs.getInt("rank_to"), item, Math.max(1, rs.getInt("qty")), minPoint});
                        t.rewardDays.add(parseInts(rs.getString("hsd_days")));
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_exchange order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Season s = map.get(rs.getInt("event_id"));
                    Exchange e = new Exchange();
                    e.id = rs.getInt("id");
                    e.name = rs.getString("name");
                    e.group = rs.getString("grp");
                    e.need = parsePairs(rs.getString("need"));
                    e.gold = rs.getLong("gold");
                    e.gem = rs.getInt("gem");
                    e.ruby = rs.getInt("ruby");
                    e.costPoint = rs.getInt("cost_point");
                    e.rewardItem = rs.getInt("reward_item");
                    e.rewardQty = Math.max(1, rs.getInt("reward_qty"));
                    e.rewardQtyMax = Math.max(e.rewardQty, rs.getInt("reward_qty_max"));
                    e.rewardDays = parseInts(rs.getString("reward_days"));
                    e.permRate = rs.getInt("perm_rate");
                    e.bonusItem = rs.getInt("bonus_item");
                    e.bonusRate = rs.getInt("bonus_rate");
                    e.openNow = rs.getInt("open_now") == 1;
                    e.eventPoint = rs.getInt("event_point");
                    e.topId = rs.getInt("top_id");
                    e.topPoint = rs.getInt("top_point");
                    e.npcs = parseInts(rs.getString("npc"));
                    e.season = s;
                    if (s != null && (e.openNow || validItem(e.rewardItem)) && (e.bonusItem <= 0 || validItem(e.bonusItem))) {
                        s.exchanges.add(e);
                        if (!s.groups.contains(e.group) && !isShopGroup(e.group) && !isPointGroup(e.group)) {
                            s.groups.add(e.group);
                        }
                        exMap.put(e.id, e);
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_npc order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Season s = map.get(rs.getInt("event_id"));
                    if (s != null) {
                        s.npcSpawns.add(new int[]{rs.getInt("npc_id"), rs.getInt("map_id"), rs.getInt("x"), rs.getInt("y")});
                    }
                }
            } catch (Exception e) {
                Logger.error("Không tải được season_event_npc: " + e.getMessage() + "\n");
            }
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_mob order by id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Season s = map.get(rs.getInt("event_id"));
                    if (s != null) {
                        s.mobSpawns.add(new int[]{rs.getInt("mob_id"), rs.getInt("map_id"), rs.getInt("hp"), rs.getInt("respawn_minutes")});
                    }
                }
            } catch (Exception e) {
                Logger.error("Không tải được season_event_mob: " + e.getMessage() + "\n");
            }
        } catch (Exception e) {
            Logger.error("Không tải được sự kiện theo mùa: " + e.getMessage() + "\n");
            return;
        }
        // giữ trạng thái đang chạy (boss đã gọi) của bản cũ khi nạp lại
        for (Season s : map.values()) {
            Season old = seasons.get(s.id);
            if (old != null) {
                s.active = old.active;
                s.start = old.start;
                s.end = old.end;
                s.spawned.addAll(old.spawned);
            }
        }
        for (Season old : seasons.values()) {
            if (!map.containsKey(old.id)) {
                removeBosses(old);
            }
        }
        seasons.clear();
        seasons.putAll(map);
        exchanges.clear();
        exchanges.putAll(exMap);
        tops.clear();
        tops.putAll(topMap);
        syncNpcs();
        syncMobs();
        Logger.success("Successfully loaded season event (" + seasons.size() + " sự kiện, " + exMap.size() + " công thức, " + topMap.size() + " đua top)\n");
    }

    private static boolean validItem(int id) {
        return id >= 0 && id < nro.models.server.Manager.ITEM_TEMPLATES.size()
                && !ItemService.gI().getTemplate(id).name.isEmpty();
    }

    /** "a:b,c:d" -> {{a,b},{c,d}} */
    private static int[][] parsePairs(String s) {
        List<int[]> list = new ArrayList<>();
        if (s != null) {
            for (String p : s.split(",")) {
                String[] kv = p.trim().split(":");
                if (kv.length == 2) {
                    try {
                        list.add(new int[]{Integer.parseInt(kv[0].trim()), Integer.parseInt(kv[1].trim())});
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return list.toArray(new int[0][]);
    }

    private static int[] parseInts(String s) {
        List<Integer> list = new ArrayList<>();
        if (s != null) {
            for (String p : s.split(",")) {
                try {
                    if (!p.isBlank()) {
                        list.add(Integer.parseInt(p.trim()));
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    private static Set<Integer> parseSet(String s) {
        Set<Integer> set = new HashSet<>();
        for (int v : parseInts(s)) {
            set.add(v);
        }
        return set;
    }

    // ------------------------------------------------------------------ lịch
    public LocalDate today() {
        return testDate != null ? testDate : LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    private static LocalDate anchor(Season s, int year) {
        return s.lunar ? LunarCalendar.toSolar(s.day, s.month, year) : LocalDate.of(year, s.month, s.day);
    }

    /** Khoảng ngày [bắt đầu, kết thúc] của đợt sự kiện chứa ngày d, hoặc null. */
    public static LocalDate[] window(Season s, LocalDate d) {
        for (int y = d.getYear() - 1; y <= d.getYear() + 1; y++) {
            try {
                LocalDate a = anchor(s, y);
                LocalDate from = a.minusDays(s.daysBefore), to = a.plusDays(s.daysAfter);
                if (!d.isBefore(from) && !d.isAfter(to)) {
                    return new LocalDate[]{from, to};
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /** Lần diễn ra tiếp theo (từ ngày d trở đi). */
    public static LocalDate[] next(Season s, LocalDate d) {
        LocalDate[] w = window(s, d);
        if (w != null) {
            return w;
        }
        for (int y = d.getYear() - 1; y <= d.getYear() + 1; y++) {
            try {
                LocalDate a = anchor(s, y);
                if (a.minusDays(s.daysBefore).isAfter(d)) {
                    return new LocalDate[]{a.minusDays(s.daysBefore), a.plusDays(s.daysAfter)};
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * Sự kiện được chạy (theo kiểu source V10: mỗi lúc chỉ 1 sự kiện):
     * - Config.properties có event.active=7 (hoặc 7,8...) thì chỉ các sự kiện đó được chạy, và chỉ trong lịch của chúng
     *   (hết lịch tự tắt; trước đây chạy mãi không xét ngày nên Halloween qua 19/11 vẫn chạy). Muốn chạy ngoài lịch thì bật tay trên panel.
     * - Để trống thì chạy theo lịch, nhưng chỉ 1 sự kiện: nếu nhiều đợt trùng ngày, đợt bắt đầu muộn nhất (mới nhất) được chạy.
     * - Bật / tắt tay trên panel hoặc lệnh admin luôn được ưu tiên.
     */
    /** Sự kiện chạy: bật tay luôn chạy, tắt tay không chạy, tự động thì chạy khi hôm nay nằm trong lịch diễn ra. */
    private Set<Integer> runSet(LocalDate d) {
        Set<Integer> run = new HashSet<>();
        for (Season s : seasons.values()) {
            Boolean f = forced.get(s.id);
            if (s.sub ? Boolean.TRUE.equals(f) && subWindow(s, d) != null : f != null ? f : s.enabled && window(s, d) != null) {
                run.add(s.id);
            }
        }
        return run;
    }

    /** event.active trong Config.properties (đọc lại mỗi lần cập nhật để sửa file không cần khởi động lại). */
    public static Set<Integer> configActive() {
        java.util.Properties p = new java.util.Properties();
        try (java.io.InputStream in = new java.io.FileInputStream("Config.properties")) {
            p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new HashSet<>();
        }
        return parseSet(p.getProperty("event.active", ""));
    }

    /** Danh sách sự kiện cho panel web. */
    public List<java.util.Map<String, Object>> panelList() {
        List<java.util.Map<String, Object>> out = new ArrayList<>();
        LocalDate d = today();
        for (Season s : seasons.values()) {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", s.id);
            m.put("name", s.name);
            m.put("enabled", s.enabled);
            m.put("active", s.active);
            Boolean f = forced.get(s.id);
            m.put("mode", f == null ? (s.enabled ? "tự động" : "chưa bật (bấm Tự động)") : f ? "bật tay" : "tắt tay");
            m.put("lunar", s.lunar);
            m.put("anchor", s.day + "/" + s.month + (s.lunar ? " âm lịch" : ""));
            LocalDate[] w = s.sub ? subWindow(s, d) : next(s, d);
            m.put("sub", s.sub);
            m.put("from", s.from == null ? "" : s.from.toString());
            m.put("to", s.to == null ? "" : s.to.toString());
            if (s.sub) {
                m.put("mode", Boolean.TRUE.equals(f) ? "bật tay" : "tắt (cần bật tay)");
            }
            m.put("window", s.sub ? (s.from == null ? "từ lúc bật" : s.from.toString()) + " → " + (s.to == null ? "khi tắt" : s.to.toString()) : w == null ? "" : w[0] + " → " + w[1]);
            m.put("drops", s.drops.size());
            m.put("exchanges", s.exchanges.size());
            m.put("tops", s.tops.size());
            m.put("_start", w == null || w[0] == null ? (s.sub && w != null ? d : LocalDate.MAX) : w[0]);
            out.add(m);
        }
        // theo ngày bắt đầu kỳ tới (đang diễn ra / sắp tới trước), sự kiện không có lịch để cuối
        out.sort(java.util.Comparator.comparing(m -> (LocalDate) m.get("_start")));
        out.forEach(m -> m.remove("_start"));
        return out;
    }

    /** Khoảng chạy của sự kiện phụ (from / to để trống = không giới hạn); null nếu hôm nay ngoài khoảng. */
    static LocalDate[] subWindow(Season s, LocalDate d) {
        if (s.from != null && d.isBefore(s.from) || s.to != null && d.isAfter(s.to)) {
            return null;
        }
        return new LocalDate[]{s.from, s.to};
    }

    /** Sự kiện phụ (Dot141, mã tự tăng nên nhận theo tên). */
    public static final String QUY_LAO_NAME = "Đua top tặng ngọc rồng Quy Lão", SPL10_NAME = "Nâng cấp Sao Pha Lê 10";

    public boolean isActiveName(String name) {
        for (Season s : seasons.values()) {
            if (s.active && name.equals(s.name)) {
                return true;
            }
        }
        return false;
    }

    /** Sự kiện Black Friday (thêm bằng Dot139Migration, mã tự tăng nên nhận theo tên). */
    public static final String BLACK_FRIDAY_NAME = "Black Friday";

    public boolean isBlackFriday() {
        for (Season s : seasons.values()) {
            if (s.active && BLACK_FRIDAY_NAME.equals(s.name)) {
                return true;
            }
        }
        return false;
    }

    public boolean isActive(int seasonId) {
        Season s = seasons.get(seasonId);
        return s != null && s.active;
    }

    public List<Season> activeSeasons() {
        List<Season> list = new ArrayList<>();
        for (Season s : seasons.values()) {
            if (s.active) {
                list.add(s);
            }
        }
        list.sort(java.util.Comparator.comparing((Season s) -> s.start, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))); // theo ngày bắt đầu
        return list;
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                update();
                nro.models.services.shenron.RongXuong.tick();
                nro.models.services.shenron.RongThanSieuCap.tick();
            } catch (Exception e) {
                Logger.error("Lỗi cập nhật sự kiện theo mùa: " + e.getMessage() + "\n");
            }
            try {
                Thread.sleep(30_000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    public synchronized void update() {
        LocalDate d = today();
        Set<Integer> runIds = runSet(d);
        for (Season s : seasons.values()) {
            LocalDate[] w = s.sub ? subWindow(s, d) : window(s, d);
            s.start = w != null ? w[0] : null;
            s.end = w != null ? w[1] : null;
            boolean run = runIds.contains(s.id);
            if (run && !s.active) {
                s.active = true;
                spawnBosses(s);
                Logger.success("Bắt đầu sự kiện " + s.name + "\n");
                ServerNotify.gI().notify("Sự kiện " + s.name + " đã bắt đầu! Gặp ông già Santa ở Đảo Kamê, Đảo Guru, Vách núi đen để tham gia.");
            } else if (!run && s.active) {
                s.active = false;
                removeBosses(s);
                Logger.success("Kết thúc sự kiện " + s.name + "\n");
                ServerNotify.gI().notify("Sự kiện " + s.name + " đã kết thúc. Hẹn gặp lại ở mùa sau!");
                // hết sự kiện thật (không phải admin thử ngày / tắt tay) thì tự chốt top
                if (testDate == null && !forced.containsKey(s.id)) {
                    for (Top t : s.tops) {
                        if (!closedTops.contains(t.id)) { // đã chốt sớm (15 ngày trước khi hết) thì không chốt lại
                            closeTop(t);
                        } // quà top chưa nhận giữ tới hạn chót nhận giải (CLAIM_DAYS ngày sau khi chốt), quá hạn mới xoá (dropExpiredRewards)
                    }
                    clearCounters(s);
                }
            }
        }
        // sự kiện phụ hết ngày kết thúc: tự tắt (đang bật tay thì chuyển tắt tay), Quy Lão thì tự chốt top phát quà
        // (kiểm tra cả lúc server tắt qua ngày kết thúc, không chỉ lúc đang chạy chuyển sang dừng)
        for (Season s : seasons.values()) {
            if (s.sub && testDate == null && s.to != null && d.isAfter(s.to) && Boolean.TRUE.equals(forced.get(s.id))) {
                forced.put(s.id, false);
                saveForced(s.id);
                Logger.success("Sự kiện phụ " + s.name + " hết hạn " + s.to + ": tự tắt\n");
                for (Top t : s.tops) {
                    if (!closedTops.contains(t.id)) {
                        closeTop(t); // quà nhận ở Chi Chi
                    }
                }
            }
        }
        closeHalloweenTopsOnce(d);
        if (testDate == null) {
            checkQuyLaoShopEnd();
        }
        refreshClosedTops();
        dropExpiredRewards();
        closeHiddenTops(d); // sau refresh: top đã chốt rồi thì không chốt lại (giữ ngày chốt, hạn nhận quà)
        if (testDate == null) {
            fixClosedDates();
        }
        closeTopsEarly(d);
        syncNpcs();
        syncMobs();
    }

    /** Sự kiện đang cấp shop đổi điểm Quy Lão: sự kiện đang chạy, bắt đầu sau cùng, có món đổi điểm; không tính Black Friday
     *  (bản chính thức: Black Friday chạy song song thì Quy Lão vẫn shop 20/11). null = không có shop (ẩn nút ở Quy Lão). */
    public Season quyLaoSeason() {
        Season pick = null;
        for (Season se : activeByStart()) {
            if (!BLACK_FRIDAY_NAME.equals(se.name) && se.exchanges.stream().anyMatch(e -> isPointGroup(e.group) && e.costPoint > 0)) {
                pick = se;
            }
        }
        return pick;
    }

    /** Shop Quy Lão kết thúc (sự kiện cấp shop hết hoặc đổi sang sự kiện khác): điểm sự kiện chưa dùng của mọi người về 0.
     *  Lưu sự kiện đang cấp shop trong DB nên server tắt đúng lúc hết sự kiện vẫn reset ở lần bật sau. */
    private void checkQuyLaoShopEnd() {
        Season q = quyLaoSeason();
        String now = q == null ? "" : String.valueOf(q.id);
        try (Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists season_event_kv (k varchar(64) primary key, v varchar(255) not null)");
            String old = null;
            try (ResultSet rs = st.executeQuery("select v from season_event_kv where k = 'quylao_shop'")) {
                if (rs.next()) {
                    old = rs.getString(1);
                }
            }
            if (now.equals(old)) {
                return;
            }
            if (old != null && !old.isEmpty()) {
                Season prev = seasons.get(Integer.parseInt(old));
                if (seasons.isEmpty() || (prev != null && forced.containsKey(prev.id))) {
                    return; // chưa nạp sự kiện / admin tắt bật tay: không reset điểm
                }
                int n = st.executeUpdate("update player set event_point = 0 where event_point <> 0");
                for (Player pl : Client.gI().getPlayers()) {
                    if (pl != null && pl.event != null) {
                        pl.event.setEventPoint(0);
                    }
                }
                Logger.success("Hết shop Quy Lão " + (prev != null ? prev.name : old) + ": reset điểm sự kiện (" + n + " nhân vật)\n");
            }
            st.executeUpdate("replace into season_event_kv (k, v) values ('quylao_shop', '" + now + "')");
        } catch (Exception e) {
            Logger.error("Không kiểm tra được shop Quy Lão: " + e.getMessage() + "\n");
        }
    }

    /** Qua hạn chót nhận giải (CLAIM_DAYS ngày sau khi chốt top) mà chưa nhận: xoá quà. */
    private void dropExpiredRewards() {
        try (Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            ensureRewardItemTable(con);
            int n = st.executeUpdate("delete from season_event_reward_pending where datediff(now(), created_at) >= " + CLAIM_DAYS + "");
            n += st.executeUpdate("delete from season_event_reward_item where datediff(now(), created_at) >= " + CLAIM_DAYS + "");
            if (n > 0) {
                Logger.success("Xoá " + n + " quà đua top quá hạn nhận\n");
            }
        } catch (Exception e) {
            Logger.error("Không xoá được quà top quá hạn: " + e.getMessage() + "\n");
        }
    }

    /** Đua top chỉ tính đến TOP_END_BEFORE ngày trước khi hết sự kiện (sự kiện ngắn hơn thì tính đến hết sự kiện). */
    public static final int TOP_END_BEFORE = 15;

    /** Ngày cuối cùng còn tính điểm đua top của sự kiện (null = chưa biết, vd bật tay ngoài lịch). */
    public static LocalDate topEnd(Season s) {
        if (s == null || s.end == null) {
            return null;
        }
        LocalDate e = s.end.minusDays(TOP_END_BEFORE);
        return s.start != null && e.isBefore(s.start) ? s.end : e;
    }

    private void closeTopsEarly(LocalDate d) {
        if (testDate != null) {
            return;
        }
        for (Season s : seasons.values()) {
            LocalDate te = s.active ? topEnd(s) : null;
            if (te == null || !d.isAfter(te) || te.equals(s.end)) {
                continue;
            }
            for (Top t : s.tops) {
                if (!closedTops.contains(t.id)) {
                    closeTop(t);
                    closedTops.add(t.id);
                }
            }
        }
    }

    /** Đua top đang mở mà đã chốt sớm (vd Halloween chốt 19/11 khi sự kiện còn bật tay): không hiện ở "Top", không cộng điểm nữa. */
    private final Set<Integer> closedTops = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private void refreshClosedTops() {
        Set<Integer> now = new HashSet<>();
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement("select top_id, closed_at from season_event_top_closed"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Top t = tops.get(rs.getInt(1));
                if (t != null && t.season != null && t.season.active && t.season.start != null
                        && !rs.getTimestamp(2).toLocalDateTime().toLocalDate().isBefore(t.season.start)) {
                    now.add(t.id);
                }
            }
        } catch (Exception ignored) {
        }
        closedTops.retainAll(now);
        closedTops.addAll(now);
    }

    /** Đua top kết thúc (tự chốt) từ ngày ghi kèm như bản chính thức (04/12: Hộp quà 20-11 / VIP / Giấy tốt nghiệp).
     *  Top đã kết thúc vẫn hiện ở Chi Chi (Top 100, Xem điểm, nhận giải) trong hạn nhận giải, trừ HIDDEN_TOPS.
     *  05/12: Hộp quà Black Friday. Quà chưa nhận chỉ xoá khi qua hạn chót nhận giải. */
    private static final Map<Integer, LocalDate> CLOSE_TOPS_AT = Map.of(801, LocalDate.of(2026, 12, 4), 803, LocalDate.of(2026, 12, 4),
            805, LocalDate.of(2026, 12, 4), 2201, LocalDate.of(2026, 12, 5));
    /** Ẩn hẳn khỏi Chi Chi (bản chính thức 04/12: Hộp quà 20-11, Giấy tốt nghiệp); quà chưa nhận lấy ở nút "Nhận thưởng Sự kiện Đua Top". */
    private static final Map<Integer, LocalDate> HIDDEN_TOPS = Map.of(801, LocalDate.of(2026, 12, 4), 805, LocalDate.of(2026, 12, 4));

    /** Ngày chốt top theo bản chính thức (ảnh 05/12: Black Friday còn 6 ngày nhận giải, Hộp quà 20-11 VIP 2 ngày, Giao 7 viên ngọc rồng 5 ngày):
     *  hạn chót nhận = ngày chốt + CLAIM_DAYS, quà chưa nhận theo cùng hạn. */
    private static final Map<Integer, LocalDate> CLOSED_AT_FIX = Map.of(2201, LocalDate.of(2026, 12, 4), 803, LocalDate.of(2026, 11, 30),
            802, LocalDate.of(2026, 12, 3));

    /** Các mốc ngày ở trên chỉ cho mùa 2026 (mã top dùng lại mỗi năm): chỉ áp trong 30 ngày kể từ mốc. */
    private static boolean inWindow(LocalDate d, LocalDate from) {
        return from != null && !d.isBefore(from) && d.isBefore(from.plusDays(30));
    }

    private boolean hiddenTop(Top t) {
        return inWindow(today(), HIDDEN_TOPS.get(t.id));
    }

    private void fixClosedDates() {
        try (Connection con = LocalManager.getConnection()) {
            ensureRewardItemTable(con);
            for (Map.Entry<Integer, LocalDate> e : CLOSED_AT_FIX.entrySet()) {
                java.sql.Timestamp at = java.sql.Timestamp.valueOf(e.getValue().atStartOfDay());
                java.sql.Timestamp lo = java.sql.Timestamp.valueOf(e.getValue().minusDays(10).atStartOfDay());
                java.sql.Timestamp hi = java.sql.Timestamp.valueOf(e.getValue().plusDays(10).atStartOfDay());
                for (String sql : new String[]{"update season_event_top_closed set closed_at = ? where top_id = ? and closed_at <> ? and closed_at between ? and ?",
                    "update season_event_reward_pending set created_at = ? where top_id = ? and created_at <> ? and created_at between ? and ?",
                    "update season_event_reward_item set created_at = ? where top_id = ? and created_at <> ? and created_at between ? and ?"}) {
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setTimestamp(1, at);
                        ps.setInt(2, e.getKey());
                        ps.setTimestamp(3, at);
                        ps.setTimestamp(4, lo);
                        ps.setTimestamp(5, hi);
                        ps.executeUpdate();
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Không chỉnh được ngày chốt top: " + e.getMessage() + "\n");
        }
    }

    private void closeHiddenTops(LocalDate d) {
        if (testDate != null) {
            return;
        }
        for (Map.Entry<Integer, LocalDate> e : CLOSE_TOPS_AT.entrySet()) {
            Top t = tops.get(e.getKey());
            if (t != null && t.season != null && t.season.active && inWindow(d, e.getValue()) && !closedTops.contains(t.id)) {
                closeTop(t);
                closedTops.add(t.id);
            }
        }
    }

    /** Anh yêu cầu: chốt đua top Halloween ngày 19/11/2026 (Halloween vẫn chạy song song 20/11, top chuyển sang 20/11). */
    private void closeHalloweenTopsOnce(LocalDate d) {
        if (testDate != null || d.isBefore(LocalDate.of(2026, 11, 19))) {
            return;
        }
        try (Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            try (ResultSet rs = st.executeQuery("select 1 from server_migration where name = 'close_halloween_top_1119'")) {
                if (rs.next()) {
                    return;
                }
            }
            st.executeUpdate("insert into server_migration (name) values ('close_halloween_top_1119')");
        } catch (Exception e) {
            return;
        }
        Season h = seasons.get(HALLOWEEN);
        if (h != null) {
            for (Top t : h.tops) {
                closeTop(t);
                closedTops.add(t.id);
            }
        }
    }

    // ------------------------------------------------------------------ quái to sự kiện
    /** Thả / thu quái to (Voi Chín Ngà, Gà Chín Cựa...) theo sự kiện đang chạy; hồi sinh con đã chết sau vài phút. */
    private synchronized void syncMobs() {
        Map<String, int[]> want = new LinkedHashMap<>();
        for (Season s : seasons.values()) {
            if (s.active) {
                for (int[] m : s.mobSpawns) {
                    want.putIfAbsent(m[1] + ":" + m[0], m);
                }
            }
        }
        for (Map.Entry<String, List<nro.models.mob.Mob>> en : eventMobs.entrySet()) {
            if (!want.containsKey(en.getKey())) {
                for (nro.models.mob.Mob m : en.getValue()) {
                    synchronized (m.zone) {
                        m.zone.mobs.remove(m);
                    }
                }
                eventMobs.remove(en.getKey());
                eventMobCfg.remove(en.getKey());
            }
        }
        for (Map.Entry<String, int[]> en : want.entrySet()) {
            int[] cfg = en.getValue();
            eventMobCfg.put(en.getKey(), cfg);
            List<nro.models.mob.Mob> list = eventMobs.get(en.getKey());
            if (list != null) {
                long respawn = Math.max(1, cfg[3]) * 60_000L;
                for (nro.models.mob.Mob m : list) {
                    if (m.isDie() && Util.canDoWithTime(m.lastTimeDie, respawn)) {
                        m.hoiSinh();
                        m.sendMobHoiSinh();
                    }
                }
                continue;
            }
            nro.models.map.Map map = nro.models.map.service.MapService.gI().getMapById(cfg[1]);
            nro.models.player_system.Template.MobTemplate temp = nro.models.server.Manager.getMobTemplateByTemp(cfg[0]);
            if (map == null || temp == null) {
                continue;
            }
            list = new ArrayList<>();
            for (Zone z : map.zones) {
                try {
                    nro.models.mob.Mob m = createBigMob(z, cfg[0], cfg[2], freeMobX(map, list.size()), temp);
                    list.add(m);
                } catch (Exception e) {
                    Logger.error("Không thả được quái sự kiện " + cfg[0] + " ở map " + cfg[1] + ": " + e.getMessage() + "\n");
                }
            }
            eventMobs.put(en.getKey(), list);
        }
    }

    /** Tạo một quái (to) trong khu z và thêm vào khu. */
    public static nro.models.mob.Mob createBigMob(Zone z, int tempId, int hp, int x, nro.models.player_system.Template.MobTemplate temp) {
        if (temp == null) {
            temp = nro.models.server.Manager.getMobTemplateByTemp(tempId);
        }
        nro.models.mob.Mob base = new nro.models.mob.Mob();
        base.id = z.mobs.size();
        base.tempId = tempId;
        base.level = 1;
        base.point.setHpFull(hp);
        base.point.sethp(hp);
        base.location.x = x;
        base.location.y = groundY(z.map, x);
        base.pDame = temp.percentDame;
        base.pTiemNang = temp.percentTiemNang;
        base.type = temp.type;
        base.setTiemNang();
        nro.models.mob.Mob m = switch (tempId) {
            case nro.models.consts.ConstMob.VOI_CHIN_NGA -> new nro.models.mob_bigboss.VoiChinNga(base);
            case nro.models.consts.ConstMob.GA_CHIN_CUA -> new nro.models.mob_bigboss.GaChinCua(base);
            case nro.models.consts.ConstMob.NGUA_CHIN_LMAO -> new nro.models.mob_bigboss.NguaChinLmao(base);
            default -> new nro.models.mob.Mob(base);
        };
        m.zone = z;
        synchronized (z) {
            z.mobs.add(m);
        }
        return m;
    }

    private static int freeMobX(nro.models.map.Map m, int i) {
        return Math.max(150, Math.min(m.mapWidth - 150, m.mapWidth / 3 + (i % 2) * m.mapWidth / 3));
    }

    // ------------------------------------------------------------------ npc
    /** Đặt / gỡ NPC sự kiện trên các bản đồ cho khớp với các sự kiện đang chạy. */
    private synchronized void syncNpcs() {
        Map<String, int[]> want = new LinkedHashMap<>();
        for (Season s : seasons.values()) {
            if (s.active) {
                for (int[] n : s.npcSpawns) {
                    want.putIfAbsent(n[1] + ":" + n[0], n);
                }
            }
        }
        for (Map.Entry<String, Npc> en : eventNpcs.entrySet()) {
            if (!want.containsKey(en.getKey())) {
                Npc npc = en.getValue();
                if (npc.map != null) {
                    npc.map.npcs.remove(npc);
                }
                nro.models.server.Manager.NPCS.remove(npc);
                eventNpcs.remove(en.getKey());
            }
        }
        for (Map.Entry<String, int[]> en : want.entrySet()) {
            if (eventNpcs.containsKey(en.getKey())) {
                continue;
            }
            int[] n = en.getValue();
            nro.models.map.Map m = nro.models.map.service.MapService.gI().getMapById(n[1]);
            if (m == null || m.npcs.stream().anyMatch(x -> x.tempId == n[0])) {
                continue; // bản đồ đã có sẵn NPC này
            }
            try {
                int x = n[2] > 0 ? n[2] : freeX(m);
                int y = n[3] > 0 ? n[3] : groundY(m, x);
                Npc npc = n[0] == nro.models.consts.ConstNpc.SANTA || n[0] == nro.models.consts.ConstNpc.HUNG_VUONG
                        || n[0] == nro.models.consts.ConstNpc.HOA_HONG
                        || n[0] == nro.models.consts.ConstNpc.DUONG_TANG
                        ? nro.models.npc.NpcFactory.createNPC(m.mapId, 1, x, y, n[0])
                        : new EventNpc(m.mapId, x, y, n[0]);
                if (npc != null) {
                    npc.map = m;
                    m.npcs.add(npc);
                    eventNpcs.put(en.getKey(), npc);
                    if (npc instanceof nro.models.event.HoaHong h) {
                        h.doiCho(); // cây hoa hồng mọc ngẫu nhiên ở các map, mỗi lần tỉa xong lại đổi chỗ
                    }
                }
            } catch (Exception e) {
                Logger.error("Không đặt được NPC sự kiện " + n[0] + " ở map " + n[1] + ": " + e.getMessage() + "\n");
            }
        }
    }

    /** Chỗ trống gần giữa bản đồ, cách các NPC khác ít nhất 70px. */
    private static int freeX(nro.models.map.Map m) {
        int mid = m.mapWidth / 2;
        for (int d = 0; d < m.mapWidth; d += 40) {
            for (int x : new int[]{mid + d, mid - d}) {
                if (x >= 100 && x <= m.mapWidth - 100 && m.npcs.stream().allMatch(o -> Math.abs(o.cx - x) >= 70)
                        && Math.abs(groundY(m, x) - groundY(m, x - 30)) < 24 && Math.abs(groundY(m, x) - groundY(m, x + 30)) < 24) {
                    return x;
                }
            }
        }
        return mid;
    }

    private static int groundY(nro.models.map.Map m, int x) {
        return m.yPhysicInTop(x, 24);
    }

    /** NPC đặt thêm khi có sự kiện: chỉ mở các mục sự kiện của NPC đó. */
    private static class EventNpc extends Npc {

        EventNpc(int mapId, int cx, int cy, int tempId) {
            super(mapId, 1, cx, cy, tempId, nro.models.server.Manager.NPC_TEMPLATES.get(tempId).avatar);
        }

        @Override
        public void openBaseMenu(Player player) {
            if (canOpenNpc(player)) {
                if (gI().npcExchanges(tempId).isEmpty()) {
                    createOtherMenu(player, nro.models.consts.ConstNpc.IGNORE_MENU, "Sự kiện đã kết thúc", "Đóng");
                } else {
                    gI().openNpcEvent(this, player);
                }
            }
        }

        @Override
        public void confirmMenu(Player player, int select) {
            // các menu sự kiện đã được SeasonEventService.npcSelect xử lý trước
        }
    }

    // ------------------------------------------------------------------ boss
    private void spawnBosses(Season s) {
        for (int[] b : s.bosses) {
            for (int i = 0; i < b[1]; i++) {
                try {
                    Boss boss = BossManager.gI().createBoss(b[0]);
                    if (boss != null) {
                        s.spawned.add(boss);
                    }
                } catch (Exception e) {
                    Logger.error("Không gọi được boss sự kiện " + b[0] + ": " + e.getMessage() + "\n");
                }
            }
        }
    }

    private void removeBosses(Season s) {
        BossManager[] managers = {BossManager.gI(), LunarNewYearEventManager.gI(), HungVuongEventManager.gI(),
            TrungThuEventManager.gI(), HalloweenEventManager.gI(), ChristmasEventManager.gI()};
        for (Boss boss : s.spawned) {
            for (BossManager m : managers) {
                m.removeBoss(boss);
            }
            try {
                if (boss.zone != null) {
                    ChangeMapService.gI().exitMap(boss);
                }
            } catch (Exception ignored) {
            }
        }
        s.spawned.clear();
    }

    // ------------------------------------------------------------------ vật phẩm rơi
    /**
     * Khuyến mãi x3 sự kiện hè 2025 (theo diễn đàn), chỉ khi đợt đó đang chạy:
     * nạp x3: 00:05 07/06 - 23:55 08/06, 00:05 12/07 - 23:55 13/07, 00:05 16/08 - 23:55 17/08;
     * tiềm năng x3: như trên, riêng Hè 2 đến 23:55 14/07.
     */
    public boolean summerPromo(boolean tiemNang) {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        int[][] w = {{SUMMER_1, 6, 7, 6, 8}, {SUMMER_2, 7, 12, 7, tiemNang ? 14 : 13}, {SUMMER_3, 8, 16, 8, 17}};
        for (int[] x : w) {
            java.time.LocalDateTime from = java.time.LocalDateTime.of(now.getYear(), x[1], x[2], 0, 5);
            java.time.LocalDateTime to = java.time.LocalDateTime.of(now.getYear(), x[3], x[4], 23, 55);
            if (isActive(x[0]) && !now.isBefore(from) && !now.isAfter(to)) {
                return true;
            }
        }
        // 20/11 (diễn đàn): x3 TNSM đến hết 22/11; x3 thẻ nạp 00:05 21/11 - 23:59 22/11
        java.time.LocalDateTime from = java.time.LocalDateTime.of(now.getYear(), 11, tiemNang ? 15 : 21, 0, 5);
        java.time.LocalDateTime to = java.time.LocalDateTime.of(now.getYear(), 11, 22, 23, 59, 59);
        return isActive(TEACHERS_DAY) && !now.isBefore(from) && !now.isAfter(to);
    }

    /** Giới hạn theo ngày cho quà ngoài bảng rơi (nhiệm vụ hằng ngày, đăng nhập...): trả về số được nhận hôm nay (0 = đã đủ). */
    public int takeDaily(Player pl, String key, int max, int qty) {
        LocalDate t = today();
        if (!t.equals(dailyDate)) {
            daily.clear();
            dailyDate = t;
        }
        String k = pl.id + ":" + key;
        int got = daily.getOrDefault(k, 0);
        int n = Math.max(0, Math.min(qty, max - got));
        if (n > 0) {
            daily.put(k, got + n);
        }
        return n;
    }

    /** Trả về số lượng được nhặt sau khi trừ giới hạn ngày (0 = đã đủ hôm nay). */
    private int takeDaily(Player pl, Drop d, int qty) {
        if (d.dailyMax <= 0) {
            return qty;
        }
        LocalDate t = today();
        if (!t.equals(dailyDate)) {
            daily.clear();
            dailyDate = t;
        }
        String key = pl.id + ":" + d.itemId;
        int got = daily.getOrDefault(key, 0);
        int n = Math.min(qty, d.dailyMax - got);
        if (n > 0) {
            daily.put(key, got + n);
        }
        return Math.max(0, n);
    }

    private boolean matches(Drop d, Player pl, int mobTemp) {
        if (!d.mobs.isEmpty() && !d.mobs.contains(mobTemp)) {
            return false;
        }
        return d.maps.isEmpty() || (pl.zone != null && d.maps.contains(pl.zone.map.mapId));
    }

    /** item_id..item_to: rơi ngẫu nhiên 1 món trong khoảng (vd Bí ngô 1-7 sao). */
    /** option 206 / 207: tăng tỉ lệ rơi vật phẩm sự kiện theo % */
    private static int rareRate(int rate, int bonus) {
        return bonus > 0 ? (int) Math.min(10000, (long) rate * (100 + bonus) / 100) : rate;
    }

    private static int pickItem(Drop d) {
        return d.itemTo > d.itemId ? Util.nextInt(d.itemId, d.itemTo) : d.itemId;
    }

    /** Vật phẩm cần mang theo để được rơi (vd Giỏ đựng ngọc bí), mất 1 cái mỗi lần rơi. */
    private boolean useNeed(Player pl, Drop d, int qty) {
        if (d.needItem <= 0) {
            return true;
        }
        Item need = InventoryService.gI().findItemBag(pl, d.needItem);
        if (need == null) {
            daily.computeIfPresent(pl.id + ":" + d.itemId, (k, v) -> Math.max(0, v - qty)); // không rơi thì không tính vào giới hạn ngày
            Service.gI().sendThongBao(pl, "Cần có " + ItemService.gI().getTemplate(d.needItem).name + " để nhặt " + ItemService.gI().getTemplate(d.itemId).name);
            return false;
        }
        InventoryService.gI().subQuantityItemsBag(pl, need, 1);
        InventoryService.gI().sendItemBags(pl);
        return true;
    }

    /** Vật phẩm sự kiện rơi khi đánh quái. */
    public void addMobDrops(List<ItemMap> list, Player pl, Zone zone, int x, int y, int mobTemp) {
        if (pl == null || !pl.isPl()) {
            return;
        }
        for (Season s : seasons.values()) {
            if (!s.active) {
                continue;
            }
            for (Drop d : s.drops) {
                if (!d.fromBoss && matches(d, pl, mobTemp) && Util.isTrue(rareRate(d.rate, pl.nPoint.tlRareMob), 10000)) {
                    int qty = takeDaily(pl, d, Util.nextInt(d.qtyMin, d.qtyMax));
                    if (qty > 0 && useNeed(pl, d, qty)) {
                        list.add(new ItemMap(zone, pickItem(d), qty, x, y, pl.id));
                    }
                }
            }
        }
    }

    /** 20/11: hạ siêu quái có cơ hội rơi 1 - 3 Nia tre (chung giới hạn 999 / ngày với Nia tre rơi từ quái phó bản). */
    public void addSieuQuaiDrop(List<ItemMap> list, Player pl, Zone zone, int x, int y) {
        if (pl == null || !pl.isPl() || !isActive(TEACHERS_DAY) || !Util.isTrue(50, 100)) {
            return;
        }
        int qty = takeDaily(pl, "1365", 999, Util.nextInt(1, 3));
        if (qty > 0) {
            list.add(new ItemMap(zone, 1365, qty, x, y, pl.id));
        }
    }

    /** Vật phẩm sự kiện rơi khi hạ boss (mọi boss, hoặc boss có id trong cột mobs). */
    public void onBossKilled(Boss boss, Player pl) {
        if (pl == null || boss == null || boss.zone == null || !pl.isPl()) {
            return;
        }
        if (isActive(SUMMER_3) && (boss.id == nro.models.boss.BossID.XEN_HE || boss.id <= nro.models.boss.BossID.XEN_BO_HUNG && boss.id >= nro.models.boss.BossID.XEN_CON_7)
                && Util.isTrue(10, 100)) { // hè 3: boss Xên bọ hung / Siêu bọ hung / Xên con rơi set kích hoạt Gohan
            int temp = ItemService.gI().randTempItemKichHoat(pl.gender);
            int x = boss.location.x + Util.nextInt(-20, 20);
            ItemMap it = new ItemMap(boss.zone, temp, 1, x, boss.zone.map.yPhysicInTop(x, boss.location.y - 24), pl.id);
            List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop((short) temp);
            if (!ops.isEmpty()) {
                it.options = ops;
            }
            it.options.add(new Item.ItemOption(233, 0));
            it.options.add(new Item.ItemOption(234, 0));
            it.options.add(new Item.ItemOption(30, 0));
            Service.gI().dropItemMap(boss.zone, it);
        }
        for (Season s : seasons.values()) {
            if (!s.active) {
                continue;
            }
            for (Drop d : s.drops) {
                int rate = rareRate(d.rate, pl.nPoint.tlRareBoss);
                if (d.itemId >= 702 && d.itemId <= 708 && pl.mayDoNrskUntil > System.currentTimeMillis()) {
                    rate = Math.min(10000, rate * 2); // Máy dò Ngọc rồng sự kiện: x2 tỉ lệ rơi Bí ngô 1-7 sao
                }
                if (d.fromBoss && matches(d, pl, (int) boss.id) && Util.isTrue(rate, 10000)) {
                    int qty = takeDaily(pl, d, Util.nextInt(d.qtyMin, d.qtyMax));
                    if (qty <= 0) {
                        continue;
                    }
                    if (d.needItem > 0 && InventoryService.gI().findItemBag(pl, d.needItem) == null) { // cần giỏ mới rơi, giỏ chỉ mất khi nhặt (Zone.pickItem)
                        daily.computeIfPresent(pl.id + ":" + d.itemId, (k, v) -> Math.max(0, v - qty));
                        Service.gI().sendThongBao(pl, "Cần có " + ItemService.gI().getTemplate(d.needItem).name + " để nhặt " + ItemService.gI().getTemplate(d.itemId).name);
                        continue;
                    }
                    int x = boss.location.x + Util.nextInt(-20, 20);
                    ItemMap it = new ItemMap(boss.zone, pickItem(d), qty, x,
                            boss.zone.map.yPhysicInTop(x, boss.location.y - 24), pl.id);
                    it.needItem = d.needItem;
                    Service.gI().dropItemMap(boss.zone, it);
                }
            }
        }
    }

    /** Boss Halloween Ma trơi / Dơi / Bí ma: rơi CT Lý Tiểu Nương Bikini hoặc Pet Đầu Quỷ, hạn 7-15 ngày, có tỉ lệ vĩnh viễn. */
    public static void dropHalloweenRare(Boss boss, Player pl) {
        if (boss == null || boss.zone == null || pl == null || !pl.isPl() || !Util.isTrue(HLW_RARE_RATE, 100)) {
            return;
        }
        int id = Util.isTrue(50, 100) ? 1512 : 2114;
        int days = Util.isTrue(HLW_PERM_RATE, 100) ? 0 : Util.nextInt(7, 15);
        Item item = noTrade(Event2026Service.gI().createItem(id, 1, days));
        int x = boss.location.x + Util.nextInt(-20, 20);
        ItemMap it = new ItemMap(boss.zone, id, 1, x, boss.zone.map.yPhysicInTop(x, boss.location.y - 24), pl.id);
        it.options = item.itemOptions;
        Service.gI().dropItemMap(boss.zone, it);
    }

    /** % hạ boss Ma trơi / Dơi / Bí ma rơi CT Lý Tiểu Nương Bikini hoặc Pet Đầu Quỷ; % trong số đó là vĩnh viễn. */
    static final int HLW_RARE_RATE = 20, HLW_PERM_RATE = 5;

    // ------------------------------------------------------------------ NPC
    public boolean hasActive() {
        return !activeSeasons().isEmpty();
    }

    public String menuLabel() {
        List<Season> list = activeSeasons();
        return list.size() == 1 ? "Sự kiện\n" + list.get(0).name : "Sự kiện\n(" + list.size() + ")";
    }

    public void openMenu(Npc npc, Player pl) {
        List<Season> list = activeSeasons();
        if (list.isEmpty()) {
            npc.createOtherMenu(pl, MENU_LIST, "Hiện không có sự kiện nào.\n" + upcomingText(), "Đóng");
        } else if (list.size() == 1) {
            openSeason(npc, pl, list.get(0));
        } else {
            String[] opts = new String[list.size()];
            for (int i = 0; i < opts.length; i++) {
                opts[i] = list.get(i).name;
            }
            npc.createOtherMenu(pl, MENU_LIST, "Đang có " + list.size() + " sự kiện, chọn sự kiện:", opts);
        }
    }

    private void openSeason(Npc npc, Player pl, Season s) {
        StringBuilder sb = new StringBuilder();
        sb.append(ConstFont.BOLD_RED).append("Sự kiện ").append(s.name).append("\n");
        if (s.end != null) {
            long left = ChronoUnit.DAYS.between(today(), s.end);
            sb.append(ConstFont.BOLD_BLUE).append("Đến hết ngày ").append(fmt(s.end))
                    .append(left > 0 ? " (còn " + left + " ngày)" : " (ngày cuối)").append("\n");
        }
        sb.append(ConstFont.BOLD_DARK).append("Điểm sự kiện: ").append(pl.event.getEventPoint());
        List<String> opts = new ArrayList<>(s.groups);
        for (Top t : s.tops) {
            opts.add("Top\n" + t.name);
        }
        opts.add("Hướng\ndẫn");
        npc.createOtherMenu(pl, MENU_EVENT + s.id, sb.toString(), opts.toArray(new String[0]));
    }

    private List<Exchange> groupExchanges(Season s, int g) {
        List<Exchange> list = new ArrayList<>();
        if (g >= 0 && g < s.groups.size()) {
            for (Exchange e : s.exchanges) {
                if (e.group.equals(s.groups.get(g))) {
                    list.add(e);
                }
            }
        }
        return list;
    }

    private void openGroup(Npc npc, Player pl, Season s, int g) {
        List<Exchange> list = groupExchanges(s, g);
        StringBuilder sb = new StringBuilder(ConstFont.BOLD_RED + s.groups.get(g).replace("\n", " ") + "\n" + ConstFont.BOLD_DARK);
        List<Integer> shown = new ArrayList<>();
        for (Exchange e : list) {
            for (int[] n : e.need) {
                if (!shown.contains(n[0])) {
                    shown.add(n[0]);
                    sb.append(ItemService.gI().getTemplate(n[0]).name).append(": ").append(count(pl, n[0])).append("\n");
                }
            }
        }
        String[] opts = new String[list.size()];
        for (int i = 0; i < opts.length; i++) {
            opts[i] = list.get(i).name;
        }
        npc.createOtherMenu(pl, MENU_GROUP + s.id * 50 + g, sb.toString(), opts);
    }

    // ------------------------------------------------------------------ 20/11: tặng hoa Whis, danh hiệu Gõ Đầu Trẻ
    public static final int TANG_HOA_1 = 98411, TANG_HOA_10 = 98412; // mã quà ảo của công thức tặng hoa ở Whis
    private static final int HOA_HONG = 1388, HOP_TRA_HOA_CUC = 1370, THIEP_DB = 1377, GO_DAU_TRE = 1392;

    public static final int BO_HOA_HONG = 1388, DOA_HOA_HONG = 1395;

    /** Whis (Hành tinh Kaio): tặng 1 Bó hoa hồng x2 TNSM sư phụ + đệ tử 30 phút, tặng 10 bó 60 phút + 1 quà đặc biệt. */
    public void tangHoaWhis(Player pl, int n) {
        if (!isActive(TEACHERS_DAY)) {
            Service.gI().sendThongBao(pl, "Sự kiện 20/11 đã kết thúc");
            return;
        }
        synchronized (pl) {
            int have = count(pl, BO_HOA_HONG) + count(pl, DOA_HOA_HONG);
            if (have < n) {
                Service.gI().sendThongBao(pl, "Cần " + n + " Bó hoa hồng");
                return;
            }
            if (n >= 10 && InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hành trang không còn chỗ trống");
                return;
            }
            int left = n;
            for (int id : new int[]{BO_HOA_HONG, DOA_HOA_HONG}) {
                int c = Math.min(left, count(pl, id));
                if (c > 0) {
                    take(pl, id, c);
                    left -= c;
                }
            }
            int phut = n >= 10 ? 60 : 30;
            addHoaTnsm(pl, phut);
            Service.gI().sendThongBao(pl, "Bạn nhận được x2 tiềm năng và sức mạnh cho sư phụ và đệ tử trong vòng " + phut + " phút [Tối đa " + HOA_TNSM_MAX + " phút].");
            if (n >= 10) { // 10 bông: thêm 1 quà (vàng, ngọc, ngọc rồng 1-3 sao, CT Videl / Gohan học đường 7-15 ngày, 15% vĩnh viễn)
                String g = Event2026Service.gI().openBoxById(pl, TANG_HOA_10, new short[]{-1});
                if (g != null) {
                    Service.gI().sendThongBao(pl, "Bạn nhận được " + g.replaceAll(" \\((\\d+ ngày|vĩnh viễn)\\)| \\[bảo hiểm\\]", ""));
                }
            }
            goDauTre(pl, "hoa", n, 49);
            InventoryService.gI().sendItemBags(pl);
        }
    }

    public static final int HOA_TNSM_MAX = 530;

    /** x2 TNSM sư phụ + đệ tử khi tặng hoa: cộng dồn, tối đa 530 phút. */
    private static void addHoaTnsm(Player pl, int phut) {
        long now = System.currentTimeMillis();
        pl.hoaTnsmUntil = Math.min(now + HOA_TNSM_MAX * 60_000L, Math.max(now, pl.hoaTnsmUntil) + phut * 60_000L);
        nro.models.services.ItemTimeService.gI().sendAllItemTime(pl);
    }

    private void teachersDayAfter(Player pl, Exchange e, int times, List<String> got) {
        if (e.season == null || e.season.id != TEACHERS_DAY) {
            return;
        }
        if (e.rewardItem == TANG_HOA_1 || e.rewardItem == TANG_HOA_10) { // x2 TNSM cho sư phụ và đệ tử 30 phút
            addHoaTnsm(pl, (e.rewardItem == TANG_HOA_10 ? 60 : 30) * times);
            got.add("x2 TNSM sư phụ và đệ tử " + (e.rewardItem == TANG_HOA_10 ? 60 : 30) * times + " phút");
        }
        for (int[] n : e.need) {
            if (n[0] == HOP_TRA_HOA_CUC) {
                goDauTre(pl, "tra", n[1] * times, 99);
            } else if (n[0] == HOA_HONG) {
                goDauTre(pl, "hoa", n[1] * times, 49);
            }
        }
    }

    /** Danh hiệu Gõ Đầu Trẻ (60 ngày): trong 1 ngày tặng đủ 99 Hộp trà hoa cúc / 49 Thiệp chúc đặc biệt / 49 Hoa. */
    public void goDauTre(Player pl, String kind, int qty, int need) {
        if (pl == null || !pl.isPl() || !isActive(TEACHERS_DAY)) {
            return;
        }
        LocalDate t = today();
        if (!t.equals(dailyDate)) {
            daily.clear();
            dailyDate = t;
        }
        String k = pl.id + ":gdt_" + kind;
        int before = daily.getOrDefault(k, 0), now = before + qty;
        daily.put(k, now);
        if (before < need && now >= need && !daily.containsKey(pl.id + ":gdt_done")) {
            daily.put(pl.id + ":gdt_done", 1);
            InventoryService.gI().addItemBag(pl, noTrade(Event2026Service.gI().createItem(GO_DAU_TRE + Math.max(0, Math.min(2, pl.gender)), 1, 60)));
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendThongBao(pl, "Chúc mừng! Bạn nhận được danh hiệu Gõ Đầu Trẻ (60 ngày)");
        }
    }

    // ------------------------------------------------------------------ 20/11: sấy Túi trà khô (90 giây hoặc 5tr vàng)
    private static final int TUI_TRA_KHO = 1368;
    private static final long TEA_MS = 90_000, TEA_FAST_GOLD = 5_000_000;
    private final Map<Long, Long> teaDrying = new ConcurrentHashMap<>(); // shortcut: lưu trong RAM, khởi động lại server thì mất mẻ đang sấy (lá trà đã trừ); cần thì lưu DB như nồi bánh

    private boolean teaPending(Npc npc, Player pl, Exchange e) {
        Long ready = e.rewardItem == TUI_TRA_KHO ? teaDrying.get(pl.id) : null;
        if (ready == null) {
            return false;
        }
        long left = ready - System.currentTimeMillis();
        if (left <= 0) {
            giveTea(pl);
        } else {
            npc.createOtherMenu(pl, MENU_TEA, "Lá trà đang được sấy, còn " + Math.max(1, left / 1000) + " giây nữa\nDùng " + Util.numberToMoney(TEA_FAST_GOLD) + " vàng để sấy khô cấp tốc?",
                    "Sấy nhanh\n" + Util.numberToMoney(TEA_FAST_GOLD) + " vàng", "Đóng");
        }
        return true;
    }

    private void fastDryTea(Player pl) {
        if (!teaDrying.containsKey(pl.id)) {
            return;
        }
        if (pl.inventory.gold < TEA_FAST_GOLD) {
            Service.gI().sendThongBao(pl, "Không đủ vàng");
            return;
        }
        pl.inventory.gold -= TEA_FAST_GOLD;
        Service.gI().sendMoney(pl);
        giveTea(pl);
    }

    private void giveTea(Player pl) {
        if (InventoryService.gI().getCountEmptyBag(pl) <= 0 && InventoryService.gI().findItemBag(pl, TUI_TRA_KHO) == null) {
            Service.gI().sendThongBao(pl, "Hành trang không còn chỗ trống");
            return;
        }
        teaDrying.remove(pl.id);
        InventoryService.gI().addItemBag(pl, noTrade(Event2026Service.gI().createItem(TUI_TRA_KHO, 1, 0)));
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBao(pl, "Trà đã khô! Nhận được x1 Túi trà khô");
    }

    /** Công thức 20/11 ở Bà Hạt Mít (nhóm "Sự kiện 20/11"): hộp thoại như bản chính thức. */
    private static boolean isTeaRecipe(Exchange e) {
        return e.season != null && e.season.id == TEACHERS_DAY && e.group != null && e.group.startsWith("Sự kiện");
    }

    private void openExchange(Npc npc, Player pl, Exchange e) {
        if (teaPending(npc, pl, e)) {
            return;
        }
        if (isTeaRecipe(e)) {
            String name = ItemService.gI().getTemplate(e.rewardItem).name;
            // như ảnh: tiêu đề xanh lá, món thiếu đỏ / đủ xanh dương, giá xanh dương
            StringBuilder sb = new StringBuilder(ConstFont.BOLD_GREEN + "Để làm ra 1 " + name + " cần");
            for (int[] n : e.need) {
                int have = count(pl, n[0]);
                sb.append("\n").append(have >= n[1] ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED)
                        .append(ItemService.gI().getTemplate(n[0]).name).append(" ").append(have).append("/").append(n[1]);
            }
            if (e.gem > 0) {
                sb.append("\n").append(ConstFont.BOLD_BLUE).append("Giá ngọc: ").append(e.gem);
            }
            if (e.gold > 0) {
                sb.append("\n").append(ConstFont.BOLD_BLUE).append("Giá vàng: ").append(Util.numberToMoney(e.gold));
            }
            if (e.rewardItem == TUI_TRA_KHO) {
                sb.append("\n").append(ConstFont.BOLD_RED).append("Với công thức gia truyền nhà ta\n").append(ConstFont.BOLD_RED).append("bảo đảm thơm ngon và ...\n")
                        .append(ConstFont.BOLD_RED).append("giòn luôn cả sâu.");
            }
            if (maxTimes(pl, e) <= 0) { // thiếu nguyên liệu / vàng / ngọc: như bản chính thức chỉ có nút Từ chối
                npc.createOtherMenu(pl, nro.models.consts.ConstNpc.IGNORE_MENU, sb.toString(), "Từ chối");
            } else if (e.rewardItem == TUI_TRA_KHO) {
                npc.createOtherMenu(pl, MENU_EXCHANGE + e.id, sb.toString(), "90 giây\ntới nhận\nhàng", "Sấy\nlấy liền\n5tr vàng", "Từ chối");
            } else {
                npc.createOtherMenu(pl, MENU_EXCHANGE + e.id, sb.toString(), "Đồng ý", "Từ chối");
            }
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(ConstFont.BOLD_GREEN).append(e.name.replace("\n", " ")).append("\n");
        sb.append(ConstFont.BOLD_DARK).append("Cần cho 1 lần:\n");
        for (int[] n : e.need) {
            int have = count(pl, n[0]);
            sb.append(have >= n[1] ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED)
                    .append(ItemService.gI().getTemplate(n[0]).name).append(": ").append(have).append("/").append(n[1]).append("\n");
        }
        if (e.gold > 0) {
            sb.append(pl.inventory.gold >= e.gold ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED).append("Vàng: ").append(Util.numberToMoney(e.gold)).append("\n");
        }
        if (e.gem > 0) {
            sb.append(pl.inventory.gem >= e.gem ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED).append("Ngọc xanh: ").append(e.gem).append("\n");
        }
        if (e.ruby > 0) {
            sb.append(pl.inventory.ruby >= e.ruby ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED).append("Hồng ngọc: ").append(e.ruby).append("\n");
        }
        if (e.costPoint > 0) {
            sb.append(pl.event.getEventPoint() >= e.costPoint ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED).append("Điểm sự kiện: ").append(e.costPoint).append("\n");
        }
        sb.append(ConstFont.BOLD_DARK).append("Nhận: ").append(rewardText(e));
        int max = maxTimes(pl, e);
        sb.append("\n").append(ConstFont.BOLD_GREEN).append("Có thể đổi: ").append(max).append(" lần");
        npc.createOtherMenu(pl, MENU_EXCHANGE + e.id, sb.toString(), "Đổi\nx1", "Đổi\nx10", "Đổi\nhết", "Từ chối");
    }

    private String rewardText(Exchange e) {
        StringBuilder sb = new StringBuilder();
        if (e.openNow) {
            sb.append("1 phần quà ngẫu nhiên");
        } else {
            String name = ItemService.gI().getTemplate(e.rewardItem).name;
            sb.append("x").append(e.rewardQty).append(e.rewardQtyMax > e.rewardQty ? "-" + e.rewardQtyMax : "").append(" ").append(name);
            if (e.rewardDays.length > 0) {
                sb.append(" (HSD ").append(joinDays(e.rewardDays)).append(" ngày");
                if (e.permRate > 0) {
                    sb.append(", ").append(e.permRate).append("% vĩnh viễn");
                }
                sb.append(")");
            }
        }
        if (e.bonusItem > 0) {
            sb.append(", ").append(e.bonusRate).append("% thêm ").append(ItemService.gI().getTemplate(e.bonusItem).name);
        }
        Top t = tops.get(e.topId);
        if (t != null && e.topPoint > 0) {
            sb.append(", ").append(e.topPoint).append(" điểm top ").append(t.name.replace("\n", " "));
        }
        return sb.toString();
    }

    private static String joinDays(int[] days) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < days.length; i++) {
            sb.append(i > 0 ? "/" : "").append(days[i]);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ mục sự kiện ở NPC khác (Bà Hạt Mít, Chi Chi...)
    /** playerId -> {tempId NPC, vị trí nút sự kiện trong menu chính} */
    private final Map<Long, int[]> npcOption = new ConcurrentHashMap<>();

    private List<Exchange> npcExchanges(int npcTemp) {
        List<Exchange> list = new ArrayList<>();
        for (Season s : seasons.values()) {
            if (s.active) {
                for (Exchange e : s.exchanges) {
                    if (isShopGroup(e.group) || isPointGroup(e.group) || (isTicketGroup(e.group) && e.need.length == 1)) {
                        continue; // bán trong cửa hàng Chi Chi / Quy Lão / cửa hàng đổi phiếu
                    }
                    for (int n : e.npcs) {
                        if (n == npcTemp) {
                            list.add(e);
                            break;
                        }
                    }
                }
            }
        }
        return list;
    }

    /** Thêm nút sự kiện vào cuối menu chính của NPC nếu NPC có mục sự kiện đang diễn ra. */
    public String[] withNpcOption(Npc npc, Player pl, String[] menu) {
        List<Exchange> list = npcExchanges(npc.tempId);
        if (npc.tempId == nro.models.consts.ConstNpc.BA_HAT_MIT && npc.mapId != 5) { // mục 20/11 chỉ ở Bà Hạt Mít Đảo Kamê
            list.removeIf(e -> e.season != null && e.season.id == TEACHERS_DAY);
        }
        if (list.isEmpty()) {
            npcOption.remove(pl.id);
            return menu;
        }
        // mỗi sự kiện 1 nút riêng (như bản chính thức: "Sự kiện 20-11", "Sự kiện Halloween"), sự kiện mới trước
        List<Season> ss = new ArrayList<>();
        for (Exchange e : list) {
            if (!ss.contains(e.season)) {
                ss.add(e.season);
            }
        }
        ss.sort(java.util.Comparator.comparing((Season x) -> x.start == null ? LocalDate.MIN : x.start).reversed());
        String[] out = java.util.Arrays.copyOf(menu, menu.length + ss.size());
        int[] opt = new int[2 + ss.size()];
        opt[0] = npc.tempId;
        opt[1] = menu.length;
        for (int i = 0; i < ss.size(); i++) {
            out[menu.length + i] = seasonButton(ss.get(i), npc.tempId, ss.size());
            opt[2 + i] = ss.get(i).id;
        }
        npcOption.put(pl.id, opt);
        return out;
    }

    private static String seasonButton(Season s, int npcTemp, int count) {
        if (s.id == TEACHERS_DAY) {
            return npcTemp == nro.models.consts.ConstNpc.QUY_LAO_KAME ? "Tặng\nhộp trà" : "Sự kiện\n20-11";
        }
        if (s.id == HALLOWEEN) {
            return "Sự kiện\nHalloween";
        }
        return count == 1 ? s.name.replace(" ", "\n") : "Sự kiện\n" + s.name;
    }

    /** playerId -> sự kiện đang mở ở menu NPC (nhiều sự kiện cùng NPC) */
    private final Map<Long, Integer> npcSeason = new ConcurrentHashMap<>();

    private List<Exchange> npcExchanges(int npcTemp, Player pl) {
        Integer sid = npcSeason.get(pl.id);
        List<Exchange> l = npcExchanges(npcTemp);
        if (sid != null) {
            l.removeIf(e -> e.season == null || e.season.id != sid);
        }
        return l;
    }

    /** Gọi trước confirmMenu của mọi NPC: xử lý nút sự kiện và các menu sự kiện. */
    public boolean npcSelect(Npc npc, Player pl, int select) {
        int menu = pl.idMark.getIndexMenu();
        if (pl.idMark.isBaseMenu()) {
            int[] o = npcOption.get(pl.id);
            if (o != null && o[0] == npc.tempId && select >= o[1] && select < o.length - 2 + o[1] && npc.tempId != nro.models.consts.ConstNpc.SANTA) {
                npcSeason.put(pl.id, o[2 + select - o[1]]);
                openNpcEvent(npc, pl);
                return true;
            }
            return false;
        }
        if (menu == MENU_NPC) {
            List<Exchange> list = npcExchanges(npc.tempId, pl);
            if (select >= 0 && select < list.size()) {
                openExchange(npc, pl, list.get(select));
            } else if (select == list.size() && !ticketExchanges(npc.tempId).isEmpty()) {
                openTicketShop(pl, npc.tempId);
            }
            return true;
        }
        return confirmMenu(npc, pl, menu, select);
    }

    /** Tên các mục sự kiện của NPC này (đang diễn ra), để NPC tự xếp vào menu của mình. */
    public List<String> npcExchangeNames(int npcTemp) {
        List<String> out = new ArrayList<>();
        for (Exchange e : npcExchanges(npcTemp)) {
            out.add(e.name);
        }
        return out;
    }

    /** Mở mục sự kiện thứ idx của NPC (theo thứ tự của npcExchangeNames). */
    public void openNpcExchange(Npc npc, Player pl, int idx) {
        List<Exchange> list = npcExchanges(npc.tempId);
        if (idx >= 0 && idx < list.size()) {
            openExchange(npc, pl, list.get(idx));
        }
    }

    private void openNpcEvent(Npc npc, Player pl) {
        List<Exchange> list = npcExchanges(npc.tempId, pl);
        List<Exchange> tickets = ticketExchanges(npc.tempId);
        if (list.isEmpty() && tickets.isEmpty()) {
            return;
        }
        long[] ck = cooking.get(pl.id);
        if (ck != null && list.stream().anyMatch(SeasonEventService::isCook)) {
            long left = ck[1] - System.currentTimeMillis();
            if (left > 0) {
                Service.gI().sendThongBao(pl, "Bánh chưa chín, quay lại sau " + Math.max(1, left / 1000) + " giây");
            } else {
                claimCook(pl);
            }
        }
        Season s = (list.isEmpty() ? tickets : list).get(0).season;
        String[] opts = new String[list.size() + (tickets.isEmpty() ? 0 : 1)];
        for (int i = 0; i < list.size(); i++) {
            opts[i] = list.get(i).name;
        }
        if (!tickets.isEmpty()) {
            opts[list.size()] = "Đổi\n" + ItemService.gI().getTemplate(tickets.get(0).need[0][0]).name;
        }
        npc.createOtherMenu(pl, MENU_NPC, s.id == TEACHERS_DAY ? "Ta có thể giúp gì cho ngươi ?" : s.name + " vui vẻ\nTa có thể giúp gì cho con?", opts);
    }

    /** Xử lý chọn menu của sự kiện; trả về true nếu đúng menu sự kiện. */
    public boolean confirmMenu(Npc npc, Player pl, int menu, int select) {
        if (menu == MENU_TEA) {
            if (select == 0) {
                fastDryTea(pl);
            }
            return true;
        }
        if (menu == MENU_LIST) {
            List<Season> list = activeSeasons();
            if (select >= 0 && select < list.size()) {
                openSeason(npc, pl, list.get(select));
            }
            return true;
        }
        if (menu >= MENU_EVENT && menu < MENU_EXCHANGE) {
            Season s = seasons.get(menu - MENU_EVENT);
            if (s == null || !s.active) {
                return true;
            }
            int g = s.groups.size(), t = s.tops.size();
            if (select >= 0 && select < g) {
                openGroup(npc, pl, s, select);
            } else if (select >= g && select < g + t) {
                NpcService.gI().createTutorial(pl, npc.tempId, npc.avartar, topText(s.tops.get(select - g), pl));
            } else if (select == g + t) {
                NpcService.gI().createTutorial(pl, npc.tempId, npc.avartar, guide(s));
            }
            return true;
        }
        if (menu >= MENU_GROUP && menu < MENU_GROUP + 10000) {
            Season s = seasons.get((menu - MENU_GROUP) / 50);
            if (s == null || !s.active) {
                return true;
            }
            List<Exchange> list = groupExchanges(s, (menu - MENU_GROUP) % 50);
            if (select >= 0 && select < list.size()) {
                openExchange(npc, pl, list.get(select));
            }
            return true;
        }
        if (menu >= MENU_EXCHANGE && menu < MENU_GROUP) {
            Exchange e = exchanges.get(menu - MENU_EXCHANGE);
            if (e == null || !e.season.active) {
                Service.gI().sendThongBao(pl, "Sự kiện đã kết thúc");
                return true;
            }
            if (isTeaRecipe(e)) {
                if (select == 0) {
                    exchange(pl, e, 1);
                } else if (select == 1 && e.rewardItem == TUI_TRA_KHO) {
                    if (pl.inventory.gold < TEA_FAST_GOLD + e.gold) {
                        Service.gI().sendThongBao(pl, "Không đủ vàng");
                    } else if (maxTimes(pl, e) > 0 && !teaDrying.containsKey(pl.id)) {
                        exchange(pl, e, 1);
                        fastDryTea(pl);
                    } else {
                        Service.gI().sendThongBao(pl, "Không đủ nguyên liệu");
                    }
                }
                return true;
            }
            int times = switch (select) {
                case 0 -> 1;
                case 1 -> 10;
                case 2 -> maxTimes(pl, e);
                default -> 0;
            };
            if (times > 0) {
                exchange(pl, e, times);
                openExchange(npc, pl, e);
            }
            return true;
        }
        return false;
    }

    private String guide(Season s) {
        StringBuilder sb = new StringBuilder();
        sb.append("Sự kiện ").append(s.name);
        if (s.start != null) {
            sb.append(" từ ").append(fmt(s.start)).append(" đến hết ").append(fmt(s.end));
        }
        sb.append("\n");
        if (s.description != null && !s.description.isBlank()) {
            sb.append(s.description.replace("\\n", "\n")).append("\n");
        }
        for (Drop d : s.drops) {
            sb.append("- ").append(ItemService.gI().getTemplate(d.itemId).name).append(": ")
                    .append(d.fromBoss ? "rơi khi hạ boss" : "rơi khi đánh quái")
                    .append(d.dailyMax > 0 ? " (tối đa " + d.dailyMax + "/ngày)" : "").append("\n");
        }
        sb.append("Điểm sự kiện dùng để đổi đồ ở cửa hàng sự kiện.");
        return sb.toString();
    }

    // ------------------------------------------------------------------ đổi quà
    private static int count(Player pl, int id) {
        int n = 0;
        for (Item it : pl.inventory.itemsBag) {
            if (it.isNotNullItem() && it.template.id == id) {
                n += it.quantity;
            }
        }
        return n;
    }

    private static void take(Player pl, int id, int qty) {
        for (Item it : new ArrayList<>(pl.inventory.itemsBag)) {
            if (qty <= 0) {
                return;
            }
            if (it.isNotNullItem() && it.template.id == id) {
                int n = Math.min(qty, it.quantity);
                InventoryService.gI().subQuantityItemsBag(pl, it, n);
                qty -= n;
            }
        }
    }

    private static int maxTimes(Player pl, Exchange e) {
        long max = 999;
        for (int[] n : e.need) {
            max = Math.min(max, count(pl, n[0]) / Math.max(1, n[1]));
        }
        if (e.gold > 0) {
            max = Math.min(max, pl.inventory.gold / e.gold);
        }
        if (e.gem > 0) {
            max = Math.min(max, pl.inventory.gem / e.gem);
        }
        if (e.ruby > 0) {
            max = Math.min(max, pl.inventory.ruby / e.ruby);
        }
        if (e.costPoint > 0) {
            max = Math.min(max, pl.event.getEventPoint() / e.costPoint);
        }
        return (int) Math.max(0, max);
    }

    /** Đổi / mua đồ sự kiện (Chi Chi, Quy Lão, shop sự kiện): không thông báo, vật phẩm hiện ngay trong hành trang. */
    // ------------------------------------------------------------------ nồi bánh: chờ bánh chín
    private static final long COOK_MS = 60_000;
    private final Map<Long, long[]> cooking = new ConcurrentHashMap<>(); // playerId -> {exchange id, lúc chín}

    private static boolean isCook(Exchange e) {
        return e.group != null && (e.group.startsWith("Nấu") || e.group.startsWith("Làm\nbánh"));
    }

    private static void ensureCookTable(Connection con) throws Exception {
        try (java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists season_event_cook (player_id bigint primary key, exchange_id int not null, ready_at bigint not null)");
        }
    }

    private void saveCook(long playerId) {
        long[] c = cooking.get(playerId);
        try (Connection con = LocalManager.getConnection()) {
            ensureCookTable(con);
            try (PreparedStatement ps = con.prepareStatement(c == null ? "delete from season_event_cook where player_id = ?"
                    : "replace into season_event_cook (player_id, exchange_id, ready_at) values (?, ?, ?)")) {
                ps.setLong(1, playerId);
                if (c != null) {
                    ps.setInt(2, (int) c[0]);
                    ps.setLong(3, c[1]);
                }
                ps.executeUpdate();
            }
        } catch (Exception ex) {
            Logger.error("Lưu nồi bánh lỗi: " + ex.getMessage() + "\n");
        }
    }

    /** Nạp bánh đang nấu (khi server khởi động lại vẫn nhận được bánh). */
    private void loadCook() {
        try (Connection con = LocalManager.getConnection()) {
            ensureCookTable(con);
            try (PreparedStatement ps = con.prepareStatement("select * from season_event_cook"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cooking.put(rs.getLong("player_id"), new long[]{rs.getInt("exchange_id"), rs.getLong("ready_at")});
                }
            }
        } catch (Exception ex) {
            Logger.error("Nạp nồi bánh lỗi: " + ex.getMessage() + "\n");
        }
    }

    private void claimCook(Player pl) {
        long[] c = cooking.get(pl.id);
        Exchange e = c == null ? null : exchanges.get((int) c[0]);
        if (c == null) {
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(pl) < 2) {
            Service.gI().sendThongBao(pl, "Bánh đã chín, cần 2 ô hành trang trống để nhận");
            return;
        }
        cooking.remove(pl.id);
        saveCook(pl.id);
        if (e == null) {
            return;
        }
        int qty = Util.nextInt(e.rewardQty, Math.max(e.rewardQty, e.rewardQtyMax));
        InventoryService.gI().addItemBag(pl, noTrade(Event2026Service.gI().createItem(e.rewardItem, qty, 0)));
        String msg = "Bánh đã chín thơm phức! Nhận được x" + qty + " " + ItemService.gI().getTemplate(e.rewardItem).name;
        if (e.bonusItem > 0 && Util.isTrue(e.bonusRate, 100)) {
            InventoryService.gI().addItemBag(pl, noTrade(Event2026Service.gI().createItem(e.bonusItem, 1, 0)));
            msg += " và 1 " + ItemService.gI().getTemplate(e.bonusItem).name;
        }
        Top t = tops.get(e.topId);
        if (t != null && e.topPoint > 0) {
            addTopPoint(t, pl, e.topPoint);
        }
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBao(pl, msg);
    }

    private void exchange(Player pl, Exchange e, int times) {
        synchronized (pl) {
            String rewardName = e.openNow ? "" : ItemService.gI().getTemplate(e.rewardItem).name;
            int empty = InventoryService.gI().getCountEmptyBag(pl);
            boolean stack = !e.openNow && ItemService.gI().getTemplate(e.rewardItem).isUpToUp && e.rewardDays.length == 0;
            if (e.openNow || !stack) {
                // mỗi lần đổi ra 1 món riêng: không đổi quá số ô trống
                int perTime = e.openNow ? Math.max(1, e.rewardQty) : e.rewardQtyMax;
                times = Math.min(times, (empty - (e.bonusItem > 0 ? 1 : 0)) / Math.max(1, perTime));
            } else if (empty < 1 + (e.bonusItem > 0 ? 1 : 0)) {
                times = 0;
            }
            if (times <= 0) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống");
                return;
            }
            if (e.rewardItem == TUI_TRA_KHO && e.season != null && e.season.id == TEACHERS_DAY) {
                if (teaDrying.containsKey(pl.id)) {
                    Service.gI().sendThongBao(pl, "Đang sấy mẻ trà trước, hãy nhận trước đã");
                    return;
                }
                times = 1;
            }
            if (isCook(e)) {
                if (cooking.containsKey(pl.id)) {
                    Service.gI().sendThongBao(pl, "Nồi đang nấu bánh, hãy chờ bánh chín rồi nhận");
                    return;
                }
                times = 1;
            }
            if (maxTimes(pl, e) < times) {
                Service.gI().sendThongBao(pl, "Không đủ nguyên liệu để đổi " + times + " lần");
                return;
            }
            for (int[] n : e.need) {
                take(pl, n[0], n[1] * times);
            }
            pl.inventory.gold -= e.gold * times;
            pl.inventory.gem -= e.gem * times;
            pl.inventory.ruby -= e.ruby * times;
            if (e.costPoint > 0) {
                pl.event.subEventPoint(e.costPoint * times);
            }
            if (e.rewardItem == TUI_TRA_KHO && e.season != null && e.season.id == TEACHERS_DAY) { // 20/11: sấy 90 giây
                teaDrying.put(pl.id, System.currentTimeMillis() + TEA_MS);
                InventoryService.gI().sendItemBags(pl);
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Đang sấy khô lá trà, 90 giây nữa quay lại Bà Hạt Mít để nhận (hoặc dùng 5tr vàng sấy cấp tốc)");
                return;
            }
            if (isCook(e)) { // nồi bánh (như v10): bánh chín sau 60 giây, quay lại nồi bánh nhận
                cooking.put(pl.id, new long[]{e.id, System.currentTimeMillis() + COOK_MS});
                saveCook(pl.id);
                InventoryService.gI().sendItemBags(pl);
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Đang nấu " + e.name.replace("\n", " ") + ", 60 giây nữa bánh chín, quay lại nồi bánh để nhận");
                return;
            }
            List<String> got = new ArrayList<>();
            int total = 0, bonus = 0;
            for (int i = 0; i < times; i++) {
                if (e.openNow) {
                  for (int r = 0; r < Math.max(1, e.rewardQty); r++) { // vd. Tặng 10 Hộp trà hoa cúc: 10 phần quà
                    short[] icon = {-1};
                    String g = Event2026Service.gI().openBoxById(pl, e.rewardItem, icon);
                    if (g != null) {
                        got.add(g);
                        if (times == 1 && e.rewardQty <= 1 && icon[0] >= 0 && ItemService.gI().getTemplate(e.rewardItem) != null) {
                            nro.models.combine.CombineService.gI().sendEffectOpenItem(pl, ItemService.gI().getTemplate(e.rewardItem).iconID, icon[0]);
                        }
                    }
                  }
                } else {
                    int qty = Util.nextInt(e.rewardQty, e.rewardQtyMax);
                    if (stack) {
                        total += qty;
                    } else {
                        for (int k = 0; k < qty; k++) {
                            int days = 0;
                            if (e.rewardDays.length > 0 && !Util.isTrue(e.permRate, 100)) {
                                days = e.rewardDays[Util.nextInt(0, e.rewardDays.length - 1)];
                            }
                            Item gotItem = noTrade(Event2026Service.gI().createItem(e.rewardItem, 1, days));
                            if (days > 0) {
                                gotItem.fresh = false; // giữ dòng hạn sử dụng (InventoryService.stripCostumeHsd bỏ hạn của cải trang mới nhận)
                            }
                            InventoryService.gI().addItemBag(pl, gotItem);
                            if (days == 0 && e.rewardDays.length > 0 && e.permRate > 0) { // chỉ báo khi trúng tỉ lệ vĩnh viễn (món có hạn dùng không báo)
                                AnnounceService.gI().onExchangePerm(pl, gotItem, e.name);
                            }
                            got.add(rewardName); // không ghi số ngày trong thông báo (hạn dùng xem ở vật phẩm)
                        }
                    }
                }
                for (int r = 0; r < (e.openNow ? Math.max(1, e.rewardQty) : 1); r++) { // Tặng 10 Hộp trà hoa cúc: 10 lần thêm Sách giáo khoa
                    if (e.bonusItem > 0 && Util.isTrue(e.bonusRate, 100)) {
                        bonus++;
                    }
                }
            }
            if (total > 0) {
                InventoryService.gI().addItemBag(pl, noTrade(Event2026Service.gI().createItem(e.rewardItem, total, 0)));
                got.add("x" + total + " " + rewardName);
            }
            if (bonus > 0) {
                InventoryService.gI().addItemBag(pl, noTrade(Event2026Service.gI().createItem(e.bonusItem, bonus, 0)));
                got.add("x" + bonus + " " + ItemService.gI().getTemplate(e.bonusItem).name);
            }
            teachersDayAfter(pl, e, times, got);
            Top t = tops.get(e.topId);
            if (t != null && e.topPoint > 0) {
                addTopPoint(t, pl, e.topPoint * times);
                got.add(e.topPoint * times + " điểm top");
            }
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendMoney(pl);
            if (e.season != null && e.season.id == HALLOWEEN && e.name != null && e.name.startsWith("Ước") && !got.isEmpty()) {
                // ước ở Bà Hạt Mít (sự kiện Halloween): báo quà nhận được, quà hiếm báo cả server
                Service.gI().sendThongBao(pl, "Điều ước đã thành hiện thực! Bạn nhận được: " + String.join(", ", got));
                for (String g : got) {
                    if (g.contains("Lưỡi hái")) {
                        ServerNotify.gI().notify("Chúc mừng " + pl.name + " đã ước được " + g + " tại Bà Hạt Mít");
                    }
                }
            } else if (!got.isEmpty() && pl.isPl() && !isShopGroup(e.group)) { // mua ở cửa hàng sự kiện (Chi Chi...) thì không báo "Bạn nhận được x50 ..., 50 điểm top"; đổi quà vẫn báo (Chi Chi, Quy Lão...): con báo tin nói (chat của chính nhân vật thì client không vẽ con báo tin)
                Service.gI().sendThongBao(pl, ("Bạn nhận được " + String.join(", ", got)).replaceAll(" \\((\\d+ ngày|vĩnh viễn)\\)", "").replaceAll("(được |, )x1 ", "$1"));
            }
        }
    }

    // ------------------------------------------------------------------ bộ đếm theo mùa
    /** Bộ đếm riêng của người chơi trong một mùa sự kiện (lưu DB, xoá khi mùa kết thúc). Dùng top_id âm trong season_event_point. */
    private final Map<String, Integer> counters = new ConcurrentHashMap<>();

    private static int counterId(int seasonId, int key) {
        return -(seasonId * 100 + key);
    }

    public int getCounter(int seasonId, int key, Player pl) {
        int id = counterId(seasonId, key);
        return counters.computeIfAbsent(id + ":" + pl.id, k -> {
            try (Connection con = LocalManager.getConnection();
                    PreparedStatement ps = con.prepareStatement("select points from season_event_point where top_id = ? and player_id = ?")) {
                ps.setInt(1, id);
                ps.setLong(2, pl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            } catch (Exception e) {
                return 0;
            }
        });
    }

    public int addCounter(int seasonId, int key, Player pl, int n) {
        int id = counterId(seasonId, key);
        int v = getCounter(seasonId, key, pl) + n;
        counters.put(id + ":" + pl.id, v);
        try {
            LocalManager.executeUpdate("INSERT INTO season_event_point (top_id, player_id, name, points) VALUES (?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE points = points + VALUES(points), name = VALUES(name)", id, pl.id, pl.name, n);
        } catch (Exception e) {
            Logger.error("Không lưu được bộ đếm sự kiện: " + e.getMessage() + "\n");
        }
        return v;
    }

    private void clearCounters(Season s) {
        int hi = counterId(s.id, 0), lo = counterId(s.id, 99);
        counters.keySet().removeIf(k -> {
            int id = Integer.parseInt(k.substring(0, k.indexOf(':')));
            return id >= lo && id <= hi;
        });
        try {
            LocalManager.executeUpdate("DELETE FROM season_event_point WHERE top_id BETWEEN ? AND ?", lo, hi);
        } catch (Exception e) {
            Logger.error("Không xoá được bộ đếm sự kiện: " + e.getMessage() + "\n");
        }
    }

    // ------------------------------------------------------------------ đua top
    /**
     * Bot đua top bám sát người chơi thật: mỗi bot có "sức đua" riêng (50% - 140% điểm của người chơi thật đứng đầu), cứ 2 phút
     * cộng dần về phía mức đó; chưa có người chơi nào thì cộng chậm. Bot hiện trong bảng xếp hạng nhưng không nhận quà.
     */
    public void botRace(List<? extends Player> bots) {
        if (bots.isEmpty()) {
            return;
        }
        for (Top t : currentTops()) {
            long topReal = 0;
            Map<Long, Long> cur = new HashMap<>();
            try (Connection con = LocalManager.getConnection()) {
                try (PreparedStatement ps = con.prepareStatement("select max(points) from season_event_point where top_id = ? and player_id < " + nro.models.Bot.BotWorld.ID_BASE)) {
                    ps.setInt(1, t.id);
                    try (ResultSet rs = ps.executeQuery()) {
                        topReal = rs.next() ? rs.getLong(1) : 0;
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("select player_id, points from season_event_point where top_id = ? and player_id >= " + nro.models.Bot.BotWorld.ID_BASE)) {
                    ps.setInt(1, t.id);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            cur.put(rs.getLong(1), rs.getLong(2));
                        }
                    }
                }
            } catch (Exception e) {
                continue;
            }
            for (Player b : bots) {
                int pts;
                if (topReal <= 0) {
                    pts = Util.isTrue(35, 100) ? Util.nextInt(1, 3) : 0;
                } else {
                    double f = 0.5 + (b.id % 10) / 10.0; // 0.5 - 1.4: vài bot vượt người chơi đứng đầu, đua kịch liệt
                    long target = (long) (topReal * f);
                    long now = cur.getOrDefault(b.id, 0L);
                    pts = target > now ? (int) Math.min(500, Math.max(1, (target - now) / 6 + Util.nextInt(0, 3))) : (Util.isTrue(20, 100) ? 1 : 0);
                }
                if (pts > 0) {
                    addTopPoint(t, b, pts);
                }
            }
        }
    }

    /**
     * Bot chơi sự kiện như người chơi: đủ nguyên liệu nhặt được thì đổi quà (mỗi công thức tối đa 5 lần một lượt).
     * Chỉ công thức đổi bằng nguyên liệu (+ vàng); bỏ qua mua bằng ngọc / hồng ngọc / điểm, nồi bánh, sấy trà. Trả số lần đã đổi.
     */
    public int botExchange(Player bot) {
        int done = 0;
        for (Season s : activeSeasons()) {
            for (Exchange e : s.exchanges) {
                if (e.need == null || e.need.length == 0 || e.gem > 0 || e.ruby > 0 || e.costPoint > 0 || isCook(e)
                        || isShopGroup(e.group) || e.rewardItem == TUI_TRA_KHO) {
                    continue;
                }
                int t = Math.min(maxTimes(bot, e), 5);
                if (t > 0 && InventoryService.gI().getCountEmptyBag(bot) > 1) {
                    exchange(bot, e, t);
                    done += t;
                }
            }
        }
        return done;
    }

    /** Vật phẩm sự kiện (rơi ra / nguyên liệu đổi quà): active = của sự kiện đang chạy, ngược lại = chỉ của sự kiện đã hết (bot vứt trước khi đầy túi). */
    public Set<Integer> eventItems(boolean active) {
        Set<Integer> on = new HashSet<>(), off = new HashSet<>();
        for (Season s : seasons.values()) {
            Set<Integer> to = s.active ? on : off;
            for (Drop d : s.drops) {
                for (int id = d.itemId; id <= Math.max(d.itemId, d.itemTo) && id - d.itemId < 50; id++) { // rơi ngẫu nhiên trong khoảng itemId - itemTo
                    to.add(id);
                }
                if (d.needItem > 0) {
                    to.add(d.needItem);
                }
            }
            for (Exchange e : s.exchanges) {
                if (e.need != null) {
                    for (int[] n : e.need) {
                        to.add(n[0]);
                    }
                }
            }
        }
        off.removeAll(on);
        return active ? on : off;
    }

    /** Bot cộng điểm đua top của sự kiện đang chạy (hiện trong bảng xếp hạng, không nhận quà). */
    public void addBotTopPoint(Player bot, int pts) {
        for (Top t : currentTops()) {
            addTopPoint(t, bot, pts);
        }
    }

    /** Cộng điểm top theo mã top (vd boss sự kiện), chỉ khi sự kiện của top đó đang diễn ra. */
    public void addTopPointById(int topId, Player pl, int pts) {
        Top t = tops.get(topId);
        if (t != null && pl != null && pl.isPl() && t.season != null && t.season.active) {
            addTopPoint(t, pl, pts);
        }
    }

    private void addTopPoint(Top t, Player pl, int pts) {
        if (pl.isAdmin() || closedTops.contains(t.id)) { // tài khoản admin không lên bảng xếp hạng nào
            return;
        }
        try {
            LocalManager.executeUpdate("INSERT INTO season_event_point (top_id, player_id, name, points) VALUES (?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE points = points + VALUES(points), name = VALUES(name)", t.id, pl.id, pl.name, pts);
        } catch (Exception e) {
            Logger.error("Không lưu được điểm top: " + e.getMessage() + "\n");
        }
    }

    private String topText(Top t, Player pl) {
        StringBuilder sb = new StringBuilder("Đua top " + t.name.replace("\n", " ") + "\n");
        int mine = 0;
        try (Connection con = LocalManager.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("select name, points from season_event_point where top_id = ? order by points desc, player_id limit 10")) {
                ps.setInt(1, t.id);
                try (ResultSet rs = ps.executeQuery()) {
                    int rank = 0;
                    while (rs.next()) {
                        sb.append("Top ").append(++rank).append(": ").append(rs.getString("name")).append(" - ").append(rs.getInt("points")).append(" điểm\n");
                    }
                    if (rank == 0) {
                        sb.append("Chưa có ai tham gia\n");
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("select points from season_event_point where top_id = ? and player_id = ?")) {
                ps.setInt(1, t.id);
                ps.setLong(2, pl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        mine = rs.getInt("points");
                    }
                }
            }
        } catch (Exception e) {
            return "Không xem được top: " + e.getMessage();
        }
        sb.append("Điểm của bạn: ").append(mine).append("\n");
        int lastFrom = -1;
        for (int i = 0; i < t.rewards.size(); i++) {
            int[] r = t.rewards.get(i);
            if (r[0] != lastFrom) {
                sb.append(lastFrom == -1 ? "" : "\n").append(r[0] == r[1] ? "Top " + r[0] : "Top " + r[0] + "-" + r[1]).append(":");
                lastFrom = r[0];
            } else {
                sb.append(",");
            }
            sb.append(" ").append(rewardName(r[2], r[3], t.rewardDays.get(i)));
            if (r[4] > 0) {
                sb.append(" (đạt ").append(Util.numberToMoney(r[4])).append(" điểm)");
            }
        }
        sb.append("\nTop chốt khi hết sự kiện, quà nhận khi vào game.");
        return sb.toString();
    }

    private static String rewardName(int item, int qty, int[] days) {
        String name = switch (item) {
            case -1 -> Util.numberToMoney(qty) + " vàng";
            case -2 -> qty + " ngọc xanh";
            case -3 -> qty + " hồng ngọc";
            default -> (qty > 1 ? qty + " " : "") + ItemService.gI().getTemplate(item).name;
        };
        if (item >= 0 && days.length > 0) {
            name += " " + days[0] + " ngày";
        } else if (item >= 0 && Set.of(5, 11, 18, 21, 23, 36, 72).contains((int) ItemService.gI().getTemplate(item).type)) {
            name += " vĩnh viễn";
        }
        return name;
    }

    /** Chốt top: xếp hạng, lưu quà chờ nhận và xoá điểm cho mùa sau. */
    /** Vật phẩm là nguyên liệu công thức đổi: "mang tới <NPC> để đổi <quà>" (ưu tiên sự kiện đang chạy), không phải thì null. */
    public String ingredientHint(int itemId) {
        List<Season> order = new ArrayList<>(activeSeasons());
        for (Season se : seasons.values()) {
            if (!order.contains(se)) {
                order.add(se);
            }
        }
        for (Season se : order) {
            for (Exchange e : se.exchanges) {
                for (int[] n : e.need) {
                    if (n[0] == itemId) {
                        String npc = "Chi Chi";
                        if (e.npcs != null && e.npcs.length > 0) {
                            for (nro.models.player_system.Template.NpcTemplate t : nro.models.server.Manager.NPC_TEMPLATES) {
                                if (t.id == e.npcs[0]) {
                                    npc = t.name;
                                }
                            }
                        }
                        String reward = e.rewardItem >= 0 && ItemService.gI().getTemplate(e.rewardItem) != null
                                ? ItemService.gI().getTemplate(e.rewardItem).name : e.name.replace("\n", " ");
                        return "mang tới " + npc + " để đổi " + reward + (isActive(se.id) ? "" : " (sự kiện " + se.name + ")");
                    }
                }
            }
        }
        return null;
    }

    /** Đua top đã chốt trong CLAIM_DAYS ngày gần đây (Chi Chi vẫn hiện, nút "Xem điểm" thành "Nhận quà đua top"). */
    public List<Top> endedTops() {
        List<Top> out = new ArrayList<>();
        Set<Integer> active = new HashSet<>();
        for (Top t : currentTops()) {
            active.add(t.id);
        }
        try (Connection con = LocalManager.getConnection()) {
            try (java.sql.Statement st = con.createStatement()) {
                st.executeUpdate("create table if not exists season_event_top_closed (top_id int primary key, closed_at timestamp not null default current_timestamp)");
            }
            try (PreparedStatement ps = con.prepareStatement("select top_id from season_event_top_closed where datediff(now(), closed_at) < " + CLAIM_DAYS + " order by closed_at desc");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt(1);
                    if (active.contains(id)) {
                        continue;
                    }
                    for (Season se : seasons.values()) { // hết sự kiện vẫn hiện tới hạn chót nhận giải (query chỉ lấy top chốt trong CLAIM_DAYS ngày)
                        for (Top t : se.tops) {
                            if (t.id == id && !hiddenTop(t)) {
                                out.add(t);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Không đọc được đua top đã chốt: " + e.getMessage() + "\n");
        }
        return out;
    }

    /** Lời Chi Chi cho đua top đã kết thúc (như bản chính thức). */
    public String endedTopIntro(Top t, Player pl) {
        long left = CLAIM_DAYS;
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement("select greatest(0, " + CLAIM_DAYS + " - datediff(now(), closed_at)) from season_event_top_closed where top_id = ?")) {
            ps.setInt(1, t.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    left = rs.getLong(1);
                }
            }
        } catch (Exception ignored) {
        }
        return "Sự kiện đua Top " + topName(t) + " nhận quà khủng\nKết thúc và trao giải sau: Đã kết thúc.\nHạn chót nhận giải: (" + left
                + " ngày nữa)\nĐến gặp Chi Chi để nhận giải nhé\nChi tiết xem tại diễn đàn, fanpage.";
    }

    /** "Xem điểm" của đua top đã chốt: hạng / điểm lúc chốt. */
    public String endedViewPoint(Top t, Player pl) {
        try (Connection con = LocalManager.getConnection()) {
            ensureRewardItemTable(con);
            for (String sql : new String[]{"select rank_no, points from season_event_reward_pending where top_id = ? and player_id = ? limit 1",
                "select rank_no, 0 from season_event_reward_item where top_id = ? and player_id = ? limit 1"}) {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, t.id);
                    ps.setLong(2, pl.id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return "Top " + rs.getInt(1) + " " + topName(t) + (rs.getLong(2) > 0 ? " với " + rs.getLong(2) + " điểm" : "")
                                    + "\nHãy bấm Nhận thưởng Sự kiện Đua Top để nhận quà";
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "Bạn không có trong bảng xếp hạng " + topName(t);
    }

    public synchronized int closeTop(Top t) {
        try (Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists season_event_top_closed (top_id int primary key, closed_at timestamp not null default current_timestamp)");
            st.executeUpdate("replace into season_event_top_closed (top_id) values (" + t.id + ")");
        } catch (Exception e) {
            Logger.error("Không lưu được đua top đã chốt: " + e.getMessage() + "\n");
        }
        int maxRank = 0;
        for (int[] r : t.rewards) {
            maxRank = Math.max(maxRank, r[1]);
        }
        int n = 0;
        List<long[]> ranksCopy = new ArrayList<>();
        try (Connection con = LocalManager.getConnection()) {
            List<long[]> ranks = ranksCopy;
            // bot (id từ BotWorld.ID_BASE) không nhận quà: xếp hạng quà chỉ tính người chơi thật
            try (PreparedStatement ps = con.prepareStatement("select player_id, points from season_event_point where top_id = ? and points >= " + MIN_TOP_POINT
                    + " and player_id < " + nro.models.Bot.BotWorld.ID_BASE + " order by points desc, player_id limit ?")) {
                ps.setInt(1, t.id);
                ps.setInt(2, Math.max(1, maxRank));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ranks.add(new long[]{rs.getLong("player_id"), ++n, rs.getLong("points")});
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("insert into season_event_reward_pending (player_id, top_id, rank_no, points) values (?, ?, ?, ?)")) {
                for (long[] r : ranks) {
                    ps.setLong(1, r[0]);
                    ps.setInt(2, t.id);
                    ps.setInt(3, (int) r[1]);
                    ps.setLong(4, r[2]);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = con.prepareStatement("delete from season_event_point where top_id = ?")) {
                ps.setInt(1, t.id);
                ps.executeUpdate();
            }
            for (long[] r : ranks) {
                Player pl = Client.gI().getPlayer(r[0]);
                if (pl != null) {
                    Service.gI().sendThongBao(pl, "Bạn đạt Top " + r[1] + " " + t.name.replace("\n", " ") + ", hãy gặp Chi Chi chọn Nhận thưởng Sự kiện Đua Top");
                }
            }
        } catch (Exception e) {
            Logger.error("Lỗi chốt top " + t.name + ": " + e.getMessage() + "\n");
        }
        if (t.id == Event2026Service.QL_TOP_ID) { // top 1 - 3 Quy Lão nhận thêm hào quang như trước
            for (int k = 0; k < Math.min(3, ranksCopy.size()); k++) {
                Event2026Service.gI().grantTopAura(ranksCopy.get(k)[0], k + 1);
            }
        }
        Logger.success("Chốt top " + t.name + ": " + n + " người\n");
        return n;
    }

    /** Phát quà top đang chờ khi người chơi vào game. */
    /** Quà "Set Gohan cấp 12" (Black Friday TOP 1): món cấp 12 lưu theo bản Trái Đất, nhận đúng hành tinh người nhận, kèm Set Gohan (option 233). */
    private static Item setGohan12(Player pl, int itemId) {
        int[][] td = ItemService.SKH_TIERS[0];
        for (int type = 0; type < td.length; type++) {
            if (td[type][11] == itemId) {
                return ItemService.gI().createItemSKH(ItemService.SKH_TIERS[Math.max(0, Math.min(2, pl.gender))][type][11], 233);
            }
        }
        return null;
    }

    /** Nhận quà đua top: mở bảng quà (Nhận / Xoá / Nhận tất) thay vì tự phát. */
    public void deliverTopRewards(Player pl) {
        if (pl == null || !pl.isPl()) {
            return;
        }
        openTopRewardBox(pl);
    }

    /** Cách cũ: phát thẳng quà vào hành trang (không còn dùng). */
    public void deliverTopRewardsDirect(Player pl) {
        if (pl == null || !pl.isPl()) {
            return;
        }
        synchronized (pl) {
            try (Connection con = LocalManager.getConnection()) {
                List<long[]> pend = new ArrayList<>();
                try (PreparedStatement ps = con.prepareStatement("select id, top_id, rank_no, points from season_event_reward_pending where player_id = ? and (created_at is null or datediff(now(), created_at) < " + CLAIM_DAYS + ")")) {
                    ps.setLong(1, pl.id);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            pend.add(new long[]{rs.getInt("id"), rs.getInt("top_id"), rs.getInt("rank_no"), rs.getLong("points")});
                        }
                    }
                }
                for (long[] p : pend) {
                    Top t = tops.get((int) p[1]);
                    List<Integer> idx = new ArrayList<>();
                    if (t != null) {
                        for (int i = 0; i < t.rewards.size(); i++) {
                            int[] r = t.rewards.get(i);
                            if (p[2] >= r[0] && p[2] <= r[1] && p[3] >= r[4]) {
                                idx.add(i);
                            }
                        }
                    }
                    int slots = (int) idx.stream().filter(i -> t.rewards.get(i)[2] >= 0).count();
                    if (InventoryService.gI().getCountEmptyBag(pl) < slots) {
                        Service.gI().sendThongBao(pl, "Bạn có quà đua top, cần " + slots + " ô trống trong hành trang để nhận");
                        return;
                    }
                    for (int i : idx) {
                        int[] r = t.rewards.get(i);
                        int[] days = t.rewardDays.get(i);
                        if (r[2] < 0) {
                            Event2026Service.gI().giveCurrency(pl, r[2], r[3]);
                        } else {
                            InventoryService.gI().addItemBag(pl, Event2026Service.gI().createItem(r[2], r[3], days.length > 0 ? days[0] : 0));
                        }
                    }
                    try (PreparedStatement ps = con.prepareStatement("delete from season_event_reward_pending where id = ?")) {
                        ps.setLong(1, p[0]);
                        ps.executeUpdate();
                    }
                    InventoryService.gI().sendItemBags(pl);
                    Service.gI().sendMoney(pl);
                    if (t != null) {
                        Service.gI().sendThongBao(pl, "Bạn đạt Top " + p[2] + " " + t.name.replace("\n", " ") + ", quà đã vào hành trang");
                    }
                }
            } catch (Exception e) {
                Logger.error("Lỗi phát quà top: " + e.getMessage() + "\n");
            }
        }
    }

    // ------------------------------------------------------------------ bảng "Nhận thưởng Sự kiện Đua Top" (shop loại 4: Nhận / Xoá / Nhận tất)
    public static final String SHOP_TOP_REWARD = "SK_TOPREWARD";
    /** Quà đua top: Sao pha lê vàng lấp lánh của top Hộp quà 20-11 (top vàng) là 10% (top 1) / 9% (top 2) vàng từ quái. */
    private Item topRewardItem(int item, int qty, int days, int topId, int rank) {
        Item it = Event2026Service.gI().createItem(item, qty, days);
        if (item == 1431 && topId == 801) {
            for (Item.ItemOption o : it.itemOptions) {
                if (o.optionTemplate != null && o.optionTemplate.id == 100) {
                    o.param = rank <= 1 ? 10 : 9;
                }
            }
        }
        return it;
    }

    private static final int MUA_DONG_KHONG_LANH = 1765;

    /** playerId -> id dòng season_event_reward_item theo đúng thứ tự đang hiện */
    private final Map<Long, List<Long>> rewardBoxOpen = new ConcurrentHashMap<>();

    private static void ensureRewardItemTable(Connection con) throws Exception {
        try (java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists season_event_reward_item (id bigint primary key auto_increment, player_id bigint not null,"
                    + " top_id int not null, rank_no int not null, item_id int not null, qty int not null, days int not null default 0,"
                    + " created_at timestamp not null default current_timestamp, key (player_id))");
        }
    }

    /** Tách quà chờ nhận (theo hạng) thành từng món trong bảng season_event_reward_item. */
    private void expandPending(Connection con, Player pl) throws Exception {
        ensureRewardItemTable(con);
        List<long[]> pend = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("select id, top_id, rank_no, points, created_at from season_event_reward_pending where player_id = ? and (created_at is null or datediff(now(), created_at) < " + CLAIM_DAYS + ")")) {
            ps.setLong(1, pl.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Timestamp ca = rs.getTimestamp("created_at");
                    pend.add(new long[]{rs.getInt("id"), rs.getInt("top_id"), rs.getInt("rank_no"), rs.getLong("points"), ca == null ? System.currentTimeMillis() : ca.getTime()});
                }
            }
        }
        for (long[] p : pend) {
            Top t = tops.get((int) p[1]);
            if (t != null) {
                try (PreparedStatement ins = con.prepareStatement("insert into season_event_reward_item (player_id, top_id, rank_no, item_id, qty, days, created_at) values (?, ?, ?, ?, ?, ?, ?)")) {
                    for (int i = 0; i < t.rewards.size(); i++) {
                        int[] r = t.rewards.get(i);
                        if (p[2] >= r[0] && p[2] <= r[1] && p[3] >= r[4]) {
                            int[] days = t.rewardDays.get(i);
                            ins.setLong(1, pl.id);
                            ins.setInt(2, t.id);
                            ins.setInt(3, (int) p[2]);
                            ins.setInt(4, r[2]);
                            ins.setInt(5, r[3]);
                            ins.setInt(6, days.length > 0 ? days[0] : 0);
                            ins.setTimestamp(7, new java.sql.Timestamp(p[4])); // giữ ngày chốt top: hạn chót nhận tính từ lúc chốt
                            ins.addBatch();
                        }
                    }
                    ins.executeBatch();
                }
            }
            try (PreparedStatement del = con.prepareStatement("delete from season_event_reward_pending where id = ?")) {
                del.setLong(1, p[0]);
                del.executeUpdate();
            }
        }
    }

    /** Có quà đua top chưa nhận (cả quà chờ tách lẫn món trong bảng). */
    public boolean hasTopRewardBox(Player pl) {
        if (hasPendingReward(pl)) {
            return true;
        }
        try (Connection con = LocalManager.getConnection()) {
            ensureRewardItemTable(con);
            try (PreparedStatement ps = con.prepareStatement("select 1 from season_event_reward_item where player_id = ? and datediff(now(), created_at) < " + CLAIM_DAYS + " limit 1")) {
                ps.setLong(1, pl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (Exception e) {
            return false;
        }
    }

    /** Mở bảng quà đua top (như bản chính thức: "N Vật phẩm", mỗi món ghi "Cách nhận: Đua Top nhận", "TOP #hạng tên đua top (xSL)"). */
    public void openTopRewardBox(Player pl) {
        List<long[]> rows = new ArrayList<>(); // {id, top, rank, item, qty, days}
        try (Connection con = LocalManager.getConnection()) {
            synchronized (pl) {
                expandPending(con, pl);
            }
            try (PreparedStatement ps = con.prepareStatement("select id, top_id, rank_no, item_id, qty, days from season_event_reward_item where player_id = ? and datediff(now(), created_at) < "
                    + CLAIM_DAYS + " order by id limit 120")) {
                ps.setLong(1, pl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        rows.add(new long[]{rs.getLong(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getInt(6)});
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Lỗi mở quà đua top: " + e.getMessage() + "\n");
            return;
        }
        if (rows.isEmpty()) {
            rewardBoxOpen.remove(pl.id);
            Service.gI().sendThongBao(pl, "Bạn không có phần thưởng đua top nào");
            return;
        }
        List<Long> ids = new ArrayList<>();
        nro.models.network.Message msg = null;
        try {
            msg = new nro.models.network.Message(-44);
            msg.writer().writeByte(4);
            msg.writer().writeByte(1);
            msg.writer().writeUTF(rows.size() + " Vật\nphẩm");
            msg.writer().writeByte(rows.size());
            for (long[] r : rows) {
                ids.add(r[0]);
                int item = (int) r[3];
                int tempId = item == -1 ? 190 : item == -2 ? 77 : item == -3 ? 861 : item;
                Top t = tops.get((int) r[1]);
                String topName = t == null ? "EVENT " + r[1] : t.name.replace("\n", " ");
                Item it = item >= 0 ? topRewardItem(item, 1, (int) r[5], (int) r[1], (int) r[2]) : null;
                msg.writer().writeShort(tempId);
                msg.writer().writeUTF("Cách nhận: Đua Top nhận\n|1|TOP #" + r[2] + " " + topName + (r[4] > 1 ? " (x" + Util.numberToMoney(r[4]) + ")" : ""));
                List<Item.ItemOption> opts = it != null ? it.itemOptions : new ArrayList<>();
                nro.models.item.Item.displayOrder(opts);
                msg.writer().writeByte(opts.size());
                for (Item.ItemOption io : opts) {
                    msg.writeItemOption(io.optionTemplate.id, io.param);
                }
                msg.writer().writeByte(1); // mới
                if (it != null && it.template.type == 5) {
                    msg.writer().writeByte(1);
                    msg.writer().writeShort(it.template.head);
                    msg.writer().writeShort(it.template.body);
                    msg.writer().writeShort(it.template.leg);
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeByte(0);
                }
            }
            rewardBoxOpen.put(pl.id, ids);
            pl.idMark.setTagNameShop(SHOP_TOP_REWARD);
            pl.sendMessage(msg);
        } catch (Exception e) {
            Logger.error("Lỗi gửi quà đua top: " + e.getMessage() + "\n");
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /** Nút trong bảng quà: 0 Nhận, 1 Xoá, 2 Nhận tất. */
    public void topRewardAction(Player pl, int type, int index) {
        List<Long> ids = rewardBoxOpen.get(pl.id);
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> todo = new ArrayList<>();
        if (type == 2) {
            todo.addAll(ids);
        } else if (index >= 0 && index < ids.size()) {
            todo.add(ids.get(index));
        } else {
            return;
        }
        int got = 0;
        synchronized (pl) {
            try (Connection con = LocalManager.getConnection()) {
                for (long id : todo) {
                    long[] r = null;
                    try (PreparedStatement ps = con.prepareStatement("select item_id, qty, days, top_id, rank_no from season_event_reward_item where id = ? and player_id = ?")) {
                        ps.setLong(1, id);
                        ps.setLong(2, pl.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                r = new long[]{rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5)};
                            }
                        }
                    }
                    if (r == null) {
                        continue;
                    }
                    if (type != 1) {
                        int item = (int) r[0];
                        if (item < 0) {
                            Event2026Service.gI().giveCurrency(pl, item, (int) r[1]);
                        } else if (item == MUA_DONG_KHONG_LANH) { // vào thẳng mục danh hiệu, không ra vật phẩm
                            nro.models.player_badges.BadgesService.giveBadge(pl, 255, (int) r[2]);
                            Service.gI().sendThongBao(pl, "Bạn nhận được Danh hiệu Mùa đông không lạnh (" + r[2] + " ngày)");
                        } else {
                            Item it = setGohan12(pl, item);
                            if (it == null) {
                                it = topRewardItem(item, (int) r[1], (int) r[2], (int) r[3], (int) r[4]);
                            }
                            boolean stack = it.template.isUpToUp && InventoryService.gI().findItemBag(pl, item) != null;
                            if (!stack && InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                                break;
                            }
                            InventoryService.gI().addItemBag(pl, it);
                        }
                        got++;
                    }
                    try (PreparedStatement del = con.prepareStatement("delete from season_event_reward_item where id = ?")) {
                        del.setLong(1, id);
                        del.executeUpdate();
                    }
                }
            } catch (Exception e) {
                Logger.error("Lỗi nhận quà đua top: " + e.getMessage() + "\n");
            }
        }
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendMoney(pl);
        if (type == 1) {
            Service.gI().sendThongBao(pl, "Xóa vật phẩm thành công");
        } else if (got > 0) {
            Service.gI().sendThongBao(pl, "Bạn đã nhận " + got + " phần thưởng đua top");
        }
        openTopRewardBox(pl);
    }

    // ------------------------------------------------------------------ Chi Chi / Quy Lão theo sự kiện (giống video)
    public static final int MIN_TOP_POINT = 10;
    public static final int CLAIM_DAYS = 7;
    public static final String SHOP_CHICHI = "SK_CHICHI", SHOP_QUYLAO = "SK_QUYLAO", SHOP_TICKET = "SK_TICKET";
    /** playerId -> (id vật phẩm -> công thức) của cửa hàng sự kiện đang mở */
    private final Map<Long, Map<Integer, Exchange>> shopOpen = new ConcurrentHashMap<>();

    private static String plain(String g) {
        return g == null ? "" : g.replace("\n", " ").replace("<>", " ").trim().toLowerCase();
    }

    public static boolean isShopGroup(String g) {
        return plain(g).equals("cửa hàng");
    }

    public static boolean isPointGroup(String g) {
        return plain(g).equals("đổi điểm");
    }

    /** Nhóm đổi bằng 1 loại vật phẩm (vd "Phiếu thức ăn"): hiện dạng cửa hàng, giá là số vật phẩm cần. */
    public static boolean isTicketGroup(String g) {
        return plain(g).startsWith("phiếu");
    }

    private List<Exchange> ticketExchanges(int npcTemp) {
        List<Exchange> list = new ArrayList<>();
        for (Season s : seasons.values()) {
            if (s.active) {
                for (Exchange e : s.exchanges) {
                    if (isTicketGroup(e.group) && e.need.length == 1) {
                        for (int n : e.npcs) {
                            if (n == npcTemp) {
                                list.add(e);
                                break;
                            }
                        }
                    }
                }
            }
        }
        return list;
    }

    /** Cửa hàng đổi phiếu (như cửa hàng Chi Chi, tiền tệ là vật phẩm phiếu). */
    public void openTicketShop(Player pl, int npcTemp) {
        List<Exchange> list = ticketExchanges(npcTemp);
        if (list.isEmpty()) {
            Service.gI().sendThongBaoOK(pl, "Sự kiện đã kết thúc");
            return;
        }
        nro.models.shop.Shop shop = new nro.models.shop.Shop();
        shop.id = -1;
        shop.npcId = (byte) npcTemp;
        shop.tagName = SHOP_TICKET;
        nro.models.shop.TabShop tab = new nro.models.shop.TabShop();
        tab.shop = shop;
        tab.id = -1;
        tab.name = "Đổi\nphiếu";
        Map<Integer, Exchange> map = new LinkedHashMap<>();
        for (Exchange e : list) {
            if (map.containsKey(e.rewardItem)) {
                continue;
            }
            nro.models.shop.ItemShop is = shopItem(tab, e);
            is.typeSell = 0;
            is.iconSpec = ItemService.gI().getTemplate(e.need[0][0]).iconID;
            is.cost = e.need[0][1];
            tab.itemShops.add(is);
            map.put(e.rewardItem, e);
        }
        shop.tabShops.add(tab);
        shopOpen.put(pl.id, map);
        nro.models.shop.ShopService.gI().openCustomSpecShop(pl, shop);
    }

    /** Nguyên liệu rơi của sự kiện (bí ngô, kẹo...): người chơi được ký gửi bán cho nhau ở Siêu thị. */
    public boolean isEventMaterial(int itemId) {
        for (Season s : seasons.values()) {
            for (Drop d : s.drops) {
                if (d.itemId == itemId || d.itemTo == itemId) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Sự kiện đang chạy (mỗi lúc 1 sự kiện), null nếu không có. */
    public Season current() {
        List<Season> list = activeSeasons();
        return list.isEmpty() ? null : list.get(0);
    }

    public String currentName() {
        Season s = current();
        return s == null ? null : s.name;
    }

    /** Cửa hàng sự kiện dạng shop: Chi Chi bán nhóm "Cửa hàng" (ngọc / vàng / hồng ngọc), Quy Lão nhóm "Đổi điểm" (điểm sự kiện). */
    public void openEventShop(Player pl, boolean quyLao) {
        openEventShop(pl, quyLao, 0);
    }

    /** Khoá xếp nút top ở Chi Chi (đang đua lẫn vừa kết thúc): theo sự kiện, trong sự kiện theo TOP_ORDER rồi theo mã. */
    public int topSortKey(Top t) {
        return t.season.id * 1000 + TOP_ORDER.getOrDefault(t.id, 100 + t.id % 1000);
    }

    /** bf: 0 = mọi sự kiện đang chạy, 1 = chỉ Black Friday (nút Black Friday Sale off), 2 = bỏ Black Friday (nút Cửa hàng). */
    public void openEventShop(Player pl, boolean quyLao, int bf) {
        Season s = current();
        if (!quyLao && bf != 0) {
            Season pick = null;
            for (Season se : activeByStart()) {
                if (BLACK_FRIDAY_NAME.equals(se.name) == (bf == 1)) {
                    pick = se;
                }
            }
            s = pick != null ? pick : s;
        }
        if (quyLao) {
            s = quyLaoSeason();
        }
        if (s == null) {
            Service.gI().sendThongBaoOK(pl, "Hiện chưa có sự kiện nào.\n" + upcomingText());
            return;
        }
        nro.models.shop.Shop shop = new nro.models.shop.Shop();
        shop.id = -1;
        shop.npcId = (byte) (quyLao ? 13 : 81);
        shop.tagName = quyLao ? SHOP_QUYLAO : SHOP_CHICHI;
        nro.models.shop.TabShop tab = new nro.models.shop.TabShop();
        tab.shop = shop;
        tab.id = -1;
        tab.name = quyLao ? "Đổi\nthưởng" : bf == 1 || (bf == 0 && BLACK_FRIDAY_NAME.equals(s.name)) ? "Black\nFriday" : "Shop\nsự kiện";
        Map<Integer, Exchange> map = new LinkedHashMap<>();
        // Chi Chi: 2 sự kiện cùng bật thì đồ sự kiện trước ở trên, sự kiện sau ở dưới
        List<Exchange> all = new ArrayList<>();
        for (Season se : quyLao ? List.of(s) : activeByStart()) {
            if (!quyLao && bf != 0 && BLACK_FRIDAY_NAME.equals(se.name) != (bf == 1)) {
                continue;
            }
            all.addAll(se.exchanges);
        }
        for (Exchange e : all) {
            boolean ok = quyLao ? isPointGroup(e.group) && e.costPoint > 0 : isShopGroup(e.group);
            if (!ok || e.need.length > 0 || e.openNow || map.containsKey(e.rewardItem)) {
                continue;
            }
            nro.models.shop.ItemShop is = shopItem(tab, e);
            if (quyLao) {
                is.typeSell = 0; // trừ điểm sự kiện
                is.iconSpec = ICON_EVENT_POINT; // giá hiện kèm icon ngôi sao (điểm), không phải đồng vàng
                is.cost = e.costPoint;
            } else if (e.gem > 0) {
                is.typeSell = 1;
                is.cost = e.gem;
            } else if (e.ruby > 0) {
                is.typeSell = 3;
                is.cost = e.ruby;
            } else {
                is.typeSell = 0;
                is.cost = (int) Math.min(Integer.MAX_VALUE, e.gold);
            }
            tab.itemShops.add(is);
            map.put(e.rewardItem, e);
        }
        if (map.isEmpty()) {
            Service.gI().sendThongBaoOK(pl, quyLao ? "Sự kiện " + s.name + " chưa có quà đổi điểm" : "Sự kiện " + s.name + " chưa có cửa hàng");
            return;
        }
        shop.tabShops.add(tab);
        shopOpen.put(pl.id, map);
        if (quyLao) {
            nro.models.shop.ShopService.gI().openCustomSpecShop(pl, shop);
        } else {
            nro.models.shop.ShopService.gI().openCustomShop(pl, shop);
        }
    }

    private static final int HALLOWEEN = 1;

    /** Món trong cửa hàng sự kiện: chỉ số, dòng hạn dùng ("Hạn sử dụng X ngày" / "hoặc vĩnh viễn" / không dòng = vĩnh viễn), "Không giao dịch". */
    private nro.models.shop.ItemShop shopItem(nro.models.shop.TabShop tab, Exchange e) {
        nro.models.shop.ItemShop is = new nro.models.shop.ItemShop();
        is.tabShop = tab;
        is.id = e.id;
        is.temp = ItemService.gI().getTemplate(e.rewardItem);
        try {
            is.options.addAll(Event2026Service.gI().createItem(e.rewardItem, 1, e.rewardDays.length > 0 ? e.rewardDays[0] : 0).itemOptions);
        } catch (Exception ignored) {
        }
        is.options.removeIf(o -> o.optionTemplate != null && (o.optionTemplate.id == 93 || o.optionTemplate.id == 231 || o.optionTemplate.id == OPT_VINH_VIEN));
        if (e.rewardDays.length == 1 && e.permRate <= 0) {
            is.options.add(new Item.ItemOption(93, e.rewardDays[0]));
        } else if (e.rewardDays.length > 0) {
            is.options.add(new Item.ItemOption(231, 0));
        }
        Item probe = ItemService.gI().createNewItem((short) e.rewardItem);
        probe.itemOptions.addAll(is.options);
        is.options.clear();
        is.options.addAll(noTrade(probe).itemOptions);
        // dòng hạn dùng ("Hạn sử dụng # ngày" / "Hạn sử dụng hoặc vĩnh viễn") nằm dưới dòng "Không thể giao dịch"
        java.util.List<Item.ItemOption> hsd = new java.util.ArrayList<>();
        is.options.removeIf(o -> o.optionTemplate != null && (o.optionTemplate.id == 93 || o.optionTemplate.id == 231) && hsd.add(o));
        is.options.addAll(hsd);
        return is;
    }

    /** Icon "điểm sự kiện" hiện cạnh giá ở cửa hàng đổi điểm Quy Lão (icon vật phẩm Ngôi sao). */
    public static final int ICON_EVENT_POINT = 14116; // đồng xu NRO như bản chính thức
    /** Dòng "Vĩnh viễn" hiện trong cửa hàng sự kiện */
    public static final int OPT_VINH_VIEN = 295; // dòng riêng server (bảng chính thức không có), trước 266

    /** Mua 1 món trong cửa hàng sự kiện: đi qua công thức đổi (trừ tiền / điểm, hạn dùng, điểm top, điểm sự kiện). */
    /** Đồ đổi / mua ở sự kiện thêm dòng "Không giao dịch" (option 30), kể cả CT, đeo lưng, pet, ván bay, bóng mờ; tiền tệ (vàng, thỏi vàng, ngọc rồng) không thêm. */
    static Item noTrade(Item it) {
        if (it == null || it.template == null) {
            return it;
        }
        int t = it.template.type, id = it.template.id;
        if (id == 457 || id == 2032 || id == 1369 || id == 1370 || (id >= 14 && id <= 20) || // Hộp trà / Hộp trà hoa cúc 20/11: giao dịch được
                 t == 9 || t == 10 || t == 34 || it.getOptionById(30) != null) {
            return it;
        }
        int at = it.itemOptions.size(); // "Không thể giao dịch" đặt trên dòng hạn sử dụng
        for (int k = 0; k < it.itemOptions.size(); k++) {
            Item.ItemOption o = it.itemOptions.get(k);
            if (o != null && o.optionTemplate != null && (o.optionTemplate.id == 93 || o.optionTemplate.id == 231)) {
                at = k;
                break;
            }
        }
        it.itemOptions.add(at, new Item.ItemOption(30, 0));
        return it;
    }

    /** Món giảm giá shop Black Friday (theo diễn đàn): cần trên 10 tỷ sức mạnh hoặc có Fan cứng */
    private static final java.util.Set<Integer> BF_SALE = java.util.Set.of(549, 632, 454, 194, 1541, 744, 584, 524, 525, 630, 631, 2021, 1113);

    public void buyFromEventShop(Player pl, int tempId) {
        Service.gI().hideWaitDialog(pl);
        Service.gI().sendMoney(pl); // hộp "Xin chờ" giữa màn hình của shop chỉ tắt khi client nhận tin tiền (msg 6), -99 không tắt được
        Map<Integer, Exchange> m = shopOpen.get(pl.id);
        Exchange e = m == null ? null : m.get(tempId);
        if (e == null || e.season == null || !e.season.active) {
            Service.gI().sendThongBao(pl, "Sự kiện đã kết thúc");
            return;
        }
        if (BLACK_FRIDAY_NAME.equals(e.season.name) && BF_SALE.contains(e.rewardItem)
                && (pl.nPoint == null || pl.nPoint.power <= 10_000_000_000L) && !nro.models.player_badges.BadgesService.hasFanCung(pl)) {
            Service.gI().sendThongBao(pl, "Nhân vật trên 10 tỷ sức mạnh hoặc có danh hiệu Fan cứng mới mua được vật phẩm Black Friday");
            return;
        }
        if (maxTimes(pl, e) <= 0) {
            Service.gI().sendThongBao(pl, e.costPoint > 0 ? "Bạn không đủ điểm sự kiện (cần " + e.costPoint + ")" : "Bạn không đủ tiền để mua");
            return;
        }
        nro.models.player_system.Template.ItemTemplate t = ItemService.gI().getTemplate(e.rewardItem);
        if (t == null || !t.isUpToUp) { // món không gộp được (cải trang, đeo lưng...): mua 1 cái như cũ
            exchange(pl, e, 1);
            Service.gI().sendMoney(pl);
            return;
        }
        // món gộp được: như bản chính thức, hỏi số lượng muốn mua (gợi ý tối đa có thể mua)
        pendingBuy.put(pl.id, tempId);
        nro.models.services_func.Input.gI().createForm(pl, nro.models.services_func.Input.EVENT_SHOP_QTY,
                "Bạn muốn mua bao nhiêu [" + e.name.replace("\n", " ") + "] ?",
                new nro.models.services_func.Input.SubInput("Số lượng (tối đa có thể mua " + maxTimes(pl, e) + ")", nro.models.services_func.Input.NUMERIC));
    }

    private final Map<Long, Integer> pendingBuy = new ConcurrentHashMap<>();

    /** Nhập số lượng ở cửa hàng sự kiện xong: mua n lần, nhân vật nói "Bạn đã mua thành công n <tên>". */
    public void buyFromEventShopQty(Player pl, String text) {
        Integer tempId = pendingBuy.remove(pl.id);
        Map<Integer, Exchange> m = shopOpen.get(pl.id);
        Exchange e = m == null || tempId == null ? null : m.get(tempId);
        if (e == null || e.season == null || !e.season.active) {
            Service.gI().sendThongBao(pl, "Sự kiện đã kết thúc");
            return;
        }
        int n;
        try {
            n = Integer.parseInt(text.trim());
        } catch (Exception ex) {
            Service.gI().sendThongBao(pl, "Số lượng không hợp lệ");
            return;
        }
        int max = maxTimes(pl, e);
        if (n <= 0) {
            Service.gI().sendThongBao(pl, "Số lượng không hợp lệ");
            return;
        }
        if (n > max) {
            Service.gI().sendThongBao(pl, max <= 0 ? (e.costPoint > 0 ? "Bạn không đủ điểm sự kiện" : "Bạn không đủ tiền để mua") : "Chỉ có thể mua tối đa " + max);
            return;
        }
        int before = count(pl, e.rewardItem);
        exchange(pl, e, n);
        Service.gI().sendMoney(pl);
        if (count(pl, e.rewardItem) > before) {
            Service.gI().sendThongBao(pl, "Bạn đã mua thành công " + n + " " + e.name.replace("\n", " "));
        }
    }

    /** Bot: mua đồ có tính điểm đua top ở cửa hàng sự kiện (hộp Chi Chi...) để leo top như người chơi, chừa lại ngọc / vàng. */
    public void botBuyTopItems(Player pl) {
        for (Season s : activeSeasons()) {
            for (Exchange e : s.exchanges) {
                if (e.topId <= 0 || !isShopGroup(e.group) || e.need.length > 0 || e.costPoint > 0) {
                    continue;
                }
                int times;
                if (e.gem > 0) {
                    times = (int) Math.min(10, (pl.inventory.gem - 5_000L) / e.gem);
                } else if (e.gold > 0) {
                    times = (int) Math.min(10, (pl.inventory.gold - 500_000_000L) / e.gold);
                } else {
                    continue;
                }
                times = Math.min(times, maxTimes(pl, e));
                if (times > 0 && InventoryService.gI().getCountEmptyBag(pl) > 2) {
                    exchange(pl, e, times);
                }
            }
        }
    }

    /** Danh sách đua top cho panel. */
    public List<java.util.Map<String, Object>> panelTops() {
        List<java.util.Map<String, Object>> out = new ArrayList<>();
        for (Top t : tops.values()) {
            java.util.Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.id);
            m.put("season", t.season != null ? t.season.name : "");
            m.put("name", topName(t));
            m.put("active", t.season != null && t.season.active);
            m.put("end", t.season != null && t.season.end != null ? t.season.end.toString() : "");
            m.put("rewards", t.rewards.size());
            out.add(m);
        }
        return out;
    }

    public List<Top> currentTops() {
        List<Top> out = new ArrayList<>();
        for (Season s : activeByStart()) {
            List<Top> ts = new ArrayList<>(s.tops);
            ts.sort(java.util.Comparator.comparingInt(t -> TOP_ORDER.getOrDefault(t.id, t.id))); // 20/11 như bản chính thức
            for (Top t : ts) {
                if (!closedTops.contains(t.id) && !hiddenTop(t)) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    /** Thứ tự nút top ở Chi Chi (20/11: Giao 7 viên ngọc rồng, Hộp quà 20-11 VIP, Hộp quà 20-11, Giấy tốt nghiệp). */
    private static final Map<Integer, Integer> TOP_ORDER = Map.of(802, 0, 803, 1, 801, 2, 805, 3);

    /** Sự kiện đang chạy, sự kiện bắt đầu trước đứng trước. */
    public List<Season> activeByStart() {
        List<Season> list = activeSeasons();
        list.sort(java.util.Comparator.comparing((Season x) -> x.start == null ? LocalDate.MAX : x.start).thenComparingInt(x -> x.id));
        return list;
    }

    public String topName(Top t) {
        return t.name.replace("\n", " ");
    }

    /** Lời Chi Chi khi chọn 1 đua top (như video). */
    public String topIntro(Top t) {
        Season s = t.season;
        StringBuilder sb = new StringBuilder("Sự kiện đua Top " + topName(t) + " nhận quà khủng\n");
        if (s != null && topEnd(s) != null) {
            long left = Math.max(0, ChronoUnit.DAYS.between(today(), topEnd(s)) + 1);
            sb.append("Kết thúc và trao giải sau: (").append(left).append(" ngày nữa)\n");
            sb.append("Hạn chót nhận giải: (").append(left + CLAIM_DAYS).append(" ngày nữa)\n");
        } else {
            sb.append("Kết thúc và trao giải khi sự kiện kết thúc\n");
        }
        sb.append("Đến gặp Chi Chi để nhận giải nhé\nCần ít nhất ").append(MIN_TOP_POINT).append(" điểm để vào TOP");
        return sb.toString();
    }

    int[] myPoint(Top t, Player pl) {
        try (Connection con = LocalManager.getConnection()) {
            int pts = 0;
            try (PreparedStatement ps = con.prepareStatement("select points from season_event_point where top_id = ? and player_id = ?")) {
                ps.setInt(1, t.id);
                ps.setLong(2, pl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        pts = rs.getInt(1);
                    }
                }
            }
            int rank = 0;
            if (pts >= MIN_TOP_POINT) {
                try (PreparedStatement ps = con.prepareStatement("select count(*) from season_event_point where top_id = ? and (points > ? or (points = ? and player_id < ?))")) {
                    ps.setInt(1, t.id);
                    ps.setInt(2, pts);
                    ps.setInt(3, pts);
                    ps.setLong(4, pl.id);
                    try (ResultSet rs = ps.executeQuery()) {
                        rank = rs.next() ? rs.getInt(1) + 1 : 0;
                    }
                }
            }
            return new int[]{pts, rank};
        } catch (Exception e) {
            return new int[]{0, 0};
        }
    }

    /** Nút "Xem điểm". */
    public String viewPoint(Top t, Player pl) {
        int[] p = myPoint(t, pl);
        if (p[0] < MIN_TOP_POINT) {
            return "Chưa đủ điểm vào TOP (ít nhất là " + MIN_TOP_POINT + " điểm)\nĐiểm của bạn: " + p[0];
        }
        return "Top " + p[1] + " " + topName(t) + " với " + p[0] + " điểm";
    }

    /** Bảng Top 100 dạng danh sách (như video). */
    public void showTop100(Player pl, Top t) {
        new Thread(() -> {
            try (Connection con = LocalManager.getConnection();
                    PreparedStatement ps = con.prepareStatement("select player_id, points, updated_at from season_event_point where top_id = ? and points >= "
                            + MIN_TOP_POINT + " order by points desc, player_id limit 100")) {
                ps.setInt(1, t.id);
                List<long[]> rows = new ArrayList<>(); // {id, điểm, lần cuối cộng điểm}
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        rows.add(new long[]{rs.getLong(1), rs.getInt(2), rs.getTimestamp(3).getTime()});
                    }
                }
                if (rows.isEmpty()) { // đua top đã chốt: điểm đã xoá, lấy bảng xếp hạng lúc chốt
                    try (PreparedStatement p2 = con.prepareStatement("select player_id, points, created_at from season_event_reward_pending where top_id = ? order by rank_no limit 100")) {
                        p2.setInt(1, t.id);
                        try (ResultSet rs = p2.executeQuery()) {
                            while (rs.next()) {
                                java.sql.Timestamp ts = rs.getTimestamp(3);
                                rows.add(new long[]{rs.getLong(1), rs.getLong(2), ts == null ? System.currentTimeMillis() : ts.getTime()});
                            }
                        }
                    }
                }
                if (rows.isEmpty()) {
                    Service.gI().sendThongBaoOK(pl, "Chưa có ai đủ " + MIN_TOP_POINT + " điểm vào TOP " + topName(t));
                    return;
                }
                nro.models.network.Message msg = new nro.models.network.Message(-96);
                msg.writer().writeByte(0);
                msg.writer().writeUTF("Top 100");
                List<Long> ids = new ArrayList<>();
                for (long[] r : rows) {
                    if (!nro.models.Bot.BotWorld.isBotId(r[0]) || nro.models.Bot.BotWorld.gI().find(r[0]) != null) {
                        ids.add(r[0]); // bot đang không online thì bỏ qua như trước
                    }
                }
                Map<Long, Object[]> looks = TopLook.of(ids);
                List<Object[]> list = new ArrayList<>(); // {id, name, head, body, leg, "x giờ trước"}
                for (long[] r : rows) {
                    Object[] lk = ids.contains(r[0]) ? looks.get(r[0]) : null;
                    if (lk != null) {
                        list.add(new Object[]{r[0], lk[0], lk[1], lk[2], lk[3], ago(r[2])});
                    }
                }
                msg.writer().writeByte(list.size());
                for (int i = 0; i < list.size(); i++) {
                    Object[] e = list.get(i);
                    msg.writer().writeInt(i + 1);
                    msg.writer().writeInt((int) (long) (Long) e[0]);
                    msg.writer().writeShort((Integer) e[2]);
                    if (pl.getSession() != null && pl.getSession().version > 214) {
                        msg.writer().writeShort(-1);
                    }
                    msg.writer().writeShort((Integer) e[3]);
                    msg.writer().writeShort((Integer) e[4]);
                    msg.writer().writeUTF((String) e[1]);
                    msg.writer().writeUTF((String) e[5]); // như bản chính thức: bên phải dòng (client tự ghi "Hạng: N")
                    msg.writer().writeUTF("...");
                }
                pl.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                Logger.error("Lỗi xem top 100: " + e.getMessage() + "\n");
            }
        }, "Top100").start();
    }

    /** "5 phút trước", "2 giờ trước", "4 ngày trước". */
    static String ago(long time) {
        long sec = Math.max(0, (System.currentTimeMillis() - time) / 1000);
        return sec >= 86400 ? sec / 86400 + " ngày trước" : sec >= 3600 ? sec / 3600 + " giờ trước"
                : sec >= 60 ? sec / 60 + " phút trước" : "Vừa xong";
    }

    public boolean hasPendingReward(Player pl) {
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement("select 1 from season_event_reward_pending where player_id = ? and (created_at is null or datediff(now(), created_at) < " + CLAIM_DAYS + ") limit 1")) {
            ps.setLong(1, pl.id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }

    /** Hủy vật phẩm có hạn sử dụng trong hành trang. bongMo = chỉ bóng mờ còn dưới 35 ngày. Trả về số món đã hủy (dryRun: chỉ đếm). */
    public int destroyTimedItems(Player pl, boolean bongMo, boolean dryRun) {
        int n = 0;
        synchronized (pl) {
            for (int i = 0; i < pl.inventory.itemsBag.size(); i++) {
                Item it = pl.inventory.itemsBag.get(i);
                if (it == null || !it.isNotNullItem()) {
                    continue;
                }
                int days = -1;
                for (Item.ItemOption io : it.itemOptions) {
                    if (io.optionTemplate.id == 93) {
                        days = io.param;
                    }
                }
                boolean match = bongMo ? days >= 0 && days < 35 && it.template.name.toLowerCase().startsWith("bóng mờ") : days >= 0;
                if (match) {
                    n++;
                    if (!dryRun) {
                        pl.inventory.itemsBag.set(i, ItemService.gI().createItemNull());
                    }
                }
            }
        }
        if (!dryRun && n > 0) {
            InventoryService.gI().sendItemBags(pl);
        }
        return n;
    }

    // ------------------------------------------------------------------ bật / tắt tay (lưu database)
    private static void ensureForceTable(Connection con) throws Exception {
        try (java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists season_event_force (event_id int primary key, force_on tinyint not null)");
        }
    }

    private void loadForced(Connection con) {
        try {
            ensureForceTable(con);
            Map<Integer, Boolean> m = new HashMap<>();
            try (PreparedStatement ps = con.prepareStatement("select event_id, force_on from season_event_force"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    m.put(rs.getInt(1), rs.getInt(2) == 1);
                }
            }
            forced.clear();
            forced.putAll(m);
        } catch (Exception e) {
            Logger.error("Không đọc được bật / tắt tay sự kiện: " + e.getMessage() + "\n");
        }
    }

    private void saveForced(int id) {
        try (Connection con = LocalManager.getConnection()) {
            ensureForceTable(con);
            Boolean f = forced.get(id);
            if (f == null) {
                try (PreparedStatement ps = con.prepareStatement("delete from season_event_force where event_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement("replace into season_event_force (event_id, force_on) values (?, ?)")) {
                    ps.setInt(1, id);
                    ps.setInt(2, f ? 1 : 0);
                    ps.executeUpdate();
                }
            }
        } catch (Exception e) {
            Logger.error("Không lưu được bật / tắt tay sự kiện: " + e.getMessage() + "\n");
        }
    }

    /** Danh sách sự kiện cho menu admin trong game. */
    public synchronized String adminList() {
        StringBuilder sb = new StringBuilder("|7|Sự kiện\n|1|");
        for (Season s : seasons.values()) {
            Boolean f = forced.get(s.id);
            sb.append(s.id).append(". ").append(s.name).append(": ").append(s.active ? "ĐANG CHẠY" : "tắt")
                    .append(f == null ? (s.enabled ? " (tự động theo lịch)" : " (chỉ bật tay)") : f ? " (bật tay)" : " (tắt tay)").append('\n');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ admin
    public synchronized String admin(String args) {
        String[] a = args.trim().split("\\s+");
        String cmd = a.length > 0 ? a[0] : "";
        try {
            switch (cmd) {
                case "bat", "tat", "tudong" -> {
                    int id = Integer.parseInt(a[1]);
                    if (!seasons.containsKey(id)) {
                        return "Không có sự kiện id " + id;
                    }
                    if (cmd.equals("bat")) {
                        forced.put(id, true);
                    } else if (cmd.equals("tat")) {
                        forced.put(id, false);
                    } else {
                        forced.remove(id);
                        seasons.get(id).enabled = true; // tự động: tới lịch là tự chạy
                        try (Connection con = LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("update season_event set enabled = 1 where id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        } catch (Exception e) {
                            Logger.error("Không lưu được tự động sự kiện: " + e.getMessage() + "\n");
                        }
                    }
                    saveForced(id); // giữ lại sau khi khởi động lại server
                    update();
                    return seasons.get(id).name + ": " + (seasons.get(id).active ? "đang chạy" : "đã tắt");
                }
                case "hen" -> { // hen <id> <từ ngày|-> <đến ngày|->: đặt thời gian sự kiện phụ
                    Season s = seasons.get(Integer.parseInt(a[1]));
                    if (s == null || !s.sub) {
                        return "Chỉ đặt thời gian cho sự kiện phụ";
                    }
                    LocalDate from = a.length > 2 && !a[2].equals("-") ? LocalDate.parse(a[2]) : null;
                    LocalDate to = a.length > 3 && !a[3].equals("-") ? LocalDate.parse(a[3]) : null;
                    if (from != null && to != null && to.isBefore(from)) {
                        return "Ngày kết thúc phải sau ngày bắt đầu";
                    }
                    try (Connection con = LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("update season_event set start_at = ?, end_at = ? where id = ?")) {
                        ps.setObject(1, from == null ? null : java.sql.Date.valueOf(from));
                        ps.setObject(2, to == null ? null : java.sql.Date.valueOf(to));
                        ps.setInt(3, s.id);
                        ps.executeUpdate();
                    }
                    s.from = from;
                    s.to = to;
                    update();
                    return s.name + ": " + (from == null ? "từ lúc bật" : from) + " → " + (to == null ? "khi tắt" : to) + (s.active ? " (đang chạy)" : "");
                }
                case "chottopql" -> {
                    Top t = tops.get(Event2026Service.QL_TOP_ID);
                    return t == null ? "Chưa có đua top Quy Lão" : "Đã chốt top Quy Lão: " + closeTop(t) + " người nhận quà ở Chi Chi";
                }
                case "reload" -> {
                    load();
                    Event2026Service.gI().reloadBoxes();
                    update();
                    return "Đã nạp lại " + seasons.size() + " sự kiện và hộp quà";
                }
                case "ngay" -> {
                    testDate = a.length > 1 ? LocalDate.parse(a[1]) : null;
                    update();
                    return "Ngày sự kiện: " + today() + (testDate != null ? " (giả lập)" : "");
                }
                case "rongtype" -> {
                    nro.models.services.shenron.RongXuong.dragonType = Integer.parseInt(a[1]);
                    return "Rồng Xương hiện bằng: " + (Integer.parseInt(a[1]) < 0 ? "hiệu ứng 51" : "hình rồng client loại " + a[1]);
                }
                case "zombie" -> {
                    int m = a.length > 1 ? Integer.parseInt(a[1]) : 15;
                    nro.models.boss.event.Halloween.Zombie.force(m);
                    return "Zombie xuất hiện trong " + m + " phút tới (cần sự kiện Halloween đang chạy)";
                }
                case "top" -> {
                    StringBuilder sb = new StringBuilder("Các đua top (sukien chottop <id>):\n");
                    for (Top t : tops.values()) {
                        sb.append(t.id).append(". ").append(t.season.name).append(" - ").append(t.name.replace("\n", " ")).append("\n");
                    }
                    return sb.toString();
                }
                case "chottop" -> {
                    Top t = tops.get(Integer.parseInt(a[1]));
                    if (t == null) {
                        return "Không có đua top id " + a[1];
                    }
                    return "Đã chốt top " + t.name.replace("\n", " ") + ": " + closeTop(t) + " người nhận quà";
                }
                default -> {
                }
            }
        } catch (Exception e) {
            return "Sai lệnh: " + e.getMessage();
        }
        return statusText();
    }

    public String statusText() {
        StringBuilder sb = new StringBuilder("Sự kiện theo mùa (hôm nay " + fmt(today()) + ")\n");
        for (Season s : seasons.values()) {
            sb.append(s.id).append(". ").append(s.name).append(": ");
            if (s.active) {
                sb.append("ĐANG CHẠY");
                if (s.end != null) {
                    sb.append(" đến ").append(fmt(s.end));
                }
            } else {
                LocalDate[] w = next(s, today());
                sb.append(s.enabled ? "tắt" : "đã tắt trong DB");
                if (w != null) {
                    sb.append(", lần tới ").append(fmt(w[0])).append(" - ").append(fmt(w[1]));
                }
            }
            Boolean f = forced.get(s.id);
            if (f != null) {
                sb.append(f ? " (bật tay)" : " (tắt tay)");
            }
            if (!s.spawned.isEmpty()) {
                long inMap = s.spawned.stream().filter(b -> b.zone != null).count();
                sb.append(", ").append(s.spawned.size()).append(" boss (").append(inMap).append(" đang ở bản đồ)");
            }
            sb.append("\n");
        }
        sb.append("Lệnh: sukien bat|tat|tudong <id>, sukien reload, sukien ngay yyyy-mm-dd, sukien top, sukien chottop <id>, sukien zombie [phút], sukien rongtype <số>");
        return sb.toString();
    }

    private String upcomingText() {
        LocalDate d = today();
        Season best = null;
        LocalDate[] bw = null;
        for (Season s : seasons.values()) {
            LocalDate[] w = s.enabled ? next(s, d) : null;
            if (w != null && (bw == null || w[0].isBefore(bw[0]))) {
                best = s;
                bw = w;
            }
        }
        return best == null ? "" : "Sự kiện tiếp theo: " + best.name + " từ " + fmt(bw[0]) + " đến " + fmt(bw[1]);
    }

    private static String fmt(LocalDate d) {
        return String.format("%02d/%02d/%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }
}
