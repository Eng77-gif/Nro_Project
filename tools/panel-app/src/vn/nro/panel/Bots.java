package vn.nro.panel;

import android.app.Dialog;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static vn.nro.panel.Ui.*;

/** Trung tâm bot: danh sách, tổng quan, quyền chung, tạo bot, lỗi; chi tiết từng bot; AI huấn luyện. */
final class Bots extends Screen {
    static final String[] GENDER = {"Trái Đất", "Namếc", "Xayda"};
    static String tab = "list", st = "", sort = "p", q = "";
    JSONArray acc;
    JSONObject errs;
    LinearLayout body;

    Bots() {
        super("more", "Trung tâm bot", true);
    }

    @Override
    String sub() {
        return "Bot dùng tài khoản riêng của máy chủ";
    }

    @Override
    void build(LinearLayout m) {
        chips(m, new String[][]{{"list", "Bot"}, {"act", "Tổng quan"}, {"perm", "Quyền chung"}, {"new", "Tạo bot"}, {"shop", "Buôn bán"}, {"err", "Lỗi"}}, tab, k -> {
            tab = k;
            draw();
        });
        body = col();
        add(m, body, 12);
        body.addView(skeleton(4));
        get("bot/accounts", body, r -> {
            acc = (JSONArray) r;
            get("bots", body, d -> {
                errs = (JSONObject) d;
                draw();
            });
        });
    }

    void draw() {
        if (acc == null) {
            return;
        }
        body.removeAllViews();
        switch (tab) {
            case "act": overview(); break;
            case "perm": perms(); break;
            case "new": create(); break;
            case "err": errors(); break;
            case "shop": shop(); break;
            default: listTab();
        }
    }

    ArrayList<JSONObject> filtered() {
        ArrayList<JSONObject> l = new ArrayList<JSONObject>();
        String qq = q.toLowerCase();
        for (int i = 0; i < acc.length(); i++) {
            JSONObject a = acc.optJSONObject(i);
            boolean okSt = st.isEmpty() || ("job".equals(st) ? !a.optString("job").isEmpty() && !a.isNull("job") : st.equals(a.optString("state")));
            String hay = (a.optString("name") + " " + a.optString("map") + " " + a.optString("clan") + " " + a.optString("activity") + " " + a.optString("username")).toLowerCase();
            if (okSt && (qq.isEmpty() || hay.contains(qq))) {
                l.add(a);
            }
        }
        Collections.sort(l, (x, y) -> "n".equals(sort) ? x.optString("name").compareToIgnoreCase(y.optString("name"))
                : "t".equals(sort) ? Double.compare(task(y), task(x)) : Double.compare(y.optDouble("power", 0), x.optDouble("power", 0)));
        return l;
    }

    static double task(JSONObject a) {
        try {
            return Double.parseDouble(a.optString("task").replaceAll("[^0-9.].*", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    static int stateColor(String s) {
        return "Đang chơi".equals(s) ? 1 : "Chờ vào game".equals(s) ? 3 : 0;
    }

    void listTab() {
        final EditText qe = search(body, "Tên, bản đồ, bang, hoạt động...", null);
        qe.setText(q);
        final LinearLayout lst = list(S1);
        final TextView cnt = text("", 12.5f, SUB, true);
        final Runnable fill = () -> {
            lst.removeAllViews();
            ArrayList<JSONObject> l = filtered();
            cnt.setText(fmt(l.size()) + " / " + fmt(acc.length()) + " bot" + (l.size() > 300 ? " · hiện 300 đầu" : ""));
            for (int i = 0; i < l.size() && i < 300; i++) {
                final JSONObject b = l.get(i);
                String s = b.optString("state") + (b.optString("job").isEmpty() || b.isNull("job") ? "" : " · giao việc") + " · " + b.optString("activity", "");
                lst.addView(li(av(b.optInt("avatar", -1), "bot", 40), b.optString("name"), s, rt(sh(b.optDouble("power")) + " SM"), () -> a.open(new Bot(b))));
            }
            if (l.isEmpty()) {
                lst.addView(empty("Không có bot phù hợp"));
            }
        };
        onText(qe, () -> {
            q = qe.getText().toString().trim();
            fill.run();
        });
        chips(body, new String[][]{{"", "Tất cả"}, {"Đang chơi", "Đang chơi"}, {"Chờ vào game", "Chờ vào game"}, {"job", "Được giao việc"}, {"Đã tắt", "Đã tắt"}}, st, k -> {
            st = k;
            fill.run();
        });
        select(body, null, "Sắp xếp", new String[][]{{"p", "Sức mạnh cao"}, {"n", "Tên A–Z"}, {"t", "Nhiệm vụ cao"}}, sort, k -> {
            sort = k;
            fill.run();
        });
        ((LinearLayout.LayoutParams) body.getChildAt(body.getChildCount() - 1).getLayoutParams()).topMargin = dp(10);
        btns(body, btn("Giao việc cho bot đang lọc", "bot", TONAL, this::bulkJob));
        add(body, cnt, 16).setPadding(dp(4), 0, 0, 0);
        add(body, lst, 8);
        fill.run();
    }

    void bulkJob() {
        final ArrayList<JSONObject> l = filtered();
        if (l.isEmpty()) {
            toast("Không có bot nào trong bộ lọc");
            return;
        }
        get("bot/job?id=0", r -> {
            JSONArray jobs = ((JSONObject) r).optJSONArray("jobs");
            String[][] o = new String[jobs.length()][];
            for (int i = 0; i < jobs.length(); i++) {
                o[i] = new String[]{jobs.getJSONArray(i).optString(0), jobs.getJSONArray(i).optString(1)};
            }
            LinearLayout b = col();
            b.addView(text(l.size() + " bot đang lọc. Bot làm đúng việc được giao, 0 phút = đến khi đổi.", 14, SUB, false));
            final TextView job = select(b, "Việc", "Việc", o, o.length > 0 ? o[0][0] : "", k -> {
            });
            final EditText min = field(b, "Thời gian (phút)", null, "0", NUM);
            final JSONArray ids = new JSONArray();
            for (JSONObject x : l) {
                ids.put(x.optInt("id"));
            }
            final Dialog[] dg = new Dialog[1];
            btns(b, btn("Trả về tự do", null, OUT, () -> act("bot/jobs", Api.o("ids", ids, "job", "auto"), null, x -> {
                dg[0].dismiss();
                a.reload();
            })), btn("Giao việc", null, FILL, () -> act("bot/jobs", Api.o("ids", ids, "job", job.getTag(), "minutes", num(min, 0)), null, x -> {
                dg[0].dismiss();
                a.reload();
            })));
            dg[0] = sheet("Giao việc", b, false);
        });
    }

    void overview() {
        int on = 0, wait = 0, off = 0;
        double pw = 0;
        java.util.HashSet<String> clans = new java.util.HashSet<String>();
        final LinkedHashMap<String, Integer> ac = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < acc.length(); i++) {
            JSONObject x = acc.optJSONObject(i);
            String s = x.optString("state");
            if ("Đang chơi".equals(s)) {
                on++;
                pw += x.optDouble("power", 0);
                if (!x.optString("clan").isEmpty() && !x.isNull("clan")) {
                    clans.add(x.optString("clan"));
                }
                String k = x.optString("activity").isEmpty() ? "Luyện tập" : x.optString("activity");
                ac.put(k, ac.containsKey(k) ? ac.get(k) + 1 : 1);
            } else if ("Chờ vào game".equals(s)) {
                wait++;
            } else if ("Đã tắt".equals(s)) {
                off++;
            }
        }
        grid(body, 2, stat("Tổng bot", fmt(acc.length()), null), stat("Đang chơi", fmt(on), null), stat("Chờ vào game", fmt(wait), null),
                stat("Đã tắt", fmt(off), null), stat("Tổng sức mạnh", sh(pw), null), stat("Bang có bot", fmt(clans.size()), null));
        sec(body, "Bot đang làm gì");
        LinearLayout c = card();
        ArrayList<Map.Entry<String, Integer>> e = new ArrayList<Map.Entry<String, Integer>>(ac.entrySet());
        Collections.sort(e, (x, y) -> y.getValue() - x.getValue());
        int mx = e.isEmpty() ? 1 : e.get(0).getValue();
        for (Map.Entry<String, Integer> it : e) {
            LinearLayout r = row();
            r.addView(line(it.getKey(), 14, ON, false), lp(0, H, 1));
            r.addView(line(String.valueOf(it.getValue()), 14, ON, true));
            add(c, r, c.getChildCount() == 0 ? 0 : 10);
            add(c, meter(100f * it.getValue() / mx, PRI), 4);
        }
        if (e.isEmpty()) {
            c.addView(empty("Chưa có bot đang chơi"));
        }
        body.addView(c);
        sec(body, "Điều khiển toàn bộ");
        btns(body, btn("Bật tất cả", "power", TONAL, () -> act("bot/all", Api.o("on", 1), "Đã bật tất cả bot", r -> a.reload())),
                btn("Tắt tất cả", null, OUT, () -> confirm("Tắt tất cả bot?", "Mọi bot rời game.", "Tắt", true, () -> act("bot/all", Api.o("on", 0), "Đã tắt tất cả bot", r -> a.reload()))));
        btns(body, btn("Ai đang có vật phẩm?", "search", OUT, () -> a.open(new People.Owners("bot"))));
        btns(body, btn("Xoá hết bot", "trash", DANGER, () -> ask("Xoá HẲN mọi bot?", "Xoá nhân vật, hành trang, không khôi phục được. Bang do bot làm chủ sẽ nhường cho người thật, không còn thì giải tán. Gõ XOA HET để xác nhận.",
                "XOA HET", "Xoá hết", true, v -> {
                    if (!"XOA HET".equals(v)) {
                        toast("Chưa gõ đúng XOA HET");
                        return;
                    }
                    act("bot/deleteall", Api.o("confirm", "XOA HET"), null, r -> a.reload());
                })));
    }

    void perms() {
        body.addView(text("Tắt việc nào thì bot không chọn việc đó nữa. Bấm một việc để sửa khung giờ (vd 20-23) và số bot tối đa.", 13, SUB, false));
        final LinearLayout box = col();
        add(body, box, 10);
        box.addView(skeleton(4));
        get("bot/perms", box, r -> permDraw(box, (JSONObject) r));
    }

    void permDraw(final LinearLayout box, JSONObject r) {
        box.removeAllViews();
        JSONArray pr = r.optJSONArray("presets");
        if (pr != null && pr.length() > 0) {
            String[][] o = new String[pr.length()][];
            for (int i = 0; i < pr.length(); i++) {
                o[i] = new String[]{pr.optString(i), pr.optString(i)};
            }
            add(box, text("Mẫu cài sẵn", 12.5f, SUB, true), 0);
            chips(box, o, "", k -> confirm("Áp mẫu " + k + "?", "Áp cho cài đặt chung của toàn bộ bot.", "Áp mẫu", false,
                    () -> act("bot/preset", Api.o("name", k), "Đã áp mẫu " + k, x -> permDraw(box, (JSONObject) x))));
        }
        LinearLayout L = list(S1);
        JSONArray ps = r.optJSONArray("perms");
        for (int i = 0; ps != null && i < ps.length(); i++) {
            final JSONObject p = ps.optJSONObject(i);
            final CheckBox cb = new CheckBox(a);
            cb.setChecked(p.optBoolean("on"));
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(PRI));
            cb.setOnCheckedChangeListener((v, on) -> act("bot/perm", Api.o("k", p.optString("k"), "on", on ? 1 : 0), (on ? "Cho phép: " : "Đã tắt: ") + p.optString("name"), null));
            String s = (p.optString("hours").isEmpty() ? "Cả ngày" : "Giờ " + p.optString("hours"))
                    + (p.optBoolean("limitable") ? " · " + (p.optInt("limit") > 0 ? "tối đa " + p.optInt("limit") + " bot" : "không giới hạn") : "");
            L.addView(li(null, p.optString("name"), s, cb, () -> {
                LinearLayout b = col();
                final EditText h = field(b, "Khung giờ", p.optString("hours"), "Cả ngày (vd 20-23)", TXT);
                final EditText lim = p.optBoolean("limitable") ? field(b, "Tối đa bot cùng lúc", p.optInt("limit") > 0 ? p.optString("limit") : "", "Không giới hạn", NUM) : null;
                People.form(p.optString("name"), b, "Lưu", () -> act("bot/permcfg", Api.o("k", p.optString("k"), "hours", h.getText().toString().trim(), "limit", lim == null ? 0 : num(lim, 0)),
                        "Đã lưu khung giờ / giới hạn", x -> {
                            closeAll();
                            permDraw(box, (JSONObject) x);
                        }));
            }));
        }
        add(box, L, 12);
        JSONArray cu = r.optJSONArray("custom");
        if (cu != null && cu.length() > 0) {
            add(box, text(cu.length() + " bot đang có quyền riêng, quyền riêng đè lên cài đặt chung.", 12.5f, SUB, false), 10);
        }
    }

    void create() {
        LinearLayout c = card();
        final EditText nm = field(c, "Tên nhân vật", null, "Để trống: tên ngẫu nhiên", TXT);
        final TextView g = select(c, "Hành tinh", "Hành tinh", new String[][]{{"-1", "Ngẫu nhiên"}, {"0", "Trái Đất"}, {"1", "Namếc"}, {"2", "Xayda"}}, "-1", k -> {
        });
        LinearLayout[] t = two(c);
        final EditText pw = field(t[0], "Sức mạnh ban đầu", null, "0", NUM), tk = field(t[1], "Nhiệm vụ ban đầu", null, "0: từ đầu", NUM);
        final EditText n = field(c, "Số lượng bot", "10", null, NUM);
        add(c, text("Tạo nhiều bot sẽ dùng tên ngẫu nhiên. Bot vào game dần: 20 bot / 30 giây.", 12.5f, SUB, false), 10);
        btns(c, btn("Tạo bot", "plus", FILL, () -> {
            long cnt = Math.max(1, num(n, 1));
            act("bot/create", Api.o("name", cnt > 1 ? "" : nm.getText().toString().trim(), "gender", Integer.parseInt((String) g.getTag()), "power", num(pw, 0), "task", num(tk, 0), "count", cnt),
                    "Đã tạo bot, vào game dần (20 bot / 30 giây)", r -> a.reload());
        }));
        body.addView(c);
    }

    /** Sổ buôn bán của bot: nhóm A / B theo kênh, lý do huỷ, ký gửi, nhật ký gần đây. */
    void shop() {
        final LinearLayout box = col();
        body.addView(box);
        box.addView(skeleton(3));
        get("bot/shop", box, r -> {
            JSONObject j = (JSONObject) r;
            box.removeAllViews();
            add(box, text(j.optString("note"), 12.5f, SUB, false), 0);
            LinearLayout c = card();
            JSONArray l = j.optJSONArray("lines");
            if (l == null || l.length() == 0) {
                c.addView(empty("Chưa có hội thoại mua bán nào"));
            } else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < l.length(); i++) {
                    sb.append(i > 0 ? "\n\n" : "").append(l.optString(i));
                }
                c.addView(text(sb.toString(), 13.5f, ON, false));
            }
            add(box, c, 10);
            JSONObject why = j.optJSONObject("cancel");
            StringBuilder w = new StringBuilder(j.optString("consign"));
            if (why != null && why.length() > 0) {
                w.append("\nLý do huỷ:");
                java.util.Iterator<String> it = why.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    w.append("\n  ").append(k).append(": ").append(why.optLong(k));
                }
            }
            LinearLayout c2 = card();
            c2.addView(text(w.toString(), 13.5f, ON, false));
            add(box, c2, 10);
            JSONArray rc = j.optJSONArray("recent");
            if (rc != null && rc.length() > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < rc.length(); i++) {
                    sb.append(i > 0 ? "\n" : "").append(rc.optString(i));
                }
                LinearLayout c3 = card();
                c3.addView(mono(sb, 11.5f, SUB));
                add(box, c3, 10);
            }
            LinearLayout c4 = card();
            btns(c4, btn("Xoá số liệu buôn bán", null, OUT, () -> act("bot/shop/reset", Api.o(), "Đã xoá số liệu", x -> draw())));
            add(box, c4, 10);
        });
    }

    void errors() {
        body.addView(text("Nhật ký lỗi: logs/bot.log", 13, SUB, false));
        LinearLayout c = card();
        JSONArray e = errs == null ? null : errs.optJSONArray("errors");
        if (e == null || e.length() == 0) {
            c.addView(empty("Không ghi nhận lỗi gần đây"));
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < e.length(); i++) {
                sb.append(i > 0 ? "\n" : "").append(e.optString(i));
            }
            TextView t = mono(sb, 11.5f, BAD);
            t.setTextIsSelectable(true);
            c.addView(t);
        }
        add(body, c, 10);
    }

    // ---------------------------------------------------------------- một bot

    static final class Bot extends Screen {
        final JSONObject b;
        final int id;
        LinearLayout jobBox, permBox;

        Bot(JSONObject b) {
            super("more", "Bot", true);
            this.b = b;
            id = b.optInt("id");
        }

        @Override
        String sub() {
            return b.optString("name");
        }

        @Override
        void build(LinearLayout m) {
            LinearLayout hd = card();
            hd.setOrientation(LinearLayout.HORIZONTAL);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.addView(av(b.optInt("avatar", -1), "bot", 60));
            LinearLayout t = col();
            t.addView(line(b.optString("name"), 20, ON, true));
            t.addView(line("#" + id + " · " + b.optString("username"), 13, SUB, false));
            LinearLayout tags = row();
            tags.addView(tag(b.optString("state"), stateColor(b.optString("state"))));
            if (!b.optString("job").isEmpty() && !b.isNull("job")) {
                tags.addView(Players.Player.gap(tag("giao: " + b.optString("job"), 3)));
            }
            add(t, tags, 6);
            LinearLayout.LayoutParams tl = lp(0, H, 1);
            tl.leftMargin = dp(14);
            hd.addView(t, tl);
            m.addView(hd);
            add(m, text(b.optString("activity").isEmpty() ? "Chưa có hoạt động" : b.optString("activity"), 14, ON, false), 10).setPadding(dp(4), 0, dp(4), 0);
            int g = b.optInt("gender", -1);
            ((LinearLayout.LayoutParams) grid(m, 2, stat("Sức mạnh", sh(b.optDouble("power")), fmt(b.optDouble("power"))), stat("Nhiệm vụ", b.optString("task", "—"), null),
                    stat("Vàng", b.isNull("gold") || !b.has("gold") ? "—" : sh(b.optDouble("gold")), null), stat("Hành tinh", g >= 0 && g < 3 ? GENDER[g] : "—", null)).getLayoutParams()).topMargin = dp(10);
            LinearLayout c = card();
            kv(c, "Bản đồ", b.optString("map").isEmpty() || b.isNull("map") ? "Chưa vào bản đồ" : b.optString("map"));
            kv(c, "Bang", b.optString("clan").isEmpty() || b.isNull("clan") ? "Chưa có bang" : b.optString("clan"));
            add(m, c, 12);
            final boolean en = b.optBoolean("enabled");
            btns(m, btn("Hành trang", null, TONAL, () -> a.open(new Players.Player(id))),
                    btn(en ? "Tắt bot" : "Bật bot", "power", OUT, () -> act("bot/account", Api.o("id", id, "on", en ? 0 : 1), "Đã lưu", r -> a.onBackPressed())));
            btns(m, btn("Xoá bot", "trash", DANGER, () -> confirm("Xoá bot?", "Xoá hẳn tài khoản bot này (nhân vật, hành trang).", "Xoá", true,
                    () -> act("bot/delete", Api.o("id", id, "confirm", "XOA"), "Đã xoá", r -> a.onBackPressed()))));

            sec(m, "Giao việc");
            jobBox = col();
            m.addView(jobBox);
            jobBox.addView(skeleton(2));
            get("bot/job?id=" + id, jobBox, r -> jobDraw((JSONObject) r));
            sec(m, "Quyền riêng");
            add(m, text("\"Theo chung\" dùng cài đặt chung của toàn bộ bot. Khung giờ và giới hạn vẫn theo cài đặt chung.", 13, SUB, false), 0);
            permBox = col();
            add(m, permBox, 8);
            permBox.addView(skeleton(3));
            get("bot/perms?id=" + id, permBox, r -> permDraw((JSONObject) r));
        }

        void jobDraw(JSONObject j) {
            jobBox.removeAllViews();
            JSONArray jobs = j.optJSONArray("jobs");
            String[][] o = new String[jobs.length() + 1][];
            o[0] = new String[]{"auto", "Tự do (bot tự chọn)"};
            String nm = "Tự do";
            for (int i = 0; i < jobs.length(); i++) {
                o[i + 1] = new String[]{jobs.optJSONArray(i).optString(0), jobs.optJSONArray(i).optString(1)};
                if (o[i + 1][0].equals(j.optString("job"))) {
                    nm = o[i + 1][1];
                }
            }
            String until = "";
            if (j.optLong("until") > 0) {
                java.util.Calendar c = java.util.Calendar.getInstance();
                c.setTimeInMillis(j.optLong("until"));
                until = String.format(VI, " (đến %02d:%02d)", c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
            }
            LinearLayout c = card();
            c.addView(text((j.optBoolean("online") ? "Đang: " + j.optString("activity", "—") : "Bot chưa vào game") + "\nViệc giao: " + nm + until, 14, ON, false));
            final TextView job = select(c, "Việc", "Việc", o, j.optString("job").isEmpty() ? "auto" : j.optString("job"), k -> {
            });
            final EditText min = field(c, "Trong (phút, 0 = đến khi đổi)", null, "0", NUM);
            btns(c, btn("Trả về tự do", null, OUT, () -> act("bot/job", Api.o("id", id, "job", "auto"), "Bot về tự do", x -> jobDraw((JSONObject) x))),
                    btn("Giao việc", null, FILL, () -> act("bot/job", Api.o("id", id, "job", job.getTag(), "minutes", num(min, 0)), "Đã giao việc, bot đổi việc trong vài giây", x -> jobDraw((JSONObject) x))));
            add(c, text("Khởi động lại server thì bot về tự do.", 12.5f, SUB, false), 10);
            jobBox.addView(c);
            JSONArray once = j.optJSONArray("once");
            if (once != null && once.length() > 0) {
                add(jobBox, text("Làm ngay 1 lần", 12.5f, SUB, true), 12);
                String[][] ob = new String[once.length()][];
                for (int i = 0; i < once.length(); i++) {
                    ob[i] = new String[]{once.optJSONArray(i).optString(0), once.optJSONArray(i).optString(1)};
                }
                chips(jobBox, ob, "", k -> act("bot/once", Api.o("id", id, "action", k), null, null));
            }
        }

        void permDraw(JSONObject r) {
            permBox.removeAllViews();
            JSONArray pr = r.optJSONArray("presets");
            String[][] o = new String[(pr == null ? 0 : pr.length()) + 1][];
            for (int i = 0; pr != null && i < pr.length(); i++) {
                o[i] = new String[]{pr.optString(i), pr.optString(i)};
            }
            o[o.length - 1] = new String[]{"\u0000reset", "Theo chung hết"};
            chips(permBox, o, "", k -> {
                if (k.equals("\u0000reset")) {
                    act("bot/permreset", Api.o("id", id), "Bot này theo cài đặt chung", x -> permDraw((JSONObject) x));
                } else {
                    act("bot/preset", Api.o("id", id, "name", k), "Đã áp mẫu " + k, x -> permDraw((JSONObject) x));
                }
            });
            LinearLayout L = list(S1);
            JSONArray ps = r.optJSONArray("perms");
            for (int i = 0; ps != null && i < ps.length(); i++) {
                final JSONObject p = ps.optJSONObject(i);
                final String[][] opt = {{"-1", "Theo chung (" + (p.optBoolean("on") ? "được" : "cấm") + ")"}, {"1", "Cho phép"}, {"0", "Cấm"}};
                String cur = p.isNull("own") || !p.has("own") ? "-1" : p.optBoolean("own") ? "1" : "0";
                int kind = "-1".equals(cur) ? 0 : "1".equals(cur) ? 1 : 2;
                final String curF = cur;
                L.addView(li(null, p.optString("name"), null, tag(opt[kind][1], kind), () -> {
                    LinearLayout b = list(S1);
                    final Dialog[] dg = new Dialog[1];
                    for (final String[] x : opt) {
                        b.addView(li(null, x[1], null, x[0].equals(curF) ? ic("check", PRI, 20) : null, () -> {
                            dg[0].dismiss();
                            act("bot/perm", Api.o("id", id, "k", p.optString("k"), "on", Integer.parseInt(x[0])), "Đã lưu", y -> permDraw((JSONObject) y));
                        }));
                    }
                    dg[0] = sheet(p.optString("name"), b, false);
                }));
            }
            add(permBox, L, 12);
        }
    }

    // ---------------------------------------------------------------- AI

    static final class Ai extends Screen {
        JSONObject d;
        String tier;

        Ai() {
            super("more", "AI huấn luyện bot", true);
        }

        @Override
        String sub() {
            return "Bộ não tự học của bot";
        }

        @Override
        void build(final LinearLayout m) {
            m.addView(skeleton(4));
            get("ai", m, r -> {
                d = (JSONObject) r;
                m.removeAllViews();
                draw(m);
            });
        }

        /** AI thầy: model ngôn ngữ cài trên máy chủ, đọc kinh nghiệm bot rồi dạy lại (chọn việc, map, chiêu, lối đồ, chat). */
        void coach(LinearLayout m, JSONObject k) {
            if (k == null) {
                return;
            }
            sec(m, "AI thầy (model trên máy)");
            LinearLayout c = card();
            String err = k.optString("error");
            long last = k.optLong("last");
            kv(c, "Lần dạy gần nhất", k.optBoolean("busy") ? "Đang hỏi model..." : last > 0 ? new java.text.SimpleDateFormat("HH:mm dd/MM", VI).format(new java.util.Date(last)) : "Chưa có");
            if (!k.optString("note").isEmpty()) {
                kv(c, "Lời khuyên", k.optString("note"));
            }
            if (!err.isEmpty()) {
                add(c, warnBox("Lỗi gần nhất", err), 8);
            }
            final CheckBox on = check(c, "Bật AI thầy dạy bot", k.optBoolean("enabled"));
            final boolean wasOn = k.optBoolean("enabled");
            on.setOnCheckedChangeListener((v, checked) -> {
                if (!checked && wasOn) { // tắt: có hiệu lực ngay, không cần bấm Lưu
                    act("ai/coach", Api.o("enabled", false), "Đã tắt AI thầy", r -> a.reload());
                    return;
                }
                if (!checked || wasOn) {
                    return;
                }
                on.setChecked(false); // chỉ bật sau khi đồng ý cảnh báo, máy chủ cài xong mới bật
                get("ai/check", r -> warnOn((JSONObject) r));
            });
            add(c, line("Tắt AI thầy: bot chỉ chơi theo số liệu game, không dùng lời khuyên nào (mốc để so khi thử model).", 12, SUB, false), 4);
            final CheckBox pa = check(c, "Tạm dừng cập nhật (bot vẫn dùng lời khuyên cũ, không hỏi model)", k.optBoolean("paused"));
            pa.setOnCheckedChangeListener((v, checked) -> act("ai/coach", Api.o("paused", checked), checked ? "Đã tạm dừng cập nhật" : "Tiếp tục cập nhật", null));
            final CheckBox ch = check(c, "Bot chat bằng AI (lỗi thì dùng câu mẫu)", k.optBoolean("chat"));
            ch.setOnCheckedChangeListener((v, checked) -> act("ai/coach", Api.o("chat", checked), checked ? "Đã bật chat AI" : "Đã tắt chat AI", null));
            final CheckBox nt = check(c, "Thông báo về điện thoại (dạy bot, lỗi, cài model)", AiNotify.on(a));
            nt.setOnCheckedChangeListener((v, checked) -> {
                if (checked && android.os.Build.VERSION.SDK_INT >= 33
                        && a.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 41);
                }
                AiNotify.set(a, checked);
                toast(checked ? "Đã bật thông báo, app kiểm tra mỗi 15 phút" : "Đã tắt thông báo");
            });
            final EditText url = field(c, "Địa chỉ model", k.optString("url"), "http://127.0.0.1:11434", TXT);
            final EditText md = field(c, "Tên model", k.optString("model"), "qwen3:4b-instruct-2507-q4_K_M", TXT);
            add(c, btn("Chọn model", null, OUT, () -> get("ai/models", r -> models((JSONObject) r, md))), 8);
            if (!k.optString("pullStatus").isEmpty()) {
                int pct = k.optInt("pullPct");
                kv(c, "Tải " + k.optString("pullName"), pct >= 0 && pct < 100 && !k.optString("pullStatus").startsWith("Lỗi")
                        ? pct + "% (" + k.optString("pullStatus") + ")" : k.optString("pullStatus"));
            }
            final EditText mi = field(c, "Dạy lại sau mỗi (phút)", String.valueOf(k.optInt("minutes")), "15", NUM);
            mi.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
            add(c, text("Ollama: để địa chỉ như trên. LM Studio / llama.cpp: địa chỉ kết thúc bằng /v1. Model tắt thì bot vẫn tự học như cũ.", 12.5f, SUB, false), 10);
            final Api.Ok reload = r -> a.reload();
            btns(c, btn("Thử", null, TONAL, () -> act("ai/coach", body(on, ch, url, md, mi, false), "Đang thử...", // lưu ô nhập trước: thử đúng model đang ghi
                    x -> act("ai/test", new JSONObject(), null, null))),
                    btn("Dạy ngay", null, TONAL, () -> act("ai/coach", body(on, ch, url, md, mi, true), "Đang hỏi model, xem lại sau ít phút", reload)),
                    btn("Lưu", null, FILL, () -> act("ai/coach", body(on, ch, url, md, mi, false), "Đã lưu", reload)));
            m.addView(c);
            history(m);
            JSONArray pol = k.optJSONArray("policy");
            if (pol == null || pol.length() == 0) {
                return;
            }
            JSONArray acts = d.optJSONArray("actions");
            String[] st = {"Sức đánh", "Trâu", "Cân bằng"};
            sec(m, "Lời khuyên theo bậc");
            for (int i = 0; i < pol.length(); i++) {
                JSONObject p = pol.optJSONObject(i);
                LinearLayout pc = card();
                add(pc, text("Bậc " + p.optString("tier"), 14.5f, ON, true), 0);
                JSONArray w = p.optJSONArray("actions");
                if (w != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j < w.length() && acts != null; j++) {
                        double v = w.optDouble(j);
                        if (v != 0) {
                            sb.append(sb.length() > 0 ? ", " : "").append(acts.optString(j)).append(v > 0 ? " +" : " ").append(String.format(VI, "%.1f", v));
                        }
                    }
                    if (sb.length() > 0) {
                        kv(pc, "Việc", sb);
                    }
                }
                names(pc, "Map nên đi", p.optJSONArray("prefer"));
                names(pc, "Map nên tránh", p.optJSONArray("avoid"));
                names(pc, "Chiêu ưu tiên", p.optJSONArray("skills"));
                JSONArray sw = p.optJSONArray("style");
                if (sw != null) {
                    kv(pc, "Lối đồ", String.format(VI, "%s %.0f%%, %s %.0f%%, %s %.0f%%", st[0], sw.optDouble(0) * 100, st[1], sw.optDouble(1) * 100, st[2], sw.optDouble(2) * 100));
                }
                add(m, pc, i > 0 ? 10 : 0);
            }
        }

        private static final String[][] KINDS = {{"", "Tất cả"}, {"day", "Dạy bot"}, {"chat", "Chat"}, {"loi", "Lỗi"}, {"cai", "Cài model"}, {"bat", "Bật / tắt"}};

        /** Lịch sử AI thầy: 8 việc gần nhất, bấm Xem tất cả để lọc theo loại. */
        void history(final LinearLayout m) {
            sec(m, "Lịch sử AI thầy");
            final LinearLayout h = list(S1);
            m.addView(h);
            get("ai/log", r -> {
                JSONArray l = (JSONArray) r;
                if (l.length() == 0) {
                    h.addView(empty("Chưa có việc nào. AI thầy bật rồi sẽ ghi lại mỗi lần dạy bot, chat, lỗi, cài model."));
                    return;
                }
                rows(h, l, 8);
                h.addView(li(null, "Xem tất cả", null, ic("chev", SUB, 18), () -> all("")));
            });
        }

        private void rows(LinearLayout h, JSONArray l, int max) {
            for (int i = 0; i < l.length() && i < max; i++) {
                JSONObject e = l.optJSONObject(i);
                String kind = e.optString("kind"), name = kind;
                for (String[] k : KINDS) {
                    if (k[0].equals(kind)) {
                        name = k[1];
                    }
                }
                LinearLayout row = li(null, e.optString("text"), Sys.Backup.time(e.optLong("t")) + " · " + name, tag(name,
                        kind.equals("loi") ? 2 : kind.equals("day") ? 3 : kind.equals("cai") || kind.equals("bat") ? 1 : 0), null);
                TextView title = (TextView) ((LinearLayout) row.getChildAt(0)).getChildAt(0);
                title.setSingleLine(false); // lời khuyên / câu chat dài: hiện đủ
                title.setMaxLines(6);
                h.addView(row);
            }
        }

        private void all(final String kind) {
            get("ai/log?kind=" + kind, r -> {
                LinearLayout b = col();
                final Dialog[] dg = new Dialog[1];
                chips(b, KINDS, kind, k -> {
                    dg[0].dismiss();
                    all(k);
                });
                LinearLayout h = list(S1);
                JSONArray l = (JSONArray) r;
                if (l.length() == 0) {
                    h.addView(empty("Không có việc nào"));
                }
                rows(h, l, 200);
                add(b, h, 10);
                dg[0] = sheet("Lịch sử AI thầy", b, true);
            });
        }

        /** Cảnh báo trước khi bật: AI tốn RAM / CPU của máy chủ. Đồng ý thì máy chủ tự cài Ollama + model hợp RAM rồi bật. */
        void warnOn(JSONObject r) {
            String ram = String.format(VI, "RAM máy chủ %.1f GB, còn trống %.1f GB.", r.optLong("ramTotal") / 1024.0, r.optLong("ramFree") / 1024.0);
            if (r.optBoolean("weak")) {
                confirm("Máy quá yếu", ram + " Cần ít nhất 1,4 GB RAM trống mới chạy được AI. Bot vẫn tự học như cũ.", "Đã hiểu", false, () -> {
                });
                return;
            }
            final String model = r.optString("model");
            String msg = ram + "\n\nAI thầy chạy model " + model + " ngay trên máy chủ, chiếm khoảng "
                    + String.format(VI, "%.1f GB RAM", r.optLong("need") / 1024.0) + " và rất nhiều CPU khi đang nghĩ. Máy yếu có thể làm server game giật, lag."
                    + "\n\nĐồng ý thì máy chủ tự " + (r.optBoolean("hasOllama") ? "" : r.optBoolean("termux") ? "cài Ollama (pkg install ollama), " : "cài Ollama (bộ cài ollama.com, cần root), ")
                    + "tải model (" + String.format(VI, "%.1f GB", r.optLong("mb") / 1024.0) + ") rồi mới bật. Tắt lại bất cứ lúc nào.";
            confirm("Bật AI thầy?", msg, "Đồng ý, cài", true,
                    () -> act("ai/setup", Api.o("confirm", true, "model", model), "Đang cài, xem tiến độ ở mục AI thầy", x -> a.reload()));
        }

        /** Bảng chọn model: model đã cài trong Ollama (bấm để dùng) và model gợi ý theo RAM máy chủ (bấm để tải). */
        void models(JSONObject r, final EditText md) {
            LinearLayout b = col();
            final long free = r.optLong("ramFree"), tot = r.optLong("ramTotal");
            add(b, text(String.format(VI, "RAM máy chủ: %.1f GB, còn trống %.1f GB. Model chạy bằng RAM này (cả trên điện thoại chạy Termux).", tot / 1024.0, free / 1024.0), 13, SUB, false), 0);
            final Dialog[] dg = new Dialog[1];
            if (!r.optBoolean("online")) {
                add(b, warnBox("Chưa kết nối được Ollama", r.optString("error") + "\nTermux: gõ nro, chọn A để cài AI. Máy tính: cài Ollama từ ollama.com."), 10);
            }
            JSONArray in = r.optJSONArray("installed");
            if (in != null && in.length() > 0) {
                sec(b, "Đã cài");
                LinearLayout l = list(S1);
                for (int i = 0; i < in.length(); i++) {
                    final String n = in.optJSONObject(i).optString("name");
                    long mb = in.optJSONObject(i).optLong("mb");
                    l.addView(li(null, n, mb > 0 ? String.format(VI, "%.1f GB", mb / 1024.0) : null,
                            n.equals(md.getText().toString()) ? ic("check", PRI, 20) : null, () -> {
                        md.setText(n);
                        dg[0].dismiss();
                        act("ai/coach", Api.o("model", n), "Đã chọn " + n, null);
                    }));
                }
                b.addView(l);
            }
            if (r.optBoolean("online")) {
                sec(b, "Tải thêm");
                LinearLayout l = list(S1);
                JSONArray sg = r.optJSONArray("suggest");
                for (int i = 0; i < sg.length(); i++) {
                    final String n = sg.optJSONObject(i).optString("name");
                    if (in != null && in.toString().contains("\"" + n + "\"")) {
                        continue; // đã cài
                    }
                    long mb = sg.optJSONObject(i).optLong("mb"), need = sg.optJSONObject(i).optLong("need");
                    boolean fit = free <= 0 || need <= free;
                    l.addView(li(null, n, String.format(VI, "Tải %.1f GB · cần %.1f GB RAM", mb / 1024.0, need / 1024.0),
                            tag(fit ? "Vừa máy" : "Nặng", fit ? 1 : 4), () -> {
                        dg[0].dismiss();
                        act("ai/pull", Api.o("name", n), "Đang tải " + n + ", tải xong tự dùng", x -> a.reload());
                    }));
                }
                b.addView(l);
            }
            dg[0] = sheet("Chọn model", b, true);
        }

        private void names(LinearLayout p, String k, JSONArray v) {
            if (v != null && v.length() > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < v.length(); i++) {
                    sb.append(i > 0 ? ", " : "").append(v.optString(i));
                }
                kv(p, k, sb);
            }
        }

        private JSONObject body(CheckBox on, CheckBox ch, EditText url, EditText md, EditText mi, boolean run) {
            return Api.o("enabled", on.isChecked(), "chat", ch.isChecked(), "url", url.getText().toString().trim(),
                    "model", md.getText().toString().trim(), "minutes", mi.getText().toString().replaceAll("[^0-9]", "").isEmpty() ? 15 : Integer.parseInt(mi.getText().toString().replaceAll("[^0-9]", "")), "run", run);
        }

        void draw(LinearLayout m) {
            final JSONArray table = d.optJSONArray("table"), recent = d.optJSONArray("recent"), actions = d.optJSONArray("actions");
            double avg = 0;
            for (int i = 0; i < recent.length(); i++) {
                avg += recent.optJSONArray(i).optDouble(3);
            }
            avg = recent.length() > 0 ? avg / recent.length() : 0;
            grid(m, 2, stat("Trạng thái", d.optBoolean("enabled") ? "Đang học" : "Đã tắt", null), stat("Lượt đã học", fmt(d.optDouble("episodes")), null),
                    stat("Bậc đã gặp", String.valueOf(table.length()), null), stat("Thưởng TB gần đây", String.format(VI, "%.2f", avg), null));

            sec(m, "Điều khiển");
            LinearLayout c = card();
            final CheckBox on = check(c, "Bật AI (tắt: bot chọn việc ngẫu nhiên)", d.optBoolean("enabled"));
            final SeekBar[] sb = new SeekBar[2];
            final double[] val = {d.optDouble("epsilon"), d.optDouble("alpha")};
            String[] lb = {"Khám phá ε", "Tốc độ học α"};
            final int[][] rg = {{0, 50}, {2, 80}};
            for (int i = 0; i < 2; i++) {
                final int k = i;
                final TextView t = add(c, text("", 13.5f, ON, true), 12);
                sb[i] = new SeekBar(a);
                sb[i].setMax(rg[i][1] - rg[i][0]);
                sb[i].setProgress((int) Math.round(val[i] * 100) - rg[i][0]);
                sb[i].setProgressTintList(android.content.res.ColorStateList.valueOf(PRI));
                sb[i].setThumbTintList(android.content.res.ColorStateList.valueOf(PRI));
                final String name = lb[i];
                t.setText(String.format(VI, "%s: %.2f", name, val[i]));
                sb[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    public void onProgressChanged(SeekBar s, int p, boolean u) {
                        val[k] = (p + rg[k][0]) / 100.0;
                        t.setText(String.format(VI, "%s: %.2f", name, val[k]));
                    }

                    public void onStartTrackingTouch(SeekBar s) {
                    }

                    public void onStopTrackingTouch(SeekBar s) {
                    }
                });
                add(c, sb[i], 4);
            }
            add(c, text("ε: phần số lần thử ngẫu nhiên (nên 0,02 - 0,1). α: mức tin kết quả mới (cao: đổi nhanh, dễ dao động).", 12.5f, SUB, false), 10);
            btns(c, btn("Học lại", null, DANGER, () -> confirm("Học lại từ đầu?", "Xoá hết kinh nghiệm AI đã học.", "Xoá", true,
                    () -> act("ai/reset", new JSONObject(), "Đã xoá, AI học lại từ đầu", r -> a.reload()))),
                    btn("Lưu", null, FILL, () -> act("ai/set", Api.o("enabled", on.isChecked(), "epsilon", val[0], "alpha", val[1]), "Đã lưu", r -> a.reload())));
            m.addView(c);
            coach(m, d.optJSONObject("coach"));

            sec(m, "Phần thưởng gần đây");
            LinearLayout rc = card();
            if (recent.length() == 0) {
                rc.addView(empty("Chưa có lượt nào (mỗi lượt cần bot làm 1 việc ít nhất 1 phút)"));
            } else {
                double mx = 1e-9;
                for (int i = 0; i < recent.length(); i++) {
                    mx = Math.max(mx, Math.abs(recent.optJSONArray(i).optDouble(3)));
                }
                LinearLayout bars = row();
                bars.setGravity(Gravity.BOTTOM);
                for (int i = 0; i < recent.length(); i++) {
                    double v = recent.optJSONArray(i).optDouble(3);
                    View bar = new View(a);
                    bar.setBackground(shape(v > 0 ? OK : BAD, 2));
                    LinearLayout.LayoutParams l = lp(0, Math.max(dp(3), (int) (dp(100) * Math.abs(v) / mx)), 1);
                    l.leftMargin = dp(1);
                    bars.addView(bar, l);
                }
                rc.addView(bars, new LinearLayout.LayoutParams(W, dp(100)));
                add(rc, text("Mỗi cột 1 lượt; xanh có lời, đỏ chết nhiều / không được gì.", 12.5f, SUB, false), 8);
            }
            m.addView(rc);

            sec(m, "Bậc sức mạnh");
            LinearLayout L = list(S1);
            for (int i = 0; i < table.length(); i++) {
                final JSONObject r = table.optJSONObject(i);
                JSONArray n = r.optJSONArray("n");
                long tot = 0;
                for (int k = 0; n != null && k < n.length(); k++) {
                    tot += n.optLong(k);
                }
                L.addView(li(lead("cpu"), r.optString("tier"), fmt(tot) + " lượt · chọn: " + actions.optString(r.optInt("best"), "—"), chev(), () -> tier(r)));
            }
            if (table.length() == 0) {
                L.addView(empty("Chưa có bậc nào"));
            }
            m.addView(L);
            add(m, text("Mỗi lần bot đổi việc, AI chấm điểm việc vừa làm: sức mạnh tăng, vàng và ngọc kiếm được mỗi phút, mỗi lần chết bị trừ điểm. Bot chọn việc bằng UCB; bậc mới mượn kinh nghiệm bậc kề bên.",
                    12.5f, SUB, false), 12);
        }

        void tier(JSONObject r) {
            JSONArray actions = d.optJSONArray("actions"), q = r.optJSONArray("q"), n = r.optJSONArray("n");
            LinearLayout b = col();
            b.addView(text("Điểm trung bình (số lượt). Đánh dấu: việc AI đang chọn cho bậc này.", 13, SUB, false));
            double m = 1e-9;
            for (int i = 0; i < actions.length(); i++) {
                if (n.optLong(i) > 0) {
                    m = Math.max(m, Math.abs(q.optDouble(i)));
                }
            }
            LinearLayout c = card();
            for (int i = 0; i < actions.length(); i++) {
                LinearLayout h = row();
                h.addView(line(actions.optString(i), 14, ON, i == r.optInt("best")), lp(0, H, 1));
                if (i == r.optInt("best")) {
                    h.addView(tag("đang chọn", 3));
                }
                add(c, h, i == 0 ? 0 : 12);
                if (n.optLong(i) > 0) {
                    add(c, text(String.format(VI, "%.2f · %d lượt", q.optDouble(i), n.optLong(i)), 12.5f, SUB, false), 2);
                    add(c, meter((float) (100 * Math.abs(q.optDouble(i)) / m), q.optDouble(i) >= 0 ? OK : BAD), 4);
                } else {
                    add(c, text("chưa thử", 12.5f, SUB, false), 2);
                }
            }
            add(b, c, 10);
            add(b, text("Map luyện tập tốt nhất", 12.5f, SUB, true), 14);
            LinearLayout mp = list(S2);
            JSONArray maps = d.optJSONArray("maps");
            for (int i = 0; maps != null && i < maps.length(); i++) {
                JSONObject x = maps.optJSONObject(i);
                if (x.optString("tier").equals(r.optString("tier"))) {
                    mp.addView(li(lead("map"), x.optString("map"), "điểm " + x.optString("score") + " · " + x.optString("n") + " lượt", null, null));
                }
            }
            if (mp.getChildCount() == 0) {
                mp.addView(empty("Chưa có map nào cho bậc này"));
            }
            add(b, mp, 6);
            sheet(r.optString("tier"), b, true);
        }
    }
}
