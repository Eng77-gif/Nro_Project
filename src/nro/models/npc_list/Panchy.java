package nro.models.npc_list;

import java.util.ArrayList;
import java.util.List;
import nro.models.clan.Clan;
import nro.models.clan.ClanBox;
import nro.models.clan.ClanConfig;
import nro.models.clan.ClanMember;
import nro.models.consts.ConstNpc;
import nro.models.item.Item;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.Service;
import nro.models.shop.ItemShop;
import nro.models.shop.Shop;
import nro.models.shop.ShopService;
import nro.models.shop.TabShop;
import nro.models.utils.Util;

/**
 * Panchy ở Lãnh địa Bang Hội (như Dũng Phạm): cửa hàng Biểu tượng + Bùa bang trả bằng capsule bang của mình,
 * mở rộng rương bang hội (Rương đồ ở Lãnh địa Bang Hội chỉ chứa biểu tượng bang, mở thêm ô bằng ngọc + capsule bang).
 */
public class Panchy extends Npc {

    public static final String SHOP = "SHOP_PANCHY";
    private static final int ICON_CAPSULE = 7223, MENU_SLOT = 9541;

    /** {item, giá capsule}: cờ / khăn / giỏ / ba lô... (đeo lưng bang). */
    private static final int[][] FLAGS = {
        {766, 10}, {767, 10}, {768, 10}, {769, 10}, {770, 10}, {771, 10}, {772, 10}, {773, 10}, {774, 10}, {775, 10},
        {776, 10}, {777, 10}, {778, 10}, {779, 10}, {780, 10}, {781, 10}, {782, 10}, {783, 10}, {784, 10},
        {789, 100}, {790, 171}, {791, 257}, {792, 342}, {793, 371}, {785, 2000}, {788, 3000}, {787, 4000}, {786, 5000}, {794, 6000}};
    /** Bùa bang 1 giờ {item bang, bùa thường cùng tác dụng, giá capsule}; món thứ i mở bán khi bang cấp i+1 (Dr. Brief). */
    private static final int[][] CHARMS = {{799, 215, 21}, {798, 214, 21}, {797, 213, 21}};

    public Panchy(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    private static ClanMember member(Player p) {
        if (p.clan == null) {
            return null;
        }
        for (ClanMember cm : p.clan.getMembers()) {
            if (cm.id == p.id) {
                return cm;
            }
        }
        return null;
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        ClanMember cm = member(player);
        if (cm == null) {
            this.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cậu cần vào bang hội mới mua được đồ ở chỗ tôi.", "Đóng");
            return;
        }
        this.createOtherMenu(player, ConstNpc.BASE_MENU, "Chào cưng, tôi là Panchy\nTôi có thể giúp gì cho cưng?",
                "Cửa hàng\nBiểu tượng\nbang", "Cửa hàng\nBùa\nbang", "Mở rộng\nrương\nbang hội", "OK");
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || player.clan == null) {
            return;
        }
        if (player.idMark.getIndexMenu() == MENU_SLOT) {
            if (select == 0) {
                buySlot(player);
            }
            return;
        }
        if (player.idMark.getIndexMenu() != ConstNpc.BASE_MENU) {
            return;
        }
        switch (select) {
            case 0 -> openShop(player, false);
            case 1 -> openShop(player, true);
            case 2 -> {
                ClanBox box = ClanBox.of(player.clan);
                if (box == null) {
                    Service.gI().sendThongBao(player, "Rương bang đang lỗi, thử lại sau.");
                    return;
                }
                this.createOtherMenu(player, MENU_SLOT, "Mở thêm 1 ô rương bang hội\ncần " + Util.numberToMoney(ClanConfig.boxGem) + " ngọc và "
                        + Util.numberToMoney(ClanConfig.boxCapsule) + " Capsule Bang\nRương đang có " + box.slots(player.clan) + " ô.\nCưng có đồng ý không?", "OK", "Đóng");
            }
            default -> {
            }
        }
    }

    private static ItemShop item(TabShop tab, int id, int cost) {
        ItemShop is = new ItemShop();
        is.tabShop = tab;
        is.id = id;
        is.temp = ItemService.gI().getTemplate(id);
        is.iconSpec = ICON_CAPSULE;
        is.cost = cost;
        return is;
    }

    public static void openShop(Player player, boolean charm) {
        Shop shop = new Shop();
        shop.id = -1;
        shop.tagName = SHOP;
        if (!charm) {
            TabShop flags = new TabShop();
            flags.shop = shop;
            flags.name = "Biểu\ntượng";
            for (int[] f : FLAGS) {
                flags.itemShops.add(item(flags, f[0], f[1]));
            }
            shop.tabShops.add(flags);
            ShopService.gI().openCustomSpecShop(player, shop);
            return;
        }
        TabShop charms = new TabShop();
        charms.shop = shop;
        charms.name = "Bùa\n1 giờ";
        for (int i = 0; i < CHARMS.length && i < player.clan.level; i++) { // bùa thứ i mở bán khi bang cấp i+1
            ItemShop is = item(charms, CHARMS[i][0], CHARMS[i][2]);
            long min = (player.charms.time(CHARMS[i][1]) - System.currentTimeMillis()) / 60000;
            if (min > 0) { // còn hạn: hiện thời gian còn lại như cửa hàng bùa thường
                is.options.add(new Item.ItemOption(min >= 60 ? 64 : 65, (int) (min >= 60 ? min / 60 : min)));
            }
            charms.itemShops.add(is);
        }
        shop.tabShops.add(charms);
        ShopService.gI().openCustomSpecShop(player, shop);
    }

    /** Mua ở cửa hàng Panchy: trừ capsule bang của chính người mua (cột Capsule trong danh sách thành viên). */
    public static void buy(Player player, int tempId) {
        ClanMember cm = member(player);
        if (cm == null) {
            Service.gI().sendThongBao(player, "Cậu cần vào bang hội.");
            return;
        }
        int cost = -1, charm = -1, needLv = 0;
        for (int[] f : FLAGS) {
            if (f[0] == tempId) {
                cost = f[1];
            }
        }
        for (int i = 0; i < CHARMS.length; i++) {
            if (CHARMS[i][0] == tempId) {
                cost = CHARMS[i][2];
                charm = CHARMS[i][1];
                needLv = i + 1;
            }
        }
        if (cost < 0) {
            return;
        }
        if (player.clan.level < needLv) {
            Service.gI().sendThongBao(player, "Bang cần đạt cấp " + needLv + " mới mở bán bùa này.");
            return;
        }
        if (charm < 0 && InventoryService.gI().getCountEmptyBag(player) == 0) {
            Service.gI().sendThongBao(player, "Hành trang đã đầy.");
            return;
        }
        synchronized (player.clan) {
            if (cm.memberPoint < cost) {
                Service.gI().sendThongBao(player, "Không đủ Capsule Bang, cần " + Util.numberToMoney(cost) + ", cậu có " + Util.numberToMoney(cm.memberPoint) + ".");
                return;
            }
            cm.memberPoint -= cost;
        }
        if (charm >= 0) {
            player.charms.addTimeCharms(charm, 60);
            Service.gI().sendThongBao(player, "Đã dùng " + ItemService.gI().getTemplate(tempId).name + " 1 giờ.");
            openShop(player, true);
        } else {
            InventoryService.gI().addItemBag(player, ItemService.gI().createNewItem((short) tempId));
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Mua thành công " + ItemService.gI().getTemplate(tempId).name + ".");
        }
        player.clan.update();
    }

    /** Mở Rương đồ ở Lãnh địa Bang Hội: dùng giao diện rương đồ thường, nội dung là rương bang (player.clanBoxOpen). */
    public static void openBox(Player player) {
        if (player.clan == null || ClanBox.of(player.clan) == null) {
            Service.gI().sendThongBao(player, "Rương bang đang lỗi, thử lại sau.");
            return;
        }
        player.collectionOpen = false;
        player.clanBoxOpen = true;
        InventoryService.gI().sendItemBags(player);
        InventoryService.gI().sendItemBox(player);
    }

    /** Ô rương gửi cho client: đồ trong rương rồi ô trống cho đủ số ô (client hiện "Đã dùng x/y ô"). */
    public static List<Item> boxView(Player player) {
        List<Item> view = new ArrayList<>();
        ClanBox box = player.clan == null ? null : ClanBox.of(player.clan);
        if (box != null) {
            synchronized (box) {
                view.addAll(box.items);
                while (view.size() < box.slots(player.clan)) {
                    view.add(ItemService.gI().createItemNull());
                }
            }
        }
        return view;
    }

    /** Rương bang chỉ chứa biểu tượng bang (các món bán ở Panchy). */
    private static boolean canPut(Item it) {
        if (it == null || !it.isNotNullItem()) {
            return false;
        }
        for (int[] f : FLAGS) {
            if (f[0] == it.template.id) {
                return true;
            }
        }
        return false;
    }

    /** Lấy món ô index từ rương bang ra hành trang. */
    public static void boxToBag(Player player, int index) {
        ClanBox box = player.clan == null ? null : ClanBox.of(player.clan);
        if (box == null) {
            return;
        }
        synchronized (box) {
            if (index < 0 || index >= box.items.size()) {
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                Service.gI().sendThongBao(player, "Hành trang không còn chỗ trống");
                return;
            }
            Item it = box.items.remove(index);
            try {
                box.save();
            } catch (Exception e) { // không ghi được thì để lại trong rương
                box.items.add(index, it);
                Service.gI().sendThongBao(player, "Lưu rương bang lỗi, thử lại sau.");
                return;
            }
            InventoryService.gI().addItemBag(player, it);
        }
        InventoryService.gI().sendItemBags(player);
        InventoryService.gI().sendItemBox(player);
    }

    /** Cất món ở hành trang (fromBody = false) hoặc đang đeo (true) vào rương bang. */
    public static void putToBox(Player player, int index, boolean fromBody) {
        ClanBox box = player.clan == null ? null : ClanBox.of(player.clan);
        if (box == null) {
            return;
        }
        List<Item> src = fromBody ? player.inventory.itemsBody : player.inventory.itemsBag;
        if (index < 0 || index >= src.size()) {
            return;
        }
        Item it = src.get(index);
        if (!it.isNotNullItem()) {
            return;
        }
        if (!canPut(it)) {
            Service.gI().sendThongBao(player, "Rương bang hội chỉ cất được biểu tượng bang");
            return;
        }
        synchronized (box) {
            if (box.items.size() >= box.slots(player.clan)) {
                Service.gI().sendThongBao(player, "Rương bang đã đầy, gặp Panchy để mở rộng rương");
                return;
            }
            box.items.add(it);
            try {
                box.save();
            } catch (Exception e) { // không ghi được thì giữ nguyên, tránh mất đồ
                box.items.remove(it);
                Service.gI().sendThongBao(player, "Lưu rương bang lỗi, thử lại sau.");
                return;
            }
            src.set(index, ItemService.gI().createItemNull());
        }
        if (fromBody) {
            InventoryService.gI().sendItemBody(player);
            Service.gI().point(player);
            Service.gI().Send_Caitrang(player);
        } else {
            InventoryService.gI().sortItems(player.inventory.itemsBag);
            InventoryService.gI().sendItemBags(player);
        }
        InventoryService.gI().sendItemBox(player);
    }

    private static void buySlot(Player player) {
        Clan clan = player.clan;
        if (!clan.isLeader(player)) {
            Service.gI().sendThongBao(player, "Chỉ bang chủ mới mở thêm ô rương được.");
            return;
        }
        ClanBox box = ClanBox.of(clan);
        if (box == null) {
            Service.gI().sendThongBao(player, "Rương bang đang lỗi, thử lại sau.");
            return;
        }
        synchronized (box) {
            if (box.slots(clan) >= ClanConfig.BOX_MAX) {
                Service.gI().sendThongBao(player, "Rương bang đã đạt tối đa " + ClanConfig.BOX_MAX + " ô.");
                return;
            }
            if (player.inventory.gem < ClanConfig.boxGem) {
                Service.gI().sendThongBao(player, "Không đủ ngọc, cần " + Util.numberToMoney(ClanConfig.boxGem) + " ngọc.");
                return;
            }
            if (clan.capsuleClan < ClanConfig.boxCapsule) {
                Service.gI().sendThongBao(player, "Bang không đủ Capsule Bang, cần " + Util.numberToMoney(ClanConfig.boxCapsule) + ".");
                return;
            }
            box.bought++;
            try {
                box.save();
            } catch (Exception e) {
                box.bought--;
                Service.gI().sendThongBao(player, "Lưu rương bang lỗi, thử lại sau.");
                return;
            }
            player.inventory.gem -= ClanConfig.boxGem;
            clan.capsuleClan -= ClanConfig.boxCapsule;
        }
        Service.gI().sendMoney(player);
        clan.update();
        Service.gI().sendThongBao(player, "Rương bang hội đã có " + box.slots(clan) + " ô.");
    }
}
