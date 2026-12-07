package nro.models.npc_list;

import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import nro.models.consts.ConstNpc;
import nro.models.map.Zone;
import nro.models.boss.bang_hoi.ClanBoss;
import nro.models.clan.ClanConfig;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.server.Client;
import nro.models.services.ClanService;
import nro.models.services.Service;
import nro.models.shop.ShopService;
import nro.models.utils.Util;
import org.json.simple.JSONArray;

/**
 *
 * @author Việt
 *
 */
public class GiuMaDauBo extends Npc {

    public GiuMaDauBo(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            this.createOtherMenu(player, ConstNpc.BASE_MENU, "Ngươi đang muốn tìm mảnh vỡ và mảnh hồn bông tai Porata trong truyền thuyết, ta sẽ đưa ngươi đến đó ?",
                    "Khiêu chiến\nBoss", "Điểm danh\n+" + ClanConfig.checkin + " Capsule\nBang", "OK", "Cửa Hàng\nBang hội", "Đóng");
        }
    }

    private static final int MENU_BOSS = 9531;

    /** Lần gọi boss tiếp theo của bang hôm nay (0 = lần 1). */
    private static int usesToday(Clan clan) {
        long today = java.time.LocalDate.now().toEpochDay();
        if (clan.bossDay != today) { // shortcut: lượt trong ngày chỉ giữ trong bộ nhớ, khởi động lại server thì tính lại từ đầu
            clan.bossDay = today;
            clan.bossUses = 0;
        }
        return clan.bossUses;
    }

    /** Thông tin boss bang như bản chính thức; số liệu lấy từ Panel > Bang hội > Cài đặt bang hội. */
    private void openBossInfo(Player player) {
        StringBuilder say = new StringBuilder("Mỗi ngày Bang hội sẽ được gọi boss " + ClanConfig.bossPerDay + " lần, chỉ bang chủ mới có thể gọi.");
        for (int i = 0; i < ClanConfig.bosses.length; i++) {
            ClanConfig.BossCfg c = ClanConfig.bosses[i];
            say.append("\nLần ").append(i + 1).append(": ").append(c.name).append(" (").append(Util.numberToMoney(c.hp)).append(" HP) - ")
                    .append(c.gem > 0 ? Util.numberToMoney(c.gem) + " ngọc" : "miễn phí");
        }
        say.append("\nThời gian ").append(ClanConfig.bossMinutes).append(" phút, hết giờ boss sẽ bỏ đi.")
                .append("\nMở vào ").append(ClanConfig.dayNames()).append(" hàng tuần.")
                .append("\nPhần thưởng: đồ đặc biệt, cải trang của boss").append(ClanConfig.bossCtDays > 0 ? " (hạn " + ClanConfig.bossCtDays + " ngày)" : "").append(", ").append(ClanConfig.bossClanExp).append(" điểm bang hội, Capsule bang (top 5 +")
                .append(ClanConfig.bossTop5).append(", top 10 +").append(ClanConfig.bossTop10).append(", còn lại +").append(ClanConfig.bossRest)
                .append(", đánh cuối +").append(ClanConfig.bossLast).append(").");
        String btn = "Đã hết lượt";
        if (player.clan != null) {
            int uses = usesToday(player.clan);
            if (uses < ClanConfig.bossPerDay) {
                ClanConfig.BossCfg c = ClanConfig.boss(uses);
                btn = "Gọi boss\nlần " + (uses + 1) + "\n" + (c.gem > 0 ? Util.numberToMoney(c.gem) + " ngọc" : "Miễn phí");
            }
        }
        this.createOtherMenu(player, MENU_BOSS, say.toString(), btn, "Đóng");
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.getIndexMenu() == MENU_BOSS) {
                if (select == 0) {
                    summonBoss(player);
                }
                return;
            }
            switch (select) {
                case 0 -> openBossInfo(player);
                case 1 -> {
                    if (player.clan == null) {
                        Service.gI().sendThongBao(player, "Bạn cần gia nhập bang hội để điểm danh.");
                    } else if (player.event.luotNhanCapsuleBang == 0) {
                        Service.gI().sendThongBao(player, "Bạn đã nhận Capsule Bang hôm nay rồi.");
                    } else {
                        player.lastClanCheckIn = System.currentTimeMillis();
                        player.clan.capsuleClan += ClanConfig.checkin;

                        for (ClanMember cm : player.clan.getMembers()) {
                            if (cm.id == player.id) {
                                cm.memberPoint += ClanConfig.checkin;
                                cm.clanPoint += ClanConfig.checkin;
                                break;
                            }
                        }
                        player.event.luotNhanCapsuleBang = 0;
                        JSONArray checkNhanQuaData = new JSONArray();
                        checkNhanQuaData.add(0);
                        Service.gI().sendThongBao(player, "Bạn đã điểm danh và nhận được " + ClanConfig.checkin + " Capsule Bang.");
                        for (ClanMember cm : player.clan.getMembers()) {
                            Player pl = Client.gI().getPlayer(cm.id);
                            if (pl != null) {
                                ClanService.gI().sendMyClan(pl);
                            }
                        }
                    }
                }

                case 2 -> {
                    if (player.nPoint.power < 40_000_000_000L) {
                        Service.gI().sendThongBao(player, "KHÔNG ĐỦ SỨC MẠNH");
                    } else {
                        player.type = 5;
                        player.maxTime = 5;
                        Service.gI().Transport(player);
                    }
                }
                case 3 -> {
                    ShopService.gI().opendShop(player, "SHOP_CLAN", false);
                }
                default -> {
                }
            }
        }
    }

    private void summonBoss(Player player) {
        Zone zone = player.zone;
        Clan clan = player.clan;
        if (zone == null) {
            return;
        }
        if (clan == null) {
            Service.gI().sendThongBao(player, "Bạn không có trong bang hội!");
            return;
        }
        if (!clan.isLeader(player)) {
            Service.gI().sendThongBao(player, "Chỉ bang chủ mới có quyền gọi Boss!");
            return;
        }
        if (!ClanConfig.bossOpenToday()) {
            Service.gI().sendThongBao(player, "Chỉ mở vào " + ClanConfig.dayNames() + " hàng tuần.");
            return;
        }
        ClanBoss live = clan.clanBoss;
        if (live != null && live.alive()) {
            Service.gI().sendThongBao(player, "Boss của bang đang xuất hiện, hãy hạ nó trước!");
            return;
        }
        for (Player b : zone.getBossesCopy()) {
            if (b instanceof ClanBoss cb && cb.alive()) {
                Service.gI().sendThongBao(player, "Khu này đang có boss bang khác, hãy đổi khu!");
                return;
            }
        }
        int uses = usesToday(clan);
        if (uses >= ClanConfig.bossPerDay) {
            Service.gI().sendThongBao(player, "Hôm nay bang đã gọi boss đủ " + ClanConfig.bossPerDay + " lần.");
            return;
        }
        long membersInZone = clan.membersInGame.stream()
                .filter(p -> p.zone != null && p.zone.equals(zone))
                .count();
        int need = ClanConfig.bossMinMembers;
        if (membersInZone < need) {
            Service.gI().sendThongBao(player, "Cần ít nhất " + need + " thành viên bang hội ở khu này!");
            return;
        }
        int gem = ClanConfig.boss(uses).gem;
        if (player.inventory.gem < gem) {
            Service.gI().sendThongBao(player, "Bạn không đủ ngọc, cần " + Util.numberToMoney(gem) + " ngọc.");
            return;
        }
        try {
            new ClanBoss(zone, clan, uses + 1, player.location.x + Util.nextInt(-60, 60)); // tự vào khu qua OtherBossManager
        } catch (Exception e) {
            Service.gI().sendThongBao(player, "Không gọi được boss, thử lại sau.");
            return;
        }
        player.inventory.gem -= gem;
        Service.gI().sendMoney(player);
        clan.bossUses = uses + 1;
        Service.gI().sendThongBao(player, ClanConfig.boss(uses).name + " đã xuất hiện! Có " + ClanConfig.bossMinutes + " phút để hạ nó.");
    }
}
