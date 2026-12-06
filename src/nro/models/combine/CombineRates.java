package nro.models.combine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tỉ lệ / chi phí đập đồ Bà Hạt Mít chỉnh trên panel > Đập đồ (bảng combine_rate, khoá "loại.cấp.trường").
 * Chưa chỉnh thì dùng đúng số cũ trong code (các hàm def*). Lưu là có hiệu lực ngay.
 */
public final class CombineRates {

    /** loại -> {tên, cấp tối đa (số dòng), các trường} */
    static final Object[][] KINDS = {
        {"phale", "Pha lê hoá trang bị", CombineService.MAX_STAR_ITEM, new String[]{"ratio", "fake", "gold", "gem"}},
        {"nangcap", "Nâng cấp trang bị", CombineService.MAX_LEVEL_ITEM, new String[]{"ratio", "gold", "stone", "drop"}},
        {"bongtai2", "Bông tai Porata cấp 2", 1, new String[]{"ratio", "fake", "gold", "gem", "stone", "stoneFail"}},
        {"bongtai3", "Bông tai Porata cấp 3", 1, new String[]{"ratio", "fake", "gold", "gem", "stone", "stoneFail"}}};

    private static final Map<String, Double> V = new ConcurrentHashMap<>();
    private static volatile boolean loaded;

    private CombineRates() {
    }

    private static void load() {
        if (loaded) {
            return;
        }
        synchronized (V) {
            if (loaded) {
                return;
            }
            try (Connection con = nro.models.data.LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("select k, v from combine_rate"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    V.put(rs.getString(1), rs.getDouble(2));
                }
            } catch (Exception ignored) {
                // chưa có bảng: dùng mặc định
            }
            loaded = true;
        }
    }

    public static double d(String kind, int lv, String field, double def) {
        load();
        Double v = V.get(kind + "." + lv + "." + field);
        return v != null ? v : def;
    }

    public static int i(String kind, int lv, String field, int def) {
        return (int) Math.round(d(kind, lv, field, def));
    }

    /** Nâng cấp thất bại có rớt 1 cấp không (mặc định như cũ: từ +2, cấp chẵn). */
    public static boolean drop(int level) {
        return i("nangcap", level, "drop", level >= 2 && level % 2 == 0 ? 1 : 0) != 0;
    }

    static double def(String kind, int lv, String f) {
        return switch (kind + "." + f) {
            case "phale.ratio" -> PhaLeHoaTrangBi.defRatio(lv);
            case "phale.fake" -> PhaLeHoaTrangBi.defFakeRatio(lv);
            case "phale.gold" -> CombineSystem.defGoldPhaLeHoa(lv);
            case "phale.gem" -> CombineSystem.defGemPhaLeHoa(lv);
            case "nangcap.ratio" -> CombineSystem.defTileNangCapDo(lv);
            case "nangcap.gold" -> CombineSystem.defGoldNangCapDo(lv);
            case "nangcap.stone" -> CombineSystem.defCountDaNangCapDo(lv);
            case "nangcap.drop" -> lv >= 2 && lv % 2 == 0 ? 1 : 0;
            case "bongtai2.ratio" -> NangCapBongTai.RATIO_BONG_TAI;
            case "bongtai2.fake" -> NangCapBongTai.RATIO_BONG_TAI;
            case "bongtai2.gold" -> NangCapBongTai.GOLD_BONG_TAI;
            case "bongtai2.gem" -> NangCapBongTai.GEM_BONG_TAI;
            case "bongtai2.stone" -> NangCapBongTai.REQUIRED_MANH_VO_FULL;
            case "bongtai2.stoneFail" -> NangCapBongTai.REQUIRED_MANH_VO_FAIL;
            case "bongtai3.ratio" -> NangCapBongTai3.RATIO_BONG_TAI;
            case "bongtai3.fake" -> NangCapBongTai3.RATIO_BONG_TAI;
            case "bongtai3.gold" -> NangCapBongTai3.GOLD_BONG_TAI;
            case "bongtai3.gem" -> NangCapBongTai3.GEM_BONG_TAI;
            case "bongtai3.stone" -> NangCapBongTai3.REQUIRED_MANH_VO_FULL;
            case "bongtai3.stoneFail" -> NangCapBongTai3.REQUIRED_MANH_VO_FAIL;
            default -> throw new IllegalArgumentException("Không có " + kind + "." + f);
        };
    }

    /** Cho panel: mỗi loại, mỗi cấp: giá trị đang dùng + mặc định của code. */
    public static List<Map<String, Object>> list() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] k : KINDS) {
            List<Map<String, Object>> rows = new ArrayList<>();
            for (int lv = 0; lv < ((Number) k[2]).intValue(); lv++) {
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("lv", lv);
                for (String f : (String[]) k[3]) {
                    double def = round(def((String) k[0], lv, f));
                    r.put(f, round(d((String) k[0], lv, f, def)));
                    r.put(f + "Def", def);
                }
                rows.add(r);
            }
            out.add(Map.of("kind", k[0], "name", k[1], "fields", List.of((String[]) k[3]), "rows", rows));
        }
        return out;
    }

    private static double round(double v) { // 0.7f -> 0.7 (số float cũ trong code)
        return new java.math.BigDecimal(v).round(new java.math.MathContext(6)).doubleValue();
    }

    private static Object[] kind(String kind) {
        for (Object[] k : KINDS) {
            if (k[0].equals(kind)) {
                return k;
            }
        }
        throw new IllegalArgumentException("Không có loại " + kind);
    }

    /** Lưu cả bảng 1 loại: rows = [{lv, ratio, gold, ...}]. Tỉ lệ 0 - 100, chi phí >= 0, rớt cấp 0/1. */
    public static void save(String kind, List<?> rows) throws Exception {
        Object[] k = kind(kind);
        int max = ((Number) k[2]).intValue();
        Map<String, Double> put = new LinkedHashMap<>();
        for (Object o : rows) {
            if (!(o instanceof Map<?, ?> r) || !(r.get("lv") instanceof Number n) || n.intValue() < 0 || n.intValue() >= max) {
                throw new IllegalArgumentException("Dòng không hợp lệ");
            }
            for (String f : (String[]) k[3]) {
                if (r.get(f) == null || String.valueOf(r.get(f)).isBlank()) {
                    continue;
                }
                double v = Double.parseDouble(String.valueOf(r.get(f)));
                if (Double.isNaN(v) || v < 0 || (f.equals("ratio") || f.equals("fake")) && v > 100 || f.equals("drop") && v > 1 || v > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("Cấp " + n.intValue() + ": giá trị " + f + " không hợp lệ");
                }
                put.put(kind + "." + n.intValue() + "." + f, v);
            }
        }
        try (Connection con = nro.models.data.LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement(
                "insert into combine_rate (k, v) values (?, ?) on duplicate key update v = values(v)")) {
            for (Map.Entry<String, Double> e : put.entrySet()) {
                ps.setString(1, e.getKey());
                ps.setDouble(2, e.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        V.putAll(put);
    }

    /** Trả 1 loại về số mặc định của code. */
    public static void reset(String kind) throws Exception {
        kind(kind);
        try (Connection con = nro.models.data.LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("delete from combine_rate where k like ?")) {
            ps.setString(1, kind + ".%");
            ps.executeUpdate();
        }
        V.keySet().removeIf(x -> x.startsWith(kind + "."));
    }
}
