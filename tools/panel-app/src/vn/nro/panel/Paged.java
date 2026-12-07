package vn.nro.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.LinkedHashMap;

import static vn.nro.panel.Ui.*;

/** Danh sách chia trang của máy chủ (API .../page): ô tìm, bộ lọc, "Tải thêm". Bộ lọc nhớ theo từng loại màn. */
abstract class Paged extends Screen {
    static final HashMap<String, LinkedHashMap<String, String>> MEM = new HashMap<String, LinkedHashMap<String, String>>();
    final String path, unit, hint;
    final LinkedHashMap<String, String> f;
    int page, pages;
    LinearLayout lst, more;
    TextView count;

    /** hint = null: không có ô tìm. Bộ lọc mặc định: cặp khoá, giá trị. */
    Paged(String tab, String title, boolean back, String path, String unit, String hint, String... defs) {
        super(tab, title, back);
        this.path = path;
        this.unit = unit;
        this.hint = hint;
        LinkedHashMap<String, String> m = MEM.get(getClass().getName());
        if (m == null) {
            m = new LinkedHashMap<String, String>();
            m.put("q", "");
            for (int i = 0; i + 1 < defs.length; i += 2) {
                m.put(defs[i], defs[i + 1]);
            }
            MEM.put(getClass().getName(), m);
        }
        f = m;
    }

    /** Dòng của một bản ghi. */
    abstract View item(JSONObject x);

    /** Thêm bộ lọc (chips / select) gọi set(k, v). */
    void filters(LinearLayout m) {
    }

    /** Phần trên danh sách (thao tác chung...). */
    void top(LinearLayout m) {
    }

    void set(String k, String v) {
        f.put(k, v);
        load(1);
    }

    String v(String k) {
        String s = f.get(k);
        return s == null ? "" : s;
    }

    @Override
    void build(LinearLayout m) {
        if (hint != null) {
            final EditText[] qe = new EditText[1];
            qe[0] = search(m, hint, () -> set("q", qe[0].getText().toString().trim()));
            qe[0].setText(v("q"));
        }
        filters(m);
        top(m);
        count = sec(m, "");
        lst = list(S1);
        m.addView(lst);
        more = col();
        add(m, more, 12);
        load(1);
    }

    void load(final int p) {
        if (p == 1) {
            lst.removeAllViews();
            lst.addView(skeleton(3));
        }
        Api.Ok ok = r -> {
            JSONObject d = (JSONObject) r;
            if (p == 1) {
                lst.removeAllViews();
            }
            page = d.optInt("page", 1);
            pages = d.optInt("totalPages", 1);
            count.setText(fmt(d.optDouble("total")) + " " + unit);
            JSONArray rows = d.optJSONArray("rows");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                lst.addView(item(rows.getJSONObject(i)));
            }
            if (lst.getChildCount() == 0) {
                lst.addView(empty("Không có " + unit + " phù hợp"));
            }
            more.removeAllViews();
            if (page < pages) {
                more.addView(btn("Tải thêm", null, TONAL, () -> load(page + 1)));
            }
        };
        String[] kv = new String[f.size() * 2 + 4];
        int i = 0;
        for (java.util.Map.Entry<String, String> e : f.entrySet()) {
            kv[i++] = e.getKey();
            kv[i++] = e.getValue();
        }
        kv[i++] = "size";
        kv[i++] = "30";
        kv[i++] = "page";
        kv[i] = String.valueOf(p);
        String u = path + "?" + Api.q(kv);
        if (p == 1) {
            get(u, lst, ok);
        } else {
            get(u, ok);
        }
    }
}
