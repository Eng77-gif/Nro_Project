package nro.models.Bot;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import nro.models.item.Item;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.Service;
import nro.models.services_func.Trade;
import nro.models.utils.Util;

/**
 * Tài khoản bot bán hàng qua chat (chat khu, tin riêng, thế giới): nhớ từng cuộc trò chuyện (bot, người chơi) gồm món, số lượng,
 * giá vừa báo; báo giá theo kho thật; "chốt" thì giữ hàng cho đúng khách 90 giây; ở cửa sổ giao dịch chỉ đặt đúng món, đúng số
 * lượng khi khách đặt đúng tổng tiền. Tên món, số lượng, tiền, địa điểm luôn lấy từ dữ liệu server (không qua model).
 */
public final class BotShop {

    private BotShop() {
    }

    static final long HOLD_MS = 90_000, QUOTE_MS = 3 * 60_000, MEMORY_MS = 5 * 60_000;

    /** Một cuộc trò chuyện bot - người chơi. */
    static final class Conv {

        int item = -1, qty, guess = -1, turn;
        long total, offer, quoteUntil, holdUntil, lastAt;
        int quoteQty;
        boolean sells; // khách bán cho bot
        int holdMap = -1, holdZone = -1;
        String boss;
        String group = "A"; // nhóm thử nghiệm của bot khi bắt đầu hội thoại (BotShopLog)
        int ch; // kênh của tin gần nhất: 0 khu, 1 riêng, 2 thế giới
        boolean moved; // đã báo khách bot phải rời chỗ hẹn
        int lot = -1; // mã tin ký gửi vừa nói tới

        boolean quoted(long now) {
            return total > 0 && now < quoteUntil;
        }

        boolean holding(long now) {
            return holdUntil > now && !sells;
        }

        void dropQuote() {
            total = 0;
            quoteUntil = 0;
            holdUntil = 0;
            offer = 0;
            quoteQty = 0;
        }
    }

    /** Một tin ký gửi của bot: gold > 0 là giá cả lô bằng thỏi vàng, gem > 0 là ngọc xanh. */
    record Lot(int id, int itemId, String name, int qty, int gold, int gem, String place, boolean sold) {

        String line() {
            return place + ". Mình đang treo lô " + qty + " " + name + ", cả lô " + (gold > 0 ? fmt(gold) + " vàng" : gem + " ngọc xanh") + ".";
        }
    }

    /** Kho, giá, vị trí của bot (tách ra để thử không cần server). */
    interface Shop {

        boolean tradeOn();

        int bag(int itemId); // số món giao dịch được trong túi

        long unitGold(int itemId); // giá bán 1 món bằng vàng

        String name(int itemId);

        int findItem(String norm); // món trong túi có tên trong câu, -1 nếu không

        boolean canPay(long gold);

        boolean bagFull();

        int[] pos(); // {mapId, zoneId}

        String mapName();

        default List<Lot> lots() { // tin ký gửi bot đang treo
            return List.of();
        }

        default Lot lot(int id) { // tra lại 1 tin; null nếu đã gỡ / đã nhận tiền
            return null;
        }

        String bossAt(String boss); // "Map khu N" nếu boss còn sống, null nếu không

        String bossIn(String norm); // tên boss đang sống được nhắc trong câu

        String quest(String code); // bước nhiệm vụ của người hỏi nếu đúng là bước đó, null nếu không
    }

    private static final Map<Long, Map<Long, Conv>> CONV = new HashMap<>();

    // ------------------------------------------------------------------ hiểu câu
    private static final Pattern STAR = Pattern.compile("(?:\\b|nr)([1-7])\\s*(s|sao)\\b");
    private static final Pattern BALL = Pattern.compile("ngoc|\\bnr\\b|\\bvien\\b|\\b\\d{1,3}v\\b");
    private static final Pattern QTY1 = Pattern.compile("\\b(\\d{1,3})\\s*(v|vien|cai|mon|cuc|hot|qua)\\b");
    private static final Pattern HOLD_ASK = Pattern.compile("\\bgiu (ho|giup|cho|lai)\\b|\\bde danh\\b");
    private static final Pattern NOT_FOUND = Pattern.compile("\\b(tim|kiem|thay)\\b.*\\b(k|ko|khong|hong|chua)\\b.*\\bthay\\b|\\b(k|ko|khong|hong|chua) (tim |kiem )?thay\\b");
    private static final Pattern QTY2 = Pattern.compile("\\b(lay|mua|ban|thu|cho minh|cho)\\s+(\\d{1,3})\\b(?!\\s*(s|sao|tr|trieu|cu|k|ty|ti|m)\\b)");
    private static final Pattern QTY3 = Pattern.compile("\\bca (2|hai|3|ba|4|bon)\\b");
    private static final Pattern MONEY = Pattern.compile("\\b(\\d+(?:[.,]\\d+)?)\\s*(tr|trieu|cu|m|ty|ti|k)\\b");
    private static final Pattern BARE = Pattern.compile("(?<!khu |nv |lay |mua |ban |thu )\\b(\\d{2,4})\\b(?!\\s*(s|sao|v|vien|cai|mon|tr|trieu|cu|m|ty|ti|k)\\b)(?![.,]\\d)");
    private static final Pattern BOT_Q = Pattern.compile("\\b(la|phai|co phai) bot\\b|\\bbot (a|ha|ak|k|ko|khong|hk)\\b");
    private static final Pattern CANCEL = Pattern.compile("\\b(k|ko|khong|hong|hok) (mua|lay|can) nua\\b|\\bthoi (k|ko|khong) (mua|lay)\\b|^huy\\b|\\bhuy (don|giu|giao dich)\\b|\\bthoi khoi\\b|^thoi$|\\bthoi (de|hen) (mai|sau|bua khac)\\b|\\bde (mai|hom khac|bua khac) (mua|lay)\\b");
    private static final Pattern SELLS = Pattern.compile("\\b(minh|toi|em|tao|t) (dang |muon |can )?ban\\b|\\bthu (mua )?(k|ko|khong|hong)\\b|^thu\\b|\\bthu (\\d|mot|hai|ba)\\b|\\bban (lai )?cho (ban|shop|cau|ong)\\b");
    private static final Pattern CONFIRM = Pattern.compile("\\bchot\\b|\\bok lay\\b|\\blay luon\\b|\\bdong y\\b|\\bdeal\\b|^(ok|oke|okay)\\b");
    private static final Pattern YES = Pattern.compile("^(dung|phai|u|uh|uk|um|ok|oke|okay|chuan|vang|da|yes|y|chot)\\b");
    private static final Pattern GEM = Pattern.compile("\\b(tra|bang|tinh|thanh toan)( bang)? (ngoc xanh|ngoc do|hong ngoc|ngoc|thoi vang|thoi|tv)\\b");
    private static final Pattern STOCK_Q = Pattern.compile("\\bcon\\b|\\bco\\b.*\\b(k|ko|khong|hong)\\b");
    private static final Pattern WHERE = Pattern.compile("\\b(shop|ban|cau|b|ong) (dang )?o dau\\b|^o dau\\b|\\bcon o (do|day)\\b|\\bdang o dau\\b|\\bo khu nao\\b|\\bo map nao\\b");
    private static final Pattern BOSS_WHERE = Pattern.compile("\\bo dau\\b|\\bkhu (nao|may|\\d+)\\b|\\bcon o\\b|\\bmap nao\\b");
    private static final Pattern ZONE = Pattern.compile("\\bkhu (\\d+)\\b");
    private static final Pattern QUEST = Pattern.compile("\\b(nv|nhiem vu)\\s*(\\d{1,2})[.,](\\d{1,2})\\b");
    private static final Pattern GREET = Pattern.compile("^(chao|hi|hello|alo|helo)\\b");
    private static final Pattern TRADE = Pattern.compile("\\b(mua|ban|bn|bao nhieu|gia|con|chot|lay|thu|ib|shop)\\b");

    /** Chữ thường, bỏ dấu (đ -> d), gộp khoảng trắng. */
    static String norm(String s) {
        String n = Normalizer.normalize(s == null ? "" : s.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('đ', 'd');
        n = n.replaceAll("[^a-z0-9.,?\\s]", " ").replaceAll("\\s+", " ").trim();
        Matcher m = WORDNUM.matcher(n); // "ba vien", "sau sao" -> "3 vien", "6 sao"; chỉ đổi khi có đơn vị đi sau để không đụng "bay gio", "sau do"
        StringBuilder b = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(b, String.valueOf(1 + java.util.Arrays.asList("mot", "hai", "ba", "bon", "nam", "sau", "bay").indexOf(m.group(1))));
        }
        return m.appendTail(b).toString();
    }

    private static final Pattern WORDNUM = Pattern.compile("\\b(mot|hai|ba|bon|nam|sau|bay)\\b(?=\\s+(v|vien|cai|mon|cuc|hot|s|sao)\\b)");

    static int star(String n) {
        Matcher m = STAR.matcher(n);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    static int qty(String n) {
        Matcher m = QTY1.matcher(n);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        m = QTY2.matcher(n);
        if (m.find()) {
            return Integer.parseInt(m.group(2));
        }
        if (n.matches(".*\\bcap\\b.*")) { // "cap ngoc 7s" = 2 vien
            return 2;
        }
        m = QTY3.matcher(n);
        if (m.find()) {
            String g = m.group(1);
            return g.equals("2") || g.equals("hai") ? 2 : g.equals("3") || g.equals("ba") ? 3 : 4;
        }
        return -1;
    }

    /** Số tiền có đơn vị (210tr, 1.5 tỷ, 500k), -1 nếu không có. */
    static long money(String n) {
        Matcher m = MONEY.matcher(n);
        if (!m.find()) {
            return -1;
        }
        double v = Double.parseDouble(m.group(1).replace(',', '.'));
        String u = m.group(2);
        return Math.round(v * (u.equals("k") ? 1e3 : u.equals("ty") || u.equals("ti") ? 1e9 : 1e6));
    }

    /** Số trơn không đơn vị ("220 chốt"): chưa rõ tiền tệ, phải hỏi lại. */
    static long bare(String n) {
        Matcher m = BARE.matcher(n);
        return m.find() ? Long.parseLong(m.group(1)) : -1;
    }

    static boolean ball(int item) {
        return item >= 14 && item <= 20;
    }

    /** "2 viên 7 sao", "ngọc 7 sao", "3 Đá bảo vệ". */
    static String what(Shop s, int item, int q) {
        if (ball(item)) {
            return q > 0 ? q + " viên " + (item - 13) + " sao" : "ngọc " + (item - 13) + " sao";
        }
        return q > 0 ? q + " " + s.name(item) : s.name(item);
    }

    /** 222tr, 177,6tr, 1,2 tỷ. */
    static String fmt(long gold) {
        if (gold >= 1_000_000_000L) {
            return trim(gold / 1e9) + " tỷ";
        }
        if (gold >= 1_000_000L) {
            return trim(gold / 1e6) + "tr";
        }
        return Util.numberToMoney(gold);
    }

    private static String trim(double v) {
        double r = Math.floor(v * 10 + 1e-9) / 10;
        return r == Math.floor(r) ? String.valueOf((long) r) : String.valueOf(r).replace('.', ',');
    }

    /** Giá sàn khi trả giá: bớt tối đa 3%, làm tròn lên triệu. */
    static long floor(long total) {
        return total < 10_000_000 ? total : (long) Math.ceil(total * 0.97 / 1e6) * 1_000_000L;
    }

    /** Số món bot đang giữ cho khách (không đem ký gửi phần này). */
    static synchronized int held(long botId, int item) {
        return CONV.getOrDefault(botId, Map.of()).values().stream().filter(o -> o.item == item && o.holding(System.currentTimeMillis())).mapToInt(o -> o.qty).sum();
    }

    /** Tin ký gửi có tên món trong câu: chữ đầu tên món đứng riêng, món "N sao" phải đúng số sao. Ngọc rồng đi luồng bán trực tiếp. */
    static Lot matchLot(List<Lot> lots, String n) {
        for (Lot l : lots) {
            if (l.sold() || ball(l.itemId())) {
                continue;
            }
            String nm = norm(l.name());
            String first = nm.split(" ")[0];
            Matcher sm = Pattern.compile("\\b([1-7]) sao\\b").matcher(nm);
            if (first.length() >= 2 && n.matches(".*\\b" + Pattern.quote(first) + "\\b.*") && (!sm.find() || star(n) == Integer.parseInt(sm.group(1)))) {
                return l;
            }
        }
        return null;
    }

    /** Hỏi về hàng đang treo ký gửi: chỗ, tab, cả lô, loại tiền; không giữ riêng hàng công khai; tìm không thấy thì tra lại. */
    private static String lotTalk(Conv c, String n, Shop s) {
        Lot hit = matchLot(s.lots(), n);
        if (hit == null && c.lot < 0) {
            return null;
        }
        Lot cur = hit != null ? hit : s.lot(c.lot);
        if (hit == null) {
            if (HOLD_ASK.matcher(n).find()) {
                return "Tin đang bán công khai, ai mua trước sẽ nhận trước nhé.";
            }
            boolean nf = NOT_FOUND.matcher(n).find(), le = n.matches(".*\\ble\\b.*") || qty(n) > 0;
            if (!nf && !le) {
                return null;
            }
            if (cur == null || cur.sold()) {
                c.lot = -1;
                return "Mình vừa kiểm tra lại, lô đó đã bán rồi. Bạn muốn xem lô khác không?";
            }
            if (nf) {
                return "Mình vừa kiểm tra lại, lô vẫn còn: " + cur.line();
            }
        }
        c.lot = cur.id();
        int want = qty(n);
        if (want > 0 && want != cur.qty()) {
            for (Lot o : s.lots()) {
                if (!o.sold() && o.itemId() == cur.itemId() && o.qty() == want) {
                    c.lot = o.id();
                    return o.line();
                }
            }
            return "Tin này bán cả lô " + cur.qty() + ". Để mình xem có lô " + want + " không nhé.";
        }
        return cur.line();
    }

    /** Số món còn bán được cho người này: trong túi trừ phần đang giữ cho khách khác. */
    private static int stock(long botId, long plId, int item, int bag, long now) {
        int held = 0;
        for (Map.Entry<Long, Conv> e : CONV.getOrDefault(botId, Map.of()).entrySet()) {
            Conv o = e.getValue();
            if (e.getKey() != plId && o.item == item && o.holding(now)) {
                held += o.qty;
            }
        }
        return Math.max(0, bag - held);
    }

    private static void quote(Conv c, long total, int q, long now) {
        c.total = total;
        c.quoteQty = q;
        c.quoteUntil = now + QUOTE_MS;
        c.holdUntil = 0;
        c.offer = 0;
    }

    /** Trả lời một tin của người chơi gửi bot; null nếu không phải chuyện mua bán / boss / nhiệm vụ (để chỗ gọi trả lời kiểu khác). */
    static String decide(long botId, long plId, String raw, Shop s, long now) {
        return decide(botId, plId, raw, s, now, 0, "A");
    }

    static synchronized String decide(long botId, long plId, String raw, Shop s, long now, int ch, String group) {
        Map<Long, Conv> m = CONV.computeIfAbsent(botId, k -> new HashMap<>());
        m.values().removeIf(o -> now - o.lastAt > MEMORY_MS && !o.holding(now));
        Conv c = m.get(plId);
        boolean fresh = c == null;
        if (c == null) {
            c = new Conv();
            c.group = group;
        }
        c.ch = ch;
        c.turn++; // câu mới: kết quả chưa gửi của câu cũ bị bỏ
        long q0 = c.quoteUntil, h0 = c.holdUntil;
        String out = talk(botId, plId, c, norm(raw), s, now);
        if (out != null || c.boss != null || m.containsKey(plId)) { // nhớ cả boss vừa nhắc cho câu hỏi tiếp theo
            c.lastAt = now;
            m.put(plId, c);
            if (fresh && out != null) {
                BotShopLog.add(c.group, ch, "hội thoại", 1);
            }
            if (c.quoteUntil != q0 && c.total > 0) {
                BotShopLog.add(c.group, ch, "báo giá", 1);
            }
            if (c.holdUntil > h0 && c.holdUntil > now) {
                BotShopLog.add(c.group, ch, "giữ hàng", 1);
                c.moved = false;
            }
        }
        return out;
    }

    static synchronized int turn(long botId, long plId) {
        Conv c = CONV.getOrDefault(botId, Map.of()).get(plId);
        return c == null ? 0 : c.turn;
    }

    private static String talk(long botId, long plId, Conv c, String n, Shop s, long now) {
        if (BOT_Q.matcher(n).find()) {
            return "Mình là bot hỗ trợ của server. Bạn cần gì?";
        }
        // boss: "boss đó khu nào", "còn ở khu 3 không" (nhớ boss của lượt trước, tra lại trạng thái thật)
        String bn = s.bossIn(n);
        if (bn != null) {
            c.boss = bn;
        }
        boolean bossTalk = n.contains("boss") || bn != null || (c.boss != null && c.item < 0 && !c.holding(now));
        if (bossTalk && BOSS_WHERE.matcher(n).find() && !WHERE.matcher(n).find()) {
            if (c.boss == null) {
                return null;
            }
            String at = s.bossAt(c.boss);
            Matcher z = ZONE.matcher(n);
            String zone = z.find() ? z.group(1) : null;
            if (at == null) {
                return "Mình không còn thấy " + c.boss + (zone != null ? " ở khu " + zone : "") + " nữa.";
            }
            if (zone != null && !at.endsWith("khu " + zone)) {
                return "Mình không còn thấy " + c.boss + " ở khu " + zone + ", giờ nó ở " + at + ".";
            }
            return c.boss + " đang ở " + at + ".";
        }
        Matcher q = QUEST.matcher(n);
        if (q.find()) {
            String code = q.group(2) + "." + q.group(3);
            String st = s.quest(code);
            return st != null ? "Bước " + code + " của bạn: " + st + "." : "Bạn đang ở hành tinh nào, bước mấy để mình chỉ đúng chỗ?";
        }
        if (CANCEL.matcher(n).find()) {
            if (c.holding(now) || c.quoted(now) || c.item >= 0) {
                if (c.holding(now) || c.quoted(now)) {
                    BotShopLog.cancel(c.group, c.ch, "khách huỷ");
                }
                String r = c.holding(now) ? "Mình đã hủy giữ " + what(s, c.item, c.qty) + " nhé." : "Ok bạn, khi nào cần cứ nhắn mình.";
                c.dropQuote();
                c.item = -1;
                c.qty = 0;
                c.sells = false;
                return r;
            }
            return null;
        }
        String lt = lotTalk(c, n, s);
        if (lt != null) {
            return lt;
        }
        boolean where = WHERE.matcher(n).find(), confirm = CONFIRM.matcher(n).find();
        if (where && !confirm) {
            int[] p = s.pos();
            if (c.holding(now) && (p[0] != c.holdMap || p[1] != c.holdZone)) {
                return "Mình vừa đổi sang " + s.mapName() + " khu " + p[1] + ". Bạn muốn hẹn lại không?";
            }
            return "Mình ở " + s.mapName() + " khu " + p[1] + ".";
        }
        if (GEM.matcher(n).find()) {
            return "Giao dịch trực tiếp này mình chỉ nhận vàng.";
        }
        // món: "7s" cần có chữ ngọc / nr / viên, hoặc đang nói chuyện ngọc rồng
        int st = star(n), item = -1;
        boolean ballWord = BALL.matcher(n).find();
        boolean yes = YES.matcher(n).find();
        if (st > 0 && (ballWord || ball(c.item))) {
            item = 13 + st;
        } else if (st > 0) {
            c.guess = 13 + st;
            return "Bạn hỏi ngọc rồng " + st + " sao phải không?";
        }
        if (item < 0 && c.guess > 0 && yes) {
            item = c.guess;
        }
        c.guess = -1;
        if (item < 0) {
            item = s.findItem(n);
        }
        boolean sells = SELLS.matcher(n).find() || (c.sells && item < 0);
        boolean newItem = item >= 0 && item != c.item;
        if (item < 0) {
            item = c.item;
        }
        if (item < 0) {
            if (!TRADE.matcher(n).find() && !ballWord && !confirm) {
                return null; // không phải chuyện mua bán
            }
            if (!s.tradeOn()) {
                return "Mình không buôn bán đâu.";
            }
            if (sells) {
                c.sells = true;
                return ballWord ? "Bạn bán ngọc mấy sao?" : "Bạn bán món gì?";
            }
            if (confirm) {
                return "Bạn muốn chốt món nào?";
            }
            return ballWord ? "Bạn tìm ngọc mấy sao?" : null;
        }
        if (!s.tradeOn()) {
            return "Mình không buôn bán đâu.";
        }
        if (newItem || sells != c.sells) {
            c.dropQuote();
            c.qty = 0;
        }
        c.item = item;
        c.sells = sells;
        int want = qty(n);
        if (want > 0 && want != c.qty) {
            c.dropQuote();
        }
        int qn = want > 0 ? want : c.qty;
        long unit = s.unitGold(item);
        String greet = GREET.matcher(n).find() ? "Chào bạn, " : "";
        if (sells) { // khách bán: thu 80% giá bán
            if (qn <= 0) {
                return "Bạn bán mấy " + (ball(item) ? "viên" : "cái") + " " + what(s, item, 0) + "?";
            }
            c.qty = qn;
            long pay = Math.round(unit * 0.8) * qn;
            if (s.bagFull()) {
                c.dropQuote();
                return "Túi mình đang đầy, chưa thu được.";
            }
            if (!s.canPay(pay)) {
                c.dropQuote();
                return "Mình không đủ vàng thu lúc này.";
            }
            if (confirm && c.quoted(now)) {
                return "Ok, bạn mời giao dịch rồi đặt " + what(s, item, qn) + ", mình trả " + fmt(c.total) + " vàng.";
            }
            quote(c, pay, qn, now);
            return "Mình thu " + what(s, item, qn) + " giá " + fmt(pay) + " vàng nhé? Đồng ý thì mời giao dịch, đặt đủ " + what(s, item, qn) + ".";
        }
        int stock = stock(botId, plId, item, s.bag(item), now);
        if (stock <= 0) {
            c.dropQuote();
            BotShopLog.wanted(item, plId); // nhu cầu thật: món khách hỏi lúc hết hàng, ưu tiên nhập lại
            return greet + "Mình hết " + what(s, item, 0) + " rồi.";
        }
        if (qn <= 0) {
            return STOCK_Q.matcher(n).find() ? greet + "Mình còn " + stock + (ball(item) ? " viên " + (item - 13) + " sao" : " " + s.name(item)) + ". Bạn lấy mấy " + (ball(item) ? "viên" : "cái") + "?"
                    : greet + "Có nhé, " + fmt(unit) + " vàng một " + (ball(item) ? "viên " + (item - 13) + " sao" : s.name(item)) + ".";
        }
        if (qn > stock) {
            c.qty = stock;
            quote(c, unit * stock, stock, now);
            return "Mình còn " + what(s, item, stock) + " (" + fmt(unit * stock) + " vàng). Bạn lấy " + stock + " không?";
        }
        c.qty = qn;
        long total = unit * qn;
        String both = qn == 2 ? "cả 2 viên" : "cho " + what(s, item, qn);
        long offer = money(n);
        if (offer < 0 && yes && c.offer > 0) {
            offer = c.offer; // "đúng" sau khi hỏi lại số tiền
        }
        if (offer < 0) {
            long b = bare(n);
            if (b > 0) {
                c.offer = b * 1_000_000L;
                return "Ý bạn là " + fmt(c.offer) + " vàng " + (qn == 2 ? "cả hai viên" : "cho " + what(s, item, qn)) + "?";
            }
        }
        if (offer > 0) {
            long p = offer >= total ? total : Math.max(offer, floor(total));
            quote(c, p, qn, now);
            return p == offer || p == total ? "Mình bán " + what(s, item, qn) + " giá " + fmt(p) + " vàng. Chốt nhé?"
                    : "Mình bớt còn " + fmt(p) + " vàng " + both + " nhé?";
        }
        if (confirm) {
            if (c.total > 0 && !c.quoted(now)) {
                quote(c, total, qn, now);
                return "Giá cũ hết hạn rồi. Mình kiểm tra lại: " + what(s, item, qn) + " là " + fmt(total) + " vàng, chốt lại nhé?";
            }
            if (!c.quoted(now) || c.quoteQty != qn) {
                quote(c, total, qn, now);
            }
            c.holdUntil = now + HOLD_MS;
            int[] p = s.pos();
            c.holdMap = p[0];
            c.holdZone = p[1];
            return "Mình giữ " + what(s, item, qn) + ", " + fmt(c.total) + " vàng trong " + HOLD_MS / 1000 + " giây. " + s.mapName() + " khu " + p[1] + " nhé, bạn mời giao dịch mình.";
        }
        if (!c.quoted(now) || c.quoteQty != qn) {
            quote(c, total, qn, now);
        }
        return greet + what(s, item, qn) + " là " + fmt(c.total) + " vàng" + (c.total < total ? " (giá đã bớt)" : "") + ".";
    }

    // ------------------------------------------------------------------ cửa sổ giao dịch
    /** Kiểm tra tiền khách đặt so với đơn đang giữ: null nếu khớp. */
    static String payCheck(long total, long gold) {
        if (gold < total) {
            return "Còn thiếu " + fmt(total - gold) + " vàng. Bạn mời lại rồi đặt đúng " + fmt(total) + " nhé.";
        }
        if (gold > total) {
            return "Bạn đặt dư " + fmt(gold - total) + " vàng, mời lại rồi đặt đúng " + fmt(total) + " nhé.";
        }
        return null;
    }

    /** Đơn của đúng khách này đang giữ (bán) hoặc đang báo giá thu (khách bán), null nếu không có. */
    static synchronized Conv deal(Bot bot, Player pl) {
        long now = System.currentTimeMillis();
        Conv c = CONV.getOrDefault(bot.id, Map.of()).get(pl.id);
        return c != null && (c.holding(now) || (c.sells && c.quoted(now))) ? c : null;
    }

    static boolean holding(Bot bot) {
        long now = System.currentTimeMillis();
        synchronized (BotShop.class) {
            Map<Long, Conv> m = CONV.get(bot.id);
            return m != null && m.values().stream().anyMatch(c -> c.holding(now));
        }
    }

    /** Khách khoá giao dịch khi đang có đơn: true nếu đã xử lý (đặt đúng hàng / tiền hoặc huỷ). */
    static boolean onLock(Trade t, Player pl, Bot bot, List<Item> theirItems, int theirGold) {
        Conv c = deal(bot, pl);
        if (c == null) {
            return false;
        }
        Shop s = of(bot, pl);
        if (!c.sells) {
            if (!theirItems.isEmpty()) {
                BotShopLog.cancel(c.group, c.ch, "đặt sai món");
                decline(t, bot, "Đơn này bạn chỉ cần đặt " + fmt(c.total) + " vàng thôi.");
                return true;
            }
            String err = payCheck(c.total, theirGold);
            if (err != null) {
                BotShopLog.cancel(c.group, c.ch, theirGold < c.total ? "thiếu tiền" : "dư tiền");
                decline(t, bot, err); // đã khoá thì không chỉnh được: huỷ phiên, vẫn giữ hàng để khách mời lại
                return true;
            }
            int slot = -1;
            for (int i = 0; i < bot.inventory.itemsBag.size(); i++) {
                Item it = bot.inventory.itemsBag.get(i);
                if (BotTrade.tradeable(it) && it.template.id == c.item && it.quantity >= c.qty) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) {
                int have = s.bag(c.item);
                synchronized (BotShop.class) {
                    c.dropQuote();
                }
                BotShopLog.cancel(c.group, c.ch, "hết hàng");
                decline(t, bot, "Mình chỉ còn " + what(s, c.item, have) + ". Bạn muốn đổi đơn không?");
                return true;
            }
            t.addItemTrade(bot, (byte) slot, c.qty);
            Service.gI().chat(bot, what(s, c.item, c.qty) + ", tổng " + fmt(c.total) + " vàng. Bạn kiểm tra nhé.");
        } else {
            int got = 0;
            for (Item it : theirItems) {
                if (it.template.id != c.item || !BotTrade.tradeable(it)) {
                    BotShopLog.cancel(c.group, c.ch, "đặt sai món");
                    decline(t, bot, "Đơn là " + what(s, c.item, c.qty) + ", bạn đặt đúng món nhé.");
                    return true;
                }
                got += it.quantity;
            }
            if (got != c.qty || theirGold > 0) {
                BotShopLog.cancel(c.group, c.ch, "đặt sai số lượng");
                decline(t, bot, "Đơn là " + what(s, c.item, c.qty) + ", bạn đặt đúng số lượng nhé.");
                return true;
            }
            if (c.total > bot.inventory.gold || c.total > Trade.MAX_GOLD_TRADE_PER_TIME || InventoryService.gI().getCountEmptyBag(bot) < 1) {
                BotShopLog.cancel(c.group, c.ch, "bot hết vàng / chỗ");
                decline(t, bot, "Mình không đủ vàng / hết chỗ rồi.");
                return true;
            }
            t.addItemTrade(bot, (byte) -1, (int) c.total);
            Service.gI().chat(bot, "Trả " + fmt(c.total) + " vàng cho " + what(s, c.item, c.qty) + " nhé.");
        }
        t.lockTran(bot);
        t.acceptTrade(bot);
        return true;
    }

    /** Giao dịch thành công (Trade.startTrade): xong đơn, giải phóng hàng giữ. */
    public static void onDone(Bot bot, Player pl) {
        Conv c;
        synchronized (BotShop.class) {
            Map<Long, Conv> m = CONV.get(bot.id);
            c = m == null ? null : m.remove(pl.id);
        }
        if (c != null && c.total > 0) {
            if (c.sells) {
                BotShopLog.bought(c.group, c.ch, bot.id, c.item, c.qty, c.total);
            } else {
                BotShopLog.sold(c.group, c.ch, bot.id, c.item, c.qty, c.total);
            }
            Service.gI().chat(bot, "Cảm ơn bạn, chúc chơi vui.");
        }
    }

    private static void decline(Trade t, Bot bot, String why) {
        Service.gI().chat(bot, why);
        t.cancelTrade();
    }

    // ------------------------------------------------------------------ nối với server
    private static final java.util.concurrent.ScheduledExecutorService OUT = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "bot-shop");
        t.setDaemon(true);
        return t;
    });

    /** Bot trong khu đáp chuyện mua bán: bot được gọi tên, bot đang nói chuyện dở với người này, hoặc câu gọi "shop". */
    static Bot zoneBot(Player pl, String text, List<Bot> near, Bot called) {
        if (called != null) {
            return called;
        }
        long now = System.currentTimeMillis();
        synchronized (BotShop.class) {
            for (Bot b : near) {
                Conv c = CONV.getOrDefault(b.id, Map.of()).get(pl.id);
                if (c != null && now - c.lastAt <= MEMORY_MS) {
                    return b;
                }
            }
        }
        if (norm(text).matches(".*\\bshop\\b.*")) {
            for (Bot b : near) {
                if (BotWorld.allow(b, "trade")) {
                    return b;
                }
            }
        }
        return null;
    }

    /** Nhóm thử nghiệm: A = luật + câu mẫu; B = thêm model hiểu câu khó và viết lời đáp (chỉ khi bật AI chat, không thì mọi bot là A). */
    static String group(Bot bot) {
        return BotAI.enabled && BotAI.chat && !BotAI.paused && Math.floorMod(bot.id, 2) == 1 ? "B" : "A";
    }

    /** Chat khu (chỉ người hỏi thấy) hoặc tin riêng; false nếu câu không phải chuyện bot xử lý được. */
    static boolean onChat(Bot bot, Player pl, String text, boolean priv) {
        long t0 = System.currentTimeMillis();
        int ch = priv ? 1 : 0;
        String g = group(bot);
        String clean = bot.name == null ? text : text.replaceAll("(?i)" + Pattern.quote(bot.name), " ");
        String reply = decide(bot.id, pl.id, clean, of(bot, pl), t0, ch, g);
        if (!"B".equals(g)) {
            if (reply == null) {
                return false;
            }
            send(bot, pl, reply, priv, t0, g);
            return true;
        }
        BotAI.run(() -> { // nhóm B: model chạy nền, Java vẫn quyết định món / giá / kho
            String out = answerB(bot, pl, clean, reply, ch);
            if (out != null) {
                send(bot, pl, out, priv, t0, g);
            }
        });
        return true;
    }

    /** Nhóm B: luật không hiểu hoặc chỉ hỏi lại thì model đọc câu (Java kiểm tra lại), có câu trả lời thì model viết lại cho tự nhiên. */
    static String answerB(Bot bot, Player pl, String clean, String reply, int ch) {
        int turn = turn(bot.id, pl.id);
        String out = reply;
        if (out == null || asks(out) || wordMoney(clean)) {
            String canon = understand(clean);
            String got = canon == null ? null : decide(bot.id, pl.id, canon, of(bot, pl), System.currentTimeMillis(), ch, "B");
            if (got != null && !asks(got)) {
                BotShopLog.add("B", ch, "model hiểu câu", 1);
                return reword(got);
            }
            if (out == null && turn(bot.id, pl.id) == turn + (canon == null ? 0 : 1)) {
                out = BotWorld.reply(clean.toLowerCase(), pl.name); // model cũng không hiểu: đáp kiểu tán gẫu
            }
            return out;
        }
        return reword(out);
    }

    static void send(Bot bot, Player pl, String reply, boolean priv) {
        send(bot, pl, reply, priv, System.currentTimeMillis(), "A");
    }

    static void send(Bot bot, Player pl, String reply, boolean priv, long t0, String g) {
        int turn = turn(bot.id, pl.id);
        long wait = Math.max(0, Util.nextInt(1200, 3000) - (System.currentTimeMillis() - t0)); // model chạy lâu thì không chờ thêm
        OUT.schedule(() -> {
            if (turn(bot.id, pl.id) != turn) {
                return; // khách đã nhắn câu mới (huỷ, đổi món...): bỏ câu trả lời cũ
            }
            if (priv) {
                Service.gI().chatPrivate(bot, pl, reply);
            } else if (bot.zone != null && bot.zone == pl.zone) {
                Service.gI().chatJustForMe(pl, bot, reply);
            } else {
                return;
            }
            BotShopLog.rt(g, priv ? 1 : 0, System.currentTimeMillis() - t0);
        }, wait, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /** Câu luật chỉ hỏi lại (chưa hiểu món / tiền). */
    /** Giá viết bằng chữ ("hai trăm mười củ") luật không đọc được -> để model hiểu. */
    static boolean wordMoney(String text) {
        String n = norm(text);
        return money(n) <= 0 && n.matches(".*\\b(tram|muoi|chuc)\\b.*");
    }

    static boolean asks(String r) {
        return r.contains("mấy sao?") || r.contains("món nào?") || r.contains("món gì?") || r.contains("phải không?") || r.startsWith("Ý bạn là");
    }

    /** Nhóm B: model đọc câu khó, trả JSON ý định; Java dựng lại câu chuẩn để decide kiểm tra kho / giá. null nếu không hiểu. */
    static String understand(String text) {
        try {
            String sys = "Bạn phân tích tin nhắn mua bán trong game Ngọc Rồng Online. Chỉ trả JSON: {\"intent\": BUY|PRICE|COUNTER_OFFER|CONFIRM|CANCEL|SELL|LOCATION|OTHER,"
                    + " \"star\": số sao ngọc rồng 1-7 hoặc null, \"quantity\": số lượng hoặc null, \"offeredTotal\": tổng tiền khách đề nghị (vàng, số nguyên) hoặc null,"
                    + " \"currency\": GOLD|GEM|BAR hoặc null}. Không đoán khi câu không nói rõ.";
            String raw = BotAI.ask(sys, "Tin nhắn: \"" + BotAI.clip(text, 150) + "\"", SHOP_SCHEMA, 20_000);
            return canon(raw);
        } catch (Exception e) {
            return null;
        }
    }

    private static final String SHOP_SCHEMA = "{\"type\":\"object\",\"properties\":{"
            + "\"intent\":{\"type\":\"string\",\"enum\":[\"BUY\",\"PRICE\",\"COUNTER_OFFER\",\"CONFIRM\",\"CANCEL\",\"SELL\",\"LOCATION\",\"OTHER\"]},"
            + "\"star\":{\"type\":[\"integer\",\"null\"]},\"quantity\":{\"type\":[\"integer\",\"null\"]},"
            + "\"offeredTotal\":{\"type\":[\"integer\",\"null\"]},\"currency\":{\"type\":[\"string\",\"null\"]}},\"required\":[\"intent\"]}";

    /** JSON ý định -> câu chuẩn mà luật Java đọc được. */
    static String canon(String json) {
        if (json == null) {
            return null;
        }
        com.google.gson.JsonObject o;
        try {
            o = new com.google.gson.JsonParser().parse(json.substring(Math.max(0, json.indexOf('{')), json.lastIndexOf('}') + 1)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
        String intent = str(o, "intent"), cur = str(o, "currency");
        int star = num(o, "star"), q = num(o, "quantity");
        long offer = o.has("offeredTotal") && o.get("offeredTotal").isJsonPrimitive() ? o.get("offeredTotal").getAsLong() : -1;
        if (intent == null || intent.equals("OTHER")) {
            return null;
        }
        if (cur != null && !cur.equals("GOLD")) {
            return "trả bằng " + (cur.equals("BAR") ? "thỏi vàng" : "ngọc xanh");
        }
        switch (intent) {
            case "CANCEL":
                return "thôi không mua nữa";
            case "CONFIRM":
                return "chốt";
            case "LOCATION":
                return "shop ở đâu";
            default:
        }
        StringBuilder b = new StringBuilder(intent.equals("SELL") ? "mình bán " : "mua ");
        if (q > 0 && q < 1000) {
            b.append(q).append(" viên ");
        }
        b.append("ngọc ");
        if (star >= 1 && star <= 7) {
            b.append(star).append(" sao ");
        }
        if (offer > 0) {
            b.append(offer / 1_000_000).append("tr ");
        }
        return b.toString().trim();
    }

    private static String str(com.google.gson.JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString().toUpperCase().trim() : null;
    }

    private static int num(com.google.gson.JsonObject o, String k) {
        try {
            return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private static final Pattern NUMS = Pattern.compile("\\d+(?:[.,]\\d+)?");

    /** Nhóm B: model viết lại cho tự nhiên; câu mới phải giữ đủ mọi con số và tên địa điểm, không thì dùng câu mẫu. */
    static String reword(String reply) {
        if (nums(reply).isEmpty()) { // câu hỏi lại không có số liệu: giữ nguyên, model nhỏ hay viết thành câu vô nghĩa
            return reply;
        }
        try {
            String sys = "Viết lại câu của người bán trong game cho tự nhiên kiểu game thủ Việt. Giữ nguyên mọi con số, đơn vị (tr, vàng, viên, sao, giây), tên món,"
                    + " tên map, số khu. Không thêm thông tin, không emoji. 1 câu dưới 110 ký tự. Chỉ trả câu viết lại.";
            String out = BotAI.clean(BotAI.ask(sys, reply, false, 15_000));
            return keepsFacts(reply, out) ? out : reply;
        } catch (Exception e) {
            return reply;
        }
    }

    static java.util.List<String> nums(String t) {
        java.util.List<String> r = new java.util.ArrayList<>();
        Matcher m = NUMS.matcher(t);
        while (m.find()) {
            r.add(m.group());
        }
        java.util.Collections.sort(r);
        return r;
    }

    /** Câu viết lại giữ đủ số liệu của câu gốc (số, "khu N", "N sao"). */
    static boolean keepsFacts(String orig, String out) {
        if (out == null || out.length() > 140) {
            return false;
        }
        if (!nums(orig).equals(nums(out))) { // đủ số và không thêm số lạ (vd "222.3 triệu", "222.000")
            return false;
        }
        for (String w : new String[]{"tr", "vàng", "sao", "khu", "giây", "tỷ"}) {
            if (orig.contains(w) && !out.contains(w)) {
                return false;
            }
        }
        return true;
    }

    /** Mỗi 10 giây (BotWorld.socialTick): giữ hàng hết hạn thì ghi huỷ; bot bị điều đi khỏi chỗ hẹn thì nhắn khách. */
    static void tick() {
        long now = System.currentTimeMillis();
        List<Object[]> tell = new ArrayList<>();
        synchronized (BotShop.class) {
            for (Map.Entry<Long, Map<Long, Conv>> e : CONV.entrySet()) {
                Bot b = BotWorld.gI().find(e.getKey());
                for (Map.Entry<Long, Conv> f : e.getValue().entrySet()) {
                    Conv c = f.getValue();
                    if (c.holdUntil > 0 && c.holdUntil <= now && !c.sells && c.total > 0) {
                        BotShopLog.cancel(c.group, c.ch, "hết hạn giữ");
                        c.holdUntil = 0;
                    } else if (c.holding(now) && !c.moved && b != null && (b.zone == null || b.zone.map.mapId != c.holdMap || b.zone.zoneId != c.holdZone)) {
                        c.moved = true;
                        tell.add(new Object[]{b, f.getKey(), b.zone == null ? "Mình phải rời mạng một lát, đơn vẫn giữ tới hết hạn nhé."
                            : "Mình phải đổi sang " + b.zone.map.mapName + " khu " + b.zone.zoneId + ". Bạn muốn hẹn lại ở đây không?"});
                    }
                }
            }
        }
        for (Object[] t : tell) {
            Player pl = nro.models.server.Client.gI().getPlayer((long) t[1]);
            if (pl != null) {
                Service.gI().chatPrivate((Bot) t[0], pl, (String) t[2]);
            }
        }
    }

    /** Tin riêng gửi tài khoản bot: chuyện mua bán / boss / nhiệm vụ thì đáp theo dữ liệu thật, còn lại đáp kiểu tán gẫu. */
    public static void onPrivate(Player pl, Bot bot, String text) {
        if (pl == null || bot == null || text == null || pl.isBot) {
            return;
        }
        if (!onChat(bot, pl, text, true)) {
            send(bot, pl, BotWorld.reply(text.toLowerCase(), pl.name), true);
        }
    }

    /** Kênh thế giới: khách hỏi mua món -> chọn đúng 1 bot đang có hàng, cho phép buôn bán; trả về bot đó (null nếu không có). */
    static Bot worldSeller(Player p, String text) {
        String n = norm(text);
        if (SELLS.matcher(n).find() || CANCEL.matcher(n).find() || !n.matches(".*\\b(ai ban|ai co|can mua|mua|tim|ib|ban .*(k|ko|khong))\\b.*")) {
            return null;
        }
        int st = star(n);
        if (st <= 0 || !BALL.matcher(n).find()) {
            return null;
        }
        int item = 13 + st;
        Bot best = null;
        int most = 0;
        long now = System.currentTimeMillis();
        for (Bot b : BotWorld.gI().bots()) {
            if (!b.accountBot || b.zone == null || b.isDie() || !BotWorld.allow(b, "trade") || b.nPoint.power <= 1_500_000) { // chưa đủ sức mạnh thì chưa chat thế giới
                continue;
            }
            int have;
            synchronized (BotShop.class) {
                have = stock(b.id, p.id, item, of(b, p).bag(item), now);
            }
            if (have > most) {
                most = have;
                best = b;
            }
        }
        if (best != null) {
            synchronized (BotShop.class) { // nối sang tin riêng: đúng 2 nhân vật này, nhớ món khách hỏi
                Conv c = new Conv();
                c.item = item;
                c.lastAt = now;
                c.group = group(best);
                c.ch = 2;
                BotShopLog.add(c.group, 2, "hội thoại", 1);
                CONV.computeIfAbsent(best.id, k -> new HashMap<>()).put(p.id, c);
            }
        }
        return best;
    }

    /** Lời đáp thế giới của bot bán: không giữ hàng công khai, mời nhắn riêng. */
    static String worldLine(Bot b, Player p, String text) {
        return p.name + " mình còn ngọc " + star(norm(text)) + " sao, nhắn riêng mình số lượng nhé";
    }

    static Shop of(Bot b, Player asker) {
        return new Shop() {
            @Override
            public boolean tradeOn() {
                return BotWorld.allow(b, "trade");
            }

            @Override
            public int bag(int itemId) {
                int n = 0;
                for (Item it : new ArrayList<>(b.inventory.itemsBag)) {
                    if (BotTrade.tradeable(it) && it.template.id == itemId) {
                        n += it.quantity;
                    }
                }
                return n;
            }

            private Item sample(int itemId) {
                for (Item it : new ArrayList<>(b.inventory.itemsBag)) {
                    if (it != null && it.isNotNullItem() && it.template.id == itemId) {
                        return it;
                    }
                }
                return nro.models.services.ItemService.gI().createNewItem((short) itemId);
            }

            @Override
            public long unitGold(int itemId) {
                return Math.round(BotTrade.gI().unitPrice(sample(itemId)) * BotTrade.GOLD_PER_TV);
            }

            @Override
            public String name(int itemId) {
                return sample(itemId).template.name;
            }

            @Override
            public List<Lot> lots() {
                List<Lot> r = new ArrayList<>();
                for (nro.models.shop_ky_gui.ConsignItem c : new ArrayList<>(nro.models.shop_ky_gui.ConsignShopManager.gI().listItem)) {
                    if (c != null && c.player_sell == b.id) {
                        r.add(toLot(c));
                    }
                }
                return r;
            }

            @Override
            public Lot lot(int id) {
                for (nro.models.shop_ky_gui.ConsignItem c : new ArrayList<>(nro.models.shop_ky_gui.ConsignShopManager.gI().listItem)) {
                    if (c != null && c.id == id && c.player_sell == b.id) {
                        return toLot(c);
                    }
                }
                return null;
            }

            private Lot toLot(nro.models.shop_ky_gui.ConsignItem c) {
                nro.models.player_system.Template.ItemTemplate t = nro.models.services.ItemService.gI().getTemplate(c.itemId);
                return new Lot(c.id, c.itemId, t == null ? "món " + c.itemId : t.name, c.quantity, c.goldSell, c.gemSell, nro.models.shop_ky_gui.ConsignShopService.place(c), c.isBuy);
            }

            @Override
            public int findItem(String n) {
                int best = -1, len = 3;
                for (Item it : new ArrayList<>(b.inventory.itemsBag)) {
                    if (BotTrade.tradeable(it) && !ball(it.template.id)) {
                        String nm = norm(it.template.name);
                        if (nm.length() > len && n.contains(nm)) {
                            best = it.template.id;
                            len = nm.length();
                        }
                    }
                }
                return best;
            }

            @Override
            public boolean canPay(long gold) {
                return gold <= b.inventory.gold && gold <= Trade.MAX_GOLD_TRADE_PER_TIME;
            }

            @Override
            public boolean bagFull() {
                return InventoryService.gI().getCountEmptyBag(b) < 1;
            }

            @Override
            public int[] pos() {
                return b.zone == null ? new int[]{-1, -1} : new int[]{b.zone.map.mapId, b.zone.zoneId};
            }

            @Override
            public String mapName() {
                return b.zone == null ? "?" : b.zone.map.mapName;
            }

            private List<nro.models.boss.Boss> bosses() {
                List<nro.models.boss.Boss> all = new ArrayList<>(nro.models.boss.Boss_Manager.BossManager.gI().getBosses());
                all.addAll(nro.models.boss.Boss_Manager.BrolyManager.gI().getBosses());
                return all;
            }

            @Override
            public String bossAt(String boss) {
                for (nro.models.boss.Boss x : bosses()) {
                    if (x != null && !x.isDie() && x.zone != null && boss.equalsIgnoreCase(x.name)) {
                        return x.zone.map.mapName + " khu " + x.zone.zoneId;
                    }
                }
                return null;
            }

            @Override
            public String bossIn(String n) {
                String best = null;
                for (nro.models.boss.Boss x : bosses()) {
                    if (x != null && x.name != null && !x.isDie() && x.zone != null) {
                        String nm = norm(x.name);
                        if (nm.length() >= 3 && n.contains(nm) && (best == null || nm.length() > best.length())) {
                            best = x.name;
                        }
                    }
                }
                return best;
            }

            @Override
            public String quest(String code) {
                nro.models.task.TaskMain tm = asker == null || asker.playerTask == null ? null : asker.playerTask.taskMain;
                if (tm == null || !code.equals(tm.id + "." + tm.index) || tm.index >= tm.subTasks.size()) {
                    return null;
                }
                return tm.subTasks.get(tm.index).name;
            }
        };
    }
}
