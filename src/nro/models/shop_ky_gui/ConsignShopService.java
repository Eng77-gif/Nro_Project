package nro.models.shop_ky_gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import nro.models.consts.ConstNpc;
import nro.models.item.Item;
import nro.models.item.Item.ItemOption;
import nro.models.map.service.NpcService;
import nro.models.network.Message;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.Service;

/**
 *
 * @author Việt
 * 
 */

public class ConsignShopService {

    private static ConsignShopService instance;

    public static ConsignShopService gI() {
        if (instance == null) {
            instance = new ConsignShopService();
        }
        return instance;
    }

    private List<ConsignItem> getItemKyGui2(Player pl, byte tab, byte to, byte max) {
        List<ConsignItem> filtered = ConsignShopManager.gI().listItem.stream()
                .filter(it -> it != null && tabOf(pl, it) == tab && !it.isBuy && inMarket(pl, it.itemId) && ItemService.gI().getTemplate(it.itemId) != null)
                .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                .collect(Collectors.toList());

        List<ConsignItem> result = new ArrayList<>();
        for (int i = to; i <= max && i < filtered.size(); i++) {
            result.add(filtered.get(i));
        }
        return result;
    }

    private List<ConsignItem> getItemKyGui(Player pl, byte tab, byte... max) {
        List<ConsignItem> filtered = ConsignShopManager.gI().listItem.stream()
                .filter(it -> it != null && tabOf(pl, it) == tab && !it.isBuy && it.player_sell != pl.id && inMarket(pl, it.itemId) && ItemService.gI().getTemplate(it.itemId) != null)
                .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                .collect(Collectors.toList());

        List<ConsignItem> result = new ArrayList<>();

        if (max.length == 2) {
            int from = max[0], to = max[1];
            for (int i = from; i < to && i < filtered.size(); i++) {
                result.add(filtered.get(i));
            }
        } else if (max.length == 1) {
            int limit = max[0];
            for (int i = 0; i < limit && i < filtered.size(); i++) {
                result.add(filtered.get(i));
            }
        } else {
            return filtered;
        }

        return result;
    }

    private List<ConsignItem> getItemKyGui() {
        return ConsignShopManager.gI().listItem.stream()
                .filter(it -> it != null && !it.isBuy)
                .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                .collect(Collectors.toList());
    }

    private boolean isKyGui(Item item) {
        switch (item.template.type) {
            case 27:
                switch (item.template.id) {
                    case 921:
                    case 1155:
                    case 1156:
                    case 568:
                        return true;
                }
                return false;
            case 21:
            case 72:
                return true;
        }
        for (int i = 0; i < item.itemOptions.size(); i++) {
            if (item.itemOptions.get(i).optionTemplate.id == 86) {
                return true;
            }
        }
        return false;
    }

    private boolean SubThoiVang(Player pl, int quatity) {
        if (quatity <= 0) {
            return false;
        }
        for (Item item : pl.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 457 && item.quantity >= quatity) {
                nro.models.services.InventoryService.gI().subQuantityItemsBag(pl, item, quatity);
                return true;
            }
        }
        return false;
    }

    public synchronized void buyItem(Player pl, int id) {
        if (pl.nPoint.power < 17000000000L) {
            Service.gI().sendThongBao(pl, "Yêu cầu sức mạnh lớn hơn 17 tỷ");
            openShopKyGui(pl);
            return;
        }
        ConsignItem it = getItemBuy(id);
        if (it == null || it.isBuy) {
            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
            return;
        }
        if (it.player_sell == pl.id) {
            Service.gI().sendThongBao(pl, "Không thể mua vật phẩm bản thân đăng bán");
            openShopKyGui(pl);
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
            Service.gI().sendThongBao(pl, "Hành trang không còn chỗ trống");
            return;
        }
        boolean isBuy = false;
        if (it.goldSell > 0) {
            // Người bán nhận thỏi vàng (457) khi rút tiền, nên người mua cũng phải trả bằng thỏi vàng
            if (SubThoiVang(pl, it.goldSell)) {
                isBuy = true;
            } else {
                Service.gI().sendThongBao(pl, "Bạn không đủ thỏi vàng để mua vật phẩm");
                isBuy = false;
            }
        } else if (it.gemSell > 0) {
            if (pl.inventory.gem >= it.gemSell) {
                pl.inventory.gem -= it.gemSell;
                isBuy = true;
            } else {
                Service.gI().sendThongBao(pl, "Bạn không đủ Ngọc Xanh để mua vật phẩm này!");
                isBuy = false;
            }
        }
        Service.gI().sendMoney(pl);
        if (isBuy) {
            Item item = ItemService.gI().createNewItem(it.itemId);
            item.quantity = it.quantity;
            item.itemOptions.addAll(nro.models.item.Item.ItemOption.copyAll(it.options));
            it.isBuy = true;
            if (it.isBuy) {
                InventoryService.gI().addItemBag(pl, item);
                InventoryService.gI().sendItemBags(pl);
                Service.gI().sendThongBao(pl, "Bạn đã nhận được " + item.template.name);
                ConsignShopManager.gI().save();
                openShopKyGui(pl);
            }
        }
    }

    public ConsignItem getItemBuy(int id) {
        for (ConsignItem it : getItemKyGui()) {
            if (it != null && it.id == id) {
                return it;
            }
        }
        return null;
    }

    public ConsignItem getItemBuy(Player pl, int id) {
        for (ConsignItem it : ConsignShopManager.gI().listItem) {
            if (it != null && it.id == id && it.player_sell == pl.id) {
                return it;
            }
        }
        return null;
    }

    public void openShopKyGui(Player pl, byte index, int page) {
        if (pl.getSession() == null) {
            return; // tài khoản bot không có màn hình
        }
        if (page > getItemKyGui(pl, index).size()) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-100);
            msg.writer().writeByte(index);
            List<ConsignItem> items = getItemKyGui(pl, index);
            List<ConsignItem> itemsSend = getItemKyGui2(pl, index, (byte) (page * 20), (byte) (page * 20 + 20));
            byte tab = (byte) (items.size() / 20 > 0 ? (items.size() / 20) + 1 : 1);
            msg.writer().writeByte(tab); // max page
            msg.writer().writeByte(page);
            msg.writer().writeByte(itemsSend.size());
            for (int j = 0; j < itemsSend.size(); j++) {
                ConsignItem itk = itemsSend.get(j);
                Item it = ItemService.gI().createNewItem(itk.itemId);
                it.itemOptions.clear();
                if (itk.options.isEmpty()) {
                    it.itemOptions.add(new ItemOption(73, 0));
                } else {
                    it.itemOptions.addAll(nro.models.item.Item.ItemOption.copyAll(itk.options));
                    it.itemOptions.removeIf(o -> o == null || o.optionTemplate == null); // dòng chỉ số lỗi làm hỏng cả gói
                }
                ItemService.addFixedOps(it); // món ký gửi cũ cũng hiện dòng cố định
                msg.writer().writeShort(it.template.id);
                msg.writer().writeShort(itk.id);
                msg.writer().writeInt(itk.goldSell);
                msg.writer().writeInt(itk.gemSell);
                msg.writer().writeByte(0); // buy type
                if (pl.getSession().version >= 222) {
                    msg.writer().writeInt(itk.quantity);
                } else {
                    msg.writer().writeByte(itk.quantity);
                }
                msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe
                nro.models.item.Item.displayOrder(it.itemOptions);
                msg.writeOptionCount(it.itemOptions.size(), itk.itemId);
                for (int a = 0; a < it.itemOptions.size(); a++) {
                    msg.writeItemOption(it.itemOptions.get(a).optionTemplate.id, it.itemOptions.get(a).param);
                }
                msg.writeDescOption(itk.itemId); // client J2ME: thêm dòng mô tả item
                msg.writer().writeByte(0);
                writeSeller(msg, pl, itk);
            }
            pl.sendMessage(msg);
        } catch (Exception e) {
            nro.models.utils.Logger.logException(ConsignShopService.class, e, "Lỗi mở cửa hàng ký gửi");
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void upItemToTop(Player pl, int id) {
        ConsignItem it = getItemBuy(id);
        if (it == null || it.isBuy) {
            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
            return;
        }
        if (it.player_sell != pl.id) {
            Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
            openShopKyGui(pl);
            return;
        }
        pl.idMark.setIdItemUpTop(id);
        NpcService.gI().createMenuConMeo(pl, ConstNpc.UP_TOP_ITEM, -1, "Bạn có muốn đưa vật phẩm ['" + ItemService.gI().createNewItem(it.itemId).template.name + "'] của bản thân lên trang đầu?\nYêu cầu 5 Ngọc Xanh.", "Đồng ý", "Từ Chối");
    }

    public synchronized void StartupItemToTop(Player pl) {
        ConsignItem target = getItemBuy(pl, pl.idMark.getIdItemUpTop());
        if (target == null || target.isBuy) {
            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
            return;
        }
        if (!SubThoiVang(pl, 2)) {
            Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 2 thỏi vàng đưa vật phẩm lên trang đầu");
            return;
        }
        target.isUpTop = 1;
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBao(pl, "Đưa vật phẩm lên trang đầu thành công");

        ConsignShopManager.gI().listItem.sort(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed());

        ConsignShopManager.gI().save();
        openShopKyGui(pl);
    }

    public synchronized void claimOrDel(Player pl, byte action, int id) {
        ConsignItem it = getItemBuy(pl, id);
        switch (action) {
            case 1: // hủy vật phẩm
                if (it == null || it.isBuy) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                    return;
                }
                if (it.player_sell != pl.id) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
                    openShopKyGui(pl);
                    return;
                }
                if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                    Service.gI().sendThongBao(pl, "Hành trang không còn chỗ trống");
                    return;
                }
                Item item = ItemService.gI().createNewItem(it.itemId);
                item.quantity = it.quantity;
                item.itemOptions.addAll(nro.models.item.Item.ItemOption.copyAll(it.options));
                if (ConsignShopManager.gI().listItem.remove(it)) {
                    InventoryService.gI().addItemBag(pl, item);
                    InventoryService.gI().sendItemBags(pl);
                    Service.gI().sendMoney(pl);
                    ConsignShopManager.gI().save();
                    Service.gI().sendThongBao(pl, "Hủy bán vật phẩm thành công");
                    openShopKyGui(pl);
                }
                break;
            case 2: // nhận tiền
                if (it == null || !it.isBuy) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc chưa được bán");
                    return;
                }
                if (it.player_sell != pl.id) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
                    openShopKyGui(pl);
                    return;
                }
                if (it.goldSell > 0 && InventoryService.gI().getCountEmptyBag(pl) <= 0
                        && InventoryService.gI().findItemBag(pl, 457) == null) {
                    Service.gI().sendThongBao(pl, "Hành trang không còn chỗ trống");
                    return;
                }
                if (!ConsignShopManager.gI().listItem.remove(it)) {
                    return;
                }
                if (it.goldSell > 0) {
                    Item tvAdd = ItemService.gI().createNewItem((short) 457);
                    tvAdd.quantity = it.goldSell - it.goldSell * 10 / 100;
                    InventoryService.gI().addItemBag(pl, tvAdd);
                    InventoryService.gI().sendItemBags(pl);
                } else if (it.gemSell > 0) {
                    pl.inventory.gem += it.gemSell - it.gemSell * 10L / 100;
                }
                {
                    Service.gI().sendMoney(pl);
                    ConsignShopManager.gI().save();
                    Service.gI().sendThongBao(pl, "Bạn đã bán vật phẩm thành công");
                    openShopKyGui(pl);

                }
                break;
        }
    }

    public List<ConsignItem> getItemCanKiGui(Player pl) {
        List<ConsignItem> its = new ArrayList<>();
        ConsignShopManager.gI().listItem.stream().filter((it) -> (it != null && it.player_sell == pl.id && inMarket(pl, it.itemId) && ItemService.gI().getTemplate(it.itemId) != null)).forEachOrdered((it) -> {
            its.add(it);
        });
        pl.inventory.itemsBag.stream().filter((it) -> canConsignHere(pl, it)).forEachOrdered((it) -> {
            its.add(new ConsignItem(InventoryService.gI().getIndexBag(pl, it), it.template.id, (int) pl.id, (byte) 4, -1, -1, it.quantity, (byte) -1, it.itemOptions, false));
        });
        return its;
    }

    /** Đồ sự kiện chỉ bán ở chợ đồ sự kiện (NPC KY_GUI_SU_KIEN), đồ thường chỉ ở cửa hàng ký gửi. */
    private static boolean inMarket(Player pl, int itemId) {
        return (nro.models.services.SeasonEventService.gI().isEventMaterial(itemId) || EVENT_CONSIGN.contains(itemId)) == pl.kyGuiEvent;
    }

    /** Chỉ những món này được đem ký gửi ở King Furry (Bí ngô 1-7 sao, Kẹo bàn tay); vật phẩm sự kiện khác phải tự kiếm. */
    private static final java.util.Set<Integer> EVENT_CONSIGN = java.util.Set.of(702, 703, 704, 705, 706, 707, 708, 901, 1365, 1366, 1369, 1370, 1373, 1374, 1376, 1377);
    /** 20/11: Mảnh giấy, Keo dán, Thiệp chúc thường ký gửi vàng; Thiệp chúc đặc biệt ký gửi ngọc. */
    private static final java.util.Set<Integer> KY_GUI_VANG = java.util.Set.of(901, 1365, 1369, 1370, 1373, 1374, 1376);

    /** Chợ King Furry: tab 1 = Bí ngô 1-3 sao, 2 = 4-5 sao, 3 = 6-7 sao, 4 = Kẹo bàn tay (chợ thường giữ tab cũ). */
    private static byte tabOf(Player pl, ConsignItem it) {
        if (!pl.kyGuiEvent) {
            return it.tab;
        }
        int id = it.itemId;
        return (byte) (id >= 702 && id <= 704 ? 0 : id >= 705 && id <= 706 ? 1 : id >= 707 && id <= 708 ? 2 : 3);
    }

    private static String tabName(Player pl, int i) {
        return pl.kyGuiEvent && i < 4 ? String.valueOf(i + 1) : ConsignShopManager.gI().tabName[i];
    }

    /** Món trong hành trang được đem ký gửi mới ở chợ đang mở. */
    private boolean canConsignHere(Player pl, Item it) {
        return itemCanConsign(it) && inMarket(pl, it.template.id) && (!pl.kyGuiEvent || EVENT_CONSIGN.contains((int) it.template.id));
    }

    private static final java.util.Map<Integer, String> SELLER_NAMES = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Client từ 2.3.7 đọc thêm tên người ký gửi sau mỗi món (gói -44 loại 2 và -100). Thiếu trường này client đọc lệch cả gói nên
     * cửa hàng ký gửi có hàng là không mở được.
     */
    private static void writeSeller(Message msg, Player pl, ConsignItem itk) throws java.io.IOException {
        if (pl.getSession().version < 237) {
            return;
        }
        msg.writer().writeUTF(SELLER_NAMES.computeIfAbsent(itk.player_sell, id -> {
            Player on = nro.models.server.Client.gI().getPlayer((long) id);
            if (on != null) {
                return on.name;
            }
            try {
                nro.models.data.LocalResultSet rs = nro.models.data.LocalManager.executeQuery("select name from player where id = ?", id);
                return rs.first() ? rs.getString("name") : "";
            } catch (Exception e) {
                return "";
            }
        }));
    }

    public boolean itemCanConsign(Item it) {
        if (it != null && it.template != null) {
            if (it.itemOptions.stream().anyMatch(op -> op.optionTemplate.id == 86)
                    || it.itemOptions.stream().anyMatch(op -> op.optionTemplate.id == 87)
                    || it.template.type == 14
                    || it.template.type == 15
                    || it.template.type == 6
                    || it.template.id >= 14 && it.template.id <= 20
                    || EVENT_CONSIGN.contains((int) it.template.id)
                    || nro.models.services.SeasonEventService.gI().isEventMaterial(it.template.id)) { // đồ sự kiện: người chơi ký gửi bán cho nhau
                return true;
            }
        }
        return false;
    }

    public int getMaxId() {
        try {
            List<Integer> id = new ArrayList<>();
            ConsignShopManager.gI().listItem.stream().filter((it) -> (it != null)).forEachOrdered((it) -> {
                id.add(it.id);
            });

            if (id.isEmpty()) {
                return 0;
            }

            return Collections.max(id);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public byte getTabKiGui(Item it) {
        if (it.template.type >= 0 && it.template.type <= 2) {
            return 0;
        } else if ((it.template.type >= 3 && it.template.type <= 4)) {
            return 1;
        } else if (it.template.type == 29) {
            return 2;
        } else {
            return 3;
        }
    }

    public synchronized void KiGui(Player pl, int id, int money, byte moneyType, int quantity) {
        try {
            if (id < 0 || id >= pl.inventory.itemsBag.size()) {
                return;
            }
            Item itemBag = pl.inventory.itemsBag.get(id);
            if (!canConsignHere(pl, itemBag)) {
                Service.gI().sendThongBao(pl, "Vật phẩm không thể kí gửi");
                openShopKyGui(pl);
                return;
            }
            Item it = ItemService.gI().copyItem(itemBag);
            boolean kyGuiNgoc = it.getOptionById(87) != null; // dòng "Ký gửi ngọc": không giao dịch vẫn ký gửi được, chỉ bán bằng ngọc
            int tid = it.template.id;
            if (KY_GUI_VANG.contains(tid) && moneyType != 0) { // King Furry: Kẹo bàn tay, đồ làm thiệp 20/11 ký gửi vàng
                Service.gI().sendThongBao(pl, it.template.name + " chỉ ký gửi bằng vàng");
                openShopKyGui(pl);
                return;
            }
            if ((tid >= 702 && tid <= 708) || tid == 1377 || tid == 1366) { // Bí ngô, Thiệp chúc đặc biệt, Que tre: ký gửi ngọc
                kyGuiNgoc = true;
            }
            if (kyGuiNgoc && moneyType != 1) {
                Service.gI().sendThongBao(pl, "Vật phẩm này chỉ ký gửi bằng ngọc");
                openShopKyGui(pl);
                return;
            }
            for (Item.ItemOption daubuoi : it.itemOptions) {
                if (daubuoi.optionTemplate.id == 30 && !kyGuiNgoc && !EVENT_CONSIGN.contains(tid)) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không thể kí gửi");
                    openShopKyGui(pl);
                    return;
                }
            }
            if (money <= 0 || quantity <= 0 || quantity > it.quantity) {
                openShopKyGui(pl);
                return;
            }

            if (quantity > 999) {
                Service.gI().sendThongBao(pl, "Ký gửi tối đa x999");
                openShopKyGui(pl);
                return;
            }
            if (money > 2_000_000_000) {
                Service.gI().sendThongBao(pl, "Không thể ký gửi quá 2.000.000.000");
                openShopKyGui(pl);
                return;
            }
            if (moneyType != 0 && moneyType != 1) {
                Service.gI().sendThongBao(pl, "Có lỗi xảy ra");
                openShopKyGui(pl);
                return;
            }
            if (!SubThoiVang(pl, 1)) {
                Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán");
                return;
            }
            if (!pl.inventory.itemsBag.contains(itemBag)) {
                // stack thỏi vàng vừa bị trừ phí chính là vật phẩm đem gửi
                InventoryService.gI().sendItemBags(pl);
                openShopKyGui(pl);
                return;
            }
            if (quantity > itemBag.quantity) {
                quantity = itemBag.quantity;
            }
            switch (moneyType) {
                case 0:// vàng
                    {
                        InventoryService.gI().subQuantityItemsBag(pl, itemBag, quantity);
                        ConsignShopManager.gI().listItem.add(new ConsignItem(getMaxId() + 1, it.template.id, (int) pl.id, getTabKiGui(it), money, -1, quantity, (byte) 0, it.itemOptions, false));
                        InventoryService.gI().sendItemBags(pl);
                        openShopKyGui(pl);
                        Service.gI().sendMoney(pl);
                        Service.gI().sendThongBao(pl, "Đăng bán thành công");
                        ConsignShopManager.gI().save();
                    }
                    break;
                case 1:// Ngọc Xanh
                    {
                        InventoryService.gI().subQuantityItemsBag(pl, itemBag, quantity);
                        ConsignShopManager.gI().listItem.add(new ConsignItem(getMaxId() + 1, it.template.id, (int) pl.id, getTabKiGui(it), -1, money, quantity, (byte) 0, it.itemOptions, false));
                        InventoryService.gI().sendItemBags(pl);
                        openShopKyGui(pl);
                        Service.gI().sendMoney(pl);
                        Service.gI().sendThongBao(pl, "Đăng bán thành công");
                        ConsignShopManager.gI().save();
                    }

                    break;
                default:
                    Service.gI().sendThongBao(pl, "Có lỗi xảy ra");
                    openShopKyGui(pl);
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void openShopKyGui(Player pl) {
        if (pl.getSession() == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(2);
            msg.writer().writeByte(5);
            for (byte i = 0; i < 5; i++) {
                if (i == 4) {
                    msg.writer().writeUTF(tabName(pl, i));
                    msg.writer().writeByte(0);
                    msg.writer().writeByte(getItemCanKiGui(pl).size());
                    for (int j = 0; j < getItemCanKiGui(pl).size(); j++) {
                        ConsignItem itk = getItemCanKiGui(pl).get(j);
                        if (itk == null) {
                            continue;
                        }
                        Item it = ItemService.gI().createNewItem(itk.itemId);
                        it.itemOptions.clear();
                        if (itk.options.isEmpty()) {
                            it.itemOptions.add(new ItemOption(73, 0));
                        } else {
                            it.itemOptions.addAll(nro.models.item.Item.ItemOption.copyAll(itk.options));
                    it.itemOptions.removeIf(o -> o == null || o.optionTemplate == null); // dòng chỉ số lỗi làm hỏng cả gói
                        }
                        ItemService.addFixedOps(it); // món ký gửi cũ cũng hiện dòng cố định
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(itk.id);
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        if (getItemBuy(pl, itk.id) == null) {
                            msg.writer().writeByte(0); // buy type
                        } else if (itk.isBuy) {
                            msg.writer().writeByte(2);
                        } else {
                            msg.writer().writeByte(1);
                        }
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(1); // isMe
                        nro.models.item.Item.displayOrder(it.itemOptions);
                        msg.writeOptionCount(it.itemOptions.size(), itk.itemId);
                        for (int a = 0; a < it.itemOptions.size(); a++) {
                            msg.writeItemOption(it.itemOptions.get(a).optionTemplate.id, it.itemOptions.get(a).param);
                        }
                        msg.writeDescOption(itk.itemId); // client J2ME: thêm dòng mô tả item
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                        writeSeller(msg, pl, itk);
                    }
                } else {
                    List<ConsignItem> items = getItemKyGui(pl, i);
                    List<ConsignItem> itemsSend = getItemKyGui2(pl, i, (byte) 0, (byte) 20);
                    msg.writer().writeUTF(tabName(pl, i));
                    byte tab = (byte) (items.size() / 20 > 0 ? (items.size() / 20) + 1 : 1);
                    msg.writer().writeByte(tab); // max page
                    msg.writer().writeByte(itemsSend.size());
                    for (int j = 0; j < itemsSend.size(); j++) {
                        ConsignItem itk = itemsSend.get(j);
                        Item it = ItemService.gI().createNewItem(itk.itemId);
                        it.itemOptions.clear();
                        if (itk.options.isEmpty()) {
                            it.itemOptions.add(new ItemOption(73, 0));
                        } else {
                            it.itemOptions.addAll(nro.models.item.Item.ItemOption.copyAll(itk.options));
                    it.itemOptions.removeIf(o -> o == null || o.optionTemplate == null); // dòng chỉ số lỗi làm hỏng cả gói
                        }
                        ItemService.addFixedOps(it); // món ký gửi cũ cũng hiện dòng cố định
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(itk.id);
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        msg.writer().writeByte(0); // buy type
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe     
                        nro.models.item.Item.displayOrder(it.itemOptions);
                        msg.writeOptionCount(it.itemOptions.size(), itk.itemId);
                        for (int a = 0; a < it.itemOptions.size(); a++) {
                            msg.writeItemOption(it.itemOptions.get(a).optionTemplate.id, it.itemOptions.get(a).param);
                        }
                        msg.writeDescOption(itk.itemId); // client J2ME: thêm dòng mô tả item
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                        writeSeller(msg, pl, itk);
                    }
                }
            }
            pl.sendMessage(msg);
        } catch (Exception e) {
            nro.models.utils.Logger.logException(ConsignShopService.class, e, "Lỗi mở cửa hàng ký gửi");
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }
}
