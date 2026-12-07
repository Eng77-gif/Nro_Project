package vn.nro.panel;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.LruCache;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/** Sân khấu xem trước: vẽ nhân vật mẫu + aura / hiệu ứng / thú cưỡi bằng ảnh của máy chủ, chạy hoạt ảnh khi đang hiện trên màn. Toạ độ vẽ theo cỡ x1 của game. */
final class Stage extends View {
    interface Painter {
        void paint(Canvas c, int t, float w, float h);
    }

    final float lw, lh;
    final int period;
    Painter p;
    int t;
    int fixW, bg = 0; // fixW > 0: rộng cố định (px), dùng trong khung cuộn ngang; bg = 0: vẽ cảnh trời + đất
    static final Paint PX = new Paint();
    static final Paint FILL = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect vis = new Rect();

    static {
        PX.setFilterBitmap(false);
        PX.setAntiAlias(false);
    }

    /** lw x lh: khung logic (x1), vd 240 x 110 như panel web. */
    Stage(Context c, float lw, float lh, int period, Painter p) {
        super(c);
        this.lw = lw;
        this.lh = lh;
        this.period = period;
        this.p = p;
    }

    private final Runnable tick = new Runnable() {
        public void run() {
            if (!isAttachedToWindow()) {
                return;
            }
            if (getGlobalVisibleRect(vis)) {
                t++;
                invalidate();
            }
            postDelayed(this, period);
        }
    };

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(tick);
        postDelayed(tick, period);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        int w = fixW > 0 ? fixW : MeasureSpec.getSize(ws);
        setMeasuredDimension(w, Math.round(w * lh / lw));
    }

    @Override
    protected void onDraw(Canvas c) {
        float k = getWidth() / lw;
        c.save();
        c.scale(k, k);
        float r = 12 / k * Ui.den;
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(new RectF(0, 0, lw, lh), r, r, android.graphics.Path.Direction.CW);
        c.clipPath(clip);
        if (bg != 0) {
            FILL.setColor(bg);
            c.drawRect(0, 0, lw, lh, FILL);
        } else {
            scene(c, lw, lh);
        }
        if (p != null) {
            try {
                p.paint(c, t, lw, lh);
            } catch (Exception ignored) {
            }
        }
        c.restore();
    }

    /** Cảnh nền: trời chuyển màu, đồi xa, nền cỏ (đỉnh cỏ ở h - 16, chân nhân vật đứng trên đó), đèn rọi giữa sân. */
    static void scene(Canvas c, float w, float h) {
        boolean d = Ui.dark;
        float g = h - 16;
        FILL.setShader(new android.graphics.LinearGradient(0, 0, 0, g, d ? 0xff0f1b33 : 0xff6fb8ee, d ? 0xff2a3f66 : 0xffcdeafc, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, g, FILL);
        FILL.setShader(null);
        if (d) { // vài ngôi sao cố định
            FILL.setColor(0x66ffffff);
            for (int i = 0; i < 14; i++) {
                c.drawCircle((i * 73 + 17) % w, (i * 37 + 9) % (g * 0.6f), i % 3 == 0 ? 0.9f : 0.6f, FILL);
            }
        }
        android.graphics.Path hill = new android.graphics.Path();
        hill.moveTo(0, g);
        hill.quadTo(w * 0.18f, g - h * 0.30f, w * 0.38f, g - h * 0.08f);
        hill.quadTo(w * 0.62f, g - h * 0.34f, w * 0.85f, g - h * 0.10f);
        hill.quadTo(w * 0.95f, g - h * 0.18f, w, g - h * 0.12f);
        hill.lineTo(w, g);
        hill.close();
        FILL.setColor(d ? 0xff1d2c49 : 0xff9fd0ef);
        c.drawPath(hill, FILL);
        FILL.setShader(new android.graphics.RadialGradient(w / 2, g, w * 0.32f, d ? 0x40ffd28a : 0x55ffffff, 0x00ffffff, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(0, g - h * 0.5f, w, g, FILL);
        FILL.setShader(null);
        FILL.setColor(d ? 0xff3a2c20 : 0xffb5814f);
        c.drawRect(0, g, w, h, FILL);
        FILL.setColor(d ? 0xff3f7a3a : 0xff69b84a);
        c.drawRect(0, g, w, g + 3, FILL);
        FILL.setColor(d ? 0xff2f5e2c : 0xff4f9a37);
        for (float x = 2; x < w; x += 6) {
            c.drawRect(x, g + 3, x + 2, g + 4, FILL);
        }
    }

    // ---------------------------------------------------------------- ảnh (tải một lần, khung tự vẽ lại theo nhịp)

    static final LruCache<String, Bitmap> IMG = new LruCache<String, Bitmap>(300);
    static final HashSet<String> PENDING = new HashSet<String>(), BAD = new HashSet<String>();

    /** Ảnh theo đường dẫn máy chủ (vd "icon/123", "ibn/aura_1_0", "fx/eff/5"); null khi chưa có. */
    static Bitmap img(final String path) {
        Bitmap b = IMG.get(path);
        if (b != null || BAD.contains(path) || PENDING.contains(path)) {
            return b;
        }
        PENDING.add(path);
        final String url = Api.base + path;
        Api.POOL.execute(() -> {
            Bitmap bm = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(15000);
                if (c.getResponseCode() == 200) {
                    InputStream in = c.getInputStream();
                    bm = BitmapFactory.decodeStream(in);
                    in.close();
                }
            } catch (Exception ignored) {
            }
            final Bitmap f = bm;
            Api.UI.post(() -> {
                PENDING.remove(path);
                if (f != null) {
                    IMG.put(path, f);
                } else {
                    BAD.add(path);
                }
            });
        });
        return null;
    }

    /** Vẽ ảnh x2 ở toạ độ x1, góc trái trên (x, y). */
    static void draw(Canvas c, Bitmap b, float x, float y) {
        if (b != null) {
            c.drawBitmap(b, null, new RectF(x, y, x + b.getWidth() / 2f, y + b.getHeight() / 2f), PX);
        }
    }

    static void shadow(Canvas c, float ax, float ay) {
        FILL.setColor(0x55000000);
        c.drawOval(new RectF(ax - 16, ay - 4, ax + 16, ay + 4), FILL);
    }

    // ---------------------------------------------------------------- nhân vật mẫu (đầu 64, thân 57, chân 58)

    static final int[] OUTFIT = {64, 57, 58};
    static final int[][] STAND = {{0, -13, 34}, {1, -8, 10}, {1, -9, 16}};
    static final HashMap<Integer, JSONArray> PARTS = new HashMap<Integer, JSONArray>();
    static final HashSet<Integer> PASK = new HashSet<Integer>();

    /** Tải dữ liệu part (boss/parts) cho các mã chưa có, mỗi lần tối đa 60. */
    static void parts(int... ids) {
        final ArrayList<Integer> need = new ArrayList<Integer>();
        for (int id : ids) {
            if (id >= 0 && !PARTS.containsKey(id) && PASK.add(id)) {
                need.add(id);
            }
        }
        for (int i = 0; i < need.size(); i += 60) {
            final java.util.List<Integer> part = need.subList(i, Math.min(need.size(), i + 60));
            StringBuilder q = new StringBuilder();
            for (int id : part) {
                q.append(q.length() == 0 ? "" : ",").append(id);
            }
            final ArrayList<Integer> ask = new ArrayList<Integer>(part);
            Api.call("boss/parts?ids=" + q, null, r -> {
                JSONArray l = (JSONArray) r;
                for (int k = 0; k < l.length(); k++) {
                    JSONObject o = l.getJSONObject(k);
                    try {
                        PARTS.put(o.optInt("id"), new JSONArray(o.optString("data")));
                    } catch (Exception ignored) {
                    }
                }
            }, m -> PASK.removeAll(ask));
        }
    }

    /** Nhân vật mẫu đứng, chân tại (cx, cy). */
    static void character(Canvas c, float cx, float cy) {
        character(c, OUTFIT, cx, cy);
    }

    /** Nhân vật đứng theo trang phục [đầu, thân, chân, ...], chân tại (cx, cy). */
    static void character(Canvas c, int[] outfit, float cx, float cy) {
        parts(outfit[0], outfit[1], outfit[2]);
        int[][] order = {{outfit[2], 1}, {outfit[1], 2}, {outfit[0], 0}};
        for (int[] o : order) {
            JSONArray p = PARTS.get(o[0]);
            int[] ci = STAND[o[1]];
            JSONArray e = p == null ? null : p.optJSONArray(ci[0]);
            if (e == null) {
                continue;
            }
            draw(c, img("icon/" + e.optInt(0)), cx + ci[1] + e.optInt(1), cy - ci[2] + e.optInt(2));
        }
    }

    // ---------------------------------------------------------------- quái (mob/sprite: imgs [i,x,y,w,h], frames [[dx,dy,img]...]; ảnh /mobimg là x2)

    static final HashMap<Integer, JSONObject> MOB = new HashMap<Integer, JSONObject>();
    static final HashSet<Integer> MASK = new HashSet<Integer>();

    static JSONObject mob(final int id) {
        JSONObject d = MOB.get(id);
        if (d == null && MASK.add(id)) {
            Api.call("mob/sprite?id=" + id, null, r -> MOB.put(id, (JSONObject) r), m -> MOB.put(id, Api.o("sheet", true)));
        }
        return d;
    }

    static int mobFrames(int id) {
        JSONObject d = mob(id);
        JSONArray f = d == null || d.optBoolean("sheet") ? null : d.optJSONArray("frames");
        return f == null ? 0 : f.length();
    }

    /** Khung f của quái, chân tại (x, y). */
    static void mobFrame(Canvas c, int id, int f, float x, float y) {
        JSONObject d = mob(id);
        Bitmap b = d == null ? null : img("mobimg/" + id);
        if (b == null) {
            return;
        }
        JSONArray fr = d.optBoolean("sheet") ? null : d.optJSONArray("frames"), imgs = d.optJSONArray("imgs");
        if (fr == null || fr.length() == 0 || imgs == null) {
            float k = Math.min(1, 60f / b.getHeight()), w = b.getWidth() / 2f * k, h = b.getHeight() / 2f * k;
            c.drawBitmap(b, null, new RectF(x - w / 2, y - h, x + w / 2, y), PX);
            return;
        }
        JSONArray one = fr.optJSONArray(((f % fr.length()) + fr.length()) % fr.length());
        for (int i = 0; one != null && i < one.length(); i++) {
            JSONArray p = one.optJSONArray(i), ii = p == null ? null : imgs.optJSONArray(p.optInt(2));
            if (ii == null) {
                continue;
            }
            int sx = ii.optInt(1), sy = ii.optInt(2), w = ii.optInt(3), h = ii.optInt(4);
            float dx = x + p.optInt(0), dy = y + p.optInt(1);
            c.drawBitmap(b, new Rect(sx * 2, sy * 2, (sx + w) * 2, (sy + h) * 2), new RectF(dx, dy, dx + w, dy + h), PX);
        }
    }

    /** Khung của dải ảnh (dọc nếu cao >= rộng), giữa-đáy tại (x, y). */
    static void strip(Canvas c, Bitmap b, int n, int t, float x, float y) {
        if (b == null || n <= 0) {
            return;
        }
        boolean v = b.getHeight() >= b.getWidth();
        int fw = v ? b.getWidth() : b.getWidth() / n, fh = v ? b.getHeight() / n : b.getHeight(), k = t % n;
        Rect src = new Rect(v ? 0 : k * fw, v ? k * fh : 0, (v ? 0 : k * fw) + fw, (v ? k * fh : 0) + fh);
        c.drawBitmap(b, src, new RectF(x - fw / 4f, y - fh / 2f, x + fw / 4f, y), PX);
    }

    static float stripH(Bitmap b, int n) {
        return b == null || n <= 0 ? 0 : (b.getHeight() >= b.getWidth() ? b.getHeight() / (float) n : b.getHeight()) / 2f;
    }

    // ---------------------------------------------------------------- hiệu ứng (DataEffect: imgs [id,x,y,w,h], frames [[dx,dy,img]...], anim {tên: [khung...]})

    static final HashMap<Integer, JSONObject> FX = new HashMap<Integer, JSONObject>();
    static final HashSet<Integer> FXASK = new HashSet<Integer>();

    static JSONObject fx(final int id) {
        JSONObject d = FX.get(id);
        if (d == null && FXASK.add(id)) {
            Api.call("fxdata?id=" + id, null, r -> FX.put(id, (JSONObject) r), m -> FX.put(id, new JSONObject()));
        }
        return d;
    }

    /** Dãy khung theo tên hoạt ảnh, lùi về "2" / "all" / tên đầu tiên. */
    static JSONArray seq(JSONObject d, String st) {
        JSONObject a = d == null ? null : d.optJSONObject("anim");
        if (a == null || a.length() == 0) {
            return null;
        }
        JSONArray s = st != null ? a.optJSONArray(st) : null;
        if (s == null) {
            s = a.optJSONArray("2");
        }
        if (s == null) {
            s = a.optJSONArray("all");
        }
        if (s == null) {
            s = a.optJSONArray(a.keys().next());
        }
        return s;
    }

    static void fxFrame(Canvas c, int id, JSONArray seq, int t, float ax, float ay) {
        JSONObject d = fx(id);
        Bitmap b = img("fx/eff/" + id);
        if (d == null || b == null || seq == null || seq.length() == 0) {
            return;
        }
        JSONArray fr = d.optJSONArray("frames").optJSONArray(seq.optInt(t % seq.length()));
        JSONArray imgs = d.optJSONArray("imgs");
        for (int i = 0; fr != null && i < fr.length(); i++) {
            JSONArray e = fr.optJSONArray(i);
            JSONArray ii = find(imgs, e.optInt(2));
            if (ii != null) {
                float dx = ax + e.optInt(0), dy = ay + e.optInt(1);
                c.drawBitmap(b, new Rect(ii.optInt(1) * 2, ii.optInt(2) * 2, (ii.optInt(1) + ii.optInt(3)) * 2, (ii.optInt(2) + ii.optInt(4)) * 2), new RectF(dx, dy, dx + ii.optInt(3), dy + ii.optInt(4)), PX);
            }
        }
    }

    static JSONArray find(JSONArray imgs, int id) {
        for (int i = 0; imgs != null && i < imgs.length(); i++) {
            if (imgs.optJSONArray(i).optInt(0) == id) {
                return imgs.optJSONArray(i);
            }
        }
        return null;
    }

    /** Đáy hình hiệu ứng thấp nhất (để đặt danh hiệu ngay trên đầu); NaN khi chưa có dữ liệu. */
    static float bottom(int id) {
        JSONObject d = fx(id);
        if (d == null || d.optJSONArray("frames") == null) {
            return Float.NaN;
        }
        float bot = Float.NEGATIVE_INFINITY;
        JSONArray F = d.optJSONArray("frames"), imgs = d.optJSONArray("imgs");
        for (int i = 0; i < F.length(); i++) {
            JSONArray fr = F.optJSONArray(i);
            for (int j = 0; fr != null && j < fr.length(); j++) {
                JSONArray ii = find(imgs, fr.optJSONArray(j).optInt(2));
                if (ii != null) {
                    bot = Math.max(bot, fr.optJSONArray(j).optInt(1) + ii.optInt(4));
                }
            }
        }
        return bot;
    }

    // ---------------------------------------------------------------- cảnh dùng chung

    static int auraN(JSONArray auras, int id, String k) {
        for (int i = 0; auras != null && i < auras.length(); i++) {
            if (auras.optJSONObject(i).optInt("id") == id) {
                return auras.optJSONObject(i).optInt(k);
            }
        }
        return 0;
    }

    /** Aura: lớp 0 sau nhân vật, lớp 1 trước, neo dưới chân. */
    static Painter aura(final JSONArray auras, final int[] id) {
        return (c, t, w, h) -> {
            float ax = w / 2, ay = h - 10;
            shadow(c, ax, ay);
            int a = id[0];
            if (a >= 0) {
                strip(c, img("ibn/aura_" + a + "_0"), auraN(auras, a, "n0"), t / 2, ax, ay);
            }
            character(c, ax, ay);
            if (a >= 0) {
                strip(c, img("ibn/aura_" + a + "_1"), auraN(auras, a, "n1"), t / 2, ax, ay + 2);
            }
        };
    }

    /** Hiệu ứng gắn ở chân (head = false) hoặc trên đầu. */
    static Painter effect(final int id, final String[] anim, final boolean[] head) {
        return (c, t, w, h) -> {
            float ax = w / 2, ay = h - 10;
            shadow(c, ax, ay);
            character(c, ax, ay);
            fxFrame(c, id, seq(fx(id), anim[0]), t, ax, head[0] ? ay - 48 : ay);
        };
    }

    /** Danh hiệu: đáy hình đặt ngay trên đỉnh đầu (đầu cao ~50). */
    static Painter title(final int id) {
        return (c, t, w, h) -> {
            float ax = w / 2, ay = h - 8;
            shadow(c, ax, ay);
            character(c, ax, ay);
            float b = bottom(id);
            float hy = Float.isNaN(b) || Float.isInfinite(b) ? -48 : -50 - b;
            JSONObject d = fx(id);
            JSONObject an = d == null ? null : d.optJSONObject("anim");
            JSONArray s = an == null ? null : an.has("all") ? an.optJSONArray("all") : an.has("1") ? an.optJSONArray("1") : seq(d, null);
            fxFrame(c, id, s, t, ax, ay + hy);
        };
    }

    /** Đeo lưng dạng khung icon chạy vòng (cờ thường). */
    static Painter flag(final int[] frames, final int fxId, final String[] st) {
        return (c, t, w, h) -> {
            float ax = w / 2, ay = h - 14;
            shadow(c, ax, ay);
            if (frames.length > 0) {
                Bitmap m = img("icon/" + frames[(t / 2) % frames.length]);
                if (m != null) {
                    int[] k = box(m);
                    draw(c, m, ax - 6 - k[0] / 2f, ay - 20 - k[1] / 2f);
                }
            }
            if (fxId >= 0) {
                fxFrame(c, fxId, seq(fx(fxId), st[0]), t, ax, ay);
            }
            character(c, ax, ay);
        };
    }

    /** Thú cưỡi: lớp 0 sau, lớp 1 trước, nhân vật ngồi giữa khung. */
    static Painter mount(final int part, final int n0, final int n1) {
        return (c, t, w, h) -> {
            float ax = w / 2, ay = h - 14;
            shadow(c, ax, ay);
            Bitmap i0 = n0 > 0 ? img("ibn/mount_" + part + "_0") : null, i1 = n1 > 0 ? img("ibn/mount_" + part + "_1") : null;
            int k = t / 2;
            strip(c, i0, n0, k, ax, ay - 24 + stripH(i0, n0) / 2);
            character(c, ax, ay - 24);
            strip(c, i1, n1, k, ax, ay - 24 + stripH(i1, n1) / 2);
        };
    }

    static final HashMap<Bitmap, int[]> BOX = new HashMap<Bitmap, int[]>();

    /** Phải-dưới của phần có màu (ảnh cờ chỉ vẽ ở nửa trên khung), theo pixel ảnh x2. */
    static int[] box(Bitmap m) {
        int[] r = BOX.get(m);
        if (r == null) {
            int R = 0, B = 0;
            for (int y = 0; y < m.getHeight(); y++) {
                for (int x = 0; x < m.getWidth(); x++) {
                    if ((m.getPixel(x, y) >>> 24) > 8) {
                        R = Math.max(R, x + 1);
                        B = Math.max(B, y + 1);
                    }
                }
            }
            r = new int[]{R == 0 ? m.getWidth() : R, B == 0 ? m.getHeight() : B};
            BOX.put(m, r);
        }
        return r;
    }
}
