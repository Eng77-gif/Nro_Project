package nro.models.clan;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.models.utils.Logger;

/**
 * Panel > Bang hội > Cài đặt bang hội: các con số bang hội (theo kiểu Dũng Phạm), lưu ở bảng clan_config (1 dòng JSON),
 * sửa trên panel là có hiệu lực ngay.
 */
public final class ClanConfig {

    private static final com.google.gson.Gson GSON = new com.google.gson.Gson();

    /** Giu-ma Đầu Bò: điểm danh mỗi ngày được bao nhiêu capsule bang. */
    public static volatile int checkin = 1;
    /** Dr. Brief: capsule cần để nâng bang từ cấp i+1 lên i+2 (cấp 1..10). */
    public static volatile int[] upgrade = {100, 300, 500, 700, 900, 1100, 1300, 1500, 1700, 1900};

    /** Giu-ma Đầu Bò: khiêu chiến boss bang. days: 1 = thứ 2 ... 7 = Chủ Nhật. */
    public static volatile int[] bossDays = {6, 7};
    public static volatile int bossMinutes = 30, bossMinMembers = 3, bossPerDay = 1;
    public static volatile long bossHp = 2_000_000_000L, bossDame = 19_999_999L;
    public static volatile int bossTop5 = 15, bossTop10 = 10, bossRest = 5, bossLast = 10;

    private ClanConfig() {
    }

    public static int upgradeCost(int level) {
        int[] u = upgrade;
        return level >= 1 && level <= u.length ? u[level - 1] : 999_999;
    }

    public static String dayNames() {
        String[] n = {"", "thứ 2", "thứ 3", "thứ 4", "thứ 5", "thứ 6", "thứ 7", "Chủ Nhật"};
        StringBuilder sb = new StringBuilder();
        int[] d = bossDays;
        for (int i = 0; i < d.length; i++) {
            sb.append(i == 0 ? "" : i == d.length - 1 ? " và " : ", ").append(n[d[i]]);
        }
        return sb.toString();
    }

    public static boolean bossOpenToday() {
        int dow = java.time.LocalDate.now().getDayOfWeek().getValue();
        for (int d : bossDays) {
            if (d == dow) {
                return true;
            }
        }
        return false;
    }

    public static void load() {
        try (java.sql.Connection con = nro.models.data.LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists clan_config (id int primary key, data mediumtext not null)");
            try (java.sql.ResultSet rs = st.executeQuery("select data from clan_config where id=1")) {
                if (rs.next()) {
                    apply(GSON.fromJson(rs.getString(1), Map.class), false);
                }
            }
        } catch (Exception e) {
            Logger.error("Bang hội: không đọc được clan_config, dùng mặc định: " + e.getMessage() + "\n");
        }
    }

    public static Map<String, Object> get() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("checkin", checkin);
        List<Integer> up = new ArrayList<>();
        for (int x : upgrade) {
            up.add(x);
        }
        m.put("upgrade", up);
        List<Integer> days = new ArrayList<>();
        for (int x : bossDays) {
            days.add(x);
        }
        m.put("bossDays", days);
        m.put("bossMinutes", bossMinutes);
        m.put("bossMinMembers", bossMinMembers);
        m.put("bossPerDay", bossPerDay);
        m.put("bossHp", bossHp);
        m.put("bossDame", bossDame);
        m.put("bossTop5", bossTop5);
        m.put("bossTop10", bossTop10);
        m.put("bossRest", bossRest);
        m.put("bossLast", bossLast);
        return m;
    }

    private static long num(Map<?, ?> b, String k, long def, long min, long max) {
        Object o = b.get(k);
        if (o == null || String.valueOf(o).isBlank()) {
            return def;
        }
        long v = Math.round(Double.parseDouble(String.valueOf(o)));
        if (v < min || v > max) {
            throw new IllegalArgumentException(k + " phải từ " + min + " đến " + max);
        }
        return v;
    }

    private static int[] ints(Object o, int[] def, int size, int min, int max, String name) {
        if (!(o instanceof List<?> l)) {
            return def;
        }
        if (size > 0 ? l.size() != size : l.size() > 7) {
            throw new IllegalArgumentException(name + " không hợp lệ");
        }
        int[] r = new int[l.size()];
        for (int i = 0; i < r.length; i++) {
            r[i] = (int) Math.round(Double.parseDouble(String.valueOf(l.get(i))));
            if (r[i] < min || r[i] > max) {
                throw new IllegalArgumentException(name + " phải từ " + min + " đến " + max);
            }
        }
        return r;
    }

    /** Kiểm tra rồi thay toàn bộ cấu hình; save = ghi DB. */
    public static synchronized void apply(Map<?, ?> b, boolean save) throws Exception {
        int ck = (int) num(b, "checkin", checkin, 0, 1000);
        int[] up = ints(b.get("upgrade"), upgrade, 10, 1, 100_000_000, "Capsule nâng cấp");
        int[] days = ints(b.get("bossDays"), bossDays, 0, 1, 7, "Ngày mở boss");
        days = java.util.Arrays.stream(days).distinct().sorted().toArray();
        int min = (int) num(b, "bossMinutes", bossMinutes, 1, 600);
        int mem = (int) num(b, "bossMinMembers", bossMinMembers, 1, 50);
        int per = (int) num(b, "bossPerDay", bossPerDay, 0, 100);
        long hp = num(b, "bossHp", bossHp, 1, 2_000_000_000L); // máu quái lưu kiểu int
        long dame = num(b, "bossDame", bossDame, 0, 2_000_000_000L);
        int t5 = (int) num(b, "bossTop5", bossTop5, 0, 1_000_000), t10 = (int) num(b, "bossTop10", bossTop10, 0, 1_000_000);
        int rest = (int) num(b, "bossRest", bossRest, 0, 1_000_000), last = (int) num(b, "bossLast", bossLast, 0, 1_000_000);
        checkin = ck;
        upgrade = up;
        bossDays = days;
        bossMinutes = min;
        bossMinMembers = mem;
        bossPerDay = per;
        bossHp = hp;
        bossDame = dame;
        bossTop5 = t5;
        bossTop10 = t10;
        bossRest = rest;
        bossLast = last;
        if (save) {
            try (java.sql.Connection con = nro.models.data.LocalManager.getConnection();
                    java.sql.PreparedStatement ps = con.prepareStatement("replace into clan_config (id, data) values (1, ?)")) {
                ps.setString(1, GSON.toJson(get()));
                ps.executeUpdate();
            }
        }
    }
}
