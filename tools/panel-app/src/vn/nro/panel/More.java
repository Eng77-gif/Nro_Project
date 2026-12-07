package vn.nro.panel;

import android.app.Dialog;
import android.graphics.Typeface;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.nro.panel.Ui.*;

/** Thêm: thông báo & quà, giftcode, nhật ký, bảo trì, đổi máy chủ, đăng xuất. */
final class More extends Screen {
    More() {
        super("more", "Thêm", false);
    }

    @Override
    void build(LinearLayout m) {
        sec(m, "Người chơi & bot");
        LinearLayout pl = list(S1);
        pl.addView(li(lead("key"), "Tài khoản", "Mật khẩu, số dư, khoá, admin, xoá", chev(), () -> a.open(new People.Accounts())));
        pl.addView(li(lead("bot"), "Trung tâm bot", "Danh sách, giao việc, quyền, tạo bot", chev(), () -> a.open(new Bots())));
        pl.addView(li(lead("cpu"), "AI huấn luyện bot", "Điểm từng việc, tham số học", chev(), () -> a.open(new Bots.Ai())));
        pl.addView(li(lead("trophy"), "Bảng xếp hạng", "Sức mạnh, nạp, sự kiện", chev(), () -> a.open(new People.Tops())));
        pl.addView(li(lead("flag"), "Bang hội", "Thành viên, chức vụ, cài đặt bang", chev(), () -> a.open(new People.Clans())));
        pl.addView(li(lead("paw"), "Đệ tử", "Chỉ số gốc, kỹ năng", chev(), () -> a.open(new People.Pets())));
        pl.addView(li(lead("search"), "Ai đang có vật phẩm?", "Tìm trên người, hành trang, rương, đệ", chev(), () -> a.open(new People.Owners(""))));
        m.addView(pl);
        sec(m, "Nội dung game");
        LinearLayout ct = list(S1);
        ct.addView(li(lead("box"), "Vật phẩm", "Thông tin, chỉ số mặc định, mã chỉ số", chev(), () -> a.open(new Content.Items())));
        ct.addView(li(lead("gift"), "Hộp quà", "Quà, tỉ lệ, hạn dùng, bảo hiểm, mở thử", chev(), () -> a.open(new Content.Boxes())));
        ct.addView(li(lead("store"), "Cửa hàng", "Giá, loại tiền, bán / ẩn từng món", chev(), () -> a.open(new Content.Shops())));
        ct.addView(li(lead("swap"), "Ký gửi", "Chợ người chơi", chev(), () -> a.open(new Content.Kygui())));
        ct.addView(li(lead("trophy"), "Danh hiệu", "Hiệu ứng trên đầu, chỉ số", chev(), () -> a.open(new Looks.Badges())));
        ct.addView(li(lead("star"), "Thẻ radar", "Aura từng cấp, chỉ số", chev(), () -> a.open(new Looks.Radar())));
        ct.addView(li(lead("moon"), "Hiệu ứng & aura", "Xem trên nhân vật, đang dùng cho gì", chev(), () -> a.open(new Looks.Fx())));
        ct.addView(li(lead("flag"), "Đeo lưng & thú cưỡi", "Cờ, thú cưỡi, hiệu ứng đeo lưng", chev(), () -> a.open(new Looks.Wear())));
        ct.addView(li(lead("tool"), "Đập đồ", "Tỉ lệ pha lê, nâng cấp, Porata, chạy thử", chev(), () -> a.open(new Content.Combine())));
        m.addView(ct);
        sec(m, "Thế giới");
        LinearLayout wd = list(S1);
        wd.addView(li(lead("map"), "Bản đồ & NPC", "Hình bản đồ thật, đặt / xoá NPC, quái, cổng", chev(), () -> a.open(new World.Maps())));
        wd.addView(li(lead("paw"), "Quái & rơi đồ", "Hình động, bản đồ xuất hiện, tỉ lệ rơi", chev(), () -> a.open(new World.Mobs())));
        wd.addView(li(lead("star"), "Sân khấu boss", "Xem từng boss diễn chiêu lên mộc nhân", chev(), () -> a.open(new BossShow())));
        wd.addView(li(lead("boss"), "Sửa boss", "Chỉ số, trang phục, kỹ năng, thoại, rơi đồ", chev(), () -> a.open(new World.Bosses())));
        wd.addView(li(lead("trophy"), "Thưởng boss", "Nguyên liệu theo bậc boss, hạ thử", chev(), () -> a.open(new World.BossRw())));
        wd.addView(li(lead("star"), "Ngọc Rồng Sao Đen", "Giải đặc biệt, kết quả các trận", chev(), () -> a.open(new World.Nrsd())));
        wd.addView(li(lead("trophy"), "Đua top sự kiện", "Quà theo khung hạng, top 100, chốt top", chev(), () -> a.open(new World.Tops())));
        wd.addView(li(lead("store"), "Cửa hàng sự kiện", "Món đổi, giá, hạn dùng", chev(), () -> a.open(new World.EvShops())));
        wd.addView(li(lead("money"), "Mùa VIP Tori Bot", "Thời gian mùa, giá, quà từng gói", chev(), () -> a.open(new World.Vip())));
        wd.addView(li(lead("flag"), "Nhiệm vụ KOL", "Yêu cầu, quà thường / VIP, tiến độ", chev(), () -> a.open(new World.Kol())));
        m.addView(wd);
        sec(m, "Hệ thống & dữ liệu");
        LinearLayout sy = list(S1);
        sy.addView(li(lead("shield"), "Nhật ký thao tác panel", "300 thao tác gần nhất", chev(), () -> a.open(new Sys.Audit())));
        sy.addView(li(lead("tool"), "Cấu hình", "Config.properties", chev(), () -> a.open(new Sys.Config())));
        sy.addView(li(lead("check"), "Kiểm tra dữ liệu", "Vật phẩm, shop, quà, icon thiếu", chev(), () -> a.open(new Sys.Health())));
        sy.addView(li(lead("term"), "Lệnh admin trong game", null, chev(), () -> a.open(new Sys.Admin())));
        sy.addView(li(lead("save"), "Dữ liệu GitHub", "Sao lưu database mã hoá", chev(), () -> a.open(new Sys.Backup())));
        sy.addView(li(lead("box"), "Database", "Xem, sửa, thêm, xoá dòng, xuất file", chev(), () -> a.open(new Sys.Db())));
        sy.addView(li(lead("code"), "Truy vấn SQL", "Chỉ đọc", chev(), () -> a.open(new Sys.Sql())));
        m.addView(sy);
        sec(m, "Web & nạp tiền");
        LinearLayout wb = list(S1);
        wb.addView(li(lead("chat"), "Diễn đàn & hỗ trợ", "Bài gửi trên web, trả lời, trạng thái", chev(), () -> a.open(new Sys.Posts())));
        wb.addView(li(lead("money"), "Nạp qua web", "Duyệt yêu cầu, khuyến mãi X3, payOS", chev(), () -> a.open(new Sys.Topups())));
        wb.addView(li(lead("money"), "Lịch sử nạp thẻ", null, chev(), () -> a.open(new Sys.Napthe())));
        m.addView(wb);
        sec(m, "Vận hành");
        LinearLayout l = list(S1);
        l.addView(li(lead("bell"), "Thông báo & quà", "Thông báo, tặng quà người online, tỉ lệ EXP", chev(), () -> a.open(new Notify())));
        l.addView(li(lead("code"), "Giftcode", "Tạo, sửa, xoá mã quà", chev(), () -> a.open(new Giftcodes())));
        l.addView(li(lead("term"), "Nhật ký console", "Log máy chủ trực tiếp", chev(), () -> a.open(new Logs())));
        l.addView(li(lead("chat"), "Nhật ký chat", "Chat thế giới và thông báo", chev(), () -> a.open(new Chat())));
        l.addView(li(lead("tool"), "Bảo trì & lưu", "Lưu dữ liệu, bảo trì máy chủ", chev(), () -> a.open(new Maint())));
        m.addView(l);
        sec(m, "Ứng dụng");
        LinearLayout u = list(S1);
        u.addView(li(lead("down"), "Cập nhật ứng dụng", "Phiên bản " + MainActivity.version(a) + " · lấy bản mới từ máy chủ", chev(), () -> Update.check(a, true)));
        u.addView(li(lead("swap"), "Đổi máy chủ", MainActivity.host(), chev(), () -> a.showSetup(null)));
        u.addView(li(lead("logout", BADC, BAD), "Đăng xuất", null, null, () -> confirm("Đăng xuất?", "Bạn sẽ cần đăng nhập lại.", "Đăng xuất", true, a::logout)));
        m.addView(u);
    }

    static void save(Screen s) {
        Api.call("player/save", Api.o(), r -> toast("Đã lưu " + ((JSONObject) r).optInt("saved") + " người chơi"), null);
    }

    // ---------------------------------------------------------------- thông báo & quà

    static final class Notify extends Screen {
        String type = "ticker";
        JSONObject gift;

        Notify() {
            super("more", "Thông báo & quà", true);
        }

        @Override
        void build(final LinearLayout m) {
            sec(m, "Gửi thông báo");
            LinearLayout c = card();
            chips(c, new String[][]{{"ticker", "Chữ chạy"}, {"popup", "Hộp thoại"}, {"world", "Chat thế giới"}}, type, k -> type = k);
            final EditText t = field(c, "0 / 250 ký tự", null, "Nội dung gửi cho mọi người chơi", TXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            t.setMinLines(3);
            t.setGravity(android.view.Gravity.TOP);
            t.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(250)});
            final TextView cnt = (TextView) c.getChildAt(c.getChildCount() - 2);
            onText(t, () -> cnt.setText(t.length() + " / 250 ký tự"));
            add(c, btn("Gửi thông báo", "bell", FILL, () -> {
                if (t.getText().toString().trim().isEmpty()) {
                    toast("Chưa nhập nội dung");
                    return;
                }
                act("notify", Api.o("type", type, "text", t.getText().toString()), "Đã gửi", r -> t.setText(""));
            }), 14);
            m.addView(c);

            sec(m, "Tặng quà người đang online");
            LinearLayout g = card();
            final LinearLayout holder = col();
            g.addView(holder);
            final Runnable[] draw = new Runnable[1];
            draw[0] = () -> {
                holder.removeAllViews();
                holder.addView(Players.pickRow(gift, "Chọn vật phẩm (không bắt buộc)", () -> itemPicker(x -> {
                    gift = x;
                    draw[0].run();
                })));
                if (gift != null) {
                    holder.addView(btn("Bỏ vật phẩm, chỉ tặng tiền", "x", OUT, () -> {
                        gift = null;
                        draw[0].run();
                    }));
                }
            };
            draw[0].run();
            LinearLayout[] r1 = two(g), r2 = two(g);
            final EditText qty = field(r1[0], "Số lượng", "1", null, NUM), gold = field(r1[1], "Vàng", null, "0", NUM);
            final EditText gem = field(r2[0], "Ngọc", null, "0", NUM), ruby = field(r2[1], "Hồng ngọc", null, "0", NUM);
            add(g, btn("Tặng cho mọi người", "gift", FILL, () -> confirm("Tặng quà cho mọi người?", "Gửi vào hành trang của tất cả người chơi đang online.", "Tặng", false,
                    () -> Api.call("giveall", Api.o("itemId", gift != null ? gift.optInt("id") : -1, "qty", Math.max(1, num(qty, 1)), "gold", num(gold, 0), "gem", num(gem, 0), "ruby", num(ruby, 0)),
                            r -> toast("Đã tặng " + ((JSONObject) r).optInt("given") + " người, " + ((JSONObject) r).optInt("bagFull") + " người đầy hành trang"), null))), 14);
            m.addView(g);

            sec(m, "Tỉ lệ EXP máy chủ");
            final LinearLayout e = card();
            m.addView(e);
            Api.call("exprate", Api.o(), guard(r -> {
                final TextView v = text("x" + ((JSONObject) r).opt("rate"), 34, ON, true);
                e.addView(v);
                String cur = String.valueOf(((JSONObject) r).opt("rate"));
                String[][] opts = {{"1", "x1"}, {"2", "x2"}, {"3", "x3"}, {"5", "x5"}, {"10", "x10"}};
                chips(e, opts, cur, k -> act("exprate", Api.o("rate", Integer.parseInt(k)), "Đã đổi EXP x" + k, x -> v.setText("x" + k)));
                add(e, text("Áp dụng ngay; khởi động lại máy chủ sẽ về giá trị trong cấu hình.", 12.5f, SUB, false), 8);
            }), null);
        }
    }

    // ---------------------------------------------------------------- giftcode

    static final Pattern GSON_DATE = Pattern.compile("([A-Z][a-z]{2}) (\\d{1,2}), (\\d{4}),? (\\d{1,2}):(\\d{2}):\\d{2}\\D*([AP]M)");
    static final String MONTHS = "JanFebMarAprMayJunJulAugSepOctNovDec";

    /** Ngày máy chủ trả (kiểu "Jan 1, 2030, 6:12:00 AM") -> "2030-01-01T06:12"; không đọc được thì trả nguyên. */
    static String gcDate(String s) {
        Matcher m = GSON_DATE.matcher(s);
        if (!m.find()) {
            return s;
        }
        int h = Integer.parseInt(m.group(4)) % 12 + (m.group(6).equals("PM") ? 12 : 0);
        return String.format(VI, "%s-%02d-%02d %02d:%s", m.group(3), MONTHS.indexOf(m.group(1)) / 3 + 1, Integer.parseInt(m.group(2)), h, m.group(5));
    }

    static String nowPlus(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, days);
        return String.format(VI, "%04d-%02d-%02d %02d:%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    static boolean unlimited(double n) {
        return n == -1 || n >= 999e6;
    }

    static final class Giftcodes extends Screen {
        static String q = "";

        Giftcodes() {
            super("more", "Giftcode", true);
        }

        @Override
        View fab() {
            return MainActivity.fab("plus", "Mã mới", () -> a.open(new Giftcode(null)));
        }

        @Override
        void build(LinearLayout m) {
            final LinearLayout l = list(S1);
            final EditText[] s = new EditText[1];
            final JSONArray[] all = new JSONArray[1];
            final Runnable draw = () -> {
                l.removeAllViews();
                String k = s[0].getText().toString().trim().toLowerCase(VI);
                q = k;
                String now = nowPlus(0);
                for (int i = 0; all[0] != null && i < all[0].length(); i++) {
                    final JSONObject x = all[0].optJSONObject(i);
                    if (!k.isEmpty() && !x.optString("code").toLowerCase(VI).contains(k)) {
                        continue;
                    }
                    String exp = gcDate(x.optString("expired"));
                    double left = x.optDouble("count_left");
                    View t = exp.compareTo(now) < 0 ? tag("hết hạn", 2) : left == 0 ? tag("hết lượt", 2) : unlimited(left) ? tag("không giới hạn", 1) : tag("còn " + fmt(left), 1);
                    l.addView(li(lead("code"), x.optString("code"), "hạn " + exp, t, () -> a.open(new Giftcode(x))));
                }
                if (l.getChildCount() == 0) {
                    l.addView(empty(all[0] == null ? "Đang tải..." : "Chưa có mã"));
                }
            };
            s[0] = search(m, "Tìm mã", null);
            s[0].setText(q);
            onText(s[0], draw);
            add(m, l, 12);
            draw.run();
            get("giftcodes", l, r -> {
                all[0] = (JSONArray) r;
                draw.run();
            });
        }
    }

    static final class Giftcode extends Screen {
        static final HashMap<Integer, JSONObject> NAMES = new HashMap<Integer, JSONObject>();
        static final String[][] MONEY = {{"-1", "Vàng"}, {"-2", "Ngọc"}, {"-3", "Hồng ngọc"}, {"-11", "Ngọc (ngẫu nhiên)"}, {"-12", "Hồng ngọc (ngẫu nhiên)"}};
        final JSONObject x;
        final ArrayList<JSONObject> rw = new ArrayList<JSONObject>();

        Giftcode(JSONObject x) {
            super("more", x == null ? "Mã mới" : x.optString("code"), true);
            this.x = x;
            try {
                JSONArray d = new JSONArray(x == null ? "[]" : x.optString("detail", "[]"));
                for (int i = 0; i < d.length(); i++) {
                    JSONObject r = d.getJSONObject(i);
                    if (!r.has("quantity")) {
                        r.put("quantity", r.optInt("qty", 1));
                    }
                    rw.add(r);
                }
            } catch (Exception ignored) {
            }
        }

        static String moneyName(int id) {
            for (String[] m : MONEY) {
                if (m[0].equals(String.valueOf(id))) {
                    return m[1];
                }
            }
            return "#" + id;
        }

        @Override
        void build(LinearLayout m) {
            LinearLayout c = card();
            final EditText code = field(c, "Mã", x == null ? "" : x.optString("code"), null, TXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            double left = x == null ? 100 : x.optDouble("count_left");
            final EditText cnt = field(c, "Số lượt (-1 = không giới hạn)", String.valueOf(unlimited(left) ? -1 : (long) left), null, NUM);
            final TextView exp = Events.dateField(c, "Hết hạn", x == null ? nowPlus(30) : gcDate(x.optString("expired")), true);
            m.addView(c);
            sec(m, "Quà trong mã");
            final LinearLayout l = list(S1);
            m.addView(l);
            final Runnable[] draw = new Runnable[1];
            draw[0] = () -> rewards(l, draw[0]);
            draw[0].run();
            btns(m, btn("Thêm vật phẩm", "plus", TONAL, () -> itemPicker(it -> {
                NAMES.put(it.optInt("id"), it);
                rw.add(Api.o("id", it.optInt("id"), "quantity", 1, "options", new JSONArray()));
                draw[0].run();
            })), btn("Thêm tiền", "money", TONAL, () -> {
                LinearLayout b = list(S2);
                final Dialog[] dg = new Dialog[1];
                for (int i = 0; i < 3; i++) {
                    final int id = Integer.parseInt(MONEY[i][0]);
                    b.addView(li(lead("money"), MONEY[i][1], null, null, () -> {
                        dg[0].dismiss();
                        rw.add(Api.o("id", id, "quantity", 1, "options", new JSONArray()));
                        draw[0].run();
                    }));
                }
                dg[0] = Ui.sheet("Thêm tiền", b, false);
            }));
            add(m, text("Người chơi cần danh hiệu Fan cứng và đủ ô hành trang trống mới nhập được. Chỉ số của từng món giữ nguyên như đã cài trên panel web.", 12.5f, SUB, false), 12).setPadding(dp(4), 0, dp(4), 0);
            LinearLayout save = btn(x == null ? "Tạo mã" : "Lưu", null, FILL, () -> {
                String cd = code.getText().toString().trim();
                if (cd.isEmpty()) {
                    toast("Chưa nhập mã");
                    return;
                }
                JSONArray d = new JSONArray();
                for (JSONObject r : rw) {
                    d.put(r);
                }
                act("giftcode/save", Api.o("id", x == null ? 0 : x.optInt("id"), "code", cd, "count", num(cnt, 1), "expired", Events.or(exp), "detail", d.toString()), "Đã lưu giftcode", r -> a.onBackPressed());
            });
            if (x == null) {
                add(m, save, 20);
            } else {
                btns(m, btn("Xoá mã", null, DANGER, () -> confirm("Xoá giftcode?", "Xoá mã " + x.optString("code") + ".", "Xoá", true,
                        () -> act("giftcode/delete", Api.o("id", x.optInt("id")), "Đã xoá", r -> a.onBackPressed()))), save).setPadding(0, dp(6), 0, 0);
            }
        }

        void rewards(LinearLayout l, final Runnable redraw) {
            l.removeAllViews();
            for (final JSONObject r : rw) {
                final int id = r.optInt("id");
                JSONObject it = NAMES.get(id);
                JSONArray op = r.optJSONArray("options");
                final EditText q = input(null, NUM);
                q.setText(String.valueOf(r.optLong("quantity", 1)));
                q.setLayoutParams(new LinearLayout.LayoutParams(dp(92), H));
                onText(q, () -> {
                    try {
                        r.put("quantity", Math.max(1, num(q, 1)));
                    } catch (Exception ignored) {
                    }
                });
                LinearLayout right = Ui.row();
                right.addView(q);
                View rm = a.iconBtn("x", "Bỏ", () -> {
                    rw.remove(r);
                    redraw.run();
                });
                right.addView(rm);
                String name = id < 0 ? moneyName(id) : it != null ? it.optString("name") : "#" + id;
                l.addView(li(id < 0 ? lead("money") : av(it != null ? it.optInt("icon", -1) : -1, "gift", 44), name, op != null && op.length() > 0 ? op.length() + " chỉ số" : (id >= 0 ? "#" + id : ""), right, null));
                if (id >= 0 && it == null) {
                    Api.call("items/page?" + Api.q("q", String.valueOf(id), "size", "10", "page", "1"), null, guard(res -> {
                        JSONArray rows = ((JSONObject) res).optJSONArray("rows");
                        JSONObject f = Api.o("name", "#" + id + " (không có)", "icon", -1);
                        for (int i = 0; rows != null && i < rows.length(); i++) {
                            if (rows.getJSONObject(i).optInt("id") == id) {
                                f = rows.getJSONObject(i);
                            }
                        }
                        NAMES.put(id, f);
                        redraw.run();
                    }), m -> {
                    });
                }
            }
            if (rw.isEmpty()) {
                l.addView(empty("Chưa có quà"));
            }
        }
    }

    // ---------------------------------------------------------------- nhật ký

    static final class Logs extends Screen {
        String q = "";
        int next;
        final ArrayList<String> lines = new ArrayList<String>();
        TextView out;

        Logs() {
            super("more", "Nhật ký console", true);
        }

        @Override
        void actions(LinearLayout bar) {
            bar.addView(a.iconBtn("save", "Tải log về máy", () -> {
                LinearLayout b = list(S1);
                String[][] k = {{"errors", "Chỉ các dòng lỗi", "Exception / Error / lỗi kèm dòng xung quanh"}, {"file", "Log đầy đủ", "logs/console.log"}, {"buffer", "3000 dòng gần nhất", null}};
                for (final String[] x : k) {
                    b.addView(li(null, x[1], x[2], null, () -> {
                        closeAll();
                        get("logs/download?kind=" + x[0], r -> {
                            JSONObject j = (JSONObject) r;
                            if (j.optInt("lines") == 0) {
                                toast("errors".equals(x[0]) ? "Không có dòng lỗi nào" : "Log trống");
                            } else {
                                a.saveFile(j.optString("name"), "text/plain", j.optString("text"));
                            }
                        });
                    }));
                }
                sheet("Tải log về máy", b, false);
            }));
        }

        @Override
        void build(LinearLayout m) {
            chips(m, new String[][]{{"", "Tất cả"}, {"exception", "Exception"}, {"error", "Error"}, {"lỗi", "Lỗi"}, {"boss", "Boss"}, {"bảo trì", "Bảo trì"}}, q, k -> {
                q = k;
                draw();
            }).setPadding(0, 0, 0, dp(12));
            out = text("", 11.5f, 0xffd5dbe8, false);
            out.setTypeface(Typeface.MONOSPACE);
            out.setTextIsSelectable(true);
            out.setBackground(shape(0xff0d1017, 18));
            out.setPadding(dp(12), dp(12), dp(12), dp(12));
            m.addView(out);
            pull();
            every(2000, this::pull);
        }

        void pull() {
            get("logs?since=" + next, r -> {
                JSONObject j = (JSONObject) r;
                next = j.optInt("next", next);
                JSONArray L = j.optJSONArray("lines");
                for (int i = 0; L != null && i < L.length(); i++) {
                    lines.add(L.optString(i));
                }
                while (lines.size() > 3000) {
                    lines.remove(0);
                }
                if (L != null && L.length() > 0 || out.length() == 0) {
                    draw();
                }
            });
        }

        void draw() {
            int from = lines.size();
            for (int n = 0; from > 0 && n < 600; from--) {
                if (q.isEmpty() || lines.get(from - 1).toLowerCase(VI).contains(q)) {
                    n++;
                }
            }
            // tô màu: lỗi đỏ, cảnh báo vàng
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
            for (int i = from; i < lines.size(); i++) {
                String s = lines.get(i), lo = s.toLowerCase(VI);
                if (!q.isEmpty() && !lo.contains(q)) {
                    continue;
                }
                int st = sb.length();
                sb.append(s).append('\n');
                int c = lo.contains("exception") || lo.contains("error") || lo.contains("lỗi") ? 0xfff87171 : lo.contains("warn") || lo.contains("cảnh báo") ? 0xfffbbf24 : 0;
                if (c != 0) {
                    sb.setSpan(new android.text.style.ForegroundColorSpan(c), st, sb.length(), 0);
                }
            }
            out.setText(sb.length() == 0 ? "Chưa có dòng nào" : sb);
            final ScrollView sv = (ScrollView) out.getParent().getParent();
            sv.post(() -> sv.fullScroll(View.FOCUS_DOWN));
        }
    }

    static final class Chat extends Screen {
        static final String[][] TYPES = {{"", "Tất cả"}, {"world", "Chat thế giới"}, {"notify", "Thông báo"}, {"broadcast", "Gửi cả server"}};
        String type = "";
        EditText s;
        LinearLayout l;

        Chat() {
            super("more", "Nhật ký chat", true);
        }

        @Override
        void build(LinearLayout m) {
            s = search(m, "Tên hoặc nội dung", this::load);
            chips(m, TYPES, type, k -> {
                type = k;
                load();
            });
            l = list(S1);
            add(m, l, 12);
            l.addView(skeleton(3));
            load();
            every(10000, this::load);
        }

        void load() {
            get("chatlog/page?" + Api.q("q", s.getText().toString().trim(), "type", type, "size", "50", "page", "1"), l, r -> {
                l.removeAllViews();
                JSONArray rows = ((JSONObject) r).optJSONArray("rows");
                for (int i = 0; rows != null && i < rows.length(); i++) {
                    JSONObject x = rows.getJSONObject(i);
                    String ty = x.optString("type");
                    for (String[] t : TYPES) {
                        if (t[0].equals(ty)) {
                            ty = t[1];
                        }
                    }
                    LinearLayout c = col();
                    c.setPadding(dp(16), dp(10), dp(16), dp(10));
                    c.addView(text(x.optString("t") + " · " + ty, 12.5f, SUB, false));
                    String name = x.optString("name");
                    c.addView(text((name.isEmpty() ? "" : name + ": ") + x.optString("text").replaceAll("\\|\\d+\\|", ""), 14.5f, ON, false));
                    l.addView(c);
                }
                if (l.getChildCount() == 0) {
                    l.addView(empty("Chưa có dòng nào"));
                }
            });
        }
    }

    // ---------------------------------------------------------------- bảo trì

    static final class Maint extends Screen {
        int sec = 60;

        Maint() {
            super("more", "Bảo trì & lưu", true);
        }

        @Override
        void build(final LinearLayout m) {
            final LinearLayout st = card();
            st.addView(skeleton(3));
            m.addView(st);
            get("stats", st, r -> {
                JSONObject s = (JSONObject) r;
                st.removeAllViews();
                LinearLayout row = Ui.row();
                row.setPadding(0, dp(7), 0, dp(7));
                row.addView(text("Trạng thái", 14, SUB, false), lp(0, H, 1));
                row.addView(s.optBoolean("maintenance") ? tag("Đang bảo trì", 2) : tag("Hoạt động", 1));
                st.addView(row);
                kv(st, "Đang online", fmt(s.optDouble("online")));
                kv(st, "Khởi động lúc", s.optString("startedAt"));
            });
            sec(m, "Công cụ");
            LinearLayout l = list(S1);
            l.addView(li(lead("save"), "Lưu tất cả", "Lưu dữ liệu mọi người đang online", null, () -> save(this)));
            l.addView(li(lead("event"), "Nạp lại sự kiện", "Đọc lại bảng season_event", null, () -> act("season/cmd", Api.o("cmd", "reload"), null, null)));
            l.addView(li(lead("store"), "Nạp lại shop", "Áp dụng sửa cửa hàng", null, () -> act("shop/reload", Api.o(), "Đã nạp lại cửa hàng", null)));
            l.addView(li(lead("shield"), "Gỡ chặn IP", "Gỡ mọi IP bị chống DDoS chặn", null, () -> act("ddos/unban", Api.o(), null, null)));
            m.addView(l);
            sec(m, "Bảo trì máy chủ");
            LinearLayout c = card();
            c.addView(text("Lưu dữ liệu, đếm ngược báo người chơi rồi tắt máy chủ. Chạy lại file khởi động để mở máy chủ.", 14, SUB, false));
            chips(c, new String[][]{{"30", "30 giây"}, {"60", "1 phút"}, {"300", "5 phút"}, {"600", "10 phút"}}, "60", k -> sec = Integer.parseInt(k));
            add(c, btn("Bắt đầu bảo trì", "power", DANGER, () -> confirm("Bảo trì máy chủ?", "Máy chủ sẽ tắt sau " + sec + " giây.", "Bảo trì", true,
                    () -> act("maintenance", Api.o("seconds", sec), "Đã bắt đầu đếm ngược bảo trì", null))), 14);
            m.addView(c);
        }
    }
}
