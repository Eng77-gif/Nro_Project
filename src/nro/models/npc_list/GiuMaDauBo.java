package nro.models.npc_list;

import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import nro.models.consts.ConstMob;
import nro.models.consts.ConstNpc;
import nro.models.map.Zone;
import nro.models.mob.Mob;
import nro.models.mob_bigboss.GauTuongCuop;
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
                    "Khiêu chiến\nBoss", "Điểm danh\n+" + nro.models.clan.ClanConfig.checkin + " Capsule\nBang", "OK", "Cửa Hàng\nBang hội", "Đóng");
        }
    }

    private static final int MENU_BOSS = 9531;

    /** Thông tin khiêu chiến boss bang như Dũng Phạm; số liệu lấy từ Panel > Bang hội > Cài đặt bang hội. */
    private void openBossInfo(Player player) {
        String say = "Thời gian khiêu chiến Boss là " + nro.models.clan.ClanConfig.bossMinutes + " phút."
                + "\nTop 5 đánh boss +" + nro.models.clan.ClanConfig.bossTop5 + " Capsule Bang"
                + "\nTop 10 đánh boss +" + nro.models.clan.ClanConfig.bossTop10 + " Capsule Bang"
                + "\nTop 11 trở lên +" + nro.models.clan.ClanConfig.bossRest + " Capsule Bang"
                + "\nNgười đánh Boss cuối cùng thưởng thêm " + nro.models.clan.ClanConfig.bossLast + " Capsule Bang"
                + "\nMở cửa vào ngày " + nro.models.clan.ClanConfig.dayNames() + " hàng tuần.";
        this.createOtherMenu(player, MENU_BOSS, say, "Miễn phí", "Đóng");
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
                        player.clan.capsuleClan += nro.models.clan.ClanConfig.checkin;

                        for (ClanMember cm : player.clan.getMembers()) {
                            if (cm.id == player.id) {
                                cm.memberPoint += nro.models.clan.ClanConfig.checkin;
                                cm.clanPoint += nro.models.clan.ClanConfig.checkin;
                                break;
                            }
                        }
                        player.event.luotNhanCapsuleBang = 0;
                        JSONArray checkNhanQuaData = new JSONArray();
                        checkNhanQuaData.add(0);
                        Service.gI().sendThongBao(player, "Bạn đã điểm danh và nhận được " + nro.models.clan.ClanConfig.checkin + " Capsule Bang.");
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
            Service.gI().sendThongBao(player, "Chỉ bang chủ mới có quyền khiêu chiến Boss!");
            return;
        }
        if (!nro.models.clan.ClanConfig.bossOpenToday()) {
            Service.gI().sendThongBao(player, "Chỉ mở cửa vào ngày " + nro.models.clan.ClanConfig.dayNames() + " hàng tuần.");
            return;
        }
        for (Mob m : zone.mobs) {
            if (m instanceof GauTuongCuop && !m.isDie()) {
                Service.gI().sendThongBao(player, "Boss đang xuất hiện ở khu này rồi!");
                return;
            }
        }
        long today = java.time.LocalDate.now().toEpochDay();
        if (clan.bossDay != today) { // shortcut: lượt trong ngày chỉ giữ trong bộ nhớ, khởi động lại server thì tính lại từ đầu
            clan.bossDay = today;
            clan.bossUses = 0;
        }
        if (clan.bossUses >= nro.models.clan.ClanConfig.bossPerDay) {
            Service.gI().sendThongBao(player, "Hôm nay bang đã hết lượt khiêu chiến Boss miễn phí.");
            return;
        }
        long membersInZone = clan.membersInGame.stream()
                .filter(p -> p.zone != null && p.zone.equals(zone))
                .count();
        int need = nro.models.clan.ClanConfig.bossMinMembers;
        if (membersInZone < need) {
            Service.gI().sendThongBao(player, "Cần ít nhất " + need + " thành viên bang hội ở khu này!");
            return;
        }
        clan.bossUses++;
        Mob mobBase = new Mob();
        mobBase.tempId = ConstMob.GAU_TUONG_CUOP;
        mobBase.level = 1;
        mobBase.id = zone.mobs.stream().mapToInt(m -> m.id).max().orElse(-1) + 1; // id riêng, không trùng quái sẵn có trong khu (client đánh quái theo id)
        mobBase.location = new nro.models.player.Location();
        mobBase.location.x = player.location.x + Util.nextInt(-30, 30);
        mobBase.location.y = player.location.y;
        mobBase.zone = zone;
        mobBase.point.setHpFull((int) Math.min(Integer.MAX_VALUE, nro.models.clan.ClanConfig.bossHp));
        mobBase.point.sethp(mobBase.point.getHpFull());
        mobBase.pDame = (byte) 50;
        mobBase.pTiemNang = 0;
        mobBase.setTiemNang();
        GauTuongCuop gauTuong = new GauTuongCuop(mobBase);
        gauTuong.summoned = true;
        zone.mobs.add(gauTuong);
        for (Player p : zone.getPlayers()) {
            Service.gI().loadMob(p, gauTuong);
        }
        Service.gI().sendThongBao(player, "Gấu Tướng Cướp đã xuất hiện! Có " + nro.models.clan.ClanConfig.bossMinutes + " phút để hạ nó.");
    }
}
