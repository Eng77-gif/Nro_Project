package vn.nro.panel;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Gọi API JSON của panel (/api/...) trên máy chủ game, giữ phiên đăng nhập bằng cookie panel_token. */
final class Api {
    interface Ok {
        void run(Object r) throws Exception;
    }

    interface Fail {
        void run(String msg);
    }

    static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    static final Handler UI = new Handler(Looper.getMainLooper());
    static MainActivity app;
    static String base; // http://host:port/
    static volatile String token;

    static void call(final String path, final JSONObject body, final Ok ok, final Fail fail) {
        final String url = base + "api/" + path;
        POOL.execute(new Runnable() {
            public void run() {
                Object res = null;
                String err = null;
                int code = 0;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(25000);
                    String t = token;
                    if (t != null) {
                        c.setRequestProperty("Cookie", "panel_token=" + t);
                    }
                    if (body != null) {
                        c.setRequestMethod("POST");
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/json");
                        c.setRequestProperty("X-Panel", "panel"); // máy chủ chỉ nhận POST có header này
                        OutputStream o = c.getOutputStream();
                        o.write(body.toString().getBytes("UTF-8"));
                        o.close();
                    }
                    code = c.getResponseCode();
                    List<String> sc = c.getHeaderFields().get("Set-Cookie");
                    if (sc != null) {
                        for (String h : sc) {
                            if (h.startsWith("panel_token=")) {
                                String v = h.substring(12, h.indexOf(';') < 0 ? h.length() : h.indexOf(';'));
                                token = v.isEmpty() ? null : v;
                                app.saveToken(token);
                            }
                        }
                    }
                    String s = read(code >= 400 ? c.getErrorStream() : c.getInputStream());
                    res = s.trim().isEmpty() ? new JSONObject() : new JSONTokener(s).nextValue();
                    if (code >= 400 || (res instanceof JSONObject && ((JSONObject) res).has("error"))) {
                        err = res instanceof JSONObject ? ((JSONObject) res).optString("error", "Lỗi " + code) : "Lỗi " + code;
                    }
                } catch (Exception e) {
                    err = code == 0 ? "Không kết nối được máy chủ" : "Lỗi " + code;
                }
                final Object r = res;
                final String er = err;
                final int cd = code;
                UI.post(new Runnable() {
                    public void run() {
                        if (er != null) {
                            if (cd == 401 && !path.equals("login")) {
                                app.saveToken(null);
                                app.showLogin();
                            } else if (fail != null) {
                                fail.run(er);
                            } else {
                                Ui.toast(er);
                            }
                            return;
                        }
                        try {
                            ok.run(r);
                        } catch (Exception e) {
                            Ui.toast("Dữ liệu lạ từ máy chủ: " + e.getMessage());
                        }
                    }
                });
            }
        });
    }

    static String read(InputStream in) throws Exception {
        if (in == null) {
            return "";
        }
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            b.write(buf, 0, n);
        }
        in.close();
        return b.toString("UTF-8");
    }

    /** Chuỗi truy vấn: q("a", "1", "b", "x y") -> "a=1&b=x+y". */
    static String q(String... kv) {
        StringBuilder sb = new StringBuilder();
        try {
            for (int i = 0; i + 1 < kv.length; i += 2) {
                sb.append(i == 0 ? "" : "&").append(kv[i]).append('=').append(URLEncoder.encode(kv[i + 1], "UTF-8"));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return sb.toString();
    }

    /** Thân JSON: o("id", 1, "name", "x"). */
    static JSONObject o(Object... kv) {
        JSONObject j = new JSONObject();
        try {
            for (int i = 0; i + 1 < kv.length; i += 2) {
                j.put((String) kv[i], kv[i + 1]);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return j;
    }

    // ---------------------------------------------------------------- ảnh vật phẩm (/icon/{id}, không cần đăng nhập)

    static final LruCache<Integer, Bitmap> ICONS = new LruCache<Integer, Bitmap>(400);

    static void icon(final ImageView v, final int id) {
        v.setTag(id);
        Bitmap b = ICONS.get(id);
        if (b != null) {
            setPixel(v, b);
            return;
        }
        v.setImageDrawable(null);
        final String url = base + "icon/" + id;
        POOL.execute(new Runnable() {
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(15000);
                    InputStream in = c.getInputStream();
                    final Bitmap bm = BitmapFactory.decodeStream(in);
                    in.close();
                    if (bm == null) {
                        return;
                    }
                    ICONS.put(id, bm);
                    UI.post(new Runnable() {
                        public void run() {
                            if (Integer.valueOf(id).equals(v.getTag())) {
                                setPixel(v, bm);
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        });
    }

    /** Ảnh pixel của game: phóng to giữ nét, không làm mờ. */
    static void setPixel(ImageView v, Bitmap b) {
        BitmapDrawable d = new BitmapDrawable(v.getResources(), b);
        d.setFilterBitmap(false);
        v.setImageDrawable(d);
    }
}
