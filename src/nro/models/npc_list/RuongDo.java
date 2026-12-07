package nro.models.npc_list;
import nro.models.consts.ConstNpc;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.services.InventoryService;

public class RuongDo extends Npc {

    public RuongDo(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (this.mapId == 153) { // Lãnh địa Bang Hội: rương bang chỉ chứa biểu tượng bang
                if (player.clan == null) {
                    this.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cậu cần vào bang hội mới dùng được rương bang.", "Đóng");
                } else {
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Rương bang hội chỉ chứa biểu tượng bang.", "Rương\nbang hội", "Cất\nbiểu tượng", "Đóng");
                }
                return;
            }
            player.collectionOpen = false; // về lại rương đồ thường
            InventoryService.gI().sendItemBox(player);
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player) && this.mapId == 153 && player.clan != null && player.idMark.getIndexMenu() == ConstNpc.BASE_MENU) {
            if (select == 0) {
                Panchy.openBox(player);
            } else if (select == 1) {
                Panchy.openPut(player);
            }
        }
    }
}
