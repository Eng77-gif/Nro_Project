package nro.models.Bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import nro.models.data.LocalManager;
import nro.models.skill.Skill;
import nro.models.utils.Logger;

/**
 * Số liệu chiêu đánh của bot theo hành tinh và loại mục tiêu (quái thường / boss): số lần dùng, sát thương thực (tính theo % sức đánh
 * của bot để bot mạnh yếu so được với nhau), KI tốn, thời gian hạ 1 mục tiêu. AI thầy đọc số liệu này; chỉ tính chiêu đủ lượt quan sát.
 * Lưu ở bảng bot_skill_stat cùng BotWorld.saveAll.
 */
final class BotSkillStat {

    static final int MIN_USES = 20; // dưới số lần này chưa đủ để so chiêu
    private static final int KILL = 99; // dòng "cả trận": số mục tiêu hạ, tổng thời gian
    private static final String[] PLANET = {"Trái Đất", "Namếc", "Xayda"};
    // gender * 1000 + boss * 100 + chiêu -> {số lần chọn, tổng % sức đánh, tổng KI, số lần đánh được} ; chiêu 99 -> {số mục tiêu hạ, tổng ms, 0, 0}
    private static final Map<Integer, long[]> S = new ConcurrentHashMap<>();
    private static volatile boolean loaded;

    private BotSkillStat() {
    }

    private static int key(Bot b, boolean boss, int skill) {
        return Math.max(0, Math.min(2, (int) b.gender)) * 1000 + (boss ? 100 : 0) + skill;
    }

    /** 1 lần đánh: dmg = máu mục tiêu mất, mana = KI bot mất. */
    static void hit(Bot b, boolean boss, Skill sk, long dmg, long mana) {
        if (sk == null || sk.template == null || b.nPoint == null || !BotAI.SAFE_SKILLS.contains((int) sk.template.id)) {
            return;
        }
        long pct = Math.min(100_000, Math.max(0, dmg) * 100 / Math.max(1, b.nPoint.dame));
        S.compute(key(b, boss, sk.template.id), (k, v) -> {
            long[] r = v == null ? new long[4] : v;
            r[0]++;
            r[1] += pct;
            r[2] += Math.max(0, mana);
            if (dmg > 0 || mana > 0) {
                r[3]++; // chiêu thực sự ra đòn (chọn mà không đánh được: không mất KI, không gây sát thương)
            }
            return r;
        });
    }

    /** Bot hạ xong 1 mục tiêu sau ms (từ đòn đầu tiên của chính bot). */
    static void kill(Bot b, boolean boss, long ms) {
        if (ms <= 0 || ms > 30 * 60_000L) {
            return;
        }
        S.compute(key(b, boss, KILL), (k, v) -> {
            long[] r = v == null ? new long[4] : v;
            r[0]++;
            r[1] += ms;
            return r;
        });
    }

    /**
     * Thứ tự chiêu (đánh quái) theo sát thương trung bình mỗi lần chọn (lần chọn mà không ra đòn tính 0), chỉ chiêu đủ lượt ra đòn;
     * null: chưa đủ số liệu. Trước đây chia cho số lần ra đòn nên chiêu hay hụt mà mỗi đòn mạnh vẫn đứng đầu.
     */
    static int[] order() {
        Map<Integer, long[]> sum = new java.util.HashMap<>();
        S.forEach((k, v) -> {
            int sk = k % 100;
            if (k % 1000 < 100 && sk != KILL) {
                long[] r = sum.computeIfAbsent(sk, x -> new long[3]);
                r[0] += v[0];
                r[1] += v[1];
                r[2] += v[3];
            }
        });
        int[] r = sum.entrySet().stream().filter(e -> e.getValue()[2] >= MIN_USES)
                .sorted((x, y) -> Double.compare((double) y.getValue()[1] / y.getValue()[0], (double) x.getValue()[1] / x.getValue()[0]))
                .mapToInt(Map.Entry::getKey).toArray();
        return r.length == 0 ? null : r;
    }

    /**
     * Khoá số liệu chiêu cho bộ nhớ đệm AI thầy: theo hành tinh, quái / boss, chiêu; mỗi chiêu chỉ ghi nhóm số lần chọn (gấp đôi mới
     * đổi nhóm), nhóm sát thương mỗi lần chọn và nhóm KI mỗi lần ra đòn (chênh khoảng 25% mới đổi nhóm). Số liệu đổi nhóm đáng kể thì
     * hỏi lại model, số lần chọn tăng dần thì không. Trước đây khoá chỉ có thứ tự chiêu đánh quái, đánh boss kém đi cũng không hỏi lại.
     */
    static String sig() {
        StringBuilder sb = new StringBuilder();
        new java.util.TreeMap<>(S).forEach((k, v) -> {
            if (k % 100 != KILL && v[3] >= MIN_USES) {
                sb.append(k).append(':').append(63 - Long.numberOfLeadingZeros(v[0])).append(':').append(bucket(v[1] / v[0]))
                        .append(':').append(bucket(v[2] / v[3])).append(',');
            }
        });
        return sb.toString();
    }

    private static long bucket(long x) {
        return Math.round(Math.log(x + 1) / Math.log(1.25));
    }

    /** Số liệu viết thành chữ cho AI thầy, mỗi hành tinh 1 dòng; rỗng: chưa chiêu nào đủ lượt. */
    static String text(Map<Integer, String> skillName) {
        StringBuilder out = new StringBuilder();
        for (int g = 0; g < 3; g++) {
            for (int boss = 0; boss < 2; boss++) {
                List<String> parts = new ArrayList<>();
                for (Map.Entry<Integer, long[]> e : S.entrySet()) {
                    int k = e.getKey(), sk = k % 100;
                    long[] v = e.getValue();
                    if (k / 1000 == g && (k % 1000) / 100 == boss && sk != KILL && v[3] >= MIN_USES) {
                        parts.add(skillName.getOrDefault(sk, "chiêu " + sk) + " (id " + sk + "): chọn " + v[0] + " lần, đánh được " + v[3]
                                + " lần, sát thương " + v[1] / v[0] + "% sức đánh mỗi lần chọn (" + v[1] / v[3] + "% mỗi lần ra đòn), "
                                + v[2] / v[3] + " KI mỗi lần ra đòn");
                    }
                }
                if (parts.isEmpty()) {
                    continue;
                }
                long[] kl = S.get(g * 1000 + boss * 100 + KILL);
                out.append(PLANET[g]).append(boss == 1 ? ", đánh boss: " : ", đánh quái: ").append(String.join("; ", parts));
                if (kl != null && kl[0] > 0) {
                    out.append("; hạ 1 ").append(boss == 1 ? "boss" : "quái").append(" trung bình ")
                            .append(String.format("%.1f", kl[1] / 1000.0 / kl[0])).append(" giây");
                }
                out.append("\n");
            }
        }
        return out.toString();
    }

    static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (java.sql.Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists bot_skill_stat (k int primary key, a bigint not null, b bigint not null, c bigint not null)");
            st.executeUpdate("alter table bot_skill_stat add column if not exists d bigint not null default -1");
            try (java.sql.ResultSet rs = st.executeQuery("select k, a, b, c, d from bot_skill_stat")) {
                while (rs.next()) {
                    long d = rs.getLong(5);
                    S.put(rs.getInt(1), new long[]{rs.getLong(2), rs.getLong(3), rs.getLong(4), d < 0 ? rs.getLong(2) : d}); // bản cũ chưa đếm riêng
                }
            }
        } catch (Exception e) {
            Logger.error("Bot: không đọc được bot_skill_stat: " + e.getMessage() + "\n");
        }
    }

    static void save() {
        if (S.isEmpty()) {
            return;
        }
        try (java.sql.Connection con = LocalManager.getConnection();
                java.sql.PreparedStatement ps = con.prepareStatement("replace into bot_skill_stat (k, a, b, c, d) values (?, ?, ?, ?, ?)")) {
            for (Map.Entry<Integer, long[]> e : S.entrySet()) {
                long[] v = e.getValue();
                ps.setInt(1, e.getKey());
                ps.setLong(2, v[0]);
                ps.setLong(3, v[1]);
                ps.setLong(4, v[2]);
                ps.setLong(5, v[3]);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            Logger.error("Bot: không lưu được bot_skill_stat: " + e.getMessage() + "\n");
        }
    }

    static void reset() {
        S.clear();
        try {
            LocalManager.executeUpdate("delete from bot_skill_stat");
        } catch (Exception e) {
            Logger.error("Bot: không xoá được bot_skill_stat: " + e.getMessage() + "\n");
        }
    }
}
