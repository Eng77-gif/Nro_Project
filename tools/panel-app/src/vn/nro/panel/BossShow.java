package vn.nro.panel;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;

import static vn.nro.panel.Ui.*;

/** Sân khấu trình diễn boss: boss diễn lần lượt các chiêu lên mộc nhân. Ảnh chiêu là dải khung dọc của client (/skillfx/n), kaioken dùng hiệu ứng 1027 của server. */
final class BossShow extends Screen {

    // ---------------------------------------------------------------- bộ diễn chiêu (dùng cả ở trang sửa boss)

    static final int[] MONKEY = {192, 195, 196, 199, 197, 200, 198}; // đầu khỉ theo cấp, thân 193, chân 194
    static final int[] FRAMES = new int[25]; // số khung của từng ảnh chiêu
    static final int BALL0 = 0, BALL24 = 1, BALL17 = 2, DAM = 3, KAIO = 4, KAME = 5, LIEN = 6, QCKK = 7, LAZE = 8, TUSAT = 9, KHIEN = 10, TAITAO = 11, BIEN = 12, KHAC = 13;
    static final int[] DUR = {1000, 1000, 1000, 420, 1300, 2000, 1500, 2700, 1900, 2300, 1800, 1800, 2600, 900};
    static final Paint ADD = new Paint(), FX = new Paint(Paint.ANTI_ALIAS_FLAG), TXT = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        int[][] n = {{0, 4}, {2, 4}, {11, 4}, {12, 4}, {13, 4}, {16, 4}, {17, 6}, {18, 2}, {19, 6}, {20, 5}, {24, 6}};
        for (int[] x : n) {
            FRAMES[x[0]] = x[1];
        }
        ADD.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        ADD.setFilterBitmap(false);
        TXT.setFakeBoldText(true);
    }

    static int kind(int skill) {
        switch (skill) {
            case 1: return BALL0;
            case 3: return BALL24;
            case 5: return BALL17;
            case 0: case 2: case 4: case 17: return DAM;
            case 9: return KAIO;
            case 24: return KAME;
            case 25: return LIEN;
            case 10: return QCKK;
            case 11: return LAZE;
            case 14: return TUSAT;
            case 19: return KHIEN;
            case 8: return TAITAO;
            case 13: return BIEN;
            default: return KHAC;
        }
    }

    /** Khung f của ảnh chiêu n, tâm (x, y) toạ độ x1; ảnh x2 nên chia đôi; sx kéo dài ngang (thân tia). */
    static void sfx(Canvas c, int n, int f, float x, float y, float k, float sx, Paint p) {
        Bitmap im = Stage.img("skillfx/" + n);
        int N = FRAMES[n];
        if (im == null || N == 0) {
            return;
        }
        float fh = im.getHeight() / (float) N, w = im.getWidth() / 2f * k * sx, h = fh / 2 * k;
        int ff = ((f % N) + N) % N;
        c.drawBitmap(im, new Rect(0, Math.round(fh * ff), im.getWidth(), Math.round(fh * (ff + 1))), new RectF(x - w / 2, y - h / 2, x + w / 2, y + h / 2), p);
    }

    static void sfx(Canvas c, int n, int f, float x, float y, float k) {
        sfx(c, n, f, x, y, k, 1, Stage.PX);
    }

    static final class Player {
        JSONArray skills = new JSONArray(); // [[mã, cấp, hồi], ...]
        int cur = -1;
        long t0;
        boolean auto;
        float cx, cy, tx, w; // vị trí boss, điểm trúng chiêu, bề rộng sân (x1)
        long hp;
        boolean pending; // đã hẹn chuyển chiêu, tránh hẹn trùng giữa các khung vẽ
        Runnable changed; // gọi khi đổi chiêu (để tô chip đang diễn)

        void set(JSONArray s) {
            skills = s == null ? new JSONArray() : s;
            if (cur >= skills.length()) {
                stop();
            }
        }

        void play(int i) {
            if (skills.length() == 0) {
                stop();
                return;
            }
            for (int n = 0; n < FRAMES.length; n++) {
                if (FRAMES[n] > 0) {
                    Stage.img("skillfx/" + n);
                }
            }
            Stage.fx(1027);
            Stage.img("fx/eff/1027");
            Stage.parts(192, 193, 194, 195, 196, 197, 198, 199, 200);
            cur = i % skills.length();
            t0 = System.currentTimeMillis();
            if (changed != null) {
                changed.run();
            }
        }

        void stop() {
            boolean was = cur >= 0;
            cur = -1;
            auto = false;
            if (was && changed != null) {
                changed.run();
            }
        }

        int id() {
            JSONArray s = cur < 0 ? null : skills.optJSONArray(cur);
            return s == null ? -1 : s.optInt(0);
        }

        int lv() {
            JSONArray s = cur < 0 ? null : skills.optJSONArray(cur);
            return s == null ? 0 : s.optInt(1, 1);
        }

        /** Cấp biến khỉ đang diễn (0 = không), để sân khấu thay trang phục. */
        int monkey() {
            return cur >= 0 && kind(id()) == BIEN ? Math.max(1, lv()) : 0;
        }

        static int[] monkeyOutfit(int lv) {
            return new int[]{MONKEY[Math.min(6, Math.max(0, lv - 1))], 193, 194};
        }

        void draw(Canvas c) {
            if (cur < 0) {
                return;
            }
            int k = kind(id());
            long el = System.currentTimeMillis() - t0;
            if (el >= DUR[k] + (auto ? 450 : 0) && !pending) {
                pending = true;
                Api.UI.post(() -> {
                    pending = false;
                    if (cur < 0) {
                        return;
                    }
                    if (auto) {
                        play(cur + 1);
                    } else {
                        stop();
                    }
                });
            }
            if (el >= DUR[k]) {
                return;
            }
            int t = (int) Math.min(el, DUR[k]);
            float hx = cx + 12, hy = cy - 20;
            switch (k) {
                case BALL0: case BALL24: case BALL17: {
                    int n = k == BALL0 ? 0 : k == BALL24 ? 24 : 17;
                    float s = k == BALL0 ? .55f : k == BALL24 ? .4f : .6f;
                    if (t < 620) {
                        sfx(c, n, t / 70, hx + (tx - hx) * t / 620f, hy, s);
                    } else {
                        sfx(c, 19, (t - 620) / 60, tx, hy, .7f);
                    }
                    break;
                }
                case DAM:
                    sfx(c, 19, t / 70, cx + 22, cy - 20, .6f);
                    break;
                case KAIO: {
                    JSONObject d = Stage.fx(1027);
                    JSONObject an = d == null ? null : d.optJSONObject("anim");
                    JSONArray seq = an == null ? null : an.has("all") ? an.optJSONArray("all") : an.has("1") ? an.optJSONArray("1") : Stage.seq(d, null);
                    Stage.fxFrame(c, 1027, seq, t / 100, cx, cy - 14);
                    if (t > 500) {
                        sfx(c, 19, (t - 500) / 70, cx + 22, cy - 20, .6f);
                    }
                    break;
                }
                case KAME: {
                    float kx = cx + 14, ky = cy - 22, end = w - 14;
                    if (t < 700) {
                        sfx(c, 11, t / 90, kx + 6, ky, .25f + t / 2000f);
                    } else {
                        float s = .7f, L = Math.min(1, (t - 700) / 350f) * (end - kx - 24);
                        sfx(c, 12, t / 60, kx + 24 + L / 2, ky, s, L / (80 * s), Stage.PX);
                        sfx(c, 11, t / 60, kx + 8, ky, s);
                        sfx(c, 13, t / 60, kx + 24 + L, ky, s);
                    }
                    break;
                }
                case LIEN:
                    for (int i = 0; i < 8; i++) {
                        int u = t - i * 130;
                        if (u < 0 || u > 520) {
                            continue;
                        }
                        float y = cy - 26 + ((i * 7) % 14);
                        if (u < 380) {
                            sfx(c, 17, u / 60, hx + (tx - hx) * u / 380f, y, .55f);
                        } else {
                            sfx(c, 19, (u - 380) / 40, tx, y, .5f);
                        }
                    }
                    break;
                case QCKK: {
                    float ox = cx, oy = cy - 50, ty = cy - 24;
                    if (t < 1500) {
                        sfx(c, 18, t / 140, ox, oy, .12f + t / 4500f);
                    } else if (t < 2100) {
                        float u = (t - 1500) / 600f;
                        sfx(c, 18, t / 100, ox + (tx - ox) * u, oy + (ty - oy) * u, .45f);
                    } else {
                        sfx(c, 20, (t - 2100) / 120, tx, ty - 14, .6f);
                    }
                    break;
                }
                case LAZE: {
                    float lx = cx + 14, ly = cy - 22, end = w - 14;
                    if (t < 900) {
                        sfx(c, 16, t / 120, lx + 8, ly, .6f);
                    } else {
                        float L = Math.min(1, (t - 900) / 250f) * (end - lx - 16);
                        sfx(c, 12, t / 50, lx + 16 + L / 2, ly, .35f, L / 28, ADD);
                        sfx(c, 16, 1, lx + 8, ly, .6f);
                    }
                    break;
                }
                case TUSAT:
                    if (t < 1500) {
                        float al = .25f + .25f * (float) Math.sin(t / 60.0);
                        FX.setStyle(Paint.Style.FILL);
                        FX.setColor(((int) (al * 255) << 24) | 0xfff0c8);
                        c.drawOval(new RectF(cx - 20 - t / 90f, cy - 22 - 26 - t / 90f, cx + 20 + t / 90f, cy - 22 + 26 + t / 90f), FX);
                    } else {
                        sfx(c, 20, (t - 1500) / 150, cx, cy - 18, .55f);
                    }
                    break;
                case KHIEN: {
                    float al = Math.min(1, t / 250f) * (t > 1500 ? (1800 - t) / 300f : 1);
                    float r = 30 + (float) Math.sin(t / 90.0);
                    FX.setStyle(Paint.Style.FILL);
                    FX.setColor(((int) (.18f * al * 255) << 24) | 0x78c8ff);
                    c.drawCircle(cx, cy - 22, r, FX);
                    FX.setStyle(Paint.Style.STROKE);
                    FX.setStrokeWidth(2);
                    FX.setColor(((int) (.85f * al * 255) << 24) | 0x8cdcff);
                    c.drawCircle(cx, cy - 22, r, FX);
                    break;
                }
                case TAITAO:
                    TXT.setTextSize(9);
                    TXT.setTextAlign(Paint.Align.CENTER);
                    for (int i = 0; i < 4; i++) {
                        float u = (t - i * 380) / 900f;
                        if (u < 0 || u > 1) {
                            continue;
                        }
                        TXT.setColor(((int) ((1 - u) * 255) << 24) | 0x78ff8c);
                        c.drawText("+" + sh(Math.round(Math.max(1, hp) * .05)), cx + (i % 2 == 1 ? 8 : -8), cy - 50 - u * 24, TXT); // game hiện số HP hồi lên
                    }
                    break;
                case BIEN:
                    if (t < 350) {
                        FX.setStyle(Paint.Style.FILL);
                        FX.setColor(((int) (.8f * (1 - t / 350f) * 255) << 24) | 0xffffff);
                        c.drawCircle(cx, cy - 24, 36, FX);
                    }
                    break;
                default:
            }
        }

        /** Tên chiêu đang diễn ở góc trái dưới. */
        void caption(Canvas c, float h) {
            if (cur < 0) {
                return;
            }
            JSONObject s = World.skill(id());
            String n = (s == null ? "Kỹ năng " + id() : s.optString("name")) + " · cấp " + lv();
            TXT.setTextSize(10);
            TXT.setTextAlign(Paint.Align.LEFT);
            TXT.setStyle(Paint.Style.STROKE);
            TXT.setStrokeWidth(3);
            TXT.setColor(0xaa000000);
            c.drawText(n, 6, h - 4, TXT);
            TXT.setStyle(Paint.Style.FILL);
            TXT.setColor(0xffffd27a);
            c.drawText(n, 6, h - 4, TXT);
        }
    }

    /** Hàng chip: Tự diễn + từng chiêu; tô chip đang diễn. */
    static HorizontalScrollView controls(LinearLayout m, final Player p) {
        JSONArray s = p.skills;
        String[][] o = new String[s.length() + 2][];
        o[0] = new String[]{"auto", "Tự diễn"};
        for (int i = 0; i < s.length(); i++) {
            JSONObject k = World.skill(s.optJSONArray(i).optInt(0));
            o[i + 1] = new String[]{String.valueOf(i), (k == null ? "Kỹ năng " + s.optJSONArray(i).optInt(0) : k.optString("name"))};
        }
        o[s.length() + 1] = new String[]{"stop", "Dừng"};
        final HorizontalScrollView hs = chips(m, o, p.auto ? "auto" : p.cur >= 0 ? String.valueOf(p.cur) : "", k -> {
            if (k.equals("auto")) {
                p.auto = true;
                p.play(0);
            } else if (k.equals("stop")) {
                p.stop();
            } else {
                p.auto = false;
                p.play(Integer.parseInt(k));
            }
        });
        p.changed = () -> chipSel((LinearLayout) hs.getChildAt(0), p.auto ? "auto" : p.cur >= 0 ? String.valueOf(p.cur) : "");
        return hs;
    }

    // ---------------------------------------------------------------- màn sân khấu

    static final int DUMMY = 0; // quái Mộc nhân
    int sel = Integer.MIN_VALUE, lv;
    JSONObject cur;
    final Player P = new Player();
    String q = "";

    BossShow() {
        super("bosses", "Sân khấu boss", true);
    }

    @Override
    String sub() {
        return "Boss diễn chiêu lên mộc nhân";
    }

    @Override
    void build(final LinearLayout m) {
        if (World.BOSSES == null || World.SKILLS == null) {
            final LinearLayout box = col();
            m.addView(box);
            box.addView(skeleton(4));
            Api.call("boss/edit/skills", null, s -> {
                JSONArray l = (JSONArray) s;
                World.SKILLS = new JSONArray();
                HashSet<Integer> seen = new HashSet<Integer>();
                for (int i = 0; i < l.length(); i++) {
                    if (seen.add(l.optJSONObject(i).optInt("id"))) {
                        World.SKILLS.put(l.optJSONObject(i));
                    }
                }
                get("boss/edit/list", box, r -> {
                    World.BOSSES = (JSONArray) r;
                    a.reload();
                });
            }, e -> box.addView(empty(e)));
            return;
        }
        if (sel == Integer.MIN_VALUE && World.BOSSES.length() > 0) {
            pick(World.BOSSES.optJSONObject(0).optInt("id"));
            m.addView(skeleton(4));
            return;
        }
        final JSONObject f = cur == null ? null : cur.optJSONArray("forms").optJSONObject(lv);
        final JSONObject e = f == null ? null : f.optJSONObject("cur");
        final int[] out = World.outfit(e);
        final String name = e == null ? "" : e.optString("name");
        JSONArray hp = e == null ? null : e.optJSONArray("hp");
        P.hp = hp == null ? 0 : hp.optLong(0);
        final long dame = e == null ? 0 : e.optLong("dame");
        Stage st = new Stage(a, 240, 120, 40, (c, t, w, h) -> {
            float gy = h - 12, dx = w - 40;
            P.cx = Math.round(w * 0.3f);
            P.cy = gy;
            P.tx = dx;
            P.w = w;
            Stage.shadow(c, dx, gy + 1);
            Stage.mobFrame(c, DUMMY, 0, dx, gy);
            Stage.shadow(c, P.cx, gy + 1);
            int mk = P.monkey();
            Stage.character(c, mk > 0 ? Player.monkeyOutfit(mk) : out, P.cx, gy);
            World.label(c, name, P.cx, 14, 0xffffd27a);
            World.label(c, "HP " + sh(P.hp) + " · SĐ " + sh(dame), P.cx, 27, 0xffff9aa8);
            P.draw(c);
            P.caption(c, h);
        });
        m.addView(st);
        if (e == null) {
            add(m, empty("Không đọc được boss này"), 8);
        } else {
            JSONArray forms = cur.optJSONArray("forms");
            if (forms.length() > 1) {
                String[][] o = new String[forms.length()][];
                for (int i = 0; i < o.length; i++) {
                    o[i] = new String[]{String.valueOf(i), "F" + i + ": " + forms.optJSONObject(i).optJSONObject("cur").optString("name")};
                }
                chips(m, o, String.valueOf(lv), k -> {
                    lv = Integer.parseInt(k);
                    P.stop();
                    P.auto = true;
                    a.reload();
                }).setPadding(0, dp(10), 0, 0);
            }
            P.set(e.optJSONArray("skills"));
            if (P.skills.length() == 0) {
                add(m, text("Dạng này không có kỹ năng.", 13, SUB, false), 10).setPadding(dp(4), 0, 0, 0);
            } else {
                controls(m, P).setPadding(0, dp(10), 0, 0);
                if (P.auto && P.cur < 0) {
                    P.play(0);
                }
            }
            btns(m, btn("Sửa boss này", "tool", TONAL, () -> a.open(new World.Boss(sel, name))));
        }
        sec(m, "Chọn boss (" + World.BOSSES.length() + ")");
        final android.widget.EditText se = search(m, "Tên hoặc mã boss", null);
        se.setText(q);
        final LinearLayout lst = list(S1);
        add(m, lst, 10);
        fill(lst);
        onText(se, () -> {
            q = se.getText().toString().trim().toLowerCase(VI);
            fill(lst);
        });
    }

    void fill(LinearLayout lst) {
        lst.removeAllViews();
        int n = 0;
        for (int i = 0; i < World.BOSSES.length() && n < 200; i++) {
            final JSONObject b = World.BOSSES.optJSONObject(i);
            if (!q.isEmpty() && !(b.optInt("id") + " " + b.optString("name")).toLowerCase(VI).contains(q)) {
                continue;
            }
            n++;
            lst.addView(li(World.bossIcon(World.outfit(b)), b.optString("name"), "#" + b.optInt("id") + " · " + b.optInt("forms") + " dạng · HP " + sh(b.optLong("hp")),
                    b.optInt("id") == sel ? tag("đang diễn", 3) : null, () -> pick(b.optInt("id"))));
        }
        if (n == 0) {
            lst.addView(empty("Không có boss phù hợp"));
        }
    }

    void pick(final int id) {
        Api.call("boss/edit/get?id=" + id, null, r -> {
            sel = id;
            cur = (JSONObject) r;
            lv = 0;
            P.stop();
            P.auto = true;
            a.reload();
        }, msg -> {
            sel = id;
            cur = null;
            toast(msg);
            a.reload();
        });
    }
}
