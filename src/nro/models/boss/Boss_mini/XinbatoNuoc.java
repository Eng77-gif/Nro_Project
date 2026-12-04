package nro.models.boss.Boss_mini;

import nro.models.boss.BossID;
import nro.models.boss.BossesData;
import nro.models.consts.ConstTaskBadges;
import nro.models.item.Item;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.Service;
import nro.models.task.BadgesTaskService;
import nro.models.utils.Util;

/**
 * Xinbatô (như video bản chính thức): bà lão đi lang thang các map, xin 99 Bình nước vì đường ống nước quê bị vỡ.
 * Dùng 99 Bình nước khi đứng cùng khu: nhận Sao pha lê (hiếm Cải trang Xên con), tính danh hiệu Nước Anh Bao.
 */
public class XinbatoNuoc extends SoiHecQuyn {

    public static final int BINH_NUOC = 456, CAN = 99;

    public XinbatoNuoc() throws Exception {
        super(BossID.XINBATO_NUOC, BossesData.XINBATO_NUOC);
    }

    @Override
    public void reward(Player plKill) {
        // không đánh được (injured = 0), không rơi đồ
    }

    /** Người chơi dùng Bình nước: true nếu đã xử lý (có Xinbatô cùng khu). */
    public static boolean give(Player pl, Item item) {
        XinbatoNuoc xin = null;
        for (Player b : pl.zone.getBosses()) {
            if (b instanceof XinbatoNuoc x && !b.isDie()) {
                xin = x;
            }
        }
        if (xin == null) {
            Service.gI().sendThongBao(pl, "Hãy tìm Xinbatô để đưa bình nước");
            return true;
        }
        if (item.quantity < CAN) {
            Service.gI().sendThongBao(pl, "Cần " + CAN + " Bình nước để đưa cho Xinbatô (đang có " + item.quantity + ")");
            return true;
        }
        if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
            Service.gI().sendThongBao(pl, "Hành trang không còn chỗ trống");
            return true;
        }
        InventoryService.gI().subQuantityItemsBag(pl, item, CAN);
        Item gift;
        if (Util.isTrue(5, 100)) { // hiếm: Cải trang Xên con 7 ngày
            gift = ItemService.gI().createNewItem((short) Util.nextInt(526, 528));
            gift.itemOptions.addAll(ItemService.gI().getListOptionItemShop(gift.template.id));
            gift.itemOptions.add(new Item.ItemOption(93, 7));
        } else { // Sao pha lê 441 - 447 như cho Sói ăn
            int r = Util.nextInt(0, 6);
            gift = ItemService.gI().createNewItem((short) (441 + r));
            gift.itemOptions.add(new Item.ItemOption(95 + r, (r == 3 || r == 4) ? 3 : 5));
        }
        InventoryService.gI().addItemBag(pl, gift);
        InventoryService.gI().sendItemBags(pl);
        BadgesTaskService.updateCountBagesTask(pl, ConstTaskBadges.NUOC_ANH_BAO, 1);
        Service.gI().chat(xin, "Cám ơn " + pl.name);
        Service.gI().chat(xin, "Bạn nhận được " + gift.template.name);
        xin.leaveMapNew();
        return true;
    }
}
