package vn.nro.panel;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

/** Bộ khung giao diện tự vẽ (không dùng WebView, không thư viện ngoài): màu sáng / tối theo điện thoại, thẻ, danh sách, nút, bảng trượt. */
final class Ui {
    static Activity a;
    static float den;
    static boolean dark;
    static int BG, S1, S2, S3, ON, SUB, PRI, ONPRI, PRIC, ONPRIC, OK, OKC, BAD, BADC, WARN, WARNC, LINE;
    static android.widget.FrameLayout host; // chỗ hiện thanh thông báo (snackbar), do MainActivity đặt
    static final int W = ViewGroup.LayoutParams.MATCH_PARENT, H = ViewGroup.LayoutParams.WRAP_CONTENT;
    static final int FILL = 0, TONAL = 1, OUT = 2, DANGER = 3;
    static final Locale VI = new Locale("vi", "VN");
    static final ArrayList<Dialog> SHEETS = new ArrayList<Dialog>();

    static void init(Activity act) {
        a = act;
        den = act.getResources().getDisplayMetrics().density;
        dark = (act.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (dark) {
            BG = 0xff0c0f16; S1 = 0xff151922; S2 = 0xff1d222d; S3 = 0xff282e3b; ON = 0xffeef0f5; SUB = 0xff8f97aa;
            PRI = 0xffff9838; ONPRI = 0xff1f1205; PRIC = 0xff35230f; ONPRIC = 0xffffc488;
            OK = 0xff34d399; OKC = 0xff0f2a21; BAD = 0xfff87171; BADC = 0xff3a1619; WARN = 0xfffbbf24; WARNC = 0xff362708; LINE = 0xff20252f;
        } else {
            BG = 0xfff5f3f0; S1 = 0xffffffff; S2 = 0xfff3efea; S3 = 0xffe7e1d8; ON = 0xff1c1917; SUB = 0xff736c66;
            PRI = 0xffe8650a; ONPRI = 0xffffffff; PRIC = 0xffffeddc; ONPRIC = 0xff9a3c05;
            OK = 0xff16a34a; OKC = 0xffe6f6ec; BAD = 0xffdc2626; BADC = 0xfffdecec; WARN = 0xffd97706; WARNC = 0xfffdf3e2; LINE = 0xffece6de;
        }
    }

    static int dp(float v) {
        return Math.round(v * den);
    }

    // ---------------------------------------------------------------- khối cơ bản

    static GradientDrawable shape(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        return g;
    }

    /** Hiệu ứng gợn khi chạm. */
    static Drawable press(Drawable bg) {
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x30ffffff : 0x1a000000), bg, bg == null ? new ColorDrawable(0xffffffff) : null);
    }

    static TextView text(CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return t;
    }

    static TextView line(CharSequence s, float sp, int color, boolean bold) {
        TextView t = text(s, sp, color, bold);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    static LinearLayout col() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    /** Thêm v vào p, cách phía trên top dp. */
    static <T extends View> T add(ViewGroup p, T v, int top) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(W, H);
        l.topMargin = dp(top);
        p.addView(v, l);
        return v;
    }

    /** Nền bề mặt: bo 16, viền mảnh. */
    static GradientDrawable surface(int color, float r) {
        GradientDrawable g = shape(color, r);
        if (dark) {
            g.setStroke(Math.max(1, dp(1)), LINE);
        }
        return g;
    }

    static LinearLayout card() {
        LinearLayout c = col();
        c.setBackground(surface(S1, 18));
        c.setPadding(dp(16), dp(12), dp(16), dp(12));
        lift(c);
        return c;
    }

    /** Bóng đổ mềm cho thẻ ở giao diện sáng (giao diện tối dùng viền). */
    static void lift(View v) {
        if (!dark) {
            v.setElevation(dp(1.5f));
        }
    }

    /** Danh sách bo góc, có vạch ngăn giữa các dòng. */
    static LinearLayout list(int bg) {
        LinearLayout l = col();
        l.setBackground(bg == S1 ? surface(S1, 18) : shape(bg, 14));
        l.setClipToOutline(true);
        if (bg == S1) {
            lift(l);
        }
        GradientDrawable div = new GradientDrawable();
        div.setColor(LINE);
        div.setSize(1, Math.max(1, dp(0.7f)));
        l.setDividerDrawable(div);
        l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        return l;
    }

    static int res(String icon) {
        return a.getResources().getIdentifier("i_" + icon, "drawable", a.getPackageName());
    }

    static ImageView ic(String name, int color, int size) {
        ImageView v = new ImageView(a);
        v.setImageResource(res(name));
        v.setColorFilter(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return v;
    }

    /** Ô icon màu ở đầu dòng. */
    static FrameLayout lead(String icon, int bg, int fg) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(shape(bg, 10));
        f.addView(ic(icon, fg, 20), new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        return f;
    }

    // cặp màu nền / chữ cho ô icon, chọn theo tên icon để mỗi mục một màu ổn định
    static final int[][] TINT_D = {{0xff35230f, 0xffffc488}, {0xff142a45, 0xff8cc4ff}, {0xff0f2d22, 0xff6ee7b7}, {0xff2a1d45, 0xffc4b5fd}, {0xff3a1630, 0xfff9a8d4}, {0xff0e2e33, 0xff67e8f9}};
    static final int[][] TINT_L = {{0xffffeddc, 0xffc2530a}, {0xffe3efff, 0xff1d5fc2}, {0xffdff6ea, 0xff13804a}, {0xffefe8ff, 0xff6d3fd1}, {0xffffe6f2, 0xffbe2a74}, {0xffdcf6f8, 0xff0e7a86}};

    static FrameLayout lead(String icon) {
        int[] c = (dark ? TINT_D : TINT_L)[(icon == null ? 0 : icon.hashCode() & 0x7fffffff) % 6];
        return lead(icon, c[0], c[1]);
    }

    /** Ảnh vật phẩm / avatar trong ô vuông bo góc; iconId < 0 thì hiện icon dự phòng. */
    static FrameLayout av(int iconId, String fallback, int size) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(shape(S2, size * 0.24f));
        if (iconId >= 0) {
            ImageView i = new ImageView(a);
            i.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Api.icon(i, iconId);
            f.addView(i, new FrameLayout.LayoutParams(dp(size - 6), dp(size - 6), Gravity.CENTER));
        } else if (fallback != null) {
            f.addView(ic(fallback, SUB, size / 2), new FrameLayout.LayoutParams(dp(size / 2), dp(size / 2), Gravity.CENTER));
        }
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return f;
    }

    /** Một dòng danh sách: đầu dòng, tiêu đề, dòng phụ, phần bên phải. */
    static LinearLayout li(View lead, CharSequence title, CharSequence sub, View right, final Runnable click) {
        LinearLayout r = row();
        r.setMinimumHeight(dp(60));
        r.setPadding(dp(14), dp(9), dp(14), dp(9));
        if (lead != null) {
            r.addView(lead);
        }
        LinearLayout t = col();
        t.addView(line(title, 15, ON, true));
        if (sub != null && sub.length() > 0) {
            t.addView(line(sub, 13, SUB, false));
        }
        LinearLayout.LayoutParams tl = lp(0, H, 1);
        tl.leftMargin = lead != null ? dp(14) : 0;
        tl.rightMargin = dp(8);
        r.addView(t, tl);
        if (right != null) {
            r.addView(right);
        }
        if (click != null) {
            r.setBackground(press(null));
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    click.run();
                }
            });
        }
        return r;
    }

    static TextView rt(String s) {
        return text(s, 13, SUB, false);
    }

    static ImageView chev() {
        return ic("chev", SUB, 20);
    }

    /** Nhãn nhỏ: 0 thường, 1 tốt, 2 xấu, 3 màu chính. */
    static TextView tag(String s, int kind) {
        int bg = kind == 1 ? OKC : kind == 2 ? BADC : kind == 3 ? PRIC : kind == 4 ? WARNC : S2;
        int fg = kind == 1 ? OK : kind == 2 ? BAD : kind == 3 ? ONPRIC : kind == 4 ? WARN : SUB;
        TextView t = text(s, 11.5f, fg, true);
        t.setBackground(shape(bg, 6));
        t.setPadding(dp(7), dp(2), dp(8), dp(3));
        t.setSingleLine();
        if (kind == 1 || kind == 2 || kind == 4) {
            GradientDrawable d = shape(fg, 99);
            d.setSize(dp(6), dp(6));
            t.setCompoundDrawablesWithIntrinsicBounds(d, null, null, null);
            t.setCompoundDrawablePadding(dp(5));
            t.setGravity(Gravity.CENTER_VERTICAL);
        }
        return t;
    }

    /** Chấm trạng thái; pulse = nhấp nháy (đang chạy). */
    static View dot(int color, boolean pulse) {
        View v = new View(a);
        v.setBackground(shape(color, 99));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(8), dp(8)));
        if (pulse) {
            android.animation.ObjectAnimator an = android.animation.ObjectAnimator.ofFloat(v, "alpha", 1f, 0.25f);
            an.setDuration(900);
            an.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            an.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            an.start();
        }
        return v;
    }

    static TextView mono(CharSequence s, float sp, int color) {
        TextView t = text(s, sp, color, false);
        t.setTypeface(Typeface.MONOSPACE);
        return t;
    }

    /** Khung xương khi đang tải: n dòng xám nhấp nháy nhẹ. */
    static View skeleton(int n) {
        LinearLayout c = col();
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        for (int i = 0; i < n; i++) {
            LinearLayout r = row();
            View av = new View(a);
            av.setBackground(shape(S2, 10));
            r.addView(av, new LinearLayout.LayoutParams(dp(38), dp(38)));
            LinearLayout t = col();
            View l1 = new View(a), l2 = new View(a);
            l1.setBackground(shape(S2, 6));
            l2.setBackground(shape(S2, 6));
            t.addView(l1, new LinearLayout.LayoutParams(dp(140 + (i * 37) % 80), dp(12)));
            LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(dp(90), dp(10));
            p2.topMargin = dp(8);
            t.addView(l2, p2);
            LinearLayout.LayoutParams tl = lp(0, H, 1);
            tl.leftMargin = dp(14);
            r.addView(t, tl);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(W, H);
            rl.topMargin = i == 0 ? 0 : dp(16);
            c.addView(r, rl);
        }
        android.animation.ObjectAnimator an = android.animation.ObjectAnimator.ofFloat(c, "alpha", 1f, 0.45f);
        an.setDuration(700);
        an.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        an.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        an.start();
        return c;
    }

    static TextView sec(ViewGroup p, String s) {
        TextView t = text(s, 15.5f, ON, true);
        GradientDrawable bar = shape(PRI, 99);
        bar.setSize(dp(4), dp(15));
        t.setCompoundDrawablesWithIntrinsicBounds(bar, null, null, null);
        t.setCompoundDrawablePadding(dp(8));
        t.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(W, H);
        l.setMargins(dp(2), dp(26), dp(4), dp(10));
        p.addView(t, l);
        return t;
    }

    /** Khung cảnh báo màu vàng: tiêu đề đậm + lời giải thích. */
    static LinearLayout warnBox(String title, String msg) {
        LinearLayout r = row();
        r.setGravity(Gravity.TOP);
        r.setBackground(shape(WARNC, 16));
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.addView(ic("shield", WARN, 20));
        LinearLayout t = col();
        t.addView(text(title, 14, ON, true));
        add(t, text(msg, 13, SUB, false), 2);
        LinearLayout.LayoutParams l = lp(0, H, 1);
        l.leftMargin = dp(12);
        r.addView(t, l);
        return r;
    }

    static TextView empty(String s) {
        TextView t = text(s, 14, SUB, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(26), dp(16), dp(26));
        return t;
    }

    /** Dòng "tên ....... giá trị" trong thẻ. */
    static TextView kv(ViewGroup p, String k, CharSequence v) {
        LinearLayout r = row();
        r.setPadding(0, dp(7), 0, dp(7));
        r.addView(text(k, 14, SUB, false));
        TextView b = text(v, 14, ON, true);
        b.setGravity(Gravity.END);
        LinearLayout.LayoutParams l = lp(0, H, 1);
        l.leftMargin = dp(12);
        r.addView(b, l);
        p.addView(r);
        return b;
    }

    /** Ô chỉ số: nhãn nhỏ, giá trị lớn, dòng phụ. */
    static LinearLayout stat(String label, String value, String sub) {
        LinearLayout k = card();
        k.setPadding(dp(14), dp(12), dp(14), dp(12));
        k.addView(line(label, 12.5f, SUB, false));
        add(k, line(value, 22, ON, true), 2);
        if (sub != null) {
            k.addView(line(sub, 12, SUB, false));
        }
        return k;
    }

    static View meter(float pct, int color) {
        LinearLayout m = row();
        m.setBackground(shape(S2, 99));
        m.setClipToOutline(true);
        pct = Math.max(0, Math.min(100, pct));
        View f = new View(a);
        f.setBackground(shape(color, 99));
        m.addView(f, lp(0, W, pct));
        m.addView(new View(a), lp(0, W, 100 - pct));
        m.setLayoutParams(new LinearLayout.LayoutParams(W, dp(8)));
        return m;
    }

    // ---------------------------------------------------------------- nút, ô nhập, chip

    static LinearLayout btn(String label, String icon, int style, final Runnable click) {
        int bg, fg;
        switch (style) {
            case TONAL: bg = PRIC; fg = ONPRIC; break;
            case OUT: bg = 0; fg = PRI; break;
            case DANGER: bg = BADC; fg = BAD; break;
            default: bg = PRI; fg = ONPRI;
        }
        LinearLayout b = row();
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(48));
        b.setPadding(dp(16), 0, dp(16), 0);
        GradientDrawable g = shape(bg, 12);
        if (style == OUT) {
            g.setStroke(dp(1), LINE);
        }
        b.setBackground(press(g));
        if (icon != null) {
            ImageView i = ic(icon, fg, 20);
            ((LinearLayout.LayoutParams) i.getLayoutParams()).rightMargin = dp(8);
            b.addView(i);
        }
        b.addView(line(label, 14.5f, fg, true));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                click.run();
            }
        });
        return b;
    }

    static void enable(View v, boolean on) {
        v.setEnabled(on);
        v.setAlpha(on ? 1f : 0.45f);
    }

    /** Hàng nút chia đều. */
    static LinearLayout btns(ViewGroup p, View... bs) {
        LinearLayout r = row();
        for (int i = 0; i < bs.length; i++) {
            LinearLayout.LayoutParams l = lp(0, H, 1);
            l.leftMargin = i == 0 ? 0 : dp(10);
            r.addView(bs[i], l);
        }
        add(p, r, 18);
        return r;
    }

    static EditText input(String hint, int type) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextSize(16);
        e.setTextColor(ON);
        e.setHintTextColor(SUB);
        e.setMinHeight(dp(48));
        e.setPadding(dp(14), dp(8), dp(14), dp(8));
        e.setTextSize(15);
        GradientDrawable n = shape(S1, 12), f = shape(S1, 12);
        n.setStroke(dp(1), LINE);
        f.setStroke(dp(1.5f), PRI);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, f);
        s.addState(new int[]{}, n);
        e.setBackground(s);
        return e;
    }

    static final int NUM = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED;
    static final int TXT = InputType.TYPE_CLASS_TEXT;

    static EditText field(ViewGroup p, String label, String value, String hint, int type) {
        if (label != null) {
            add(p, text(label, 12.5f, SUB, true), 12);
        }
        EditText e = input(hint, type);
        if (value != null) {
            e.setText(value);
        }
        add(p, e, label != null ? 6 : 0);
        return e;
    }

    /** Hai cột: trả về hai cột con để đặt ô nhập. */
    static LinearLayout[] two(ViewGroup p) {
        LinearLayout r = new LinearLayout(a);
        LinearLayout x = col(), y = col();
        r.addView(x, lp(0, H, 1));
        LinearLayout.LayoutParams l = lp(0, H, 1);
        l.leftMargin = dp(10);
        r.addView(y, l);
        p.addView(r);
        return new LinearLayout[]{x, y};
    }

    static long num(EditText e, long def) {
        try {
            return Long.parseLong(e.getText().toString().trim());
        } catch (Exception x) {
            return def;
        }
    }

    static CheckBox check(ViewGroup p, String label, boolean on) {
        CheckBox c = new CheckBox(a);
        c.setText(label);
        c.setTextColor(ON);
        c.setTextSize(15);
        c.setChecked(on);
        c.setButtonTintList(ColorStateList.valueOf(PRI));
        add(p, c, 10);
        return c;
    }

    /** Ô tìm kiếm dạng viên thuốc; bấm tìm trên bàn phím thì chạy onEnter. */
    static EditText search(ViewGroup p, String hint, final Runnable onEnter) {
        LinearLayout r = row();
        r.setBackground(surface(S1, 12));
        r.setPadding(dp(14), 0, dp(8), 0);
        r.addView(ic("search", SUB, 18));
        final EditText e = new EditText(a);
        e.setHint(hint);
        e.setSingleLine();
        e.setTextSize(15);
        e.setTextColor(ON);
        e.setHintTextColor(SUB);
        e.setBackground(null);
        e.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        e.setMinHeight(dp(46));
        e.setPadding(dp(12), 0, 0, 0);
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent ev) {
                hideKeys(e);
                if (onEnter != null) {
                    onEnter.run();
                }
                return true;
            }
        });
        r.addView(e, lp(0, H, 1));
        lift(r);
        add(p, r, 0);
        return e;
    }

    static void hideKeys(View v) {
        ((InputMethodManager) a.getSystemService(Activity.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    static void onText(EditText e, final Runnable r) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {
            }

            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            public void afterTextChanged(Editable s) {
                r.run();
            }
        });
    }

    interface Pick {
        void on(String key);
    }

    /** Hàng chip cuộn ngang, chọn một; items = {{khoá, nhãn}, ...}. */
    static HorizontalScrollView chips(ViewGroup p, String[][] items, String sel, final Pick pick) {
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout r = row();
        hs.addView(r);
        for (final String[] it : items) {
            TextView c = text(it[1], 13.5f, SUB, true);
            c.setTag(it[0]);
            c.setGravity(Gravity.CENTER);
            c.setMinHeight(dp(34));
            c.setPadding(dp(13), 0, dp(13), 0);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(H, H);
            l.rightMargin = dp(8);
            r.addView(c, l);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    chipSel(r, it[0]);
                    pick.on(it[0]);
                }
            });
        }
        chipSel(r, sel);
        add(p, hs, 12);
        return hs;
    }

    static void chipSel(LinearLayout r, String k) {
        for (int i = 0; i < r.getChildCount(); i++) {
            TextView c = (TextView) r.getChildAt(i);
            boolean on = k.equals(c.getTag());
            GradientDrawable g = shape(on ? PRIC : S1, 10);
            g.setStroke(Math.max(1, dp(1)), on ? PRI : LINE);
            c.setBackground(press(g));
            c.setTextColor(on ? (dark ? ONPRIC : PRI) : SUB);
        }
    }

    /** Lưới nút thao tác nhanh (3 cột): {icon, nhãn}; cảnh báo = màu đỏ. */
    static LinearLayout grid(ViewGroup p, int cols, View... cells) {
        LinearLayout g = col();
        LinearLayout r = null;
        for (int i = 0; i < cells.length || (r != null && i % cols != 0); i++) {
            if (i % cols == 0) {
                r = new LinearLayout(a);
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(W, H);
                l.topMargin = i == 0 ? 0 : dp(10);
                g.addView(r, l);
            }
            LinearLayout.LayoutParams l = lp(0, W, 1);
            l.leftMargin = i % cols == 0 ? 0 : dp(10);
            r.addView(i < cells.length ? cells[i] : new View(a), l);
        }
        add(p, g, 0);
        return g;
    }

    static LinearLayout tile(String icon, String label, boolean warn, final Runnable click) {
        LinearLayout t = col();
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(6), dp(12), dp(6), dp(10));
        t.setMinimumHeight(dp(88));
        t.setBackground(press(surface(S1, 18)));
        lift(t);
        t.addView(warn ? lead(icon, BADC, BAD) : lead(icon));
        TextView l = text(label, 12.5f, ON, true);
        l.setGravity(Gravity.CENTER);
        l.setMaxLines(2);
        add(t, l, 8);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                click.run();
            }
        });
        return t;
    }

    // ---------------------------------------------------------------- bảng trượt từ dưới lên (chồng được nhiều lớp)

    static Dialog sheet(String title, View body, boolean tall) {
        final Dialog dg = new Dialog(a);
        dg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = col();
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(S1);
        float r = dp(20);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        box.setBackground(bg);
        box.setPadding(dp(20), dp(10), dp(20), dp(20));
        View handle = new View(a);
        handle.setBackground(shape(S3, 99));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(36), dp(4));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(handle, hl);
        if (title != null) {
            add(box, text(title, 19, ON, true), 12);
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(body);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(W, tall ? 0 : H, tall ? 1 : 0);
        sl.topMargin = dp(8);
        box.addView(sv, sl);
        dg.setContentView(box);
        Window w = dg.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(W, tall ? (int) (a.getResources().getDisplayMetrics().heightPixels * 0.88f) : H);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        SHEETS.add(dg);
        dg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface d) {
                SHEETS.remove(dg);
            }
        });
        dg.show();
        return dg;
    }

    static void closeAll() {
        for (Dialog d : new ArrayList<Dialog>(SHEETS)) {
            d.dismiss();
        }
    }

    /** Hỏi lại trước thao tác quan trọng; đồng ý thì đóng mọi bảng rồi chạy fn. */
    static void confirm(String title, String msg, String ok, boolean bad, final Runnable fn) {
        LinearLayout b = col();
        b.addView(text(msg, 15, SUB, false));
        final Dialog[] dg = new Dialog[1];
        btns(b, btn("Huỷ", null, OUT, new Runnable() {
            public void run() {
                dg[0].dismiss();
            }
        }), btn(ok, null, bad ? DANGER : FILL, new Runnable() {
            public void run() {
                closeAll();
                fn.run();
            }
        }));
        dg[0] = sheet(title, b, false);
    }

    interface Text {
        void on(String s);
    }

    /** Hỏi một dòng chữ (vd gõ lại tên để xác nhận xoá). */
    static void ask(String title, String msg, String hint, String ok, boolean bad, final Text fn) {
        LinearLayout b = col();
        if (msg != null) {
            b.addView(text(msg, 15, SUB, false));
        }
        final EditText e = field(b, null, null, hint, TXT);
        final Dialog[] dg = new Dialog[1];
        btns(b, btn("Huỷ", null, OUT, new Runnable() {
            public void run() {
                dg[0].dismiss();
            }
        }), btn(ok, null, bad ? DANGER : FILL, new Runnable() {
            public void run() {
                String v = e.getText().toString().trim();
                closeAll();
                fn.on(v);
            }
        }));
        dg[0] = sheet(title, b, false);
    }

    /** Ô chọn kiểu danh sách thả: bấm mở bảng chọn; khoá đang chọn nằm ở getTag(). */
    static TextView select(ViewGroup p, String label, final String title, final String[][] opts, String sel, final Pick pick) {
        if (label != null) {
            add(p, text(label, 12.5f, SUB, true), 12);
        }
        final TextView t = text("", 15, ON, false);
        t.setMinHeight(dp(48));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(14), dp(8), dp(12), dp(8));
        t.setSingleLine();
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        GradientDrawable g = shape(S1, 12);
        g.setStroke(dp(1), LINE);
        t.setBackground(press(g));
        Drawable d = a.getDrawable(res("down")).mutate();
        d.setTint(SUB);
        d.setBounds(0, 0, dp(18), dp(18));
        t.setCompoundDrawables(null, null, d, null);
        setSel(t, opts, sel);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                LinearLayout b = list(S1);
                final Dialog[] dg = new Dialog[1];
                for (final String[] o : opts) {
                    boolean on = o[0].equals(t.getTag());
                    b.addView(li(null, o[1], null, on ? ic("check", PRI, 20) : null, new Runnable() {
                        public void run() {
                            dg[0].dismiss();
                            setSel(t, opts, o[0]);
                            pick.on(o[0]);
                        }
                    }));
                }
                dg[0] = sheet(title, b, opts.length > 8);
            }
        });
        add(p, t, label != null ? 6 : 0);
        return t;
    }

    static void setSel(TextView t, String[][] opts, String k) {
        t.setTag(k);
        t.setText(k);
        for (String[] o : opts) {
            if (o[0].equals(k)) {
                t.setText(o[1]);
            }
        }
    }

    /** Thông báo ngắn: thanh trượt lên ở cuối màn (snackbar); đang mở bảng thì dùng Toast của hệ thống. */
    static void toast(String m) {
        if (host == null || !SHEETS.isEmpty()) {
            Toast.makeText(a, m, Toast.LENGTH_SHORT).show();
            return;
        }
        final TextView t = text(m, 14, dark ? 0xff0b0e14 : 0xffffffff, false);
        t.setBackground(shape(dark ? 0xffe6e9f0 : 0xff1e2433, 12));
        t.setPadding(dp(16), dp(13), dp(16), dp(13));
        t.setElevation(dp(6));
        FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(W, H, Gravity.BOTTOM);
        l.setMargins(dp(12), 0, dp(12), dp(12));
        host.addView(t, l);
        t.setTranslationY(dp(80));
        t.animate().translationY(0).setDuration(180).start();
        t.postDelayed(new Runnable() {
            public void run() {
                t.animate().alpha(0).setDuration(200).withEndAction(new Runnable() {
                    public void run() {
                        ViewGroup p = (ViewGroup) t.getParent();
                        if (p != null) {
                            p.removeView(t);
                        }
                    }
                }).start();
            }
        }, 2600);
    }

    interface ItemCb {
        void on(JSONObject it);
    }

    /** Chọn vật phẩm: tìm theo tên hoặc ID (items/page). */
    static void itemPicker(final ItemCb cb) {
        LinearLayout b = col();
        final LinearLayout res = list(S2);
        final Dialog[] dg = new Dialog[1];
        final Runnable go = new Runnable() {
            public void run() {
                String q = ((EditText) res.getTag()).getText().toString().trim();
                Api.call("items/page?" + Api.q("q", q, "size", "30", "page", "1"), null, new Api.Ok() {
                    public void run(Object r) {
                        if (!dg[0].isShowing()) {
                            return;
                        }
                        res.removeAllViews();
                        JSONArray rows = ((JSONObject) r).optJSONArray("rows");
                        for (int i = 0; rows != null && i < rows.length(); i++) {
                            final JSONObject x = rows.optJSONObject(i);
                            res.addView(li(av(x.optInt("icon", -1), "gift", 44), x.optString("name"), "#" + x.optInt("id") + " · loại " + x.optInt("type"), null, new Runnable() {
                                public void run() {
                                    dg[0].dismiss();
                                    cb.on(x);
                                }
                            }));
                        }
                        if (res.getChildCount() == 0) {
                            res.addView(empty("Không thấy"));
                        }
                    }
                }, null);
            }
        };
        final EditText q = search(b, "Tên hoặc ID", go);
        res.setTag(q);
        res.addView(empty("Gõ tên để tìm"));
        add(b, res, 12);
        onText(q, new Runnable() {
            public void run() {
                Api.UI.removeCallbacks(go);
                Api.UI.postDelayed(go, 350);
            }
        });
        dg[0] = sheet("Chọn vật phẩm", b, true);
        dg[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        q.requestFocus();
    }

    // ---------------------------------------------------------------- số

    static String fmt(double n) {
        return String.format(VI, "%,d", (long) n);
    }

    /** Số gọn: 1,2 tỷ / 35 tr / 12 k. */
    static String sh(double n) {
        double x = Math.abs(n);
        double[] u = {1e12, 1e9, 1e6, 1e3};
        String[] l = {"nghìn tỷ", "tỷ", "tr", "k"};
        for (int i = 0; i < u.length; i++) {
            if (x >= u[i]) {
                String s = String.format(VI, "%,.1f", n / u[i]);
                if (s.endsWith(",0")) {
                    s = s.substring(0, s.length() - 2);
                }
                return s + " " + l[i];
            }
        }
        return fmt(n);
    }
}
