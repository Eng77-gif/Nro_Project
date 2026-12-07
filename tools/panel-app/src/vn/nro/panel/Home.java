package vn.nro.panel;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import static vn.nro.panel.Ui.*;

/** Tổng quan máy chủ: trạng thái, chỉ số trực tiếp có biểu đồ, thao tác nhanh, hệ thống, top, người online. */
final class Home extends Screen {
    static final int POLL_MS = 5000; // 120 mẫu x 5 giây = 10 phút trên biểu đồ
    TextView[] val = new TextView[4], sub = new TextView[4];
    Chart[] charts = new Chart[3];

    Home() {
        super("home", "Tổng quan", false);
    }

    @Override
    String sub() {
        return MainActivity.host();
    }

    @Override
    void build(final LinearLayout m) {
        final LinearLayout box = col();
        m.addView(box);
        LinearLayout sk = card();
        sk.addView(skeleton(3));
        box.addView(sk);
        get("stats", box, r -> {
            JSONObject s = (JSONObject) r;
            box.removeAllViews();
            hero(box, s);
            kpis(box);
            update(s, true);
            add(box, text("Biểu đồ: 10 phút gần nhất, đo trong lúc mở ứng dụng.", 11.5f, SUB, false), 8).setPadding(dp(4), 0, 0, 0);

            sec(box, "Thao tác nhanh");
            grid(box, 3,
                    tile("save", "Lưu tất cả", false, () -> More.save(this)),
                    tile("bell", "Thông báo", false, () -> a.open(new More.Notify())),
                    tile("power", "Bảo trì", true, () -> a.open(new More.Maint())),
                    tile("shield", "Gỡ chặn IP", false, () -> act("ddos/unban", Api.o(), null, null)),
                    tile("store", "Nạp lại shop", false, () -> act("shop/reload", Api.o(), "Đã nạp lại cửa hàng", null)),
                    tile("event", "Nạp lại sự kiện", false, () -> act("season/cmd", Api.o("cmd", "reload"), null, null)));

            sec(box, "Hệ thống");
            LinearLayout c = card();
            kv(c, "Tài khoản", fmt(s.optDouble("accounts")));
            kv(c, "Nhân vật", fmt(s.optDouble("players")));
            kv(c, "Luồng xử lý", fmt(s.optDouble("threads")));
            kv(c, "Khởi động lúc", s.optString("startedAt"));
            JSONArray se = s.optJSONArray("seasons");
            LinearLayout ev = row();
            ev.setPadding(0, dp(7), 0, dp(7));
            ev.addView(text("Sự kiện", 14, SUB, false), lp(0, H, 1));
            LinearLayout tags = col();
            tags.setGravity(Gravity.END);
            for (int i = 0; se != null && i < se.length(); i++) {
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(H, H);
                l.topMargin = i == 0 ? 0 : dp(4);
                tags.addView(tag(se.optString(i), 3), l);
            }
            if (tags.getChildCount() == 0) {
                tags.addView(text("Không có", 14, ON, true));
            }
            ev.addView(tags);
            c.addView(ev);
            box.addView(c);

            sec(box, "Top sức mạnh");
            final LinearLayout top = list(S1);
            top.addView(skeleton(3));
            box.addView(top);
            get("tops?kind=power", top, t -> {
                JSONArray L = (JSONArray) t;
                top.removeAllViews();
                for (int i = 0; i < Math.min(5, L.length()); i++) {
                    JSONObject p = L.getJSONObject(i);
                    top.addView(pRow(this, p, "Hạng " + (i + 1) + "  ·  #" + p.optInt("id"), sh(p.optDouble("point")) + " SM"));
                }
                if (L.length() == 0) {
                    top.addView(empty("Chưa có"));
                }
            });

            sec(box, "Đang online");
            final LinearLayout on = list(S1);
            on.addView(skeleton(2));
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

            every(POLL_MS, () -> get("stats", x -> update((JSONObject) x, true)));
        });
    }

    /** Thẻ trạng thái máy chủ. */
    void hero(LinearLayout box, JSONObject s) {
        boolean maint = s.optBoolean("maintenance");
        LinearLayout h = col();
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                maint ? new int[]{0xff7f1d1d, 0xff3b0d0d} : dark ? new int[]{0xffc2410c, 0xff5a1f08} : new int[]{0xfffb8a2c, 0xffd9480f});
        g.setCornerRadius(dp(20));
        h.setBackground(g);
        lift(h);
        h.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout r = row();
        r.addView(dot(maint ? 0xffffb4b4 : 0xffb7f7c9, true));
        TextView st = text(maint ? "Đang bảo trì" : "Đang hoạt động", 13, 0xffffffff, true);
        st.setPadding(dp(8), 0, 0, 0);
        r.addView(st, lp(0, H, 1));
        long up = s.optLong("uptimeSec");
        TextView ut = tag("Chạy " + (up / 86400 > 0 ? up / 86400 + "n " : "") + up % 86400 / 3600 + "g " + up % 3600 / 60 + "p", 0);
        ut.setBackground(shape(0x33ffffff, 99));
        ut.setTextColor(0xffffffff);
        r.addView(ut);
        h.addView(r);
        add(h, line(s.optString("server", "NRO"), 28, 0xffffffff, true), 12);
        add(h, text(s.optInt("cpus") + " nhân CPU  ·  " + fmt(s.optDouble("memMaxMb")) + " MB RAM  ·  khởi động " + s.optString("startedAt"), 12.5f, 0xccffffff, false), 4);
        box.addView(h);
    }

    void kpis(LinearLayout box) {
        String[] label = {"Người online", "Bộ nhớ", "Tải CPU", "Boss"};
        int[] color = {dark ? 0xff60a5fa : 0xff2563eb, OK, WARN};
        View[] cells = new View[4];
        for (int i = 0; i < 4; i++) {
            LinearLayout k = card();
            k.setPadding(dp(14), dp(12), dp(14), dp(12));
            k.addView(line(label[i], 12.5f, SUB, false));
            val[i] = line("—", 24, ON, true);
            add(k, val[i], 4);
            sub[i] = line("", 12, SUB, false);
            k.addView(sub[i]);
            if (i < 3) {
                charts[i] = new Chart(color[i]);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(W, dp(34));
                cl.topMargin = dp(8);
                k.addView(charts[i], cl);
            } else {
                View sp = new View(a);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(W, dp(34));
                cl.topMargin = dp(8);
                k.addView(sp, cl);
            }
            cells[i] = k;
        }
        ((LinearLayout.LayoutParams) grid(box, 2, cells).getLayoutParams()).topMargin = dp(10);
    }

    void update(JSONObject s, boolean sample) {
        double used = s.optDouble("memUsedMb", 0), max = s.optDouble("memMaxMb", 0), cpu = s.optDouble("cpuLoad", -1);
        float ram = max > 0 ? (float) (used * 100 / max) : 0;
        if (sample) {
            Chart.Live.add((float) s.optDouble("online"), ram, (float) Math.max(0, cpu));
        }
        val[0].setText(fmt(s.optDouble("online")));
        sub[0].setText("tối đa " + fmt(s.optDouble("maxPlayer")));
        val[1].setText(Math.round(ram) + "%");
        sub[1].setText(fmt(used) + " / " + fmt(max) + " MB");
        val[1].setTextColor(ram >= 90 ? BAD : ram >= 75 ? WARN : ON);
        val[2].setText(cpu < 0 ? "—" : String.format(VI, "%.2f", cpu));
        sub[2].setText("trung bình · " + s.optInt("cpus") + " nhân");
        val[3].setText(fmt(s.optDouble("bosses")));
        sub[3].setText(fmt(s.optDouble("botsOnline")) + " bot online");
        for (int i = 0; i < 3; i++) {
            charts[i].set(Chart.Live.get(i));
        }
    }

    /** Dòng người chơi, bấm mở chi tiết. */
    static View pRow(final Screen s, JSONObject p, String sub, String right) {
        final int id = p.optInt("id");
        return li(av(p.optInt("avatar", -1), "users", 40), p.optString("name"), sub, rt(right), () -> s.a.open(new Players.Player(id)));
    }
}
