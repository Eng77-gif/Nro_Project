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

    /** Panchy > Rương bang hội: số ô lúc đầu, giá mở thêm 1 ô (ngọc của người mở + capsule bang). */
    public static volatile int boxBase = 0, boxGem = 100, boxCapsule = 1000;
    /** Tối đa ô rương (giao diện rương chỉ hiện được dưới 128 món). */
    public static final int BOX_MAX = 100;

    /** Giu-ma Đầu Bò: khiêu chiến boss bang. days: 1 = thứ 2 ... 7 = Chủ Nhật. */
    public static volatile int[] bossDays = {6, 7};
    public static volatile int bossMinutes = 30, bossMinMembers = 3, bossPerDay = 4;
    public static volatile int bossTop5 = 15, bossTop10 = 10, bossRest = 5, bossLast = 10;
    /** Điểm bang (cột "điểm" của thành viên) cộng cho mỗi người có đánh boss khi boss chết. */
    public static volatile int bossClanExp = 1000;
    /** Cải trang boss rơi ra có hạn sử dụng bấy nhiêu ngày (0 = vĩnh viễn). */
    public static volatile int bossCtDays = 3;

    /** Boss lần thứ i+1 trong ngày (quá số lần thì dùng boss cuối). ct = cải trang rơi, items = đồ đặc biệt rơi. */
    public static final class BossCfg {

        public String name;
        public int head, body, leg, gem, ct, ctRate;
        public long hp, dame;
        public int[] items;

        BossCfg(String name, int head, int body, int leg, long hp, long dame, int gem, int ct, int ctRate, int[] items) {
            this.name = name;
            this.head = head;
            this.body = body;
            this.leg = leg;
            this.hp = hp;
            this.dame = dame;
            this.gem = gem;
            this.ct = ct;
            this.ctRate = ctRate;
            this.items = items;
        }
    }

    public static volatile BossCfg[] bosses = {
        new BossCfg("Fide Đại Ca", 189, 190, 191, 30_000_000L, 30_000, 0, 1599, 30, new int[0]),
        new BossCfg("Fide Đại Ca", 189, 190, 191, 30_000_000L, 30_000, 100, 1599, 30, new int[0]),
        new BossCfg("Siêu bọ hung", 234, 235, 236, 60_000_000L, 40_000, 300, 1600, 30, new int[0]),
        new BossCfg("Ma bư", 297, 298, 299, 250_000_000L, 50_000, 500, 1601, 30, new int[0])
    };

    /** uses = số lần bang đã gọi hôm nay. */
    public static BossCfg boss(int uses) {
        BossCfg[] b = bosses;
        return b[Math.min(uses, b.length - 1)];
    }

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
                    Map<?, ?> m = GSON.fromJson(rs.getString(1), Map.class);
                    if (!(m.get("bosses") instanceof List<?> l) || l.size() < 4) { // bản lưu cũ (1 lần/ngày, rồi 3 boss): dùng 4 lần/ngày, lần 1 miễn phí
                        m.remove("bossPerDay");
                        m.remove("bosses");
                    }
                    apply(m, false);
                }
            }
        } catch (Exception e) {
            Logger.error("Bang hội: không đọc được clan_config, dùng mặc định: " + e.getMessage() + "\n");
        }
    }

    public static Map<String, Object> get() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("checkin", checkin);
        m.put("boxStart", boxBase); // khoá mới: bản lưu cũ "boxBase" = 5 bỏ qua, về 0 ô như bản gốc
        m.put("boxGem", boxGem);
        m.put("boxCapsule", boxCapsule);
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
        m.put("bossTop5", bossTop5);
        m.put("bossTop10", bossTop10);
        m.put("bossRest", bossRest);
        m.put("bossLast", bossLast);
        m.put("bossClanExp", bossClanExp);
        m.put("bossCtDays", bossCtDays);
        List<Map<String, Object>> bl = new ArrayList<>();
        for (BossCfg c : bosses) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("name", c.name);
            x.put("head", c.head);
            x.put("body", c.body);
            x.put("leg", c.leg);
            x.put("hp", c.hp);
            x.put("dame", c.dame);
            x.put("gem", c.gem);
            x.put("ct", c.ct);
            x.put("ctRate", c.ctRate);
            List<Integer> it = new ArrayList<>();
            for (int v : c.items) {
                it.add(v);
            }
            x.put("items", it);
            bl.add(x);
        }
        m.put("bosses", bl);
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
        if (size > 0 ? l.size() != size : l.size() > (size < 0 ? 20 : 7)) {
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
        int bb = (int) num(b, "boxStart", boxBase, 0, BOX_MAX), bg = (int) num(b, "boxGem", boxGem, 0, 2_000_000_000), bc = (int) num(b, "boxCapsule", boxCapsule, 0, 2_000_000_000);
        int[] up = ints(b.get("upgrade"), upgrade, 10, 1, 100_000_000, "Capsule nâng cấp");
        int[] days = ints(b.get("bossDays"), bossDays, 0, 1, 7, "Ngày mở boss");
        days = java.util.Arrays.stream(days).distinct().sorted().toArray();
        int min = (int) num(b, "bossMinutes", bossMinutes, 1, 600);
        int mem = (int) num(b, "bossMinMembers", bossMinMembers, 1, 50);
        int per = (int) num(b, "bossPerDay", bossPerDay, 0, 100);
        int t5 = (int) num(b, "bossTop5", bossTop5, 0, 1_000_000), t10 = (int) num(b, "bossTop10", bossTop10, 0, 1_000_000);
        int rest = (int) num(b, "bossRest", bossRest, 0, 1_000_000), last = (int) num(b, "bossLast", bossLast, 0, 1_000_000);
        int cexp = (int) num(b, "bossClanExp", bossClanExp, 0, 1_000_000_000);
        int ctDays = (int) num(b, "bossCtDays", bossCtDays, 0, 3650);
        BossCfg[] bl = bosses;
        if (b.get("bosses") instanceof List<?> l) {
            if (l.isEmpty() || l.size() > 10) {
                throw new IllegalArgumentException("Danh sách boss phải có 1 đến 10 boss");
            }
            bl = new BossCfg[l.size()];
            for (int i = 0; i < bl.length; i++) {
                if (!(l.get(i) instanceof Map<?, ?> x)) {
                    throw new IllegalArgumentException("Boss lần " + (i + 1) + " không hợp lệ");
                }
                BossCfg d = boss(i);
                Object nm = x.get("name");
                String name = nm == null || String.valueOf(nm).isBlank() ? d.name : String.valueOf(nm).trim();
                if (name.length() > 30) {
                    throw new IllegalArgumentException("Tên boss lần " + (i + 1) + " quá dài");
                }
                String k = "Boss lần " + (i + 1) + ": ";
                try {
                    bl[i] = new BossCfg(name,
                            (int) num(x, "head", d.head, -1, 32_767), (int) num(x, "body", d.body, -1, 32_767), (int) num(x, "leg", d.leg, -1, 32_767),
                            num(x, "hp", d.hp, 1, 2_000_000_000_000L), num(x, "dame", d.dame, 0, 2_000_000_000L),
                            (int) num(x, "gem", d.gem, 0, 2_000_000_000), (int) num(x, "ct", d.ct, -1, 32_767), (int) num(x, "ctRate", d.ctRate, 0, 100),
                            ints(x.get("items"), d.items, -1, 0, 32_767, "Đồ rơi"));
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException(k + e.getMessage());
                }
            }
        }
        checkin = ck;
        boxBase = bb;
        boxGem = bg;
        boxCapsule = bc;
        upgrade = up;
        bossDays = days;
        bossMinutes = min;
        bossMinMembers = mem;
        bossPerDay = per;
        bossTop5 = t5;
        bossTop10 = t10;
        bossRest = rest;
        bossLast = last;
        bossClanExp = cexp;
        bossCtDays = ctDays;
        bosses = bl;
        if (save) {
            try (java.sql.Connection con = nro.models.data.LocalManager.getConnection();
                    java.sql.PreparedStatement ps = con.prepareStatement("replace into clan_config (id, data) values (1, ?)")) {
                ps.setString(1, GSON.toJson(get()));
                ps.executeUpdate();
            }
        }
    }
}
