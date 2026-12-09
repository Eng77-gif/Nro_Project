package nro.models.Bot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import nro.models.data.LocalManager;
import nro.models.utils.Logger;

/**
 * "Bộ não" tự học của bot (không dùng model AI có sẵn): học tăng cường dạng bảng (contextual bandit), bản 2.
 * <ul>
 * <li>Trạng thái: bậc sức mạnh của bot (số chữ số của sức mạnh: dưới 10 nghìn ... trên 100 nghìn tỷ).</li>
 * <li>Hành động: hoạt động bot chọn mỗi lần đổi việc (luyện tập, săn boss, săn đệ, NRSD, úp SKH, PK).</li>
 * <li>Phần thưởng nhiều mục tiêu, thang log để việc ít lên sức mạnh nhưng kiếm vàng / ngọc (săn boss, NRSD) vẫn được điểm:
 * 8·log10(1 + ‰ sức mạnh tăng / phút) + 2·log10(1 + vàng / phút / 1 Tr) + 1,5·log10(1 + ngọc / phút / 10) − 4 · số lần chết / phút.</li>
 * <li>Cập nhật: Q += α_hiệu_dụng · (thưởng − Q) với α_hiệu_dụng = max(α, 1/(n+1)): lúc ít mẫu là trung bình cộng (học nhanh, ổn định),
 * nhiều mẫu thì theo α (bám thay đổi của server).</li>
 * <li>Chọn việc: UCB1 (điểm + độ thưởng cho việc ít được thử) thay vì thử ngẫu nhiên; bậc mới mượn kinh nghiệm của 2 bậc kề bên;
 * ε phần nhỏ số lần vẫn thử ngẫu nhiên.</li>
 * </ul>
 * Mọi bot dùng chung một bảng nên học nhanh; bảng lưu ở bot_brain, chỉnh và xem trên panel (trang AI huấn luyện bot).
 */
public final class BotBrain {

    public static final String[] ACTIONS = {"Luyện tập", "Săn boss", "Săn đệ", "NRSD", "Úp SKH", "PK"};
    public static final int TRAIN = 0, BOSS = 1, BROLY = 2, NRSD = 3, SKH = 4, PK = 5;
    static final int TIERS = 12; // < 10^4, 10^4, ..., >= 10^14
    private static final double DEATH_PENALTY = 4.0, MAX_REWARD = 30, MIN_REWARD = -20, UCB_C = 2.0, PRIOR_WEIGHT = 2.0;
    static final int VERSION = 2; // đổi thang điểm thì tăng: bảng cũ khác thang điểm, học lại từ đầu

    private static final double[][] Q = new double[TIERS][ACTIONS.length];
    private static final int[][] N = new int[TIERS][ACTIONS.length];
    private static final Deque<double[]> RECENT = new ArrayDeque<>(); // {lúc, bậc, hành động, thưởng, ‰ tăng / phút, số lần chết, số phút}
    private static final Random RND = new Random();
    static volatile double epsilon = 0.05, alpha = 0.1;
    static volatile boolean enabled = true;
    private static long episodes;
    /** Săn đệ theo bậc: {số lượt bắt đầu khi chưa có đệ, số lượt trong đó có đệ}. Chỉ số riêng, không lẫn vào điểm vàng / sức mạnh. */
    private static final int[][] PET = new int[TIERS][2];
    private static final double PET_BONUS = 15; // có đệ là đạt mục tiêu: trước đây lượt đó 0 điểm nếu sức mạnh / vàng không tăng

    private BotBrain() {
    }

    static int tier(long power) {
        int t = (int) Math.floor(Math.log10(Math.max(1, power))) - 3;
        return Math.max(0, Math.min(TIERS - 1, t));
    }

    static String tierName(int t) {
        String[] n = {"< 10K", "10K", "100K", "1Tr", "10Tr", "100Tr", "1 tỷ", "10 tỷ", "100 tỷ", "1 nghìn tỷ", "10 nghìn tỷ", "≥ 100 nghìn tỷ"};
        return n[t];
    }

    /** Chọn hoạt động trong các hoạt động được phép; -1 nếu bộ não đang tắt (BotWorld chọn ngẫu nhiên như cũ). */
    static synchronized int pick(Bot b, boolean[] allowed) {
        if (!enabled) {
            return -1;
        }
        int t = tier(b.nPoint.power);
        List<Integer> ok = new ArrayList<>();
        for (int a = 0; a < ACTIONS.length; a++) {
            if (allowed[a]) {
                ok.add(a);
            }
        }
        if (ok.isEmpty()) {
            return TRAIN;
        }
        if (RND.nextDouble() < epsilon) {
            return ok.get(RND.nextInt(ok.size()));
        }
        int total = 1;
        for (int a : ok) {
            total += N[t][a];
        }
        int best = ok.get(0);
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int a : ok) {
            double score = estimate(t, a) + BotAI.bias(t, a) + UCB_C * Math.sqrt(Math.log(total) / (N[t][a] + 1));
            if (score > bestScore) {
                bestScore = score;
                best = a;
            }
        }
        return best;
    }

    /** Điểm ước lượng: bậc ít mẫu thì kéo về trung bình của 2 bậc kề bên (bot vừa lên bậc không phải học lại từ số 0). */
    static double estimate(int t, int a) {
        double prior = 0;
        int pn = 0;
        for (int d = -1; d <= 1; d += 2) {
            int u = t + d;
            if (u >= 0 && u < TIERS && N[u][a] > 0) {
                prior += Q[u][a];
                pn++;
            }
        }
        if (pn == 0) {
            return Q[t][a];
        }
        prior /= pn;
        return (Q[t][a] * N[t][a] + prior * PRIOR_WEIGHT) / (N[t][a] + PRIOR_WEIGHT);
    }

    /** Bắt đầu 1 lượt: ghi mốc để chấm điểm khi bot đổi việc. */
    static void begin(Bot b, int action) {
        b.brainAction = action;
        b.brainTier = tier(b.nPoint.power);
        b.brainPower = b.nPoint.power;
        b.brainAt = System.currentTimeMillis();
        b.brainDeaths = b.deaths();
        b.brainGold = b.inventory.gold;
        b.brainGem = b.inventory.gem;
        b.brainNoPet = b.pet == null;
        b.brainEpoch = epoch;
    }

    /** Kết thúc lượt đang chạy (trước khi đổi việc): chấm thưởng và học. */
    static synchronized void end(Bot b) {
        int a = b.brainAction;
        b.brainAction = -1;
        long ms = System.currentTimeMillis() - b.brainAt;
        if (a < 0 || b.nPoint == null || b.brainEpoch != epoch) {
            return; // lượt mở trước lúc Học lại: bỏ
        }
        int died0 = Math.max(0, b.deaths() - b.brainDeaths);
        double[] cur = {ms / 60_000.0, Math.max(0, b.nPoint.power - b.brainPower) * 1000.0 / Math.max(1_000, b.brainPower),
            Math.max(0, b.inventory.gold - b.brainGold), died0, Math.max(0, b.inventory.gem - b.brainGem)};
        int t = b.brainTier;
        boolean petWin = false;
        if (a == BROLY && b.brainNoPet) { // đếm săn đệ trước khi lọc lượt ngắn: nhận đệ sau 30 giây vẫn là 1 lần thành công
            PET[t][0]++;
            if (b.pet != null) {
                PET[t][1]++;
                petWin = true;
                nro.models.utils.Logger.success("Bot: " + b.name + " săn đệ thành công\n");
            }
        }
        double[] tot = pool(PENDING, (long) b.brainTier * 10 + a, cur, died0 > 0);
        if (tot == null) {
            return; // làm quá ngắn mà không chết: chưa đủ để chấm
        }
        double min = tot[0], growth = tot[1] / min, gold = tot[2] / min, gem = tot[4] / min; // ‰ / phút, vàng / phút, ngọc / phút
        int died = (int) tot[3];
        double r = 8 * Math.log10(1 + growth) + 2 * Math.log10(1 + gold / 1_000_000) + 1.5 * Math.log10(1 + gem / 10)
                - DEATH_PENALTY * died / min; // phạt theo số lần chết mỗi phút (lượt dài không bị phạt dồn)
        if (petWin) {
            r += PET_BONUS; // lượt quá ngắn (chưa chấm) thì không cộng: tránh tốc độ kiếm tài nguyên ảo của lượt vài giây
        }
        r = Math.max(MIN_REWARD, Math.min(MAX_REWARD, r));
        Q[t][a] += Math.max(alpha, 1.0 / (N[t][a] + 1)) * (r - Q[t][a]);
        N[t][a]++;
        episodes++;
        RECENT.addLast(new double[]{System.currentTimeMillis(), t, a, r, growth, died, min, gold, gem});
        while (RECENT.size() > 300) {
            RECENT.removeFirst();
        }
    }

    // ------------------------------------------------------------------ lưu / nạp
    static void load() {
        try (java.sql.Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists bot_brain (tier int not null, action int not null, q double not null, n int not null, primary key (tier, action))");
            st.executeUpdate("create table if not exists bot_brain_cfg (k varchar(16) primary key, v varchar(32) not null)");
            st.executeUpdate("create table if not exists bot_brain_goal (tier int primary key, tries int not null, wins int not null)");
            int ver = 1;
            try (java.sql.ResultSet rs = st.executeQuery("select v from bot_brain_cfg where k = 'version'")) {
                if (rs.next()) {
                    ver = Integer.parseInt(rs.getString(1));
                }
            } catch (Exception ignored) {
            }
            if (ver < VERSION) { // bảng của thang điểm cũ: học lại theo thang mới, tham số về mặc định mới
                st.executeUpdate("delete from bot_brain");
                st.executeUpdate("delete from bot_brain_cfg where k in ('epsilon', 'alpha')");
                st.executeUpdate("replace into bot_brain_cfg (k, v) values ('version', '" + VERSION + "')");
                Logger.success("Bot: AI huấn luyện bot lên bản " + VERSION + " (thang điểm mới, học lại từ đầu)\n");
            }
            synchronized (BotBrain.class) {
                try (java.sql.ResultSet rs = st.executeQuery("select tier, action, q, n from bot_brain")) {
                    while (rs.next()) {
                        int t = rs.getInt(1), a = rs.getInt(2);
                        if (t >= 0 && t < TIERS && a >= 0 && a < ACTIONS.length) {
                            Q[t][a] = rs.getDouble(3);
                            N[t][a] = rs.getInt(4);
                            episodes += N[t][a];
                        }
                    }
                }
                try (java.sql.ResultSet rs = st.executeQuery("select tier, tries, wins from bot_brain_goal")) {
                    while (rs.next()) {
                        int t = rs.getInt(1);
                        if (t >= 0 && t < TIERS) {
                            PET[t][0] = rs.getInt(2);
                            PET[t][1] = rs.getInt(3);
                        }
                    }
                }
            }
            try (java.sql.ResultSet rs = st.executeQuery("select k, v from bot_brain_cfg")) {
                while (rs.next()) {
                    if (!"version".equals(rs.getString(1))) {
                        set(rs.getString(1), rs.getString(2));
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Bot: không đọc được bot_brain: " + e.getMessage() + "\n");
        }
    }

    static synchronized void save() {
        try (java.sql.Connection con = LocalManager.getConnection();
                java.sql.PreparedStatement ps = con.prepareStatement("replace into bot_brain (tier, action, q, n) values (?, ?, ?, ?)");
                java.sql.PreparedStatement pc = con.prepareStatement("replace into bot_brain_cfg (k, v) values (?, ?)")) {
            for (int t = 0; t < TIERS; t++) {
                for (int a = 0; a < ACTIONS.length; a++) {
                    if (N[t][a] > 0) {
                        ps.setInt(1, t);
                        ps.setInt(2, a);
                        ps.setDouble(3, Q[t][a]);
                        ps.setInt(4, N[t][a]);
                        ps.addBatch();
                    }
                }
            }
            ps.executeBatch();
            try (java.sql.PreparedStatement pg = con.prepareStatement("replace into bot_brain_goal (tier, tries, wins) values (?, ?, ?)")) {
                for (int t = 0; t < TIERS; t++) {
                    if (PET[t][0] > 0) {
                        pg.setInt(1, t);
                        pg.setInt(2, PET[t][0]);
                        pg.setInt(3, PET[t][1]);
                        pg.addBatch();
                    }
                }
                pg.executeBatch();
            }
            for (String[] kv : new String[][]{{"epsilon", String.valueOf(epsilon)}, {"alpha", String.valueOf(alpha)}, {"enabled", String.valueOf(enabled)}, {"version", String.valueOf(VERSION)}}) {
                pc.setString(1, kv[0]);
                pc.setString(2, kv[1]);
                pc.addBatch();
            }
            pc.executeBatch();
        } catch (Exception e) {
            Logger.error("Bot: không lưu được bot_brain: " + e.getMessage() + "\n");
        }
    }

    // ------------------------------------------------------------------ panel
    /** Đổi tham số (panel): epsilon / alpha (0 - 1), enabled (true / false). */
    public static void set(String k, String v) {
        switch (k) {
            case "epsilon" ->
                epsilon = Math.max(0, Math.min(1, Double.parseDouble(v)));
            case "alpha" ->
                alpha = Math.max(0.01, Math.min(1, Double.parseDouble(v)));
            case "enabled" ->
                enabled = Boolean.parseBoolean(v);
            default ->
                throw new IllegalArgumentException("Không có tham số " + k);
        }
    }

    /** Xoá hết kinh nghiệm đã học (học lại từ đầu). */
    public static synchronized void reset() {
        for (int t = 0; t < TIERS; t++) {
            java.util.Arrays.fill(Q[t], 0);
            java.util.Arrays.fill(N[t], 0);
        }
        episodes = 0;
        RECENT.clear();
        PENDING.clear(); // lượt ngắn đang cộng dồn (lần chết cũ) không được cộng vào lượt sau khi học lại
        epoch++; // lượt bắt đầu trước lúc học lại không ghi về sau
        BotLearn.reset(); // học lại cả kinh nghiệm chọn map
        BotSkillStat.reset();
        for (int[] p : PET) {
            java.util.Arrays.fill(p, 0);
        }
        try {
            LocalManager.executeUpdate("delete from bot_brain");
            LocalManager.executeUpdate("delete from bot_brain_goal");
        } catch (Exception e) {
            Logger.error("Bot: không xoá được bot_brain: " + e.getMessage() + "\n");
        }
    }

    private static final Map<Long, double[]> PENDING = new java.util.concurrent.ConcurrentHashMap<>();
    static volatile int epoch; // phiên học, tăng mỗi lần Học lại

    /** Bot bị điều sang việc a giữa chừng (nhóm săn đệ, bị rủ PK, dẫn đi nhiệm vụ): chốt lượt cũ, mở lượt a; đang làm a rồi thì giữ. */
    static void switchTo(Bot b, int a) {
        if (!b.accountBot || b.brainAction == a) {
            return;
        }
        end(b);
        begin(b, a);
    }

    /**
     * Gộp lượt chơi để chấm: lượt dưới 1 phút trước đây bị bỏ, nên map / việc làm bot chết ngay lại trông như an toàn. Nay lượt ngắn
     * có chết được cộng dồn (theo key) tới khi đủ 1 phút mới chấm; lượt ngắn không chết vẫn bỏ (đổi việc, bị dịch chuyển, thoát game
     * không nói lên map khó). Lượt dài thì gộp luôn phần đang cộng dồn. Trả về tổng để chấm, null: chưa chấm.
     */
    static double[] pool(Map<Long, double[]> pending, long key, double[] cur, boolean died) {
        if (cur[0] < 1 && !died) {
            return null;
        }
        double[] p = pending.remove(key);
        if (p != null) {
            for (int i = 0; i < cur.length; i++) {
                cur[i] += p[i];
            }
        }
        if (cur[0] < 1) {
            pending.put(key, cur);
            return null;
        }
        return cur;
    }

    /** {số lượt săn đệ khi chưa có đệ, số lượt có đệ} của bậc t. */
    static synchronized int[] pet(int t) {
        return PET[t].clone();
    }

    /** Số lần chết trung bình mỗi lượt theo bậc / hành động (lượt gần đây), cho AI thầy. */
    static synchronized Map<String, double[]> deaths() {
        double[][] d = new double[TIERS][ACTIONS.length], c = new double[TIERS][ACTIONS.length], min = new double[TIERS][ACTIONS.length];
        for (double[] r : RECENT) {
            d[(int) r[1]][(int) r[2]] += r[5];
            c[(int) r[1]][(int) r[2]]++;
            min[(int) r[1]][(int) r[2]] += r[6];
        }
        Map<String, double[]> m = new LinkedHashMap<>();
        for (int t = 0; t < TIERS; t++) {
            double[] row = new double[ACTIONS.length * 2]; // lần chết mỗi giờ (-1: chưa đủ dữ liệu), rồi số phút quan sát
            boolean any = false;
            for (int a = 0; a < ACTIONS.length; a++) {
                // lần chết mỗi giờ (lượt dài ngắn khác nhau); dưới 3 lượt / 30 phút: -1 = chưa đủ dữ liệu
                row[a] = c[t][a] >= 3 && min[t][a] >= 30 ? Math.round(d[t][a] / min[t][a] * 600) / 10.0 : -1;
                row[ACTIONS.length + a] = Math.round(min[t][a]);
                any |= c[t][a] > 0;
            }
            if (any) {
                m.put(tierName(t), row);
            }
        }
        return m;
    }

    public static synchronized Map<String, Object> panel() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", enabled);
        m.put("epsilon", epsilon);
        m.put("alpha", alpha);
        m.put("episodes", episodes);
        m.put("version", VERSION);
        m.put("actions", ACTIONS);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int t = 0; t < TIERS; t++) {
            int seen = 0, best = -1;
            for (int a = 0; a < ACTIONS.length; a++) {
                seen += N[t][a];
                if (N[t][a] > 0 && (best < 0 || estimate(t, a) > estimate(t, best))) {
                    best = a;
                }
            }
            if (seen == 0) {
                continue;
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("t", t);
            r.put("tier", tierName(t));
            r.put("q", Q[t].clone());
            r.put("n", N[t].clone());
            r.put("best", best);
            rows.add(r);
        }
        m.put("table", rows);
        List<double[]> rec = new ArrayList<>(RECENT);
        m.put("recent", rec.subList(Math.max(0, rec.size() - 120), rec.size()));
        m.put("maps", BotLearn.top(36)); // 3 map tốt nhất của mỗi bậc sức mạnh
        m.put("coach", BotAI.panel());
        return m;
    }
}
