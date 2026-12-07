package vn.nro.panel;

import android.app.Dialog;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

import static vn.nro.panel.Ui.*;

/** Ngoại hình: danh hiệu, thẻ radar, hiệu ứng & aura, đeo lưng & thú cưỡi, có sân khấu xem trước trên nhân vật. */
final class Looks {
    private Looks() {
    }

    static Stage stage(Stage.Painter p) {
        return new Stage(a, 240, 128, 100, p);
    }

    static final class Cell {
        final String key, title, sub;
        final Stage.Painter p;

        Cell(String key, String title, String sub, Stage.Painter p) {
            this.key = key;
            this.title = title;
            this.sub = sub;
            this.p = p;
        }
    }

    /** Thư viện hình động: lưới 2 cột, ô tìm, bấm để chọn (pick = null: chỉ xem). top: nút thêm phía trên. */
    static Dialog gallery(String title, String note, final ArrayList<Cell> cells, final Pick pick, View top) {
        LinearLayout b = col();
        if (note != null) {
            b.addView(text(note, 12.5f, SUB, false));
        }
        if (top != null) {
            add(b, top, 8);
        }
        final EditText q = search(b, "Tìm mã / tên", null);
        final TextView cnt = add(b, text("", 12, SUB, false), 8);
        final LinearLayout g = add(b, col(), 6);
        final Dialog[] dg = new Dialog[1];
        final Runnable draw = () -> {
            g.removeAllViews();
            String k = q.getText().toString().trim().toLowerCase(VI);
            ArrayList<View> vs = new ArrayList<View>();
            int n = 0;
            for (final Cell c : cells) {
                if (!k.isEmpty() && !(c.title + " " + c.sub).toLowerCase(VI).contains(k)) {
                    continue;
                }
                n++;
                if (vs.size() >= 40) {
                    continue;
                }
                LinearLayout v = col();
                v.setPadding(dp(8), dp(8), dp(8), dp(8));
                v.setBackground(shape(S2, 14));
                v.addView(text(c.title, 13, ON, true));
                add(v, new Stage(a, 110, 90, 110, c.p), 6);
                if (c.sub != null && !c.sub.isEmpty()) {
                    TextView s = add(v, text(c.sub, 11.5f, SUB, false), 4);
                    s.setMaxLines(2);
                }
                if (pick != null) {
                    v.setOnClickListener(x -> {
                        dg[0].dismiss();
                        pick.on(c.key);
                    });
                }
                vs.add(v);
            }
            for (int i = 0; i < vs.size(); i += 2) {
                LinearLayout r = new LinearLayout(a);
                r.addView(vs.get(i), lp(0, H, 1));
                LinearLayout.LayoutParams l = lp(0, H, 1);
                l.leftMargin = dp(8);
                if (i + 1 < vs.size()) {
                    r.addView(vs.get(i + 1), l);
                } else {
                    r.addView(new View(a), l);
                }
                add(g, r, i == 0 ? 0 : 8);
            }
            cnt.setText(n + " mục" + (n > 40 ? " · hiện 40 đầu, gõ để lọc" : "") + (pick != null ? " · bấm để chọn" : ""));
        };
        onText(q, draw);
        draw.run();
        dg[0] = sheet(title, b, true);
        dg[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        return dg[0];
    }

    // ---------------------------------------------------------------- bảng chỉ số dạng [{id, param, (activeCard)}]

    /** Danh sách chỉ số sửa được; lv = true: có cột cấp thẻ (activeCard 0..2). */
    static void opsEditor(final LinearLayout box, final ArrayList<JSONObject> ops, final boolean lv) {
        box.removeAllViews();
        for (final JSONObject o : ops) {
            LinearLayout c = card();
            final int id = o.optInt("id");
            LinearLayout h = li(null, Content.optName(id).replace("#", fmt(o.optLong("param"))), "Mã " + id + " · bấm để đổi", ((MainActivity) a).iconBtn("x", "Bỏ", () -> {
                ops.remove(o);
                opsEditor(box, ops, lv);
            }), () -> Content.optPicker(k -> {
                Content.put(o, "id", Integer.parseInt(k));
                opsEditor(box, ops, lv);
            }));
            h.setPadding(0, 0, 0, 0);
            c.addView(h);
            LinearLayout[] q = two(c);
            if (lv) {
                select(q[0], "Cấp thẻ", "Cấp thẻ", new String[][]{{"0", "Lv.1"}, {"1", "Lv.2"}, {"2", "Lv.3"}}, String.valueOf(o.optInt("activeCard")), k -> Content.put(o, "activeCard", Integer.parseInt(k)));
            }
            final EditText e = field(q[lv ? 1 : 0], "Giá trị", String.valueOf(o.optLong("param")), null, NUM);
            onText(e, () -> Content.put(o, "param", Ui.num(e, 0)));
            add(box, c, box.getChildCount() == 0 ? 0 : 10);
        }
        if (ops.isEmpty()) {
            box.addView(empty("Chưa có chỉ số"));
        }
    }

    static JSONArray strip(ArrayList<JSONObject> ops, boolean lv) {
        JSONArray r = new JSONArray();
        for (JSONObject o : ops) {
            r.put(lv ? Api.o("id", o.optInt("id"), "param", o.optLong("param"), "activeCard", o.optInt("activeCard")) : Api.o("id", o.optInt("id"), "param", o.optLong("param")));
        }
        return r;
    }

    // ---------------------------------------------------------------- danh hiệu

    static final class Badges extends Sys.Local {
        Badges() {
            super("Danh hiệu");
        }

        @Override
        String hint() {
            return "Tên, mã, hiệu ứng";
        }

        @Override
        String path() {
            return "badges";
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
            return has(x.optString("name"), String.valueOf(x.optInt("id")), String.valueOf(x.optInt("effect")), String.valueOf(x.optInt("item")));
        }

        @Override
        View item(final JSONObject x) {
            int n = 0;
            try {
                n = new JSONArray(x.optString("options", "[]")).length();
            } catch (Exception ignored) {
            }
            return li(av(x.optInt("icon", -1), "star", 44), x.optString("name"), "hiệu ứng " + x.optInt("effect") + (x.optInt("item") >= 0 ? " · món #" + x.optInt("item") : "") + " · " + n + " chỉ số", chev(),
                    () -> Content.opts(() -> a.open(new Badge(x))));
        }
    }

    static final class Badge extends Screen {
        final JSONObject x;
        final ArrayList<JSONObject> ops = new ArrayList<JSONObject>();

        Badge(JSONObject x) {
            super("more", x.optString("name"), true);
            this.x = x;
        }

        @Override
        String sub() {
            return "Danh hiệu #" + x.optInt("id") + " · hiệu ứng " + x.optInt("effect");
        }

        @Override
        void build(LinearLayout m) {
            m.addView(stage(Stage.title(x.optInt("effect"))));
            final int fx = x.optInt("effect");
            final LinearLayout warn = col();
            m.addView(warn);
            Api.call("fxdata?id=" + fx, null, r -> { }, msg -> add(warn, warnBox("Máy chủ chưa có hiệu ứng " + fx,
                    "Thiếu ảnh data/effect/x1 - x4/ImgEffect_" + fx + ".png và dữ liệu data/effdata/DataEffect_" + fx + ", nên danh hiệu này không hiện trên đầu nhân vật, cả trong game. Chép đủ các file đó vào máy chủ rồi khởi động lại."), 12));
            LinearLayout c = add(m, card(), 12);
            final EditText nm = field(c, "Tên", x.optString("name"), null, TXT);
            kv(c, "Vật phẩm", x.optInt("item") >= 0 ? "#" + x.optInt("item") : "—");
            if (!x.optString("descr").isEmpty()) {
                kv(c, "Cách nhận", x.optString("descr"));
            }
            try {
                JSONArray l = new JSONArray(x.optString("options", "[]"));
                for (int i = 0; i < l.length(); i++) {
                    ops.add(Api.o("id", l.getJSONObject(i).optInt("id"), "param", l.getJSONObject(i).optLong("param")));
                }
            } catch (Exception ignored) {
            }
            sec(m, "Chỉ số");
            final LinearLayout box = col();
            m.addView(box);
            opsEditor(box, ops, false);
            add(m, text("Mã 93 (hạn sử dụng) chỉ dùng khi phát; shop giữ hạn dùng riêng. Người chơi đeo lại danh hiệu để nhận chỉ số mới.", 12, SUB, false), 10).setPadding(dp(4), 0, dp(4), 0);
            btns(m, btn("Thêm chỉ số", "plus", TONAL, () -> Content.optPicker(k -> {
                ops.add(Api.o("id", Integer.parseInt(k), "param", 0));
                opsEditor(box, ops, false);
            })), btn("Lưu", null, FILL, () -> act("badge/save", Api.o("id", x.optInt("id"), "name", nm.getText().toString(), "options", strip(ops, false).toString()), "Đã lưu danh hiệu", null)));
        }
    }

    // ---------------------------------------------------------------- thẻ radar

    static JSONArray AURAS;

    static void auras(final Runnable then) {
        if (AURAS != null) {
            then.run();
            return;
        }
        Api.call("auras", null, r -> {
            AURAS = (JSONArray) r;
            then.run();
        }, null);
    }

    /** Aura < 1000 có bản gộp 2 lớp (1000 + mã) thì người chơi thấy bản gộp. */
    static int auraShow(int x) {
        return x >= 0 && x < 1000 && Stage.auraN(AURAS, x + 1000, "n0") + Stage.auraN(AURAS, x + 1000, "n1") > 0 ? x + 1000 : x;
    }

    static ArrayList<Cell> auraCells() {
        ArrayList<Cell> l = new ArrayList<Cell>();
        for (int i = 0; AURAS != null && i < AURAS.length(); i++) {
            int id = AURAS.optJSONObject(i).optInt("id");
            l.add(new Cell(String.valueOf(id), "Aura " + id, null, Stage.aura(AURAS, new int[]{id})));
        }
        return l;
    }

    static final class Radar extends Sys.Local {
        int rank = -1;

        Radar() {
            super("Thẻ radar");
        }

        @Override
        String hint() {
            return "Tên hoặc ID";
        }

        @Override
        String path() {
            return "radar";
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
            java.util.TreeSet<Integer> rk = new java.util.TreeSet<Integer>();
            for (JSONObject x : items) {
                rk.add(x.optInt("rank"));
            }
            String[][] o = new String[rk.size() + 1][];
            o[0] = new String[]{"-1", "Tất cả"};
            int i = 1;
            for (int r : rk) {
                o[i++] = new String[]{String.valueOf(r), "Hạng " + r};
            }
            chips(m, o, String.valueOf(rank), k -> {
                rank = Integer.parseInt(k);
                draw();
            });
        }

        @Override
        boolean match(JSONObject x) {
            return (rank < 0 || x.optInt("rank") == rank) && has(x.optString("name"), String.valueOf(x.optInt("id")));
        }

        @Override
        View item(final JSONObject x) {
            JSONArray au = x.optJSONArray("aura");
            boolean ha = false;
            for (int i = 0; au != null && i < au.length(); i++) {
                ha |= au.optInt(i) >= 0;
            }
            return li(av(x.optInt("icon", -1), "star", 44), x.optString("name"), "#" + x.optInt("id") + " · hạng " + x.optInt("rank") + " · " + x.optJSONArray("options").length() + " chỉ số" + (ha ? " · có aura" : ""), chev(),
                    () -> Content.opts(() -> auras(() -> a.open(new Card(x.optInt("id"))))));
        }
    }

    static final class Card extends Screen {
        final int id;
        JSONObject x;
        final ArrayList<JSONObject> ops = new ArrayList<JSONObject>();
        final int[] cur = {-1};
        int lv = 1;

        Card(int id) {
            super("more", "Thẻ radar #" + id, true);
            this.id = id;
        }

        @Override
        String sub() {
            return "Lưu là áp dụng ngay";
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout body = col();
            m.addView(body);
            body.addView(skeleton(3));
            get("radar", body, r -> {
                JSONArray l = (JSONArray) r;
                for (int i = 0; i < l.length(); i++) {
                    if (l.getJSONObject(i).optInt("id") == id) {
                        x = l.getJSONObject(i);
                    }
                }
                body.removeAllViews();
                if (x == null) {
                    body.addView(empty("Không thấy thẻ"));
                    return;
                }
                draw(body);
            });
        }

        void draw(LinearLayout m) {
            final JSONArray au = x.optJSONArray("aura");
            cur[0] = auraShow(au.optInt(lv - 1, -1));
            m.addView(stage(Stage.aura(AURAS, cur)));
            final String[][] lvs = new String[3][];
            for (int l = 1; l <= 3; l++) {
                int v = au.optInt(l - 1, -1);
                lvs[l - 1] = new String[]{String.valueOf(l), "Lv." + l + ": " + (v < 0 ? "không" : "aura " + auraShow(v))};
            }
            chips(m, lvs, String.valueOf(lv), k -> {
                lv = Integer.parseInt(k);
                cur[0] = auraShow(au.optInt(lv - 1, -1));
            }).setPadding(0, dp(10), 0, 0);
            btns(m, btn("Đổi aura Lv đang xem", null, TONAL, this::pickAura));
            add(m, text("Aura đổi là lưu ngay. Người chơi bật lại thẻ để thấy.", 12, SUB, false), 6).setPadding(dp(4), 0, dp(4), 0);
            LinearLayout c = add(m, card(), 12);
            final EditText nm = field(c, "Tên", x.optString("name"), null, TXT);
            final EditText inf = field(c, "Mô tả", x.optString("info"), null, TXT);
            JSONArray th = x.optJSONArray("thresholds");
            kv(c, "Hạng", String.valueOf(x.optInt("rank")));
            kv(c, "Mảnh lên Lv.1 / 2 / 3", th == null ? "—" : th.optInt(0) + " / " + th.optInt(1) + " / " + th.optInt(2));
            kv(c, "Cần thẻ", x.optString("require").isEmpty() ? "—" : x.optString("require"));
            JSONArray l = x.optJSONArray("options");
            ops.clear();
            for (int i = 0; l != null && i < l.length(); i++) {
                JSONObject o = l.optJSONObject(i);
                ops.add(Api.o("id", o.optInt("id"), "param", o.optLong("param"), "activeCard", o.optInt("activeCard")));
            }
            sec(m, "Chỉ số");
            final LinearLayout box = col();
            m.addView(box);
            opsEditor(box, ops, true);
            add(m, text("Chỉ số Lv.1 có từ khi thẻ đạt Lv.1, Lv.2 / Lv.3 cộng thêm khi lên cấp (thẻ phải bấm Sử dụng).", 12, SUB, false), 10).setPadding(dp(4), 0, dp(4), 0);
            btns(m, btn("Thêm chỉ số", "plus", TONAL, () -> Content.optPicker(k -> {
                ops.add(Api.o("id", Integer.parseInt(k), "param", 0, "activeCard", lv - 1));
                opsEditor(box, ops, true);
            })), btn("Lưu", null, FILL, () -> act("radar/save", Api.o("id", id, "name", nm.getText().toString(), "info", inf.getText().toString(), "options", strip(ops, true).toString()), "Đã lưu thẻ", r -> a.reload())));
        }

        void pickAura() {
            final int l = lv;
            LinearLayout top = col();
            final Dialog[] dg = new Dialog[1];
            btns(top, btn("Dùng mặc định", null, OUT, () -> set(l, "", dg[0])), btn("Không có aura", null, OUT, () -> set(l, -1, dg[0])));
            dg[0] = gallery("Aura Lv." + l + " cho " + x.optString("name"), null, auraCells(), k -> set(l, Integer.parseInt(k), null), top);
        }

        void set(int l, Object aura, Dialog dg) {
            if (dg != null) {
                dg.dismiss();
            }
            act("radar/aura", Api.o("card", id, "lv", l, "aura", aura), "Đã đổi aura", r -> a.reload());
        }
    }

    // ---------------------------------------------------------------- hiệu ứng & aura

    static final class Fx extends Screen {
        String tab = "aura", q = "";
        boolean only;
        JSONObject r;
        LinearLayout lst;
        TextView cnt;

        Fx() {
            super("more", "Hiệu ứng & aura", true);
        }

        @Override
        String sub() {
            return "Đang dùng cho gì, gán aura cho thẻ radar";
        }

        @Override
        void build(final LinearLayout m) {
            final EditText e = search(m, "Mã hoặc nơi dùng", null);
            onText(e, () -> {
                q = e.getText().toString().trim().toLowerCase(VI);
                draw();
            });
            final LinearLayout head = col();
            m.addView(head);
            cnt = sec(m, "");
            lst = list(S1);
            m.addView(lst);
            lst.addView(skeleton(4));
            get("fx", lst, x -> auras(() -> {
                r = (JSONObject) x;
                chips(head, new String[][]{{"aura", "Aura (" + AURAS.length() + ")"}, {"eff", "Hiệu ứng (" + r.optJSONArray("effects").length() + ")"}}, tab, k -> {
                    tab = k;
                    draw();
                }).setPadding(0, dp(10), 0, 0);
                final android.widget.CheckBox cb = check(head, "Chỉ mục đang dùng", false);
                cb.setOnCheckedChangeListener((b, on) -> {
                    only = on;
                    draw();
                });
                draw();
            }));
        }

        ArrayList<JSONObject> used(int id) {
            ArrayList<JSONObject> l = new ArrayList<JSONObject>();
            JSONArray u = r.optJSONArray("used");
            for (int i = 0; u != null && i < u.length(); i++) {
                JSONObject o = u.optJSONObject(i);
                if (("aura".equals(o.optString("kind"))) == "aura".equals(tab) && o.optInt("id") == id) {
                    l.add(o);
                }
            }
            return l;
        }

        void draw() {
            if (r == null) {
                return;
            }
            lst.removeAllViews();
            boolean au = "aura".equals(tab);
            JSONArray src = au ? AURAS : r.optJSONArray("effects");
            int n = 0, tot = src.length();
            for (int i = 0; i < src.length(); i++) {
                final int id = au ? src.optJSONObject(i).optInt("id") : src.optInt(i);
                ArrayList<JSONObject> u = used(id);
                boolean hit = q.isEmpty() || String.valueOf(id).contains(q);
                for (JSONObject o : u) {
                    hit |= o.optString("what").toLowerCase(VI).contains(q);
                }
                if (!hit || only && u.isEmpty()) {
                    continue;
                }
                if (n++ < 300) {
                    final String t = au ? "aura" : "eff";
                    lst.addView(li(null, (au ? "Aura " : "Hiệu ứng ") + id, u.isEmpty() ? "chưa dùng" : u.get(0).optString("what") + (u.size() > 1 ? " (+" + (u.size() - 1) + ")" : ""), chev(),
                            () -> a.open(new FxView(t, id, u, r))));
                }
            }
            cnt.setText(n + " / " + tot + (n > 300 ? " · hiện 300 đầu" : ""));
            if (n == 0) {
                lst.addView(empty("Không có mục phù hợp"));
            }
        }
    }

    static final class FxView extends Screen {
        final String tab;
        final int id;
        final ArrayList<JSONObject> used;
        final JSONObject r;
        final String[] anim = {null};
        final boolean[] head = {false};

        FxView(String tab, int id, ArrayList<JSONObject> used, JSONObject r) {
            super("more", ("aura".equals(tab) ? "Aura " : "Hiệu ứng ") + id, true);
            this.tab = tab;
            this.id = id;
            this.used = used;
            this.r = r;
        }

        @Override
        void build(final LinearLayout m) {
            boolean au = "aura".equals(tab);
            m.addView(stage(au ? Stage.aura(AURAS, new int[]{id}) : Stage.effect(id, anim, head)));
            if (au) {
                int n0 = Stage.auraN(AURAS, id, "n0"), n1 = Stage.auraN(AURAS, id, "n1");
                add(m, text("Lớp 0 sau nhân vật (" + n0 + " khung), lớp 1 trước nhân vật (" + n1 + " khung), neo dưới chân." + (id < 1000 && Stage.auraN(AURAS, id + 1000, "n0") + Stage.auraN(AURAS, id + 1000, "n1") > 0 ? " Người chơi thấy bản gộp aura " + (id + 1000) + "." : ""), 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
            } else {
                chips(m, new String[][]{{"feet", "Gắn ở chân"}, {"head", "Gắn ở đầu"}}, "feet", k -> head[0] = "head".equals(k)).setPadding(0, dp(10), 0, 0);
                final LinearLayout an = col();
                m.addView(an);
                Api.call("fxdata?id=" + id, null, x -> {
                    JSONObject d = (JSONObject) x;
                    Stage.FX.put(id, d);
                    JSONObject a2 = d.optJSONObject("anim");
                    if (a2 != null && a2.length() > 1) {
                        ArrayList<String[]> o = new ArrayList<String[]>();
                        java.util.Iterator<String> it = a2.keys();
                        while (it.hasNext()) {
                            String k = it.next();
                            o.add(new String[]{k, "Hoạt ảnh " + k});
                        }
                        anim[0] = a2.has("all") ? "all" : o.get(0)[0];
                        chips(an, o.toArray(new String[0][]), anim[0], k -> anim[0] = k).setPadding(0, dp(8), 0, 0);
                    }
                    add(an, text(d.optJSONArray("frames") == null ? "Không đọc được dữ liệu khung của hiệu ứng này." : d.optJSONArray("frames").length() + " khung · " + (a2 == null ? 0 : a2.length()) + " hoạt ảnh. Vị trí thật tuỳ chỗ client vẽ (chân: hào quang, bóng mờ; đầu: danh hiệu).", 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
                }, msg -> add(an, text("Không đọc được dữ liệu khung của hiệu ứng này.", 12, SUB, false), 8));
            }
            sec(m, "Đang dùng cho (" + used.size() + ")");
            LinearLayout ul = list(S1);
            for (JSONObject o : used) {
                TextView t = text(o.optString("what"), 14, ON, false);
                t.setPadding(dp(14), dp(12), dp(14), dp(12));
                ul.addView(t);
            }
            if (used.isEmpty()) {
                ul.addView(empty("Chưa có nơi nào dùng"));
            }
            m.addView(ul);
            if (!au) {
                return;
            }
            sec(m, "Gán cho thẻ radar");
            final LinearLayout c = card();
            m.addView(c);
            c.addView(skeleton(1));
            get("radar", c, x -> {
                JSONArray l = (JSONArray) x;
                c.removeAllViews();
                String[][] o = new String[l.length()][];
                for (int i = 0; i < l.length(); i++) {
                    JSONObject y = l.getJSONObject(i);
                    JSONArray ar = y.optJSONArray("aura");
                    o[i] = new String[]{String.valueOf(y.optInt("id")), "#" + y.optInt("id") + " " + y.optString("name") + " (" + (ar.optInt(0) < 0 ? "—" : ar.optInt(0)) + " / " + (ar.optInt(1) < 0 ? "—" : ar.optInt(1)) + " / " + (ar.optInt(2) < 0 ? "—" : ar.optInt(2)) + ")"};
                }
                if (o.length == 0) {
                    c.addView(empty("Chưa có thẻ radar"));
                    return;
                }
                final TextView cd = select(c, "Thẻ", "Thẻ radar", o, o[0][0], k -> {
                });
                final TextView lv = select(c, "Cấp", "Cấp", new String[][]{{"1", "Lv.1"}, {"2", "Lv.2"}, {"3", "Lv.3"}}, "1", k -> {
                });
                btns(c, btn("Gán aura " + id, null, FILL, () -> act("radar/aura", Api.o("card", Integer.parseInt((String) cd.getTag()), "lv", Integer.parseInt((String) lv.getTag()), "aura", id), "Đã gán aura", null)));
                add(c, text("Người chơi bật lại thẻ để thấy. Đổi chỉ số thẻ ở trang Thẻ radar.", 12, SUB, false), 8);
            });
        }
    }

    // ---------------------------------------------------------------- đeo lưng & thú cưỡi

    static int[] ints(String s) {
        ArrayList<Integer> l = new ArrayList<Integer>();
        for (String p : s.split("[,\\s]+")) {
            try {
                l.add(Integer.parseInt(p.trim()));
            } catch (Exception ignored) {
            }
        }
        int[] r = new int[l.size()];
        for (int i = 0; i < r.length; i++) {
            r[i] = l.get(i);
        }
        return r;
    }

    static final class Wear extends Screen {
        int tab = 1;
        boolean warn;
        String q = "";
        JSONArray f, mo, fx, mi;
        JSONObject v;
        LinearLayout lst, verBox;
        TextView cnt;

        Wear() {
            super("more", "Đeo lưng & thú cưỡi", true);
        }

        @Override
        void build(final LinearLayout m) {
            verBox = list(S1);
            m.addView(verBox);
            final EditText e = search(m, "Tên hoặc mã", null);
            onText(e, () -> {
                q = e.getText().toString().trim().toLowerCase(VI);
                draw();
            });
            chips(m, new String[][]{{"1", "Đeo lưng"}, {"2", "Thú cưỡi"}, {"3", "Hiệu ứng"}}, String.valueOf(tab), k -> {
                tab = Integer.parseInt(k);
                draw();
            }).setPadding(0, dp(10), 0, 0);
            final android.widget.CheckBox cb = check(m, "Chỉ mục có cảnh báo", false);
            cb.setOnCheckedChangeListener((b, on) -> {
                warn = on;
                draw();
            });
            cnt = sec(m, "");
            lst = list(S1);
            m.addView(lst);
            lst.addView(skeleton(4));
            get("flags", lst, a1 -> {
                f = (JSONArray) a1;
                get("mounts", a2 -> {
                    mo = (JSONArray) a2;
                    get("fxbags", a3 -> {
                        JSONArray all = (JSONArray) a3;
                        fx = new JSONArray();
                        for (int i = 0; i < all.length(); i++) {
                            if (all.getJSONObject(i).optBoolean("byStatus")) {
                                fx.put(all.getJSONObject(i));
                            }
                        }
                        get("mountimgs", a4 -> {
                            mi = (JSONArray) a4;
                            draw();
                        });
                    });
                });
            });
            get("dataver", x -> {
                v = (JSONObject) x;
                verBox.removeAllViews();
                verBox.addView(li(lead("refresh"), "Dữ liệu item phiên bản " + v.optInt("vsItem"), fmt(v.optInt("items")) + " vật phẩm · tự tăng khi vật phẩm đổi", btn("Buộc tải lại", null, OUT,
                        () -> confirm("Buộc client tải lại item?", "Tăng phiên bản dữ liệu item để mọi client tải lại.", "Tăng", false, () -> act("dataver/bump", new JSONObject(), null, r -> a.reload()))), null));
            });
        }

        static String items(JSONObject x) {
            StringBuilder sb = new StringBuilder();
            JSONArray l = x.optJSONArray("items");
            for (int i = 0; l != null && i < l.length(); i++) {
                Object o = l.opt(i);
                sb.append(' ').append(o instanceof JSONObject ? ((JSONObject) o).optInt("id") + " " + ((JSONObject) o).optString("name") : String.valueOf(o));
            }
            return sb.toString();
        }

        boolean has(String s) {
            return q.isEmpty() || s.toLowerCase(VI).contains(q);
        }

        void draw() {
            if (f == null || mo == null || fx == null || mi == null) {
                return;
            }
            lst.removeAllViews();
            JSONArray src = tab == 1 ? f : tab == 2 ? mo : fx;
            int n = 0;
            for (int i = 0; i < src.length(); i++) {
                final JSONObject x = src.optJSONObject(i);
                boolean w = !x.optString("warn").isEmpty();
                if (warn && !w) {
                    continue;
                }
                String key = tab == 1 ? x.optInt("id") + " " + x.optString("name") + items(x) : tab == 2 ? x.optInt("id") + " " + x.optString("name") + " " + x.optInt("part") : x.optInt("id") + items(x);
                if (!has(key)) {
                    continue;
                }
                n++;
                if (n > 300) {
                    continue;
                }
                JSONArray its = x.optJSONArray("items");
                int ic = tab == 2 ? x.optInt("icon", -1) : its != null && its.length() > 0 ? its.optJSONObject(0).optInt("icon", -1) : -1;
                String t = tab == 1 ? "Cờ " + x.optInt("id") + (x.optString("name").isEmpty() ? "" : " · " + x.optString("name")) : tab == 2 ? x.optString("name") : "Hiệu ứng " + x.optInt("id");
                String s = tab == 2 ? "#" + x.optInt("id") + " · " + (x.optInt("part") >= 0 ? "hình " + x.optInt("part") : "client tự vẽ") : (its == null ? 0 : its.length()) + " vật phẩm";
                final int tb = tab;
                lst.addView(li(av(ic, tab == 2 ? "swap" : "flag", 44), t, s, w ? tag("cảnh báo", 2) : chev(), () -> a.open(new Look(tb, x, mi))));
            }
            cnt.setText(n + " / " + src.length() + (n > 300 ? " · hiện 300 đầu" : ""));
            if (n == 0) {
                lst.addView(empty("Không có mục phù hợp"));
            }
        }
    }

    static ArrayList<Cell> flagCells(JSONArray L) {
        ArrayList<Cell> l = new ArrayList<Cell>();
        for (int i = 0; i < L.length(); i++) {
            JSONObject f = L.optJSONObject(i);
            l.add(new Cell(String.valueOf(f.optInt("id")), "Cờ " + f.optInt("id"), null, Stage.flag(ints(f.optString("frames")), -1, new String[]{"2"})));
        }
        return l;
    }

    static ArrayList<Cell> fxCells(JSONArray L, String[] st) {
        ArrayList<Cell> l = new ArrayList<Cell>();
        for (int i = 0; i < L.length(); i++) {
            JSONObject x = L.optJSONObject(i);
            if (!x.optBoolean("byStatus")) {
                continue;
            }
            StringBuilder sb = new StringBuilder();
            JSONArray its = x.optJSONArray("items");
            for (int k = 0; its != null && k < its.length(); k++) {
                sb.append(k > 0 ? ", " : "").append(its.optJSONObject(k).optString("name"));
            }
            l.add(new Cell(String.valueOf(x.optInt("id")), "Hiệu ứng " + x.optInt("id"), sb.length() == 0 ? "chưa vật phẩm nào dùng" : sb.toString(), Stage.flag(new int[0], x.optInt("id"), st)));
        }
        return l;
    }

    static ArrayList<Cell> mountCells(JSONArray L) {
        ArrayList<Cell> l = new ArrayList<Cell>();
        for (int i = 0; i < L.length(); i++) {
            JSONObject x = L.optJSONObject(i);
            StringBuilder sb = new StringBuilder();
            JSONArray its = x.optJSONArray("items");
            for (int k = 0; its != null && k < its.length(); k++) {
                sb.append(k > 0 ? ", " : "").append(its.optString(k));
            }
            l.add(new Cell(String.valueOf(x.optInt("id")), "Thú cưỡi " + x.optInt("id"), sb.length() == 0 ? "chưa vật phẩm nào dùng" : sb.toString(), Stage.mount(x.optInt("id"), x.optInt("n0"), x.optInt("n1"))));
        }
        return l;
    }

    static final class Look extends Screen {
        final int tab;
        final JSONObject x;
        final JSONArray mi;
        final String[] st = {"2"};

        Look(int tab, JSONObject x, JSONArray mi) {
            super("more", tab == 1 ? "Cờ " + x.optInt("id") : tab == 2 ? x.optString("name") : "Hiệu ứng " + x.optInt("id"), true);
            this.tab = tab;
            this.x = x;
            this.mi = mi;
        }

        @Override
        void build(LinearLayout m) {
            if (!x.optString("warn").isEmpty()) {
                add(m, text("Cảnh báo: " + x.optString("warn"), 13, BAD, true), 0).setPadding(dp(4), 0, dp(4), dp(10));
            }
            final int id = x.optInt("id");
            final int[] fr = tab == 1 ? ints(x.optString("frames")) : new int[0];
            boolean fxd = tab == 3 || tab == 1 && fr.length == 0;
            if (tab == 2) {
                int part = x.optInt("part");
                int n0 = 0, n1 = 0;
                for (int i = 0; i < mi.length(); i++) {
                    if (mi.optJSONObject(i).optInt("id") == part) {
                        n0 = mi.optJSONObject(i).optInt("n0");
                        n1 = mi.optJSONObject(i).optInt("n1");
                    }
                }
                m.addView(stage(part >= 0 ? Stage.mount(part, n0, n1) : (c, t, w, h) -> {
                    Stage.shadow(c, w / 2, h - 14);
                    Stage.character(c, w / 2, h - 14);
                }));
                add(m, text(part >= 0 ? "Hình thú cưỡi " + part + ": lớp 0 sau nhân vật (" + n0 + " khung), lớp 1 trước (" + n1 + " khung)." : "Thú cưỡi gốc của client (không dùng hình theo tên).", 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
            } else {
                final int[] cur = fr;
                m.addView(stage(Stage.flag(cur, fxd ? id : -1, st)));
                if (fxd) {
                    chips(m, new String[][]{{"1", "Đứng"}, {"2", "Chạy"}, {"10", "Bay"}}, st[0], k -> st[0] = k).setPadding(0, dp(10), 0, 0);
                }
                add(m, text(fxd ? "Cờ 201 - 254: client tự vẽ hiệu ứng theo trạng thái nhân vật." : "Các khung icon chạy vòng sau lưng nhân vật.", 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
            }
            JSONArray its = x.optJSONArray("items");
            if (tab == 1) {
                sec(m, "Khung hình cờ " + id);
                LinearLayout c = card();
                final EditText ff = field(c, "Mã icon theo thứ tự hoạt ảnh", x.optString("frames"), "vd 1017,1018", TXT);
                final LinearLayout pv = add(c, Ui.row(), 8);
                final Runnable prev = () -> {
                    pv.removeAllViews();
                    for (int i : ints(ff.getText().toString())) {
                        View v = av(i, null, 36);
                        ((LinearLayout.LayoutParams) v.getLayoutParams()).rightMargin = dp(6);
                        pv.addView(v);
                    }
                };
                onText(ff, prev);
                prev.run();
                btns(c, btn("Lưu khung", null, FILL, () -> act("flag/save", Api.o("id", id, "frames", ff.getText().toString()), "Đã lưu khung", r -> a.onBackPressed())));
                m.addView(c);
            }
            if (tab == 2) {
                sec(m, "Thú cưỡi #" + id);
                LinearLayout c = list(S1);
                c.addView(li(av(x.optInt("icon", -1), "swap", 44), x.optString("name"), "Hình " + (x.optInt("part") >= 0 ? x.optInt("part") : "client tự vẽ") + " · khung " + (x.optString("frames").isEmpty() ? "—" : x.optString("frames")), null, null));
                m.addView(c);
                btns(m, btn("Chọn hình…", null, TONAL, () -> get("mountimgs", r -> gallery("Hình thú cưỡi cho " + x.optString("name"), "Bấm một hình để gán. Người chơi cưỡi lại để thấy.", mountCells((JSONArray) r),
                        k -> act("mount/assign", Api.o("item", id, "part", Integer.parseInt(k)), "Đã gán hình", z -> a.onBackPressed()), null))));
                return;
            }
            sec(m, "Vật phẩm dùng (" + (its == null ? 0 : its.length()) + ")");
            LinearLayout il = list(S1);
            for (int i = 0; its != null && i < its.length(); i++) {
                JSONObject it = its.optJSONObject(i);
                il.addView(li(av(it.optInt("icon", -1), "box", 40), it.optString("name"), "#" + it.optInt("id"), null, null));
            }
            if (its == null || its.length() == 0) {
                il.addView(empty("Chưa vật phẩm nào dùng"));
            }
            m.addView(il);
            if (tab == 3) {
                btns(m, btn("Gán cho vật phẩm…", null, TONAL, () -> itemPicker(it -> act("flag/assign", Api.o("item", it.optInt("id"), "flag", id), "Đã gán", r -> a.onBackPressed()))));
                return;
            }
            if (its != null && its.length() > 0) {
                final JSONObject it0 = its.optJSONObject(0);
                final int item = it0.optInt("id");
                btns(m, btn("Gán cờ khác", null, OUT, () -> ask("Gán cờ cho vật phẩm #" + item, "Nhập mã cờ.", String.valueOf(id), "Gán", false,
                        s -> act("flag/assign", Api.o("item", item, "flag", Integer.parseInt(s.trim())), "Đã gán", r -> a.onBackPressed()))),
                        btn("Chọn hình…", null, TONAL, () -> get("flaggallery", r -> gallery("Hình đeo lưng cho " + it0.optString("name"), "Bấm một cờ để gán. Người chơi mặc lại để thấy.", flagCells((JSONArray) r),
                                k -> act("flag/assign", Api.o("item", item, "flag", Integer.parseInt(k)), "Đã gán", z -> a.onBackPressed()), null))));
                btns(m, btn("Chọn hiệu ứng…", null, TONAL, () -> get("fxbags", r -> {
                    final String[] s2 = {"2"};
                    gallery("Hiệu ứng cho " + it0.optString("name"), "Bấm một hiệu ứng để gán. Người chơi mặc lại đeo lưng để thấy.", fxCells((JSONArray) r, s2),
                            k -> act("flag/assign", Api.o("item", item, "flag", Integer.parseInt(k)), "Đã gán", z -> a.onBackPressed()), null);
                })));
                add(m, text("Áp dụng cho " + it0.optString("name") + " (#" + item + "). Người chơi mặc lại để thấy.", 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
            }
        }
    }
}
