package vn.nro.panel;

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
    static final String[][] TABS = {{"home", "home", "Máy chủ"}, {"players", "users", "Người chơi"}, {"bosses", "boss", "Boss"}, {"events", "event", "Sự kiện"}, {"more", "more", "Thêm"}};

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
        box.setPadding(dp(24), dp(24), dp(24), dp(24));
        return box;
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
        box.addView(logo());
        add(box, text("NRO Panel", 30, ON, true), 18);
        add(box, text("Kết nối tới panel của máy chủ game. Điện thoại và máy chủ dùng chung mạng Wi-Fi thì bấm Tìm trong mạng.", 15, SUB, false), 6);
        String old = prefs.getString("server", "");
        final EditText in = field(box, "Địa chỉ máy chủ", old.isEmpty() ? "" : Uri.parse(old).getEncodedAuthority(), "vd: 192.168.1.10:" + PORT, TXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        in.setImeOptions(EditorInfo.IME_ACTION_GO);
        final TextView er = text(err == null ? "" : err, 14, BAD, false);
        add(box, er, 8);
        final Runnable go = () -> {
            String s = normalize(in.getText().toString());
            if (s == null) {
                er.setText("Địa chỉ không hợp lệ");
                return;
            }
            hideKeys(in);
            connect(s);
        };
        in.setOnEditorActionListener((v, id, e) -> {
            go.run();
            return true;
        });
        add(box, btn("Kết nối", null, FILL, go), 14);
        final LinearLayout found = list(S1);
        final LinearLayout[] scanBtn = new LinearLayout[1];
        scanBtn[0] = btn("Tìm trong mạng Wi-Fi", "search", TONAL, () -> scan(found, scanBtn[0]));
        add(box, scanBtn[0], 10);
        add(box, found, 14);
        add(box, text("Cổng panel mặc định " + PORT + " (panel.port trong Config.properties). Máy chủ ngoài Internet thì nhập IP công khai và cổng.", 12.5f, SUB, false), 14);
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
        box.addView(logo());
        add(box, text("Đăng nhập", 30, ON, true), 18);
        add(box, text("Tài khoản panel của máy chủ " + host(), 15, SUB, false), 6);
        final EditText u = field(box, "Tài khoản", prefs.getString("user", ""), null, TXT);
        final EditText p = field(box, "Mật khẩu", null, null, TXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        p.setImeOptions(EditorInfo.IME_ACTION_DONE);
        final TextView er = text("", 14, BAD, false);
        add(box, er, 8);
        final LinearLayout[] go = new LinearLayout[1];
        final Runnable login = () -> {
            hideKeys(p);
            er.setText("");
            enable(go[0], false);
            prefs.edit().putString("user", u.getText().toString().trim()).apply();
            Api.call("login", Api.o("user", u.getText().toString().trim(), "pass", p.getText().toString()), r -> tab("home"), msg -> {
                enable(go[0], true);
                er.setText(msg);
            });
        };
        p.setOnEditorActionListener((v, id, e) -> {
            login.run();
            return true;
        });
        go[0] = btn("Đăng nhập", null, FILL, login);
        add(box, go[0], 14);
        add(box, btn("Đổi máy chủ", "swap", OUT, () -> showSetup(null)), 10);
        setContentView(scroll(box));
        (u.getText().length() == 0 ? u : p).requestFocus();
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
        TextView t = line(s.title, 22, ON, true);
        LinearLayout.LayoutParams tl = lp(0, H, 1);
        tl.leftMargin = dp(s.back ? 4 : 16);
        bar.addView(t, tl);
        s.actions(bar);
        bar.addView(iconBtn("refresh", "Tải lại", this::reload));
        root.addView(bar);

        FrameLayout body = new FrameLayout(this);
        LinearLayout m = col();
        m.setPadding(dp(16), dp(4), dp(16), dp(96));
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
        root.addView(nav(s.tab));
        setContentView(root);
        s.build(m);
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
        n.setElevation(dp(6));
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
}
