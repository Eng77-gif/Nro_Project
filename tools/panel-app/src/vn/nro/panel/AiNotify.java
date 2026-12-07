package vn.nro.panel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Chạy nền mỗi 15 phút (JobScheduler): hỏi máy chủ lịch sử AI thầy mới, báo về điện thoại (dạy bot, lỗi, cài model, bật / tắt). */
public final class AiNotify extends JobService {

    private static final int JOB = 41, CH_ID = 41;
    private static final String CH = "ai";

    /** Bật / tắt thông báo (lưu ở prefs "ai_notify"). */
    static void set(Context c, boolean on) {
        SharedPreferences p = c.getSharedPreferences("panel", MODE_PRIVATE);
        p.edit().putBoolean("ai_notify", on).putLong("ai_seen", System.currentTimeMillis()).apply();
        JobScheduler js = (JobScheduler) c.getSystemService(JOB_SCHEDULER_SERVICE);
        if (!on) {
            js.cancel(JOB);
            return;
        }
        try { // Android 14: hẹn việc cần mạng phải có quyền ACCESS_NETWORK_STATE (đã khai trong manifest)
            js.schedule(new JobInfo.Builder(JOB, new ComponentName(c, AiNotify.class))
                    .setPeriodic(15 * 60_000L).setPersisted(false).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
        } catch (RuntimeException e) {
            p.edit().putBoolean("ai_notify", false).apply();
            Ui.toast("Điện thoại không cho chạy nền: " + e.getMessage());
        }
    }

    static boolean on(Context c) {
        return c.getSharedPreferences("panel", MODE_PRIVATE).getBoolean("ai_notify", false);
    }

    @Override
    public boolean onStartJob(final JobParameters jp) {
        new Thread(() -> {
            try {
                check();
            } catch (Exception ignored) {
                // mất mạng / hết phiên đăng nhập: lần sau thử lại
            }
            jobFinished(jp, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters jp) {
        return false;
    }

    private void check() throws Exception {
        SharedPreferences p = getSharedPreferences("panel", MODE_PRIVATE);
        String base = p.getString("server", null), token = p.getString("token", null);
        if (base == null || token == null || !p.getBoolean("ai_notify", false)) {
            return;
        }
        long seen = p.getLong("ai_seen", System.currentTimeMillis());
        HttpURLConnection c = (HttpURLConnection) new URL(base + "api/ai/log?since=" + seen).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Cookie", "panel_token=" + token);
        if (c.getResponseCode() != 200) {
            return;
        }
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (InputStream in = c.getInputStream()) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) {
                bo.write(buf, 0, n);
            }
        }
        JSONArray l = new JSONArray(bo.toString("UTF-8"));
        StringBuilder sb = new StringBuilder();
        int count = 0;
        long newest = seen;
        for (int i = 0; i < l.length(); i++) {
            JSONObject r = l.getJSONObject(i);
            newest = Math.max(newest, r.optLong("t"));
            if (r.optString("kind").equals("chat")) {
                continue; // chat quá nhiều, chỉ xem trong app
            }
            if (count++ < 5) {
                sb.append(sb.length() > 0 ? "\n" : "").append(r.optString("text"));
            }
        }
        p.edit().putLong("ai_seen", newest).apply();
        if (count > 0) {
            show(this, count == 1 ? "AI thầy" : "AI thầy: " + count + " việc mới", sb.toString());
        }
    }

    static void show(Context c, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CH, "AI thầy", NotificationManager.IMPORTANCE_DEFAULT));
            b = new Notification.Builder(c, CH);
        } else {
            b = new Notification.Builder(c);
        }
        PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(c.getResources().getIdentifier("i_bell", "drawable", c.getPackageName())).setContentTitle(title).setContentText(text.split("\n")[0])
                .setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(pi).setAutoCancel(true);
        nm.notify(CH_ID, b.build());
    }
}
