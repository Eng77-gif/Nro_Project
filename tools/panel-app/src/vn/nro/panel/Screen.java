package vn.nro.panel;

import android.view.View;
import android.widget.LinearLayout;

import org.json.JSONObject;

/** Một màn hình trong ứng dụng. Khi rời màn (alive = false) thì bỏ qua kết quả mạng và dừng hẹn giờ. */
abstract class Screen {
    final String tab, title;
    final boolean back;
    MainActivity a;
    boolean alive;

    Screen(String tab, String title, boolean back) {
        this.tab = tab;
        this.title = title;
        this.back = back;
    }

    /** Dựng nội dung vào m (đã nằm trong khung cuộn). */
    abstract void build(LinearLayout m);

    /** Dòng phụ dưới tiêu đề. */
    String sub() {
        return null;
    }

    /** Nút thêm trên thanh trên. */
    void actions(LinearLayout bar) {
    }

    /** Nút nổi góc dưới. */
    View fab() {
        return null;
    }

    Api.Ok guard(final Api.Ok ok) {
        return r -> {
            if (alive) {
                ok.run(r);
            }
        };
    }

    void get(String path, Api.Ok ok) {
        Api.call(path, null, guard(ok), null);
    }

    /** GET; lỗi thì hiện trong khung err thay vì báo nổi. */
    void get(String path, final LinearLayout err, Api.Ok ok) {
        Api.call(path, null, guard(ok), msg -> {
            if (alive) {
                err.removeAllViews();
                err.addView(Ui.empty(msg));
            }
        });
    }

    /** POST thao tác: báo kết quả (okMsg, hoặc result/note của máy chủ), rồi chạy then nếu còn ở màn này. */
    void act(String path, JSONObject body, final String okMsg, final Api.Ok then) {
        Api.call(path, body, r -> {
            JSONObject j = r instanceof JSONObject ? (JSONObject) r : new JSONObject();
            Ui.toast(okMsg != null ? okMsg : j.optString("result", j.optString("note", "Đã xong")));
            if (then != null && alive) {
                then.run(r);
            }
        }, null);
    }

    void every(final long ms, final Runnable r) {
        Api.UI.postDelayed(new Runnable() {
            public void run() {
                if (!alive) {
                    return;
                }
                if (Ui.SHEETS.isEmpty()) {
                    r.run();
                }
                Api.UI.postDelayed(this, ms);
            }
        }, ms);
    }
}
