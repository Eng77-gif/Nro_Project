package nro.models.npc_list;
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
            if (this.mapId == 153) { // Lãnh địa Bang Hội: rương bang hội, chỉ chứa biểu tượng bang
                if (player.clan == null) {
                    nro.models.services.Service.gI().sendThongBao(player, "Cậu cần vào bang hội mới dùng được rương bang.");
                } else {
                    Panchy.openBox(player);
                }
                return;
            }
            player.collectionOpen = false; // về lại rương đồ thường
            player.clanBoxOpen = false;
            InventoryService.gI().sendItemBox(player);
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {

        }
    }
}
