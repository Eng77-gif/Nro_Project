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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static vn.nro.panel.Ui.*;

/** Nhóm nội dung game: vật phẩm, hộp quà, cửa hàng, ký gửi, nâng cấp, ngoại hình. */
final class Content {
    private Content() {
    }

    static final String[] PLANET = {"Trái Đất", "Namếc", "Xayda", "Dùng chung"};

    static String planet(int g) {
        return g >= 0 && g < PLANET.length ? PLANET[g] : "dùng chung (" + g + ")";
    }

    // ---------------------------------------------------------------- tên chỉ số (options?q=), tải một lần

    static final LinkedHashMap<Integer, String> OPT = new LinkedHashMap<Integer, String>();

    static void opts(final Runnable then) {
        if (!OPT.isEmpty()) {
            then.run();
            return;
        }
        Api.call("options?q=", null, r -> {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                JSONObject o = l.getJSONObject(i);
                OPT.put(o.optInt("id"), o.optString("name"));
            }
            then.run();
        }, null);
    }

    static String optName(int id) {
        String n = OPT.get(id);
        return n == null ? "Chỉ số " + id : n.replace("$", "").trim();
    }

    /** Chọn mã chỉ số: tìm theo tên hoặc mã. */
    static void optPicker(final Pick cb) {
        opts(() -> {
            LinearLayout b = col();
            final LinearLayout res = list(S2);
            final Dialog[] dg = new Dialog[1];
            final EditText q = search(b, "Tên hoặc mã chỉ số", null);
            final Runnable draw = () -> {
                res.removeAllViews();
                String k = q.getText().toString().trim().toLowerCase(VI);
                int n = 0;
                for (Map.Entry<Integer, String> e : OPT.entrySet()) {
                    if (k.isEmpty() || String.valueOf(e.getKey()).equals(k) || e.getValue().toLowerCase(VI).contains(k)) {
                        final int id = e.getKey();
                        res.addView(li(null, optName(id), "Mã " + id, null, () -> {
                            dg[0].dismiss();
                            cb.on(String.valueOf(id));
                        }));
                        if (++n >= 80) {
                            break;
                        }
                    }
                }
                if (n == 0) {
                    res.addView(empty("Không thấy"));
                }
            };
            onText(q, draw);
            draw.run();
            add(b, res, 12);
            dg[0] = sheet("Chọn chỉ số", b, true);
            dg[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        });
    }

    static double dbl(EditText e, double def) {
        try {
            return Double.parseDouble(e.getText().toString().trim().replace(',', '.'));
        } catch (Exception x) {
            return def;
        }
    }

    // ---------------------------------------------------------------- vật phẩm

    static final class Items extends Paged {
        Items() {
            super("more", "Vật phẩm", true, "items/page", "vật phẩm", "Tên hoặc ID", "type", "", "gender", "", "sort", "id_asc");
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("search", "Tra cứu mã chỉ số", () -> a.open(new Options())));
        }

        @Override
        void filters(LinearLayout m) {
            LinearLayout[] c = two(m);
            final EditText t = input("Mã loại", NUM);
            t.setText(v("type"));
            c[0].addView(t);
            onText(t, () -> {
                String s = t.getText().toString().trim();
                if (!s.equals(v("type"))) {
                    Api.UI.removeCallbacksAndMessages(t);
                    Api.UI.postAtTime(() -> {
                        if (alive) {
                            set("type", s);
                        }
                    }, t, android.os.SystemClock.uptimeMillis() + 500);
                }
            });
            select(c[1], null, "Hành tinh", new String[][]{{"", "Mọi hành tinh"}, {"0", "Trái Đất"}, {"1", "Namếc"}, {"2", "Xayda"}, {"3", "Dùng chung"}}, v("gender"), k -> set("gender", k));
            ((LinearLayout.LayoutParams) ((View) c[0].getParent()).getLayoutParams()).topMargin = dp(10);
            LinearLayout so = col();
            select(so, null, "Sắp xếp", new String[][]{{"id_asc", "ID tăng dần"}, {"id_desc", "ID giảm dần"}, {"name_asc", "Tên A–Z"}}, v("sort"), k -> set("sort", k));
            add(m, so, 10);
        }

        @Override
        View item(final JSONObject x) {
            return li(av(x.optInt("icon", -1), "box", 44), x.optString("name"), "#" + x.optInt("id") + " · loại " + x.optInt("type") + " · " + planet(x.optInt("gender")), chev(), () -> a.open(new Item(x.optInt("id"))));
        }
    }

    /** Thông tin vật phẩm + chỉ số mặc định khi tạo mới (item_template_option). */
    static final class Item extends Screen {
        final int id;
        final ArrayList<JSONObject> rows = new ArrayList<JSONObject>();
        LinearLayout lst;

        Item(int id) {
            super("more", "Vật phẩm #" + id, true);
            this.id = id;
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("box", "Ai đang có", () -> a.open(new People.Owners(""))));
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout top = col();
            m.addView(top);
            top.addView(skeleton(2));
            get("item?id=" + id, top, r -> {
                JSONObject i = (JSONObject) r;
                top.removeAllViews();
                LinearLayout c = card();
                c.addView(li(av(i.optInt("icon", -1), "box", 56), i.optString("name"), "#" + id + " · icon " + i.optInt("icon"), null, null));
                ((LinearLayout) c.getChildAt(0)).setPadding(0, 0, 0, 0);
                kv(c, "Loại", String.valueOf(i.optInt("type")));
                kv(c, "Hành tinh", planet(i.optInt("gender")));
                kv(c, "Cấp", String.valueOf(i.optInt("level")));
                kv(c, "Part", String.valueOf(i.optInt("part")));
                kv(c, "Sức mạnh cần", fmt(i.optDouble("strRequire")));
                if (!i.optString("desc").isEmpty()) {
                    add(c, text(i.optString("desc"), 13.5f, SUB, false), 10);
                }
                top.addView(c);
            });
            sec(m, "Chỉ số mặc định");
            add(m, text("Mỗi dòng: mã chỉ số, giá trị từ / đến (ngẫu nhiên trong khoảng), % xuất hiện, nhóm (cùng nhóm > 0 chỉ chọn 1). Áp dụng cho vật phẩm tạo mới (shop, hộp quà, sự kiện).", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), dp(10));
            lst = col();
            m.addView(lst);
            lst.addView(skeleton(2));
            get("item/options?id=" + id, lst, r -> opts(() -> {
                JSONArray l = (JSONArray) r;
                rows.clear();
                for (int k = 0; k < l.length(); k++) {
                    rows.add(l.optJSONObject(k));
                }
                draw();
            }));
            btns(m, btn("Thêm dòng", "plus", TONAL, () -> optPicker(k -> {
                rows.add(Api.o("option_id", Integer.parseInt(k), "param", 0, "param_max", 0, "chance", 100, "group_id", 0));
                draw();
            })), btn("Lưu", null, FILL, () -> {
                JSONArray o = new JSONArray();
                for (JSONObject x : rows) {
                    o.put(x);
                }
                act("item/options/save", Api.o("id", id, "options", o), "Đã lưu chỉ số mặc định", null);
            }));
        }

        void draw() {
            lst.removeAllViews();
            for (final JSONObject x : rows) {
                LinearLayout c = card();
                final int oid = x.optInt("option_id");
                LinearLayout right = Ui.row();
                right.addView(a.iconBtn("x", "Bỏ dòng", () -> {
                    rows.remove(x);
                    draw();
                }));
                LinearLayout h = li(null, optName(oid), "Mã " + oid + " · bấm để đổi", right, () -> optPicker(k -> {
                    put(x, "option_id", Integer.parseInt(k));
                    draw();
                }));
                h.setPadding(0, 0, 0, 0);
                c.addView(h);
                LinearLayout[] q = cols(c, 4);
                num(q[0], "Từ", x, "param", x.optLong("param"));
                num(q[1], "Đến", x, "param_max", x.has("param_max") ? x.optLong("param_max") : x.optLong("param"));
                num(q[2], "% có", x, "chance", x.has("chance") ? x.optLong("chance") : 100);
                num(q[3], "Nhóm", x, "group_id", x.optLong("group_id"));
                add(lst, c, lst.getChildCount() == 0 ? 0 : 10);
            }
            if (rows.isEmpty()) {
                lst.addView(empty("Chưa có chỉ số mặc định"));
            }
        }

        static void num(LinearLayout p, String label, final JSONObject x, final String k, long v) {
            final EditText e = field(p, label, String.valueOf(v), null, NUM);
            onText(e, () -> put(x, k, Ui.num(e, 0)));
        }
    }

    /** n cột bằng nhau. */
    static LinearLayout[] cols(LinearLayout p, int n) {
        LinearLayout r = new LinearLayout(a);
        LinearLayout[] c = new LinearLayout[n];
        for (int i = 0; i < n; i++) {
            c[i] = col();
            LinearLayout.LayoutParams l = lp(0, H, 1);
            l.leftMargin = i == 0 ? 0 : dp(8);
            r.addView(c[i], l);
        }
        p.addView(r);
        return c;
    }

    static void put(JSONObject o, String k, Object v) {
        try {
            o.put(k, v);
        } catch (Exception ignored) {
        }
    }

    static final class Options extends Sys.Local {
        Options() {
            super("Mã chỉ số");
        }

        @Override
        String hint() {
            return "Tên hoặc mã chỉ số";
        }

        @Override
        String path() {
            return "options?q=";
        }

        @Override
        void fill(Object r) throws Exception {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                items.add(l.getJSONObject(i));
                OPT.put(l.getJSONObject(i).optInt("id"), l.getJSONObject(i).optString("name"));
            }
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optString("name"), String.valueOf(x.optInt("id")));
        }

        @Override
        View item(JSONObject x) {
            LinearLayout v = li(null, x.optString("name").replace("$", "").trim(), null, mono(String.valueOf(x.optInt("id")), 14, PRI), null);
            return v;
        }
    }

    // ---------------------------------------------------------------- hộp quà

    static String moneyName(int id) {
        return id == -1 ? "Vàng" : id == -2 ? "Ngọc xanh" : id == -3 ? "Hồng ngọc" : "#" + id;
    }

    static final class Boxes extends Sys.Local {
        Boxes() {
            super("Hộp quà");
        }

        @Override
        String hint() {
            return "Tên hoặc mã hộp";
        }

        @Override
        String path() {
            return "boxes";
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
            add(m, btn("Tạo hộp từ vật phẩm", "plus", TONAL, () -> itemPicker(it -> a.open(new Box(it.optInt("id"), it.optString("name"), it.optInt("icon", -1))))), 0).setPadding(0, 0, 0, dp(4));
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optString("name"), String.valueOf(x.optInt("box_id")));
        }

        @Override
        View item(final JSONObject x) {
            String nm = x.optString("name", "");
            return li(av(x.optInt("icon_id", -1), "gift", 44), nm.isEmpty() ? "Hộp #" + x.optInt("box_id") : nm, "#" + x.optInt("box_id") + " · " + fmt(x.optInt("n")) + " quà", chev(),
                    () -> a.open(new Box(x.optInt("box_id"), nm, x.optInt("icon_id", -1))));
        }
    }

    static final class Box extends Screen {
        final int id, icon;
        final String name;
        final ArrayList<JSONObject> rows = new ArrayList<JSONObject>();
        double tw;
        LinearLayout lst, sim;
        TextView info;

        Box(int id, String name, int icon) {
            super("more", name.isEmpty() ? "Hộp #" + id : name, true);
            this.id = id;
            this.name = name;
            this.icon = icon;
        }

        @Override
        String sub() {
            return "Lưu là hộp nạp lại ngay";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Thêm quà", () -> edit(null)));
        }

        @Override
        void build(LinearLayout m) {
            LinearLayout c = list(S1);
            info = text("", 13, SUB, false);
            LinearLayout h = li(av(icon, "gift", 48), title, null, null, null);
            ((LinearLayout) h.getChildAt(1)).addView(info);
            c.addView(h);
            m.addView(c);
            sec(m, "Trong hộp");
            lst = list(S1);
            m.addView(lst);
            sec(m, "Mở thử");
            btns(m, btn("10 lần", null, TONAL, () -> roll(10)), btn("1.000 lần", null, TONAL, () -> roll(1000)));
            add(m, text("Chỉ tính theo tỉ trọng, không phát quà.", 12.5f, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
            sim = list(S1);
            add(m, sim, 10);
            sim.setVisibility(View.GONE);
            load();
        }

        void load() {
            lst.removeAllViews();
            lst.addView(skeleton(4));
            get("box?id=" + id, lst, r -> {
                JSONArray l = (JSONArray) r;
                rows.clear();
                tw = 0;
                for (int i = 0; i < l.length(); i++) {
                    rows.add(l.getJSONObject(i));
                    tw += l.getJSONObject(i).optDouble("weight");
                }
                info.setText("#" + id + " · " + rows.size() + " dòng quà · tổng tỉ trọng " + fmt(tw));
                lst.removeAllViews();
                for (final JSONObject x : rows) {
                    lst.addView(li(av(x.optInt("icon_id", -1), x.optInt("item_id") < 0 ? "money" : "gift", 44), name(x), qty(x) + " · " + pct(x) + "%" + (x.optString("hsd_days").isEmpty() ? "" : " · hạn " + x.optString("hsd_days") + " ngày"),
                            x.optInt("pity") > 0 ? tag("bảo hiểm " + x.optInt("pity"), 3) : chev(), () -> edit(x)));
                }
                if (rows.isEmpty()) {
                    lst.addView(empty("Hộp chưa có quà, bấm + để thêm"));
                }
            });
        }

        static String name(JSONObject x) {
            String n = x.optString("name", "");
            return n.isEmpty() ? moneyName(x.optInt("item_id")) : n;
        }

        static String qty(JSONObject x) {
            long a = x.optLong("qty_min"), b = x.optLong("qty_max");
            return "x" + (a == b ? fmt(a) : fmt(a) + "–" + fmt(b));
        }

        String pct(JSONObject x) {
            double p = tw > 0 ? 100 * x.optDouble("weight") / tw : 0;
            return new java.math.BigDecimal(p).setScale(p < 1 ? 3 : 2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }

        void roll(int n) {
            if (tw <= 0) {
                toast("Hộp chưa có quà");
                return;
            }
            Random rd = new Random();
            final LinkedHashMap<JSONObject, long[]> c = new LinkedHashMap<JSONObject, long[]>();
            for (int i = 0; i < n; i++) {
                double r = rd.nextDouble() * tw;
                for (JSONObject x : rows) {
                    r -= x.optDouble("weight");
                    if (r < 0) {
                        long lo = x.optLong("qty_min"), hi = Math.max(lo, x.optLong("qty_max"));
                        long[] k = c.get(x);
                        if (k == null) {
                            c.put(x, k = new long[2]);
                        }
                        k[0]++;
                        k[1] += lo + (long) (rd.nextDouble() * (hi - lo + 1));
                        break;
                    }
                }
            }
            ArrayList<Map.Entry<JSONObject, long[]>> L = new ArrayList<Map.Entry<JSONObject, long[]>>(c.entrySet());
            java.util.Collections.sort(L, (p, q) -> Long.compare(q.getValue()[0], p.getValue()[0]));
            sim.removeAllViews();
            sim.setVisibility(View.VISIBLE);
            for (Map.Entry<JSONObject, long[]> e : L) {
                JSONObject x = e.getKey();
                long[] k = e.getValue();
                String s = fmt(k[0]) + " lần · x" + fmt(k[1]);
                if (n > 10) {
                    s += " · thực tế " + new java.math.BigDecimal(100.0 * k[0] / n).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "% / " + pct(x) + "%";
                }
                sim.addView(li(av(x.optInt("icon_id", -1), "gift", 40), name(x), s, null, null));
            }
        }

        void edit(final JSONObject x) {
            LinearLayout b = col();
            final EditText it = field(b, "Mã quà (âm: -1 vàng, -2 ngọc, -3 hồng ngọc)", x == null ? "" : String.valueOf(x.optInt("item_id")), "Mã vật phẩm", NUM);
            final TextView nm = add(b, text(x == null ? "" : name(x), 13, SUB, false), 6);
            add(b, btn("Chọn từ thư viện", "search", OUT, () -> itemPicker(o -> {
                it.setText(String.valueOf(o.optInt("id")));
                nm.setText(o.optString("name"));
            })), 8);
            LinearLayout[] r1 = two(b);
            final EditText q1 = field(r1[0], "Số lượng từ", x == null ? "1" : String.valueOf(x.optLong("qty_min")), null, NUM);
            final EditText q2 = field(r1[1], "đến", x == null ? "1" : String.valueOf(x.optLong("qty_max")), null, NUM);
            LinearLayout[] r2 = two(b);
            final EditText rt = field(r2[0], "Tỉ lệ ra (%)", "", x == null ? "trống: theo tỉ trọng" : "hiện " + pct(x) + "%", android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            final EditText w = field(r2[1], "Tỉ trọng", x == null ? "10" : String.valueOf(x.optLong("weight")), null, NUM);
            LinearLayout[] r3 = two(b);
            final EditText hd = field(r3[0], "Hạn dùng (ngày)", x == null ? "" : x.optString("hsd_days"), "vd 3,7,15", TXT);
            final EditText pr = field(r3[1], "% ra vĩnh viễn", x == null ? "0" : plain(x.optDouble("perm_rate")), null, android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            LinearLayout[] r4 = two(b);
            final EditText ph = field(r4[0], "Bảo hiểm (lần mở)", x == null ? "0" : String.valueOf(x.optInt("pity")), null, NUM);
            final EditText pp = field(r4[1], "Bảo hiểm vĩnh viễn", x == null ? "0" : String.valueOf(x.optInt("perm_pity")), null, NUM);
            add(b, text("Nhập tỉ lệ % thì server tự tính tỉ trọng; để trống thì giữ tỉ trọng. Bảo hiểm: mở đủ số lần chưa ra thì chắc chắn ra. Bảo hiểm vĩnh viễn vd 120: ra 119 con có hạn thì con thứ 120 vĩnh viễn; 0 = tắt.", 12, SUB, false), 12);
            final Dialog[] dg = new Dialog[1];
            LinearLayout save = btn(x == null ? "Thêm vào hộp" : "Lưu", null, FILL, () -> {
                if (it.getText().toString().trim().isEmpty()) {
                    toast("Chưa chọn quà");
                    return;
                }
                JSONObject o = Api.o("box_id", id, "item_id", num(it, 0), "qty_min", num(q1, 1), "qty_max", num(q2, 1), "weight", num(w, 10), "rate", rt.getText().toString().trim(),
                        "hsd_days", hd.getText().toString().trim(), "perm_rate", dbl(pr, 0), "pity", num(ph, 0), "perm_pity", num(pp, 0));
                if (x != null) {
                    put(o, "id", x.optInt("id"));
                }
                act("box/save", o, "Đã lưu, hộp quà đã nạp lại", r -> {
                    dg[0].dismiss();
                    load();
                });
            });
            if (x == null) {
                btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), save);
            } else {
                btns(b, btn("Xoá", null, DANGER, () -> confirm("Xoá dòng quà?", name(x) + " sẽ bị bỏ khỏi hộp.", "Xoá", true, () -> act("box/delete", Api.o("id", x.optInt("id")), "Đã xoá", r -> {
                    closeAll();
                    load();
                }))), save);
            }
            dg[0] = sheet(x == null ? "Thêm quà" : "Sửa dòng quà #" + x.optInt("id"), b, true);
        }
    }

    // ---------------------------------------------------------------- cửa hàng

    static final String[] SELL = {"Vàng", "Ngọc", "Hồng ngọc", "Thỏi vàng", "Item"};
    static JSONArray NPCS;

    static String npcName(int id) {
        for (int i = 0; NPCS != null && i < NPCS.length(); i++) {
            if (NPCS.optJSONObject(i).optInt("id") == id) {
                return NPCS.optJSONObject(i).optString("name");
            }
        }
        return "NPC " + id;
    }

    static int npcAvatar(int id) {
        for (int i = 0; NPCS != null && i < NPCS.length(); i++) {
            if (NPCS.optJSONObject(i).optInt("id") == id) {
                return NPCS.optJSONObject(i).optInt("avatar", -1);
            }
        }
        return -1;
    }

    static final class Shops extends Sys.Local {
        Shops() {
            super("Cửa hàng");
        }

        @Override
        String sub() {
            return "Lưu là nạp lại shop ngay";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("tool", "Nạp lại shop từ DB", () -> act("shop/reload", new JSONObject(), "Đã nạp lại cửa hàng", null)));
        }

        @Override
        String hint() {
            return "Shop, tab hoặc NPC";
        }

        @Override
        String path() {
            return "shops";
        }

        @Override
        void build(LinearLayout m) {
            if (NPCS == null) {
                get("npcs", r -> {
                    NPCS = (JSONArray) r;
                    draw();
                });
            }
            super.build(m);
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
            return has(x.optString("tag_name"), x.optString("tab_name").replace("<>", " "), npcName(x.optInt("npc_id")), String.valueOf(x.optInt("npc_id")));
        }

        @Override
        View item(final JSONObject x) {
            return li(av(npcAvatar(x.optInt("npc_id")), "store", 44), x.optString("tab_name").replace("<>", " "), x.optString("tag_name") + " · " + npcName(x.optInt("npc_id")) + " · " + x.optInt("n") + " món", chev(),
                    () -> a.open(new ShopTab(x)));
        }
    }

    static final class ShopTab extends Screen {
        final JSONObject t;
        final int tab;
        LinearLayout lst;
        TextView info;

        ShopTab(JSONObject t) {
            super("more", t.optString("tab_name").replace("<>", " "), true);
            this.t = t;
            tab = t.optInt("tab_id");
        }

        @Override
        String sub() {
            return t.optString("tag_name") + " · " + npcName(t.optInt("npc_id"));
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Thêm món", () -> itemPicker(it -> edit(Api.o("id", 0, "temp_id", it.optInt("id"), "name", it.optString("name"), "icon_id", it.optInt("icon", -1), "cost", 1, "type_sell", 0, "is_sell", true, "is_new", false)))));
        }

        @Override
        void build(LinearLayout m) {
            info = sec(m, "");
            lst = list(S1);
            m.addView(lst);
            load();
        }

        void load() {
            lst.removeAllViews();
            lst.addView(skeleton(5));
            get("shop/items?tab=" + tab, lst, r -> {
                JSONArray l = (JSONArray) r;
                lst.removeAllViews();
                int sell = 0;
                for (int i = 0; i < l.length(); i++) {
                    final JSONObject x = l.getJSONObject(i);
                    boolean on = Players.Player.flag(x, "is_sell");
                    sell += on ? 1 : 0;
                    View right = !on ? tag("ẩn", 0) : Players.Player.flag(x, "is_new") ? tag("mới", 3) : chev();
                    lst.addView(li(av(x.optInt("icon_id", -1), "box", 44), x.optString("name", "#" + x.optInt("temp_id")), sh(x.optDouble("cost")) + " " + sell(x.optInt("type_sell")) + " · #" + x.optInt("temp_id"), right, () -> edit(x)));
                }
                info.setText(l.length() + " món · " + sell + " đang bán");
                if (l.length() == 0) {
                    lst.addView(empty("Tab trống, bấm + để thêm"));
                }
            });
        }

        static String sell(int k) {
            return k >= 0 && k < SELL.length ? SELL[k] : "?";
        }

        void edit(final JSONObject x) {
            LinearLayout b = col();
            final int[] temp = {x.optInt("temp_id")};
            final LinearLayout head = col();
            b.addView(head);
            final TextView desc = text("", 12.5f, SUB, false);
            final Runnable drawHead = new Runnable() {
                public void run() {
                    head.removeAllViews();
                    LinearLayout h = li(av(x.optInt("icon_id", -1), "box", 48), x.optString("name"), "Vật phẩm #" + temp[0], btn("Đổi", null, OUT, () -> itemPicker(it -> {
                        temp[0] = it.optInt("id");
                        put(x, "name", it.optString("name"));
                        put(x, "icon_id", it.optInt("icon", -1));
                        run();
                    })), null);
                    h.setPadding(0, 0, 0, 0);
                    head.addView(h);
                    desc.setText("");
                    Api.call("item?id=" + temp[0], null, r -> {
                        JSONObject i = (JSONObject) r;
                        StringBuilder sb = new StringBuilder(i.optString("desc"));
                        JSONArray o = i.optJSONArray("options");
                        for (int k = 0; o != null && k < o.length(); k++) {
                            sb.append(sb.length() > 0 ? "\n" : "").append(o.getJSONObject(k).optString("text"));
                        }
                        desc.setText(sb);
                    }, null);
                }
            };
            drawHead.run();
            add(b, desc, 8);
            LinearLayout[] r1 = two(b);
            final EditText cost = field(r1[0], "Giá", String.valueOf(x.optLong("cost")), null, NUM);
            String[][] so = new String[SELL.length][];
            for (int i = 0; i < SELL.length; i++) {
                so[i] = new String[]{String.valueOf(i), SELL[i]};
            }
            final TextView ty = select(r1[1], "Loại tiền", "Loại tiền", so, String.valueOf(x.optInt("type_sell")), k -> {
            });
            LinearLayout[] r2 = two(b);
            final TextView on = select(r2[0], "Đang bán", "Đang bán", new String[][]{{"1", "Có"}, {"0", "Ẩn"}}, Players.Player.flag(x, "is_sell") ? "1" : "0", k -> {
            });
            final TextView nw = select(r2[1], "Nhãn mới", "Nhãn mới", new String[][]{{"0", "Không"}, {"1", "Có"}}, Players.Player.flag(x, "is_new") ? "1" : "0", k -> {
            });
            final Dialog[] dg = new Dialog[1];
            LinearLayout save = btn(x.optInt("id") == 0 ? "Thêm vào shop" : "Lưu", null, FILL, () -> act("shop/save", Api.o("id", x.optInt("id"), "tab_id", tab, "temp_id", temp[0], "cost", num(cost, 0),
                    "type_sell", Integer.parseInt((String) ty.getTag()), "is_sell", Integer.parseInt((String) on.getTag()), "is_new", Integer.parseInt((String) nw.getTag())), "Đã lưu và nạp lại shop", r -> {
                dg[0].dismiss();
                load();
            }));
            if (x.optInt("id") == 0) {
                btns(b, btn("Huỷ", null, OUT, () -> dg[0].dismiss()), save);
            } else {
                btns(b, btn("Xoá khỏi shop", null, DANGER, () -> confirm("Xoá món này?", x.optString("name") + " sẽ bị bỏ khỏi tab.", "Xoá", true, () -> act("shop/delete", Api.o("id", x.optInt("id")), "Đã xoá", r -> {
                    closeAll();
                    load();
                }))), save);
            }
            dg[0] = sheet(x.optInt("id") == 0 ? "Món mới" : "Món #" + x.optInt("id"), b, true);
        }
    }

    // ---------------------------------------------------------------- ký gửi

    static String kgPrice(JSONObject x) {
        return x.optLong("gold") > 0 ? sh(x.optDouble("gold")) + " vàng" : x.optLong("gem") > 0 ? fmt(x.optLong("gem")) + " ngọc" : "—";
    }

    static final class Kygui extends Paged {
        Kygui() {
            super("more", "Ký gửi", true, "kygui/page", "món", "Tên vật phẩm, người bán hoặc ID", "state", "");
        }

        @Override
        String sub() {
            return "Theo lần lưu gần nhất của máy chủ";
        }

        @Override
        void filters(LinearLayout m) {
            chips(m, new String[][]{{"", "Tất cả"}, {"0", "Đang bán"}, {"1", "Đã bán"}}, v("state"), k -> set("state", k)).setPadding(0, dp(10), 0, 0);
        }

        @Override
        View item(final JSONObject x) {
            boolean sold = Players.Player.flag(x, "isBuy");
            return li(av(x.optInt("icon_id", -1), "box", 44), x.optString("name", "#" + x.optInt("item_id")), "x" + fmt(x.optLong("quantity")) + " · " + kgPrice(x) + " · " + x.optString("player", "#" + x.optInt("player_id")),
                    sold ? tag("đã bán", 2) : chev(), () -> opts(() -> open(x)));
        }

        void open(final JSONObject x) {
            LinearLayout b = col();
            LinearLayout h = li(av(x.optInt("icon_id", -1), "box", 52), x.optString("name", "—"), "#" + x.optInt("item_id") + " · ký gửi #" + x.optInt("id"),
                    Players.Player.flag(x, "isBuy") ? tag("đã bán", 2) : tag("đang bán", 1), null);
            h.setPadding(0, 0, 0, 0);
            b.addView(h);
            LinearLayout c = card();
            kv(c, "Số lượng", fmt(x.optLong("quantity")));
            kv(c, "Giá", kgPrice(x));
            kv(c, "Tab", String.valueOf(x.optInt("tab")));
            kv(c, "Người bán", x.optString("player", "—") + " #" + x.optInt("player_id"));
            if (x.optInt("isUpTop") > 0) {
                kv(c, "Đẩy lên đầu", "có");
            }
            add(b, c, 12);
            JSONArray op;
            try {
                op = new JSONArray(x.optString("itemOption", "[]"));
            } catch (Exception e) {
                op = new JSONArray();
            }
            sec(b, "Chỉ số (" + op.length() + ")");
            LinearLayout ol = list(S2);
            for (int i = 0; i < op.length(); i++) {
                JSONObject o = op.optJSONObject(i);
                ol.addView(li(null, optName(o.optInt("id")).replace("#", fmt(o.optLong("param"))), "Mã " + o.optInt("id"), null, null));
            }
            if (op.length() == 0) {
                ol.addView(empty("Không có chỉ số"));
            }
            b.addView(ol);
            sec(b, "Món khác của người này");
            final LinearLayout other = list(S2);
            other.addView(skeleton(2));
            b.addView(other);
            btns(b, btn("Mở hồ sơ người bán", "users", TONAL, () -> {
                closeAll();
                a.open(new Players.Player(x.optInt("player_id")));
            }));
            sheet("Món ký gửi", b, true);
            if (x.optString("player").isEmpty()) {
                other.removeAllViews();
                other.addView(empty("Không rõ người bán"));
                return;
            }
            Api.call("kygui/page?" + Api.q("q", x.optString("player"), "size", "50", "page", "1"), null, r -> {
                other.removeAllViews();
                JSONArray rows = ((JSONObject) r).optJSONArray("rows");
                for (int i = 0; rows != null && i < rows.length(); i++) {
                    final JSONObject y = rows.getJSONObject(i);
                    if (y.optInt("player_id") == x.optInt("player_id") && y.optInt("id") != x.optInt("id")) {
                        other.addView(li(av(y.optInt("icon_id", -1), "box", 40), y.optString("name", "#" + y.optInt("item_id")), "x" + fmt(y.optLong("quantity")) + " · " + kgPrice(y), null, () -> {
                            closeAll();
                            open(y);
                        }));
                    }
                }
                if (other.getChildCount() == 0) {
                    other.addView(empty("Không có món nào khác"));
                }
            }, m -> {
                other.removeAllViews();
                other.addView(empty(m));
            });
        }
    }

    // ---------------------------------------------------------------- đập đồ (Bà Hạt Mít)

    static final class Combine extends Screen {
        static final String[][] VIEW = {{"phale", "Pha lê hoá"}, {"nangcap", "Nâng cấp đồ"}, {"porata", "Porata"}};
        static final String[][] FN = {{"ratio", "Tỉ lệ thật %"}, {"fake", "Tỉ lệ báo %"}, {"gold", "Vàng"}, {"gem", "Ngọc"}, {"stone", "Đá / mảnh"}, {"stoneFail", "Mất khi xịt"}, {"drop", "Rớt cấp (1/0)"}};
        final LinkedHashMap<String, JSONObject> K = new LinkedHashMap<String, JSONObject>();
        String view = "phale";
        int mul = 100;
        LinearLayout tbl, sim;
        TextView mulT, simT;
        int lv, n;
        double gold, gem, stone;
        int tgt = 8;

        Combine() {
            super("more", "Đập đồ", true);
        }

        @Override
        String sub() {
            return "Pha lê, nâng cấp, Porata · lưu là áp ngay";
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout body = col();
            m.addView(body);
            body.addView(skeleton(4));
            get("combine/rates", body, r -> {
                JSONArray l = (JSONArray) r;
                K.clear();
                for (int i = 0; i < l.length(); i++) {
                    K.put(l.getJSONObject(i).optString("kind"), l.getJSONObject(i));
                }
                body.removeAllViews();
                chips(body, VIEW, view, k -> {
                    view = k;
                    tgt = "porata".equals(k) ? 2 : 8;
                    reset();
                    table();
                });
                sec(body, "Hệ số tỉ lệ");
                LinearLayout c = card();
                mulT = text("", 14, ON, true);
                c.addView(mulT);
                final android.widget.SeekBar sb = new android.widget.SeekBar(a);
                sb.setMax(29);
                sb.setProgress(mul / 10 - 1);
                add(c, sb, 8);
                LinearLayout pr = Ui.row();
                c.addView(pr);
                sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                    public void onProgressChanged(android.widget.SeekBar s, int p, boolean u) {
                        if (u) {
                            setMul((p + 1) * 10);
                        }
                    }

                    public void onStartTrackingTouch(android.widget.SeekBar s) {
                    }

                    public void onStopTrackingTouch(android.widget.SeekBar s) {
                    }
                });
                btns(c, btn("x0.5", null, OUT, () -> {
                    setMul(50);
                    sb.setProgress(4);
                }), btn("x1.0", null, OUT, () -> {
                    setMul(100);
                    sb.setProgress(9);
                }), btn("x2.0", null, OUT, () -> {
                    setMul(200);
                    sb.setProgress(19);
                }));
                add(c, text("Nhân mọi cột tỉ lệ thật (chưa lưu). Bấm Lưu tất cả để áp vào server.", 12, SUB, false), 8);
                body.addView(c);
                mulT.setText("Hệ số: " + mul + "%");
                tbl = col();
                body.addView(tbl);
                sec(body, "Chạy thử");
                LinearLayout sc = card();
                simT = text("", 14, ON, false);
                sc.addView(simT);
                btns(sc, btn("Đập 1 lần", null, TONAL, this::hit), btn("Lên đích", null, TONAL, this::go));
                btns(sc, btn("Monte-Carlo 500", null, OUT, () -> mc(500)), btn("Đặt lại", null, OUT, this::reset));
                sim = col();
                sc.addView(sim);
                body.addView(sc);
                btns(body, btn("Về số gốc", null, DANGER, () -> confirm("Về số gốc?", "Trả toàn bộ tỉ lệ / chi phí đập đồ về số gốc trong code.", "Về số gốc", true, () -> resetAll(0))),
                        btn("Lưu tất cả", null, FILL, () -> saveAll(0)));
                table();
                reset();
            });
        }

        void setMul(int k) {
            for (JSONObject kd : K.values()) {
                JSONArray rows = kd.optJSONArray("rows");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject r = rows.optJSONObject(i);
                    double base = r.has("_base") ? r.optDouble("_base") : r.optDouble("ratio") * 100 / mul;
                    put(r, "_base", base);
                    put(r, "ratio", Math.min(100, Math.round(base * k / 100 * 10000) / 10000.0));
                }
            }
            mul = k;
            mulT.setText("Hệ số: " + k + "%");
            table();
        }

        String[] kinds() {
            return "porata".equals(view) ? new String[]{"bongtai2", "bongtai3"} : new String[]{view};
        }

        void table() {
            tbl.removeAllViews();
            sec(tbl, "Bảng tỉ lệ");
            for (String kind : kinds()) {
                JSONObject kd = K.get(kind);
                if (kd == null) {
                    continue;
                }
                JSONArray fields = kd.optJSONArray("fields"), rows = kd.optJSONArray("rows");
                for (int i = 0; i < rows.length(); i++) {
                    final JSONObject r = rows.optJSONObject(i);
                    LinearLayout c = card();
                    String lbl = "phale".equals(kind) ? (r.optInt("lv") + 1) + " sao" : "nangcap".equals(kind) ? "Cấp +" + (r.optInt("lv") + 1) : "Porata cấp " + ("bongtai2".equals(kind) ? 2 : 3);
                    c.addView(text(lbl, 15, ON, true));
                    LinearLayout[] q = null;
                    for (int f = 0; f < fields.length(); f++) {
                        if (f % 2 == 0) {
                            q = two(c);
                        }
                        final String fk = fields.optString(f);
                        double v = r.optDouble(fk), d = r.optDouble(fk + "Def");
                        final EditText e = field(q[f % 2], fname(fk) + (v != d ? " · gốc " + plain(d) : ""), plain(v), null, android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                        if (v != d) {
                            e.setTextColor(WARN);
                        }
                        onText(e, () -> {
                            put(r, fk, dbl(e, 0));
                            if ("ratio".equals(fk)) {
                                r.remove("_base");
                            }
                        });
                    }
                    add(tbl, c, tbl.getChildCount() <= 1 ? 0 : 10);
                }
            }
            add(tbl, text("Tỉ lệ thật dùng để tung; tỉ lệ báo là số Bà Hạt Mít nói với người chơi. Rớt cấp = 1: đập xịt thì đồ tụt 1 cấp (trừ khi bỏ đá bảo vệ). Pha lê 9 → 10 sao trả bằng ngọc bất kỳ.", 12, SUB, false), 10).setPadding(dp(4), 0, dp(4), 0);
        }

        static String fname(String k) {
            for (String[] f : FN) {
                if (f[0].equals(k)) {
                    return f[1];
                }
            }
            return k;
        }

        /** Các bước của bảng đang xem: [kind, lv]. */
        ArrayList<JSONObject> steps() {
            ArrayList<JSONObject> l = new ArrayList<JSONObject>();
            for (String kind : kinds()) {
                JSONObject kd = K.get(kind);
                JSONArray rows = kd == null ? null : kd.optJSONArray("rows");
                for (int i = 0; rows != null && i < rows.length(); i++) {
                    JSONObject r = rows.optJSONObject(i);
                    put(r, "_kind", kind);
                    l.add(r);
                }
            }
            return l;
        }

        static double f(JSONObject r, String k) {
            return r.has(k) ? r.optDouble(k) : 0;
        }

        Boolean one(ArrayList<JSONObject> S, Random rd) {
            if (lv >= S.size()) {
                return null;
            }
            JSONObject s = S.get(lv);
            boolean ok = rd.nextDouble() * 100 < f(s, "ratio");
            n++;
            gold += f(s, "gold");
            gem += f(s, "gem");
            stone += "nangcap".equals(view) ? f(s, "stone") : ok ? f(s, "stone") : f(s, "stoneFail");
            if (ok) {
                lv++;
            } else if ("nangcap".equals(view) && f(s, "drop") > 0 && lv > 0) {
                lv--;
            }
            return ok;
        }

        String lvName(int l) {
            return "phale".equals(view) ? l + " sao" : "nangcap".equals(view) ? "+" + l : "Porata cấp " + (l + 1);
        }

        void reset() {
            lv = n = 0;
            gold = gem = stone = 0;
            if (sim != null) {
                sim.removeAllViews();
                status("Sẵn sàng trên đe, đích " + lvName(tgt) + ".");
            }
        }

        void status(String msg) {
            simT.setText(msg + "\nĐang ở " + lvName(lv) + " · " + fmt(n) + " lần đập · " + sh(gold) + " vàng · " + fmt(gem) + " ngọc · " + fmt(stone) + ("porata".equals(view) ? " mảnh" : " đá"));
        }

        void hit() {
            ArrayList<JSONObject> S = steps();
            int from = lv;
            Boolean ok = one(S, new Random());
            status(ok == null ? "Đã tối đa, bấm Đặt lại." : ok ? "THÀNH CÔNG lên " + lvName(lv) : "THẤT BẠI" + (lv < from ? " · rớt 1 cấp" : ""));
        }

        boolean zero(ArrayList<JSONObject> S, int to) {
            for (int i = 0; i < Math.min(to, S.size()); i++) {
                if (!(f(S.get(i), "ratio") > 0)) {
                    toast("Có cấp tỉ lệ 0%: không bao giờ lên được");
                    return true;
                }
            }
            return false;
        }

        void go() {
            ArrayList<JSONObject> S = steps();
            int to = Math.min(tgt, S.size());
            if (zero(S, to)) {
                return;
            }
            Random rd = new Random();
            int n0 = n;
            while (lv < to && n - n0 < 2000000) {
                one(S, rd);
            }
            status("Lên " + lvName(lv) + " sau " + fmt(n - n0) + " lần.");
        }

        void mc(int N) {
            ArrayList<JSONObject> S = steps();
            int to = Math.min(tgt, S.size());
            if (zero(S, to)) {
                return;
            }
            Random rd = new Random();
            int[] save = {lv, n};
            double[] sv = {gold, gem, stone};
            long[] ns = new long[N];
            double sg = 0, sm = 0, ss = 0;
            long t0 = System.currentTimeMillis();
            int runs = 0;
            for (; runs < N && System.currentTimeMillis() - t0 < 4000; runs++) {
                lv = n = 0;
                gold = gem = stone = 0;
                while (lv < to && n < 2000000) {
                    one(S, rd);
                }
                ns[runs] = n;
                sg += gold;
                sm += gem;
                ss += stone;
            }
            lv = save[0];
            n = save[1];
            gold = sv[0];
            gem = sv[1];
            stone = sv[2];
            long[] sorted = java.util.Arrays.copyOf(ns, runs);
            java.util.Arrays.sort(sorted);
            long sum = 0;
            for (long v : sorted) {
                sum += v;
            }
            sim.removeAllViews();
            LinearLayout gh = add(sim, col(), 10);
            grid(gh, 2, stat("Số lần đập TB", sh(sum / Math.max(1, runs)), "trung vị " + fmt(sorted[runs / 2]) + " · 90% ≤ " + fmt(sorted[Math.min(runs - 1, runs * 9 / 10)])),
                    stat("Vàng TB", sh(sg / runs), null), stat("Ngọc TB", fmt(Math.round(sm / runs)), null), stat("porata".equals(view) ? "Mảnh TB" : "Đá TB", fmt(Math.round(ss / runs)), null));
            add(sim, text("Monte-Carlo " + runs + " lượt: " + lvName(0) + " → " + lvName(to) + " theo số đang nhập" + (mul != 100 ? " (hệ số " + mul + "%)" : "") + ".", 12, SUB, false), 8);
        }

        void saveAll(final int i) {
            final String[] ks = K.keySet().toArray(new String[0]);
            if (i >= ks.length) {
                toast("Đã lưu tất cả, áp vào server ngay");
                a.reload();
                return;
            }
            JSONObject kd = K.get(ks[i]);
            JSONArray fields = kd.optJSONArray("fields"), rows = kd.optJSONArray("rows"), out = new JSONArray();
            for (int r = 0; r < rows.length(); r++) {
                JSONObject o = Api.o("lv", rows.optJSONObject(r).optInt("lv"));
                for (int f = 0; f < fields.length(); f++) {
                    put(o, fields.optString(f), rows.optJSONObject(r).optDouble(fields.optString(f)));
                }
                out.put(o);
            }
            Api.call("combine/rates/save", Api.o("kind", ks[i], "rows", out), r -> saveAll(i + 1), null);
        }

        void resetAll(final int i) {
            final String[] ks = K.keySet().toArray(new String[0]);
            if (i >= ks.length) {
                toast("Đã về số gốc");
                a.reload();
                return;
            }
            Api.call("combine/rates/reset", Api.o("kind", ks[i]), r -> resetAll(i + 1), null);
        }
    }

    static String plain(double d) {
        return new java.math.BigDecimal(d).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
