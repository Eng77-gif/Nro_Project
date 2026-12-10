package nro.models.Bot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import nro.models.item.Item;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.Service;
import nro.models.services_func.Trade;
import nro.models.shop_ky_gui.ConsignItem;
import nro.models.shop_ky_gui.ConsignShopManager;
import nro.models.shop_ky_gui.ConsignShopService;
import nro.models.utils.Util;

/**
 * Tài khoản bot buôn bán như người chơi, chỉ bằng đồ / tiền thật của nhân vật: đem đồ trong hành trang lên ký gửi (trả phí 1 thỏi
 * vàng như người chơi, giá theo giá đang bán trên chợ), đồ bán được thì tự nhận tiền, săn đồ ký gửi rẻ hơn giá chợ; nhận giao
 * dịch với người chơi (người chơi đưa đồ: bot trả vàng theo giá chợ; người chơi chỉ đưa vàng: bot bán lại đồ vừa giá).
 */
public class BotTrade {

    private static final BotTrade I = new BotTrade();

    public static BotTrade gI() {
        return I;
    }

    /** 1 thỏi vàng quy ra vàng khi bot giao dịch bằng vàng. */
    static final long GOLD_PER_TV = 37_000_000L; // giá bán thỏi vàng cho cửa hàng (Đợt 96)
    private static final int THOI_VANG = 457;
    private static final int MAX_LISTING = 3;
    static final int MAP_SIEU_THI = 84;
    /** Hạn mức toàn server để chừa chỗ cho người chơi: mỗi món tối đa 3 tin của bot, tổng tối đa 30 tin của bot. */
    static final int BOT_ITEM_CAP = 3, BOT_TOTAL_CAP = 30;

    private final Random rnd = new Random();
    private final Map<Long, Long> nextSell = new HashMap<>();
    private final Map<Long, Long> nextBuy = new HashMap<>();

    // ------------------------------------------------------------------ giá
    /** Giá 1 món (quy ra thỏi vàng, 1 thỏi = GOLD_PER_TV vàng): theo trung vị giá người chơi đang bán trên ký gửi, chưa ai bán thì theo bảng giá mặc định. */
    double unitPrice(Item it) {
        double base = basePrice(it);
        double mid = median(it.template.id, false);
        mid = mid < 0 ? mid : mid / GOLD_PER_TV; // tin vàng tính bằng vàng trong ví
        return mid < 0 ? base : Math.max(base * 0.5, Math.min(mid, base * 2)); // 1 tin rẻ không kéo giá; trong khoảng 0.5x - 2x giá thường
    }

    /** Trung vị đơn giá (vàng hoặc ngọc) của tin người chơi đang bán cùng món, bỏ tin của bot; -1 nếu chưa có tin nào. */
    static double median(int itemId, boolean gem) {
        java.util.Set<Long> bots = new java.util.HashSet<>();
        for (Bot b : BotWorld.gI().bots()) {
            bots.add(b.id);
        }
        List<Double> u = new ArrayList<>();
        for (ConsignItem c : new ArrayList<>(ConsignShopManager.gI().listItem)) {
            int price = gem ? c == null ? 0 : c.gemSell : c == null ? 0 : c.goldSell;
            if (c != null && !c.isBuy && c.itemId == itemId && price > 0 && c.quantity > 0 && !bots.contains((long) c.player_sell)) {
                u.add((double) price / c.quantity);
            }
        }
        if (u.isEmpty()) {
            return -1;
        }
        java.util.Collections.sort(u);
        return u.size() % 2 == 1 ? u.get(u.size() / 2) : (u.get(u.size() / 2 - 1) + u.get(u.size() / 2)) / 2;
    }

    /** Giá lô nhỏ nhất mà sau khi chợ trừ 5% (chia nguyên) vẫn thu về đủ vốn (phí đăng trả bằng ngọc, tính riêng). */
    static int breakEven(long cost) {
        long p = Math.max(1, (long) Math.ceil(cost * 100.0 / (100 - ConsignShopService.CUT_PERCENT)) - 2);
        while (ConsignShopService.received((int) Math.min(p, 2_000_000_000L)) < cost && p < 2_000_000_000L) {
            p++;
        }
        return (int) Math.min(p, 2_000_000_000L);
    }

    static double basePrice(Item it) {
        int id = it.template.id;
        if (id >= 14 && id <= 20) {
            return new int[]{300, 150, 80, 40, 15, 6, 3}[id - 14];
        }
        if (it.itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 86 || o.optionTemplate.id == 87)) {
            return 25; // đồ ký gửi được (đồ thần, đồ hiếm)
        }
        switch (it.template.type) {
            case 14: // đá nâng cấp
                return 2;
            case 30: // sao pha lê
                return 6;
            case 15:
                return 3;
            default:
                return 1;
        }
    }

    static boolean tradeable(Item it) {
        if (it == null || !it.isNotNullItem() || it.template.id == THOI_VANG) {
            return false;
        }
        if (it.itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 30)) {
            return false; // không thể giao dịch
        }
        return ConsignShopService.gI().itemCanConsign(it);
    }

    /** Món bot được đem ký gửi: theo đúng luật chợ (kể cả món không giao dịch tay được nhưng ký gửi bằng ngọc); luật giao dịch tay vẫn là tradeable(). */
    static boolean consignable(Item it) {
        return it != null && it.isNotNullItem() && it.template.id != THOI_VANG && ConsignShopService.gI().consignable(it);
    }

    /** Đủ ngọc làm phí đăng (ngọc hồng hoặc ngọc xanh). */
    private static boolean feeOk(Player b) {
        return b.inventory.ruby >= ConsignShopService.FEE || b.inventory.gem >= ConsignShopService.FEE;
    }

    // ------------------------------------------------------------------ ký gửi
    public void tick(List<Bot> accountBots) {
        long now = System.currentTimeMillis();
        for (Bot b : accountBots) {
            if (b.zone == null || b.isDie() || BotClan.inDungeon(b) || nro.models.services_func.TransactionService.gI().check(b)) {
                continue; // đang giao dịch: không động vào hành trang (tránh nhân bản đồ)
            }
            nextSell.computeIfAbsent(b.id, k -> now + Util.nextInt(60, 600) * 1000L); // hẹn lượt đầu cả khi chưa ở chợ, để marketDue biết lúc cần ra chợ
            nextBuy.computeIfAbsent(b.id, k -> now + Util.nextInt(120, 900) * 1000L);
            if (!atMarket(b) && b.canGo(MAP_SIEU_THI)) {
                continue; // mua bán / nhận tiền như người chơi: phải đứng ở Siêu thị (BotWorld.goMarket đưa bot tới khi có việc)
            }
            try {
                claim(b);
                if (now >= nextSell.get(b.id)) {
                    nextSell.put(b.id, now + Util.nextInt(8, 20) * 60_000L);
                    sell(b);
                }
                if (now >= nextBuy.get(b.id)) {
                    nextBuy.put(b.id, now + Util.nextInt(10, 30) * 60_000L);
                    buy(b);
                }
            } catch (Exception e) {
                BotWorld.gI().logError(b, e);
            }
        }
    }

    static boolean atMarket(Bot b) {
        return b.zone != null && b.zone.map.mapId == MAP_SIEU_THI;
    }

    /** Có việc ở chợ: tin đã bán chờ nhận tiền, hoặc tới lượt đăng / mua và đủ điều kiện làm. */
    boolean marketDue(Bot b) {
        long now = System.currentTimeMillis();
        boolean canSell = feeOk(b) && b.inventory.itemsBag.stream().anyMatch(it -> consignable(it) && free(b, it) > 0);
        boolean canBuy = b.nPoint.power >= 17_000_000_000L && b.inventory.gold >= 2_000_000 && InventoryService.gI().getCountEmptyBag(b) > 2;
        return (canSell && now >= nextSell.getOrDefault(b.id, Long.MAX_VALUE)) || (canBuy && now >= nextBuy.getOrDefault(b.id, Long.MAX_VALUE))
                || ConsignShopManager.gI().listItem.stream().anyMatch(c -> c != null && c.isBuy && c.player_sell == b.id); // chỉ đi khi làm được việc: không thỏi phí đăng thì khỏi ra chợ
    }

    /** Bot đang muốn đứng ở King Furry (có tin / hàng đồ sự kiện) hay cửa hàng ký gửi thường. */
    static boolean wantsEventMarket(Bot b) {
        return ConsignShopManager.gI().listItem.stream().anyMatch(c -> c != null && c.player_sell == b.id && ConsignShopService.eventMarket(c.itemId))
                || b.inventory.itemsBag.stream().anyMatch(it -> consignable(it) && ConsignShopService.eventMarket(it.template.id));
    }

    private static java.util.Set<Long> botIds() {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        for (Bot b : BotWorld.gI().bots()) {
            ids.add(b.id);
        }
        return ids;
    }

    /** Đồ đã bán: nhận tiền (thỏi vàng hoặc ngọc, chợ trừ 10%), ghi đúng số thực nhận và chỉ ghi khi nhận thành công. */
    private void claim(Bot b) {
        for (ConsignItem c : new ArrayList<>(ConsignShopManager.gI().listItem)) {
            if (c != null && c.isBuy && c.player_sell == b.id) {
                boolean gem = c.gemSell > 0;
                long before = gem ? b.inventory.ruby : b.inventory.gold; // tin ngọc: nhận ngọc hồng
                ConsignShopService.gI().claimOrDel(b, (byte) 2, c.id);
                if (!ConsignShopManager.gI().listItem.contains(c)) { // còn trong chợ = chưa nhận được (túi đầy), lần sau thử lại
                    BotShopLog.consignSold(b.id, c.id, c.itemId, c.quantity, (gem ? b.inventory.ruby : b.inventory.gold) - before, gem);
                }
            }
        }
    }

    /** Lô bot đem đăng: số món trong túi trừ phần đang giữ cho khách qua chat. */
    static int free(Bot b, Item it) {
        return Math.max(0, it.quantity - BotShop.held(b.id, it.template.id));
    }

    /** Giá cả lô theo loại tiền chợ bắt buộc; -1 nếu chưa có cơ sở giá (món bán bằng ngọc mà chưa người chơi nào treo). */
    int lotPrice(Bot b, Item it, int qty, boolean gem) {
        double unit = gem ? median(it.template.id, true) : unitPrice(it) * GOLD_PER_TV; // vàng / món hoặc ngọc / món
        if (unit <= 0) {
            return -1;
        }
        long p = Math.max(1, Math.round(unit * qty * (0.9 + rnd.nextDouble() * 0.3)));
        long cost = gem ? -1 : BotShopLog.consignCost(b.id, it.template.id, qty);
        return (int) Math.min(2_000_000_000L, cost >= 0 ? Math.max(p, breakEven(cost)) : p); // không bán lỗ lô đã rõ giá vốn
    }

    private void sell(Bot b) {
        long mine = ConsignShopManager.gI().listItem.stream().filter(c -> c != null && !c.isBuy && c.player_sell == b.id).count();
        if (mine >= MAX_LISTING || !feeOk(b)) {
            return;
        }
        java.util.Set<Long> bots = botIds();
        bots.add(b.id);
        Map<Integer, Integer> perItem = new HashMap<>();
        int botAll = 0;
        for (ConsignItem c : new ArrayList<>(ConsignShopManager.gI().listItem)) {
            if (c != null && !c.isBuy && bots.contains((long) c.player_sell)) {
                botAll++;
                perItem.merge((int) c.itemId, 1, Integer::sum);
            }
        }
        if (botAll >= BOT_TOTAL_CAP) {
            return;
        }
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < b.inventory.itemsBag.size(); i++) {
            Item it = b.inventory.itemsBag.get(i);
            if (consignable(it) && free(b, it) > 0 && perItem.getOrDefault((int) it.template.id, 0) < BOT_ITEM_CAP && lotPrice(b, it, 1, ConsignShopService.moneyFor(it) == 1) > 0) {
                idx.add(i);
            }
        }
        if (idx.isEmpty()) {
            return;
        }
        int i = idx.get(rnd.nextInt(idx.size()));
        Item it = b.inventory.itemsBag.get(i);
        boolean gem = ConsignShopService.moneyFor(it) == 1;
        int n = Math.min(free(b, it), 99);
        int qty = n > 1 ? Util.nextInt(1, n) : 1;
        int price = lotPrice(b, it, qty, gem);
        String name = it.template.name;
        b.kyGuiEvent = ConsignShopService.eventMarket(it.template.id); // King Furry hay cửa hàng thường, như người chơi chọn NPC
        ConsignShopService.Posted r = ConsignShopService.gI().KiGui(b, i, price, (byte) (gem ? 1 : 0), qty);
        if (r.item() == null) {
            BotShopLog.consign("bị từ chối", 1);
            BotShopLog.note("chợ từ chối " + name + ": " + r.why());
            return;
        }
        BotShopLog.consign("tin đăng", 1);
        BotShopLog.consign("phí đăng", 1);
        BotShopLog.posted(r.item().id, System.currentTimeMillis());
        if (mine == 0 && Util.isTrue(30, 100)) { // chỉ rao khi chợ đã trả về tin vừa mở
            Service.gI().chat(b, "vừa ký gửi " + name + " ở " + (b.kyGuiEvent ? "King Furry" : "cửa hàng ký gửi") + " Siêu thị, ae ghé mua nhé");
        }
    }

    /** Săn đồ ký gửi rẻ (dưới 70% giá thường) bằng vàng trong ví như người chơi buôn đồ, cần đủ sức mạnh như người chơi. */
    private void buy(Bot b) {
        if (b.nPoint.power < 17_000_000_000L || InventoryService.gI().getCountEmptyBag(b) <= 2) {
            return;
        }
        long budget = b.inventory.gold / 2; // mỗi lô tối đa nửa số vàng đang có
        ConsignItem pick = null;
        double bestProfit = 0;
        for (ConsignItem c : new ArrayList<>(ConsignShopManager.gI().listItem)) {
            if (c == null || c.isBuy || c.player_sell == b.id || c.goldSell <= 0 || c.goldSell > budget || c.quantity <= 0) {
                continue;
            }
            Item tmp = nro.models.services.ItemService.gI().createNewItem((short) c.itemId);
            tmp.itemOptions.addAll(c.options);
            double base = basePrice(tmp) * GOLD_PER_TV; // vàng / món
            // lãi dự kiến khi bán lại theo giá thường: chợ giữ 5% khi nhận tiền (phí đăng 1 ngọc tính riêng)
            double profit = base * c.quantity * (100 - ConsignShopService.CUT_PERCENT) / 100.0 - c.goldSell;
            profit *= 1 + Math.min(BotShopLog.demand(c.itemId), 10) / 5.0; // món nhiều người hỏi lúc hết hàng: ưu tiên nhập lại
            if ((double) c.goldSell / c.quantity < base * 0.7 && profit > bestProfit) {
                pick = c;
                bestProfit = profit;
            }
        }
        if (pick != null) {
            long before = b.inventory.gold;
            b.kyGuiEvent = ConsignShopService.eventMarket(pick.itemId);
            ConsignShopService.gI().buyItem(b, pick.id);
            if (b.inventory.gold < before) {
                BotShopLog.consignBought(b.id, pick.itemId, pick.quantity, before - b.inventory.gold);
            }
        }
    }

    // ------------------------------------------------------------------ giao dịch với người chơi
    /** Người chơi mời giao dịch: bot rảnh thì nhận. */
    public void onInvite(Player pl, Bot bot) {
        if (!BotWorld.allow(bot, "trade")) {
            Service.gI().chat(bot, "mình không giao dịch đâu");
            return;
        }
        boolean booked = BotShop.deal(bot, pl) != null; // đã hẹn đúng khách này: không từ chối ngẫu nhiên
        if (bot.isDie() || BotClan.inDungeon(bot) || nro.models.services_func.TransactionService.gI().check(bot) || (!booked && !Util.isTrue(85, 100))) {
            Service.gI().chat(bot, "đang bận, lát nhé");
            return;
        }
        Trade t = new Trade(pl, bot);
        t.openTabTrade();
        Service.gI().chat(bot, booked ? "mời bạn đặt theo đơn đã chốt nhé" : "đưa đồ thì mình trả vàng, đưa vàng thì mình bán đồ");
    }

    /** Người chơi khoá giao dịch: bot ra giá rồi khoá và đồng ý; không hợp lý thì huỷ. */
    public void onPlayerLock(Trade t, Player pl, Bot bot, List<Item> theirItems, int theirGold) {
        try {
            if (!theirItems.isEmpty() && theirGold > 0) {
                decline(t, bot, "Bạn muốn mua bằng vàng hay bán đồ cho mình? Mời lại rồi đặt một bên thôi nhé.");
                return;
            }
            if (BotShop.onLock(t, pl, bot, theirItems, theirGold)) {
                return; // có đơn đã chốt qua chat: chỉ đặt đúng món / đúng tiền
            }
            if (!theirItems.isEmpty()) {
                double val = 0;
                for (Item it : theirItems) {
                    if (!tradeable(it)) {
                        decline(t, bot, "món này mình không mua");
                        return;
                    }
                    val += unitPrice(it) * it.quantity;
                }
                long fair = (long) (val * GOLD_PER_TV * 0.8);
                long pay = Math.min(fair, Trade.MAX_GOLD_TRADE_PER_TIME);
                if (pay > bot.inventory.gold || pay < 1_000_000 || InventoryService.gI().getCountEmptyBag(bot) < theirItems.size()) { // không đủ vàng thì từ chối, không vét sạch túi
                    decline(t, bot, "mình không đủ vàng / hết chỗ rồi");
                    return;
                }
                t.addItemTrade(bot, (byte) -1, (int) pay);
                Service.gI().chat(bot, "trả " + Util.numberToMoney(pay) + " vàng nhé");
            } else if (theirGold > 0) {
                int best = -1;
                double bestVal = 0;
                for (int i = 0; i < bot.inventory.itemsBag.size(); i++) {
                    Item it = bot.inventory.itemsBag.get(i);
                    if (!tradeable(it)) {
                        continue;
                    }
                    double v = unitPrice(it) * GOLD_PER_TV;
                    if (v <= theirGold && v > bestVal) {
                        best = i;
                        bestVal = v;
                    }
                }
                if (best < 0) {
                    decline(t, bot, "từng ấy vàng chưa mua được gì đâu");
                    return;
                }
                t.addItemTrade(bot, (byte) best, 1);
                Service.gI().chat(bot, "bán " + bot.inventory.itemsBag.get(best).template.name + " nhé");
            } else {
                decline(t, bot, "chưa đưa gì mà");
                return;
            }
            t.lockTran(bot);
            t.acceptTrade(bot);
        } catch (Exception e) {
            BotWorld.gI().logError(bot, e);
            t.cancelTrade();
        }
    }

    private void decline(Trade t, Bot bot, String why) {
        Service.gI().chat(bot, why);
        t.cancelTrade();
    }
}
