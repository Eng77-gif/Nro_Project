package vn.nro.panel;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * NRO Panel: mở panel quản trị của máy chủ trong WebView. Lần đầu (hoặc bấm "Đổi máy chủ") nhập địa chỉ panel,
 * ví dụ 160.191.243.165:8088. Panel nhận ra ứng dụng qua user agent "NROPanelApp" và dùng giao diện riêng cho Android.
 */
public class MainActivity extends Activity {

    private static final int PICK_FILE = 1;
    private static final int BG = Color.rgb(13, 17, 25), PANEL = Color.rgb(21, 27, 38), TEXT = Color.rgb(233, 237, 245),
            MUTE = Color.rgb(151, 165, 188), ACC = Color.rgb(255, 174, 82);

    private SharedPreferences prefs;
    private WebView web;
    private ValueCallback<Uri[]> fileCb;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(PANEL);
        getWindow().setNavigationBarColor(PANEL);
        prefs = getSharedPreferences("panel", MODE_PRIVATE);
        String server = prefs.getString("server", "");
        if (server.isEmpty()) {
            showSetup("");
        } else {
            showPanel(server);
        }
    }

    /** Màn nhập địa chỉ máy chủ. */
    private void showSetup(String error) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG);
        box.setGravity(Gravity.CENTER_VERTICAL);
        int p = dp(24);
        box.setPadding(p, p, p, p);

        TextView logo = new TextView(this);
        logo.setText("★★★★");
        logo.setTextColor(ACC);
        logo.setTextSize(22);
        box.addView(logo);

        TextView title = new TextView(this);
        title.setText("NRO Panel");
        title.setTextColor(TEXT);
        title.setTextSize(30);
        title.setPadding(0, dp(8), 0, dp(4));
        box.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Nhập địa chỉ panel của máy chủ (IP hoặc tên miền và cổng panel), ví dụ 160.191.243.165:8088");
        hint.setTextColor(MUTE);
        hint.setTextSize(15);
        hint.setPadding(0, 0, 0, dp(20));
        box.addView(hint);

        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setText(prefs.getString("server", ""));
        input.setHint("ip:8088");
        input.setTextColor(TEXT);
        input.setHintTextColor(MUTE);
        input.setTextSize(18);
        input.setBackgroundColor(PANEL);
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        box.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView err = new TextView(this);
        err.setText(error);
        err.setTextColor(Color.rgb(255, 123, 142));
        err.setPadding(0, dp(10), 0, 0);
        box.addView(err);

        Button go = new Button(this);
        go.setText("Kết nối");
        go.setTextSize(17);
        go.setTextColor(Color.rgb(43, 22, 0));
        go.setBackgroundColor(ACC);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        lp.topMargin = dp(16);
        box.addView(go, lp);

        final Runnable connect = new Runnable() {
            @Override
            public void run() {
                String s = normalize(input.getText().toString());
                if (s == null) {
                    err.setText("Địa chỉ không hợp lệ.");
                    return;
                }
                prefs.edit().putString("server", s).apply();
                showPanel(s);
            }
        };
        go.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                connect.run();
            }
        });
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) {
                connect.run();
                return true;
            }
        });
        if (web != null) {
            web.destroy();
            web = null;
        }
        setContentView(box);
    }

    /** "1.2.3.4:8088" -> "http://1.2.3.4:8088/"; giữ https nếu đã ghi. */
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
        return u.getScheme() + "://" + u.getEncodedAuthority() + "/";
    }

    private void showPanel(final String server) {
        web = new WebView(this);
        web.setBackgroundColor(BG);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        ws.setUserAgentString(ws.getUserAgentString() + " NROPanelApp/1");
        CookieManager.getInstance().setAcceptCookie(true);
        web.addJavascriptInterface(new Bridge(), "NROApp");
        final String host = Uri.parse(server).getHost();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (host != null && host.equals(u.getHost())) {
                    return false;
                }
                try { // trang ngoài (GitHub, web người chơi...) mở bằng trình duyệt
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) {
                    showSetup("Không kết nối được " + server + " (" + e.getDescription() + "). Kiểm tra máy chủ đã bật panel và địa chỉ, cổng đúng.");
                }
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                CookieManager.getInstance().flush();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) {
                    fileCb.onReceiveValue(null);
                }
                fileCb = cb;
                try {
                    startActivityForResult(params.createIntent(), PICK_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl(server + "app"); // giao diện riêng cho điện thoại (data/panel/app.html)
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == PICK_FILE && fileCb != null) {
            fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCb = null;
            return;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** Gọi từ panel: window.NROApp.changeServer(). */
    private class Bridge {
        @JavascriptInterface
        public void changeServer() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    showSetup("");
                }
            });
        }
    }
}
