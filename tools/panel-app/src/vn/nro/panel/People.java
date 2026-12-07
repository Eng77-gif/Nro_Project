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

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;

import static vn.nro.panel.Ui.*;

/** Nhóm người chơi: tài khoản, bảng xếp hạng, bang hội, đệ tử, tìm người có vật phẩm. */
final class People {
    private People() {
    }

    static String yn(boolean b) {
        return b ? "1" : "0";
    }

    /** Số hạng trong ô tròn; top 3 tô màu. */
    static View rank(int n) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(shape(n <= 3 ? PRIC : S2, 10));
        TextView t = text(String.valueOf(n), 14, n <= 3 ? ONPRIC : SUB, true);
        f.addView(t, new FrameLayout.LayoutParams(H, H, Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        return f;
    }

    static String date(String s) {
        String d = More.gcDate(s);
        return d.length() < 4 || d.compareTo("2010") < 0 ? "Chưa đăng nhập" : d;
    }

    static Dialog form(String title, LinearLayout b, String ok, Runnable save) {
        final Dialog[] dg = new Dialog[1];
        btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), btn(ok, null, FILL, save));
        dg[0] = sheet(title, b, false);
        return dg[0];
    }

    // ---------------------------------------------------------------- ai đang có vật phẩm

    static final class Owners extends Screen {
        final String kind;
        String k2 = "";
        JSONObject item;
        LinearLayout res, pick;

        Owners(String kind) {
            super("more", "Ai đang có vật phẩm?", true);
            this.kind = kind;
        }

        @Override
        String sub() {
            return "bot".equals(kind) ? "Trong tất cả bot" : "Trên người, hành trang, rương, đệ tử";
        }

        @Override
        void build(LinearLayout m) {
            pick = list(S1);
            m.addView(pick);
            if (kind.isEmpty()) {
                chips(m, new String[][]{{"", "Người chơi & bot"}, {"human", "Chỉ người chơi"}, {"bot", "Chỉ bot"}}, k2, k -> {
                    k2 = k;
                    load();
                });
            }
            res = col();
            add(m, res, 12);
            draw();
        }

        void draw() {
            pick.removeAllViews();
            pick.addView(Players.pickRow(item, "Chọn vật phẩm", () -> itemPicker(x -> {
                item = x;
                draw();
                load();
            })));
        }

        void load() {
            if (item == null) {
                return;
            }
            res.removeAllViews();
            res.addView(skeleton(3));
            get("items/owners?" + Api.q("id", item.optString("id"), "kind", kind.isEmpty() ? k2 : kind), res, r -> {
                JSONArray l = (JSONArray) r;
                res.removeAllViews();
                long tot = 0;
                for (int i = 0; i < l.length(); i++) {
                    tot += l.getJSONObject(i).optLong("total");
                }
                sec(res, l.length() + " nhân vật · tổng " + fmt(tot) + " cái" + (l.length() >= 500 ? " (500 đầu)" : ""));
                LinearLayout L = list(S1);
                for (int i = 0; i < l.length(); i++) {
                    final JSONObject x = l.getJSONObject(i);
                    String s = "";
                    String[][] w = {{"body", "người"}, {"bag", "hành trang"}, {"box", "rương"}, {"pet", "đệ"}};
                    for (String[] k : w) {
                        if (x.optLong(k[0]) > 0) {
                            s += (s.isEmpty() ? "" : " · ") + k[1] + " " + fmt(x.optLong(k[0]));
                        }
                    }
                    String tags = (x.optBoolean("bot") ? " · bot" : "") + (x.optBoolean("online") ? " · online" : "");
                    L.addView(li(lead("users"), x.optString("name"), "#" + x.optInt("id") + tags + "\n" + s, rt(fmt(x.optLong("total"))),
                            () -> a.open(new Players.Player(x.optInt("id")))));
                }
                if (l.length() == 0) {
                    L.addView(empty("Không ai có vật phẩm này"));
                }
                res.addView(L);
            });
        }
    }

    // ---------------------------------------------------------------- tài khoản

    static final class Accounts extends Paged {
        Accounts() {
            super("more", "Tài khoản", true, "accounts/page", "tài khoản", "Tài khoản, tên nhân vật hoặc ID", "kind", "human");
        }

        @Override
        void filters(LinearLayout m) {
            chips(m, new String[][]{{"human", "Tài khoản thật"}, {"bot", "Tài khoản bot"}, {"", "Tất cả"}}, v("kind"), k -> set("kind", k));
        }

        @Override
        View item(final JSONObject x) {
            String s = "#" + x.optInt("id") + " · " + (x.optString("players").isEmpty() || x.isNull("players") ? "chưa có nhân vật" : x.optString("players"));
            if (Players.Player.flag(x, "is_bot")) {
                s += " · bot";
            }
            if (Players.Player.flag(x, "ban")) {
                s += " · khoá";
            }
            if (Players.Player.flag(x, "is_admin")) {
                s += " · admin";
            }
            return li(lead("key"), x.optString("username"), s, chev(), () -> a.open(new Account(x)));
        }
    }

    static final class Account extends Screen {
        final JSONObject x;

        Account(JSONObject x) {
            super("more", "Tài khoản", true);
            this.x = x;
        }

        @Override
        String sub() {
            return x.optString("username");
        }

        @Override
        void build(LinearLayout m) {
            final int id = x.optInt("id");
            boolean ban = Players.Player.flag(x, "ban"), admin = Players.Player.flag(x, "is_admin"), bot = Players.Player.flag(x, "is_bot");
            LinearLayout hd = card();
            hd.addView(line(x.optString("username"), 20, ON, true));
            LinearLayout tags = row();
            tags.addView(tag(bot ? "bot" : "người thật", bot ? 0 : 1));
            if (ban) {
                tags.addView(Players.Player.gap(tag("khoá", 2)));
            }
            if (admin) {
                tags.addView(Players.Player.gap(tag("admin", 3)));
            }
            add(hd, tags, 8);
            m.addView(hd);
            ((LinearLayout.LayoutParams) grid(m, 2, stat("Số dư", sh(x.optDouble("vnd")), fmt(x.optDouble("vnd"))),
                    stat("Tổng nạp", sh(x.optDouble("tongnap")), fmt(x.optDouble("tongnap")))).getLayoutParams()).topMargin = dp(10);
            LinearLayout c = card();
            kv(c, "ID", "#" + id);
            kv(c, "Đăng nhập cuối", date(x.optString("last_time_login")));
            kv(c, "IP", x.optString("ip_address", "—"));
            kv(c, "Ngày tạo", date(x.optString("create_time")));
            add(m, c, 12);

            sec(m, "Nhân vật");
            LinearLayout pl = card();
            String ps = x.isNull("players") ? "" : x.optString("players");
            pl.addView(text(ps.isEmpty() ? "Chưa tạo nhân vật." : ps.replace(",", " · ") + "\nSửa đồ, tiền, chỉ số ở trang Người chơi.", 14, ps.isEmpty() ? SUB : ON, false));
            m.addView(pl);

            sec(m, "Sửa tài khoản");
            LinearLayout f = card();
            final EditText pw = field(f, "Mật khẩu mới", null, "Để trống nếu không đổi", TXT);
            LinearLayout[] two = two(f);
            final EditText vnd = field(two[0], "Số dư", x.optString("vnd", "0"), null, NUM);
            final EditText nap = field(two[1], "Tổng nạp", x.optString("tongnap", "0"), null, NUM);
            final CheckBox cb = check(f, "Khoá tài khoản", ban), ca = check(f, "Quyền admin", admin);
            btns(f, btn("Lưu", null, FILL, () -> act("account/update", Api.o("id", id, "password", pw.getText().toString(), "vnd", num(vnd, 0), "tongnap", num(nap, 0),
                    "ban", cb.isChecked() ? 1 : 0, "is_admin", ca.isChecked() ? 1 : 0), null, r -> a.onBackPressed())));
            m.addView(f);

            sec(m, "Xoá tài khoản");
            LinearLayout d = card();
            d.addView(text("Xoá vĩnh viễn tài khoản và mọi nhân vật, không khôi phục được.", 14, SUB, false));
            btns(d, btn("Xoá " + x.optString("username"), "trash", DANGER, () -> ask("Xoá tài khoản?", "Gõ đúng tên tài khoản " + x.optString("username") + " để xác nhận.",
                    x.optString("username"), "Xoá", true, v -> act("account/delete", Api.o("id", id, "confirm", v), null, r -> a.onBackPressed()))));
            m.addView(d);
        }
    }

    // ---------------------------------------------------------------- bảng xếp hạng

    static final class Tops extends Screen {
        static final String[][] K = {{"power", "Sức mạnh", "SM"}, {"naptien", "Tổng nạp", "đ"}, {"hopden", "Hộp đen bí ẩn", "hộp"},
                {"sukien", "Hộp quà thiếu nhi", "điểm"}, {"sukien1", "Nước mía", "điểm"}, {"sukien2", "Kem trái cây", "điểm"}};
        static String kind = "power";
        String q = "";
        JSONArray rows;
        LinearLayout sum, lst;

        Tops() {
            super("more", "Bảng xếp hạng", true);
        }

        @Override
        void build(LinearLayout m) {
            String[][] ch = new String[K.length][];
            for (int i = 0; i < K.length; i++) {
                ch[i] = new String[]{K[i][0], K[i][1]};
            }
            final EditText[] qe = new EditText[1];
            qe[0] = search(m, "Tìm tên hoặc ID trong bảng", null);
            onText(qe[0], () -> {
                q = qe[0].getText().toString().trim().toLowerCase();
                draw();
            });
            chips(m, ch, kind, k -> {
                kind = k;
                load();
            });
            sum = col();
            add(m, sum, 12);
            lst = list(S1);
            add(m, lst, 12);
            load();
        }

        String unit() {
            for (String[] k : K) {
                if (k[0].equals(kind)) {
                    return k[2];
                }
            }
            return "";
        }

        void load() {
            lst.removeAllViews();
            lst.addView(skeleton(4));
            sum.removeAllViews();
            get("tops?kind=" + kind, lst, r -> {
                JSONArray all = (JSONArray) r;
                rows = new JSONArray();
                for (int i = 0; i < all.length(); i++) {
                    if (all.getJSONObject(i).optDouble("point") > 0) {
                        rows.put(all.getJSONObject(i));
                    }
                }
                sum.removeAllViews();
                if (rows.length() > 0) {
                    double top = rows.getJSONObject(0).optDouble("point"), s = 0, t10 = 0;
                    for (int i = 0; i < rows.length(); i++) {
                        double p = rows.getJSONObject(i).optDouble("point");
                        s += p;
                        if (i < 10) {
                            t10 += p;
                        }
                    }
                    String u = " " + unit();
                    grid(sum, 2, stat("Trong top", rows.length() + " / 100", null), stat("Dẫn đầu", sh(top) + u, rows.getJSONObject(0).optString("name")),
                            stat("TB top 10", sh(t10 / Math.min(10, rows.length())) + u, null), stat("Tổng cả bảng", sh(s) + u, null));
                }
                draw();
            });
        }

        void draw() {
            if (rows == null) {
                return;
            }
            lst.removeAllViews();
            String u = " " + unit();
            boolean acc = "naptien".equals(kind);
            for (int i = 0; i < rows.length(); i++) {
                final JSONObject p = rows.optJSONObject(i);
                if (!q.isEmpty() && !p.optString("id").equals(q) && !p.optString("name").toLowerCase().contains(q)) {
                    continue;
                }
                String s = "#" + p.optInt("id") + (i == 0 ? " · dẫn đầu" : " · kém hạng trên " + sh(rows.optJSONObject(i - 1).optDouble("point") - p.optDouble("point")) + u);
                lst.addView(li(rank(i + 1), p.optString("name"), s, rt(sh(p.optDouble("point")) + u), acc ? null : () -> a.open(new Players.Player(p.optInt("id")))));
            }
            if (lst.getChildCount() == 0) {
                lst.addView(empty(rows.length() == 0 ? "Chưa có ai trong bảng này" : "Không tìm thấy"));
            }
        }
    }

    // ---------------------------------------------------------------- bang hội

    static final class Clans extends Screen {
        static String sort = "p", q = "";
        JSONObject data;
        LinearLayout st, lst;

        Clans() {
            super("more", "Bang hội", true);
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("tool", "Cài đặt bang hội", () -> a.open(new ClanCfg())));
        }

        @Override
        void build(LinearLayout m) {
            final EditText[] qe = new EditText[1];
            qe[0] = search(m, "Tên bang, bang chủ hoặc ID", () -> {
                q = qe[0].getText().toString().trim();
                load();
            });
            qe[0].setText(q);
            chips(m, new String[][]{{"p", "Sức mạnh"}, {"m", "Đông thành viên"}, {"o", "Nhiều online"}, {"n", "Mới lập"}}, sort, k -> {
                sort = k;
                draw();
            });
            st = col();
            add(m, st, 12);
            lst = list(S1);
            add(m, lst, 12);
            load();
        }

        void load() {
            lst.removeAllViews();
            lst.addView(skeleton(4));
            get("clans/live?" + Api.q("q", q), lst, r -> {
                data = (JSONObject) r;
                JSONArray l = data.optJSONArray("clans");
                double pw = 0;
                for (int i = 0; l != null && i < l.length(); i++) {
                    pw += l.getJSONObject(i).optDouble("power");
                }
                st.removeAllViews();
                grid(st, 2, stat("Số bang", fmt(data.optDouble("total")), null), stat("Thành viên", fmt(data.optDouble("members")), null),
                        stat("Đang online", fmt(data.optDouble("online")), null), stat("Tổng sức mạnh", sh(pw), null));
                draw();
            });
        }

        void draw() {
            if (data == null) {
                return;
            }
            JSONArray l = data.optJSONArray("clans");
            ArrayList<JSONObject> v = new ArrayList<JSONObject>();
            for (int i = 0; l != null && i < l.length(); i++) {
                v.add(l.optJSONObject(i));
            }
            final String k = sort.equals("m") ? "members" : sort.equals("o") ? "online" : sort.equals("n") ? "created" : "power";
            java.util.Collections.sort(v, (x, y) -> Double.compare(y.optDouble(k), x.optDouble(k)));
            lst.removeAllViews();
            for (final JSONObject c : v) {
                lst.addView(li(c.optInt("flag", -1) >= 0 ? av(c.optInt("flag"), "flag", 40) : lead("flag"), c.optString("name"),
                        "#" + c.optInt("rank") + " · " + c.optInt("members") + "/" + c.optInt("maxMember") + " người · " + c.optInt("online") + " online",
                        rt(sh(c.optDouble("power")) + " SM"), () -> a.open(new Clan(c.optInt("id")))));
            }
            if (v.isEmpty()) {
                lst.addView(empty("Chưa có bang hội"));
            }
        }
    }

    static final class Clan extends Screen {
        static final String[] ROLES = {"Bang chủ", "Phó bang", "Thành viên"};
        final int id;
        JSONObject d;

        Clan(int id) {
            super("more", "Bang hội", true);
            this.id = id;
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(3));
            get("clan/detail?id=" + id, m, r -> {
                d = (JSONObject) r;
                m.removeAllViews();
                draw(m);
            });
        }

        void draw(LinearLayout m) {
            JSONArray ms = d.optJSONArray("members");
            int n = ms == null ? 0 : ms.length();
            LinearLayout hd = card();
            hd.setOrientation(LinearLayout.HORIZONTAL);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.addView(d.optInt("flag", -1) >= 0 ? av(d.optInt("flag"), "flag", 56) : lead("flag"));
            LinearLayout t = col();
            t.addView(line(d.optString("name"), 20, ON, true));
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(d.optLong("created"));
            t.addView(line("ID " + id + " · lập " + String.format(VI, "%02d/%02d/%d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR)), 13, SUB, false));
            t.addView(line(d.optString("slogan").isEmpty() ? "Chưa có khẩu hiệu" : d.optString("slogan"), 13, SUB, false));
            LinearLayout.LayoutParams tl = lp(0, H, 1);
            tl.leftMargin = dp(14);
            hd.addView(t, tl);
            m.addView(hd);
            ((LinearLayout.LayoutParams) grid(m, 2, stat("Thành viên", n + " / " + d.optInt("maxMember"), null), stat("Sức mạnh", sh(d.optDouble("power")), null)).getLayoutParams()).topMargin = dp(10);
            LinearLayout c = card();
            kv(c, "Cấp bang", d.optString("level"));
            kv(c, "Kho báu đã qua", d.optString("bdkb"));
            kv(c, "Rắn độc đã qua", d.optString("cdrd"));
            kv(c, "Khí gas đã qua", d.optString("khigas"));
            kv(c, "Doanh trại hôm nay", d.optBoolean("doanhTraiToday") ? "Đã đi" : "Chưa");
            JSONArray ns = d.optJSONArray("nrsd");
            String stars = "";
            for (int i = 0; ns != null && i < ns.length(); i++) {
                stars += (stars.isEmpty() ? "" : ", ") + ns.optJSONObject(i).optInt("star") + " sao × " + ns.optJSONObject(i).optInt("n");
            }
            kv(c, "NR Sao Đen (30 ngày)", stars.isEmpty() ? "Chưa giành" : stars);
            add(m, c, 12);
            btns(m, btn("Sửa bang", null, TONAL, this::edit), btn("Giải tán", "trash", DANGER, () -> ask("Giải tán bang?",
                    "Mọi thành viên rời bang, không khôi phục được. Gõ đúng tên bang để xác nhận.", d.optString("name"), "Giải tán", true,
                    v -> act("clan/dissolve", Api.o("id", id, "confirm", v), null, r -> a.onBackPressed()))));

            sec(m, "Thành viên (" + n + ")");
            LinearLayout L = list(S1);
            for (int i = 0; i < n; i++) {
                final JSONObject x = ms.optJSONObject(i);
                String s = "#" + x.optInt("id") + " · " + sh(x.optDouble("power")) + " SM · " + fmt(x.optDouble("clanPoint")) + " điểm · " + x.optInt("days") + " ngày"
                        + (x.optBoolean("online") ? " · online" : "") + (x.optBoolean("bot") ? " · bot" : "");
                int role = x.optInt("role");
                L.addView(li(av(x.optInt("avatar", -1), "users", 40), x.optString("name"), s, tag(ROLES[Math.max(0, Math.min(2, role))], role == 0 ? 3 : role == 1 ? 1 : 0), () -> member(x)));
            }
            m.addView(L);
        }

        void member(final JSONObject x) {
            LinearLayout b = col();
            b.addView(text("Cho " + fmt(x.optDouble("donate")) + " · nhận " + fmt(x.optDouble("receiveDonate")) + " · " + fmt(x.optDouble("clanPoint")) + " điểm bang", 14, SUB, false));
            String[][] ro = {{"0", ROLES[0]}, {"1", ROLES[1]}, {"2", ROLES[2]}};
            select(b, "Chức vụ", "Chức vụ", ro, x.optString("role"), k -> {
                Runnable go = () -> act("clan/role", Api.o("id", id, "member", x.optInt("id"), "role", Integer.parseInt(k)), null, r -> {
                    closeAll();
                    a.reload();
                });
                if ("0".equals(k)) {
                    confirm("Chuyển bang chủ?", "Bang chủ cũ thành phó bang.", "Chuyển", false, go);
                } else {
                    go.run();
                }
            });
            final Dialog[] dg = new Dialog[1];
            View prof = btn("Hồ sơ", null, TONAL, () -> {
                dg[0].dismiss();
                a.open(new Players.Player(x.optInt("id")));
            });
            if (x.optInt("role") == 0) {
                btns(b, prof);
            } else {
                btns(b, prof, btn("Đuổi", null, DANGER, () -> confirm("Đuổi khỏi bang?", "Đưa " + x.optString("name") + " ra khỏi bang.", "Đuổi", true,
                        () -> act("clan/kick", Api.o("id", id, "member", x.optInt("id")), null, r -> a.reload()))));
            }
            dg[0] = sheet(x.optString("name"), b, false);
        }

        void edit() {
            LinearLayout b = col();
            final EditText nm = field(b, "Tên bang", d.optString("name"), null, TXT), sl = field(b, "Khẩu hiệu", d.optString("slogan"), null, TXT);
            LinearLayout[] c = two(b);
            final EditText lv = field(c[0], "Cấp", d.optString("level"), null, NUM), mx = field(c[1], "Tối đa thành viên", d.optString("maxMember"), null, NUM);
            form("Sửa bang", b, "Lưu", () -> act("clan/edit", Api.o("id", id, "name", nm.getText().toString(), "slogan", sl.getText().toString(),
                    "level", num(lv, 1), "maxMember", num(mx, 10)), "Đã lưu", r -> {
                closeAll();
                a.reload();
            }));
        }
    }

    /** Cài đặt bang hội: boss bang, ngày mở, thưởng, điểm danh, rương, nâng cấp. */
    static final class ClanCfg extends Screen {
        static final String[] DAYS = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"};
        static final String[][] BF = {{"name", "Tên"}, {"hp", "Máu"}, {"dame", "Sát thương"}, {"gem", "Giá (ngọc)"}, {"head", "Đầu"}, {"body", "Thân"}, {"leg", "Chân"},
                {"ct", "Cải trang rơi (ID)"}, {"ctRate", "Tỉ lệ cải trang %"}, {"items", "Đồ đặc biệt rơi (ID, phẩy)"}};
        JSONObject c;
        final ArrayList<Object[]> cf = new ArrayList<Object[]>(); // {khoá, EditText}
        final ArrayList<EditText[]> boss = new ArrayList<EditText[]>();
        final ArrayList<EditText> up = new ArrayList<EditText>();
        final CheckBox[] days = new CheckBox[7];

        ClanCfg() {
            super("more", "Cài đặt bang hội", true);
        }

        @Override
        String sub() {
            return "Lưu là áp dụng ngay";
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(3));
            get("clan/config", m, r -> {
                c = (JSONObject) r;
                m.removeAllViews();
                draw(m);
            });
        }

        EditText f(LinearLayout p, String k, String label) {
            EditText e = field(p, label, c.optString(k), null, NUM);
            cf.add(new Object[]{k, e});
            return e;
        }

        void pair(LinearLayout p, String k1, String l1, String k2, String l2) {
            LinearLayout[] t = two(p);
            f(t[0], k1, l1);
            if (k2 != null) {
                f(t[1], k2, l2);
            }
        }

        void draw(final LinearLayout m) {
            cf.clear();
            boss.clear();
            up.clear();
            sec(m, "Boss bang — Giu-ma Đầu Bò");
            LinearLayout b1 = card();
            b1.addView(text("Bang chủ gọi boss, mỗi lần trong ngày là một boss khác (gọi quá số boss thì dùng boss cuối). Hết giờ chưa hạ thì boss bỏ đi.", 13, SUB, false));
            pair(b1, "bossMinutes", "Thời gian (phút)", "bossPerDay", "Số lần gọi / ngày");
            pair(b1, "bossMinMembers", "Thành viên tối thiểu ở khu", "bossClanExp", "Điểm bang khi hạ boss");
            pair(b1, "bossCtDays", "Hạn cải trang (ngày, 0 = vĩnh viễn)", null, null);
            m.addView(b1);

            sec(m, "Boss từng lần (giá 0 = miễn phí)");
            final LinearLayout bl = col();
            m.addView(bl);
            final JSONArray bs = c.optJSONArray("bosses") != null ? c.optJSONArray("bosses") : new JSONArray();
            for (int i = 0; i < bs.length(); i++) {
                bossCard(bl, bs.optJSONObject(i));
            }
            btns(m, btn("Thêm lần", "plus", TONAL, () -> {
                if (boss.size() >= 10) {
                    toast("Tối đa 10 lần");
                    return;
                }
                JSONObject last = new JSONObject();
                if (!boss.isEmpty()) {
                    EditText[] e = boss.get(boss.size() - 1);
                    for (int k = 0; k < BF.length; k++) {
                        try {
                            last.put(BF[k][0], e[k].getText().toString());
                        } catch (Exception ignored) {
                        }
                    }
                }
                bossCard(bl, last);
            }));

            sec(m, "Ngày mở cửa");
            LinearLayout dc = card();
            JSONArray bd = c.optJSONArray("bossDays");
            HashSet<Integer> on = new HashSet<Integer>();
            for (int i = 0; bd != null && i < bd.length(); i++) {
                on.add(bd.optInt(i));
            }
            for (int i = 0; i < 7; i++) {
                days[i] = check(dc, DAYS[i], on.contains(i + 1));
            }
            m.addView(dc);

            sec(m, "Thưởng capsule bang (theo hạng sát thương)");
            LinearLayout rw = card();
            pair(rw, "bossTop5", "Top 1 - 5", "bossTop10", "Top 6 - 10");
            pair(rw, "bossRest", "Top 11 trở lên", "bossLast", "Người đánh cuối thêm");
            m.addView(rw);

            sec(m, "Điểm danh & rương bang (Panchy)");
            LinearLayout bx = card();
            pair(bx, "checkin", "Capsule mỗi lần điểm danh", "boxStart", "Số ô rương lúc đầu");
            pair(bx, "boxGem", "Mở thêm 1 ô: ngọc", "boxCapsule", "Mở thêm 1 ô: capsule");
            m.addView(bx);

            sec(m, "Nâng cấp bang (Dr. Brief)");
            LinearLayout ug = card();
            JSONArray u = c.optJSONArray("upgrade");
            for (int i = 0; u != null && i < u.length(); i += 2) {
                LinearLayout[] t = two(ug);
                for (int k = 0; k < 2 && i + k < u.length(); k++) {
                    up.add(field(t[k], "Cấp " + (i + k + 1) + " lên " + (i + k + 2), u.optString(i + k), null, NUM));
                }
            }
            m.addView(ug);
            btns(m, btn("Lưu cài đặt", "save", FILL, this::save));
        }

        void bossCard(final LinearLayout bl, JSONObject x) {
            final LinearLayout cd = card();
            final EditText[] e = new EditText[BF.length];
            final TextView ttl = line("", 15, ON, true);
            LinearLayout h = row();
            h.setGravity(Gravity.CENTER_VERTICAL);
            h.addView(ttl, lp(0, H, 1));
            h.addView(a.iconBtn("x", "Bỏ lần này", () -> {
                if (boss.size() <= 1) {
                    toast("Cần ít nhất một lần");
                    return;
                }
                boss.remove(e);
                bl.removeView(cd);
                renum(bl);
            }));
            cd.addView(h);
            for (int k = 0; k < BF.length; k += 2) {
                LinearLayout[] t = two(cd);
                for (int j = 0; j < 2 && k + j < BF.length; j++) {
                    String key = BF[k + j][0];
                    String val;
                    if ("items".equals(key)) {
                        JSONArray it = x.optJSONArray("items");
                        val = "";
                        for (int i = 0; it != null && i < it.length(); i++) {
                            val += (i > 0 ? ", " : "") + it.optString(i);
                        }
                        if (it == null) {
                            val = x.optString("items");
                        }
                    } else {
                        val = x.optString(key);
                    }
                    e[k + j] = field(t[j], BF[k + j][1], val, null, "name".equals(key) || "items".equals(key) ? TXT : NUM);
                }
            }
            boss.add(e);
            add(bl, cd, bl.getChildCount() == 0 ? 0 : 10);
            renum(bl);
        }

        void renum(LinearLayout bl) {
            for (int i = 0; i < bl.getChildCount(); i++) {
                ((TextView) ((LinearLayout) ((LinearLayout) bl.getChildAt(i)).getChildAt(0)).getChildAt(0)).setText("Lần " + (i + 1));
            }
        }

        void save() {
            try {
                JSONObject b = new JSONObject();
                for (Object[] o : cf) {
                    b.put((String) o[0], ((EditText) o[1]).getText().toString());
                }
                JSONArray u = new JSONArray();
                for (EditText e : up) {
                    u.put(e.getText().toString());
                }
                b.put("upgrade", u);
                JSONArray d = new JSONArray();
                for (int i = 0; i < 7; i++) {
                    if (days[i].isChecked()) {
                        d.put(i + 1);
                    }
                }
                b.put("bossDays", d);
                JSONArray bs = new JSONArray();
                for (EditText[] e : boss) {
                    JSONObject o = new JSONObject();
                    for (int k = 0; k < BF.length; k++) {
                        String v = e[k].getText().toString();
                        if ("items".equals(BF[k][0])) {
                            JSONArray it = new JSONArray();
                            for (String s : v.split("[ ,]+")) {
                                if (!s.isEmpty()) {
                                    it.put(s);
                                }
                            }
                            o.put("items", it);
                        } else {
                            o.put(BF[k][0], v);
                        }
                    }
                    bs.put(o);
                }
                b.put("bosses", bs);
                act("clan/config/save", b, "Đã lưu cài đặt bang hội", null);
            } catch (Exception ex) {
                toast(ex.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------- đệ tử

    static final class Pets extends Paged {
        Pets() {
            super("more", "Đệ tử", true, "pets/page", "đệ tử", "Tên hoặc ID sư phụ", "type", "");
        }

        @Override
        void filters(LinearLayout m) {
            chips(m, new String[][]{{"", "Mọi loại"}, {"vip", "Đệ tử 2"}, {"0", "Thường"}, {"1", "Mabư"}, {"2", "Uub"}, {"3", "Kid Beer"}, {"4", "Kid Jiren"}}, v("type"), k -> set("type", k));
        }

        @Override
        View item(final JSONObject x) {
            return li(av(x.optInt("pet_avatar", -1), "paw", 40), x.optString("pet_name", "—"),
                    x.optString("type_name") + " · " + x.optString("player_name") + (x.optBoolean("online") ? " · online" : ""), rt(sh(x.optDouble("power")) + " SM"),
                    () -> a.open(new Pet(x)));
        }
    }

    static final class Pet extends Screen {
        static final String[] SLOT = {"Ô 1 · đấm (Dragon / Demon / Galick)", "Ô 2 · chưởng (Kamejoko / Masenko / Antomic)", "Ô 3 · Thái dương hạ san / Tái tạo / Kaioken",
                "Ô 4 · Biến khỉ / Khiên / Đẻ trứng", "Ô 5 · Super Kame / Liên hoàn chưởng / Ma phong ba"};
        static final Object[][] SF = {{"power", "Sức mạnh", 1}, {"tiemNang", "Tiềm năng", 2}, {"hpg", "HP gốc", 5}, {"mpg", "KI gốc", 6}, {"dameg", "Sức đánh gốc", 7},
                {"defg", "Giáp gốc", 8}, {"critg", "Chí mạng gốc (%)", 9}, {"limitPower", "Giới hạn sức mạnh", 0}, {"stamina", "Thể lực", 3}, {"maxStamina", "Thể lực tối đa", 4}};
        static JSONArray SK; // danh sách kỹ năng (boss/edit/skills), giữ trong phiên
        final JSONObject x;
        final int id;
        final long[][] skills = new long[5][2];
        LinearLayout skBox;

        Pet(JSONObject x) {
            super("more", "Đệ tử", true);
            this.x = x;
            id = x.optInt("player_id");
        }

        @Override
        String sub() {
            return x.optString("pet_name");
        }

        @Override
        void build(final LinearLayout m) {
            LinearLayout hd = card();
            hd.setOrientation(LinearLayout.HORIZONTAL);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.addView(av(x.optInt("pet_avatar", -1), "paw", 56));
            LinearLayout t = col();
            t.addView(line(x.optString("pet_name", "—"), 20, ON, true));
            t.addView(line(x.optString("type_name") + " · " + x.optString("planet"), 13, SUB, false));
            LinearLayout.LayoutParams tl = lp(0, H, 1);
            tl.leftMargin = dp(14);
            hd.addView(t, tl);
            m.addView(hd);
            LinearLayout mc = list(S1);
            mc.addView(li(lead("users"), "Sư phụ: " + x.optString("player_name"), x.optBoolean("online") ? "online" : "offline", chev(), () -> a.open(new Players.Player(id))));
            add(m, mc, 10);
            if (x.optBoolean("online") && x.optDouble("hpMax") > 0) {
                add(m, text("Đang có (cộng đồ): HP " + fmt(x.optDouble("hpMax")) + " · KI " + fmt(x.optDouble("mpMax")) + " · Sức đánh " + fmt(x.optDouble("dame")), 13, SUB, false), 8);
            }
            JSONArray it = x.optJSONArray("items");
            sec(m, "Đồ đang mặc (" + (it == null ? 0 : it.length()) + ")");
            LinearLayout ic = card();
            if (it == null || it.length() == 0) {
                ic.addView(empty("Không mặc đồ"));
            } else {
                View[] cells = new View[it.length()];
                for (int i = 0; i < it.length(); i++) {
                    final JSONObject o = it.optJSONObject(i);
                    FrameLayout f = new FrameLayout(a);
                    f.setBackground(press(shape(S2, 10)));
                    f.setMinimumHeight(dp(58));
                    ImageView iv = new ImageView(a);
                    Api.icon(iv, o.optInt("icon", -1));
                    f.addView(iv, new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
                    f.setOnClickListener(v -> {
                        LinearLayout b = col();
                        b.addView(text(o.optString("info"), 14, ON, false));
                        sheet(o.optString("name"), b, false);
                    });
                    cells[i] = f;
                }
                grid(ic, 5, cells);
            }
            m.addView(ic);
            final LinearLayout rest = col();
            m.addView(rest);
            rest.addView(skeleton(3));
            get("pet/get?id=" + id, rest, r -> {
                final JSONObject d = (JSONObject) r;
                Api.Ok go = s -> {
                    SK = (JSONArray) s;
                    rest.removeAllViews();
                    draw(rest, d);
                };
                if (SK != null) {
                    go.run(SK);
                } else {
                    get("boss/edit/skills", rest, go);
                }
            });
        }

        void draw(LinearLayout m, JSONObject d) {
            sec(m, "Chỉ số gốc");
            LinearLayout c = card();
            JSONArray st = d.optJSONArray("stats");
            final EditText[] e = new EditText[SF.length];
            for (int i = 0; i < SF.length; i += 2) {
                LinearLayout[] t = two(c);
                for (int k = 0; k < 2; k++) {
                    e[i + k] = field(t[k], (String) SF[i + k][1], st == null ? "" : st.optString((Integer) SF[i + k][2]), null, NUM);
                }
            }
            c.addView(text(d.optBoolean("online") ? "Sư phụ đang online: lưu là áp dụng ngay." : "Sư phụ offline: lưu vào dữ liệu, áp dụng khi đăng nhập.", 12.5f, SUB, false));
            btns(c, btn("Lưu chỉ số", null, FILL, () -> {
                JSONObject s = new JSONObject();
                for (int i = 0; i < SF.length; i++) {
                    try {
                        s.put((String) SF[i][0], e[i].getText().toString());
                    } catch (Exception ignored) {
                    }
                }
                act("pet/save", Api.o("id", id, "stats", s), null, null);
            }));
            m.addView(c);

            sec(m, "Kỹ năng");
            JSONArray sk = d.optJSONArray("skills");
            for (int i = 0; i < 5; i++) {
                JSONArray r = sk == null ? null : sk.optJSONArray(i);
                skills[i][0] = r == null ? -1 : r.optLong(0, -1);
                skills[i][1] = r == null ? 0 : r.optLong(1);
            }
            add(m, text("Ô gốc gắn được chiêu bất kỳ (đệ thường 4 ô, đệ VIP 5 ô). Chiêu khác loại đệ tự dùng khi đã hồi. Cấp do admin chỉnh ở đây.", 12.5f, SUB, false), 0);
            skBox = list(S1);
            add(m, skBox, 10);
            drawSkills();
            btns(m, btn("Lưu kỹ năng", null, FILL, () -> {
                JSONArray out = new JSONArray();
                for (long[] s : skills) {
                    out.put(new JSONArray().put(s[0]).put(s[1]));
                }
                act("pet/save", Api.o("id", id, "skills", out), null, null);
            }));
        }

        JSONObject skill(long tid) {
            for (int i = 0; SK != null && i < SK.length(); i++) {
                if (SK.optJSONObject(i).optLong("id") == tid) {
                    return SK.optJSONObject(i);
                }
            }
            return null;
        }

        int maxLv(long tid) {
            JSONObject k = skill(tid);
            JSONArray cds = k == null ? null : k.optJSONArray("cds");
            return Math.max(1, cds == null || cds.length() == 0 ? 7 : cds.length());
        }

        void drawSkills() {
            skBox.removeAllViews();
            for (int i = 0; i < 5; i++) {
                final int s = i;
                JSONObject k = skill(skills[i][0]);
                String name = skills[i][0] < 0 ? "(trống)" : (k == null ? "Kỹ năng" : k.optString("name")) + " (" + skills[i][0] + ") · cấp " + skills[i][1];
                skBox.addView(li(skills[i][0] < 0 ? lead("plus") : av(k == null ? -1 : k.optInt("icon_id", -1), "star", 40), name, SLOT[i], chev(), () -> edit(s)));
            }
        }

        void edit(final int s) {
            LinearLayout b = col();
            ArrayList<String[]> o = new ArrayList<String[]>();
            o.add(new String[]{"-1", "(trống)"});
            HashSet<String> seen = new HashSet<String>();
            for (int i = 0; SK != null && i < SK.length(); i++) {
                JSONObject k = SK.optJSONObject(i);
                if (seen.add(k.optString("id"))) {
                    o.add(new String[]{k.optString("id"), k.optString("name") + " (" + k.optString("id") + ")"});
                }
            }
            final long[] cur = {skills[s][0], Math.max(1, skills[s][1])};
            final EditText[] lv = new EditText[1];
            select(b, "Kỹ năng", "Chọn kỹ năng", o.toArray(new String[0][]), String.valueOf(cur[0]), k -> cur[0] = Long.parseLong(k));
            lv[0] = field(b, "Cấp", String.valueOf(cur[1]), null, NUM);
            form(SLOT[s], b, "Xong", () -> {
                closeAll();
                skills[s][0] = cur[0];
                skills[s][1] = cur[0] < 0 ? 0 : Math.max(1, Math.min(maxLv(cur[0]), num(lv[0], 1)));
                drawSkills();
            });
        }
    }
}
