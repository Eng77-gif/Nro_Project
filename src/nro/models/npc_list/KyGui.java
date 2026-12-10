package nro.models.npc_list;

import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.map.service.NpcService;
import nro.models.shop_ky_gui.ConsignShopService;

public class KyGui extends Npc {

    public KyGui(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    private boolean event() {
        return tempId == nro.models.consts.ConstNpc.KY_GUI_SU_KIEN;
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            createOtherMenu(player, 0, event()
                    ? "Chợ đồ sự kiện: người chơi ký gửi, mua bán nguyên liệu sự kiện với nhau."
                    : "Cửa hàng chúng tôi chuyên mua bán hàng hiệu, hàng độc, cảm ơn bạn đã ghé thăm.",
                    "Hướng\ndẫn\nthêm", "Mua bán\nKý gửi", "Từ chối");
        }
    }

    @Override
    public void confirmMenu(Player pl, int select) {
        if (canOpenNpc(pl)) {
            switch (select) {
                case 0 ->
                    NpcService.gI().createTutorial(pl, tempId, avartar,
                            "Cửa hàng chuyên nhận ký gửi mua bán vật phẩm\bPhí đăng 1 ngọc mỗi tin (ngọc hồng trước, hết thì ngọc xanh)\bTin vàng: người mua trả vàng, người bán nhận vàng\bTin ngọc: người mua trả ngọc xanh, người bán nhận ngọc hồng\bNhận tiền trừ 5%. Đưa tin lên trang đầu: 5 ngọc xanh\bMột người bán, vạn người mua, mại dô, mại dô");
                case 1 -> {
                    pl.kyGuiEvent = event();
                    ConsignShopService.gI().openShopKyGui(pl);
                }
            }
        }
    }
}
