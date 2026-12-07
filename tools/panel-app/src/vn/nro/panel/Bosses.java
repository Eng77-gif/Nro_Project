package vn.nro.panel;

import android.app.Dialog;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import static vn.nro.panel.Ui.*;

/** Boss: đang có mặt / nghỉ, cho rời bản đồ, hồi sinh, xoá, gọi boss mới. */
final class Bosses extends Screen {
    static String state = "alive";
    static JSONArray templates;
    LinearLayout lst;

    Bosses() {
        super("bosses", "Boss", false);
    }

    @Override
    View fab() {
        return MainActivity.fab("plus", "Gọi boss", this::spawn);
    }

    @Override
    void build(LinearLayout m) {
        LinearLayout show = list(S1);
        show.addView(li(lead("star"), "Sân khấu boss", "Xem từng boss diễn chiêu lên mộc nhân", chev(), () -> a.open(new BossShow())));
        add(m, show, 0);
        ((LinearLayout.LayoutParams) show.getLayoutParams()).bottomMargin = dp(12);
        chips(m, new String[][]{{"alive", "Đang có mặt"}, {"rest", "Đang nghỉ"}, {"panel", "Gọi từ panel"}, {"", "Tất cả"}}, state, k -> {
            state = k;
            load();
        }).setPadding(0, 0, 0, dp(12));
        lst = col();
        m.addView(lst);
        lst.addView(skeleton(3));
        load();
        every(15000, this::load);
    }

    void load() {
        get("bosses/page?" + Api.q("q", "", "state", state, "sort", "", "size", "100", "page", "1"), lst, r -> {
            lst.removeAllViews();
            JSONArray rows = ((JSONObject) r).optJSONArray("rows");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                lst.addView(card(rows.getJSONObject(i)));
            }
            if (lst.getChildCount() == 0) {
                lst.addView(empty("Không có boss"));
            }
        });
    }

    View card(final JSONObject b) {
        boolean alive = b.optBoolean("alive");
        LinearLayout c = Ui.card();
        c.setPadding(0, dp(4), 0, alive ? dp(14) : dp(4));
        c.setBackground(press(surface(S1, 16)));
        LinearLayout r = li(av(b.optInt("avatar", -1), "boss", 44), b.optString("name"), alive ? b.optString("map") : b.optString("state"),
                tag(alive ? "có mặt" : b.optString("state"), alive ? 1 : 0), null);
        c.addView(r);
        if (alive) {
            double hp = b.optDouble("hp"), max = b.optDouble("hpMax");
            LinearLayout hb = col();
            hb.setPadding(dp(16), 0, dp(16), 0);
            float pct = max > 0 ? (float) (hp * 100 / max) : 0;
            hb.addView(meter(pct, pct > 50 ? OK : pct > 20 ? WARN : BAD));
            LinearLayout hr = Ui.row();
            hr.addView(text(sh(hp) + " / " + sh(max) + " HP", 12, SUB, false), lp(0, H, 1));
            hr.addView(text(Math.round(pct) + "%", 12, ON, true));
            add(hb, hr, 6);
            c.addView(hb);
        }
        c.setOnClickListener(v -> sheet(b));
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(W, H);
        l.bottomMargin = dp(10);
        c.setLayoutParams(l);
        return c;
    }

    void sheet(final JSONObject b) {
        boolean alive = b.optBoolean("alive");
        LinearLayout box = col();
        LinearLayout h = row();
        h.addView(av(b.optInt("avatar", -1), "boss", 56));
        LinearLayout t = col();
        t.addView(text(b.optString("name"), 20, ON, true));
        t.addView(text("#" + b.optInt("id") + " · " + b.optString("state") + (b.optBoolean("panel") ? " · gọi từ panel" : ""), 13, SUB, false));
        LinearLayout.LayoutParams tl = lp(0, H, 1);
        tl.leftMargin = dp(14);
        h.addView(t, tl);
        box.addView(h);
        LinearLayout c = col();
        c.setBackground(shape(S2, 12));
        c.setPadding(dp(14), dp(6), dp(14), dp(6));
        kv(c, "Vị trí", b.optString("map", "—"));
        kv(c, "HP", (alive ? fmt(b.optDouble("hp")) + " / " : "") + fmt(b.optDouble("hpMax")));
        add(box, c, 14);
        String key = b.optString("key");
        btns(box, alive ? btn("Cho rời bản đồ", null, TONAL, () -> run("boss/remove", key, false))
                        : btn("Xuất hiện ngay", null, FILL, () -> run("boss/respawn", key, false)),
                btn("Xoá hẳn", null, DANGER, () -> confirm("Xoá hẳn boss?", b.optString("name") + " sẽ không hồi sinh tới lần khởi động máy chủ sau.", "Xoá hẳn", true,
                        () -> run("boss/remove", key, true))));
        Ui.sheet(null, box, false);
    }

    void run(String path, String key, boolean del) {
        closeAll();
        act(path, Api.o("key", key, "delete", del), null, r -> Api.UI.postDelayed(this::load, 1500));
    }

    void spawn() {
        if (templates == null) {
            get("boss/templates", r -> {
                templates = (JSONArray) r;
                spawn();
            });
            return;
        }
        final LinearLayout b = col();
        final JSONObject[] pick = new JSONObject[1];
        final LinearLayout holder = col();
        b.addView(holder);
        final EditText mp = field(b, "Bản đồ (để trống = mặc định của boss)", null, "Mặc định", NUM);
        LinearLayout[] c = two(b);
        final EditText zone = field(c[0], "Khu", null, "Ngẫu nhiên", NUM), cnt = field(c[1], "Số lượng", "1", null, NUM);
        final CheckBox once = check(b, "Chỉ xuất hiện 1 lần, không hồi sinh", false);
        final Dialog[] dg = new Dialog[1];
        final LinearLayout ok = btn("Gọi boss", null, FILL, () -> act("boss/spawn", Api.o("bossId", pick[0].optInt("id"), "mapId", mp.getText().toString().trim(),
                "zone", zone.getText().toString().trim(), "count", Math.max(1, num(cnt, 1)), "once", once.isChecked()), null, r -> {
            dg[0].dismiss();
            Api.UI.postDelayed(this::load, 2500);
        }));
        enable(ok, false);
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            holder.removeAllViews();
            View r = li(lead("boss"), pick[0] != null ? pick[0].optString("name") : "Chọn boss",
                    pick[0] != null ? "#" + pick[0].optInt("id") + " · đang có " + pick[0].optInt("running") : "Bấm để tìm", chev(), () -> picker(x -> {
                        pick[0] = x;
                        enable(ok, true);
                        draw[0].run();
                    }));
            r.setPadding(0, dp(8), 0, dp(8));
            holder.addView(r);
        };
        draw[0].run();
        btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), ok);
        dg[0] = Ui.sheet("Gọi boss", b, false);
    }

    void picker(final ItemCb cb) {
        LinearLayout b = col();
        final LinearLayout res = list(S2);
        final Dialog[] dg = new Dialog[1];
        final EditText[] q = new EditText[1];
        final Runnable draw = () -> {
            res.removeAllViews();
            String s = q[0].getText().toString().trim().toLowerCase(VI);
            for (int i = 0; i < templates.length() && res.getChildCount() < 80; i++) {
                final JSONObject t = templates.optJSONObject(i);
                if (!s.isEmpty() && !t.optString("name").toLowerCase(VI).contains(s) && !String.valueOf(t.optInt("id")).equals(s)) {
                    continue;
                }
                int run = t.optInt("running");
                res.addView(li(null, t.optString("name"), "#" + t.optInt("id") + (run > 0 ? " · đang có " + run : ""), null, () -> {
                    dg[0].dismiss();
                    cb.on(t);
                }));
            }
            if (res.getChildCount() == 0) {
                res.addView(empty("Không thấy"));
            }
        };
        q[0] = search(b, "Tên boss", null);
        add(b, res, 12);
        onText(q[0], draw);
        draw.run();
        dg[0] = Ui.sheet("Chọn boss", b, true);
    }
}
