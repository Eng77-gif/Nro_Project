package nro.models.boss;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chỉnh boss trên panel > Boss (bảng boss_override: boss_id, lv = dạng biến hình, data = JSON các trường đã sửa).
 * Boss gọi merged() mỗi lần xuất hiện / biến hình (initBase), nên số mới có hiệu lực từ lần xuất hiện sau.
 * Trường không có trong JSON = giữ số gốc trong code (BossesData).
 */
public final class BossOverrides {

    private static final Gson GSON = new Gson();
    /** "id.lv" -> JSON đã sửa */
    private static final Map<String, JsonObject> OV = new ConcurrentHashMap<>();
    /** id -> dữ liệu gốc (ghi lại khi boss được tạo) */
    static final Map<Integer, BossData[]> DEF = new ConcurrentHashMap<>();
    private static volatile boolean loaded;

    private BossOverrides() {
    }

    private static void load() {
        if (loaded) {
            return;
        }
        synchronized (OV) {
            if (loaded) {
                return;
            }
            try (Connection con = nro.models.data.LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("select boss_id, lv, data from boss_override"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        OV.put(rs.getInt(1) + "." + rs.getInt(2), new JsonParser().parse(rs.getString(3)).getAsJsonObject());
                    } catch (Exception ignored) {
                        // JSON hỏng: bỏ qua, dùng số gốc
                    }
                }
            } catch (Exception ignored) {
                // chưa có bảng
            }
            loaded = true;
        }
    }

    static void register(int id, BossData[] def) {
        DEF.putIfAbsent(id, def);
    }

    /** Số gốc ghép với phần đã sửa của dạng lv (trả về bản sao, không đụng BossesData dùng chung). */
    static BossData merged(int id, int lv, BossData def) {
        load();
        JsonObject o = OV.get(id + "." + lv);
        if (o == null) {
            return def;
        }
        try {
            return apply(def, o);
        } catch (Exception e) {
            nro.models.utils.Logger.error("Boss " + id + " dạng " + lv + ": dữ liệu panel lỗi (" + e.getMessage() + "), dùng số gốc\n");
            return def;
        }
    }

    private static BossData apply(BossData def, JsonObject o) {
        BossData d = def.copy();
        if (o.has("name")) {
            d.setName(o.get("name").getAsString());
        }
        if (o.has("gender")) {
            d.setGender(o.get("gender").getAsByte());
        }
        if (o.has("outfit")) {
            d.setOutfit(GSON.fromJson(o.get("outfit"), short[].class));
        }
        if (o.has("dame")) {
            d.setDame(o.get("dame").getAsLong());
        }
        if (o.has("hp")) {
            d.setHp(GSON.fromJson(o.get("hp"), long[].class));
        }
        if (o.has("mapJoin")) {
            d.setMapJoin(GSON.fromJson(o.get("mapJoin"), int[].class));
        }
        if (o.has("skills")) {
            d.setSkillTemp(GSON.fromJson(o.get("skills"), int[][].class));
        }
        if (o.has("textS")) {
            d.setTextS(GSON.fromJson(o.get("textS"), String[].class));
        }
        if (o.has("textM")) {
            d.setTextM(GSON.fromJson(o.get("textM"), String[].class));
        }
        if (o.has("textE")) {
            d.setTextE(GSON.fromJson(o.get("textE"), String[].class));
        }
        if (o.has("rest")) {
            d.setSecondsRest(o.get("rest").getAsInt());
        }
        return d;
    }

    static Map<String, Object> view(BossData d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", d.getName());
        m.put("gender", d.getGender());
        m.put("outfit", d.getOutfit());
        m.put("dame", d.getDame());
        m.put("hp", d.getHp());
        m.put("mapJoin", d.getMapJoin());
        m.put("skills", d.getSkillTemp());
        m.put("textS", d.getTextS());
        m.put("textM", d.getTextM());
        m.put("textE", d.getTextE());
        m.put("rest", d.getSecondsRest());
        m.put("team", d.getBossesAppearTogether());
        return m;
    }

    /** Danh sách boss đã nạp (đã tạo từ lúc bật server) cho panel. */
    public static List<Map<String, Object>> list() {
        load();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Integer, BossData[]> e : DEF.entrySet()) {
            int id = e.getKey();
            BossData f0 = merged(id, 0, e.getValue()[0]);
            boolean edited = false;
            for (int lv = 0; lv < e.getValue().length; lv++) {
                edited |= OV.containsKey(id + "." + lv);
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("name", f0.getName());
            m.put("forms", e.getValue().length);
            m.put("hp", f0.getHp().length > 0 ? f0.getHp()[0] : 0);
            m.put("dame", f0.getDame());
            m.put("outfit", f0.getOutfit());
            m.put("map", f0.getMapJoin().length > 0 ? f0.getMapJoin()[0] : -1);
            m.put("team", f0.getBossesAppearTogether() == null ? 0 : f0.getBossesAppearTogether().length);
            m.put("edited", edited);
            out.add(m);
        }
        out.sort((a, b) -> Integer.compare((int) b.get("id"), (int) a.get("id")));
        return out;
    }

    /** 1 boss: mỗi dạng biến hình có số đang dùng (cur) + số gốc (def). */
    public static Map<String, Object> get(int id) {
        load();
        BossData[] def = DEF.get(id);
        if (def == null) {
            throw new IllegalArgumentException("Boss " + id + " chưa được nạp từ lúc bật server");
        }
        List<Map<String, Object>> forms = new ArrayList<>();
        for (int lv = 0; lv < def.length; lv++) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("lv", lv);
            f.put("cur", view(merged(id, lv, def[lv])));
            f.put("def", view(def[lv]));
            f.put("edited", OV.containsKey(id + "." + lv));
            forms.add(f);
        }
        return Map.of("id", id, "forms", forms);
    }

    /** Lưu 1 dạng: data = đủ các trường (chỉ trường khác số gốc được ghi). */
    public static void save(int id, int lv, Map<String, Object> data) throws Exception {
        BossData[] def = DEF.get(id);
        if (def == null || lv < 0 || lv >= def.length) {
            throw new IllegalArgumentException("Không có boss / dạng này");
        }
        JsonObject in = GSON.toJsonTree(data).getAsJsonObject(), out = new JsonObject();
        JsonObject base = GSON.toJsonTree(view(def[lv])).getAsJsonObject();
        for (String k : new String[]{"name", "gender", "outfit", "dame", "hp", "mapJoin", "skills", "textS", "textM", "textE", "rest"}) {
            if (in.has(k) && !in.get(k).isJsonNull() && !in.get(k).equals(base.get(k))) {
                out.add(k, in.get(k));
            }
        }
        BossData test = apply(def[lv], out); // kiểm tra trước khi ghi
        if (test.getName() == null || test.getName().isBlank() || test.getName().length() > 40) {
            throw new IllegalArgumentException("Tên boss 1 - 40 ký tự");
        }
        if (test.getHp().length == 0 || java.util.Arrays.stream(test.getHp()).anyMatch(h -> h <= 0)) {
            throw new IllegalArgumentException("HP phải lớn hơn 0");
        }
        if (test.getDame() < 0 || test.getMapJoin().length == 0 || test.getOutfit().length != 6 || test.getSecondsRest() < 0) {
            throw new IllegalArgumentException("Sức đánh / bản đồ / trang phục / thời gian hồi không hợp lệ");
        }
        for (int[] s : test.getSkillTemp()) {
            if (s.length < 2 || s[1] < 1 || s[1] > 7) {
                throw new IllegalArgumentException("Kỹ năng: cấp phải từ 1 đến 7");
            }
        }
        try (Connection con = nro.models.data.LocalManager.getConnection()) {
            if (out.size() == 0) {
                try (PreparedStatement ps = con.prepareStatement("delete from boss_override where boss_id = ? and lv = ?")) {
                    ps.setInt(1, id);
                    ps.setInt(2, lv);
                    ps.executeUpdate();
                }
                OV.remove(id + "." + lv);
                return;
            }
            try (PreparedStatement ps = con.prepareStatement("insert into boss_override (boss_id, lv, data) values (?, ?, ?) on duplicate key update data = values(data)")) {
                ps.setInt(1, id);
                ps.setInt(2, lv);
                ps.setString(3, out.toString());
                ps.executeUpdate();
            }
        }
        OV.put(id + "." + lv, out);
    }

    /** Trả 1 boss (lv < 0: mọi dạng) về số gốc. */
    public static void reset(int id, int lv) throws Exception {
        try (Connection con = nro.models.data.LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement(
                lv < 0 ? "delete from boss_override where boss_id = ?" : "delete from boss_override where boss_id = ? and lv = ?")) {
            ps.setInt(1, id);
            if (lv >= 0) {
                ps.setInt(2, lv);
            }
            ps.executeUpdate();
        }
        OV.keySet().removeIf(k -> lv < 0 ? k.startsWith(id + ".") : k.equals(id + "." + lv));
    }
}
