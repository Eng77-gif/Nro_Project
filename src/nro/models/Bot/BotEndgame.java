package nro.models.Bot;

import nro.models.item.Item;
import nro.models.map.Zone;
import nro.models.map.service.ChangeMapService;
import nro.models.map.service.MapService;
import nro.models.mob.Mob;
import nro.models.npc.MabuEgg;
import nro.models.player.Pet;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.Service;
import nro.models.utils.Util;

/**
 * Tài khoản bot chơi phần sau như người chơi: cho đệ đi đánh để lên, đánh Hirudegarn lúc 22h (trứng Mabư, bình hút năng lượng),
 * tích Kilis ở Sa mạc hoang vu rồi đổi đệ tử 2, mua bông tai cấp 1, nhặt mảnh vỡ ở Thánh địa và ghép bông tai cấp 2 / 3.
 * Ngọc chỉ kiếm qua nhiệm vụ hằng ngày nên chỗ cần ngọc bot trả bằng tiềm năng (GEM_TN tiềm năng / 1 ngọc).
 */
public class BotEndgame {

    static final int BT1 = 454, BT2 = 921, BT3 = 1884, MANH_BT = 933, MANH_BT3 = 1868, EGG = 568, JAR = 1852;
    static final int MAP_HIRU = 126, MAP_KILIS = 165;
    static final int[] MAP_THANH_DIA = {156, 157, 158, 159};
    static final long GEM_TN = 1_000_000L;

    /** Mỗi lượt BotQuest (15 giây): đệ, trứng, mua / ghép bông tai, đổi đệ 2. */
    static void step(Bot b) {
        pet(b);
        useEgg(b);
        buyBt1(b);
        combine(b, BT1, MANH_BT, 9_999, 99, BT2, 2);
        combine(b, BT2, MANH_BT3, 20_000, 200, BT3, 3);
        changePet(b);
        socket(b);
        samePlanetPet(b);
        buyPetGear(b);
        dressPet(b);
        useBoxes(b);
        mayDo(b);
        flag(b);
    }

    // ------------------------------------------------------------------ đời sống như người chơi
    /** Mặc đồ thừa trong hành trang cho đệ (ô đệ đang trống, đúng hành tinh của đệ), như người chơi mặc đồ cho đệ. */
    private static void dressPet(Bot b) {
        if (b.pet == null || b.pet.nPoint == null || b.pet.nPoint.power < 1_500_000 || b.pet.inventory == null) {
            return;
        }
        for (int i = 0; i < b.inventory.itemsBag.size(); i++) {
            Item it = b.inventory.itemsBag.get(i);
            if (it == null || !it.isNotNullItem() || it.template.type > 4 || (it.template.gender != b.pet.gender && it.template.gender != 3)
                    || it.template.strRequire > b.pet.nPoint.power) {
                continue;
            }
            int slot = it.template.type;
            Item cur = slot < b.pet.inventory.itemsBody.size() ? b.pet.inventory.itemsBody.get(slot) : null;
            if (cur == null || !cur.isNotNullItem()) {
                InventoryService.gI().itemBagToPetBody(b, i);
                return;
            }
        }
    }

    /** Giá "Đổi đệ tử" (401) ở Santa: mỗi lần dùng đổi đệ thường sang hành tinh kế tiếp, đệ làm lại từ đầu. */
    private static final int DOI_DE = 401, DOI_DE_GEM = 100;

    /**
     * Đệ thường khác hành tinh với chủ, còn yếu (dưới 1 tỷ sức mạnh): mua "Đổi đệ tử" ở Santa đổi tới khi cùng hành tinh, để đồ thừa
     * của chính bot (cùng hành tinh) mặc được cho đệ. Thu đồ của đệ về hành trang trước như người chơi.
     */
    private static void samePlanetPet(Bot b) {
        Pet p = b.pet;
        if (p == null || p.typePet != 0 || p.gender == b.gender || p.nPoint == null || p.nPoint.power >= 1_000_000_000L
                || b.fusion == null || b.fusion.typeFusion != nro.models.consts.ConstPlayer.NON_FUSION) {
            return;
        }
        int times = ((b.gender - p.gender) % 3 + 3) % 3; // mỗi lần +1 hành tinh
        long cost = (long) times * DOI_DE_GEM;
        if (times == 0 || b.inventory.gem < cost + 1_000) {
            return;
        }
        java.util.List<Item> body = p.inventory.itemsBody;
        for (int i = 0; i < body.size(); i++) {
            if (body.get(i) != null && body.get(i).isNotNullItem()) {
                if (InventoryService.gI().getCountEmptyBag(b) <= 0 || !InventoryService.gI().addItemBag(b, body.get(i))) {
                    return; // hành trang đầy: chưa thu được đồ của đệ thì chưa đổi
                }
                body.set(i, ItemService.gI().createItemNull());
            }
        }
        b.inventory.subGem(cost);
        nro.models.services.PetService.gI().changeNormalPet(b, b.gender);
        Service.gI().chat(b, "đổi đệ cùng hành tinh cho dễ mặc đồ");
    }

    private static final java.util.Map<Long, Long> nextGear = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Object GEAR_LOCK = new Object();

    /**
     * Đệ còn ô trang bị trống: mua của bot khác món đồ đúng hành tinh của đệ đang nằm thừa trong hành trang (bot kia không mặc được),
     * trả thỏi vàng theo giá chợ (BotTrade.unitPrice) như giao dịch giữa 2 người chơi. 10 - 20 phút thử 1 lần.
     */
    private static void buyPetGear(Bot b) {
        Pet p = b.pet;
        long now = System.currentTimeMillis();
        if (p == null || p.nPoint == null || p.inventory == null || now < nextGear.getOrDefault(b.id, 0L)
                || InventoryService.gI().getCountEmptyBag(b) <= 0 || nro.models.services_func.TransactionService.gI().check(b)) {
            return;
        }
        nextGear.put(b.id, now + Util.nextInt(10, 20) * 60_000L);
        java.util.Set<Integer> empty = new java.util.HashSet<>();
        for (int t = 0; t <= 4; t++) {
            Item cur = t < p.inventory.itemsBody.size() ? p.inventory.itemsBody.get(t) : null;
            if (cur == null || !cur.isNotNullItem()) {
                empty.add(t);
            }
        }
        if (empty.isEmpty()) {
            return;
        }
        synchronized (GEAR_LOCK) {
            for (Bot o : BotWorld.gI().bots()) {
                if (o == b || !o.accountBot || o.zone == null || nro.models.services_func.TransactionService.gI().check(o)) {
                    continue;
                }
                for (Item it : new java.util.ArrayList<>(o.inventory.itemsBag)) {
                    if (it == null || !it.isNotNullItem() || it.template.type > 4 || !empty.contains((int) it.template.type)
                            || (it.template.gender != p.gender && it.template.gender != 3) || it.template.strRequire > p.nPoint.power
                            || it.template.gender == o.gender || !BotTrade.tradeable(it)) {
                        continue; // chỉ mua đồ bot kia không mặc được (khác hành tinh của nó)
                    }
                    int price = (int) Math.max(1, Math.round(BotTrade.gI().unitPrice(it)));
                    Item tv = InventoryService.gI().findItemBag(b, 457);
                    if (tv == null || tv.quantity < price) {
                        continue;
                    }
                    InventoryService.gI().subQuantityItemsBag(b, tv, price);
                    InventoryService.gI().removeItemBag(o, it);
                    InventoryService.gI().addItemBag(b, it);
                    InventoryService.gI().addItemBag(o, ItemService.gI().createNewItem((short) 457, price));
                    Service.gI().chat(b, "mua được " + it.template.name + " cho đệ rồi");
                    return;
                }
            }
        }
    }

    private static java.util.Set<Integer> boxes;

    /** Mã các hộp quà / capsule / túi mù (item_box_reward); nạp 1 lần. */
    static synchronized java.util.Set<Integer> boxIds() {
        if (boxes == null) {
            java.util.Set<Integer> s = new java.util.HashSet<>();
            try (java.sql.Connection con = nro.models.data.LocalManager.getConnection(); java.sql.Statement st = con.createStatement();
                    java.sql.ResultSet rs = st.executeQuery("select distinct box_id from item_box_reward")) {
                while (rs.next()) {
                    s.add(rs.getInt(1));
                }
            } catch (Exception ignored) {
            }
            boxes = s;
        }
        return boxes;
    }

    /** Mở hộp quà / capsule / túi mù có trong hành trang (item_box_reward) như người chơi. */
    private static void useBoxes(Bot b) {
        boxIds();
        if (InventoryService.gI().getCountEmptyBag(b) < 3) {
            return;
        }
        for (int i = 0; i < b.inventory.itemsBag.size(); i++) {
            Item it = b.inventory.itemsBag.get(i);
            if (it != null && it.isNotNullItem() && boxes.contains((int) it.template.id)) {
                nro.models.services_func.UseItem.gI().botUseItem(b, i);
                return;
            }
        }
    }

    /** Mở liền tối đa max hộp quà (panel giao việc). */
    static void openBoxes(Bot b, int max) {
        for (int i = 0; i < max; i++) {
            int before = boxCount(b);
            useBoxes(b);
            if (before == 0 || boxCount(b) >= before) {
                return; // hết hộp / đầy hành trang
            }
        }
    }

    private static int boxCount(Bot b) {
        int n = 0;
        for (Item it : b.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && boxes != null && boxes.contains((int) it.template.id)) {
                n += it.quantity;
            }
        }
        return n;
    }

    /** Nhiệm vụ "Thu thập Capsule kì bí": mua máy dò (5 triệu vàng như cửa hàng) và bật để quái rơi capsule. */
    private static void mayDo(Bot b) {
        if (b.playerTask == null || b.playerTask.taskMain == null || b.playerTask.taskMain.id != 29 || b.playerTask.taskMain.index != 1
                || b.itemTime.isUseMayDo) {
            return;
        }
        Item md = InventoryService.gI().findItemBag(b, 379);
        if (md == null && b.inventory.gold >= 5_000_000 && InventoryService.gI().getCountEmptyBag(b) > 0) {
            b.inventory.gold -= 5_000_000;
            InventoryService.gI().addItemBag(b, ItemService.gI().createNewItem((short) 379));
            md = InventoryService.gI().findItemBag(b, 379);
        }
        if (md != null) {
            nro.models.services_func.UseItem.gI().botUseItem(b, InventoryService.gI().getIndexBag(b, md));
        }
    }

    /** Chat thế giới (tốn ngọc như người chơi, thiếu ngọc đổi tiềm năng); câu và nhịp do BotWorldChat lo. */
    static void worldChat(Bot b) {
        if (b.nPoint.power > 1_500_000 && (b.inventory.gem >= 5 || payGemTo(b, 5))) {
            BotWorldChat.tick(b);
        }
    }

    private static boolean payGemTo(Bot b, int n) {
        long need = (n - b.inventory.gem) * GEM_TN;
        if (b.nPoint.tiemNang < need) {
            return false;
        }
        b.nPoint.tiemNang -= need;
        b.inventory.gem = n;
        return true;
    }

    /** Thỉnh thoảng bật / tắt cờ (người chơi khác cờ có thể PK) khi đang luyện tập ngoài NRSD, như người chơi. */
    private static void flag(Bot b) {
        if (b.zone == null || MapService.gI().isMapBlackBallWar(b.zone.map.mapId) || !"Luyện tập".equals(b.activity) || !Util.isTrue(1, 100)) {
            return;
        }
        Service.gI().changeFlag(b, b.cFlag == 0 ? Util.nextInt(1, 7) : 0);
    }

    // ------------------------------------------------------------------ ép sao pha lê / ngọc rồng
    /** Đá / ngọc rồng ưu tiên theo món: áo quần chống chịu, găng và rada sức đánh, giày né đòn / KI (CombineSystem.getOptionDaPhaLe). */
    private static final int[][] SOCKET_PREF = {
        {20, 15, 441, 446}, // áo: ngọc 7 sao HP, ngọc 2 sao giảm sát thương, hút HP
        {20, 15, 441, 446}, // quần
        {16, 444, 445, 17}, // găng: ngọc 3 sao sức đánh, xuyên giáp
        {14, 19, 18, 442},  // giày: ngọc 1 sao né đòn, ngọc 6 sao KI
        {16, 447, 18, 19}}; // rada: sức đánh, tiềm năng

    /** Ép 1 viên mỗi lượt vào lỗ trống (lỗ 1 - 7) của đồ đang mặc, như người chơi ép ở Bà Hạt Mít (EpSaoTrangBi). */
    private static void socket(Bot b) {
        for (int slot = 0; slot < 5 && slot < b.inventory.itemsBody.size(); slot++) {
            Item eq = b.inventory.itemsBody.get(slot);
            if (eq == null || !eq.isNotNullItem() || !nro.models.combine.CombineSystem.isTrangBiPhaLeHoa(eq)) {
                continue;
            }
            Item.ItemOption st = eq.getOptionById(102), holes = eq.getOptionById(107);
            int star = st == null ? 0 : st.param;
            if (holes == null || star >= holes.param || star >= 7) {
                continue;
            }
            for (int id : SOCKET_PREF[slot]) {
                Item da = InventoryService.gI().findItemBag(b, id);
                if (da == null) {
                    continue;
                }
                int gem = nro.models.combine.CombineSystem.getGemEpSao(star);
                if (b.inventory.gem < gem) { // thiếu ngọc: đổi tiềm năng ra ngọc (GEM_TN)
                    if (b.nPoint.tiemNang < (gem - b.inventory.gem) * GEM_TN) {
                        return;
                    }
                    b.nPoint.tiemNang -= (gem - b.inventory.gem) * GEM_TN;
                    b.inventory.gem = gem;
                }
                b.combineNew.itemsCombine = new java.util.ArrayList<>(java.util.List.of(eq, da));
                b.combineNew.gemCombine = gem;
                nro.models.combine.EpSaoTrangBi.epSaoTrangBi(b);
                b.combineNew.itemsCombine.clear();
                Service.gI().point(b);
                return;
            }
        }
    }

    /** Hoạt động phần sau (BotWorld.switchActivity gọi trước khi chọn ngẫu nhiên). true nếu bot đã nhận việc. */
    static boolean pickActivity(Bot b) {
        if (!strong(b)) {
            return false;
        }
        if (java.time.LocalTime.now().getHour() == 22) { // Hirudegarn 22h - 23h (Tapion)
            Zone z = hirudegarn();
            if (z != null) {
                go(b, z, "Săn Hirudegarn", nro.models.consts.ConstMob.HIRUDEGARN);
                return true;
            }
        }
        Item jar = InventoryService.gI().findItemBag(b, JAR);
        if (jar != null && !jar.hasOption(253, 3000) && Util.isTrue(60, 100)) {
            go(b, zoneOf(MAP_KILIS), "Hút Kilis", -1);
            return true;
        }
        boolean needManh = has(b, BT1) && param31(b, MANH_BT) < 9_999;
        if (needManh && Util.isTrue(40, 100)) {
            go(b, zoneOf(MAP_THANH_DIA[Util.nextInt(0, MAP_THANH_DIA.length - 1)]), "Up bông tai", -1);
            return true;
        }
        return false;
    }

    /** Chỉ số đủ đánh map Cold (như Bot.MapToPow) mới đi các việc phần sau. */
    private static boolean strong(Bot b) {
        return b.nPoint.hpMax >= 3_000_000 && b.nPoint.dame >= 150_000;
    }

    private static void go(Bot b, Zone z, String activity, int mob) {
        if (z == null) {
            return;
        }
        b.boss.prefer = null;
        b.setMode(0);
        b.activity = activity;
        b.questMap = z.map.mapId;
        b.questMob = mob;
        b.stayMap = true; // người chơi vào các map này qua NPC: đứng lại đánh, không tự đổi map
        ChangeMapService.gI().goToMap(b, z);
        b.zone.load_Me_To_Another(b);
    }

    private static Zone zoneOf(int mapId) {
        nro.models.map.Map m = MapService.gI().getMapById(mapId);
        return m == null || m.zones.isEmpty() ? null : m.zones.get(Util.nextInt(0, m.zones.size() - 1));
    }

    private static Zone hirudegarn() {
        nro.models.map.Map m = MapService.gI().getMapById(MAP_HIRU);
        if (m != null) {
            for (Zone z : m.zones) {
                for (Mob mob : z.mobs) {
                    if (mob.tempId == nro.models.consts.ConstMob.HIRUDEGARN && !mob.isDie()) {
                        return z;
                    }
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ đệ tử, trứng, đệ 2
    /** Đệ đi đánh cùng bot để lên sức mạnh (trước đây luôn để ở nhà). */
    private static void pet(Bot b) {
        if (b.pet != null && b.pet.status != Pet.GOHOME && BotWorld.petWeak(b) && !"Up đệ".equals(b.activity)) {
            b.pet.changeStatus(Pet.GOHOME); // đệ còn yếu: không theo sư phụ vào map mạnh (chết liên tục), chỉ ra khi Up đệ
            return;
        }
        if (b.pet != null && b.pet.status == Pet.GOHOME && !b.pet.isDie() && b.fusion.typeFusion == 0 && b.nPoint.power >= 1_500_000 && !BotWorld.petWeak(b)) {
            b.pet.changeStatus(Pet.ATTACK);
            b.pet.joinMapMaster();
        }
    }

    /** Nhặt được Quả trứng Mabư thì dùng (nở sau 10 ngày như người chơi; trứng nở xong thì Hirudegarn rơi bình hút). */
    private static void useEgg(Bot b) {
        Item egg = InventoryService.gI().findItemBag(b, EGG);
        if (egg != null && b.mabuEgg == null) {
            MabuEgg.createMabuEgg(b);
            InventoryService.gI().subQuantityItemsBag(b, egg, 1);
        }
    }

    /** Bình hút đủ 3000 Kilis, đệ đạt 40 tỷ: đổi đệ tử 2 (UseItem, như người chơi dùng bình). */
    private static void changePet(Bot b) {
        Item jar = InventoryService.gI().findItemBag(b, JAR);
        if (jar != null && jar.hasOption(253, 3000) && b.pet != null && b.pet.nPoint.power >= 40_000_000_000L
                && b.pet.typePet != 2 && b.pet.typePet != 3 && b.pet.typePet != 4) {
            nro.models.services_func.UseItem.gI().botChangePet(b, jar);
            Service.gI().chat(b, "đổi được đệ tử 2 rồi ae");
        }
    }

    // ------------------------------------------------------------------ bông tai
    private static boolean has(Bot b, int id) {
        if (InventoryService.gI().findItemBag(b, id) != null) {
            return true;
        }
        for (Item it : b.inventory.itemsBody) {
            if (it != null && it.isNotNullItem() && it.template.id == id) {
                return true;
            }
        }
        return false;
    }

    /** Số mảnh (option 31) của loại mảnh trong hành trang. */
    private static int param31(Bot b, int id) {
        Item it = InventoryService.gI().findItemBag(b, id);
        Item.ItemOption o = it == null ? null : it.getOptionById(31);
        return o == null ? 0 : o.param;
    }

    /** Trả n ngọc, thiếu ngọc thì trả bằng tiềm năng. */
    private static boolean payGem(Bot b, int n) {
        if (b.inventory.gem >= n) {
            b.inventory.gem -= n;
            return true;
        }
        if (b.nPoint.tiemNang >= n * GEM_TN) {
            b.nPoint.tiemNang -= n * GEM_TN;
            return true;
        }
        return false;
    }

    /** Mua Bông tai Porata cấp 1 (cửa hàng 1000 ngọc) khi chưa có bông tai nào và đủ mạnh để lên Thánh địa. */
    private static void buyBt1(Bot b) {
        if (!strong(b) || has(b, BT1) || has(b, BT2) || has(b, BT3) || InventoryService.gI().getCountEmptyBag(b) <= 0 || !payGem(b, 1000)) {
            return;
        }
        Item bt = ItemService.gI().createNewItem((short) BT1);
        bt.itemOptions.addAll(ItemService.gI().getListOptionItemShop((short) BT1));
        InventoryService.gI().addItemBag(b, bt);
        Service.gI().chat(b, "mua bông tai rồi, đi up mảnh thôi");
    }

    /** Ghép bông tai như Bà Hạt Mít (NangCapBongTai / NangCapBongTai3): 200tr vàng + 1000 ngọc, 50%, hỏng mất ít mảnh. */
    private static void combine(Bot b, int from, int manh, int need, int lose, int to, int cap) {
        Item bt = InventoryService.gI().findItemBag(b, from);
        if (bt == null || param31(b, manh) < need || b.inventory.gold < 200_000_000L || has(b, to)) {
            return;
        }
        if (!payGem(b, 1000)) {
            return;
        }
        b.inventory.gold -= 200_000_000L;
        if (Util.isTrue(50, 100)) {
            bt.template = ItemService.gI().getTemplate(to);
            bt.itemOptions.clear();
            bt.itemOptions.add(new Item.ItemOption(72, cap));
            InventoryService.gI().subParamItemsBag(b, manh, 31, need);
            Service.gI().chat(b, "ghép được bông tai cấp " + cap + " rồi!");
        } else {
            InventoryService.gI().subParamItemsBag(b, manh, 31, lose);
        }
    }
}
