package vn.nro.panel;

import android.app.Dialog;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static vn.nro.panel.Ui.*;

/** Nhóm Thế giới: bản đồ & NPC, quái & rơi đồ, Ngọc Rồng Sao Đen, đua top, cửa hàng sự kiện, mùa VIP, KOL, sửa boss, thưởng boss. */
final class World {
    private World() {
    }

    static final String[] PLANET = {"Trái Đất", "Namếc", "Xayda"};

    static String planet(int p) {
        return p >= 0 && p < PLANET.length ? PLANET[p] : "Khác";
    }

    static JSONArray MAPS;

    static String mapName(int id) {
        for (int i = 0; MAPS != null && i < MAPS.length(); i++) {
            if (MAPS.optJSONObject(i).optInt("id") == id) {
                return MAPS.optJSONObject(i).optString("name");
            }
        }
        return "";
    }

    static void npcs(final Runnable then) {
        if (Content.NPCS != null) {
            then.run();
            return;
        }
        Api.call("npcs", null, r -> {
            Content.NPCS = (JSONArray) r;
            then.run();
        }, Ui::toast);
    }

    /** Ô hình quái nhỏ (khung 0). */
    static Stage mobIcon(final int id, int size) {
        Stage s = new Stage(a, 44, 44, 500, (c, t, w, h) -> Stage.mobFrame(c, id, 0, 22, 41));
        s.bg = S2;
        s.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return s;
    }

    /** Khoảng cách giữa các nút trong hàng cuộn ngang. */
    static void gap(LinearLayout r) {
        for (int i = 0; i < r.getChildCount() - 1; i++) {
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(H, H);
            l.rightMargin = dp(8);
            r.getChildAt(i).setLayoutParams(l);
        }
    }

    static final Paint LBL = new Paint(Paint.ANTI_ALIAS_FLAG);

    static void label(Canvas c, String s, float x, float y, int col) {
        LBL.setTextSize(11);
        LBL.setFakeBoldText(true);
        LBL.setTextAlign(Paint.Align.CENTER);
        LBL.setStyle(Paint.Style.STROKE);
        LBL.setStrokeWidth(3);
        LBL.setColor(0xaa000000);
        c.drawText(s, x, y, LBL);
        LBL.setStyle(Paint.Style.FILL);
        LBL.setColor(col);
        c.drawText(s, x, y, LBL);
    }

    /** Giá trị ô ngày ("" khi chưa chọn). */
    static String day(TextView t) {
        String s = t.getText().toString().trim();
        return s.equals("—") ? "" : s;
    }

    static String pct(double v) {
        if (v >= 1) {
            return Content.plain(Math.round(v * 100) / 100.0) + "%";
        }
        if (v >= 0.01) {
            return Content.plain(Math.round(v * 10000) / 10000.0) + "%";
        }
        return v > 0 ? new java.math.BigDecimal(v).round(new java.math.MathContext(3)).stripTrailingZeros().toPlainString() + "%" : "0%";
    }

    // ---------------------------------------------------------------- bản đồ & NPC

    static final class Maps extends Sys.Local {
        int pl = -1;
        boolean online;

        Maps() {
            super("Bản đồ & NPC");
        }

        @Override
        String hint() {
            return "Tên hoặc ID bản đồ";
        }

        @Override
        String path() {
            return "maps";
        }

        @Override
        void fill(Object r) throws Exception {
            MAPS = (JSONArray) r;
            for (int i = 0; i < MAPS.length(); i++) {
                items.add(MAPS.getJSONObject(i));
            }
        }

        @Override
        void top(LinearLayout m) {
            String[][] o = {{"-1", "Tất cả"}, {"0", PLANET[0]}, {"1", PLANET[1]}, {"2", PLANET[2]}};
            chips(m, o, String.valueOf(pl), k -> {
                pl = Integer.parseInt(k);
                draw();
            });
            final CheckBox cb = check(m, "Chỉ bản đồ đang có người", online);
            cb.setOnCheckedChangeListener((v, on) -> {
                online = on;
                draw();
            });
        }

        @Override
        boolean match(JSONObject x) {
            return (pl < 0 || x.optInt("planet_id") == pl) && (!online || x.optInt("online") > 0) && (q.isEmpty() || String.valueOf(x.optInt("id")).equals(q) || has(x.optString("name")));
        }

        @Override
        View item(final JSONObject x) {
            final boolean ok = x.optBoolean("loaded");
            return li(lead("map"), x.optString("name"), "#" + x.optInt("id") + " · " + planet(x.optInt("planet_id")) + " · " + x.optInt("zones") + " khu · " + x.optInt("npcCount") + " NPC" + (ok ? "" : " · chưa tải"),
                    x.optInt("online") > 0 ? tag(fmt(x.optInt("online")) + " người", 1) : chev(), () -> {
                        if (ok) {
                            a.open(new MapView(x.optInt("id"), x.optString("name")));
                        } else {
                            toast("Bản đồ chưa tải");
                        }
                    });
        }
    }

    static final class MapView extends Screen {
        final int id;
        JSONObject m;
        int top;
        float[] pick;
        int hl = -1;
        boolean fit = true;
        Stage st;
        HorizontalScrollView hs;
        TextView pos;
        EditText nx, ny;
        LinearLayout body;

        MapView(int id, String name) {
            super("more", name, true);
            this.id = id;
        }

        @Override
        String sub() {
            return "Bấm lên hình để lấy toạ độ";
        }

        @Override
        void build(LinearLayout root) {
            body = col();
            root.addView(body);
            body.addView(skeleton(4));
            npcs(this::load);
        }

        void load() {
            get("map?id=" + id, body, r -> {
                m = (JSONObject) r;
                if (MAPS == null) {
                    get("maps", x -> MAPS = (JSONArray) x);
                }
                JSONArray tl = m.optJSONArray("tiles");
                int w = m.optInt("tmw"), h = m.optInt("tmh"), t = 0;
                for (; t < h; t++) {
                    boolean any = false;
                    for (int x = 1; x < w - 1 && !any; x++) { // bỏ cột viền: nhiều map có tường dựng từ hàng 0
                        any = tl.optInt(t * w + x) != 0;
                    }
                    if (any) {
                        break;
                    }
                }
                top = Math.max(0, Math.min(t, h) - 5);
                pick = null;
                hl = -1;
                if (MOBS == null) {
                    Api.call("mobs", null, x -> {
                        MOBS = (JSONArray) x;
                        show();
                    }, e -> show());
                } else {
                    show();
                }
            });
        }

        void show() {
            body.removeAllViews();
            LinearLayout c = card();
            kv(c, "ID", String.valueOf(m.optInt("id")));
            kv(c, "Hành tinh", planet(m.optInt("planet")));
            kv(c, "Số khu", String.valueOf(m.optInt("zones")));
            kv(c, "Rộng × cao", fmt(m.optInt("tmw") * 24) + " × " + fmt(m.optInt("tmh") * 24) + " px");
            body.addView(c);
            sec(body, "Hình bản đồ");
            final float lw = m.optInt("tmw") * 24, lh = (m.optInt("tmh") - top) * 24;
            st = new Stage(a, lw, lh, 400, this::paint);
            hs = new HorizontalScrollView(a);
            hs.addView(st);
            body.addView(hs);
            fit(lw);
            st.setOnTouchListener((v, e) -> {
                if (e.getAction() == MotionEvent.ACTION_UP && e.getEventTime() - e.getDownTime() < 400) {
                    float k = lw / v.getWidth();
                    pick = new float[]{Math.round(e.getX() * k), Math.round(e.getY() * k) + top * 24};
                    pos.setText("Đã chọn X " + (int) pick[0] + ", Y " + (int) pick[1]);
                    if (nx != null) {
                        nx.setText(String.valueOf((int) pick[0]));
                        ny.setText(String.valueOf((int) pick[1]));
                    }
                    st.invalidate();
                }
                return true;
            });
            chips(body, new String[][]{{"1", "Vừa khung"}, {"0", "Kích thước thật"}}, fit ? "1" : "0", k -> {
                fit = k.equals("1");
                fit(lw);
            });
            pos = add(body, text("Khung vàng là cổng chuyển map, quái lấy theo khu 0.", 12.5f, SUB, false), 6);
            pos.setPadding(dp(4), 0, dp(4), 0);

            final JSONArray np = m.optJSONArray("npcs");
            sec(body, "NPC trên bản đồ (" + np.length() + ")");
            LinearLayout l = list(S1);
            for (int i = 0; i < np.length(); i++) {
                final int k = i;
                final JSONObject n = np.optJSONObject(i);
                View rm = a.iconBtn("trash", "Xoá", () -> confirm("Xoá NPC?", "Xoá " + n.optString("name") + " khỏi bản đồ.", "Xoá", true,
                        () -> act("map/npc/remove", Api.o("mapId", id, "tempId", n.optInt("tempId"), "x", n.optInt("x"), "persist", persist), "Đã xoá NPC", r -> load())));
                l.addView(li(av(Content.npcAvatar(n.optInt("tempId")), "users", 44), n.optString("name"), "#" + n.optInt("tempId") + " · X " + n.optInt("x") + ", Y " + n.optInt("y"), rm, () -> {
                    hl = hl == k ? -1 : k;
                    st.invalidate();
                }));
            }
            if (np.length() == 0) {
                l.addView(empty("Chưa có NPC"));
            }
            body.addView(l);

            sec(body, "Đặt NPC");
            LinearLayout f = card();
            String[][] opts = new String[Content.NPCS.length()][];
            for (int i = 0; i < opts.length; i++) {
                JSONObject n = Content.NPCS.optJSONObject(i);
                opts[i] = new String[]{String.valueOf(n.optInt("id")), "#" + n.optInt("id") + " " + n.optString("name")};
            }
            final String[] npc = {opts.length > 0 ? opts[0][0] : "0"};
            select(f, "NPC", "Chọn NPC", opts, npc[0], k -> npc[0] = k);
            LinearLayout[] q = two(f);
            nx = field(q[0], "X", pick == null ? "" : String.valueOf((int) pick[0]), "trống = giữa", NUM);
            ny = field(q[1], "Y", pick == null ? "" : String.valueOf((int) pick[1]), "trống = mặt đất", NUM);
            final CheckBox ps = check(f, "Lưu vào database (bỏ chọn = chỉ đến khi khởi động lại)", persist);
            ps.setOnCheckedChangeListener((v, on) -> persist = on);
            add(f, btn("Đặt NPC", "plus", FILL, () -> act("map/npc/add", Api.o("mapId", id, "tempId", Integer.parseInt(npc[0]), "x", Ui.num(nx, 0), "y", Ui.num(ny, 0), "persist", persist), "Đã đặt NPC", r -> load())), 12);
            body.addView(f);

            JSONArray mobs = m.optJSONArray("mobs");
            LinkedHashMap<Integer, long[]> g = new LinkedHashMap<Integer, long[]>();
            for (int i = 0; i < mobs.length(); i++) {
                JSONObject x = mobs.optJSONObject(i);
                long[] k = g.get(x.optInt("tempId"));
                if (k == null) {
                    g.put(x.optInt("tempId"), k = new long[]{0, Long.MAX_VALUE, 0, x.optInt("level")});
                }
                k[0]++;
                k[1] = Math.min(k[1], x.optLong("hp"));
                k[2] = Math.max(k[2], x.optLong("hp"));
            }
            sec(body, "Quái khu 0 (" + mobs.length() + " con)");
            LinearLayout ml = list(S1);
            for (Map.Entry<Integer, long[]> e : g.entrySet()) {
                long[] k = e.getValue();
                ml.addView(li(mobIcon(e.getKey(), 44), Mobs.name(e.getKey()), "#" + e.getKey() + " · " + k[0] + " con · HP " + (k[1] == k[2] ? sh(k[2]) : sh(k[1]) + " – " + sh(k[2])) + " · cấp " + k[3], null, null));
            }
            if (g.isEmpty()) {
                ml.addView(empty("Không có quái"));
            }
            body.addView(ml);

            JSONArray wp = m.optJSONArray("waypoints");
            sec(body, "Cổng (" + wp.length() + ")");
            LinearLayout wl = list(S1);
            for (int i = 0; i < wp.length(); i++) {
                final JSONObject w = wp.optJSONObject(i);
                wl.addView(li(lead("swap"), w.optString("name"), "Đến #" + w.optInt("goMap") + " " + mapName(w.optInt("goMap")) + " · X " + w.optInt("minX") + "–" + w.optInt("maxX"), chev(),
                        () -> a.open(new MapView(w.optInt("goMap"), mapName(w.optInt("goMap")).isEmpty() ? w.optString("name") : mapName(w.optInt("goMap"))))));
            }
            if (wp.length() == 0) {
                wl.addView(empty("Không có cổng"));
            }
            body.addView(wl);
            add(body, text("NPC lưu trong database: " + m.optString("dbNpcs") + "\nNgười chơi đang ở bản đồ cần vào lại để thấy thay đổi.", 12, SUB, false), 10).setPadding(dp(4), 0, dp(4), 0);
        }

        boolean persist = true;

        void fit(float lw) {
            st.fixW = fit ? 0 : Math.round(lw * den);
            hs.setFillViewport(fit);
            st.requestLayout();
        }

        static final Paint SKY = new Paint();
        static final Paint LINE = new Paint(Paint.ANTI_ALIAS_FLAG);

        void paint(Canvas c, int t, float w, float h) {
            int[][] sky = {{0xff7ab8ec, 0xffcfe8fb}, {0xff6fc0e0, 0xffd6f2e6}, {0xffe7a46a, 0xfff8dcb0}};
            int p = m.optInt("planet");
            int[] s = p >= 0 && p < 3 ? sky[p] : new int[]{0xff5a6b8c, 0xffa9b6cc};
            SKY.setShader(new LinearGradient(0, 0, 0, h, s[0], s[1], Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, SKY);
            JSONArray tl = m.optJSONArray("tiles");
            int tw = m.optInt("tmw"), th = m.optInt("tmh"), tid = m.optInt("tileId");
            for (int y = top; y < th; y++) {
                for (int x = 0; x < tw; x++) {
                    int v = tl.optInt(y * tw + x);
                    if (v != 0) {
                        android.graphics.Bitmap b = Stage.img("tile/" + tid + "/" + v);
                        if (b != null) {
                            c.drawBitmap(b, null, new RectF(x * 24, (y - top) * 24, x * 24 + 24, (y - top) * 24 + 24), Stage.PX);
                        }
                    }
                }
            }
            c.save();
            c.translate(0, -top * 24);
            JSONArray wp = m.optJSONArray("waypoints");
            for (int i = 0; i < wp.length(); i++) {
                JSONObject o = wp.optJSONObject(i);
                RectF r = new RectF(o.optInt("minX"), o.optInt("minY") - 48, o.optInt("maxX"), o.optInt("maxY"));
                LINE.setStyle(Paint.Style.FILL);
                LINE.setColor(0x40ffd54a);
                c.drawRect(r, LINE);
                LINE.setStyle(Paint.Style.STROKE);
                LINE.setStrokeWidth(2);
                LINE.setColor(0xffffd54a);
                c.drawRect(r, LINE);
                String n = o.optString("name") + " →";
                LBL.setTextSize(11);
                float half = LBL.measureText(n) / 2 + 4;
                label(c, n, Math.min(w - half, Math.max(half, r.centerX())), o.optInt("minY") - 54, 0xffffd54a);
            }
            JSONArray mobs = m.optJSONArray("mobs");
            for (int i = 0; i < mobs.length(); i++) {
                JSONObject o = mobs.optJSONObject(i);
                Stage.mobFrame(c, o.optInt("tempId"), 0, o.optInt("x"), o.optInt("y"));
            }
            JSONArray np = m.optJSONArray("npcs");
            for (int i = 0; i < np.length(); i++) {
                JSONObject n = np.optJSONObject(i);
                int x = n.optInt("x"), y = n.optInt("y");
                if (n.has("head") && !n.isNull("head")) {
                    Stage.character(c, new int[]{n.optInt("head"), n.optInt("body"), n.optInt("leg")}, x, y);
                }
                if (i == hl) {
                    LINE.setStyle(Paint.Style.STROKE);
                    LINE.setStrokeWidth(2);
                    LINE.setColor(0xfff5a524);
                    c.drawRect(x - 22, y - 66, x + 22, y + 4, LINE);
                }
                label(c, n.optString("name"), x, y - 62, i == hl ? 0xfff5a524 : 0xffffffff);
            }
            if (pick != null) {
                LINE.setStyle(Paint.Style.STROKE);
                LINE.setStrokeWidth(2);
                LINE.setColor(0xffff3b6b);
                c.drawLine(pick[0] - 10, pick[1], pick[0] + 10, pick[1], LINE);
                c.drawLine(pick[0], pick[1] - 10, pick[0], pick[1] + 10, LINE);
            }
            c.restore();
        }
    }

    // ---------------------------------------------------------------- quái

    static final String[] MOBT = {"Đứng yên", "Đi bộ", "Nhảy", "Đi bộ", "Bay", "Bay"};
    static JSONArray MOBS;

    static final class Mobs extends Sys.Local {
        Mobs() {
            super("Quái");
        }

        static String name(int id) {
            for (int i = 0; MOBS != null && i < MOBS.length(); i++) {
                if (MOBS.optJSONObject(i).optInt("id") == id) {
                    return MOBS.optJSONObject(i).optString("name");
                }
            }
            return "Quái #" + id;
        }

        @Override
        String hint() {
            return "Tên hoặc ID quái";
        }

        @Override
        String path() {
            return "mobs";
        }

        @Override
        void fill(Object r) throws Exception {
            MOBS = (JSONArray) r;
            for (int i = 0; i < MOBS.length(); i++) {
                items.add(MOBS.getJSONObject(i));
            }
        }

        @Override
        void top(LinearLayout m) {
            LinearLayout l = list(S1);
            l.addView(li(lead("trophy"), "Rơi chung mọi quái", "Tỉ lệ rơi theo khu, sửa được", chev(), () -> a.open(new Drops())));
            m.addView(l);
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optInt("id") + " " + x.optString("name"));
        }

        static String type(int t) {
            return t >= 0 && t < MOBT.length ? MOBT[t] : "Kiểu " + t;
        }

        @Override
        View item(final JSONObject x) {
            return li(mobIcon(x.optInt("id"), 44), "#" + x.optInt("id") + " " + x.optString("name"), type(x.optInt("type")) + " · HP gốc " + sh(x.optLong("hp")), chev(),
                    () -> a.open(new Mob(x.optInt("id"), x.optString("name"))));
        }
    }

    static final class Mob extends Screen {
        final int id;
        boolean all;

        Mob(int id, String name) {
            super("more", name, true);
            this.id = id;
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout body = col();
            m.addView(body);
            body.addView(skeleton(4));
            get("mob/info?id=" + id, body, r -> {
                JSONObject x = (JSONObject) r;
                body.removeAllViews();
                Stage st = new Stage(a, 160, 70, 110, (c, t, w, h) -> {
                    int nf = Stage.mobFrames(id);
                    int f = nf == 0 ? 0 : all ? (t / 2) % nf : (t / 3) % Math.min(2, nf);
                    Stage.shadow(c, w / 2, h - 13);
                    Stage.mobFrame(c, id, f, w / 2, h - 14);
                });
                body.addView(st);
                chips(body, new String[][]{{"0", "Đứng (khung 0-1)"}, {"1", "Tất cả khung"}}, all ? "1" : "0", k -> all = k.equals("1"));
                LinearLayout c = card();
                kv(c, "ID", String.valueOf(x.optInt("id")));
                kv(c, "Kiểu di chuyển", x.optInt("type") + ": " + Mobs.type(x.optInt("type")));
                kv(c, "HP gốc", fmt(x.optLong("hp")));
                kv(c, "Tầm di chuyển", String.valueOf(x.optInt("range_move")));
                kv(c, "Tốc độ", String.valueOf(x.optInt("speed")));
                kv(c, "% sát thương", String.valueOf(x.optInt("percent_dame")));
                kv(c, "% tiềm năng", String.valueOf(x.optInt("percent_tiem_nang")));
                add(body, c, 12);
                add(body, text("HP thật của quái tính theo từng bản đồ (bên dưới); HP gốc chỉ là số trong mẫu quái gửi cho client.", 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
                JSONArray mp = x.optJSONArray("maps");
                sec(body, "Xuất hiện ở (" + mp.length() + " bản đồ)");
                LinearLayout l = list(S1);
                for (int i = 0; i < mp.length(); i++) {
                    final JSONObject o = mp.optJSONObject(i);
                    long a1 = o.optLong("hpMin"), b1 = o.optLong("hpMax");
                    l.addView(li(lead("map"), "#" + o.optInt("id") + " " + o.optString("name"), o.optInt("count") + " con · HP " + (a1 == b1 ? sh(b1) : sh(a1) + " – " + sh(b1)) + " · cấp " + o.optInt("level") + " · " + o.optInt("zones") + " khu", chev(),
                            () -> a.open(new MapView(o.optInt("id"), o.optString("name")))));
                }
                if (mp.length() == 0) {
                    l.addView(empty("Không có ở bản đồ thường (phó bản / sự kiện / gọi bằng code)"));
                }
                body.addView(l);
                final String nm = x.optString("name") + " - ";
                final LinearLayout dr = col();
                body.addView(dr);
                drops(false, () -> {
                    sec(dr, "Rơi đồ thực tế");
                    int n = 0;
                    for (int i = 0; i < DROPS.optJSONArray("mobs").length(); i++) {
                        JSONObject s = DROPS.optJSONArray("mobs").optJSONObject(i);
                        if (s.optString("name").startsWith(nm)) {
                            real(dr, s);
                            n++;
                        }
                    }
                    if (n == 0) {
                        dr.addView(empty("Chưa có số liệu rơi"));
                    }
                    add(dr, text("Tỉ lệ cài đặt là chung theo khu: sửa ở mục \"Rơi chung mọi quái\".", 12, SUB, false), 8).setPadding(dp(4), 0, dp(4), 0);
                });
            });
        }
    }

    // ---------------------------------------------------------------- rơi đồ (dùng chung cho quái và boss)

    static JSONObject DROPS;

    static void drops(boolean force, final Runnable then) {
        if (DROPS != null && !force) {
            then.run();
            return;
        }
        Api.call("drops", null, r -> {
            DROPS = (JSONObject) r;
            then.run();
        }, Ui::toast);
    }

    /** Số liệu đếm thật của một quái / boss. */
    static void real(LinearLayout p, JSONObject s) {
        add(p, text(s.optString("name") + " · " + fmt(s.optLong("kills")) + " lần chết", 12.5f, SUB, true), 10).setPadding(dp(4), 0, dp(4), dp(4));
        LinearLayout l = list(S1);
        JSONArray it = s.optJSONArray("items");
        for (int i = 0; it != null && i < it.length(); i++) {
            JSONObject x = it.optJSONObject(i);
            l.addView(li(av(x.optInt("icon", -1), "gift", 40), x.optString("name"), pct(x.optDouble("rate")) + " · " + fmt(x.optLong("times")) + " lần · " + fmt(x.optLong("qty")) + " cái", null, null));
        }
        if (it == null || it.length() == 0) {
            l.addView(empty("Chưa rơi gì"));
        }
        p.addView(l);
    }

    static String oneIn(double v) {
        return v > 0 ? "1 / " + fmt(Math.round(100 / v)) + " lần" : "không rơi";
    }

    /** Danh sách dòng tỉ lệ sửa được; bấm để sửa. */
    static void rates(LinearLayout p, ArrayList<JSONObject> rows, final Runnable after) {
        LinearLayout l = list(S1);
        for (final JSONObject x : rows) {
            boolean ch = x.optDouble("rate") != x.optDouble("def");
            l.addView(li(av(x.optInt("icon", -1), "gift", 44), x.optString("name"), pct(x.optDouble("rate")) + (x.optString("cond").isEmpty() ? "" : " · " + x.optString("cond")),
                    ch ? tag("đã chỉnh", 3) : chev(), () -> rateEdit(x, after)));
        }
        p.addView(l);
    }

    static void rateEdit(final JSONObject x, final Runnable after) {
        LinearLayout b = col();
        String where = x.optString("where").isEmpty() ? (x.optString("boss").isEmpty() ? "" : "Boss " + x.optString("boss") + " · ") : "Nơi rơi: " + x.optString("where") + " · ";
        b.addView(li(av(x.optInt("icon", -1), "gift", 48), x.optString("name"), where + "gốc " + pct(x.optDouble("def")), null, null));
        final EditText v = field(b, "Tỉ lệ (%)", Content.plain(x.optDouble("rate")), null, android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final TextView ex = add(b, text("", 12.5f, SUB, false), 8);
        final Runnable upd = () -> {
            double r = Content.dbl(v, 0);
            ex.setText(oneIn(r) + " · trung bình " + fmt(Math.round(r * 10)) + " lần / 1000 lần chết");
        };
        onText(v, upd);
        upd.run();
        final Dialog[] dg = new Dialog[1];
        final Api.Ok done = r -> {
            hideKeys(v);
            dg[0].dismiss();
            toast("Đã lưu tỉ lệ, có hiệu lực ngay");
            drops(true, after);
        };
        LinearLayout save = btn("Lưu", null, FILL, () -> Api.call("drops/set", Api.o("key", x.optString("key"), "rate", Content.dbl(v, 0)), done, Ui::toast));
        if (x.optDouble("rate") != x.optDouble("def")) {
            btns(b, btn("Về gốc", null, OUT, () -> Api.call("drops/set", Api.o("key", x.optString("key"), "rate", x.optDouble("def")), done, Ui::toast)), save);
        } else {
            add(b, save, 16);
        }
        dg[0] = sheet("Tỉ lệ rơi", b, false);
    }

    static final class Drops extends Screen {
        LinearLayout body;

        Drops() {
            super("more", "Rơi chung mọi quái", true);
        }

        @Override
        String sub() {
            return "Lưu là có hiệu lực ngay";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("trash", "Đặt lại số liệu đếm", () -> confirm("Đặt lại số liệu?", "Xoá số liệu đếm và đếm lại từ bây giờ.", "Đặt lại", true,
                    () -> act("drops/reset", new JSONObject(), "Đã đặt lại", r -> drops(true, this::draw)))));
        }

        @Override
        void build(LinearLayout m) {
            body = col();
            m.addView(body);
            body.addView(skeleton(4));
            drops(false, () -> Api.call("boss/edit/list", null, r -> {
                BOSSES = (JSONArray) r;
                draw();
            }, e -> draw()));
        }

        void draw() {
            body.removeAllViews();
            add(body, text("Tỉ lệ % mỗi lần quái chết, theo khu. Món ghi \"x may mắn\" thì tỉ lệ thật = tỉ lệ này x hệ số may mắn của người chơi (tối đa x3). Số liệu đếm thật mỗi lần quái / boss chết từ "
                    + new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.US).format(new java.util.Date(DROPS.optLong("since"))) + ", khởi động lại server là đếm lại.", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), 0);
            LinkedHashMap<String, ArrayList<JSONObject>> g = new LinkedHashMap<String, ArrayList<JSONObject>>();
            JSONArray rt = DROPS.optJSONArray("rates");
            for (int i = 0; i < rt.length(); i++) {
                JSONObject x = rt.optJSONObject(i);
                ArrayList<JSONObject> l = g.get(x.optString("where"));
                if (l == null) {
                    g.put(x.optString("where"), l = new ArrayList<JSONObject>());
                }
                l.add(x);
            }
            for (Map.Entry<String, ArrayList<JSONObject>> e : g.entrySet()) {
                sec(body, e.getKey());
                rates(body, e.getValue(), this::draw);
            }
            HashSet<String> known = new HashSet<String>();
            for (int i = 0; BOSSES != null && i < BOSSES.length(); i++) {
                known.add(BOSSES.optJSONObject(i).optString("name").trim().toLowerCase());
            }
            LinkedHashMap<String, ArrayList<JSONObject>> ob = new LinkedHashMap<String, ArrayList<JSONObject>>();
            JSONArray br = DROPS.optJSONArray("bossRates");
            for (int i = 0; i < br.length(); i++) {
                JSONObject x = br.optJSONObject(i);
                String b = x.optString("boss");
                if (known.contains(b.trim().toLowerCase())) {
                    continue;
                }
                ArrayList<JSONObject> l = ob.get(b);
                if (l == null) {
                    ob.put(b, l = new ArrayList<JSONObject>());
                }
                l.add(x);
            }
            if (!ob.isEmpty()) {
                sec(body, "Boss ngoài trang Sửa boss");
                add(body, text("Boss doanh trại, sự kiện… không có trong Sửa boss; boss còn lại xem rơi đồ trong Sửa boss.", 12, SUB, false), 0).setPadding(dp(4), 0, dp(4), dp(6));
                for (Map.Entry<String, ArrayList<JSONObject>> e : ob.entrySet()) {
                    add(body, text("Boss " + e.getKey(), 12.5f, SUB, true), 10).setPadding(dp(4), 0, dp(4), dp(4));
                    rates(body, e.getValue(), this::draw);
                }
            }
        }
    }

    static JSONArray BOSSES;

    // ---------------------------------------------------------------- sửa danh sách quà (dùng chung: sao đen, VIP, KOL)

    static final class Rw {
        boolean days, opts;
        int g0 = Integer.MIN_VALUE, g1;
        String gk = "max";

        boolean gem(JSONObject r) {
            return g0 != Integer.MIN_VALUE && (r.optInt("id") == g0 || r.optInt("id") == g1);
        }
    }

    static final java.util.HashMap<Integer, JSONObject> NAMES = More.Giftcode.NAMES;
    static final HashSet<Integer> NASK = new HashSet<Integer>();

    /** Tên + icon vật phẩm (tải items/page nếu chưa có), gọi redraw khi có. */
    static JSONObject item(final int id, final Runnable redraw) {
        JSONObject it = NAMES.get(id);
        if (it == null && id >= 0 && NASK.add(id)) {
            Api.call("items/page?" + Api.q("q", String.valueOf(id), "size", "10", "page", "1"), null, res -> {
                JSONArray rows = ((JSONObject) res).optJSONArray("rows");
                JSONObject f = Api.o("name", "#" + id + " (không có)", "icon", -1);
                for (int i = 0; rows != null && i < rows.length(); i++) {
                    if (rows.getJSONObject(i).optInt("id") == id) {
                        f = rows.getJSONObject(i);
                    }
                }
                NAMES.put(id, f);
                redraw.run();
            }, e -> NASK.remove(id));
        }
        return it;
    }

    static void rw(final LinearLayout box, final JSONArray list, final Rw cfg, final Runnable changed) {
        box.removeAllViews();
        final Runnable again = () -> {
            rw(box, list, cfg, changed);
            if (changed != null) {
                changed.run();
            }
        };
        final Runnable self = () -> rw(box, list, cfg, null);
        for (int i = 0; i < list.length(); i++) {
            final int k = i;
            final JSONObject r = list.optJSONObject(i);
            final int id = r.optInt("id");
            LinearLayout c = card();
            String nm, sub;
            View lead;
            if (cfg.gem(r)) {
                nm = id == cfg.g0 ? "Ngọc xanh ngẫu nhiên" : "Hồng ngọc ngẫu nhiên";
                sub = fmt(r.optLong("qty")) + " – " + fmt(r.optLong(cfg.gk, r.optLong("qty")));
                lead = lead("money");
            } else {
                JSONObject it = r.has("name") ? r : item(id, self);
                nm = !r.optString("label").isEmpty() ? r.optString("label") : it != null ? it.optString("name") : "#" + id;
                sub = "#" + id + " · bấm để đổi";
                lead = av(it != null ? it.optInt("icon", -1) : -1, "gift", 44);
            }
            LinearLayout h = li(lead, nm, sub, ((MainActivity) a).iconBtn("x", "Bỏ", () -> {
                list.remove(k);
                again.run();
            }), cfg.gem(r) ? null : () -> itemPicker(it -> {
                NAMES.put(it.optInt("id"), it);
                Content.put(r, "id", it.optInt("id"));
                r.remove("name");
                r.remove("label");
                again.run();
            }));
            h.setPadding(0, 0, 0, 0);
            c.addView(h);
            LinearLayout[] q = two(c);
            final EditText qe = field(q[0], cfg.gem(r) ? "Ít nhất" : "Số lượng", String.valueOf(r.optLong("qty", 1)), null, NUM);
            onText(qe, () -> {
                Content.put(r, "qty", Math.max(1, Ui.num(qe, 1)));
                if (changed != null) {
                    changed.run();
                }
            });
            final String k2 = cfg.gem(r) ? cfg.gk : cfg.days ? "days" : null;
            if (k2 != null) {
                final EditText de = field(q[1], cfg.gem(r) ? "Nhiều nhất" : "Hạn (ngày, 0 = vĩnh viễn)", String.valueOf(r.optLong(k2, cfg.gem(r) ? r.optLong("qty") : 0)), null, NUM);
                onText(de, () -> {
                    Content.put(r, k2, Ui.num(de, 0));
                    if (changed != null) {
                        changed.run();
                    }
                });
            }
            if (cfg.opts && !cfg.gem(r)) {
                JSONArray op = r.optJSONArray("opts");
                if (op == null) {
                    Content.put(r, "opts", op = new JSONArray());
                }
                final JSONArray ops = op;
                for (int j = 0; j < ops.length(); j++) {
                    final int jj = j;
                    final JSONArray o = ops.optJSONArray(j);
                    LinearLayout or = Ui.row();
                    TextView tn = text(Content.optName(o.optInt(0)).replace("#", "").replace("$", "").trim(), 13, ON, false);
                    tn.setLayoutParams(lp(0, H, 1));
                    or.addView(tn);
                    final EditText ov = input(null, NUM);
                    ov.setText(String.valueOf(o.optLong(1)));
                    ov.setLayoutParams(new LinearLayout.LayoutParams(dp(92), H));
                    onText(ov, () -> {
                        try {
                            o.put(1, Ui.num(ov, 0));
                        } catch (Exception ignored) {
                        }
                    });
                    or.addView(ov);
                    or.addView(((MainActivity) a).iconBtn("x", "Bỏ chỉ số", () -> {
                        ops.remove(jj);
                        self.run();
                    }));
                    add(c, or, 6);
                }
                LinearLayout pr = Ui.row();
                pr.addView(btn("+ Chỉ số", null, OUT, () -> Content.optPicker(id2 -> {
                    ops.put(new JSONArray().put(Integer.parseInt(id2)).put(0));
                    self.run();
                })));
                pr.addView(btn("Không GD", null, OUT, () -> {
                    ops.put(new JSONArray().put(30).put(0));
                    self.run();
                }));
                pr.addView(btn("Hạn 30 ngày", null, OUT, () -> {
                    ops.put(new JSONArray().put(93).put(30));
                    self.run();
                }));
                HorizontalScrollView hs = new HorizontalScrollView(a);
                hs.setHorizontalScrollBarEnabled(false);
                gap(pr);
                hs.addView(pr);
                add(c, hs, 8);
            }
            add(box, c, i == 0 ? 0 : 10);
        }
        if (list.length() == 0) {
            box.addView(empty("Chưa có quà"));
        }
        LinearLayout ft = Ui.row();
        ft.addView(btn("+ Vật phẩm", null, TONAL, () -> itemPicker(it -> {
            NAMES.put(it.optInt("id"), it);
            list.put(Api.o("id", it.optInt("id"), "qty", 1, "days", 0, "opts", new JSONArray()));
            again.run();
        })));
        if (cfg.g0 != Integer.MIN_VALUE) {
            ft.addView(btn("+ Ngọc xanh", null, TONAL, () -> {
                list.put(Api.o("id", cfg.g0, "qty", 10, cfg.gk, 50, "opts", new JSONArray()));
                again.run();
            }));
            ft.addView(btn("+ Hồng ngọc", null, TONAL, () -> {
                list.put(Api.o("id", cfg.g1, "qty", 10, cfg.gk, 50, "opts", new JSONArray()));
                again.run();
            }));
        }
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        gap(ft);
        hs.addView(ft);
        add(box, hs, 12);
    }

    // ---------------------------------------------------------------- Ngọc Rồng Sao Đen

    static final class Nrsd extends Paged {
        JSONObject sm;

        Nrsd() {
            super("more", "Ngọc Rồng Sao Đen", true, "nrsd/page", "trận", null, "star", "", "date", "", "tournament", "");
        }

        @Override
        String sub() {
            return "Giải đặc biệt và kết quả các trận";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Giải mới", () -> a.open(new Tour(null, this))));
        }

        @Override
        void top(final LinearLayout m) {
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(2));
            get("nrsd/summary", box, r -> {
                sm = (JSONObject) r;
                box.removeAllViews();
                grid(box, 3, stat("Hôm nay", fmt(sm.optLong("today")), "trận"), stat("7 ngày", fmt(sm.optLong("week")), "trận"), stat("Tổng", fmt(sm.optLong("total")), "trận"));
                sec(box, "Giải đặc biệt");
                LinearLayout l = list(S1);
                java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
                df.setTimeZone(java.util.TimeZone.getTimeZone("GMT+7"));
                String today = df.format(new java.util.Date());
                JSONArray T = sm.optJSONArray("tournaments");
                for (int i = 0; i < T.length(); i++) {
                    final JSONObject t = T.optJSONObject(i);
                    String d = t.optString("play_date");
                    d = d.length() > 10 ? d.substring(0, 10) : d;
                    int cmp = d.compareTo(today);
                    l.addView(li(lead("star"), t.optString("name"), d + " · " + (cmp == 0 ? "hôm nay" : cmp > 0 ? "sắp diễn ra" : "đã qua") + " · " + fmt(t.optInt("wins")) + " trận đã trao",
                            cmp == 0 ? tag("hôm nay", 1) : chev(), () -> a.open(new Tour(t, this))));
                }
                if (T.length() == 0) {
                    l.addView(empty("Chưa có giải, bấm + để thêm"));
                }
                box.addView(l);
                tops(box, "Bang thắng nhiều (30 ngày)", sm.optJSONArray("clans"), "Chưa có bang nào thắng");
                tops(box, "Người giữ ngọc thắng nhiều (30 ngày)", sm.optJSONArray("players"), "Chưa có ai thắng");
            });
            sec(m, "Kết quả các trận");
            final EditText[] qe = new EditText[1];
            qe[0] = search(m, "Tên người chơi hoặc bang", () -> set("q", qe[0].getText().toString().trim()));
            qe[0].setText(v("q"));
            results(m);
        }

        static void tops(LinearLayout p, String title, JSONArray l, String none) {
            sec(p, title);
            LinearLayout b = list(S1);
            for (int i = 0; l != null && i < l.length(); i++) {
                JSONObject x = l.optJSONObject(i);
                b.addView(li(null, (i + 1) + ". " + x.optString("name"), null, rt(fmt(x.optLong("n"))), null));
            }
            if (l == null || l.length() == 0) {
                b.addView(empty(none));
            }
            p.addView(b);
        }

        void results(LinearLayout m) {
            String[][] stars = new String[8][];
            stars[0] = new String[]{"", "Mọi viên"};
            for (int i = 1; i <= 7; i++) {
                stars[i] = new String[]{String.valueOf(i), i + " sao đen"};
            }
            String[][] days = new String[15][];
            days[0] = new String[]{"", "Mọi ngày"};
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("GMT+7"));
            for (int i = 0; i < 14; i++) {
                String d = f.format(new java.util.Date(System.currentTimeMillis() - i * 86400000L));
                days[i + 1] = new String[]{d, i == 0 ? "Hôm nay (" + d + ")" : d};
            }
            boolean found = v("date").isEmpty();
            for (String[] d : days) {
                found |= d[0].equals(v("date"));
            }
            if (!found) {
                String[][] d2 = java.util.Arrays.copyOf(days, days.length + 1);
                d2[days.length] = new String[]{v("date"), v("date")};
                days = d2;
            }
            LinearLayout[] q = two(m);
            select(q[0], null, "Viên ngọc", stars, v("star"), k -> set("star", k));
            select(q[1], null, "Ngày", days, v("date"), k -> set("date", k));
            chips(m, new String[][]{{"", "Mọi trận"}, {"1", "Chỉ trận có giải"}}, v("tournament"), k -> set("tournament", k));
        }

        @Override
        View item(final JSONObject x) {
            String at = x.optString("played_at");
            String s = x.optInt("star") + " sao đen · khu " + (x.optInt("zone_id") + 1) + " · " + (x.optString("clan_name").isEmpty() ? "không bang" : x.optString("clan_name")) + " · " + (at.length() > 19 ? at.substring(0, 19) : at);
            if (!x.optString("tournament").isEmpty()) {
                s += "\n" + x.optString("tournament") + (x.optString("reward").isEmpty() ? "" : ": " + x.optString("reward"));
            }
            return li(lead("star"), x.optString("player_name"), s, chev(), () -> a.open(new Players.Player(x.optInt("player_id"))));
        }
    }

    static final class Tour extends Screen {
        final JSONObject t;
        final Nrsd home;
        final JSONArray rw = new JSONArray();

        Tour(JSONObject t, Nrsd home) {
            super("more", t == null ? "Giải mới" : t.optString("name"), true);
            this.t = t;
            this.home = home;
            String s = t == null ? "2071:5,457:99,987:200" : t.optString("rewards");
            for (String p : s.split(",")) {
                String[] kv = p.trim().split("\\s*:\\s*");
                if (kv.length == 2 && kv[0].matches("\\d+") && kv[1].matches("\\d+")) {
                    rw.put(Api.o("id", Integer.parseInt(kv[0]), "qty", Long.parseLong(kv[1])));
                }
            }
            JSONArray its = t == null ? null : t.optJSONArray("items");
            for (int i = 0; its != null && i < its.length(); i++) {
                NAMES.put(its.optJSONObject(i).optInt("id"), its.optJSONObject(i));
            }
        }

        @Override
        void build(LinearLayout m) {
            LinearLayout c = card();
            final EditText nm = field(c, "Tên giải", t == null ? "Giải Ngọc Rồng Sao Đen Đặc Biệt" : t.optString("name"), null, Ui.TXT);
            String d = t == null ? "" : t.optString("play_date");
            final TextView dt = Events.dateField(c, "Ngày diễn ra", d.length() > 10 ? d.substring(0, 10) : d, false);
            m.addView(c);
            sec(m, "Phần thưởng");
            add(m, text("Mỗi người giữ ngọc thắng (mọi viên, mọi khu) trong ngày giải nhận đủ các món dưới vào hành trang.", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), dp(8));
            LinearLayout box = col();
            m.addView(box);
            rw(box, rw, new Rw(), null);
            LinearLayout save = btn(t == null ? "Thêm giải" : "Lưu", null, FILL, () -> {
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < rw.length(); i++) {
                    JSONObject r = rw.optJSONObject(i);
                    if (r.optInt("id") >= 0) {
                        s.append(s.length() == 0 ? "" : ",").append(r.optInt("id")).append(':').append(Math.max(1, r.optLong("qty", 1)));
                    }
                }
                Api.call("nrsd/tournament/save", Api.o("id", t == null ? 0 : t.optInt("id"), "name", nm.getText().toString().trim(), "play_date", day(dt), "rewards", s.toString()), r -> {
                    JSONObject o = (JSONObject) r;
                    if (o.has("ok") && !o.optBoolean("ok")) {
                        toast(o.optString("error", "Lỗi"));
                        return;
                    }
                    toast("Đã lưu giải");
                    a.onBackPressed();
                }, Ui::toast);
            });
            if (t == null) {
                add(m, save, 20);
            } else {
                btns(m, btn("Xoá", null, DANGER, () -> confirm("Xoá giải?", "Xoá " + t.optString("name") + ".", "Xoá", true,
                        () -> act("nrsd/tournament/delete", Api.o("id", t.optInt("id")), "Đã xoá", r -> a.onBackPressed()))), btn("Xem kết quả", null, OUT, () -> {
                    String d2 = t.optString("play_date");
                    home.f.put("date", d2.length() > 10 ? d2.substring(0, 10) : d2);
                    a.onBackPressed();
                }), save).setPadding(0, dp(12), 0, 0);
            }
        }
    }

    // ---------------------------------------------------------------- đua top sự kiện

    static final String[] CUR = {"", "Vàng", "Ngọc xanh", "Hồng ngọc"};

    static final class Tops extends Sys.Local {
        Tops() {
            super("Đua top sự kiện");
        }

        @Override
        String hint() {
            return "Tên bảng hoặc sự kiện";
        }

        @Override
        String path() {
            return "eventtops";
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
            add(m, text("Top chốt tự động khi hết sự kiện (cần ít nhất 10 điểm, quà nhận tại Chi Chi trong 7 ngày).", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), 0);
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optString("name"), x.optString("season"));
        }

        @Override
        View item(final JSONObject x) {
            return li(lead("trophy"), x.optString("name"), x.optString("season") + (x.optString("end").isEmpty() ? "" : " · hết " + x.optString("end")) + " · " + fmt(x.optInt("rewards")) + " dòng quà",
                    x.optBoolean("active") ? tag("đang chạy", 1) : chev(), () -> a.open(new Top(x)));
        }
    }

    static final class Top extends Screen {
        final JSONObject x;
        ArrayList<JSONObject> groups;

        Top(JSONObject x) {
            super("more", x.optString("name"), true);
            this.x = x;
        }

        @Override
        String sub() {
            return x.optString("season");
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("flag", "Chốt top ngay", () -> confirm("Chốt top?", "Chốt top " + x.optString("name") + " và phát quà ngay.", "Chốt top", true,
                    () -> act("season/cmd", Api.o("cmd", "chottop " + x.optInt("id")), null, r -> toast(((JSONObject) r).optString("result", "Đã chốt"))))));
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout box = col();
            m.addView(box);
            final LinearLayout tb = col();
            if (groups == null) {
                box.addView(skeleton(3));
                get("topreward?id=" + x.optInt("id"), box, r -> {
                    JSONArray l = (JSONArray) r;
                    groups = new ArrayList<JSONObject>();
                    for (int i = 0; i < l.length(); i++) {
                        JSONObject o = l.getJSONObject(i);
                        JSONObject g = null;
                        for (JSONObject q : groups) {
                            if (q.optInt("from") == o.optInt("rank_from") && q.optInt("to") == o.optInt("rank_to") && q.optLong("min") == o.optLong("min_point")) {
                                g = q;
                            }
                        }
                        if (g == null) {
                            groups.add(g = Api.o("from", o.optInt("rank_from"), "to", o.optInt("rank_to"), "min", o.optLong("min_point"), "items", new JSONArray()));
                        }
                        g.optJSONArray("items").put(Api.o("id", o.optInt("item_id"), "qty", o.optLong("qty"), "hsd", o.optString("hsd_days"), "name", o.optString("name"), "icon", o.optInt("icon", -1)));
                    }
                    draw(box);
                });
            } else {
                draw(box);
            }
            sec(m, "Top 100 hiện tại");
            m.addView(tb);
            tb.addView(skeleton(3));
            get("eventtop?id=" + x.optInt("id"), tb, r -> {
                JSONArray l = (JSONArray) r;
                tb.removeAllViews();
                LinearLayout b = list(S1);
                for (int i = 0; i < l.length(); i++) {
                    final JSONObject o = l.getJSONObject(i);
                    long p = o.optLong("points");
                    b.addView(li(null, (i + 1) + ". " + o.optString("name"), p >= 10 ? null : "chưa đủ 10 điểm", rt(fmt(p)), () -> a.open(new Players.Player(o.optInt("id")))));
                }
                if (l.length() == 0) {
                    b.addView(empty("Chưa ai có điểm"));
                }
                tb.addView(b);
            });
        }

        void draw(final LinearLayout box) {
            box.removeAllViews();
            add(box, text("Mỗi khối là 1 khung hạng (ví dụ 4 → 10). Hạn để trống = vĩnh viễn. Bấm Lưu để áp dụng ngay.", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), dp(8));
            final Runnable re = () -> draw(box);
            for (final JSONObject g : groups) {
                LinearLayout c = card();
                LinearLayout hr = Ui.row();
                TextView ht = text("Hạng " + g.optInt("from") + " → " + g.optInt("to"), 15, ON, true);
                ht.setLayoutParams(lp(0, H, 1));
                hr.addView(ht);
                hr.addView(((MainActivity) a).iconBtn("trash", "Xoá khung", () -> confirm("Xoá khung hạng?", "Xoá cả khung hạng này.", "Xoá", true, () -> {
                    groups.remove(g);
                    re.run();
                })));
                c.addView(hr);
                LinearLayout[] q = two(c);
                final EditText f1 = field(q[0], "Từ hạng", String.valueOf(g.optInt("from")), null, NUM);
                final EditText f2 = field(q[1], "Đến hạng", String.valueOf(g.optInt("to")), null, NUM);
                final EditText f3 = field(c, "Điểm tối thiểu", String.valueOf(g.optLong("min")), null, NUM);
                onText(f1, () -> Content.put(g, "from", (int) Ui.num(f1, 0)));
                onText(f2, () -> Content.put(g, "to", (int) Ui.num(f2, 0)));
                onText(f3, () -> Content.put(g, "min", Ui.num(f3, 0)));
                final JSONArray its = g.optJSONArray("items");
                for (int i = 0; i < its.length(); i++) {
                    final int k = i;
                    final JSONObject it = its.optJSONObject(i);
                    int id = it.optInt("id");
                    String nm = id < 0 ? (-id < CUR.length ? CUR[-id] : "?") : it.optString("name", "#" + id);
                    LinearLayout h = li(id < 0 ? lead("money") : av(it.optInt("icon", -1), "gift", 40), nm, id < 0 ? null : "#" + id + " · bấm để đổi", ((MainActivity) a).iconBtn("x", "Bỏ", () -> {
                        its.remove(k);
                        re.run();
                    }), id < 0 ? null : () -> itemPicker(o -> {
                        Content.put(it, "id", o.optInt("id"));
                        Content.put(it, "name", o.optString("name"));
                        Content.put(it, "icon", o.optInt("icon", -1));
                        re.run();
                    }));
                    h.setPadding(0, dp(6), 0, 0);
                    c.addView(h);
                    LinearLayout[] w = two(c);
                    final EditText qe = field(w[0], "Số lượng", String.valueOf(it.optLong("qty")), null, NUM);
                    final EditText he = field(w[1], "Hạn (ngày)", it.optString("hsd"), "vĩnh viễn", Ui.TXT);
                    onText(qe, () -> Content.put(it, "qty", Ui.num(qe, 0)));
                    onText(he, () -> Content.put(it, "hsd", he.getText().toString().trim()));
                }
                LinearLayout ar = Ui.row();
                ar.addView(btn("+ Vật phẩm", null, OUT, () -> itemPicker(o -> {
                    its.put(Api.o("id", o.optInt("id"), "qty", 1, "hsd", "", "name", o.optString("name"), "icon", o.optInt("icon", -1)));
                    re.run();
                })));
                for (int cu = 1; cu <= 3; cu++) {
                    final int id = -cu;
                    ar.addView(btn("+ " + CUR[cu], null, OUT, () -> {
                        its.put(Api.o("id", id, "qty", 1, "hsd", ""));
                        re.run();
                    }));
                }
                HorizontalScrollView hs = new HorizontalScrollView(a);
                hs.setHorizontalScrollBarEnabled(false);
                gap(ar);
                hs.addView(ar);
                add(c, hs, 10);
                add(box, c, 10);
            }
            if (groups.isEmpty()) {
                box.addView(empty("Chưa có quà, bấm \"Thêm khung hạng\""));
            }
            btns(box, btn("Thêm khung hạng", "plus", TONAL, () -> {
                int f = groups.isEmpty() ? 1 : groups.get(groups.size() - 1).optInt("to") + 1;
                groups.add(Api.o("from", f, "to", f, "min", 0, "items", new JSONArray()));
                re.run();
            }), btn("Lưu", null, FILL, this::save)).setPadding(0, dp(12), 0, 0);
            add(box, btn("Huỷ thay đổi", null, OUT, () -> {
                groups = null;
                a.reload();
            }), 8);
        }

        void save() {
            JSONArray out = new JSONArray();
            for (JSONObject g : groups) {
                int f = g.optInt("from"), t = g.optInt("to");
                if (f < 1 || t < f) {
                    toast("Khung hạng " + f + " → " + t + " sai");
                    return;
                }
                JSONArray its = g.optJSONArray("items");
                for (int i = 0; i < its.length(); i++) {
                    JSONObject it = its.optJSONObject(i);
                    if (it.optLong("qty") < 1) {
                        toast("Số lượng phải ≥ 1");
                        return;
                    }
                    out.put(Api.o("rank_from", f, "rank_to", t, "item_id", it.optInt("id"), "qty", it.optLong("qty"), "hsd_days", it.optString("hsd"), "min_point", g.optLong("min")));
                }
            }
            act("topreward/save", Api.o("id", x.optInt("id"), "rows", out), null, r -> {
                toast("Đã lưu " + ((JSONObject) r).optInt("rows") + " dòng quà");
                groups = null;
                a.reload();
            });
        }
    }

    // ---------------------------------------------------------------- cửa hàng sự kiện

    static String evPrice(JSONObject x) {
        ArrayList<String> p = new ArrayList<String>();
        if (x.optLong("gold") > 0) {
            p.add(fmt(x.optLong("gold")) + " vàng");
        }
        if (x.optLong("gem") > 0) {
            p.add(fmt(x.optLong("gem")) + " ngọc");
        }
        if (x.optLong("ruby") > 0) {
            p.add(fmt(x.optLong("ruby")) + " hồng ngọc");
        }
        if (x.optLong("cost_point") > 0) {
            p.add(fmt(x.optLong("cost_point")) + " điểm");
        }
        if (!x.optString("need").isEmpty()) {
            p.add("cần " + x.optString("need"));
        }
        return p.isEmpty() ? "miễn phí" : android.text.TextUtils.join(" + ", p);
    }

    static final class EvShops extends Sys.Local {
        EvShops() {
            super("Cửa hàng sự kiện");
        }

        @Override
        String hint() {
            return "Tìm sự kiện";
        }

        @Override
        String path() {
            return "seasons";
        }

        @Override
        void fill(Object r) throws Exception {
            JSONArray l = (JSONArray) r;
            for (int i = 0; i < l.length(); i++) {
                if (!Players.Player.flag(l.getJSONObject(i), "sub")) {
                    items.add(l.getJSONObject(i));
                }
            }
        }

        @Override
        void top(LinearLayout m) {
            add(m, text("Nhóm \"Cửa hàng\" hiện ở shop Chi Chi, \"Đổi điểm\" (giá = điểm sự kiện) ở Quy Lão, nhóm khác trong menu NPC.", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), 0);
        }

        @Override
        boolean match(JSONObject x) {
            return has(x.optInt("id") + " " + x.optString("name"));
        }

        @Override
        View item(final JSONObject x) {
            return li(lead("store"), x.optString("name"), "#" + x.optInt("id") + (x.has("exchanges") ? " · " + x.optInt("exchanges") + " dòng đổi" : ""),
                    Players.Player.flag(x, "active") ? tag("đang chạy", 1) : chev(), () -> a.open(new EvShop(x.optInt("id"), x.optString("name"))));
        }
    }

    static final class EvShop extends Screen {
        final int id;

        EvShop(int id, String name) {
            super("more", name, true);
            this.id = id;
        }

        @Override
        String sub() {
            return "Bấm vào món để sửa";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Thêm dòng", () -> edit(Api.o("grp", "Cửa\nhàng", "reward_qty", 1, "gold", 0, "gem", 0, "ruby", 0, "cost_point", 0, "perm_rate", 0))));
        }

        @Override
        void build(LinearLayout m) {
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(5));
            get("exchanges?event=" + id, box, r -> {
                JSONArray l = (JSONArray) r;
                box.removeAllViews();
                LinkedHashMap<String, LinearLayout> g = new LinkedHashMap<String, LinearLayout>();
                for (int i = 0; i < l.length(); i++) {
                    final JSONObject x = l.getJSONObject(i);
                    String grp = x.optString("grp").replace('\n', ' ');
                    LinearLayout gl = g.get(grp);
                    if (gl == null) {
                        sec(box, grp);
                        g.put(grp, gl = list(S1));
                        box.addView(gl);
                    }
                    String nm = (x.optString("name").isEmpty() ? x.optString("item_name") : x.optString("name")).replace('\n', ' ');
                    gl.addView(li(av(x.optInt("icon_id", -1), "gift", 44), nm + (x.optInt("reward_qty") > 1 ? " x" + x.optInt("reward_qty") : ""), evPrice(x),
                            x.optString("reward_days").isEmpty() ? chev() : tag("có hạn", 3), () -> edit(x)));
                }
                if (l.length() == 0) {
                    box.addView(empty("Sự kiện chưa có dòng đổi, bấm + để thêm"));
                }
            });
        }

        void edit(final JSONObject x) {
            final boolean nu = !x.has("id");
            LinearLayout b = col();
            final EditText it = field(b, "Vật phẩm thưởng (mã)", x.has("reward_item") ? String.valueOf(x.optInt("reward_item")) : "", null, NUM);
            final TextView nm = add(b, text(x.optString("item_name"), 13, SUB, false), 6);
            add(b, btn("Chọn từ thư viện", "search", OUT, () -> itemPicker(o -> {
                it.setText(String.valueOf(o.optInt("id")));
                nm.setText(o.optString("name"));
            })), 8);
            LinearLayout[] r1 = two(b);
            final EditText gp = field(r1[0], "Nhóm", x.optString("grp").replace("\n", "\\n"), null, Ui.TXT);
            final EditText bn = field(r1[1], "Tên nút", x.optString("name").replace("\n", "\\n"), null, Ui.TXT);
            LinearLayout[] r2 = two(b);
            final EditText qt = field(r2[0], "Số lượng", String.valueOf(x.optInt("reward_qty", 1)), null, NUM);
            final EditText np = field(r2[1], "NPC (trống = mặc định)", x.optString("npc"), null, Ui.TXT);
            LinearLayout[] r3 = two(b);
            final EditText g1 = field(r3[0], "Giá vàng", String.valueOf(x.optLong("gold")), null, NUM);
            final EditText g2 = field(r3[1], "Giá ngọc", String.valueOf(x.optLong("gem")), null, NUM);
            LinearLayout[] r4 = two(b);
            final EditText g3 = field(r4[0], "Giá hồng ngọc", String.valueOf(x.optLong("ruby")), null, NUM);
            final EditText g4 = field(r4[1], "Giá điểm sự kiện", String.valueOf(x.optLong("cost_point")), null, NUM);
            final EditText nd = field(b, "Cần vật phẩm (id:sl, cách nhau dấu phẩy)", x.optString("need"), null, Ui.TXT);
            LinearLayout[] r5 = two(b);
            final EditText dy = field(r5[0], "Hạn dùng (ngày)", x.optString("reward_days"), "vd 3,7,15", Ui.TXT);
            final EditText pr = field(r5[1], "% ra vĩnh viễn", String.valueOf(x.optInt("perm_rate")), null, NUM);
            add(b, text("Gõ \\n để xuống dòng ở tên nhóm / tên nút.", 12, SUB, false), 10);
            final Dialog[] dg = new Dialog[1];
            LinearLayout save = btn(nu ? "Thêm" : "Lưu", null, FILL, () -> {
                JSONObject o = Api.o("event_id", x.optInt("event_id", id), "grp", gp.getText().toString().replace("\\n", "\n"), "name", bn.getText().toString().replace("\\n", "\n"), "need", nd.getText().toString().trim(),
                        "gold", Ui.num(g1, 0), "gem", Ui.num(g2, 0), "ruby", Ui.num(g3, 0), "cost_point", Ui.num(g4, 0), "reward_item", Ui.num(it, 0), "reward_qty", Ui.num(qt, 1),
                        "reward_days", dy.getText().toString().trim(), "perm_rate", Ui.num(pr, 0), "npc", np.getText().toString().trim());
                if (!nu) {
                    Content.put(o, "id", x.optInt("id"));
                }
                act("exchange/save", o, "Đã lưu", r -> {
                    dg[0].dismiss();
                    a.reload();
                });
            });
            if (nu) {
                add(b, save, 16);
            } else {
                btns(b, btn("Xoá", null, DANGER, () -> confirm("Xoá dòng này?", null, "Xoá", true, () -> act("exchange/delete", Api.o("id", x.optInt("id")), "Đã xoá", r -> {
                    closeAll();
                    a.reload();
                }))), save).setPadding(0, dp(12), 0, 0);
            }
            dg[0] = sheet(nu ? "Thêm dòng mới" : "Sửa dòng #" + x.optInt("id"), b, true);
        }
    }

    // ---------------------------------------------------------------- mùa VIP Tori Bot

    static final class Vip extends Screen {
        JSONObject v;
        JSONArray buyers;
        int gi;
        TextView st, en;
        EditText mx;

        Vip() {
            super("more", "Mùa VIP Tori Bot", true);
        }

        @Override
        String sub() {
            return "Lưu là có hiệu lực ngay";
        }

        @Override
        void build(final LinearLayout m) {
            if (v != null) {
                draw(m);
                return;
            }
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(4));
            get("vipseason", box, r -> {
                v = (JSONObject) r;
                JSONArray rw = v.optJSONArray("rewards");
                for (int i = 0; i < rw.length(); i++) {
                    JSONArray its = rw.optJSONObject(i).optJSONArray("items");
                    for (int j = 0; j < its.length(); j++) {
                        JSONObject it = its.optJSONObject(j);
                        if (!it.optString("name").isEmpty()) {
                            NAMES.put(it.optInt("id"), Api.o("id", it.optInt("id"), "name", it.optString("name"), "icon", it.optInt("icon", -1)));
                        }
                    }
                }
                get("vipseason/buyers", box, r2 -> {
                    buyers = (JSONArray) r2;
                    m.removeAllViews();
                    draw(m);
                });
            });
        }

        static String dt(String s) {
            s = s.replace('T', ' ');
            return s.length() > 16 ? s.substring(0, 16) : s;
        }

        void draw(LinearLayout m) {
            int act = 0, buys = 0;
            for (int i = 0; i < buyers.length(); i++) {
                act += buyers.optJSONObject(i).optBoolean("active") ? 1 : 0;
                buys += buyers.optJSONObject(i).optInt("count");
            }
            boolean open = v.optBoolean("open");
            grid(m, 3, stat("Trạng thái", open ? "Mở" : "Đóng", open ? "mua ở Tori Bot" : "ngoài mùa"), stat("Đang có VIP", fmt(act), "còn hạn"), stat("Đã mua", fmt(buys), "lượt mùa này"));
            add(m, text("Mua VIP được X3 kinh nghiệm tới hết mùa. VIP 1 - 3 không được hơn VIP 4 (chỉ món VIP 4 có, số lượng không nhiều hơn).", 12.5f, SUB, false), 10).setPadding(dp(4), 0, dp(4), 0);
            sec(m, "Cấu hình mùa");
            LinearLayout c = card();
            st = Events.dateField(c, "Bắt đầu", dt(v.optString("start")), true);
            en = Events.dateField(c, "Kết thúc", dt(v.optString("end")), true);
            mx = field(c, "Số lần mua tối đa / mùa", String.valueOf(v.optInt("max")), null, NUM);
            add(c, text("Đổi ngày bắt đầu là sang mùa mới: số lần mua của mọi người tính lại từ 0. Giá là điểm sự kiện, chung điểm Quy Lão.", 12, SUB, false), 10);
            m.addView(c);
            final JSONArray rws = v.optJSONArray("rewards");
            final JSONArray prices = v.optJSONArray("prices");
            String[][] o = new String[rws.length()][];
            for (int i = 0; i < o.length; i++) {
                o[i] = new String[]{String.valueOf(i), "VIP " + (i + 1)};
            }
            sec(m, "Gói VIP");
            chips(m, o, String.valueOf(gi), k -> {
                gi = Integer.parseInt(k);
                a.reload();
            });
            final JSONObject g = rws.optJSONObject(gi);
            LinearLayout pc = card();
            final EditText pe = field(pc, "Giá VIP " + (gi + 1) + " (điểm sự kiện)", String.valueOf(prices.optLong(gi)), null, NUM);
            onText(pe, () -> {
                try {
                    prices.put(gi, Ui.num(pe, 0));
                } catch (Exception ignored) {
                }
            });
            final CheckBox pet = check(pc, "Tặng 1 đệ tử (nếu chưa có)", g.optBoolean("pet"));
            pet.setOnCheckedChangeListener((b, on) -> Content.put(g, "pet", on));
            add(m, pc, 10);
            LinearLayout box = col();
            add(m, box, 10);
            Rw cfg = new Rw();
            cfg.opts = true;
            cfg.g0 = -11;
            cfg.g1 = -12;
            cfg.gk = "max";
            rw(box, g.optJSONArray("items"), cfg, null);
            btns(m, btn("Huỷ thay đổi", null, OUT, () -> {
                v = null;
                a.reload();
            }), btn("Lưu mùa VIP", null, FILL, this::save)).setPadding(0, dp(14), 0, 0);
            sec(m, "Người chơi có VIP (" + buyers.length() + ")");
            LinearLayout bl = list(S1);
            for (int i = 0; i < buyers.length(); i++) {
                final JSONObject r = buyers.optJSONObject(i);
                String s = (r.optInt("vip") > 0 ? "VIP " + r.optInt("vip") : "-") + " · đã mua " + r.optInt("count") + " / " + v.optInt("max");
                if (r.optLong("timevip") > 0) {
                    s += " · " + (r.optBoolean("active") ? "hết hạn " : "đã hết ") + new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.US).format(new java.util.Date(r.optLong("timevip")));
                }
                bl.addView(li(null, r.optString("name"), s, r.optBoolean("online") ? tag("online", 1) : chev(), () -> a.open(new Players.Player(r.optInt("id")))));
            }
            if (buyers.length() == 0) {
                bl.addView(empty("Chưa ai mua VIP"));
            }
            m.addView(bl);
        }

        void save() {
            final String s = day(st), e = day(en);
            if (s.isEmpty() || e.isEmpty()) {
                toast("Chưa chọn ngày");
                return;
            }
            final Runnable go = () -> {
                JSONArray rewards = new JSONArray();
                JSONArray rws = v.optJSONArray("rewards");
                for (int i = 0; i < rws.length(); i++) {
                    JSONObject g = rws.optJSONObject(i);
                    JSONArray its = new JSONArray();
                    JSONArray src = g.optJSONArray("items");
                    for (int j = 0; j < src.length(); j++) {
                        JSONObject it = src.optJSONObject(j);
                        JSONObject o = Api.o("id", it.optInt("id"), "qty", it.optLong("qty"), "opts", it.optJSONArray("opts") == null ? new JSONArray() : it.optJSONArray("opts"));
                        if (it.has("max") && !it.isNull("max")) {
                            Content.put(o, "max", it.optLong("max"));
                        }
                        if (it.has("alt")) {
                            Content.put(o, "alt", it.opt("alt"));
                        }
                        if (it.has("label")) {
                            Content.put(o, "label", it.optString("label"));
                        }
                        its.put(o);
                    }
                    rewards.put(Api.o("pet", g.optBoolean("pet"), "items", its));
                }
                act("vipseason/save", Api.o("start", s.replace(' ', 'T') + ":00", "end", e.replace(' ', 'T') + ":59", "max", Ui.num(mx, 1), "prices", v.optJSONArray("prices"), "rewards", rewards), "Đã lưu mùa VIP", r -> {
                    v = null;
                    a.reload();
                });
            };
            if (!s.equals(dt(v.optString("start")))) {
                confirm("Sang mùa mới?", "Đổi ngày bắt đầu = mùa mới, số lần mua của mọi người tính lại từ 0.", "Tiếp tục", false, go);
            } else {
                go.run();
            }
        }
    }

    // ---------------------------------------------------------------- nhiệm vụ KOL (Quy Lão Kamê)

    static final class Kol extends Screen {
        static JSONObject K;
        EditText se, vg;

        Kol() {
            super("more", "Nhiệm vụ KOL", true);
        }

        @Override
        String sub() {
            return "Lưu tất cả là có hiệu lực ngay";
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Thêm nhiệm vụ", () -> {
                JSONArray q = K.optJSONArray("quests");
                q.put(Api.o("type", K.optJSONArray("types").optJSONObject(0).optInt("type"), "itemId", -1, "need", 1, "desc", "Nhiệm vụ " + (q.length() + 1), "normal", new JSONArray(), "vip", new JSONArray()));
                a.open(new KolQuest(q.length() - 1));
            }));
        }

        static String type(JSONObject q) {
            JSONArray t = K.optJSONArray("types");
            for (int i = 0; i < t.length(); i++) {
                if (t.optJSONObject(i).optInt("type") == q.optInt("type")) {
                    return t.optJSONObject(i).optString("name");
                }
            }
            return "Loại " + q.optInt("type");
        }

        @Override
        void build(final LinearLayout m) {
            if (K != null) {
                draw(m);
                return;
            }
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(4));
            get("kol", box, r -> {
                K = (JSONObject) r;
                m.removeAllViews();
                draw(m);
            });
        }

        void draw(LinearLayout m) {
            LinearLayout c = card();
            se = field(c, "Đợt (đổi = mọi người làm lại từ nhiệm vụ 1)", K.optString("season"), null, Ui.TXT);
            vg = field(c, "Ngọc xanh mở KOL VIP", String.valueOf(K.optLong("vipGem")), null, NUM);
            onText(se, () -> Content.put(K, "seasonEdit", se.getText().toString().trim()));
            onText(vg, () -> Content.put(K, "vipGem", Ui.num(vg, 0)));
            if (K.has("seasonEdit")) {
                se.setText(K.optString("seasonEdit"));
            }
            m.addView(c);
            final JSONArray qs = K.optJSONArray("quests");
            sec(m, "Nhiệm vụ (" + qs.length() + ")");
            LinearLayout l = list(S1);
            for (int i = 0; i < qs.length(); i++) {
                final int k = i;
                JSONObject q = qs.optJSONObject(i);
                l.addView(li(lead("flag"), (i + 1) + ". " + type(q), "cần " + fmt(q.optLong("need")) + " · " + q.optJSONArray("normal").length() + " quà thường · " + q.optJSONArray("vip").length() + " quà VIP", chev(), () -> a.open(new KolQuest(k))));
            }
            if (qs.length() == 0) {
                l.addView(empty("Chưa có nhiệm vụ, bấm + để thêm"));
            }
            m.addView(l);
            btns(m, btn("Huỷ thay đổi", null, OUT, () -> {
                K = null;
                a.reload();
            }), btn("Lưu tất cả", null, FILL, this::save)).setPadding(0, dp(14), 0, 0);
            sec(m, "Tiến độ người chơi");
            final LinearLayout pl = col();
            m.addView(pl);
            pl.addView(skeleton(3));
            get("kol/progress", pl, r -> {
                JSONArray rows = (JSONArray) r;
                pl.removeAllViews();
                add(pl, text("Đợt " + K.optString("season") + ". Người online lấy số liệu trực tiếp, người offline theo lần lưu gần nhất.", 12, SUB, false), 0).setPadding(dp(4), 0, dp(4), dp(6));
                LinearLayout b = list(S1);
                int n = qs.length();
                for (int i = 0; i < rows.length(); i++) {
                    final JSONObject x = rows.getJSONObject(i);
                    String s = "KOL " + (x.optInt("stage") > n ? "xong hết" : "NV " + x.optInt("stage")) + " · VIP " + (x.optBoolean("vip") ? "" : "(chưa mở) ") + (x.optInt("vipStage") > n ? "xong hết" : "NV " + x.optInt("vipStage"))
                            + "\nBò Mộng " + fmt(x.optLong("boMong")) + " · Mộc Nhân " + fmt(x.optLong("mocNhan")) + " · ĐKB " + fmt(x.optLong("bdkb")) + " · ĐHVT " + fmt(x.optLong("pvp")) + " · Ninja " + fmt(x.optLong("ninja")) + " · Quái " + fmt(x.optLong("monsters"));
                    View rs = ((MainActivity) a).iconBtn("refresh", "Đặt lại", () -> confirm("Đặt lại tiến độ?", "Đặt lại KOL của " + x.optString("name") + " về nhiệm vụ 1 (cả thường, VIP và số đếm; vẫn giữ trạng thái đã mở VIP).", "Đặt lại", true,
                            () -> act("kol/reset", Api.o("id", x.optInt("id")), "Đã đặt lại", r2 -> a.reload())));
                    b.addView(li(null, x.optString("name") + (x.optBoolean("online") ? " · online" : ""), s, rs, () -> a.open(new Players.Player(x.optInt("id")))));
                }
                if (rows.length() == 0) {
                    b.addView(empty("Chưa ai làm nhiệm vụ KOL đợt này"));
                }
                pl.addView(b);
            });
        }

        void save() {
            final String season = se.getText().toString().trim();
            final Runnable go = () -> {
                JSONArray qs = new JSONArray(), src = K.optJSONArray("quests");
                for (int i = 0; i < src.length(); i++) {
                    JSONObject q = src.optJSONObject(i);
                    qs.put(Api.o("type", q.optInt("type"), "itemId", q.optInt("itemId"), "need", q.optLong("need"), "desc", q.optString("desc"), "normal", strip(q.optJSONArray("normal")), "vip", strip(q.optJSONArray("vip"))));
                }
                act("kol/save", Api.o("season", season, "vipGem", Ui.num(vg, 0), "quests", qs), "Đã lưu nhiệm vụ KOL", r -> {
                    K = null;
                    a.reload();
                });
            };
            if (!season.equals(K.optString("season"))) {
                confirm("Đổi đợt KOL?", "Mọi người chơi sẽ làm lại từ nhiệm vụ 1.", "Tiếp tục", true, go);
            } else {
                go.run();
            }
        }

        static JSONArray strip(JSONArray l) {
            JSONArray r = new JSONArray();
            for (int i = 0; i < l.length(); i++) {
                JSONObject o = l.optJSONObject(i);
                r.put(Api.o("id", o.optInt("id"), "qty", o.optLong("qty"), "days", o.optLong("days")));
            }
            return r;
        }
    }

    static final class KolQuest extends Screen {
        final int i;
        String rw = "normal";

        KolQuest(int i) {
            super("more", "Nhiệm vụ " + (i + 1), true);
            this.i = i;
        }

        @Override
        String sub() {
            return "Bấm Lưu tất cả ở trang KOL để áp dụng";
        }

        @Override
        void build(LinearLayout m) {
            final JSONArray qs = Kol.K.optJSONArray("quests");
            final JSONObject q = qs.optJSONObject(i);
            if (q == null) {
                m.addView(empty("Không có nhiệm vụ"));
                return;
            }
            JSONArray T = Kol.K.optJSONArray("types");
            String[][] o = new String[T.length()][];
            boolean needItem = false;
            for (int k = 0; k < o.length; k++) {
                JSONObject t = T.optJSONObject(k);
                o[k] = new String[]{String.valueOf(t.optInt("type")), t.optString("name")};
                needItem |= t.optInt("type") == q.optInt("type") && t.optBoolean("item");
            }
            LinearLayout c = card();
            select(c, "Loại", "Loại nhiệm vụ", o, String.valueOf(q.optInt("type")), k -> {
                Content.put(q, "type", Integer.parseInt(k));
                a.reload();
            });
            if (needItem) {
                final EditText it = field(c, "ID vật phẩm cần tặng", String.valueOf(q.optInt("itemId")), null, NUM);
                onText(it, () -> Content.put(q, "itemId", (int) Ui.num(it, -1)));
            }
            final EditText nd = field(c, "Số lượng cần", String.valueOf(q.optLong("need")), null, NUM);
            onText(nd, () -> Content.put(q, "need", Ui.num(nd, 1)));
            final EditText ds = field(c, "Mô tả hiện ở Quy Lão", q.optString("desc"), null, Ui.TXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            ds.setMinLines(2);
            onText(ds, () -> Content.put(q, "desc", ds.getText().toString()));
            m.addView(c);
            chips(m, new String[][]{{"normal", "Quà thường (" + q.optJSONArray("normal").length() + ")"}, {"vip", "Quà VIP (" + q.optJSONArray("vip").length() + ")"}}, rw, k -> {
                rw = k;
                a.reload();
            });
            LinearLayout box = col();
            add(m, box, 10);
            Rw cfg = new Rw();
            cfg.days = true;
            cfg.g0 = -1;
            cfg.g1 = -2;
            cfg.gk = "days";
            rw(box, q.optJSONArray(rw), cfg, null);
            add(m, text("Quà vật phẩm luôn có dòng không thể giao dịch. Ngọc ngẫu nhiên tặng trong khoảng ít nhất - nhiều nhất.", 12, SUB, false), 10).setPadding(dp(4), 0, dp(4), 0);
            btns(m, btn("Lên", null, OUT, () -> move(qs, -1)), btn("Xuống", null, OUT, () -> move(qs, 1)), btn("Xoá", null, DANGER, () -> confirm("Xoá nhiệm vụ " + (i + 1) + "?", null, "Xoá", true, () -> {
                qs.remove(i);
                a.onBackPressed();
            }))).setPadding(0, dp(14), 0, 0);
        }

        void move(JSONArray qs, int d) {
            int j = i + d;
            if (j < 0 || j >= qs.length()) {
                return;
            }
            try {
                Object x = qs.get(i);
                qs.put(i, qs.get(j));
                qs.put(j, x);
            } catch (Exception ignored) {
            }
            a.onBackPressed();
        }
    }

    // ---------------------------------------------------------------- sửa boss

    static final String[] GENDER = {"Trái Đất", "Namếc", "Xayda"};
    static JSONArray SKILLS;

    static JSONObject copy(JSONObject o) {
        try {
            return new JSONObject(o.toString());
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    static JSONObject bossById(int id) {
        for (int i = 0; BOSSES != null && i < BOSSES.length(); i++) {
            if (BOSSES.optJSONObject(i).optInt("id") == id) {
                return BOSSES.optJSONObject(i);
            }
        }
        return null;
    }

    static int[] outfit(JSONObject o) {
        JSONArray a1 = o == null ? null : o.optJSONArray("outfit");
        return a1 == null ? new int[]{-1, -1, -1} : new int[]{a1.optInt(0, -1), a1.optInt(1, -1), a1.optInt(2, -1)};
    }

    static JSONObject skill(int id) {
        for (int i = 0; SKILLS != null && i < SKILLS.length(); i++) {
            if (SKILLS.optJSONObject(i).optInt("id") == id) {
                return SKILLS.optJSONObject(i);
            }
        }
        return null;
    }

    static int cd(int id, int lv) {
        JSONObject s = skill(id);
        JSONArray c = s == null ? null : s.optJSONArray("cds");
        return c == null || c.length() == 0 ? 1000 : c.optInt(Math.max(0, Math.min(lv, c.length()) - 1));
    }

    static Stage bossIcon(final int[] o) {
        Stage s = new Stage(a, 44, 44, 700, (c, t, w, h) -> Stage.character(c, o, 22, 41));
        s.bg = S2;
        s.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        return s;
    }

    static final class Bosses extends Sys.Local {
        String fl = "all";

        Bosses() {
            super("Sửa boss");
        }

        @Override
        String sub() {
            return "Áp dụng từ lần boss xuất hiện sau";
        }

        @Override
        String hint() {
            return "ID, tên hoặc bản đồ";
        }

        @Override
        String path() {
            return "boss/edit/list";
        }

        @Override
        void fill(Object r) throws Exception {
            BOSSES = (JSONArray) r;
            for (int i = 0; i < BOSSES.length(); i++) {
                items.add(BOSSES.getJSONObject(i));
            }
            if (MAPS == null) {
                Api.call("maps", null, x -> MAPS = (JSONArray) x, e -> {
                });
            }
        }

        @Override
        void top(LinearLayout m) {
            chips(m, new String[][]{{"all", "Tất cả"}, {"edited", "Đã sửa"}, {"team", "Có đội"}, {"forms", "Biến hình"}}, fl, k -> {
                fl = k;
                draw();
            });
        }

        @Override
        boolean match(JSONObject b) {
            return (!fl.equals("edited") || b.optBoolean("edited")) && (!fl.equals("team") || b.optInt("team") > 0) && (!fl.equals("forms") || b.optInt("forms") > 1)
                    && has(b.optInt("id") + " " + b.optString("name") + " " + mapName(b.optInt("map")));
        }

        @Override
        View item(final JSONObject b) {
            return li(bossIcon(outfit(b)), "#" + b.optInt("id") + " " + b.optString("name"), b.optInt("forms") + " dạng · HP " + sh(b.optLong("hp")) + " · SĐ " + sh(b.optLong("dame")) + (b.optInt("team") > 0 ? " · đội " + b.optInt("team") : ""),
                    b.optBoolean("edited") ? tag("đã sửa", 3) : chev(), () -> a.open(new Boss(b.optInt("id"), b.optString("name"))));
        }
    }

    static final class Boss extends Screen {
        final int id;
        JSONObject cur;
        int lv;
        String tab = "cfg";
        final BossShow.Player show = new BossShow.Player();

        Boss(int id, String name) {
            super("more", name, true);
            this.id = id;
        }

        @Override
        String sub() {
            return "#" + id;
        }

        @Override
        void build(final LinearLayout m) {
            if (cur != null && SKILLS != null) {
                draw(m);
                return;
            }
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(4));
            Api.call("boss/edit/skills", null, s -> {
                JSONArray l = (JSONArray) s;
                SKILLS = new JSONArray();
                HashSet<Integer> seen = new HashSet<Integer>();
                for (int i = 0; i < l.length(); i++) {
                    if (seen.add(l.optJSONObject(i).optInt("id"))) {
                        SKILLS.put(l.optJSONObject(i));
                    }
                }
                load(m, box);
            }, e -> load(m, box));
        }

        void load(final LinearLayout m, LinearLayout box) {
            get("boss/edit/get?id=" + id, box, r -> {
                cur = (JSONObject) r;
                JSONArray f = cur.optJSONArray("forms");
                for (int i = 0; i < f.length(); i++) {
                    Content.put(f.getJSONObject(i), "edit", new JSONObject(f.getJSONObject(i).optJSONObject("cur").toString()));
                }
                lv = Math.min(lv, f.length() - 1);
                if (BOSSES == null) {
                    Api.call("boss/edit/list", null, x -> {
                        BOSSES = (JSONArray) x;
                        a.reload();
                    }, e -> {
                    });
                }
                m.removeAllViews();
                draw(m);
            });
        }

        JSONObject form() {
            return cur.optJSONArray("forms").optJSONObject(lv);
        }

        static String join(JSONArray l) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; l != null && i < l.length(); i++) {
                s.append(i == 0 ? "" : ",").append(l.opt(i));
            }
            return s.toString();
        }

        static JSONArray nums(String s) {
            JSONArray r = new JSONArray();
            for (String p : s.split("[\\s,;]+")) {
                try {
                    if (!p.isEmpty()) {
                        r.put(Long.parseLong(p));
                    }
                } catch (Exception ignored) {
                }
            }
            return r;
        }

        static JSONArray lines(String s) {
            JSONArray r = new JSONArray();
            for (String p : s.split("\n")) {
                if (!p.trim().isEmpty()) {
                    r.put(p.trim());
                }
            }
            return r;
        }

        static String joinLines(JSONArray l) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; l != null && i < l.length(); i++) {
                s.append(i == 0 ? "" : "\n").append(l.optString(i));
            }
            return s.toString();
        }

        void draw(LinearLayout m) {
            final JSONObject F = form(), e = F.optJSONObject("edit"), d = F.optJSONObject("def");
            final JSONArray forms = cur.optJSONArray("forms");
            if (forms.length() > 1) {
                String[][] o = new String[forms.length()][];
                for (int i = 0; i < o.length; i++) {
                    o[i] = new String[]{String.valueOf(i), "F" + i + ": " + forms.optJSONObject(i).optJSONObject("edit").optString("name") + (forms.optJSONObject(i).optBoolean("edited") ? " *" : "")};
                }
                chips(m, o, String.valueOf(lv), k -> {
                    lv = Integer.parseInt(k);
                    a.reload();
                });
            }
            final Stage st = new Stage(a, 240, 90, 50, (c, t, w, h) -> {
                stage(c, w, h, e);
                show.draw(c);
                show.caption(c, h);
            });
            add(m, st, forms.length() > 1 ? 10 : 0);
            show.set(e.optJSONArray("skills"));
            JSONArray hp0 = e.optJSONArray("hp");
            show.hp = hp0 == null ? 0 : hp0.optLong(0);
            if (show.skills.length() > 0) {
                BossShow.controls(m, show).setPadding(0, dp(10), 0, 0);
            }
            chips(m, new String[][]{{"cfg", "Cấu hình"}, {"sk", "Kỹ năng (" + e.optJSONArray("skills").length() + ")"}, {"drop", "Rơi đồ"}}, tab, k -> {
                tab = k;
                a.reload();
            });
            ArrayList<String> diff = new ArrayList<String>();
            String[][] keys = {{"name", "tên"}, {"gender", "hệ"}, {"mapJoin", "bản đồ"}, {"rest", "hồi sinh"}, {"outfit", "trang phục"}, {"hp", "HP"}, {"dame", "sức đánh"}, {"skills", "kỹ năng"}, {"textS", "thoại đầu"}, {"textM", "thoại giữa"}, {"textE", "thoại cuối"}};
            for (String[] k : keys) {
                if (!String.valueOf(e.opt(k[0])).equals(String.valueOf(d.opt(k[0])))) {
                    diff.add(k[1]);
                }
            }
            if (tab.equals("sk")) {
                skills(m, e, st);
            } else if (tab.equals("drop")) {
                drop(m);
                return;
            } else {
                cfg(m, e, st);
            }
            add(m, text(diff.isEmpty() ? "Giống số gốc trong code." : "Khác số gốc: " + android.text.TextUtils.join(", ", diff) + ".", 12.5f, diff.isEmpty() ? SUB : WARN, !diff.isEmpty()), 12).setPadding(dp(4), 0, dp(4), 0);
            btns(m, btn("Huỷ thay đổi", null, OUT, () -> {
                Content.put(F, "edit", copy(F.optJSONObject("cur")));
                a.reload();
            }), btn("Lưu dạng F" + lv, null, FILL, () -> act("boss/edit/save", Api.o("id", id, "lv", lv, "data", e), "Đã lưu, áp dụng từ lần xuất hiện sau", r -> {
                cur = null;
                BOSSES = null;
                a.reload();
            }))).setPadding(0, dp(10), 0, 0);
            LinearLayout b2 = btns(m, btn("Về số gốc dạng này", null, OUT, () -> confirm("Về số gốc?", "Trả dạng F" + lv + " về số gốc trong code.", "Về gốc", true,
                    () -> act("boss/edit/reset", Api.o("id", id, "lv", lv), "Đã trả về số gốc", r -> {
                        cur = null;
                        a.reload();
                    }))), btn("Gọi boss thử", null, OUT, () -> act("boss/spawn", Api.o("bossId", id, "mapId", "", "zone", "", "count", 1, "once", true), "Đã gọi boss", null)));
            b2.setPadding(0, dp(8), 0, 0);
            if (forms.length() > 1) {
                add(m, btn("Về số gốc cả boss", null, OUT, () -> confirm("Về số gốc cả boss?", "Trả mọi dạng của boss này về số gốc.", "Về gốc", true,
                        () -> act("boss/edit/reset", Api.o("id", id), "Đã trả về số gốc", r -> {
                            cur = null;
                            a.reload();
                        }))), 8);
            }
        }

        void stage(Canvas c, float w, float h, JSONObject e) {
            JSONArray team = e.optJSONArray("team");
            ArrayList<Object[]> all = new ArrayList<Object[]>();
            int n = team == null ? 0 : team.length(), half = (n + 1) / 2;
            for (int i = 0; i < n; i++) {
                JSONObject b = bossById(team.optInt(i));
                Object[] x = {outfit(b), "#" + team.optInt(i) + " " + (b == null ? "" : b.optString("name")), false};
                if (i == half) {
                    all.add(new Object[]{outfit(e), e.optString("name"), true});
                }
                all.add(x);
            }
            if (n == 0 || half >= n) {
                all.add(Math.min(half, all.size()), new Object[]{outfit(e), e.optString("name"), true});
            }
            float gap = Math.min(60, w / (all.size() + 1));
            for (int i = 0; i < all.size(); i++) {
                Object[] b = all.get(i);
                float cx = Math.round(w / 2 + (i - (all.size() - 1) / 2f) * gap), cy = h - 12;
                boolean main = (Boolean) b[2];
                if (main) {
                    show.cx = cx;
                    show.cy = cy;
                    show.tx = w - 24;
                    show.w = w;
                }
                Stage.shadow(c, cx, cy + 1);
                Stage.character(c, main && show.monkey() > 0 ? BossShow.Player.monkeyOutfit(show.monkey()) : (int[]) b[0], cx, cy);
                label(c, (String) b[1], cx, i % 2 == 1 ? 24 : 12, main ? 0xffffd27a : 0xff9cc0ff);
                if (main) {
                    JSONArray hp = e.optJSONArray("hp");
                    label(c, "HP " + sh(hp == null ? 0 : hp.optLong(0)) + " · SĐ " + sh(e.optLong("dame")), cx, 36, 0xffff9aa8);
                }
            }
        }

        void cfg(LinearLayout m, final JSONObject e, final Stage st) {
            LinearLayout c = card();
            final EditText nm = field(c, "Tên (dạng F" + lv + ")", e.optString("name"), null, Ui.TXT);
            onText(nm, () -> Content.put(e, "name", nm.getText().toString()));
            String[][] g = {{"0", "0: Trái Đất"}, {"1", "1: Namếc"}, {"2", "2: Xayda"}};
            select(c, "Hệ", "Hệ", g, String.valueOf(e.optInt("gender")), k -> Content.put(e, "gender", Integer.parseInt(k)));
            final EditText mp = field(c, "Bản đồ xuất hiện (mã, cách nhau dấu phẩy)", join(e.optJSONArray("mapJoin")), null, Ui.TXT);
            final TextView mn = add(c, Ui.text("", 12, SUB, false), 4);
            final Runnable mapHint = () -> {
                JSONArray l = nums(mp.getText().toString());
                ArrayList<String> s = new ArrayList<String>();
                for (int i = 0; i < l.length(); i++) {
                    String n = mapName(l.optInt(i));
                    s.add(l.optInt(i) + ": " + (n.isEmpty() ? "?" : n));
                }
                mn.setText(android.text.TextUtils.join(" · ", s));
            };
            mapHint.run();
            onText(mp, () -> {
                Content.put(e, "mapJoin", nums(mp.getText().toString()));
                mapHint.run();
            });
            final EditText rs = field(c, "Hồi sinh sau (giây)" + (lv > 0 ? " — chỉ dạng F0 dùng" : ""), String.valueOf(e.optLong("rest")), null, NUM);
            onText(rs, () -> Content.put(e, "rest", Ui.num(rs, 0)));
            JSONArray team = e.optJSONArray("team");
            if (team != null && team.length() > 0) {
                ArrayList<String> s = new ArrayList<String>();
                for (int i = 0; i < team.length(); i++) {
                    JSONObject b = bossById(team.optInt(i));
                    s.add("#" + team.optInt(i) + " " + (b == null ? "" : b.optString("name")));
                }
                kv(c, "Đội đi kèm", android.text.TextUtils.join(", ", s));
            }
            add(m, c, 10);
            sec(m, "Trang phục");
            LinearLayout oc = card();
            final JSONArray of = e.optJSONArray("outfit");
            String[] on = {"Đầu", "Thân", "Chân", "Túi", "Hào quang", "Hiệu ứng"};
            LinearLayout[] row = null;
            for (int i = 0; i < 6; i++) {
                if (i % 2 == 0) {
                    row = two(oc);
                }
                final int k = i;
                final EditText f = field(row[i % 2], on[i], String.valueOf(of.optInt(i, -1)), null, NUM);
                onText(f, () -> {
                    try {
                        of.put(k, Ui.num(f, -1));
                    } catch (Exception ignored) {
                    }
                    st.invalidate();
                });
            }
            m.addView(oc);
            sec(m, "HP & sức đánh");
            LinearLayout hc = card();
            final EditText hp = field(hc, "HP (nhiều số = ngẫu nhiên 1 số)", join(e.optJSONArray("hp")), null, Ui.TXT);
            onText(hp, () -> Content.put(e, "hp", nums(hp.getText().toString())));
            chips(hc, new String[][]{{"1000000", "1M"}, {"50000000", "50M"}, {"500000000", "500M"}, {"2000000000", "2B"}}, "", k -> hp.setText(k));
            final EditText dm = field(hc, "Sức đánh", String.valueOf(e.optLong("dame")), null, NUM);
            onText(dm, () -> Content.put(e, "dame", Ui.num(dm, 0)));
            chips(hc, new String[][]{{"10000", "10K"}, {"50000", "50K"}, {"150000", "150K"}, {"500000", "500K"}}, "", k -> dm.setText(k));
            m.addView(hc);
            sec(m, "Câu thoại (mỗi dòng 1 câu)");
            LinearLayout tc = card();
            String[][] tk = {{"textS", "Thoại đầu (khi xuất hiện)"}, {"textM", "Thoại giữa (ngẫu nhiên khi đánh)"}, {"textE", "Thoại cuối (khi chết)"}};
            for (final String[] k : tk) {
                final EditText t = field(tc, k[1], joinLines(e.optJSONArray(k[0])), null, Ui.TXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                t.setMinLines(2);
                onText(t, () -> Content.put(e, k[0], lines(t.getText().toString())));
            }
            add(tc, Ui.text("Câu dạng \"|-1|...\" là người nói (-1 = chính boss, số khác = boss trong đội).", 12, SUB, false), 8);
            m.addView(tc);
        }

        void skills(final LinearLayout m, final JSONObject e, Stage st) {
            final JSONArray sk = e.optJSONArray("skills");
            LinearLayout pr = Ui.row();
            int[][] pre = {{1, 3, 5}, {19, 8}, {14}};
            String[] pn = {"+ Chưởng", "+ Khiên & hồi", "+ Tự sát"};
            for (int p = 0; p < pre.length; p++) {
                final int[] ids = pre[p];
                pr.addView(btn(pn[p], null, OUT, () -> {
                    for (int id2 : ids) {
                        boolean has = false;
                        for (int i = 0; i < sk.length(); i++) {
                            has |= sk.optJSONArray(i).optInt(0) == id2;
                        }
                        if (!has) {
                            sk.put(new JSONArray().put(id2).put(7).put(cd(id2, 7)));
                        }
                    }
                    a.reload();
                }));
            }
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            gap(pr);
            hs.addView(pr);
            add(m, hs, 10);
            for (int i = 0; i < sk.length(); i++) {
                final int k = i;
                final JSONArray s = sk.optJSONArray(i);
                while (s.length() < 3) {
                    s.put(1000);
                }
                JSONObject t = skill(s.optInt(0));
                LinearLayout c = card();
                LinearLayout h = li(av(t == null ? -1 : t.optInt("icon_id", -1), "star", 44), (t == null ? "Kỹ năng" : t.optString("name")) + " (" + s.optInt(0) + ")", "bấm để đổi", ((MainActivity) a).iconBtn("x", "Xoá", () -> {
                    sk.remove(k);
                    a.reload();
                }), () -> pick(id2 -> {
                    try {
                        s.put(0, id2);
                        s.put(2, cd(id2, s.optInt(1)));
                    } catch (Exception ignored) {
                    }
                    a.reload();
                }));
                h.setPadding(0, 0, 0, 0);
                c.addView(h);
                LinearLayout[] q = two(c);
                final EditText l = field(q[0], "Cấp (1-7)", String.valueOf(s.optInt(1)), null, NUM);
                final EditText cdv = field(q[1], "Hồi (ms)", String.valueOf(s.optLong(2)), null, NUM);
                onText(l, () -> {
                    try {
                        s.put(1, Math.max(1, Math.min(7, Ui.num(l, 1))));
                    } catch (Exception ignored) {
                    }
                });
                onText(cdv, () -> {
                    try {
                        s.put(2, Math.max(0, Ui.num(cdv, 0)));
                    } catch (Exception ignored) {
                    }
                });
                add(m, c, 10);
            }
            if (sk.length() == 0) {
                add(m, empty("Chưa có kỹ năng"), 10);
            }
            btns(m, btn("+ Kỹ năng", "plus", TONAL, () -> pick(id2 -> {
                sk.put(new JSONArray().put(id2).put(7).put(cd(id2, 7)));
                a.reload();
            })), btn("Xoá hết", null, DANGER, () -> confirm("Xoá hết kỹ năng?", "Xoá hết kỹ năng của dạng này.", "Xoá", true, () -> {
                Content.put(e, "skills", new JSONArray());
                a.reload();
            }))).setPadding(0, dp(10), 0, 0);
        }

        interface Id {
            void on(int id);
        }

        void pick(final Id cb) {
            LinearLayout b = list(S2);
            final Dialog[] dg = new Dialog[1];
            for (int i = 0; SKILLS != null && i < SKILLS.length(); i++) {
                final JSONObject t = SKILLS.optJSONObject(i);
                b.addView(li(av(t.optInt("icon_id", -1), "star", 40), t.optString("name") + " (" + t.optInt("id") + ")", null, null, () -> {
                    dg[0].dismiss();
                    cb.on(t.optInt("id"));
                }));
            }
            dg[0] = sheet("Chọn kỹ năng", b, true);
        }

        void drop(final LinearLayout m) {
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(3));
            final HashSet<String> nm = new HashSet<String>();
            JSONArray f = cur.optJSONArray("forms");
            for (int i = 0; i < f.length(); i++) {
                for (String k : new String[]{"cur", "def", "edit"}) {
                    nm.add(f.optJSONObject(i).optJSONObject(k).optString("name").trim().toLowerCase());
                }
            }
            drops(false, () -> {
                box.removeAllViews();
                add(box, Ui.text("Tỉ lệ % mỗi lần boss chết; bấm một món để sửa, lưu là có hiệu lực ngay. Thưởng thêm theo bậc boss sửa ở Thưởng boss.", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), dp(6));
                ArrayList<JSONObject> rows = new ArrayList<JSONObject>();
                JSONArray br = DROPS.optJSONArray("bossRates");
                for (int i = 0; i < br.length(); i++) {
                    if (nm.contains(br.optJSONObject(i).optString("boss").trim().toLowerCase())) {
                        rows.add(br.optJSONObject(i));
                    }
                }
                if (!rows.isEmpty()) {
                    sec(box, "Tỉ lệ cài đặt");
                    rates(box, rows, () -> a.reload());
                }
                JSONArray bs = DROPS.optJSONArray("bosses");
                int n = 0;
                for (int i = 0; bs != null && i < bs.length(); i++) {
                    if (nm.contains(bs.optJSONObject(i).optString("name").trim().toLowerCase())) {
                        if (n++ == 0) {
                            sec(box, "Thực tế");
                        }
                        real(box, bs.optJSONObject(i));
                    }
                }
                if (rows.isEmpty() && n == 0) {
                    box.addView(empty("Chưa có số liệu rơi"));
                }
            });
        }
    }

    // ---------------------------------------------------------------- thưởng boss

    static JSONObject BRW;

    static String brName(JSONObject x) {
        int id = x.optInt("item_id");
        return id == -1 ? "Vàng" : id == -4 ? "Điểm sự kiện" : x.optString("item_name", "#" + id);
    }

    static final class BossRw extends Screen {
        BossRw() {
            super("more", "Thưởng boss", true);
        }

        @Override
        String sub() {
            return "Tỉ lệ tính trên 10.000";
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(4));
            get("bossrewards", box, r -> {
                BRW = (JSONObject) r;
                box.removeAllViews();
                add(box, text("Boss rơi nguyên liệu theo bậc (máu tối đa), mỗi dòng tung riêng; dòng \"riêng boss\" (một phần tên) thay dòng cùng vật phẩm của bậc. Quà riêng của từng boss vẫn rơi như cũ.", 12.5f, SUB, false), 0).setPadding(dp(4), 0, dp(4), 0);
                JSONArray T = BRW.optJSONArray("tiers"), rows = BRW.optJSONArray("rows"), bs = BRW.optJSONArray("bosses");
                sec(box, "Bậc boss");
                LinearLayout l = list(S1);
                for (int t = 1; t <= 5; t++) {
                    int nr = 0, nb = 0;
                    for (int i = 0; i < rows.length(); i++) {
                        nr += rows.optJSONObject(i).optInt("tier") == t && rows.optJSONObject(i).optString("boss").isEmpty() ? 1 : 0;
                    }
                    for (int i = 0; bs != null && i < bs.length(); i++) {
                        nb += bs.optJSONObject(i).optInt("tier") == t ? 1 : 0;
                    }
                    final String k = "t" + t, nm = T.optString(t);
                    l.addView(li(lead("trophy"), nm, nr + " dòng · " + nb + " boss", chev(), () -> a.open(new Tier(k, nm))));
                }
                box.addView(l);
                sec(box, "Riêng từng boss");
                LinearLayout l2 = list(S1);
                LinkedHashMap<String, Integer> names = new LinkedHashMap<String, Integer>();
                for (int i = 0; i < rows.length(); i++) {
                    String b = rows.optJSONObject(i).optString("boss");
                    if (!b.isEmpty()) {
                        names.put(b, (names.containsKey(b) ? names.get(b) : 0) + 1);
                    }
                }
                for (final Map.Entry<String, Integer> e : names.entrySet()) {
                    l2.addView(li(lead("boss"), e.getKey(), e.getValue() + " dòng riêng", chev(), () -> a.open(new Tier("b:" + e.getKey(), "Riêng boss: " + e.getKey()))));
                }
                l2.addView(li(lead("plus"), "Thêm dòng riêng boss", "Gõ tên boss khi thêm", chev(), () -> ask("Tên boss", "Một phần tên boss (vd Broly).", "Tên boss", "Tiếp tục", false, s -> {
                    if (!s.trim().isEmpty()) {
                        a.open(new Tier("b:" + s.trim(), "Riêng boss: " + s.trim()));
                    }
                })));
                box.addView(l2);
            });
        }
    }

    static final class Tier extends Screen {
        final String k;
        LinearLayout sim;

        Tier(String k, String title) {
            super("more", title, true);
            this.k = k;
        }

        int tier() {
            return k.startsWith("t") ? Integer.parseInt(k.substring(1)) : 0;
        }

        ArrayList<JSONObject> rows() {
            ArrayList<JSONObject> r = new ArrayList<JSONObject>();
            JSONArray l = BRW.optJSONArray("rows");
            for (int i = 0; i < l.length(); i++) {
                JSONObject x = l.optJSONObject(i);
                if (tier() > 0 ? x.optInt("tier") == tier() && x.optString("boss").isEmpty() : x.optString("boss").equals(k.substring(2))) {
                    r.add(x);
                }
            }
            return r;
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("plus", "Thêm dòng", () -> edit(Api.o("tier", tier(), "boss", tier() > 0 ? "" : k.substring(2), "item_id", -1, "qty_min", 1, "qty_max", 1, "rate", 10000, "perm_rate", 0))));
        }

        @Override
        void build(final LinearLayout m) {
            if (BRW == null) {
                m.addView(skeleton(3));
                Api.call("bossrewards", null, r -> {
                    BRW = (JSONObject) r;
                    a.reload();
                }, Ui::toast);
                return;
            }
            final ArrayList<JSONObject> R = rows();
            sec(m, R.size() + " dòng thưởng");
            LinearLayout l = list(S1);
            for (final JSONObject x : R) {
                long a1 = x.optLong("qty_min"), b1 = x.optLong("qty_max");
                l.addView(li(av(x.optInt("icon_id", -1), x.optInt("item_id") < 0 ? "money" : "gift", 44), brName(x), "x" + (a1 == b1 ? fmt(a1) : fmt(a1) + "–" + fmt(b1)) + " · " + Content.plain(Math.round(x.optLong("rate")) / 100.0) + "%",
                        x.optString("hsd_days").isEmpty() ? chev() : tag("có hạn", 3), () -> edit(x)));
            }
            if (R.isEmpty()) {
                l.addView(empty("Chưa có dòng nào, bấm + để thêm"));
            }
            m.addView(l);
            sec(m, "Hạ thử");
            btns(m, btn("Hạ 1 lần", null, TONAL, () -> sim(R, 1)), btn("Hạ 100 lần", null, TONAL, () -> sim(R, 100)));
            add(m, text("Mỗi dòng tung riêng theo tỉ lệ, không phát quà.", 12, SUB, false), 6).setPadding(dp(4), 0, dp(4), 0);
            sim = list(S1);
            sim.setVisibility(View.GONE);
            add(m, sim, 10);
            JSONArray bs = BRW.optJSONArray("bosses");
            ArrayList<JSONObject> B = new ArrayList<JSONObject>();
            for (int i = 0; bs != null && i < bs.length(); i++) {
                JSONObject b = bs.optJSONObject(i);
                if (tier() > 0 ? b.optInt("tier") == tier() : b.optString("name").toLowerCase().contains(k.substring(2).toLowerCase())) {
                    B.add(b);
                }
            }
            sec(m, (tier() > 0 ? "Boss thuộc bậc này" : "Boss khớp tên") + " (" + B.size() + ")");
            LinearLayout bl = list(S1);
            for (JSONObject b : B) {
                bl.addView(li(null, b.optString("name"), "HP tối đa " + sh(b.optLong("hp")) + " · bậc " + b.optInt("tier"), null, null));
            }
            if (B.isEmpty()) {
                bl.addView(empty("Không có"));
            }
            m.addView(bl);
        }

        void sim(ArrayList<JSONObject> R, int n) {
            Random rd = new Random();
            LinkedHashMap<JSONObject, long[]> c = new LinkedHashMap<JSONObject, long[]>();
            for (int i = 0; i < n; i++) {
                for (JSONObject x : R) {
                    if (rd.nextDouble() * 10000 < x.optLong("rate")) {
                        long lo = x.optLong("qty_min"), hi = Math.max(lo, x.optLong("qty_max"));
                        long[] v = c.get(x);
                        if (v == null) {
                            c.put(x, v = new long[2]);
                        }
                        v[0]++;
                        v[1] += lo + (long) (rd.nextDouble() * (hi - lo + 1));
                    }
                }
            }
            sim.removeAllViews();
            sim.setVisibility(View.VISIBLE);
            for (Map.Entry<JSONObject, long[]> e : c.entrySet()) {
                sim.addView(li(av(e.getKey().optInt("icon_id", -1), "gift", 40), brName(e.getKey()), (n > 1 ? e.getValue()[0] + " lần · " : "") + "x" + fmt(e.getValue()[1]), null, null));
            }
            if (c.isEmpty()) {
                sim.addView(empty("Không rơi gì"));
            }
        }

        void edit(final JSONObject x) {
            final boolean nu = !x.has("id");
            LinearLayout b = col();
            final EditText it = field(b, "Vật phẩm (-1 vàng, -4 điểm sự kiện)", String.valueOf(x.optInt("item_id", -1)), null, NUM);
            final TextView nm = add(b, text(nu ? "" : brName(x), 13, SUB, false), 6);
            add(b, btn("Chọn từ thư viện", "search", OUT, () -> itemPicker(o -> {
                it.setText(String.valueOf(o.optInt("id")));
                nm.setText(o.optString("name"));
            })), 8);
            LinearLayout[] r1 = two(b);
            final EditText tr = field(r1[0], "Bậc (0 = chỉ 1 boss)", String.valueOf(x.optInt("tier", 1)), null, NUM);
            final EditText bo = field(r1[1], "Boss (trống = cả bậc)", x.optString("boss"), null, Ui.TXT);
            final EditText rt = field(b, "Tỉ lệ (/10.000)", String.valueOf(x.optLong("rate", 10000)), null, NUM);
            final TextView rp = add(b, text("", 12.5f, SUB, false), 4);
            final Runnable up = () -> rp.setText("= " + Content.plain(Ui.num(rt, 0) / 100.0) + "%");
            onText(rt, up);
            up.run();
            LinearLayout[] r2 = two(b);
            final EditText q1 = field(r2[0], "Số lượng từ", String.valueOf(x.optLong("qty_min", 1)), null, NUM);
            final EditText q2 = field(r2[1], "đến", String.valueOf(x.optLong("qty_max", 1)), null, NUM);
            LinearLayout[] r3 = two(b);
            final EditText hd = field(r3[0], "Hạn dùng (ngày)", x.optString("hsd_days"), "vd 3,7,15", Ui.TXT);
            final EditText pr = field(r3[1], "% vĩnh viễn", String.valueOf(x.optInt("perm_rate")), null, NUM);
            final Dialog[] dg = new Dialog[1];
            final Api.Ok done = r -> {
                closeAll();
                Api.call("bossrewards", null, res -> {
                    BRW = (JSONObject) res;
                    a.reload();
                }, Ui::toast);
            };
            LinearLayout save = btn(nu ? "Thêm" : "Lưu", null, FILL, () -> {
                JSONObject o = Api.o("tier", Ui.num(tr, 0), "boss", bo.getText().toString().trim(), "item_id", Ui.num(it, -1), "qty_min", Ui.num(q1, 1), "qty_max", Ui.num(q2, 1), "rate", Ui.num(rt, 0),
                        "hsd_days", hd.getText().toString().trim(), "perm_rate", Ui.num(pr, 0));
                if (!nu) {
                    Content.put(o, "id", x.optInt("id"));
                }
                act("bossreward/save", o, "Đã lưu", done);
            });
            if (nu) {
                add(b, save, 16);
            } else {
                btns(b, btn("Xoá", null, DANGER, () -> confirm("Xoá dòng thưởng?", null, "Xoá", true, () -> act("bossreward/delete", Api.o("id", x.optInt("id")), "Đã xoá", done))), save).setPadding(0, dp(12), 0, 0);
            }
            dg[0] = sheet(nu ? "Thêm dòng thưởng" : "Sửa dòng #" + x.optInt("id"), b, true);
        }
    }
}
