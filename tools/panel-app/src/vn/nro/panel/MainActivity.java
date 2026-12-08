package vn.nro.panel;

import android.content.Intent;
import android.app.Activity;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static vn.nro.panel.Ui.*;

/**
 * NRO Panel: ứng dụng quản trị máy chủ NRO, giao diện tự vẽ (không WebView).
 * Gọi thẳng API JSON của panel trên máy chủ (mặc định cổng 8088), ví dụ máy chủ trong mạng nội bộ 192.168.1.10:8088.
 */
public class MainActivity extends Activity {
    static final int PORT = 8088; // panel.port mặc định trong Config.properties
    static final String[][] TABS = {{"home", "home", "Tổng quan"}, {"players", "users", "Người chơi"}, {"bosses", "boss", "Boss"}, {"events", "event", "Sự kiện"}, {"more", "more", "Thêm"}};

    SharedPreferences prefs;
    final ArrayList<Screen> stack = new ArrayList<Screen>();
    Screen cur;
    boolean inShell;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        Api.app = this;
        prefs = getSharedPreferences("panel", MODE_PRIVATE);
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> { // app văng: lưu lỗi, lần mở sau hiện cho admin chụp gửi
            java.io.StringWriter w = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(w));
            prefs.edit().putString("crash", "Bản " + version(this) + ", Android " + Build.VERSION.RELEASE + "\n" + w).commit();
            if (def != null) {
                def.uncaughtException(t, e);
            }
        });
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(S1);
        if (!dark) {
            int f = Build.VERSION.SDK_INT >= 23 ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0;
            if (Build.VERSION.SDK_INT >= 26) {
                f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(f);
        }
        String s = prefs.getString("server", null);
        if (s == null) {
            showSetup(null);
        } else {
            Api.base = s;
            Api.token = prefs.getString("token", null);
            splash();
        }
    }

    void saveToken(String t) {
        prefs.edit().putString("token", t).apply();
    }

    /** Kiểm tra phiên: còn đăng nhập thì vào thẳng, không thì màn đăng nhập (Api tự chuyển khi 401). */
    void splash() {
        inShell = false;
        LinearLayout box = page();
        box.setGravity(Gravity.CENTER);
        box.addView(logo());
        add(box, text("Đang kết nối " + host(), 14, SUB, false), 16).setGravity(Gravity.CENTER);
        setContentView(box);
        Api.call("me", null, r -> tab("home"), msg -> showSetup(msg + " (" + host() + ")"));
    }

    static String host() {
        return Uri.parse(Api.base).getEncodedAuthority();
    }

    LinearLayout page() {
        LinearLayout box = col();
        box.setBackgroundColor(BG);
        box.setFitsSystemWindows(true);
        box.setPadding(dp(20), dp(24), dp(20), dp(24));
        Ui.host = null;
        return box;
    }

    /** Đầu trang đăng nhập / kết nối: logo, tên app, tiêu đề lớn, mô tả. */
    void brand(LinearLayout box, String title, CharSequence desc) {
        LinearLayout r = row();
        View lg = logo();
        lg.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        r.addView(lg);
        LinearLayout t = col();
        t.addView(text("NRO Panel", 16, ON, true));
        t.addView(text("Quản trị máy chủ game", 12.5f, SUB, false));
        LinearLayout.LayoutParams tl = lp(0, H, 1);
        tl.leftMargin = dp(12);
        r.addView(t, tl);
        box.addView(r);
        add(box, text(title, 26, ON, true), 36);
        add(box, text(desc, 14.5f, SUB, false), 6);
    }

    static String version(android.content.Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    View logo() {
        ImageView i = new ImageView(this);
        i.setImageResource(getResources().getIdentifier("ic_launcher", "mipmap", getPackageName()));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(72)));
        return i;
    }

    ScrollView scroll(View v) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(BG);
        sv.addView(v);
        return sv;
    }

    // ---------------------------------------------------------------- chọn máy chủ

    void showSetup(String err) {
        inShell = false;
        Ui.closeAll();
        LinearLayout box = page();
        box.setGravity(Gravity.CENTER_VERTICAL);
        brand(box, "Kết nối máy chủ", "Nhập địa chỉ panel của máy chủ, hoặc tìm máy chủ trong cùng mạng Wi-Fi.");
        LinearLayout form = card();
        form.setPadding(dp(16), dp(4), dp(16), dp(16));
        add(box, form, 20);
        String old = prefs.getString("server", "");
        final EditText in = field(form, "Địa chỉ máy chủ", old.isEmpty() ? "" : Uri.parse(old).getEncodedAuthority(), "vd: 192.168.1.10:" + PORT, TXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        in.setImeOptions(EditorInfo.IME_ACTION_GO);
        final TextView er = text(err == null ? "" : err, 13.5f, BAD, false);
        er.setVisibility(err == null ? View.GONE : View.VISIBLE);
        add(form, er, 8);
        final Runnable go = () -> {
            String s = normalize(in.getText().toString());
            if (s == null) {
                er.setText("Địa chỉ không hợp lệ");
                er.setVisibility(View.VISIBLE);
                return;
            }
            hideKeys(in);
            connect(s);
        };
        in.setOnEditorActionListener((v, id, e) -> {
            go.run();
            return true;
        });
        add(form, btn("Kết nối", null, FILL, go), 8);
        LinearLayout or = row();
        or.addView(hair(), lp(0, Math.max(1, dp(0.7f)), 1));
        TextView ot = text("HOẶC", 11, SUB, true);
        ot.setPadding(dp(12), 0, dp(12), 0);
        or.addView(ot);
        or.addView(hair(), lp(0, Math.max(1, dp(0.7f)), 1));
        add(box, or, 18);
        final LinearLayout found = list(S1);
        final LinearLayout[] scanBtn = new LinearLayout[1];
        scanBtn[0] = btn("Tìm trong mạng Wi-Fi", "search", OUT, () -> scan(found, scanBtn[0]));
        add(box, scanBtn[0], 18);
        add(box, found, 12);
        add(box, text("Cổng panel mặc định " + PORT + " (panel.port trong Config.properties). Máy chủ ngoài Internet thì nhập IP công khai và cổng.", 12, SUB, false), 16);
        add(box, text("Phiên bản " + version(this), 12, SUB, false), 8);
        setContentView(scroll(box));
    }

    void connect(final String s) {
        Api.base = s;
        prefs.edit().putString("server", s).apply();
        splash();
    }

    /** "1.2.3.4" -> "http://1.2.3.4:8088/"; giữ cổng / https nếu đã ghi. */
    static String normalize(String s) {
        s = s.trim();
        if (s.isEmpty() || s.contains(" ")) {
            return null;
        }
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "http://" + s;
        }
        Uri u = Uri.parse(s);
        if (u.getHost() == null || u.getHost().isEmpty()) {
            return null;
        }
        String auth = u.getEncodedAuthority();
        if (u.getPort() < 0 && "http".equals(u.getScheme())) {
            auth += ":" + PORT;
        }
        return u.getScheme() + "://" + auth + "/";
    }

    /** Dò panel trong mạng nội bộ: thử cổng 8088 trên mọi máy cùng dải với điện thoại. */
    void scan(final LinearLayout out, final View btn) {
        final String pre = lanPrefix();
        if (pre == null) {
            toast("Điện thoại chưa kết nối Wi-Fi");
            return;
        }
        enable(btn, false);
        out.removeAllViews();
        out.addView(empty("Đang tìm trong " + pre + "0/24 ..."));
        Api.POOL.execute(() -> {
            // shortcut: chỉ dò dải /24 và cổng mặc định; mạng lớn hơn hoặc cổng khác thì nhập tay
            ExecutorService ex = Executors.newFixedThreadPool(48);
            final ArrayList<String> hits = new ArrayList<String>();
            for (int i = 1; i < 255; i++) {
                final String ip = pre + i;
                ex.execute(() -> {
                    if (isPanel(ip)) {
                        synchronized (hits) {
                            hits.add(ip);
                        }
                    }
                });
            }
            ex.shutdown();
            try {
                ex.awaitTermination(30, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
            Api.UI.post(() -> {
                enable(btn, true);
                out.removeAllViews();
                Collections.sort(hits);
                for (final String ip : hits) {
                    out.addView(li(lead("home"), ip + ":" + PORT, "Panel NRO", chev(), () -> connect("http://" + ip + ":" + PORT + "/")));
                }
                if (hits.isEmpty()) {
                    out.addView(empty("Không thấy máy chủ nào. Kiểm tra máy chủ đang chạy và cùng mạng Wi-Fi."));
                }
            });
        });
    }

    static boolean isPanel(String ip) {
        try {
            Socket so = new Socket();
            so.connect(new InetSocketAddress(ip, PORT), 600);
            so.close();
            HttpURLConnection c = (HttpURLConnection) new URL("http://" + ip + ":" + PORT + "/api/me").openConnection();
            c.setConnectTimeout(1500);
            c.setReadTimeout(2500);
            int code = c.getResponseCode();
            String s = Api.read(code >= 400 ? c.getErrorStream() : c.getInputStream());
            return (code == 401 && s.contains("error")) || (code == 200 && s.contains("\"ok\""));
        } catch (Exception e) {
            return false;
        }
    }

    static String lanPrefix() {
        try {
            String best = null;
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.isUp() || n.isLoopback()) {
                    continue;
                }
                for (InetAddress ad : Collections.list(n.getInetAddresses())) {
                    if (ad instanceof Inet4Address && ad.isSiteLocalAddress()) {
                        String h = ad.getHostAddress();
                        String p = h.substring(0, h.lastIndexOf('.') + 1);
                        if (best == null || n.getName().startsWith("wlan")) {
                            best = p;
                        }
                    }
                }
            }
            return best;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- đăng nhập

    void showLogin() {
        inShell = false;
        Ui.closeAll();
        cur = null;
        LinearLayout box = page();
        box.setGravity(Gravity.CENTER_VERTICAL);
        brand(box, "Đăng nhập", "Dùng tài khoản panel của máy chủ.");
        LinearLayout hs = row();
        hs.setBackground(surface(S1, 10));
        hs.setPadding(dp(12), dp(8), dp(12), dp(8));
        hs.addView(dot(OK, false));
        TextView hn = mono(host(), 13, ON);
        hn.setPadding(dp(8), 0, 0, 0);
        hs.addView(hn);
        LinearLayout hw = row();
        hw.addView(hs);
        add(box, hw, 14);
        LinearLayout form = card();
        form.setPadding(dp(16), dp(4), dp(16), dp(16));
        add(box, form, 16);
        final EditText u = field(form, "Tài khoản", prefs.getString("user", ""), null, TXT);
        final String saved = Vault.load(prefs, Api.base, prefs.getString("user", ""));
        final EditText p = field(form, "Mật khẩu", saved, null, TXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        p.setImeOptions(EditorInfo.IME_ACTION_DONE);
        final android.widget.CheckBox keep = Vault.ok() ? check(form, "Lưu mật khẩu", saved != null || !prefs.contains("pw_off")) : null;
        final TextView er = text("", 13.5f, BAD, false);
        er.setVisibility(View.GONE);
        add(form, er, 8);
        final LinearLayout[] go = new LinearLayout[1];
        final Runnable login = () -> {
            hideKeys(p);
            er.setText("");
            enable(go[0], false);
            prefs.edit().putString("user", u.getText().toString().trim()).apply();
            final String us = u.getText().toString().trim(), pw = p.getText().toString();
            Api.call("login", Api.o("user", us, "pass", pw), r -> {
                if (keep != null && keep.isChecked()) {
                    Vault.save(prefs, Api.base, us, pw);
                    prefs.edit().remove("pw_off").apply();
                } else {
                    Vault.clear(prefs);
                    prefs.edit().putBoolean("pw_off", true).apply();
                }
                tab("home");
            }, msg -> {
                enable(go[0], true);
                er.setText(msg);
                er.setVisibility(View.VISIBLE);
            });
        };
        p.setOnEditorActionListener((v, id, e) -> {
            login.run();
            return true;
        });
        go[0] = btn("Đăng nhập", null, FILL, login);
        add(form, go[0], 8);
        add(box, btn("Đổi máy chủ", "swap", OUT, () -> showSetup(null)), 14);
        setContentView(scroll(box));
        (u.getText().length() == 0 ? u : saved != null ? go[0] : p).requestFocus();
    }

    void logout() {
        Api.call("logout", Api.o(), r -> showLogin(), m -> showLogin());
    }

    // ---------------------------------------------------------------- khung chính: thanh trên, nội dung, thanh dưới

    void tab(String t) {
        stack.clear();
        open(root(t));
    }

    static Screen root(String t) {
        switch (t) {
            case "players": return new Players();
            case "bosses": return new Bosses();
            case "events": return new Events();
            case "more": return new More();
            default: return new Home();
        }
    }

    void open(Screen s) {
        stack.add(s);
        show(s);
    }

    void reload() {
        if (cur != null) {
            show(cur);
        }
    }

    void show(Screen s) {
        Update.check(this, false);
        String crash = prefs.getString("crash", null);
        if (crash != null) {
            prefs.edit().remove("crash").apply();
            ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("lỗi", crash));
            Ui.confirm("Lần trước app bị văng", "Đã chép lỗi vào bộ nhớ tạm, dán gửi cho người sửa app:\n\n"
                    + (crash.length() > 1200 ? crash.substring(0, 1200) + "..." : crash), "Đã hiểu", false, () -> {
            });
        }
        if (cur != null) {
            cur.alive = false;
        }
        Ui.closeAll();
        cur = s;
        s.a = this;
        s.alive = true;
        inShell = true;

        LinearLayout root = col();
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);

        LinearLayout bar = row();
        bar.setMinimumHeight(dp(64));
        bar.setPadding(dp(4), 0, dp(4), 0);
        if (s.back) {
            bar.addView(iconBtn("back", "Quay lại", this::onBackPressed));
        }
        LinearLayout tt = col();
        tt.addView(line(s.title, s.back ? 19 : 22, ON, true));
        String sub = s.sub();
        if (sub != null) {
            tt.addView(line(sub, 12.5f, SUB, false));
        }
        LinearLayout.LayoutParams tl = lp(0, H, 1);
        tl.leftMargin = dp(s.back ? 4 : 16);
        bar.addView(tt, tl);
        s.actions(bar);
        bar.addView(iconBtn("refresh", "Tải lại", this::reload));
        root.addView(bar);
        root.addView(hair());

        FrameLayout body = new FrameLayout(this);
        LinearLayout m = col();
        m.setPadding(dp(16), dp(8), dp(16), dp(96));
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.addView(m);
        body.addView(sv);
        View fab = s.fab();
        if (fab != null) {
            FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(H, H, Gravity.BOTTOM | Gravity.END);
            fl.setMargins(0, 0, dp(16), dp(16));
            fab.setElevation(dp(4));
            body.addView(fab, fl);
        }
        root.addView(body, lp(W, 0, 1));
        root.addView(hair());
        root.addView(nav(s.tab));
        setContentView(root);
        Ui.host = body;
        s.build(m);
        m.setAlpha(0f);
        m.setTranslationY(dp(10));
        m.animate().alpha(1f).translationY(0).setDuration(200).start(); // chuyển màn nhẹ nhàng
    }

    /** Vạch mảnh ngăn cách. */
    View hair() {
        View v = new View(this);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(W, Math.max(1, dp(0.7f))));
        return v;
    }

    View iconBtn(String icon, String label, final Runnable r) {
        FrameLayout f = new FrameLayout(this);
        f.setContentDescription(label);
        f.setBackground(press(shape(0, 99)));
        f.addView(ic(icon, ON, 24), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        f.setOnClickListener(v -> r.run());
        return f;
    }

    View nav(String on) {
        LinearLayout n = row();
        n.setBackgroundColor(S1);
        n.setPadding(0, dp(8), 0, dp(10));
        for (final String[] t : TABS) {
            boolean sel = t[0].equals(on);
            LinearLayout it = col();
            it.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout pill = new FrameLayout(this);
            pill.setBackground(shape(sel ? PRIC : 0, 99));
            pill.addView(ic(t[1], sel ? ONPRIC : SUB, 24), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            it.addView(pill, new LinearLayout.LayoutParams(dp(60), dp(32)));
            TextView l = line(t[2], 12, sel ? ON : SUB, sel);
            l.setGravity(Gravity.CENTER);
            add(it, l, 4);
            it.setContentDescription(t[2]);
            it.setOnClickListener(v -> tab(t[0]));
            n.addView(it, lp(0, H, 1));
        }
        return n;
    }

    /** Nút nổi (FAB) có chữ. */
    static View fab(String icon, String label, Runnable r) {
        LinearLayout b = btn(label, icon, TONAL, r);
        b.setMinimumHeight(dp(56));
        b.setBackground(press(shape(PRIC, 18)));
        return b;
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (Update.DONE.equals(i.getAction())) {
            Update.result(this, i);
        }
    }

    @Override
    public void onBackPressed() {
        if (inShell && stack.size() > 1) {
            stack.remove(stack.size() - 1);
            show(stack.get(stack.size() - 1));
        } else if (inShell && cur != null && !"home".equals(cur.tab)) {
            tab("home");
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (cur != null) {
            cur.alive = false;
        }
        super.onDestroy();
    }

    // ---------------------------------------------------------------- lưu file (người dùng chọn chỗ lưu)

    static final int SAVE = 7;
    String saveText;

    /** Mở hộp "Lưu thành" của hệ thống; chọn xong thì ghi text vào file. */
    void saveFile(String name, String mime, String text) {
        saveText = text;
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        i.putExtra(android.content.Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(i, SAVE);
        } catch (Exception e) {
            toast("Máy không hỗ trợ lưu file");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        if (req != SAVE || res != RESULT_OK || data == null || data.getData() == null || saveText == null) {
            return;
        }
        try (java.io.OutputStream o = getContentResolver().openOutputStream(data.getData())) {
            o.write(saveText.getBytes("UTF-8"));
            toast("Đã lưu file");
        } catch (Exception e) {
            toast("Không lưu được: " + e.getMessage());
        }
        saveText = null;
    }
}
