package nro.models.player_badges;

import nro.models.player.Player;

/**
 *
 * @author Việt
 * 
 */

public class BadgesService {

    public static final int PERFECT_EFFECT = 517; // danh hiệu lưu theo mã hiệu ứng (data_badges.idEffect), Đợt 96 đổi 302 -> 517
    public static final int[] XEN_PETS = {2037, 2036, 2038};

    /**
     * Thêm danh hiệu (hoặc gia hạn nếu đã có) rồi bật nó lên. days <= 0 là vĩnh viễn.
     */
    /** Có danh hiệu Fan cứng (hiệu ứng 228) còn hạn. */
    public static boolean hasFanCung(Player pl) {
        if (pl.dataBadges != null) {
            for (BadgesData d : pl.dataBadges) {
                if (d.idBadGes == 228 && d.timeofUseBadges > System.currentTimeMillis()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void giveBadge(Player player, int idEffect, int days) {
        giveBadge(player, idEffect, days, false);
    }

    /** stack = true: cộng dồn ngày vào hạn còn lại (nạp web nhiều lần), false: lấy hạn xa hơn. */
    public static void giveBadge(Player player, int idEffect, int days, boolean stack) {
        if (player.dataBadges == null) {
            return;
        }
        BadgesData owned = null;
        for (BadgesData d : player.dataBadges) {
            if (d.idBadGes == idEffect) {
                owned = d;
            }
        }
        long from = stack && owned != null ? Math.max(System.currentTimeMillis(), owned.timeofUseBadges) : System.currentTimeMillis();
        long until = days <= 0 || from >= Long.MAX_VALUE / 4 ? Long.MAX_VALUE / 2 : from + days * 24L * 60 * 60 * 1000;
        if (owned == null) {
            owned = new BadgesData(player, idEffect, 0);
            player.dataBadges.add(owned);
        }
        owned.timeofUseBadges = Math.max(owned.timeofUseBadges, until);
        turnOnBadges(player, idEffect);
        player.nPoint.calPoint();
    }

    private static boolean isPermanent(nro.models.item.Item it) {
        for (nro.models.item.Item.ItemOption io : it.itemOptions) {
            if (io.optionTemplate.id == 93) {
                return false; // còn hạn sử dụng => không phải vĩnh viễn
            }
        }
        return true;
    }

    /**
     * Danh hiệu Perfect: sở hữu đủ 3 Pet Xên (con, hoàn thiện, Max) vĩnh viễn ở hành trang, rương hoặc trên người.
     */
    public static void checkPerfect(Player player) {
        if (player == null || player.inventory == null || player.dataBadges == null) {
            return;
        }
        for (BadgesData d : player.dataBadges) {
            if (d.idBadGes == PERFECT_EFFECT) {
                return;
            }
        }
        java.util.Set<Integer> found = new java.util.HashSet<>();
        for (java.util.List<nro.models.item.Item> list : java.util.List.of(player.inventory.itemsBag, player.inventory.itemsBox, player.inventory.itemsBody)) {
            for (nro.models.item.Item it : list) {
                if (it != null && it.isNotNullItem() && isPermanent(it)) {
                    for (int id : XEN_PETS) {
                        if (it.template.id == id) {
                            found.add(id);
                        }
                    }
                }
            }
        }
        if (found.size() == XEN_PETS.length) {
            int on = -1;
            for (BadgesData d : player.dataBadges) {
                if (d.isUse) {
                    on = d.idBadGes;
                }
            }
            giveBadge(player, PERFECT_EFFECT, 0);
            if (on != -1) {
                turnOnBadges(player, on); // giữ danh hiệu đang dùng, Perfect chỉ được thêm vào bộ sưu tập
            }
            nro.models.services.Service.gI().sendThongBao(player, "Sở hữu đủ 3 Pet Xên vĩnh viễn: nhận danh hiệu Perfect");
        }
    }

    public static void turnOnBadges(Player player, int id) {
        if (player.dataBadges != null) {
            for (BadgesData data : player.dataBadges) {
                if (data.idBadGes == id) {
                    data.isUse = true;
                } else {
                    data.isUse = false;
                }
            }
        }
    }

}
