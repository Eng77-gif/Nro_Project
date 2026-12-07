package vn.nro.panel;

import android.app.Dialog;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import static vn.nro.panel.Ui.*;

/** Người chơi: tìm, lọc, xem chi tiết và thao tác. */
final class Players extends Paged {
    static final String[][] GENDER = {{"", "Mọi hành tinh"}, {"0", "Trái Đất"}, {"1", "Namếc"}, {"2", "Xayda"}};

    Players() {
        super("players", "Người chơi", false, "players/page", "nhân vật", "Tên, tài khoản hoặc ID", "state", "", "kind", "human", "gender", "", "sort", "id_desc");
    }

    @Override
    void actions(LinearLayout bar) {
        bar.addView(a.iconBtn("box", "Ai đang có vật phẩm?", () -> a.open(new People.Owners(""))));
    }

    @Override
    void filters(LinearLayout m) {
        chips(m, new String[][]{{"", "Tất cả"}, {"online", "Online"}, {"offline", "Offline"}, {"banned", "Đã khoá"}}, v("state"), k -> set("state", k));
        LinearLayout[] c = two(m);
        select(c[0], null, "Loại tài khoản", new String[][]{{"", "Người & bot"}, {"human", "Người chơi"}, {"bot", "Bot"}}, v("kind"), k -> set("kind", k));
        select(c[1], null, "Hành tinh", GENDER, v("gender"), k -> set("gender", k));
        ((LinearLayout.LayoutParams) ((View) c[0].getParent()).getLayoutParams()).topMargin = dp(10);
        select(m, null, "Sắp xếp", new String[][]{{"id_desc", "ID mới nhất"}, {"id_asc", "ID cũ nhất"}, {"name_asc", "Tên A–Z"}, {"name_desc", "Tên Z–A"}}, v("sort"), k -> set("sort", k));
        ((LinearLayout.LayoutParams) m.getChildAt(m.getChildCount() - 1).getLayoutParams()).topMargin = dp(10);
    }

    @Override
    View item(JSONObject x) {
        String st = x.optBoolean("online") ? "online" : "offline";
        if (Player.flag(x, "ban")) {
            st += " · khoá";
        }
        if (Player.flag(x, "botAccount")) {
            st += " · bot";
        }
        return Home.pRow(this, x, "#" + x.optInt("id") + " · " + st, sh(x.optDouble("power")) + " SM");
    }

    /** Chi tiết một nhân vật. */
    static final class Player extends Screen {
        final int id;
        JSONObject p;
        String where = "body";

        Player(int id) {
            super("players", "Người chơi", true);
            this.id = id;
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(3));
            get("player?id=" + id, m, r -> {
                p = (JSONObject) r;
                m.removeAllViews();
                draw(m);
            });
        }

        void draw(LinearLayout m) {
            boolean online = p.optBoolean("online"), ban = flag(p, "ban"), admin = flag(p, "is_admin");
            LinearLayout hd = card();
            hd.setOrientation(LinearLayout.HORIZONTAL);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.addView(av(p.optInt("avatar", -1), "users", 64));
            LinearLayout t = col();
            t.addView(line(p.optString("name"), 20, ON, true));
            t.addView(line("#" + p.optInt("id") + " · " + p.optString("username"), 13, SUB, false));
            LinearLayout tags = row();
            tags.addView(tag(online ? "online" : "offline", online ? 1 : 0));
            if (ban) {
                tags.addView(gap(tag("đã khoá", 2)));
            }
            if (admin) {
                tags.addView(gap(tag("admin", 3)));
            }
            if (flag(p, "botAccount")) {
                tags.addView(gap(tag("bot", 4)));
            }
            add(t, tags, 6);
            LinearLayout.LayoutParams tl = lp(0, H, 1);
            tl.leftMargin = dp(14);
            hd.addView(t, tl);
            m.addView(hd);

            String[][] st = {{"Sức mạnh", "power"}, {"Vàng", "gold"}, {"Ngọc", "gem"}, {"Hồng ngọc", "ruby"}};
            View[] cells = new View[4];
            for (int i = 0; i < 4; i++) {
                double v = p.optDouble(st[i][1]);
                cells[i] = stat(st[i][0], sh(v), fmt(v));
            }
            ((LinearLayout.LayoutParams) grid(m, 2, cells).getLayoutParams()).topMargin = dp(10);
            LinearLayout c = card();
            kv(c, "Bản đồ", p.optString("map", "—"));
            kv(c, "Tổng nạp", fmt(p.optDouble("tongnap")));
            kv(c, "Đăng nhập", People.date(p.optString("last_time_login")));
            String ip = p.optString("ip", p.optString("ip_address"));
            kv(c, "IP", ip.isEmpty() || "null".equals(ip) ? "—" : ip);
            add(m, c, 12);

            sec(m, "Thao tác");
            java.util.ArrayList<View> b = new java.util.ArrayList<View>();
            b.add(tile("money", "Cộng tiền", false, this::money));
            b.add(tile("gift", "Gửi đồ", false, this::give));
            if (online) {
                b.add(tile("map", "Dịch chuyển", false, this::tele));
                b.add(tile("kick", "Kick", true, () -> confirm("Kick người chơi?", p.optString("name") + " sẽ bị đẩy ra khỏi game.", "Kick", true,
                        () -> act("player/kick", Api.o("id", id), "Đã kick", x -> a.reload()))));
            }
            b.add(tile("lock", ban ? "Mở khoá" : "Khoá", !ban, () -> confirm(ban ? "Mở khoá tài khoản?" : "Khoá tài khoản?", "Tài khoản " + p.optString("username") + " của " + p.optString("name") + ".", ban ? "Mở khoá" : "Khoá", !ban,
                    () -> act("account/update", Api.o("id", p.opt("account_id"), "ban", ban ? 0 : 1), null, x -> a.reload()))));
            b.add(tile("star", admin ? "Bỏ admin" : "Cấp admin", false, () -> confirm(admin ? "Bỏ quyền admin?" : "Cấp quyền admin?", "Tài khoản " + p.optString("username") + " của " + p.optString("name") + ".", "Đồng ý", false,
                    () -> act("account/update", Api.o("id", p.opt("account_id"), "is_admin", admin ? 0 : 1), null, x -> a.reload()))));
            b.add(tile("power", "Chỉ số", false, this::stats));
            b.add(tile("flag", "Nhiệm vụ", false, this::task));
            b.add(tile("code", "Đổi tên", false, () -> ask("Đổi tên", null, p.optString("name"), "Đổi tên", false,
                    v -> act("player/rename", Api.o("id", id, "name", v), "Đã đổi tên", x -> a.reload()))));
            b.add(tile("trash", "Xoá nhân vật", true, () -> ask("Xoá nhân vật " + p.optString("name") + "?",
                    "Không lấy lại được; tài khoản giữ lại, đăng nhập sẽ tạo nhân vật mới. Gõ XOA để xác nhận.", "XOA", "Xoá", true, v -> {
                        if (!"XOA".equals(v)) {
                            toast("Chưa gõ đúng XOA");
                            return;
                        }
                        act("player/delete", Api.o("id", id, "confirm", "XOA"), "Đã xoá nhân vật", x -> a.onBackPressed());
                    })));
            grid(m, 3, b.toArray(new View[0]));

            sec(m, "Đồ đạc");
            final LinearLayout items = card();
            chips(m, new String[][]{{"body", "Đang mặc (" + len("body") + ")"}, {"bag", "Hành trang (" + len("bag") + ")"}, {"box", "Rương (" + len("box") + ")"}}, where, k -> {
                where = k;
                items(items);
            }).setPadding(0, 0, 0, dp(12));
            m.addView(items);
            items(items);
        }

        /** Cờ máy chủ trả dạng true/false hoặc 0/1. */
        static boolean flag(JSONObject o, String k) {
            Object v = o.opt(k);
            return v instanceof Boolean ? (Boolean) v : v != null && !"0".equals(String.valueOf(v)) && !"false".equals(String.valueOf(v)) && !"".equals(String.valueOf(v));
        }

        static View gap(View v) {
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(H, H);
            l.leftMargin = dp(6);
            v.setLayoutParams(l);
            return v;
        }

        int len(String k) {
            JSONArray L = p.optJSONArray(k);
            return L == null ? 0 : L.length();
        }

        void items(LinearLayout box) {
            box.removeAllViews();
            JSONArray L = p.optJSONArray(where);
            if (L == null || L.length() == 0) {
                box.addView(empty("Trống"));
                return;
            }
            View[] cells = new View[L.length()];
            for (int i = 0; i < L.length(); i++) {
                final JSONObject it = L.optJSONObject(i);
                FrameLayout f = new FrameLayout(a);
                f.setBackground(press(shape(S2, 10)));
                f.setMinimumHeight(dp(58));
                ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                Api.icon(iv, it.optInt("icon", -1));
                f.addView(iv, new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
                if (it.optLong("qty") > 1) {
                    TextView qn = text(sh(it.optDouble("qty")), 10.5f, ON, true);
                    qn.setPadding(0, 0, dp(5), dp(2));
                    f.addView(qn, new FrameLayout.LayoutParams(H, H, Gravity.BOTTOM | Gravity.END));
                }
                f.setOnClickListener(v -> itemSheet(it));
                cells[i] = f;
            }
            grid(box, 5, cells);
        }

        void itemSheet(final JSONObject it) {
            LinearLayout b = col();
            LinearLayout h = row();
            h.addView(av(it.optInt("icon", -1), "gift", 64));
            LinearLayout t = col();
            t.addView(text(it.optString("name"), 18, ON, true));
            t.addView(text("#" + it.optInt("id") + " · số lượng " + fmt(it.optDouble("qty")), 13, SUB, false));
            LinearLayout.LayoutParams tl = lp(0, H, 1);
            tl.leftMargin = dp(14);
            h.addView(t, tl);
            b.addView(h);
            JSONArray op = it.optJSONArray("options");
            if (op != null && op.length() > 0) {
                LinearLayout c = col();
                c.setBackground(shape(S2, 12));
                c.setPadding(dp(14), dp(10), dp(14), dp(10));
                for (int i = 0; i < op.length(); i++) {
                    TextView o = text(op.optString(i), 14, ON, false);
                    o.setPadding(0, dp(3), 0, dp(3));
                    c.addView(o);
                }
                add(b, c, 14);
            }
            final Dialog[] dg = new Dialog[1];
            btns(b, btn("Đóng", null, OUT, () -> dg[0].dismiss()), btn("Xoá", "trash", DANGER, () -> confirm("Xoá vật phẩm?", "Xoá " + it.optString("name") + " khỏi " + p.optString("name") + ".", "Xoá", true,
                    () -> act("player/removeitem", Api.o("id", id, "where", where, "index", it.optInt("slot")), "Đã xoá", x -> a.reload()))));
            dg[0] = sheet(null, b, false);
        }

        void money() {
            LinearLayout b = col();
            b.addView(text("Số âm để trừ.", 14, SUB, false));
            final EditText g = field(b, "Vàng", null, "0", NUM);
            LinearLayout[] c = two(b);
            final EditText n = field(c[0], "Ngọc", null, "0", NUM), r = field(c[1], "Hồng ngọc", null, "0", NUM);
            final Dialog[] dg = new Dialog[1];
            btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), btn("Gửi", null, FILL, () ->
                    act("player/money", Api.o("id", id, "gold", num(g, 0), "gem", num(n, 0), "ruby", num(r, 0)), "Đã cộng tiền", x -> a.reload())));
            dg[0] = sheet("Cộng / trừ tiền", b, false);
        }

        void give() {
            final LinearLayout b = col();
            final JSONObject[] pick = new JSONObject[1];
            final LinearLayout holder = col();
            b.addView(holder);
            final EditText qty = field(b, "Số lượng", "1", null, NUM);
            final EditText ops = field(b, "Chỉ số thêm", null, "50:10; 77:15", TXT);
            final CheckBox so = check(b, "Kèm chỉ số mặc định của vật phẩm", true);
            final Dialog[] dg = new Dialog[1];
            final LinearLayout ok = btn("Gửi", null, FILL, () -> act("player/give", Api.o("id", id, "itemId", pick[0].optInt("id"), "qty", Math.max(1, num(qty, 1)), "shopOptions", so.isChecked(), "options", parseOps(ops.getText().toString())),
                    "Đã gửi " + pick[0].optString("name"), x -> dg[0].dismiss()));
            enable(ok, false);
            final Runnable[] draw = new Runnable[1];
            draw[0] = () -> {
                holder.removeAllViews();
                holder.addView(pickRow(pick[0], "Chọn vật phẩm", () -> itemPicker(x -> {
                    pick[0] = x;
                    enable(ok, true);
                    draw[0].run();
                })));
            };
            draw[0].run();
            btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), ok);
            dg[0] = sheet("Gửi vật phẩm", b, false);
        }

        static final String[][] SF = {{"power", "Sức mạnh"}, {"tiemNang", "Tiềm năng"}, {"hpg", "HP gốc"}, {"mpg", "KI gốc"}, {"dameg", "Sức đánh gốc"},
                {"defg", "Giáp gốc"}, {"critg", "Chí mạng gốc"}, {"stamina", "Thể lực"}, {"maxStamina", "Thể lực tối đa"}, {"limitPower", "Giới hạn sức mạnh"}};

        void stats() {
            LinearLayout b = col();
            b.addView(text("Chỉ số gốc, chưa cộng đồ.", 14, SUB, false));
            JSONObject st = p.optJSONObject("stats");
            final EditText[] e = new EditText[SF.length];
            for (int i = 0; i < SF.length; i += 2) {
                LinearLayout[] c = two(b);
                for (int k = 0; k < 2 && i + k < SF.length; k++) {
                    e[i + k] = field(c[k], SF[i + k][1], st == null || !st.has(SF[i + k][0]) ? "" : st.optString(SF[i + k][0]), null, NUM);
                }
            }
            final Dialog[] dg = new Dialog[1];
            btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), btn("Lưu chỉ số", null, FILL, () -> {
                JSONObject o = Api.o("id", id);
                for (int i = 0; i < SF.length; i++) {
                    if (e[i].getText().length() > 0) {
                        try {
                            o.put(SF[i][0], num(e[i], 0));
                        } catch (Exception ignored) {
                        }
                    }
                }
                act("player/stats", o, "Đã lưu chỉ số", x -> a.reload());
            }));
            dg[0] = sheet("Chỉ số nhân vật", b, true);
        }

        void task() {
            final JSONObject tk = p.optJSONObject("task") != null ? p.optJSONObject("task") : new JSONObject();
            get("tasks", r -> {
                final JSONArray ts = (JSONArray) r;
                final LinearLayout b = col();
                String[][] tl = new String[ts.length()][];
                for (int i = 0; i < ts.length(); i++) {
                    JSONObject t = ts.getJSONObject(i);
                    tl[i] = new String[]{t.optString("id"), t.optInt("id") + ". " + t.optString("name")};
                }
                final LinearLayout stepBox = col();
                final TextView[] step = new TextView[1];
                final Pick fill = k -> {
                    stepBox.removeAllViews();
                    JSONArray subs = new JSONArray();
                    for (int i = 0; i < ts.length(); i++) {
                        if (ts.optJSONObject(i).optString("id").equals(k)) {
                            subs = ts.optJSONObject(i).optJSONArray("subs");
                        }
                    }
                    String[][] sl = new String[subs.length()][];
                    for (int i = 0; i < subs.length(); i++) {
                        sl[i] = new String[]{String.valueOf(i), i + ". " + subs.optString(i)};
                    }
                    step[0] = select(stepBox, "Bước", "Bước", sl, k.equals(tk.optString("id")) ? tk.optString("index", "0") : "0", x -> {
                    });
                };
                final TextView tid = select(b, "Nhiệm vụ", "Nhiệm vụ", tl, tk.optString("id", "0"), fill::on);
                b.addView(stepBox);
                fill.on(tk.optString("id", "0"));
                final EditText cnt = field(b, "Đã làm", tk.optString("count", "0"), null, NUM);
                final Dialog[] dg = new Dialog[1];
                btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), btn("Lưu nhiệm vụ", null, FILL, () -> act("player/task",
                        Api.o("id", id, "taskId", Integer.parseInt((String) tid.getTag()), "index", Integer.parseInt((String) step[0].getTag()), "count", num(cnt, 0)), "Đã lưu nhiệm vụ", x -> a.reload())));
                dg[0] = sheet("Nhiệm vụ", b, false);
            });
        }

        /** "50:10; 77:15" -> [[50,10],[77,15]] như web. */
        static JSONArray parseOps(String s) {
            JSONArray out = new JSONArray();
            for (String part : s.split("[;\\n]")) {
                String[] kv = part.trim().split("[:,\\s]+");
                if (kv.length >= 2) {
                    try {
                        out.put(new JSONArray().put(Long.parseLong(kv[0])).put(Long.parseLong(kv[1])));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return out;
        }

        void tele() {
            LinearLayout b = col();
            final EditText mp = field(b, "Mã bản đồ", null, "vd: 5", NUM);
            final Dialog[] dg = new Dialog[1];
            btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), btn("Dịch chuyển", null, FILL, () ->
                    act("player/teleport", Api.o("id", id, "mapId", num(mp, 0)), "Đã dịch chuyển", x -> dg[0].dismiss())));
            dg[0] = sheet("Dịch chuyển " + p.optString("name"), b, false);
        }
    }

    /** Dòng "chọn vật phẩm" trong bảng: hiện vật đã chọn, bấm để chọn lại. */
    static View pickRow(JSONObject it, String hint, Runnable click) {
        View r = li(it != null ? av(it.optInt("icon", -1), "gift", 52) : lead("plus"), it != null ? it.optString("name") : hint,
                it != null ? "#" + it.optInt("id") + " · bấm để đổi" : "Bấm để tìm", chev(), click);
        r.setPadding(0, dp(8), 0, dp(8));
        return r;
    }
}
