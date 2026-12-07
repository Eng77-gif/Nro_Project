package nro.models.npc_list;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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

    public static final String SHOP = "SHOP_PANCHY", BOX = "CLAN_BOX", BOX_PUT = "CLAN_BOX_PUT";
    private static final int ICON_CAPSULE = 7223, MENU_SLOT = 9541;

    /** {item, giá capsule}: cờ / khăn / giỏ / ba lô... (đeo lưng bang). */
    private static final int[][] FLAGS = {
        {766, 10}, {767, 10}, {768, 10}, {769, 10}, {770, 10}, {771, 10}, {772, 10}, {773, 10}, {774, 10}, {775, 10},
        {776, 10}, {777, 10}, {778, 10}, {779, 10}, {780, 10}, {781, 10}, {782, 10}, {783, 10}, {784, 10},
        {789, 100}, {790, 171}, {791, 257}, {792, 342}, {793, 371}, {785, 2000}, {788, 3000}, {787, 4000}, {786, 5000}, {794, 6000}};
    /** Bùa bang 1 giờ {item bang, bùa thường cùng tác dụng, giá capsule}; món thứ i mở bán khi bang cấp i+1 (Dr. Brief). */
    private static final int[][] CHARMS = {{799, 215, 21}, {798, 214, 21}, {797, 213, 21}};

    /** Danh sách hành trang lúc mở "Cất đồ" (chỉ số món trên giao diện ứng với danh sách này). */
    private static final Map<Long, List<Item>> PUT = new ConcurrentHashMap<>();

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

    public static void openBox(Player player) {
        ClanBox box = ClanBox.of(player.clan);
        if (box == null) {
            Service.gI().sendThongBao(player, "Rương bang đang lỗi, thử lại sau.");
            return;
        }
        if (box.items.isEmpty()) {
            Service.gI().sendThongBao(player, "Rương bang hội đang trống (" + box.slots(player.clan) + " ô). Chọn Cất biểu tượng để cất.");
            return;
        }
        synchronized (box) {
            ShopService.gI().openItemBox(player, BOX, box.items, box.items.size() + "/" + box.slots(player.clan) + "\nRương bang", "Rương bang hội");
        }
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

    public static void openPut(Player player) {
        List<Item> list = new ArrayList<>();
        for (Item it : player.inventory.itemsBag) {
            if (canPut(it)) {
                list.add(it);
            }
        }
        if (list.isEmpty()) {
            Service.gI().sendThongBao(player, "Hành trang không có biểu tượng bang nào để cất.");
            return;
        }
        PUT.put(player.id, list);
        ShopService.gI().openItemBox(player, BOX_PUT, list, "Cất biểu\ntượng bang", "Hành trang");
    }

    /** Giao diện rương: type 0 = nhận (lấy ra / cất vào món index), 2 = nhận hết; xoá không cho. */
    public static void boxAction(Player player, String tag, byte type, int index) {
        if (player.clan == null) {
            return;
        }
        ClanBox box = ClanBox.of(player.clan);
        if (box == null) {
            Service.gI().sendThongBao(player, "Rương bang đang lỗi, thử lại sau.");
            return;
        }
        if (type == 1) {
            Service.gI().sendThongBao(player, "Không thể xoá đồ trong rương bang.");
            return;
        }
        if (BOX.equals(tag)) {
            synchronized (box) {
                int from = type == 2 ? box.items.size() - 1 : index, to = type == 2 ? 0 : index;
                if (from >= box.items.size() || to < 0) {
                    Service.gI().sendThongBao(player, "Không thể thực hiện");
                    return;
                }
                int n = 0;
                for (int i = from; i >= to; i--) {
                    if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                        Service.gI().sendThongBao(player, "Hành trang đã đầy.");
                        break;
                    }
                    InventoryService.gI().addItemBag(player, box.items.remove(i));
                    n++;
                }
                if (n > 0) {
                    try {
                        box.save();
                    } catch (Exception e) {
                        Service.gI().sendThongBao(player, "Lưu rương bang lỗi: " + e.getMessage());
                    }
                    InventoryService.gI().sendItemBags(player);
                }
            }
            openBox(player);
            return;
        }
        List<Item> list = PUT.get(player.id);
        if (list == null || type != 0 || index < 0 || index >= list.size()) {
            return;
        }
        Item it = list.get(index);
        if (!player.inventory.itemsBag.contains(it) || !canPut(it)) { // đã dùng / bán / chuyển sau khi mở
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            openPut(player);
            return;
        }
        String name = it.template.name; // removeItemBag xoá template của món trong hành trang
        synchronized (box) {
            if (box.items.size() >= box.slots(player.clan)) {
                Service.gI().sendThongBao(player, "Rương bang đã đầy (" + box.slots(player.clan) + " ô). Gặp Panchy để mở rộng rương.");
                return;
            }
            Item copy = ItemService.gI().createNewItem((short) it.template.id, it.quantity);
            copy.itemOptions = Item.ItemOption.copyAll(it.itemOptions);
            copy.createTime = it.createTime;
            InventoryService.gI().removeItemBag(player, it);
            box.items.add(copy);
            try {
                box.save();
            } catch (Exception e) { // không ghi được thì trả lại, tránh mất đồ
                box.items.remove(copy);
                InventoryService.gI().addItemBag(player, copy);
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendThongBao(player, "Lưu rương bang lỗi, đã trả lại đồ.");
                return;
            }
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Đã cất " + name + " vào rương bang.");
        openPut(player);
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
