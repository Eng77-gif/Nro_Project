package vn.nro.panel;

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import static vn.nro.panel.Ui.*;

/** Máy chủ: tình trạng, thao tác nhanh, tài nguyên, top sức mạnh, người đang online. */
final class Home extends Screen {
    Home() {
        super("home", "Máy chủ", false);
    }

    @Override
    void build(final LinearLayout m) {
        final LinearLayout box = col();
        m.addView(box);
        box.addView(empty("Đang tải..."));
        get("stats", box, r -> {
            JSONObject s = (JSONObject) r;
            box.removeAllViews();
            final TextView online = hero(box, s);

            sec(box, "Thao tác nhanh");
            grid(box, 3,
                    tile("save", "Lưu tất cả", false, () -> More.save(this)),
                    tile("bell", "Thông báo", false, () -> a.open(new More.Notify())),
                    tile("power", "Bảo trì", true, () -> a.open(new More.Maint())),
                    tile("shield", "Gỡ chặn IP", false, () -> act("ddos/unban", Api.o(), null, null)),
                    tile("store", "Nạp lại shop", false, () -> act("shop/reload", Api.o(), "Đã nạp lại cửa hàng", null)),
                    tile("event", "Nạp lại sự kiện", false, () -> act("season/cmd", Api.o("cmd", "reload"), null, null)));

            sec(box, "Tài nguyên");
            LinearLayout c = card();
            double used = s.optDouble("memUsedMb", 0), max = s.optDouble("memMaxMb", 0);
            kv(c, "Bộ nhớ RAM", fmt(used) + " / " + fmt(max) + " MB");
            c.addView(meter(max > 0 ? (float) (used * 100 / max) : 0, PRI));
            double cpu = s.optDouble("cpuLoad", -1);
            kv(c, "CPU", (cpu < 0 ? "—" : String.format(VI, "%.2f", cpu)) + " / " + s.optInt("cpus") + " nhân");
            kv(c, "Tài khoản", fmt(s.optDouble("accounts")));
            kv(c, "Nhân vật", fmt(s.optDouble("players")));
            JSONArray se = s.optJSONArray("seasons");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; se != null && i < se.length(); i++) {
                sb.append(i == 0 ? "" : ", ").append(se.optString(i));
            }
            kv(c, "Sự kiện", sb.length() == 0 ? "Không có" : sb);
            kv(c, "Khởi động lúc", s.optString("startedAt"));
            box.addView(c);

            sec(box, "Top sức mạnh");
            final LinearLayout top = list(S1);
            top.addView(empty("Đang tải..."));
            box.addView(top);
            get("tops?kind=power", top, t -> {
                JSONArray L = (JSONArray) t;
                top.removeAllViews();
                for (int i = 0; i < Math.min(5, L.length()); i++) {
                    JSONObject p = L.getJSONObject(i);
                    top.addView(pRow(this, p, "Hạng " + (i + 1) + " · #" + p.optInt("id"), sh(p.optDouble("point")) + " SM"));
                }
                if (L.length() == 0) {
                    top.addView(empty("Chưa có"));
                }
            });

            sec(box, "Đang online");
            final LinearLayout on = list(S1);
            on.addView(empty("Đang tải..."));
            box.addView(on);
            get("players?online=1", on, t -> {
                JSONArray L = (JSONArray) t;
                on.removeAllViews();
                for (int i = 0; i < Math.min(15, L.length()); i++) {
                    JSONObject p = L.getJSONObject(i);
                    on.addView(pRow(this, p, "#" + p.optInt("id"), p.optString("map")));
                }
                if (L.length() == 0) {
                    on.addView(empty("Chưa có ai online"));
                }
            });

            every(15000, () -> get("stats", x -> online.setText(fmt(((JSONObject) x).optDouble("online")))));
        });
    }

    /** Thẻ lớn đầu trang; trả về ô số người online để cập nhật. */
    static TextView hero(LinearLayout box, JSONObject s) {
        LinearLayout h = col();
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{dark ? 0xff3348b8 : 0xff3355e0, dark ? 0xff6a35c4 : 0xff7b3fe0});
        g.setCornerRadius(dp(28));
        h.setBackground(g);
        h.setPadding(dp(20), dp(18), dp(20), dp(18));
        boolean maint = s.optBoolean("maintenance");
        TextView st = text(maint ? "Đang bảo trì" : "Đang hoạt động", 12, 0xffffffff, true);
        st.setBackground(shape(maint ? 0x66c62f3f : 0x33ffffff, 99));
        st.setPadding(dp(10), dp(3), dp(10), dp(4));
        LinearLayout sr = row();
        sr.addView(st);
        h.addView(sr);
        add(h, line(s.optString("server", "NRO"), 22, 0xffffffff, true), 10);
        TextView big = text(fmt(s.optDouble("online")), 54, 0xffffffff, true);
        h.addView(big);
        h.addView(text("người đang online · tối đa " + fmt(s.optDouble("maxPlayer")), 13, 0xddffffff, false));
        long up = s.optLong("uptimeSec");
        add(h, text(fmt(s.optDouble("botsOnline")) + " bot   ·   " + fmt(s.optDouble("bosses")) + " boss   ·   chạy " + up / 86400 + "n " + up % 86400 / 3600 + "g " + up % 3600 / 60 + "p", 13, 0xddffffff, false), 12);
        box.addView(h);
        return big;
    }

    /** Dòng người chơi, bấm mở chi tiết. */
    static View pRow(final Screen s, JSONObject p, String sub, String right) {
        final int id = p.optInt("id");
        return li(av(p.optInt("avatar", -1), "users", 44), p.optString("name"), sub, rt(right), () -> s.a.open(new Players.Player(id)));
    }
}
