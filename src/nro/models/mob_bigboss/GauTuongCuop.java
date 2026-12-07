package nro.models.mob_bigboss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import nro.models.mob.Mob;
import nro.models.network.Message;
import nro.models.player.Player;
import nro.models.services.Service;
import nro.models.utils.Util;

public class GauTuongCuop extends Mob {

    private long lastAttackTime;
    private final Map<Player, Long> damageMap = new HashMap<>();
    private final long endTime = System.currentTimeMillis() + nro.models.clan.ClanConfig.bossMinutes * 60_000L;
    private Player lastHitter;
    private boolean expired, finished;
    /** Bang chủ gọi ở Giu-ma Đầu Bò: có giới hạn giờ, chết / hết giờ thì gỡ khỏi khu. */
    public boolean summoned;

    public GauTuongCuop(Mob mob) {
        super(mob);
        this.zone = mob.zone;
        this.name = "Gấu Tướng Cướp";
        this.type = 5;
    }

    @Override
    public void update() {
        if (!this.isDie()) {
            if (summoned && System.currentTimeMillis() > endTime) { // hết giờ khiêu chiến: boss bỏ đi, không có thưởng
                expired = true;
                this.point.sethp(0);
                for (Player p : this.zone.getPlayers()) {
                    Service.gI().sendThongBao(p, "Hết giờ khiêu chiến, Gấu Tướng Cướp đã bỏ đi!");
                }
                this.setDie();
                return;
            }
            this.attack();
        }
    }

    @Override
    public void attack() {
        if (!isDie() && !effectSkill.isHaveEffectSkill() && Util.canDoWithTime(lastAttackTime, 300)) {
            List<Player> playersInZone = this.zone.getNotBosses();
            if (playersInZone.isEmpty()) {
                return;
            }

            int action = Util.nextInt(11, 15);
            List<Player> targets = new ArrayList<>();

            for (Player p : playersInZone) {
                int dist = Util.getDistance(p, this);
                if ((action == 11 && dist < 50)
                        || (action == 12 && dist < 100)
                        || ((action == 13 || action == 14) && dist < 150)
                        || (action == 15 && dist < 200)) {
                    targets.add(p);
                }
            }

            if (targets.isEmpty()) {
                targets.add(playersInZone.get(Util.nextInt(playersInZone.size())));
                action = 10;
            }

            Message msg = null;
            try {
                msg = new Message(102);
                msg.writer().writeByte(action);
                msg.writer().writeByte(this.id);

                if (action == 10 || action == 21) {
                    Player pl = targets.get(0);
                    this.location.x = pl.location.x + Util.nextInt(-10, 10);
                    this.location.y = pl.location.y;
                    msg.writer().writeShort(this.location.x);
                    msg.writer().writeShort(this.location.y);
                } else {
                    msg.writer().writeByte(targets.size());
                    int dir = 0;
                    for (Player pl : targets) {
                        long dame = pl.injured(null, this.getDameAttack(), false, true);
                        msg.writer().writeInt((int) pl.id);
                        msg.writer().writeInt((int) Math.min(Integer.MAX_VALUE, dame));
                        dir = pl.location.x < this.location.x ? -1 : 1;
                    }
                    msg.writer().writeByte(dir);
                }

                Service.gI().sendMessAllPlayerInMap(this.zone, msg);
                lastAttackTime = System.currentTimeMillis();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    @Override
    public void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        damage = Math.max((long) (damage * 0.05), 1);

        Player credit = plAtt instanceof nro.models.player.Pet pet && pet.master != null ? pet.master : plAtt; // sát thương của đệ tính cho sư phụ
        if (credit != null) {
            damageMap.put(credit, damageMap.getOrDefault(credit, 0L) + damage);
            lastHitter = credit;
        }

        super.injured(plAtt, damage, dieWhenHpFull);
    }

    @Override
    public void setDie() {
        if (!finished) { // không dựa vào isDie(): bị đánh chết thì máu đã về 0 trước khi tới đây
            finished = true;
            Message msg = null;
            try {
                msg = new Message(-30);
                msg.writer().writeByte(-1);
                msg.writer().writeByte(1);
                msg.writer().writeByte(this.id);
                Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }

            if (!expired) {
                rewardContributors();
            }

            damageMap.clear();
            if (summoned) {
                this.zone.mobs.remove(this);
            }
        }

        super.setDie();
    }

    public int getDameAttack() {
        return (int) Math.min(Integer.MAX_VALUE, nro.models.clan.ClanConfig.bossDame);
    }

    /** Thưởng như Dũng Phạm: xếp hạng theo sát thương, top 1-5 / 6-10 / 11 trở lên, người đánh cuối thêm thưởng. Capsule vào bang của người đó. */
    private void rewardContributors() {
        if (damageMap.isEmpty()) {
            return;
        }
        List<Map.Entry<Player, Long>> rank = new ArrayList<>(damageMap.entrySet());
        rank.sort(Map.Entry.<Player, Long>comparingByValue(Collections.reverseOrder()));
        for (int i = 0; i < rank.size(); i++) {
            Player player = rank.get(i).getKey();
            if (player == null || player.clan == null) {
                continue;
            }
            int capsule = i < 5 ? nro.models.clan.ClanConfig.bossTop5 : i < 10 ? nro.models.clan.ClanConfig.bossTop10 : nro.models.clan.ClanConfig.bossRest;
            String note = "Top " + (i + 1) + " đánh boss: +" + capsule + " Capsule Bang";
            if (player == lastHitter) {
                capsule += nro.models.clan.ClanConfig.bossLast;
                note += ", đánh cuối +" + nro.models.clan.ClanConfig.bossLast;
            }
            give(player, capsule);
            Service.gI().sendThongBao(player, note + "!");
        }
    }

    private static void give(Player player, int capsule) {
        if (capsule <= 0) {
            return;
        }
        player.lastClanCheckIn = System.currentTimeMillis();
        player.clan.capsuleClan += capsule;
        for (ClanMember cm : player.clan.getMembers()) {
            if (cm.id == player.id) {
                cm.memberPoint += capsule;
                cm.clanPoint += capsule;
                break;
            }
        }
    }
}
