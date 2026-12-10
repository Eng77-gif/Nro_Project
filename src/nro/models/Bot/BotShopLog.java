package nro.models.Bot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import nro.models.data.LocalManager;
import nro.models.utils.Logger;

/**
 * Sổ buôn bán của tài khoản bot (kho thật, không tính bot giả lập BotGiaoDich / BotWorld.consign): theo nhóm A (luật + câu mẫu)
 * / B (thêm model hiểu câu khó, viết lời đáp) và kênh (khu / riêng / thế giới) đếm hội thoại, báo giá, giữ hàng, đơn xong, huỷ
 * theo lý do, doanh thu, giá vốn, tiền thu mua, thời gian phản hồi, số tin công khai; ký gửi đếm phí đăng và thỏi thực nhận.
 * Lưu ở bảng bot_shop_stat cùng BotWorld.saveAll.
 */
public final class BotShopLog {

    private BotShopLog() {
    }

    static final String[] CH = {"khu", "riêng", "thế giới"};
    private static final Map<String, Long> N = new TreeMap<>(); // "A|khu|done" -> số
    private static final Map<String, Deque<Long>> RT = new java.util.HashMap<>(); // "A|khu" -> 300 lần phản hồi gần nhất (ms)
    private static final Map<Long, long[]> COST = new java.util.HashMap<>(); // botId * 1000 + món -> {số lượng, tổng giá vốn}
    private static final Deque<String> RECENT = new ArrayDeque<>();
    private static volatile boolean loaded, dirty;

    static synchronized void add(String group, int ch, String k, long v) {
        N.merge(group + "|" + CH[ch] + "|" + k, v, Long::sum);
        dirty = true;
    }

    static synchronized void cancel(String group, int ch, String reason) {
        add(group, ch, "huỷ", 1);
        add(group, ch, "huỷ: " + reason, 1);
        note("huỷ (" + reason + ")");
    }

    static synchronized void rt(String group, int ch, long ms) {
        Deque<Long> d = RT.computeIfAbsent(group + "|" + CH[ch], k -> new ArrayDeque<>());
        d.addLast(ms);
        while (d.size() > 300) {
            d.removeFirst();
        }
    }

    /** Bot thu mua của khách: ghi giá vốn. */
    static synchronized void bought(String group, int ch, long botId, int item, int qty, long gold) {
        long[] c = COST.computeIfAbsent(botId * 1000 + item, k -> new long[2]);
        c[0] += qty;
        c[1] += gold;
        add(group, ch, "đơn xong", 1);
        add(group, ch, "tiền thu mua", gold);
        note("thu mua " + qty + " món " + item + " giá " + gold);
    }

    /** Bot bán cho khách: doanh thu, giá vốn theo giá thu mua bình quân (món không rõ giá vốn đếm riêng). */
    static synchronized void sold(String group, int ch, long botId, int item, int qty, long gold) {
        long[] c = COST.get(botId * 1000 + item);
        int known = c == null ? 0 : (int) Math.min(qty, c[0]);
        long cost = known == 0 ? 0 : c[1] / c[0] * known;
        if (known > 0) {
            c[1] -= cost;
            c[0] -= known;
        }
        add(group, ch, "đơn xong", 1);
        add(group, ch, "doanh thu", gold);
        add(group, ch, "giá vốn", cost);
        add(group, ch, "doanh thu có giá vốn", known == qty ? gold : gold * known / qty);
        if (known < qty) {
            add(group, ch, "món chưa rõ giá vốn", qty - known);
        }
        note("bán " + qty + " món " + item + " giá " + gold);
    }

    // shortcut: giá vốn món mua ở chợ chỉ giữ trong bộ nhớ, khởi động lại thì lô cũ thành "chưa rõ giá vốn"; lưu bảng nếu cần lãi lô qua nhiều ngày
    private static final Map<Long, long[]> TV_COST = new java.util.HashMap<>(); // botId * 10000 + món -> {số lượng, tổng thỏi}

    /** Bot mua lô ở chợ bằng thỏi: ghi giá vốn theo thỏi (không trộn với vàng của giao dịch tay). */
    static synchronized void consignBought(long botId, int item, int qty, int thoi) {
        long[] c = TV_COST.computeIfAbsent(botId * 10000 + item, k -> new long[2]);
        c[0] += qty;
        c[1] += thoi;
        consign("thỏi mua", thoi);
        note("chợ: mua " + qty + " món " + item + " giá " + thoi + " thỏi");
    }

    /** Giá vốn (thỏi) của qty món, -1 nếu chưa rõ. */
    static synchronized long consignCost(long botId, int item, int qty) {
        long[] c = TV_COST.get(botId * 10000 + item);
        return c == null || c[0] < qty ? -1 : (long) Math.ceil((double) c[1] * qty / c[0]);
    }

    /** Lô ký gửi đã bán và bot đã nhận tiền: ghi riêng từng loại tiền; lô thỏi rõ giá vốn thì tính lãi sau phí đăng 1 thỏi. */
    static synchronized void consignSold(long botId, int item, int qty, long got, boolean gem) {
        consign(gem ? "ngọc nhận" : "thỏi nhận", got);
        long cost = gem ? -1 : consignCost(botId, item, qty);
        if (cost >= 0) {
            long[] c = TV_COST.get(botId * 10000 + item);
            c[0] -= qty;
            c[1] -= cost;
            consign("lãi lô", got - 1 - cost);
            consign("lô rõ giá vốn", 1);
        }
        note("chợ: bán " + qty + " món " + item + ", nhận " + got + (gem ? " ngọc" : " thỏi") + (cost >= 0 ? ", lãi " + (got - 1 - cost) + " thỏi" : ""));
    }

    /** Ký gửi (thỏi vàng): phí đăng, thỏi thực nhận khi đồ bán được. */
    static synchronized void consign(String k, long thoi) {
        N.merge("ký gửi|" + k, thoi, Long::sum);
        dirty = true;
    }

    static synchronized void note(String s) {
        RECENT.addFirst(java.time.LocalTime.now().withNano(0) + " " + s);
        while (RECENT.size() > 30) {
            RECENT.removeLast();
        }
    }

    private static long n(String g, String ch, String k) {
        return N.getOrDefault(g + "|" + ch + "|" + k, 0L);
    }

    private static long p95(String key) {
        Deque<Long> d = RT.get(key);
        if (d == null || d.isEmpty()) {
            return -1;
        }
        List<Long> l = new ArrayList<>(d);
        java.util.Collections.sort(l);
        return l.get(Math.min(l.size() - 1, (int) Math.ceil(l.size() * 0.95) - 1));
    }

    /** Số liệu cho panel: mỗi nhóm x kênh một dòng, lý do huỷ, ký gửi, nhật ký gần đây. */
    public static synchronized Map<String, Object> panel() {
        List<String> lines = new ArrayList<>();
        for (String g : new String[]{"A", "B"}) {
            for (String ch : CH) {
                long conv = n(g, ch, "hội thoại");
                if (conv == 0 && n(g, ch, "tin công khai") == 0) {
                    continue;
                }
                long done = n(g, ch, "đơn xong"), cancel = n(g, ch, "huỷ"), rev = n(g, ch, "doanh thu"), cost = n(g, ch, "giá vốn");
                long withCost = n(g, ch, "doanh thu có giá vốn"), pub = n(g, ch, "tin công khai"), t = p95(g + "|" + ch);
                lines.add("Nhóm " + g + " · " + ch + ": " + conv + " hội thoại, " + n(g, ch, "báo giá") + " báo giá, " + n(g, ch, "giữ hàng") + " giữ hàng, "
                        + done + " đơn xong (" + pct(done, conv) + "), huỷ " + cancel + " (" + pct(cancel, done + cancel) + ")"
                        + "\n  doanh thu " + BotShop.fmt(rev) + ", lãi trên phần có giá vốn " + BotShop.fmt(withCost - cost)
                        + (n(g, ch, "món chưa rõ giá vốn") > 0 ? " (" + n(g, ch, "món chưa rõ giá vốn") + " món chưa rõ giá vốn)" : "")
                        + ", thu mua " + BotShop.fmt(n(g, ch, "tiền thu mua"))
                        + "\n  phản hồi p95 " + (t < 0 ? "-" : String.format("%.1f giây", t / 1000.0)) + ", tin công khai / đơn " + (done == 0 ? pub + " / 0" : String.format("%.1f", (double) pub / done))
                        + (n(g, ch, "model hiểu câu") > 0 ? ", model hiểu được " + n(g, ch, "model hiểu câu") + " câu" : ""));
            }
        }
        Map<String, Long> why = new TreeMap<>();
        for (Map.Entry<String, Long> e : N.entrySet()) {
            int i = e.getKey().indexOf("huỷ: ");
            if (i >= 0) {
                why.merge(e.getKey().substring(i + 5), e.getValue(), Long::sum);
            }
        }
        long fee = N.getOrDefault("ký gửi|phí đăng", 0L), got = N.getOrDefault("ký gửi|thỏi nhận", 0L);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("lines", lines);
        out.put("cancel", why);
        out.put("consign", "Ký gửi: " + N.getOrDefault("ký gửi|tin đăng", 0L) + " tin (bị từ chối " + N.getOrDefault("ký gửi|bị từ chối", 0L) + "), phí đăng " + fee
                + " thỏi, thực nhận " + got + " thỏi và " + N.getOrDefault("ký gửi|ngọc nhận", 0L) + " ngọc (tính riêng, không quy đổi), mua vào " + N.getOrDefault("ký gửi|thỏi mua", 0L)
                + " thỏi; lãi sau phí " + N.getOrDefault("ký gửi|lãi lô", 0L) + " thỏi trên " + N.getOrDefault("ký gửi|lô rõ giá vốn", 0L) + " lô rõ giá vốn");
        out.put("recent", new ArrayList<>(RECENT));
        out.put("note", "Nhóm B chỉ chạy khi bật AI chat; tắt AI thì mọi bot dùng nhóm A. So sánh trên cùng kho, giá, luật giao dịch và khung giờ.");
        return out;
    }

    private static String pct(long a, long b) {
        return b <= 0 ? "-" : Math.round(100.0 * a / b) + "%";
    }

    public static synchronized void reset() {
        N.clear();
        RT.clear();
        RECENT.clear();
        dirty = true;
        try {
            LocalManager.executeUpdate("delete from bot_shop_stat");
        } catch (Exception e) {
            Logger.error("Bot: không xoá được bot_shop_stat: " + e.getMessage() + "\n");
        }
    }

    static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (java.sql.Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists bot_shop_stat (k varchar(160) primary key, v bigint not null)");
            try (java.sql.ResultSet rs = st.executeQuery("select k, v from bot_shop_stat")) {
                synchronized (BotShopLog.class) {
                    while (rs.next()) {
                        String k = rs.getString(1);
                        if (k.startsWith("cost|")) {
                            String[] p = k.split("\\|");
                            COST.computeIfAbsent(Long.parseLong(p[1]), x -> new long[2])[p[2].equals("q") ? 0 : 1] = rs.getLong(2);
                        } else {
                            N.put(k, rs.getLong(2));
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Bot: không đọc được bot_shop_stat: " + e.getMessage() + "\n");
        }
    }

    static void save() {
        Map<String, Long> all = new TreeMap<>();
        synchronized (BotShopLog.class) {
            if (!dirty) {
                return;
            }
            dirty = false;
            all.putAll(N);
            for (Map.Entry<Long, long[]> e : COST.entrySet()) {
                all.put("cost|" + e.getKey() + "|q", e.getValue()[0]);
                all.put("cost|" + e.getKey() + "|g", e.getValue()[1]);
            }
        }
        try (java.sql.Connection con = LocalManager.getConnection();
                java.sql.PreparedStatement ps = con.prepareStatement("replace into bot_shop_stat (k, v) values (?, ?)")) {
            for (Map.Entry<String, Long> e : all.entrySet()) {
                ps.setString(1, e.getKey());
                ps.setLong(2, e.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            Logger.error("Bot: không lưu được bot_shop_stat: " + e.getMessage() + "\n");
        }
    }
}
