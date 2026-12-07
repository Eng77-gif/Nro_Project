package nro.models.clan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.models.data.LocalManager;
import nro.models.item.Item;
import nro.models.services.ItemService;
import nro.models.utils.Logger;

/**
 * Rương bang hội (Panchy ở Lãnh địa Bang Hội): đồ chung của bang, thành viên nào cũng cất / lấy được.
 * Lưu bảng clan_box, mỗi lần cất / lấy ghi ngay.
 */
public final class ClanBox {

    private static final com.google.gson.Gson GSON = new com.google.gson.Gson();
    private static final Map<Integer, ClanBox> CACHE = new HashMap<>();

    public final int clanId;
    /** Số ô đã mua thêm bằng ngọc + capsule. */
    public int bought;
    public final List<Item> items = new ArrayList<>();

    private ClanBox(int clanId) {
        this.clanId = clanId;
    }

    /** Ô tối đa: cơ bản + 1 ô mỗi cấp bang từ cấp 3 (Dr. Brief: "+1 ô trống tối đa rương bang") + ô đã mua. */
    public int slots(Clan clan) {
        return Math.min(ClanConfig.BOX_MAX, ClanConfig.boxBase + Math.max(0, clan.level - 2) + bought);
    }

    public static synchronized ClanBox of(Clan clan) {
        ClanBox b = CACHE.get(clan.id);
        if (b != null) {
            return b;
        }
        b = new ClanBox(clan.id);
        try (Connection con = LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("select bought, data from clan_box where clan_id = ?")) {
            ps.setInt(1, clan.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    b.bought = rs.getInt(1);
                    for (Map<?, ?> m : GSON.fromJson(rs.getString(2), Map[].class)) {
                        Item it = ItemService.gI().createNewItem((short) ((Number) m.get("id")).intValue(), ((Number) m.get("q")).intValue());
                        it.itemOptions.clear();
                        for (Object o : (List<?>) m.get("o")) {
                            List<?> p = (List<?>) o;
                            it.itemOptions.add(new Item.ItemOption(((Number) p.get(0)).intValue(), ((Number) p.get(1)).intValue()));
                        }
                        it.createTime = ((Number) m.get("t")).longValue();
                        b.items.add(it);
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Rương bang " + clan.id + ": không đọc được: " + e.getMessage() + "\n");
            return null; // đọc lỗi thì không cho dùng, tránh ghi đè mất đồ
        }
        CACHE.put(clan.id, b);
        return b;
    }

    public synchronized void save() throws Exception {
        List<Map<String, Object>> l = new ArrayList<>();
        for (Item it : items) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", it.template.id);
            m.put("q", it.quantity);
            List<int[]> o = new ArrayList<>();
            for (Item.ItemOption io : it.itemOptions) {
                o.add(new int[]{io.optionTemplate.id, io.param});
            }
            m.put("o", o);
            m.put("t", it.createTime);
            l.add(m);
        }
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement("replace into clan_box (clan_id, bought, data) values (?, ?, ?)")) {
            ps.setInt(1, clanId);
            ps.setInt(2, bought);
            ps.setString(3, GSON.toJson(l));
            ps.executeUpdate();
        }
    }

    public static synchronized void drop(int clanId) {
        CACHE.remove(clanId);
        try (Connection con = LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement("delete from clan_box where clan_id = ?")) {
            ps.setInt(1, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("Rương bang " + clanId + ": không xoá được: " + e.getMessage() + "\n");
        }
    }

    public static void init() {
        try (Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists clan_box (clan_id int primary key, bought int not null default 0, data mediumtext not null)");
        } catch (Exception e) {
            Logger.error("Rương bang: không tạo được bảng clan_box: " + e.getMessage() + "\n");
        }
    }
}
