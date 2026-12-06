package nro.models.panel;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.models.data.DataGame;
import nro.models.player_system.Template.FlagBag;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.server.Manager;
import nro.models.services.ItemService;

import static nro.models.panel.PanelApi.intv;
import static nro.models.panel.PanelApi.rows;
import static nro.models.panel.PanelApi.str;
import static nro.models.panel.PanelApi.update;

/**
 * Panel: trang "Đeo lưng & thú cưỡi" - xem khung hình đeo lưng, vật phẩm nào dùng cờ nào (bắt lỗi gán nhầm như cánh hiện
 * thành Ngọc Rồng Super), sửa khung hình / gán cờ khác; kiểm tra ảnh thú cưỡi; phiên bản dữ liệu item.
 *
 * @author Việt
 */
final class PanelLooks {

    private PanelLooks() {
    }

    static Object flags() throws Exception {
        Map<Integer, List<Map<String, Object>>> users = new HashMap<>();
        for (ItemTemplate t : Manager.ITEM_TEMPLATES) {
            if (t != null && t.type == 11 && t.part >= 0) {
                Map<String, Object> it = new LinkedHashMap<>();
                it.put("id", t.id);
                it.put("name", t.name);
                it.put("icon", t.iconID);
                users.computeIfAbsent((int) t.part, k -> new ArrayList<>()).add(it);
            }
        }
        Map<String, Integer> firstByFrames = new HashMap<>();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows("select id, icon_data, NAME, icon_id from flag_bag order by id")) {
            int id = intv(r.get("id"));
            String frames = str(r.get("icon_data")).replaceAll("[^0-9,-]", "");
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", id);
            o.put("name", r.get("NAME"));
            o.put("frames", frames);
            o.put("items", users.getOrDefault(id, List.of()));
            Integer same = firstByFrames.putIfAbsent(frames, id);
            List<String> warn = new ArrayList<>();
            if (same != null && !frames.contains("-") && users.containsKey(id) && users.containsKey(same)) {
                warn.add("Trùng khung hình với cờ " + same + " (" + names(users.get(same)) + ")");
            }
            for (String f : frames.split(",")) {
                if (!f.isEmpty() && !f.startsWith("-") && !new File("data/icon/x4/" + f + ".png").exists()) {
                    warn.add("Thiếu icon " + f);
                    break;
                }
            }
            o.put("warn", String.join("; ", warn));
            out.add(o);
        }
        for (Map.Entry<Integer, List<Map<String, Object>>> e : users.entrySet()) {
            if (out.stream().noneMatch(o -> (int) o.get("id") == e.getKey())) {
                Map<String, Object> o = new LinkedHashMap<>();
                o.put("id", e.getKey());
                o.put("name", "(chưa có trong flag_bag)");
                o.put("frames", "");
                o.put("items", e.getValue());
                // 201 - 254: đeo lưng hiệu ứng (client vẽ bằng DataEffect cùng mã), không cần khung hình
                o.put("warn", e.getKey() >= 201 && e.getKey() <= 254 ? "" : "Chưa có khung hình: đang tạm hiện icon vật phẩm");
                if (e.getKey() >= 201 && e.getKey() <= 254) {
                    o.put("name", "(đeo lưng hiệu ứng " + e.getKey() + ")");
                }
                out.add(o);
            }
        }
        return out;
    }

    private static String names(List<Map<String, Object>> l) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> m : l) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(m.get("name"));
        }
        return sb.toString();
    }

    /** Lưu khung hình cờ (tạo mới nếu chưa có). Client tải lại hình cờ khi vào lại game. */
    static Object flagSave(Map<String, Object> b) throws Exception {
        int id = intv(b.get("id"));
        if (id <= 0 || id > 32000) {
            throw new IllegalArgumentException("Mã cờ không hợp lệ");
        }
        List<Short> list = new ArrayList<>();
        for (String f : str(b.get("frames")).split("[,\\s]+")) {
            if (f.isBlank()) {
                continue;
            }
            int v = Integer.parseInt(f.trim());
            if (v < 0 || v > 32767 || !new File("data/icon/x4/" + v + ".png").exists()) {
                throw new IllegalArgumentException("Không có icon " + v);
            }
            list.add((short) v);
        }
        if (list.isEmpty()) {
            throw new IllegalArgumentException("Cần ít nhất 1 khung hình");
        }
        String data = list.toString().replaceAll("[\\[\\]]", "");
        if (rows("select id from flag_bag where id=?", id).isEmpty()) {
            update("insert into flag_bag (id, icon_data, NAME, gold, gem, icon_id) values (?, ?, 'flag_bag', -1, -1, 0)", id, data);
        } else {
            update("update flag_bag set icon_data=? where id=?", data, id);
        }
        synchronized (Manager.FLAGS_BAGS) {
            FlagBag fb = null;
            for (FlagBag f : Manager.FLAGS_BAGS) {
                if (f.id == id) {
                    fb = f;
                }
            }
            if (fb == null) {
                fb = new FlagBag();
                fb.id = id;
                fb.name = "flag_bag";
                fb.gold = -1;
                fb.gem = -1;
                Manager.FLAGS_BAGS.add(fb);
            }
            short[] arr = new short[list.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = list.get(i);
            }
            fb.iconEffect = arr;
        }
        return Map.of("ok", true, "note", "Đã lưu cờ " + id + " (" + list.size() + " khung). Người chơi thấy hình mới sau khi vào lại game");
    }

    /** Gán vật phẩm đeo lưng sang cờ khác. */
    static Object flagAssign(Map<String, Object> b) throws Exception {
        int item = intv(b.get("item")), flag = intv(b.get("flag"));
        ItemTemplate t = ItemService.gI().getTemplate(item);
        if (t == null || t.type != 11) {
            throw new IllegalArgumentException("Vật phẩm " + item + " không phải đeo lưng");
        }
        update("update item_template set part=? where id=?", flag, item);
        t.part = (short) flag;
        nro.models.data.DataVersionService.resync();
        return Map.of("ok", true, "note", t.name + " -> cờ " + flag + ". Người chơi mặc lại để thấy hình mới");
    }

    /** Thú cưỡi: ảnh mount_{part}_0 / _1 có đủ và đúng số khung không. */
    static Object mounts() throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ItemTemplate t : Manager.ITEM_TEMPLATES) {
            if (t == null || (t.type != 23 && t.type != 24)) {
                continue;
            }
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", t.id);
            o.put("name", t.name);
            o.put("icon", t.iconID);
            o.put("part", t.part);
            List<String> warn = new ArrayList<>();
            if (t.type == 23 && t.part >= 0) {
                int ok = 0;
                for (int s = 0; s < 2; s++) {
                    String nm = "mount_" + t.part + "_" + s;
                    int n = Manager.getNFrameImageByName(nm);
                    File f = new File("data/img_by_name/x4/" + nm + ".png");
                    if (n > 0 && f.exists()) {
                        ok++;
                    } else if (n > 0) {
                        warn.add("thiếu file " + nm);
                    }
                }
                if (ok == 0) {
                    warn.add("chưa có ảnh mount_" + t.part + " (cưỡi sẽ không hiện hình)");
                }
                o.put("frames", Manager.getNFrameImageByName("mount_" + t.part + "_0") + " / " + Manager.getNFrameImageByName("mount_" + t.part + "_1"));
            } else {
                o.put("frames", "");
            }
            o.put("warn", String.join("; ", warn));
            out.add(o);
        }
        return out;
    }

    static Object dataVersion() {
        return Map.of("vsItem", DataGame.vsItem, "vsData", DataGame.vsData, "vsMap", DataGame.vsMap, "items", Manager.ITEM_TEMPLATES.size());
    }

    /** Buộc mọi client tải lại danh sách item ở lần vào game sau. */
    static Object bumpItemVersion() throws Exception {
        int v = DataGame.vsItem >= 120 || DataGame.vsItem < 1 ? 1 : DataGame.vsItem + 1;
        update("update data_version set ver=? where name='item'", v);
        DataGame.vsItem = (byte) v;
        return Map.of("ok", true, "note", "Phiên bản item: " + v + ". Client tải lại danh sách item ở lần vào game sau");
    }

    // ------------------------------------------------------------------ đeo lưng hiệu ứng (cờ 201 - 254)

    /** Khung hình quái (data/mob/x2/{id}): [loại 1 byte][độ dài 4 byte][số ảnh][id,x,y,w,h]...[số khung short][k, (dx short, dy short, ảnh)...]...[độ dài ảnh int][PNG].
     *  Kiểu khác (vd quái lớn) không đọc được khung: trả sheet=true để panel hiện cả ảnh. */
    static Map<String, Object> mobSprite(int id) throws Exception {
        byte[] b = mobFile(id);
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("id", id);
        try {
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(b));
            if (in.readByte() != 0) {
                throw new IllegalStateException("kiểu khác");
            }
            in.readInt();
            List<int[]> imgs = new ArrayList<>();
            int n = in.readUnsignedByte();
            for (int i = 0; i < n; i++) {
                int[] r = {in.readUnsignedByte(), in.readUnsignedByte(), in.readUnsignedByte(), in.readUnsignedByte(), in.readUnsignedByte()};
                if (r[0] != i) {
                    throw new IllegalStateException("kiểu khác");
                }
                imgs.add(r);
            }
            List<List<int[]>> frames = new ArrayList<>();
            int nf = in.readShort();
            for (int i = 0; i < nf; i++) {
                int k = in.readUnsignedByte();
                List<int[]> parts = new ArrayList<>();
                for (int j = 0; j < k; j++) {
                    parts.add(new int[]{in.readShort(), in.readShort(), in.readUnsignedByte()});
                }
                frames.add(parts);
            }
            o.put("imgs", imgs);
            o.put("frames", frames);
        } catch (Exception e) {
            o.put("sheet", true);
        }
        return o;
    }

    static byte[] mobFile(int id) throws Exception {
        File f = new File("data/mob/x2/" + id);
        if (id < 0 || !f.exists()) {
            throw new IllegalArgumentException("Không có ảnh quái " + id);
        }
        return java.nio.file.Files.readAllBytes(f.toPath());
    }

    /** Ảnh PNG nằm trong file quái (sau 4 byte độ dài). */
    static byte[] mobPng(int id) throws Exception {
        byte[] b = mobFile(id);
        for (int i = 4; i + 8 <= b.length; i++) {
            if ((b[i] & 0xff) == 0x89 && b[i + 1] == 'P' && b[i + 2] == 'N' && b[i + 3] == 'G') {
                int len = ((b[i - 4] & 0xff) << 24) | ((b[i - 3] & 0xff) << 16) | ((b[i - 2] & 0xff) << 8) | (b[i - 1] & 0xff);
                return java.util.Arrays.copyOfRange(b, i, len > 0 && i + len <= b.length ? i + len : b.length);
            }
        }
        throw new IllegalArgumentException("File quái " + id + " không có ảnh");
    }

    /** Đọc DataEffect: ảnh, khung, hoạt ảnh theo trạng thái nhân vật (1 đứng, 2 chạy, 3 nhảy, 4 rơi, 10 bay...). */
    static Map<String, Object> effectData(int id) throws Exception {
        File f = new File("data/effdata/DataEffect_" + id);
        if (!f.exists()) {
            throw new IllegalArgumentException("Không có hiệu ứng " + id);
        }
        java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(java.nio.file.Files.readAllBytes(f.toPath())));
        List<int[]> imgs = new ArrayList<>();
        int n = in.readByte();
        for (int i = 0; i < n; i++) {
            imgs.add(new int[]{in.readByte(), in.readUnsignedByte(), in.readUnsignedByte(), in.readUnsignedByte(), in.readUnsignedByte()});
        }
        List<List<int[]>> frames = new ArrayList<>();
        int nf = in.readShort();
        for (int i = 0; i < nf; i++) {
            int k = in.readByte();
            List<int[]> parts = new ArrayList<>();
            for (int j = 0; j < k; j++) {
                parts.add(new int[]{in.readShort(), in.readShort(), in.readByte()});
            }
            frames.add(parts);
        }
        int na = in.readShort();
        Map<String, List<Integer>> anim = new LinkedHashMap<>();
        List<Integer> all = new ArrayList<>(), cur = new ArrayList<>();
        for (int i = 0; i < na; i++) {
            int v = in.readShort();
            if (v >= 0) {
                cur.add(v);
                all.add(v);
            } else {
                anim.put(String.valueOf(Math.abs(v + 500)), cur);
                cur = new ArrayList<>();
            }
        }
        if (anim.isEmpty()) {
            anim.put("all", all);
        }
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("id", id);
        o.put("imgs", imgs);
        o.put("frames", frames);
        o.put("anim", anim);
        return o;
    }

    /** Hiệu ứng dùng được làm đeo lưng (có hoạt ảnh theo trạng thái) + vật phẩm đang dùng. */
    static Object effectBags() throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        for (int id = 201; id <= 254; id++) {
            if (!new File("data/effdata/DataEffect_" + id).exists()) {
                continue;
            }
            Map<String, Object> d = effectData(id);
            @SuppressWarnings("unchecked")
            Map<String, List<Integer>> anim = (Map<String, List<Integer>>) d.get("anim");
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", id);
            o.put("byStatus", !anim.containsKey("all"));
            List<Map<String, Object>> used = new ArrayList<>();
            for (ItemTemplate t : Manager.ITEM_TEMPLATES) {
                if (t != null && t.type == 11 && t.part == id) {
                    used.add(Map.of("id", t.id, "name", t.name, "icon", t.iconID));
                }
            }
            o.put("items", used);
            out.add(o);
        }
        return out;
    }

    // ------------------------------------------------------------------ aura / thú cưỡi / cờ: thư viện hình để chọn

    /** Ảnh theo tên (img_by_name) dạng {prefix}_{id}_{lớp}: id -> [số khung lớp 0, số khung lớp 1] (0 = không có / ảnh giữ chỗ). */
    private static Map<Integer, int[]> layered(String prefix) {
        Map<Integer, int[]> m = new java.util.TreeMap<>();
        for (Map.Entry<String, Byte> e : Manager.IMAGES_BY_NAME.entrySet()) {
            String k = e.getKey();
            if (!k.startsWith(prefix + "_")) {
                continue;
            }
            String[] a = k.substring(prefix.length() + 1).split("_");
            if (a.length != 2) {
                continue;
            }
            try {
                int id = Integer.parseInt(a[0]), layer = Integer.parseInt(a[1]);
                if (layer < 0 || layer > 1) {
                    continue;
                }
                File f = new File("data/img_by_name/x2/" + k + ".png");
                int n = e.getValue();
                if (!f.exists() || f.length() < 200) { // ảnh giữ chỗ 1x1
                    n = 0;
                }
                m.computeIfAbsent(id, x -> new int[2])[layer] = n;
            } catch (NumberFormatException ignored) {
            }
        }
        m.values().removeIf(v -> v[0] == 0 && v[1] == 0);
        return m;
    }

    static Object auras() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Integer, int[]> e : layered("aura").entrySet()) {
            out.add(Map.of("id", e.getKey(), "n0", e.getValue()[0], "n1", e.getValue()[1]));
        }
        return out;
    }

    static Object mountImages() {
        Map<Integer, List<String>> used = new HashMap<>();
        for (ItemTemplate t : Manager.ITEM_TEMPLATES) {
            if (t != null && t.type == 23 && t.part >= 0) {
                used.computeIfAbsent((int) t.part, k -> new ArrayList<>()).add(t.name);
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Integer, int[]> e : layered("mount").entrySet()) {
            out.add(Map.of("id", e.getKey(), "n0", e.getValue()[0], "n1", e.getValue()[1], "items", used.getOrDefault(e.getKey(), List.of())));
        }
        return out;
    }

    /** Đổi hình thú cưỡi của vật phẩm (part = số ảnh mount_{part}_0/1). */
    static Object mountAssign(Map<String, Object> b) throws Exception {
        int item = intv(b.get("item")), part = intv(b.get("part"));
        ItemTemplate t = ItemService.gI().getTemplate(item);
        if (t == null || t.type != 23) {
            throw new IllegalArgumentException("Vật phẩm " + item + " không phải thú cưỡi");
        }
        if (Manager.getNFrameImageByName("mount_" + part + "_0") == 0 && Manager.getNFrameImageByName("mount_" + part + "_1") == 0) {
            throw new IllegalArgumentException("Chưa có ảnh mount_" + part);
        }
        update("update item_template set part=? where id=?", part, item);
        t.part = (short) part;
        DataGame.MAP_MOUNT_NUM.put(t.id, (short) (part + 30000));
        nro.models.data.DataVersionService.resync();
        return Map.of("ok", true, "note", t.name + " -> hình thú cưỡi " + part + ". Người chơi cưỡi lại để thấy");
    }

    /** Aura từng cấp của thẻ radar (-1 = không aura, null / "" = dùng mặc định). */
    static Object radarAura(Map<String, Object> b) throws Exception {
        int card = intv(b.get("card")), lv = intv(b.get("lv"));
        if (lv < 1 || lv > 3) {
            throw new IllegalArgumentException("Cấp 1 - 3");
        }
        Object a = b.get("aura");
        if (a == null || str(a).isBlank()) {
            update("delete from radar_aura where card_id=? and lv=?", card, lv);
        } else {
            update("replace into radar_aura (card_id, lv, aura) values (?, ?, ?)", card, lv, intv(a));
        }
        try (java.sql.Connection con = nro.models.data.LocalManager.getConnection()) {
            nro.models.services.RadarService.loadAuraOverride(con);
        }
        return Map.of("ok", true, "note", "Đã đặt aura thẻ " + card + " Lv." + lv + ". Người chơi bật lại thẻ để thấy");
    }

    /** Thư viện cờ đeo lưng (khung hình) để chọn. */
    static Object flagGallery() throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows("select id, icon_data from flag_bag order by id")) {
            String fr = str(r.get("icon_data")).replaceAll("[^0-9,-]", "");
            if (fr.isEmpty() || fr.startsWith("-")) {
                continue;
            }
            out.add(Map.of("id", intv(r.get("id")), "frames", fr));
        }
        return out;
    }
}

