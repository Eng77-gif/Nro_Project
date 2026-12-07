package nro.models.boss.bang_hoi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.boss.Boss_Manager.OtherBossManager;
import static nro.models.consts.BossType.PHOBAN;
import nro.models.clan.Clan;
import nro.models.clan.ClanConfig;
import nro.models.clan.ClanMember;
import nro.models.consts.BossStatus;
import nro.models.consts.ConstPlayer;
import nro.models.map.ItemMap;
import nro.models.map.Zone;
import nro.models.map.service.ChangeMapService;
import nro.models.mob_bigboss.GauTuongCuop;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.server.Client;
import nro.models.services.ClanService;
import nro.models.services.ItemTimeService;
import nro.models.services.Service;
import nro.models.skill.Skill;
import nro.models.utils.Util;

/**
 * Boss bang hội (Giu-ma Đầu Bò > Khiêu chiến Boss): bang chủ gọi, cả bang cùng đánh, hết giờ thì bỏ đi.
 * Góc màn hình hiện "Hạ Boss Bang Hội [lần thứ N]" + máu boss + top 5 sát thương.
 */
public class ClanBoss extends Boss {

    private static final byte TEXT_TIME = 6, TEXT_RANK = 7, RANK_LINES = 6; // id 7..12: máu boss + top 5

    private final Clan bang;
    private final int lan;
    private final ClanConfig.BossCfg cfg;
    private final int x;
    private final long endTime;
    private final Map<Player, Long> damage = new HashMap<>();
    private final Set<Player> shown = new HashSet<>();
    private Player lastHitter, pending;
    private long pendingBefore, lastHud;
    private List<String> lastLines = List.of();
    private boolean done;

    public ClanBoss(Zone zone, Clan bang, int lan, int x) throws Exception {
        this(zone, bang, lan, x, Math.min(lan - 1, ClanConfig.bosses.length - 1));
    }

    private ClanBoss(Zone zone, Clan bang, int lan, int x, int idx) throws Exception {
        super(PHOBAN, -930 - idx, data(ClanConfig.boss(idx), zone));
        this.zone = zone;
        this.bang = bang;
        this.lan = lan;
        this.cfg = ClanConfig.boss(idx);
        this.x = x;
        this.endTime = System.currentTimeMillis() + ClanConfig.bossMinutes * 60_000L;
        bang.clanBoss = this;
        this.changeStatus(BossStatus.RESPAWN);
    }

    private static BossData data(ClanConfig.BossCfg c, Zone zone) {
        return new BossData(c.name, ConstPlayer.XAYDA,
                new short[]{(short) c.head, (short) c.body, (short) c.leg, -1, -1, -1},
                c.dame, new long[]{c.hp}, new int[]{zone.map.mapId},
                new int[][]{{Skill.KAMEJOKO, 7, 3000}, {Skill.MASENKO, 7, 1500}, {Skill.GALICK, 7, 1000}, {Skill.DRAGON, 7, 1000}},
                new String[]{}, new String[]{"|-1|Bang hội các ngươi chỉ có thế thôi sao?", "|-1|Hãy xem sức mạnh của ta!"},
                new String[]{"|-1|Ta sẽ quay lại!"}, 0);
    }

    public boolean alive() {
        return !done;
    }

    @Override
    public void joinMap() {
        ChangeMapService.gI().changeMap(this, this.zone, x, this.zone.map.yPhysicInTop(x, 100));
        this.changeStatus(BossStatus.CHAT_S);
        hud(true);
    }

    @Override
    public void autoLeaveMap() {
        if (done) {
            return;
        }
        if (System.currentTimeMillis() > endTime) {
            for (Player p : new ArrayList<>(this.zone.getPlayers())) {
                Service.gI().sendThongBao(p, "Hết giờ khiêu chiến, " + this.name + " đã bỏ đi!");
            }
            finish(false);
            this.changeStatus(BossStatus.LEAVE_MAP);
            return;
        }
        hud(false);
    }

    @Override
    public void leaveMap() {
        finish(false);
        ChangeMapService.gI().exitMap(this);
        this.changeStatus(BossStatus.REST);
        OtherBossManager.gI().removeBoss(this);
        this.dispose();
    }

    @Override
    public synchronized long injured(Player plAtt, long dmg, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        pending = plAtt instanceof Pet pet && pet.master != null ? pet.master : plAtt; // sát thương của đệ tính cho sư phụ
        pendingBefore = this.nPoint.hp;
        long r = super.injured(plAtt, dmg, piercing, isMobAttack);
        credit();
        return r;
    }

    /** Ghi sát thương của cú đánh đang xử lý (gọi cả trong die(): boss chết ngay giữa injured). */
    private void credit() {
        if (pending != null && !done) {
            long d = pendingBefore - Math.max(0, this.nPoint.hp);
            if (d > 0) {
                damage.merge(pending, d, Long::sum);
                lastHitter = pending;
            }
        }
        pending = null;
    }

    @Override
    public void die(Player plKill) {
        credit();
        finish(true);
        super.die(plKill);
    }

    @Override
    public void reward(Player plKill) {
        super.reward(plKill);
        if (cfg.ct > 0 && Util.isTrue(cfg.ctRate, 100)) {
            drop(plKill, cfg.ct);
        }
        for (int id : cfg.items) {
            drop(plKill, id);
        }
    }

    private void drop(Player plKill, int itemId) {
        int dx = this.location.x + Util.nextInt(-30, 30);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, itemId, 1, dx, this.zone.map.yPhysicInTop(dx, this.location.y - 24), plKill.id));
    }

    /** Kết thúc 1 lần: killed = bị hạ (chia thưởng), không thì hết giờ (không thưởng). Gỡ chữ trên màn hình. */
    private synchronized void finish(boolean killed) {
        if (done) {
            return;
        }
        done = true;
        if (bang.clanBoss == this) {
            bang.clanBoss = null;
        }
        for (Player p : shown) {
            clearHud(p);
        }
        shown.clear();
        if (!killed) {
            return;
        }
        GauTuongCuop.rewardRank(damage, lastHitter); // capsule bang theo top sát thương
        int exp = ClanConfig.bossClanExp;
        if (exp > 0) {
            for (Player p : damage.keySet()) {
                if (p.clan != bang) {
                    continue;
                }
                for (ClanMember cm : bang.getMembers()) {
                    if (cm.id == p.id) {
                        cm.clanPoint += exp;
                        Service.gI().sendThongBao(p, "Hạ " + this.name + ": +" + exp + " điểm bang hội!");
                        break;
                    }
                }
            }
        }
        for (ClanMember cm : bang.getMembers()) {
            Player pl = Client.gI().getPlayer(cm.id);
            if (pl != null) {
                ClanService.gI().sendMyClan(pl);
            }
        }
    }

    private synchronized void hud(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastHud < 2000) {
            return;
        }
        lastHud = now;
        int sec = (int) Math.max(1, (endTime - now) / 1000);
        List<String> lines = new ArrayList<>();
        lines.add(this.name + ": " + Util.numberToMoney(Math.max(0, this.nPoint.hp)));
        damage.entrySet().stream().sorted(Map.Entry.<Player, Long>comparingByValue().reversed()).limit(RANK_LINES - 1)
                .forEach(e -> lines.add((lines.size()) + ". " + e.getKey().name + ": " + Util.numberToMoney(e.getValue())));
        boolean changed = !lines.equals(lastLines);
        lastLines = lines;
        List<Player> here = new ArrayList<>(this.zone.getPlayers());
        for (Player p : here) {
            boolean first = shown.add(p);
            if (first) {
                ItemTimeService.gI().sendTextTime(p, TEXT_TIME, "Hạ Boss Bang Hội [lần thứ " + lan + "] thời gian: ", sec);
            }
            if (first || changed) {
                for (int i = 0; i < RANK_LINES; i++) {
                    if (i < lines.size()) {
                        ItemTimeService.gI().sendTextTime(p, (byte) (TEXT_RANK + i), lines.get(i) + " ", sec);
                    } else {
                        ItemTimeService.gI().removeTextTime(p, (byte) (TEXT_RANK + i));
                    }
                }
            }
        }
        shown.removeIf(p -> {
            if (!here.contains(p)) {
                clearHud(p);
                return true;
            }
            return false;
        });
    }

    private static void clearHud(Player p) {
        ItemTimeService.gI().removeTextTime(p, TEXT_TIME);
        for (int i = 0; i < RANK_LINES; i++) {
            ItemTimeService.gI().removeTextTime(p, (byte) (TEXT_RANK + i));
        }
    }
}
