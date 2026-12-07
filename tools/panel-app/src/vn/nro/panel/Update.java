package vn.nro.panel;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import static vn.nro.panel.Ui.*;

/** Cập nhật ngay trong app: máy chủ đang kết nối phát bản mới ở /app/panel.json + /app/panel.apk (data/panel/app), cài bằng PackageInstaller (cùng khoá ký nên ghi đè, giữ dữ liệu). */
final class Update {
    static final String DONE = "vn.nro.panel.INSTALLED";
    static boolean asked; // chỉ tự hỏi một lần mỗi lần mở app

    static int code(MainActivity a) {
        try {
            return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** manual = người dùng bấm kiểm tra: báo cả khi đã mới nhất / lỗi. */
    static void check(final MainActivity a, final boolean manual) {
        if (!manual && asked) {
            return;
        }
        asked = true;
        Api.POOL.execute(() -> {
            JSONObject v = null;
            String err = null;
            try {
                v = new JSONObject(new String(get(Api.base + "app/panel.json"), "UTF-8"));
            } catch (Exception e) {
                err = "Máy chủ chưa có bản app để cập nhật";
            }
            final JSONObject f = v;
            final String fe = err;
            Api.UI.post(() -> {
                if (f == null) {
                    if (manual) {
                        toast(fe);
                    }
                    return;
                }
                if (f.optInt("versionCode") <= code(a)) {
                    if (manual) {
                        toast("Đang dùng bản mới nhất (" + MainActivity.version(a) + ")");
                    }
                    return;
                }
                String notes = f.optString("notes");
                confirm("Có bản mới " + f.optString("versionName"), "Bạn đang dùng bản " + MainActivity.version(a) + "." + (notes.isEmpty() ? "" : "\n\n" + notes),
                        "Cập nhật", false, () -> install(a));
            });
        });
    }

    static byte[] get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(60000);
        if (c.getResponseCode() != 200) {
            throw new Exception("HTTP " + c.getResponseCode());
        }
        InputStream in = c.getInputStream();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) {
            o.write(b, 0, n);
        }
        in.close();
        return o.toByteArray();
    }

    static void install(final MainActivity a) {
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            toast("Cho phép NRO Panel cài ứng dụng, rồi bấm Cập nhật lại");
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName())));
            asked = false;
            return;
        }
        toast("Đang tải bản mới…");
        Api.POOL.execute(() -> {
            try {
                byte[] apk = get(Api.base + "app/panel.apk");
                PackageInstaller pi = a.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                p.setAppPackageName(a.getPackageName());
                p.setSize(apk.length);
                int id = pi.createSession(p);
                PackageInstaller.Session s = pi.openSession(id);
                OutputStream o = s.openWrite("panel.apk", 0, apk.length);
                o.write(apk);
                s.fsync(o);
                o.close();
                Intent back = new Intent(a, MainActivity.class).setAction(DONE);
                int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0); // hệ thống cần ghi kết quả vào intent
                s.commit(PendingIntent.getActivity(a, id, back, fl).getIntentSender());
                s.close();
            } catch (Exception e) {
                Api.UI.post(() -> toast("Không cập nhật được: " + e.getMessage()));
            }
        });
    }

    /** Kết quả cài trả về MainActivity (onNewIntent): cần người dùng xác nhận thì mở hộp thoại cài của hệ thống. */
    static void result(MainActivity a, Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                a.startActivity(confirm);
            }
        } else if (st != PackageInstaller.STATUS_SUCCESS) {
            String m = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            toast("Chưa cài được bản mới" + (m == null ? "" : ": " + m));
        }
    }
}
