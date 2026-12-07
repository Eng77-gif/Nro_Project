package vn.nro.panel;

import android.app.Dialog;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.nro.panel.Ui.*;

/** Nhóm hệ thống & dữ liệu: nhật ký thao tác, cấu hình, kiểm tra dữ liệu, lệnh admin, GitHub, database, SQL, diễn đàn web, nạp tiền. */
final class Sys {
    private Sys() {
    }

    static String pretty(String s) {
        try {
            return s.trim().startsWith("[") ? new JSONArray(s).toString(2) : new JSONObject(s).toString(2);
        } catch (Exception e) {
            return s;
        }
    }

    static TextView code(LinearLayout p, String s) {
        TextView t = mono(s, 12, ON);
        t.setTextIsSelectable(true);
        t.setBackground(shape(S2, 12));
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        return add(p, t, 10);
    }

    static String[][] opts(String all, java.util.Collection<String> keys) {
        String[][] o = new String[keys.size() + 1][];
        o[0] = new String[]{"", all};
        int i = 1;
        for (String k : keys) {
            o[i++] = new String[]{k, k};
        }
        return o;
    }

    static String today() {
        Calendar c = Calendar.getInstance();
        return String.format(VI, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /** Danh sách đã tải hết, lọc trên máy: ô tìm + bộ lọc của lớp con, tối đa 300 dòng. */
    abstract static class Local extends Screen {
        final ArrayList<JSONObject> items = new ArrayList<JSONObject>();
        String q = "";
        LinearLayout head, lst;
        TextView cnt;

        Local(String title) {
            super("more", title, true);
        }

        abstract String path();

        /** Đổi dữ liệu máy chủ thành danh sách dòng. */
        abstract void fill(Object r) throws Exception;

        abstract boolean match(JSONObject x);

        abstract View item(JSONObject x);

        String hint() {
            return "Tìm";
        }

        /** Ô số liệu + bộ lọc (sau khi có dữ liệu). */
        void top(LinearLayout m) {
        }

        @Override
        void build(final LinearLayout m) {
            final EditText e = search(m, hint(), null);
            onText(e, () -> {
                q = e.getText().toString().trim().toLowerCase();
                draw();
            });
            head = col();
            m.addView(head);
            cnt = sec(m, "");
            lst = list(S1);
            m.addView(lst);
            lst.addView(skeleton(4));
            get(path(), lst, r -> {
                items.clear();
                fill(r);
                head.removeAllViews();
                top(head);
                draw();
            });
        }

        boolean has(String... s) {
            if (q.isEmpty()) {
                return true;
            }
            for (String x : s) {
                if (x != null && x.toLowerCase().contains(q)) {
                    return true;
                }
            }
            return false;
        }

        void draw() {
            lst.removeAllViews();
            int n = 0;
            for (JSONObject x : items) {
                if (match(x)) {
                    if (n < 300) {
                        lst.addView(item(x));
                    }
                    n++;
                }
            }
            cnt.setText(fmt(n) + " / " + fmt(items.size()) + " dòng" + (n > 300 ? " · hiện 300 đầu" : ""));
            if (n == 0) {
                lst.addView(empty("Không có dòng phù hợp"));
            }
        }
    }

    // ---------------------------------------------------------------- nhật ký thao tác

    static final class Audit extends Local {
        static final Pattern P = Pattern.compile("^(\\S+ \\S+) (\\S+) ([^{\\[]*?)\\s*([{\\[].*)?$");
        String act = "";

        Audit() {
            super("Nhật ký thao tác");
        }

        @Override
        String sub() {
            return "300 dòng mới nhất";
        }

        @Override
        String path() {
            return "audit";
        }

        @Override
        String hint() {
            return "Nội dung, IP, ID người chơi…";
        }

        @Override
        void fill(Object r) throws Exception {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                String s = l.optString(i);
                Matcher m = P.matcher(s);
                items.add(m.find() ? Api.o("t", m.group(1), "ip", m.group(2), "a", m.group(3), "d", m.group(4) == null ? "" : m.group(4)) : Api.o("t", "", "ip", "", "a", "", "d", s));
            }
        }

        @Override
        void top(LinearLayout m) {
            TreeSet<String> acts = new TreeSet<String>();
            java.util.HashSet<String> ips = new java.util.HashSet<String>();
            int td = 0;
            String t = today();
            for (JSONObject x : items) {
                if (!x.optString("a").isEmpty()) {
                    acts.add(x.optString("a"));
                }
                if (!x.optString("ip").isEmpty()) {
                    ips.add(x.optString("ip"));
                }
                if (x.optString("t").startsWith(t)) {
                    td++;
                }
            }
            grid(m, 2, stat("Gần đây", fmt(items.size()), null), stat("Hôm nay", fmt(td), null), stat("Loại thao tác", fmt(acts.size()), null), stat("Địa chỉ IP", fmt(ips.size()), null));
            ((LinearLayout.LayoutParams) m.getChildAt(0).getLayoutParams()).topMargin = dp(12);
            select(m, null, "Loại thao tác", opts("Mọi thao tác", acts), act, k -> {
                act = k;
                draw();
            });
            ((LinearLayout.LayoutParams) m.getChildAt(1).getLayoutParams()).topMargin = dp(10);
        }

        @Override
        boolean match(JSONObject x) {
            return (act.isEmpty() || act.equals(x.optString("a"))) && has(x.optString("t"), x.optString("ip"), x.optString("a"), x.optString("d"));
        }

        @Override
        View item(final JSONObject x) {
            String a = x.optString("a");
            int k = a.matches(".*(delete|dissolve|kick|ban|maintenance).*") ? 2 : a.matches(".*(give|save|edit|set|add|assign|role).*") ? 1 : 0;
            return li(null, a.isEmpty() ? "—" : a, x.optString("t") + " · " + x.optString("ip"), dot(k == 2 ? BAD : k == 1 ? OK : SUB, false), () -> {
                LinearLayout b = col();
                LinearLayout c = card();
                kv(c, "Lúc", x.optString("t", "—"));
                kv(c, "IP", x.optString("ip", "—"));
                b.addView(c);
                String d = x.optString("d");
                if (d.isEmpty() || "{}".equals(d)) {
                    add(b, text("Không có dữ liệu gửi lên.", 14, SUB, false), 10);
                } else {
                    code(b, pretty(d));
                }
                sheet(a, b, true);
            });
        }
    }

    // ---------------------------------------------------------------- lệnh admin

    static final class Admin extends Local {
        static final String[][] L = {{"a", "Menu admin: ngọc rồng, đệ tử, bảo trì, tìm người chơi, boss, công cụ admin"},
                {"a → Công cụ admin", "Thông báo toàn server, tặng vàng / ngọc / hồng ngọc, hồi đầy HP KI, dịch chuyển map, danh sách online, chỉnh EXP server, nạp lại dữ liệu, khóa / mở khóa tài khoản (cả khi offline)"},
                {"item", "Tặng vật phẩm cho người chơi (tên, id, option, param, số lượng)"}, {"getitem", "Lấy vật phẩm cho bản thân"}, {"m [mã map]", "Dịch chuyển tới map"},
                {"goiboss [BossID]", "Gọi boss"}, {"den boss [tên]", "Tới chỗ boss"}, {"giet boss", "Hạ mọi boss trong khu"}, {"hs", "Hồi chiêu"}, {"sukien ...", "Lệnh sự kiện mùa"},
                {"chottopql / chottophdba", "Chốt top đua sự kiện"}, {"toado", "Xem tọa độ"}, {"brl", "Danh sách Broly"}};

        Admin() {
            super("Lệnh admin trong game");
        }

        @Override
        String sub() {
            return "Gõ ở khung chat bằng tài khoản admin";
        }

        @Override
        String path() {
            return "me";
        }

        @Override
        void fill(Object r) throws Exception {
            for (String[] x : L) {
                items.add(Api.o("c", x[0], "d", x[1]));
            }
        }

        @Override
        void top(LinearLayout m) {
            add(m, text("Lệnh chỉ chạy với tài khoản có is_admin = 1 (cấp ở trang Tài khoản hoặc hồ sơ người chơi). Phần trong ngoặc vuông là chỗ điền giá trị, ví dụ m 5 để tới map 5.", 13, SUB, false), 10);
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optString("c"), x.optString("d"));
        }

        @Override
        View item(JSONObject x) {
            View v = li(lead("term"), x.optString("c"), x.optString("d"), null, null);
            ((TextView) ((LinearLayout) ((LinearLayout) v).getChildAt(1)).getChildAt(0)).setTypeface(android.graphics.Typeface.MONOSPACE);
            ((TextView) ((LinearLayout) ((LinearLayout) v).getChildAt(1)).getChildAt(1)).setSingleLine(false);
            return v;
        }
    }

    // ---------------------------------------------------------------- kiểm tra dữ liệu

    static final class Health extends Local {
        String lv = "", kind = "";

        Health() {
            super("Kiểm tra dữ liệu");
        }

        @Override
        String sub() {
            return "Vật phẩm, shop, quà, icon thiếu";
        }

        @Override
        String path() {
            return "health";
        }

        @Override
        void fill(Object r) throws Exception {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                items.add(l.getJSONObject(i));
            }
        }

        @Override
        void top(LinearLayout m) {
            int bad = 0, warn = 0;
            TreeSet<String> kinds = new TreeSet<String>();
            for (JSONObject x : items) {
                bad += "lỗi".equals(x.optString("level")) ? 1 : 0;
                warn += "cảnh báo".equals(x.optString("level")) ? 1 : 0;
                kinds.add(x.optString("kind"));
            }
            LinearLayout g = grid(m, 2, stat("Lỗi", fmt(bad), null), stat("Cảnh báo", fmt(warn), null));
            ((LinearLayout.LayoutParams) g.getLayoutParams()).topMargin = dp(12);
            chips(m, new String[][]{{"", "Mọi mức"}, {"lỗi", "Lỗi"}, {"cảnh báo", "Cảnh báo"}, {"ok", "Ổn"}}, lv, k -> {
                lv = k;
                draw();
            });
            select(m, null, "Loại", opts("Mọi loại", kinds), kind, k -> {
                kind = k;
                draw();
            });
            ((LinearLayout.LayoutParams) m.getChildAt(m.getChildCount() - 1).getLayoutParams()).topMargin = dp(10);
        }

        @Override
        boolean match(JSONObject x) {
            return (lv.isEmpty() || lv.equals(x.optString("level"))) && (kind.isEmpty() || kind.equals(x.optString("kind"))) && has(x.optString("msg"));
        }

        @Override
        View item(final JSONObject x) {
            String l = x.optString("level");
            final int it = x.optInt("item", -1);
            View v = li(null, x.optString("msg"), x.optString("kind"), tag(l, "lỗi".equals(l) ? 2 : "ok".equals(l) ? 1 : 4), it >= 0 && !x.optString("item").isEmpty() ? () -> a.open(new Content.Item(it)) : null);
            ((TextView) ((LinearLayout) ((LinearLayout) v).getChildAt(0)).getChildAt(0)).setSingleLine(false);
            return v;
        }
    }

    // ---------------------------------------------------------------- cấu hình

    static final class Config extends Screen {
        final HashMap<String, EditText> f = new HashMap<String, EditText>();

        Config() {
            super("more", "Cấu hình", true);
        }

        @Override
        String sub() {
            return "Config.properties · khởi động lại để áp dụng";
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(4));
            get("config", m, r -> {
                m.removeAllViews();
                JSONObject c = (JSONObject) r;
                JSONObject vals = c.optJSONObject("values");
                JSONArray ed = c.optJSONArray("editable");
                java.util.HashSet<String> edit = new java.util.HashSet<String>();
                for (int i = 0; ed != null && i < ed.length(); i++) {
                    edit.add(ed.optString(i));
                }
                final EditText qe = search(m, "Lọc tên mục", null);
                add(m, text("Chỉ sửa được các mục an toàn; mật khẩu hiện dạng ******. Ô để trống thì không ghi.", 13, SUB, false), 10);
                final LinearLayout box = card();
                add(m, box, 10);
                ArrayList<String> keys = new ArrayList<String>();
                for (Iterator<String> it = vals.keys(); it.hasNext(); ) {
                    keys.add(it.next());
                }
                for (String k : edit) {
                    if (!vals.has(k)) {
                        keys.add(k);
                    }
                }
                final ArrayList<View[]> rows = new ArrayList<View[]>();
                for (String k : keys) {
                    LinearLayout w = col();
                    EditText e = field(w, k + (vals.has(k) ? "" : " (chưa có)") + (edit.contains(k) ? "" : " · chỉ xem"), vals.optString(k, ""), null, TXT);
                    e.setEnabled(edit.contains(k));
                    if (edit.contains(k)) {
                        f.put(k, e);
                    }
                    box.addView(w);
                    rows.add(new View[]{w});
                    w.setTag(k.toLowerCase());
                }
                onText(qe, () -> {
                    String q = qe.getText().toString().trim().toLowerCase();
                    for (View[] v : rows) {
                        v[0].setVisibility(q.isEmpty() || ((String) v[0].getTag()).contains(q) ? View.VISIBLE : View.GONE);
                    }
                });
                btns(m, btn("Lưu cấu hình", "save", FILL, () -> {
                    JSONObject v = new JSONObject();
                    for (java.util.Map.Entry<String, EditText> e : f.entrySet()) {
                        String s = e.getValue().getText().toString();
                        if (!s.isEmpty()) {
                            try {
                                v.put(e.getKey(), s);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                    act("config/save", Api.o("values", v), null, null);
                }));
            });
        }
    }

    // ---------------------------------------------------------------- GitHub

    static final class Backup extends Screen {
        Backup() {
            super("more", "Dữ liệu GitHub", true);
        }

        @Override
        String sub() {
            return "Database mã hoá AES-256 trước khi đẩy";
        }

        static String time(long t) {
            if (t <= 0) {
                return "—";
            }
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(t);
            return String.format(VI, "%02d/%02d %02d:%02d", c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(4));
            get("backup", m, r -> {
                m.removeAllViews();
                draw(m, (JSONObject) r);
            });
        }

        void draw(LinearLayout m, final JSONObject s) {
            boolean pw = s.optBoolean("password"), ready = pw && (s.optBoolean("token") || s.optBoolean("git")), run = s.optBoolean("running");
            String last = s.optString("lastResult");
            grid(m, 2, stat("Trạng thái", run ? "Đang đẩy…" : ready ? "Sẵn sàng" : "Chưa cài đặt", s.optBoolean("auto") ? "Tự đẩy sau bảo trì" : "Không tự đẩy"),
                    stat("Lần gần nhất", last.isEmpty() ? "—" : last.startsWith("Lỗi") ? "Lỗi" : "Thành công", time(s.optLong("lastTime"))),
                    stat("File mã hoá", s.optInt("fileKb", -1) >= 0 ? fmt(s.optInt("fileKb")) + " KB" : "Chưa có", s.optInt("fileKb", -1) >= 0 ? time(s.optLong("fileTime")) : null),
                    stat("Repo", s.optString("repo").replaceAll(".*/", ""), "nhánh " + s.optString("branch")));
            if (!last.isEmpty()) {
                add(m, text(last, 13, last.startsWith("Lỗi") ? BAD : SUB, false), 10);
            }
            if (s.optBoolean("pending")) {
                LinearLayout w = card();
                w.addView(text("Đã tải dữ liệu từ GitHub. Dữ liệu sẽ được nạp đè vào database ở lần bật server tiếp theo (Bảo trì & lưu).", 14, WARN, true));
                add(m, w, 10);
            }
            sec(m, "Đồng bộ");
            LinearLayout sy = btns(m, btn("Tải về", null, OUT, () -> confirm("Tải dữ liệu từ GitHub?", "Database máy này sẽ bị GHI ĐÈ ở lần bật server tiếp theo.", "Tải về", true,
                    () -> act("backup/pull", new JSONObject(), "Đã tải, sẽ nạp khi bật lại server", x -> a.reload()))),
                    btn("Đẩy lên ngay", null, FILL, () -> act("backup/push", new JSONObject(), "Đang đẩy, chờ vài giây…", x -> poll())));
            ((LinearLayout.LayoutParams) sy.getLayoutParams()).topMargin = 0;
            enable(sy.getChildAt(0), pw);
            enable(sy.getChildAt(1), ready && !run);
            add(m, text("Đẩy lên: lưu người chơi rồi đẩy database mã hoá. Tải về: nạp đè vào máy này ở lần bật server sau.", 12.5f, SUB, false), 8);

            sec(m, "Cài đặt");
            LinearLayout c = card();
            c.addView(text("1. Đặt mật khẩu mã hoá (mọi máy dùng chung; mất là không mở được bản sao lưu).\n2. Dán token GitHub: Fine-grained token, chỉ repo này, quyền Contents: Read and write.", 13, SUB, false));
            final EditText p = field(c, "Mật khẩu mã hoá" + (pw ? " (đã đặt)" : ""), null, pw ? "Để trống = giữ nguyên" : "Từ 6 ký tự", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            final EditText t = field(c, "Token GitHub" + (s.optBoolean("token") ? " (đã lưu)" : ""), null, s.optBoolean("token") ? "Để trống = giữ nguyên" : "github_pat_…", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            final EditText rp = field(c, "Repo", s.optString("repo"), null, TXT), br = field(c, "Nhánh", s.optString("branch"), null, TXT);
            final CheckBox au = check(c, "Tự đẩy lên GitHub sau mỗi lần bảo trì", s.optBoolean("auto"));
            btns(c, btn("Lưu cài đặt", null, FILL, () -> act("backup/save", Api.o("password", p.getText().toString(), "token", t.getText().toString(), "repo", rp.getText().toString(),
                    "branch", br.getText().toString(), "auto", au.isChecked()), "Đã lưu cài đặt", x -> a.reload())));
            m.addView(c);
        }

        void poll() {
            Api.UI.postDelayed(() -> get("backup", r -> {
                JSONObject x = (JSONObject) r;
                if (x.optBoolean("running")) {
                    poll();
                } else {
                    toast(x.optString("lastResult"));
                    a.reload();
                }
            }), 1500);
        }
    }

    // ---------------------------------------------------------------- database

    static final class Db extends Local {
        Db() {
            super("Database");
        }

        @Override
        String sub() {
            return "Sửa / thêm / xoá dòng được ghi nhật ký";
        }

        @Override
        String path() {
            return "db/tables";
        }

        @Override
        String hint() {
            return "Lọc tên bảng";
        }

        @Override
        void fill(Object r) throws Exception {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                items.add(l.getJSONObject(i));
            }
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optString("name"));
        }

        @Override
        View item(final JSONObject x) {
            return li(null, x.optString("name"), fmt(x.optDouble("rows")) + " dòng · " + fmt(x.optDouble("kb")) + " KB", chev(), () -> a.open(new Table(x.optString("name"))));
        }
    }

    static final class Table extends Screen {
        final String t;
        int page, size = 50;
        String q = "", sort = "";
        boolean desc;
        JSONObject d;

        Table(String t) {
            super("more", t, true);
            this.t = t;
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Thêm dòng", () -> {
                if (d != null) {
                    edit(null);
                }
            }));
            bar.addView(a.iconBtn("more", "Xuất, cấu trúc", this::menu));
        }

        @Override
        void build(final LinearLayout m) {
            final EditText qe = search(m, "Tìm trong mọi cột", () -> {
            });
            qe.setText(q);
            qe.setOnEditorActionListener((v, id, ev) -> {
                hideKeys(qe);
                q = qe.getText().toString();
                page = 0;
                a.reload();
                return true;
            });
            final LinearLayout body = col();
            add(m, body, 10);
            body.addView(skeleton(4));
            get("db/rows?" + Api.q("table", t, "page", String.valueOf(page), "size", String.valueOf(size), "q", q, "sort", sort, "desc", desc ? "1" : "0"), body, r -> {
                d = (JSONObject) r;
                body.removeAllViews();
                draw(body);
            });
        }

        ArrayList<String> pk() {
            ArrayList<String> k = new ArrayList<String>();
            JSONArray p = d.optJSONArray("pk");
            for (int i = 0; p != null && i < p.length(); i++) {
                k.add(p.optString(i));
            }
            return k;
        }

        ArrayList<String> cols() {
            ArrayList<String> k = new ArrayList<String>();
            JSONArray c = d.optJSONArray("columns");
            for (int i = 0; i < c.length(); i++) {
                k.add(c.optJSONObject(i).optString("name"));
            }
            return k;
        }

        static String cut(Object v) {
            if (v == null || v == JSONObject.NULL) {
                return "NULL";
            }
            String s = String.valueOf(v);
            return s.length() > 60 ? s.substring(0, 60) + "…" : s;
        }

        void draw(LinearLayout m) {
            ArrayList<String> cols = cols(), pk = pk();
            final ArrayList<String> key = pk.isEmpty() ? new ArrayList<String>(cols.subList(0, 1)) : pk;
            ArrayList<String> rest = new ArrayList<String>();
            for (String c : cols) {
                if (!key.contains(c) && rest.size() < 3) {
                    rest.add(c);
                }
            }
            String[][] so = new String[cols.size() + 1][];
            so[0] = new String[]{"", "Thứ tự gốc"};
            for (int i = 0; i < cols.size(); i++) {
                so[i + 1] = new String[]{cols.get(i), cols.get(i)};
            }
            LinearLayout[] tw = two(m);
            select(tw[0], null, "Sắp xếp theo", so, sort, k -> {
                sort = k;
                page = 0;
                a.reload();
            });
            select(tw[1], null, "Chiều", new String[][]{{"0", "Tăng dần"}, {"1", "Giảm dần"}}, desc ? "1" : "0", k -> {
                desc = "1".equals(k);
                a.reload();
            });
            int pages = Math.max(1, (int) Math.ceil(d.optDouble("total") / Math.max(1, d.optInt("size", size))));
            sec(m, fmt(d.optDouble("total")) + " dòng · khoá: " + (pk.isEmpty() ? "(không có)" : android.text.TextUtils.join(", ", pk)) + " · trang " + (page + 1) + "/" + pages);
            LinearLayout L = list(S1);
            JSONArray rows = d.optJSONArray("rows");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                final JSONObject r = rows.optJSONObject(i);
                StringBuilder a1 = new StringBuilder(), b1 = new StringBuilder();
                for (String c : key) {
                    a1.append(a1.length() > 0 ? " · " : "").append(c).append(" = ").append(cut(r.opt(c)));
                }
                for (String c : rest) {
                    b1.append(b1.length() > 0 ? " · " : "").append(c).append(": ").append(cut(r.opt(c)));
                }
                L.addView(li(null, a1, b1, chev(), () -> edit(r)));
            }
            if (L.getChildCount() == 0) {
                L.addView(empty("Không có dòng nào"));
            }
            m.addView(L);
            final int pg = pages;
            LinearLayout nav = btns(m, btn("‹ Trước", null, OUT, () -> {
                page--;
                a.reload();
            }), btn("Sau ›", null, OUT, () -> {
                page++;
                a.reload();
            }));
            enable(nav.getChildAt(0), page > 0);
            enable(nav.getChildAt(1), page + 1 < pg);
        }

        JSONObject key(JSONObject r) {
            JSONObject k = new JSONObject();
            ArrayList<String> pk = pk().isEmpty() ? cols() : pk();
            for (String c : pk) {
                try {
                    k.put(c, r.opt(c) == null ? JSONObject.NULL : r.opt(c));
                } catch (Exception ignored) {
                }
            }
            return k;
        }

        void edit(final JSONObject r) {
            LinearLayout b = col();
            b.addView(text(r != null ? "Chỉ lưu các ô đã đổi. Dòng cũ được ghi vào nhật ký thao tác." : "Để trống ô tự tăng / có giá trị mặc định.", 13, SUB, false));
            JSONArray cs = d.optJSONArray("columns");
            final EditText[] e = new EditText[cs.length()];
            final CheckBox[] nul = new CheckBox[cs.length()];
            for (int i = 0; i < cs.length(); i++) {
                JSONObject c = cs.optJSONObject(i);
                String n = c.optString("name");
                Object v = r == null ? null : r.opt(n);
                boolean isNull = r != null && (v == null || v == JSONObject.NULL);
                String label = n + " · " + c.optString("type") + ("PRI".equals(c.optString("key")) ? " · khoá" : "") + (c.optString("extra").isEmpty() ? "" : " · " + c.optString("extra"));
                e[i] = field(b, label, isNull || v == null ? "" : String.valueOf(v), null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                e[i].setSingleLine(false);
                e[i].setMaxLines(6);
                if (r != null) {
                    nul[i] = check(b, "NULL", isNull);
                    ((LinearLayout.LayoutParams) nul[i].getLayoutParams()).topMargin = 0;
                }
            }
            final Dialog[] dg = new Dialog[1];
            View save = btn(r != null ? "Lưu" : "Thêm dòng", null, FILL, () -> {
                try {
                    JSONObject vals = new JSONObject();
                    for (int i = 0; i < e.length; i++) {
                        String n = cs.optJSONObject(i).optString("name");
                        if (r == null) {
                            vals.put(n, e[i].getText().toString());
                            continue;
                        }
                        Object ov = r.opt(n);
                        String o = ov == null || ov == JSONObject.NULL ? null : String.valueOf(ov);
                        String nv = nul[i].isChecked() ? null : e[i].getText().toString();
                        if (nv == null ? o != null : !nv.equals(o)) {
                            vals.put(n, nv == null ? JSONObject.NULL : nv);
                        }
                    }
                    if (r != null && vals.length() == 0) {
                        toast("Chưa đổi ô nào");
                        return;
                    }
                    act(r != null ? "db/update" : "db/insert", r != null ? Api.o("table", t, "key", key(r), "values", vals) : Api.o("table", t, "values", vals), null, x -> {
                        dg[0].dismiss();
                        a.reload();
                    });
                } catch (Exception ex) {
                    toast(ex.getMessage());
                }
            });
            if (r != null) {
                btns(b, btn("Xoá dòng", "trash", DANGER, () -> confirm("Xoá dòng?", "Xoá khỏi " + t + ". Dòng sẽ được ghi vào nhật ký thao tác.", "Xoá", true,
                        () -> act("db/delete", Api.o("table", t, "key", key(r)), null, x -> a.reload()))), save);
            } else {
                btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), save);
            }
            dg[0] = sheet(r != null ? "Sửa dòng" : "Thêm dòng", b, true);
        }

        void menu() {
            if (d == null) {
                return;
            }
            LinearLayout b = list(S1);
            b.addView(li(lead("save"), "Tải SQL", null, null, () -> export("sql")));
            b.addView(li(lead("save"), "Tải CSV", null, null, () -> export("csv")));
            b.addView(li(lead("code"), "Cấu trúc bảng", null, null, () -> {
                closeAll();
                LinearLayout s = list(S1);
                JSONArray cs = d.optJSONArray("columns");
                for (int i = 0; i < cs.length(); i++) {
                    JSONObject c = cs.optJSONObject(i);
                    s.addView(li(null, c.optString("name"), c.optString("type") + " · null " + c.optString("nullable") + (c.optString("key").isEmpty() ? "" : " · " + c.optString("key"))
                            + (c.has("def") ? " · mặc định " + c.optString("def") : "") + (c.optString("extra").isEmpty() ? "" : " · " + c.optString("extra")), null, null));
                }
                sheet("Cấu trúc " + t, s, true);
            }));
            sheet(t, b, false);
        }

        void export(final String f) {
            closeAll();
            get("db/export?" + Api.q("table", t, "format", f), r -> {
                JSONObject j = (JSONObject) r;
                a.saveFile(j.optString("filename"), "csv".equals(f) ? "text/csv" : "application/sql", ("csv".equals(f) ? "﻿" : "") + j.optString("content"));
            });
        }
    }

    // ---------------------------------------------------------------- SQL

    static final class Sql extends Screen {
        static final String[][] T = {{"Người chơi mới", "select id, name, create_time from player order by id desc limit 50"},
                {"Giàu vàng nhất", "select p.id, p.name, json_extract(p.data_inventory,'$[0]') vang from player p order by cast(json_extract(p.data_inventory,'$[0]') as signed) desc limit 50"},
                {"Tài khoản nạp nhiều", "select id, username, tongnap, vnd from account order by tongnap desc limit 50"},
                {"Bang hội", "select id, NAME, LEVEL, power_point, create_time from clan order by power_point desc limit 50"},
                {"Kích thước bảng", "select table_name, table_rows, round((data_length+index_length)/1048576,1) mb from information_schema.tables where table_schema = database() order by data_length+index_length desc limit 30"}};
        static String last = "select id, name from player order by id desc limit 50";
        EditText sq;
        LinearLayout res;
        JSONArray rows;

        Sql() {
            super("more", "Truy vấn SQL", true);
        }

        @Override
        String sub() {
            return "Chỉ SELECT / SHOW / DESCRIBE / EXPLAIN";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("save", "Tải CSV", () -> {
                if (rows == null || rows.length() == 0) {
                    toast("Chưa có kết quả");
                    return;
                }
                StringBuilder sb = new StringBuilder("﻿");
                JSONObject f = rows.optJSONObject(0);
                ArrayList<String> k = new ArrayList<String>();
                for (Iterator<String> it = f.keys(); it.hasNext(); ) {
                    k.add(it.next());
                }
                for (int i = -1; i < rows.length(); i++) {
                    for (int c = 0; c < k.size(); c++) {
                        Object v = i < 0 ? k.get(c) : rows.optJSONObject(i).opt(k.get(c));
                        sb.append(c > 0 ? "," : "").append('"').append(v == null || v == JSONObject.NULL ? "" : String.valueOf(v).replace("\"", "\"\"")).append('"');
                    }
                    sb.append('\n');
                }
                a.saveFile("query.csv", "text/csv", sb.toString());
            }));
        }

        @Override
        void build(LinearLayout m) {
            String[][] ch = new String[T.length][];
            for (int i = 0; i < T.length; i++) {
                ch[i] = new String[]{String.valueOf(i), T[i][0]};
            }
            chips(m, ch, "", k -> {
                sq.setText(T[Integer.parseInt(k)][1]);
                run();
            }).setPadding(0, 0, 0, 0);
            ((LinearLayout.LayoutParams) m.getChildAt(0).getLayoutParams()).topMargin = 0;
            sq = field(m, "Câu lệnh", last, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            sq.setSingleLine(false);
            sq.setMinLines(3);
            sq.setTypeface(android.graphics.Typeface.MONOSPACE);
            sq.setTextSize(13);
            btns(m, btn("Chọn bảng", null, OUT, this::tables), btn("Chạy", null, FILL, this::run));
            res = col();
            add(m, res, 12);
        }

        void tables() {
            get("db/tables", r -> {
                JSONArray t = (JSONArray) r;
                String[][] o = new String[t.length()][];
                for (int i = 0; i < t.length(); i++) {
                    o[i] = new String[]{t.optJSONObject(i).optString("name"), t.optJSONObject(i).optString("name") + " (" + fmt(t.optJSONObject(i).optDouble("rows")) + " dòng)"};
                }
                LinearLayout b = list(S1);
                final Dialog[] dg = new Dialog[1];
                for (final String[] x : o) {
                    b.addView(li(null, x[1], null, null, () -> {
                        dg[0].dismiss();
                        sq.setText("select * from `" + x[0] + "` limit 50");
                        run();
                    }));
                }
                dg[0] = sheet("Bảng", b, true);
            });
        }

        void run() {
            hideKeys(sq);
            last = sq.getText().toString();
            final long t0 = System.currentTimeMillis();
            res.removeAllViews();
            res.addView(skeleton(3));
            Api.call("sql", Api.o("query", last), r -> {
                if (!alive) {
                    return;
                }
                rows = (JSONArray) r;
                res.removeAllViews();
                sec(res, fmt(rows.length()) + " dòng · " + (System.currentTimeMillis() - t0) + " ms");
                if (rows.length() == 0) {
                    res.addView(empty("Không có dòng nào"));
                }
                for (int i = 0; i < rows.length() && i < 200; i++) {
                    LinearLayout c = card();
                    JSONObject x = rows.optJSONObject(i);
                    for (Iterator<String> it = x.keys(); it.hasNext(); ) {
                        String k = it.next();
                        kv(c, k, Table.cut(x.opt(k)));
                    }
                    add(res, c, i == 0 ? 0 : 8);
                }
                if (rows.length() > 200) {
                    add(res, text("Hiện 200 dòng đầu; tải CSV để xem đủ.", 12.5f, SUB, false), 8);
                }
            }, msg -> {
                res.removeAllViews();
                res.addView(empty(msg));
            });
        }
    }

    // ---------------------------------------------------------------- diễn đàn web

    static final String[][] WK = {{"forum", "Diễn đàn"}, {"report", "Tố cáo"}, {"bug", "Báo lỗi"}, {"idea", "Góp ý"}};
    static final String[] WS = {"Mới gửi", "Đang xử lý", "Đã xử lý", "Từ chối"};

    static String wk(String k) {
        for (String[] x : WK) {
            if (x[0].equals(k)) {
                return x[1];
            }
        }
        return k;
    }

    static final class Posts extends Paged {
        Posts() {
            super("more", "Diễn đàn & hỗ trợ", true, "web/posts/page", "bài", "Tiêu đề, người gửi, người bị tố cáo", "kind", "", "status", "");
        }

        @Override
        void filters(LinearLayout m) {
            String[][] k = new String[WK.length + 1][];
            k[0] = new String[]{"", "Mọi mục"};
            System.arraycopy(WK, 0, k, 1, WK.length);
            chips(m, k, v("kind"), x -> set("kind", x));
            String[][] s = new String[WS.length + 1][];
            s[0] = new String[]{"", "Mọi trạng thái"};
            for (int i = 0; i < WS.length; i++) {
                s[i + 1] = new String[]{String.valueOf(i), WS[i]};
            }
            select(m, null, "Trạng thái", s, v("status"), x -> set("status", x));
            ((LinearLayout.LayoutParams) m.getChildAt(m.getChildCount() - 1).getLayoutParams()).topMargin = dp(10);
        }

        @Override
        View item(final JSONObject x) {
            boolean forum = "forum".equals(x.optString("kind"));
            int st = x.optInt("status");
            return li(lead(forum ? "chat" : "bell"), (x.optInt("pinned") == 1 ? "[Ghim] " : "") + x.optString("title"),
                    wk(x.optString("kind")) + " · " + x.optString("author") + " · " + x.optInt("replies") + " trả lời · " + x.optString("created_at"),
                    forum ? null : tag(WS[Math.max(0, Math.min(3, st))], st == 2 ? 1 : st == 3 ? 2 : st == 1 ? 4 : 3), () -> a.open(new Post(x.optInt("id"))));
        }
    }

    static final class Post extends Screen {
        final int id;

        Post(int id) {
            super("more", "Bài gửi", true);
            this.id = id;
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(3));
            get("web/post?id=" + id, m, r -> {
                m.removeAllViews();
                draw(m, (JSONObject) r);
            });
        }

        void msg(LinearLayout m, String who, boolean admin, String when, String txt) {
            LinearLayout c = card();
            if (admin) {
                c.setBackground(surface(PRIC, 16));
            }
            LinearLayout h = row();
            h.addView(line(who, 14.5f, ON, true));
            if (admin) {
                h.addView(Players.Player.gap(tag("Ban quản trị", 3)));
            }
            c.addView(h);
            add(c, text(when, 12, SUB, false), 2);
            TextView t = add(c, text(txt, 15, ON, false), 8);
            t.setTextIsSelectable(true);
            add(m, c, 10);
        }

        void draw(LinearLayout m, JSONObject p) {
            m.addView(text(p.optString("title"), 20, ON, true));
            boolean forum = "forum".equals(p.optString("kind"));
            add(m, text(wk(p.optString("kind")) + " · " + p.optString("author") + " (tài khoản " + p.optString("username", "?") + ") · " + p.optString("created_at").replaceAll("\\.0$", "")
                    + (p.optString("target").isEmpty() || p.isNull("target") ? "" : " · tố cáo: " + p.optString("target")), 13, SUB, false), 4);
            msg(m, p.optString("author"), false, p.optString("created_at").replaceAll("\\.0$", ""), p.optString("content"));
            JSONArray rl = p.optJSONArray("replyList");
            if (rl != null && rl.length() > 0) {
                sec(m, "Trả lời (" + rl.length() + ")");
                for (int i = 0; i < rl.length(); i++) {
                    JSONObject r = rl.optJSONObject(i);
                    msg(m, r.optString("author"), Players.Player.flag(r, "is_admin"), r.optString("created_at").replaceAll("\\.0$", ""), r.optString("content"));
                }
            }
            sec(m, "Trả lời với tư cách Ban quản trị");
            final EditText w = field(m, null, null, "Nội dung trả lời", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            w.setSingleLine(false);
            w.setMinLines(3);
            btns(m, btn("Gửi trả lời", null, FILL, () -> {
                if (w.getText().toString().trim().isEmpty()) {
                    toast("Chưa nhập nội dung");
                    return;
                }
                act("web/post/reply", Api.o("id", id, "content", w.getText().toString()), "Đã gửi trả lời", x -> a.reload());
            }));
            if (!forum) {
                sec(m, "Trạng thái");
                String[][] s = new String[WS.length][];
                for (int i = 0; i < WS.length; i++) {
                    s[i] = new String[]{String.valueOf(i), WS[i]};
                }
                chips(m, s, p.optString("status"), k -> act("web/post/status", Api.o("id", id, "status", Integer.parseInt(k)), "Đã đổi trạng thái", null));
                ((LinearLayout.LayoutParams) m.getChildAt(m.getChildCount() - 1).getLayoutParams()).topMargin = 0;
                btns(m, btn("Xoá bài", "trash", DANGER, this::del));
            } else {
                btns(m, btn(p.optInt("pinned") == 1 ? "Bỏ ghim" : "Ghim bài", null, TONAL, () -> act("web/post/pin", Api.o("id", id), null, x -> a.reload())), btn("Xoá bài", "trash", DANGER, this::del));
            }
        }

        void del() {
            confirm("Xoá bài?", "Xoá bài và mọi trả lời.", "Xoá", true, () -> act("web/post/delete", Api.o("id", id), "Đã xoá", x -> a.onBackPressed()));
        }
    }

    // ---------------------------------------------------------------- nạp tiền

    static final String[] TS = {"Đang chờ", "Thành công", "Thất bại"};

    static final class Topups extends Paged {
        Topups() {
            super("more", "Nạp qua web", true, "web/topups/page", "yêu cầu", "Tài khoản, nội dung, seri", "status", "", "method", "");
        }

        @Override
        String sub() {
            return "Duyệt cộng vào số dư và tổng nạp";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("tool", "Khuyến mãi, payOS", () -> a.open(new PayOS())));
        }

        @Override
        void filters(LinearLayout m) {
            chips(m, new String[][]{{"", "Mọi trạng thái"}, {"0", "Đang chờ"}, {"1", "Thành công"}, {"2", "Thất bại"}}, v("status"), k -> set("status", k));
            chips(m, new String[][]{{"", "Mọi cách nạp"}, {"bank", "Chuyển khoản"}, {"card", "Thẻ cào"}}, v("method"), k -> set("method", k));
            ((LinearLayout.LayoutParams) m.getChildAt(m.getChildCount() - 1).getLayoutParams()).topMargin = dp(8);
        }

        @Override
        View item(final JSONObject x) {
            int st = x.optInt("status");
            return li(lead("money"), "NAP" + x.optInt("id") + " · " + x.optString("username", "—"),
                    fmt(x.optDouble("amount")) + "đ · " + ("bank".equals(x.optString("method")) ? "chuyển khoản" : x.optString("telco", "thẻ")),
                    tag(TS[Math.max(0, Math.min(2, st))], st == 1 ? 1 : st == 2 ? 2 : 4), () -> open(x));
        }

        void open(final JSONObject x) {
            LinearLayout b = col();
            boolean bank = "bank".equals(x.optString("method"));
            LinearLayout c = card();
            kv(c, "Tài khoản", x.optString("username", "—"));
            kv(c, "Số tiền", fmt(x.optDouble("amount")) + "đ");
            kv(c, "Đã cộng", x.optInt("status") == 1 ? fmt(x.optDouble("credited")) + "đ" : "—");
            kv(c, "Cách nạp", bank ? "Chuyển khoản" : "Thẻ cào " + x.optString("telco"));
            kv(c, "Lúc gửi", x.optString("created_at", "—"));
            if (!bank) {
                kv(c, "Seri", x.optString("serial"));
                kv(c, "Mã thẻ", x.optString("code"));
            }
            b.addView(c);
            add(b, text("Ghi chú: " + (x.optString("note").isEmpty() || x.isNull("note") ? "—" : x.optString("note")), 14, ON, false), 10);
            if (x.optInt("status") == 0) {
                add(b, text(bank ? "Đối chiếu nội dung NAP" + x.optInt("id") + " trong sao kê trước khi duyệt." : "Kiểm tra thẻ rồi duyệt.", 12.5f, SUB, false), 8);
                final int id = x.optInt("id");
                btns(b, btn("Từ chối", null, DANGER, () -> ask("Từ chối NAP" + id + "?", "Lý do từ chối:", "Không tìm thấy giao dịch", "Từ chối", true,
                        v -> act("web/topup/reject", Api.o("id", id, "note", v.isEmpty() ? "Không tìm thấy giao dịch" : v), null, r -> load(1)))),
                        btn("Duyệt", null, FILL, () -> ask("Duyệt NAP" + id, "Số tiền cộng (đ), để trống = " + fmt(x.optDouble("amount")), x.optString("amount"), "Duyệt", false,
                                v -> act("web/topup/approve", Api.o("id", id, "amount", v.isEmpty() ? x.optLong("amount") : Long.parseLong(v.replaceAll("\\D", ""))), null, r -> load(1)))));
            }
            sheet("Yêu cầu NAP" + x.optInt("id"), b, false);
        }
    }

    static final class PayOS extends Paged {
        LinearLayout x3, hook;

        PayOS() {
            super("more", "Khuyến mãi & payOS", true, "web/banktxn/page", "giao dịch", "Nội dung, mã tham chiếu", "unmatched", "");
        }

        @Override
        void top(LinearLayout m) {
            sec(m, "Khuyến mãi X3");
            x3 = card();
            m.addView(x3);
            get("web/napx3", r -> drawX3((JSONObject) r));
            sec(m, "Webhook payOS");
            hook = card();
            m.addView(hook);
            hook.addView(text("Gửi link webhook cho payOS, payOS gọi thử ngay về server.", 13, SUB, false));
            final TextView res = add(hook, text("", 13.5f, ON, true), 8);
            res.setVisibility(View.GONE);
            btns(hook, btn("Đăng ký webhook", null, TONAL, () -> {
                res.setVisibility(View.VISIBLE);
                res.setText("Đang gửi…");
                Api.call("web/payos/webhook", new JSONObject(), r -> {
                    JSONObject j = (JSONObject) r;
                    res.setText((j.optBoolean("ok") ? "Thành công: " : "Lỗi: ") + j.optString("message") + (j.has("url") ? "\n" + j.optString("url") : ""));
                    res.setTextColor(j.optBoolean("ok") ? OK : BAD);
                    hookLog();
                }, msg -> res.setText(msg));
            }));
            hookLog();
            sec(m, "Giao dịch payOS");
            chips(m, new String[][]{{"", "Tất cả"}, {"1", "Chưa khớp yêu cầu nạp"}}, v("unmatched"), k -> set("unmatched", k));
            ((LinearLayout.LayoutParams) m.getChildAt(m.getChildCount() - 1).getLayoutParams()).topMargin = 0;
        }

        void hookLog() {
            get("web/payos/log", r -> {
                while (hook.getChildCount() > 3) {
                    hook.removeViewAt(3);
                }
                JSONArray l = ((JSONObject) r).optJSONArray("log");
                add(hook, text("Lần webhook gọi tới gần đây (mất khi khởi động lại server):", 12.5f, SUB, true), 12);
                if (l == null || l.length() == 0) {
                    hook.addView(text("Chưa có lần gọi nào từ lúc server khởi động.", 13, SUB, false));
                }
                for (int i = 0; l != null && i < l.length(); i++) {
                    JSONObject x = l.optJSONObject(i);
                    add(hook, text(x.optString("time") + " · " + x.optInt("code") + " · " + x.optString("message"), 12.5f, x.optInt("code") == 200 ? OK : BAD, false), 4);
                }
            });
        }

        void drawX3(JSONObject r) {
            x3.removeAllViews();
            final boolean on = r.optBoolean("on");
            final CheckBox c = check(x3, "Khuyến mãi nạp X3", on);
            ((LinearLayout.LayoutParams) c.getLayoutParams()).topMargin = 0;
            x3.addView(text(on ? "Đang bật: mọi lần nạp cộng ngọc theo cột X3." : r.optBoolean("active") ? "Đang tắt tay, nhưng đợt x3 sự kiện đang chạy nên vẫn x3." : "Đang tắt: nạp cộng ngọc theo cột X1.", 13, on ? OK : SUB, false));
            c.setOnCheckedChangeListener((v, now) -> confirm(now ? "Bật nạp X3?" : "Tắt nạp X3?", now ? "Mọi lần nạp từ giờ cộng ngọc theo cột X3." : "Nạp cộng ngọc theo cột X1.", "Đồng ý", false,
                    () -> act("web/napx3", Api.o("on", now ? 1 : 0), now ? "Đã bật nạp X3" : "Đã tắt nạp X3", x -> drawX3((JSONObject) x))));
        }

        @Override
        View item(JSONObject x) {
            String s = x.optString("txn_time") + " · " + x.optString("gateway") + (x.optInt("topup_id") > 0 ? " · NAP" + x.optInt("topup_id") : "")
                    + (x.optString("reference_code").isEmpty() ? "" : " · " + x.optString("reference_code")) + "\n" + x.optString("content");
            return li(null, ("out".equals(x.optString("transfer_type")) ? "-" : "+") + fmt(x.optDouble("amount")) + "đ", s,
                    "OK".equals(x.optString("result")) ? tag("Đã cộng", 1) : rt(x.optString("result")), null);
        }
    }

    static final class Napthe extends Local {
        String st = "";

        Napthe() {
            super("Lịch sử nạp thẻ");
        }

        @Override
        String sub() {
            return "300 thẻ mới nhất";
        }

        @Override
        String path() {
            return "napthe";
        }

        @Override
        String hint() {
            return "Tài khoản, seri hoặc nhà mạng";
        }

        @Override
        void fill(Object r) throws Exception {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                items.add(l.getJSONObject(i));
            }
        }

        @Override
        void top(LinearLayout m) {
            int ok = 0;
            double sum = 0;
            for (JSONObject x : items) {
                if (x.optInt("status") == 1) {
                    ok++;
                    sum += x.optDouble("amount");
                }
            }
            LinearLayout g = grid(m, 2, stat("Thẻ đã gửi", fmt(items.size()), null), stat("Thành công", fmt(ok), items.isEmpty() ? null : Math.round(100.0 * ok / items.size()) + "%"),
                    stat("Tiền thẻ thành công", sh(sum) + " đ", fmt(sum)), stat("Chờ / lỗi", fmt(items.size() - ok), null));
            ((LinearLayout.LayoutParams) g.getLayoutParams()).topMargin = dp(12);
            chips(m, new String[][]{{"", "Mọi trạng thái"}, {"1", "Thành công"}, {"x", "Chờ / lỗi"}}, st, k -> {
                st = k;
                draw();
            });
        }

        @Override
        boolean match(JSONObject x) {
            return (st.isEmpty() || ("1".equals(st)) == (x.optInt("status") == 1)) && has(x.optString("username"), x.optString("user_nap"), x.optString("serial"), x.optString("telco"));
        }

        @Override
        View item(final JSONObject x) {
            final int s = x.optInt("status");
            final String stt = s == 1 ? "thành công" : s == 0 ? "đang chờ" : "lỗi (" + s + ")";
            return li(lead("money"), x.optString("username", "—") + " · " + fmt(x.optDouble("amount")) + " đ", x.optString("telco"), tag(stt, s == 1 ? 1 : 2), () -> {
                LinearLayout b = col();
                LinearLayout c = card();
                kv(c, "Trạng thái", stt);
                kv(c, "Mệnh giá", fmt(x.optDouble("amount")) + " đ");
                kv(c, "Nhà mạng", x.optString("telco"));
                kv(c, "Seri", x.optString("serial"));
                kv(c, "Mã thẻ", x.optString("code"));
                kv(c, "Lúc gửi", More.gcDate(x.optString("created_at", "—")));
                kv(c, "ID tài khoản", x.optString("user_nap"));
                b.addView(c);
                sheet("Thẻ #" + x.optString("id"), b, false);
            });
        }
    }
}
