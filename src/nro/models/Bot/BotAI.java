package nro.models.Bot;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import nro.models.data.LocalManager;
import nro.models.skill.Skill;
import nro.models.utils.Logger;

/**
 * "AI thầy": model ngôn ngữ cài trên máy chủ (Ollama hoặc máy chủ kiểu OpenAI như LM Studio / llama.cpp).
 * Định kỳ đọc kinh nghiệm bot đã tự học (BotBrain, BotLearn), trả về chính sách cho từng bậc sức mạnh:
 * nghiêng việc nên làm, map nên đi / tránh, thứ tự chiêu đánh, lối lên đồ. Bot vẫn tự học như cũ, chính sách chỉ cộng thêm điểm.
 * Kiêm viết câu chat thế giới cho bot. Model tắt / lỗi: bot chơi như chưa có AI thầy.
 */
public final class BotAI {

    static final Set<Integer> SAFE_SKILLS = Set.of(0, 1, 2, 3, 4, 5, 17); // chiêu đánh thẳng, bot dùng được ngay
    private static final int T = BotBrain.TIERS, A = BotBrain.ACTIONS.length;
    private static final Gson GSON = new Gson();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "BotAI");
        t.setDaemon(true);
        return t;
    });
    private static final AtomicBoolean CHAT_BUSY = new AtomicBoolean(), COACH_BUSY = new AtomicBoolean();

    static volatile boolean enabled, chat;
    static volatile boolean paused; // tạm dừng cập nhật: không hỏi model, bot vẫn dùng lời khuyên cũ (tắt hẳn = chỉ số liệu game)
    static volatile String url = "http://127.0.0.1:11434", model = "qwen3:4b-instruct-2507-q4_K_M";
    static volatile int minutes = 15;
    private static volatile long lastCoach, nextCoach;
    private static volatile String note = "", error = "", policyJson = "";
    private static final Map<Integer, Long> TAUGHT = new java.util.concurrent.ConcurrentHashMap<>(); // bậc -> lúc dạy gần nhất
    private static final Map<Integer, String[]> ASKED = new java.util.concurrent.ConcurrentHashMap<>(); // bậc -> {số liệu, câu model trả}

    /** Chính sách đang dùng (null: bậc đó chưa có lời khuyên). Thay cả mảng khi có chính sách mới. */
    private static volatile double[][] bias = new double[T][];
    private static volatile Set<Integer>[] prefer = newSets(), avoid = newSets();
    private static volatile int[][] skills = new int[T][];
    private static volatile double[][] style = new double[T][];

    @SuppressWarnings("unchecked")
    private static Set<Integer>[] newSets() {
        return new Set[T];
    }

    // ------------------------------------------------------------------ dùng trong bot
    /** Điểm cộng cho hành động a ở bậc t (BotBrain.pick). Thang: thưởng 1 lượt khoảng -20 .. 30. */
    static double bias(int t, int a) {
        double[] b = bias[t];
        return !enabled || b == null ? 0 : b[a] * 2; // tắt AI thầy: bot chỉ theo số liệu game
    }

    /** Điểm cộng cho map (BotLearn.choose): map nên đi +6, map nên tránh -15. */
    static double mapBias(int t, int map) {
        Set<Integer> p = prefer[t], v = avoid[t];
        if (!enabled) {
            return 0;
        }
        return (p != null && p.contains(map) ? 6 : 0) - (v != null && v.contains(map) ? 15 : 0);
    }

    /** Chiêu đánh theo thứ tự AI thầy khuyên (chiêu đã học, hết hồi chiêu); null: chọn như cũ. */
    static Skill skill(Bot b, List<Skill> learned) {
        int[] order = skills[BotBrain.tier(b.nPoint.power)];
        if (!enabled || order == null || java.util.concurrent.ThreadLocalRandom.current().nextInt(100) >= 75) {
            return null; // 1/4 số lần vẫn chọn ngẫu nhiên để còn thử chiêu khác
        }
        long now = System.currentTimeMillis();
        for (int id : order) {
            for (Skill sk : learned) {
                if (sk.template != null && sk.template.id == id && now - sk.lastTimeUseThisSkill >= sk.coolDown) {
                    return sk;
                }
            }
        }
        return null;
    }

    /** Lối lên đồ theo tỉ lệ AI thầy khuyên (mỗi bot cố định 1 lối theo mã); -1: theo mã bot như cũ. */
    static int style(Bot b) {
        double[] w = style[BotBrain.tier(b.nPoint.power)];
        if (!enabled || w == null) {
            return -1;
        }
        double u = Math.floorMod(b.id * 2654435761L, 1000L) / 1000.0, c = 0;
        for (int i = 0; i < 3; i++) {
            c += w[i];
            if (u < c) {
                return i;
            }
        }
        return 2;
    }

    /** Nói 1 câu thế giới: AI viết (chạy nền); model bận / lỗi / chưa bật thì nói câu mẫu. */
    static void say(Bot b, String heardFrom, String heard, String fallback) {
        // bot tự nói: câu mẫu đã đúng boss / map thật, model nhỏ viết lại hay bịa -> chỉ dùng AI khi đáp người chơi thật
        if (heard == null || !enabled || !chat || COACH_BUSY.get() || !CHAT_BUSY.compareAndSet(false, true)) { // đang dạy bot: nhường CPU, nói câu mẫu
            nro.models.services.ChatGlobalService.gI().chat(b, fallback);
            return;
        }
        POOL.execute(() -> {
            String out = null;
            try {
                String map = b.zone != null ? b.zone.map.mapName : "";
                String sys = "Bạn là người chơi game Ngọc Rồng Online tên " + b.name + ", đang ở " + map
                        + ". Trả lời tin nhắn kênh thế giới: 1 câu ngắn tiếng Việt kiểu game thủ, đúng ý người kia hỏi, dưới 60 ký tự."
                        + " Không bịa tên boss, map, số liệu: boss chỉ nói theo danh sách boss đang sống được đưa. Không emoji, không link. Không tự nhắc mình là bot, nhưng bị hỏi có phải bot không thì nói thật là bot của server. Không hứa có hàng hay báo giá (việc đó do server làm). Chỉ trả về câu chat.\n"
                        + "Ví dụ: \"ai đi săn boss không\" -> \"cho mình theo với\"; \"bán ngọc 7 sao\" -> \"bao nhiêu vậy bạn\"; \"chào ae\" -> \"chào bạn nha\"";
                String bosses = BotWorldChat.bossFacts(heard); // tra boss thật trước khi đáp, model chỉ được nói theo đây
                String user = heardFrom + " nói: \"" + clip(heard, 150) + "\"\nGợi ý ý trả lời: " + fallback
                        + "\nBoss đang sống (chỉ nói boss có ở đây): " + (bosses.isEmpty() ? "không có boss nào" : bosses);
                out = clean(ask(sys, user, false, 120_000)); // chạy nền, máy yếu cần lâu
            } catch (Exception e) {
                error = "Chat: " + e.getMessage();
                log("loi", error);
            } finally {
                CHAT_BUSY.set(false);
            }
            nro.models.services.ChatGlobalService.gI().chat(b, out != null ? out : fallback);
            if (out != null) {
                log("chat", b.name + (heard != null ? " đáp " + heardFrom : "") + ": " + out);
            }
        });
    }

    /** Câu chat an toàn: 1 dòng, bỏ link, bỏ ngoặc kép bao ngoài, tối đa 90 ký tự; null nếu rỗng. */
    static String clean(String s) {
        if (s == null) {
            return null;
        }
        s = s.replaceAll("<think>[\\s\\S]*?</think>", "").replaceAll("[\\r\\n]+", " ")
                .replaceAll("(?i)(https?://|www\\.)\\S*", "").replaceAll("[\\p{So}\\p{Cn}]", "").trim();
        s = s.replaceAll("^[\"'“”]+|[\"'“”]+$", "").trim();
        if (s.length() > 90) {
            s = s.substring(0, 90).trim();
        }
        return s.isEmpty() ? null : s;
    }

    /** Việc nền dùng model (bot bán hàng nhóm B). */
    static void run(Runnable r) {
        POOL.execute(r);
    }

    static String clip(String s, int n) {
        return s.length() > n ? s.substring(0, n) : s;
    }

    // ------------------------------------------------------------------ huấn luyện
    /** Gọi mỗi phút (BotWorld): tới hẹn thì hỏi AI thầy ở luồng nền. */
    static void tick() {
        if (enabled && !paused && System.currentTimeMillis() >= nextCoach) {
            coachAsync();
        }
    }

    public static void coachAsync() {
        nextCoach = System.currentTimeMillis() + minutes * 60_000L;
        if (COACH_BUSY.compareAndSet(false, true)) {
            POOL.execute(() -> {
                try {
                    coach();
                } catch (Exception e) {
                    error = "Huấn luyện: " + e.getMessage();
                    log("loi", error);
                    Logger.error("Bot: AI thầy lỗi: " + e.getMessage() + "\n");
                } finally {
                    COACH_BUSY.set(false);
                }
            });
        }
    }

    // Hỏi từng bậc một, số liệu viết thành chữ ngắn: model nhỏ (1.5b trên điện thoại) mới làm đúng; bậc do máy chủ chọn nên không bịa được.
    private static final String COACH_SYS = "Bạn là huấn luyện viên cho bot chơi game Ngọc Rồng Online. Đọc số liệu 1 bậc sức mạnh rồi trả JSON gồm:"
            + " actions: 6 số từ -3 đến 3 theo đúng thứ tự 6 việc trong số liệu, dương là nên làm nhiều hơn, việc điểm thấp hoặc chết nhiều thì số âm;"
            + " prefer_maps, avoid_maps: mapId nên đi / nên tránh, chỉ dùng mapId có trong số liệu;"
            + " skills: id chiêu theo thứ tự ưu tiên, chỉ dùng id có trong số liệu, có số liệu chiêu thì chiêu sát thương cao, ít KI lên trước;"
            + " style: 3 tỉ lệ lối lên đồ (sức đánh, trâu, cân bằng), chết nhiều thì tăng trâu. Chỉ trả JSON, không giải thích.";

    /** Khuôn JSON ép model viết đúng mẫu (Ollama structured outputs); Ollama cũ không hiểu thì dùng "json". */
    private static final String COACH_SCHEMA = "{\"type\":\"object\",\"properties\":{"
            + "\"actions\":{\"type\":\"array\",\"items\":{\"type\":\"number\"}},"
            + "\"prefer_maps\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}},\"avoid_maps\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}},"
            + "\"skills\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}},\"style\":{\"type\":\"array\",\"items\":{\"type\":\"number\"}}"
            + "},\"required\":[\"actions\"]}";

    /** JSON bị cắt giữa chừng (model hết lượt viết): giữ tới giá trị trọn vẹn cuối cùng rồi đóng ngoặc. */
    static String repair(String s) {
        java.util.ArrayDeque<Character> st = new java.util.ArrayDeque<>();
        int cut = -1;
        String closers = "";
        boolean str = false, esc = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (str) {
                if (esc) {
                    esc = false;
                } else if (c == '\\') {
                    esc = true;
                } else if (c == '"') {
                    str = false;
                }
                continue;
            }
            if (c == '"') {
                str = true;
            } else if (c == '{' || c == '[') {
                st.push(c);
            } else if ((c == '}' || c == ']') && !st.isEmpty()) {
                st.pop();
                cut = i + 1;
                StringBuilder b = new StringBuilder();
                for (char o : st) {
                    b.append(o == '{' ? '}' : ']');
                }
                closers = b.toString();
                if (st.isEmpty()) {
                    return s.substring(0, cut);
                }
            }
        }
        return cut < 0 ? s : s.substring(0, cut) + closers;
    }

    static void coach() throws Exception {
        Map<String, Object> p = BotBrain.panel();
        Map<String, double[]> deaths = BotBrain.deaths();
        StringBuilder skillTxt = new StringBuilder();
        Map<Integer, String> skillName = new java.util.HashMap<>();
        for (nro.models.skill.NClass n : nro.models.server.Manager.gI().NCLASS) {
            for (nro.models.player_system.Template.SkillTemplate st : n.skillTemplatess) {
                if (SAFE_SKILLS.contains((int) st.id)) {
                    skillName.put((int) st.id, st.name);
                    skillTxt.append(skillTxt.length() > 0 ? ", " : "").append(st.id).append(" ").append(st.name).append(" (").append(n.name).append(")");
                }
            }
        }
        List<Map<?, ?>> rows = new ArrayList<>(); // bậc đủ lượt để dạy
        for (Object o : (List<?>) p.get("table")) {
            if (java.util.Arrays.stream((int[]) ((Map<?, ?>) o).get("n")).sum() >= 5) {
                rows.add((Map<?, ?>) o);
            }
        }
        rows.sort((x, y) -> java.util.Arrays.stream((int[]) y.get("n")).sum() - java.util.Arrays.stream((int[]) x.get("n")).sum());
        if (rows.isEmpty()) {
            lastCoach = System.currentTimeMillis();
            save();
            log("day", "Bot chưa chơi đủ để dạy (cần ít nhất 5 lượt ở 1 bậc sức mạnh), lần sau dạy lại");
            return;
        }
        String skillStat = BotSkillStat.text(skillName);
        int[] skillOrder = BotSkillStat.order();
        String skillSig = BotSkillStat.sig();
        JsonArray tiers = new JsonArray();
        StringBuilder notes = new StringBuilder();
        Exception last = null;
        int dataOnly = 0, reused = 0, asked = 0, waiting = 0;
        // xét mọi bậc đủ lượt: bậc chưa dạy lần nào trước, rồi bậc chờ lâu nhất; tối đa 4 lần hỏi model thật mỗi vòng (máy yếu),
        // bậc dùng lại câu trả lời cũ không tính. Trước đây chỉ xét 4 bậc nhiều lượt nhất nên bậc ít lượt không bao giờ được dạy.
        rows.sort(java.util.Comparator.comparingLong(x -> TAUGHT.getOrDefault((int) x.get("t"), 0L)));
        for (Map<?, ?> r : rows) {
            int t = (int) r.get("t");
            double[] q = (double[]) r.get("q");
            int[] n = (int[]) r.get("n");
            double[] dd = deaths.get(BotBrain.tierName(t));
            if (dd == null) { // bậc không có lượt gần đây: chưa đủ dữ liệu (trước đây gửi "chết 0 lần" cho model)
                dd = new double[A * 2];
                java.util.Arrays.fill(dd, 0, A, -1);
            }
            StringBuilder u = new StringBuilder("Bậc sức mạnh " + BotBrain.tierName(t) + ".\nĐiểm thưởng trung bình mỗi lượt của 6 việc (cao là tốt):\n");
            for (int a = 0; a < A; a++) {
                u.append(a + 1).append(". ").append(BotBrain.ACTIONS[a]).append(": ")
                        .append(n[a] > 0 ? String.format("%.1f điểm, %d lượt, ", q[a], n[a]) + (dd[a] < 0 ? "chưa đủ dữ liệu về chết" : String.format("chết %.1f lần mỗi giờ", dd[a])) + String.format(" (gần đây quan sát %.0f phút)", dd[A + a]) + petTxt(t, a) : "chưa thử").append("\n");
            }
            StringBuilder mp = new StringBuilder();
            JsonArray tried = new JsonArray();
            Map<Integer, String> mapName = new LinkedHashMap<>();
            for (Map<String, Object> m : BotLearn.maps(t)) {
                tried.add((Integer) m.get("mapId"));
                mapName.put((Integer) m.get("mapId"), String.valueOf(m.get("map")));
                mp.append(mp.length() > 0 ? ", " : "").append(m.get("mapId")).append(" ").append(m.get("map"))
                        .append(" (điểm ").append(m.get("score")).append(", ").append(m.get("n")).append(" lượt)");
            }
            StringBuilder mapSig = new StringBuilder(); // đổi điểm / số lượt map thì hỏi lại model
            for (Map<String, Object> m : BotLearn.maps(t)) {
                mapSig.append(m.get("mapId")).append(':').append(Math.round(((Number) m.get("score")).doubleValue())).append(':').append(((Number) m.get("n")).intValue() / 3).append(',');
            }
            u.append("Map đã thử, tốt nhất và kém nhất (mapId tên): ").append(mp.length() > 0 ? mp : "chưa có").append("\n");
            u.append("Chiêu đánh (id tên): ").append(skillTxt);
            if (!skillStat.isEmpty()) {
                u.append("\nSố liệu chiêu theo hành tinh (chỉ chiêu đủ ").append(BotSkillStat.MIN_USES).append(" lần):\n").append(skillStat);
            }
            StringBuilder sig = new StringBuilder(url).append('|').append(model).append('|').append(mapSig).append(skillSig).append(petTxt(t, BotBrain.BROLY)); // số liệu thô (làm tròn): không đổi thì dùng lại câu trả lời cũ
            for (int a = 0; a < A; a++) {
                sig.append(',').append(Math.round(q[a])).append('/').append(n[a] / 5).append('/').append(Math.round(dd[a]));
            }
            String[] prev = ASKED.get(t), now = {sig.toString(), null};
            boolean hit = prev != null && prev[0].equals(now[0]);
            if (!hit && last == null && asked >= 4) {
                waiting++; // hết lượt hỏi model vòng này: giữ lời khuyên cũ, vòng sau bậc này được xét trước
                continue;
            }
            JsonObject o;
            try {
                if (hit) {
                    now[1] = prev[1];
                    reused++;
                } else if (last != null) {
                    throw last; // model vừa chậm / lỗi ở bậc trước: các bậc sau dạy luôn theo số liệu, không chờ thêm
                } else {
                    asked++;
                    now[1] = stripThink(ask(COACH_SYS, u.toString(), true, 8 * 60_000));
                }
                o = new JsonParser().parse(repair(now[1])).getAsJsonObject();
                ASKED.put(t, now);
            } catch (Exception e) {
                last = e;
                dataOnly++;
                o = new JsonObject(); // model không giúp được: vẫn dạy bot theo số liệu thật
                keepMaps(o, t, mapScore(t));
            }
            {
                o.addProperty("tier", t);
                o.add("actions", blend(o.get("actions"), q, n));
                if (skillOrder != null && !(o.get("skills") instanceof JsonArray sa && sa.size() > 0)) {
                    o.add("skills", GSON.toJsonTree(skillOrder)); // model không khuyên chiêu: theo sát thương thực đo được
                }
                for (String k : new String[]{"prefer_maps", "avoid_maps"}) { // model nhỏ hay bịa map: chỉ giữ map bot đã thử ở bậc này
                    if (!o.has(k) || !o.get(k).isJsonArray()) {
                        continue; // không có mục này: giữ lời khuyên cũ (chỉ mảng rỗng do model trả mới là xoá)
                    }
                    JsonArray keep = new JsonArray();
                    for (JsonElement e : o.getAsJsonArray(k)) {
                        if (tried.contains(e) || o.has("kept")) {
                            keep.add(e);
                        }
                    }
                    o.add(k, keep);
                }
                o.remove("kept");
                tiers.add(o);
                TAUGHT.put(t, System.currentTimeMillis());
                notes.append(notes.length() > 0 ? " | " : "").append(BotBrain.tierName(t)).append(": ").append(advice(o, mapName));
            }
        }
        JsonObject all = new JsonObject();
        all.add("tiers", tiers);
        all.addProperty("note", notes.toString());
        apply(all.toString());
        lastCoach = System.currentTimeMillis();
        error = last == null ? "" : "Huấn luyện: " + last.getMessage();
        save();
        if (last != null) {
            log("loi", error + " (" + dataOnly + " bậc dạy theo số liệu, bot vẫn học)");
        }
        log("day", "Dạy " + tiers.size() + " bậc sức mạnh" + (dataOnly > 0 ? " (" + dataOnly + " bậc theo số liệu)" : "") + (reused > 0 ? " (" + reused + " bậc số liệu không đổi, không hỏi lại model)" : "")
                + (waiting > 0 ? " (" + waiting + " bậc chờ vòng sau)" : "") + (note.isEmpty() ? "" : ". " + note));
        Logger.success("Bot: AI thầy cập nhật chính sách" + (note.isEmpty() ? "" : ": " + note) + "\n");
    }

    /** Điểm hiện tại của các map đã có số liệu ở bậc t. */
    private static Map<Integer, Double> mapScore(int t) {
        Map<Integer, Double> m = new java.util.HashMap<>();
        for (int map : BotLearn.mapsOf(t)) {
            m.put(map, BotLearn.estimate(t, map));
        }
        return m;
    }

    /**
     * Model lỗi: giữ map nên đi / nên tránh cũ khi số liệu vẫn ủng hộ (map nên đi chưa bị chấm âm, map nên tránh chưa thành dương),
     * bỏ map số liệu đã đảo chiều và ghi lý do. Trước đây lỗi model làm mất hết lời khuyên map.
     */
    static void keepMaps(JsonObject o, int t, Map<Integer, Double> score) {
        List<String> dropped = new ArrayList<>();
        for (Object[] k : new Object[][]{{"prefer_maps", prefer[t], 1}, {"avoid_maps", avoid[t], -1}}) {
            @SuppressWarnings("unchecked")
            Set<Integer> old = (Set<Integer>) k[1];
            if (old == null) {
                continue;
            }
            JsonArray keep = new JsonArray();
            for (int map : old) {
                Double s = score.get(map);
                if (s == null || Double.isNaN(s) || s * (int) k[2] >= 0) {
                    keep.add(map);
                } else {
                    dropped.add("map " + map + ((int) k[2] > 0 ? " (điểm âm, thôi ưu tiên)" : " (điểm dương, thôi tránh)"));
                }
            }
            o.add((String) k[0], keep);
        }
        o.addProperty("kept", true); // map cũ có thể không nằm trong 6 map gửi model: không lọc lại
        if (!dropped.isEmpty()) {
            log("day", BotBrain.tierName(t) + ": model lỗi, giữ lời khuyên map cũ trừ " + String.join(", ", dropped));
        }
    }

    /** Săn đệ: ", có đệ X/Y lượt" (chỉ lượt bắt đầu khi bot chưa có đệ). */
    private static String petTxt(int t, int a) {
        int[] p = a == BotBrain.BROLY ? BotBrain.pet(t) : null;
        return p == null || p[0] == 0 ? "" : ", " + p[1] + "/" + p[0] + " lượt bot chưa có đệ săn được đệ";
    }

    /** Lời dạy 1 bậc viết từ điểm đã chấm (không dùng lời model nhỏ, hay chung chung): "ưu tiên X, Y; tránh Z; map A". */
    static String advice(JsonObject o, Map<Integer, String> mapName) {
        double[] act = nums(o.get("actions"), A, -3, 3);
        if (act == null) {
            return "giữ như cũ";
        }
        Integer[] idx = {0, 1, 2, 3, 4, 5};
        java.util.Arrays.sort(idx, (x, y) -> Double.compare(act[y], act[x]));
        StringBuilder sb = new StringBuilder("ưu tiên ").append(BotBrain.ACTIONS[idx[0]]);
        if (act[idx[1]] >= 0.5) {
            sb.append(", ").append(BotBrain.ACTIONS[idx[1]]);
        }
        if (act[idx[A - 1]] <= -0.5) {
            sb.append("; tránh ").append(BotBrain.ACTIONS[idx[A - 1]]);
        }
        for (String[] k : new String[][]{{"prefer_maps", "; nên đi "}, {"avoid_maps", "; né "}}) {
            List<String> names = new ArrayList<>();
            if (o.get(k[0]) instanceof JsonArray arr) {
                for (JsonElement e : arr) {
                    names.add(mapName.getOrDefault(e.getAsInt(), "map " + e.getAsInt()));
                }
            }
            if (!names.isEmpty()) {
                sb.append(k[1]).append(String.join(", ", names));
            }
        }
        return sb.toString();
    }

    private static String stripThink(String s) {
        s = s.replaceAll("<think>[\\s\\S]*?</think>", "");
        int i = s.indexOf('{');
        return i < 0 ? s : s.substring(i);
    }

    /** Việc nên làm = 1/4 lời model + 3/4 điểm thật (điểm đã trừ phạt chết, không trừ lần 2): model nhỏ đoán sai vẫn không lệch xa số liệu. */
    static JsonArray blend(JsonElement model, double[] q, int[] n) {
        double sum = 0, sq = 0;
        int k = 0;
        for (int a = 0; a < A; a++) {
            if (n[a] > 0) {
                sum += q[a];
                sq += q[a] * q[a];
                k++;
            }
        }
        double mean = k > 0 ? sum / k : 0, sd = k > 0 ? Math.sqrt(Math.max(0, sq / k - mean * mean)) : 0;
        double[] m = nums(model, A, -3, 3);
        JsonArray out = new JsonArray();
        for (int a = 0; a < A; a++) {
            double base = n[a] > 0 ? Math.max(-3, Math.min(3, (q[a] - mean) / (sd + 2) * 2)) : 0;
            out.add(Math.round((m == null ? base : m[a] * 0.25 + base * 0.75) * 10) / 10.0);
        }
        return out;
    }

    /** Đọc chính sách từ model: kiểm tra, ép trong khoảng, bỏ số lạ. Lỗi thì giữ chính sách cũ. */
    static void apply(String raw) {
        String s = raw.replaceAll("<think>[\\s\\S]*?</think>", "");
        int i = s.indexOf('{');
        if (i < 0) {
            throw new IllegalArgumentException("model không trả JSON");
        }
        JsonObject o = new JsonParser().parse(repair(s.substring(i))).getAsJsonObject();
        // gộp vào chính sách đang dùng: bậc / mục nào lần này không có thì giữ lời khuyên cũ
        double[][] nb = bias.clone(), ns = style.clone();
        int[][] nk = skills.clone();
        Set<Integer>[] np = prefer.clone(), nv = avoid.clone();
        boolean any = false;
        JsonArray tiers = o.has("tiers") && o.get("tiers").isJsonArray() ? o.getAsJsonArray("tiers") : new JsonArray();
        for (JsonElement e : tiers) {
            if (!e.isJsonObject()) {
                continue;
            }
            JsonObject t = e.getAsJsonObject();
            int tier = num(t.get("tier"), -1);
            if (tier < 0 || tier >= T) {
                continue;
            }
            double[] act = nums(t.get("actions"), A, -3, 3);
            if (act != null) {
                nb[tier] = act;
                any = true;
            }
            Set<Integer> p = ints(t.get("prefer_maps"), 8, null), v = ints(t.get("avoid_maps"), 8, null);
            if (p != null && v != null) {
                Set<Integer> both = new HashSet<>(p);
                both.retainAll(v);
                p.removeAll(both); // map vừa nên đi vừa nên tránh: bỏ cả hai, không cộng trừ lẫn lộn
                v.removeAll(both);
            }
            // chỉ 1 phía cập nhật: lời mới thắng, bỏ map trùng ở phía cũ (chép ra bộ mới, không sửa chính sách đang chạy).
            // Trước đây map vừa được khuyên đi vẫn còn trong danh sách tránh cũ: +6 - 15 = -9, nạp lại thì thành 0.
            if (p != null && v == null && nv[tier] != null) {
                Set<Integer> old = new java.util.LinkedHashSet<>(nv[tier]);
                old.removeAll(p);
                nv[tier] = old;
            }
            if (v != null && p == null && np[tier] != null) {
                Set<Integer> old = new java.util.LinkedHashSet<>(np[tier]);
                old.removeAll(v);
                np[tier] = old;
            }
            if (p != null) {
                np[tier] = p;
                any |= !p.isEmpty();
            }
            if (v != null) {
                nv[tier] = v;
                any |= !v.isEmpty();
            }
            Set<Integer> k = ints(t.get("skills"), 7, SAFE_SKILLS);
            if (k != null && !k.isEmpty()) {
                nk[tier] = k.stream().mapToInt(Integer::intValue).toArray();
                any = true;
            }
            double[] w = nums(t.get("style"), 3, 0, 100);
            double sum = w == null ? 0 : w[0] + w[1] + w[2];
            if (sum > 0) {
                ns[tier] = new double[]{w[0] / sum, w[1] / sum, w[2] / sum};
                any = true;
            }
        }
        if (!any) {
            throw new IllegalArgumentException("model không đưa lời khuyên nào dùng được, giữ lời khuyên cũ");
        }
        bias = nb;
        prefer = np;
        avoid = nv;
        skills = nk;
        style = ns;
        note = o.has("note") && o.get("note").isJsonPrimitive() ? clip(o.get("note").getAsString(), 300) : "";
        if (note.length() < 8 || note.equals("...") || note.contains("1-2 câu")) {
            note = ""; // model nhỏ chép lại chữ mẫu
        }
        JsonArray merged = new JsonArray(); // lưu bản đã gộp (khởi động lại không mất bậc cũ)
        for (int t = 0; t < T; t++) {
            if (nb[t] == null && nk[t] == null && ns[t] == null && np[t] == null && nv[t] == null) {
                continue;
            }
            JsonObject r = new JsonObject();
            r.addProperty("tier", t);
            r.add("actions", GSON.toJsonTree(nb[t]));
            r.add("prefer_maps", GSON.toJsonTree(np[t]));
            r.add("avoid_maps", GSON.toJsonTree(nv[t]));
            r.add("skills", GSON.toJsonTree(nk[t]));
            r.add("style", GSON.toJsonTree(ns[t]));
            merged.add(r);
        }
        JsonObject all = new JsonObject();
        all.add("tiers", merged);
        all.addProperty("note", note);
        policyJson = all.toString();
    }

    private static int num(JsonElement e, int def) {
        try {
            return e == null ? def : (int) Math.round(e.getAsDouble());
        } catch (Exception x) {
            return def;
        }
    }

    private static double[] nums(JsonElement e, int n, double lo, double hi) {
        if (e == null || !e.isJsonArray() || e.getAsJsonArray().size() != n) {
            return null;
        }
        double[] r = new double[n];
        for (int i = 0; i < n; i++) {
            try {
                r[i] = Math.max(lo, Math.min(hi, e.getAsJsonArray().get(i).getAsDouble()));
            } catch (Exception x) {
                return null;
            }
        }
        return r;
    }

    /** Danh sách số nguyên giữ thứ tự (tối đa max số, chỉ số trong allowed nếu có). */
    private static Set<Integer> ints(JsonElement e, int max, Set<Integer> allowed) {
        if (e == null || !e.isJsonArray()) {
            return null;
        }
        Set<Integer> r = new java.util.LinkedHashSet<>();
        for (JsonElement x : e.getAsJsonArray()) {
            int v = num(x, -1);
            if (v >= 0 && v < 10_000 && (allowed == null || allowed.contains(v)) && r.size() < max) {
                r.add(v);
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ gọi model
    /** Hỏi model 1 lượt. url kết thúc bằng /v1: kiểu OpenAI (LM Studio, llama.cpp); còn lại: Ollama /api/chat. */
    static String ask(String sys, String user, boolean json, int timeoutMs) throws Exception {
        return ask(sys, user, json ? COACH_SCHEMA : null, timeoutMs);
    }

    /** schema: khuôn JSON model phải theo (null = câu chữ thường). */
    static String ask(String sys, String user, String schema, int timeoutMs) throws Exception {
        boolean json = schema != null;
        String base = url.replaceAll("/+$", "");
        boolean openai = base.endsWith("/v1");
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        JsonArray msgs = new JsonArray();
        for (String[] m : new String[][]{{"system", sys}, {"user", user}}) {
            JsonObject x = new JsonObject();
            x.addProperty("role", m[0]);
            x.addProperty("content", m[1]);
            msgs.add(x);
        }
        body.add("messages", msgs);
        body.addProperty("stream", !openai);
        if (!openai) {
            body.addProperty("think", false); // qwen3: không "nghĩ" dài trước khi trả lời (chậm gấp nhiều lần); Ollama cũ bỏ qua
        }
        if (openai) {
            body.addProperty("temperature", json ? 0.3 : 0.9);
        } else {
            JsonObject opt = new JsonObject();
            opt.addProperty("temperature", json ? 0.3 : 0.9);
            opt.addProperty("num_predict", json ? 320 : 80); // máy yếu: giới hạn độ dài trả lời
            body.add("options", opt);
            // nhận từng phần: model còn viết là còn chờ (dạy bot tối đa 8 phút mỗi bậc, chat 2 phút), không hết giờ giữa chừng
            if (!json) {
                return stream(base + "/api/chat", body.toString(), timeoutMs, timeoutMs);
            }
            opt.addProperty("num_ctx", 2048); // số liệu 1 bậc + trả lời vừa đủ; nhỏ hơn thì điện thoại chạy nhanh, ít RAM
            body.add("format", new JsonParser().parse(schema));
            try {
                return stream(base + "/api/chat", body.toString(), timeoutMs, timeoutMs);
            } catch (IllegalStateException e) {
                if (e.getMessage() == null || !e.getMessage().contains("format")) {
                    throw e;
                }
                body.addProperty("format", "json"); // Ollama cũ chưa có khuôn JSON
                return stream(base + "/api/chat", body.toString(), timeoutMs, timeoutMs);
            }
        }
        String res = http(base + "/chat/completions", body.toString(), timeoutMs);
        JsonObject r = new JsonParser().parse(res).getAsJsonObject();
        JsonObject msg = openai ? r.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message") : r.getAsJsonObject("message");
        return msg.get("content").getAsString();
    }

    /** Ollama trả từng dòng JSON {message:{content}, done}: ghép lại. idleMs: chờ tối đa giữa 2 phần; totalMs: tổng thời gian. */
    static String stream(String u, String body, int idleMs, long totalMs) throws Exception {
        try {
            return stream1(u, body, idleMs, totalMs);
        } catch (java.net.ConnectException e) {
            if (!serve()) {
                throw new IllegalStateException("không kết nối được " + url + " (Ollama chưa chạy?)");
            }
            return stream1(u, body, idleMs, totalMs);
        }
    }

    private static String stream1(String u, String body, int idleMs, long totalMs) throws Exception {
        long end = System.currentTimeMillis() + totalMs;
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(idleMs);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }
        int code = c.getResponseCode();
        if (code >= 400) {
            http1err(c, code);
        }
        StringBuilder sb = new StringBuilder();
        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                JsonObject o = new JsonParser().parse(line).getAsJsonObject();
                if (o.has("error")) {
                    throw new IllegalStateException(o.get("error").getAsString());
                }
                if (o.has("message")) {
                    sb.append(o.getAsJsonObject("message").get("content").getAsString());
                }
                if (o.has("done") && o.get("done").getAsBoolean()) {
                    break;
                }
                if (System.currentTimeMillis() > end) {
                    c.disconnect();
                    throw new IllegalStateException("model trả lời quá " + (totalMs >= 60_000 ? totalMs / 60_000 + " phút" : totalMs / 1000 + " giây") + ", máy yếu: chọn model nhỏ hơn");
                }
            }
        }
        return sb.toString();
    }

    private static void http1err(HttpURLConnection c, int code) throws Exception {
        String res = "";
        try (InputStream is = c.getErrorStream()) {
            if (is != null) {
                res = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        if (code == 404 && res.contains("not found")) {
            throw new IllegalStateException("máy chủ chưa có model " + model + ", bấm Chọn model để tải hoặc chọn model đã cài");
        }
        throw new IllegalStateException("model trả lỗi " + code + ": " + clip(res, 160));
    }

    /** GET (body null) / POST JSON; Ollama trên máy này chưa chạy thì tự bật rồi thử lại 1 lần. */
    static String http(String u, String body, int timeoutMs) throws Exception {
        try {
            return http1(u, body, timeoutMs);
        } catch (java.net.ConnectException e) {
            if (!serve()) {
                throw new IllegalStateException("không kết nối được " + url + " (Ollama chưa chạy?)");
            }
            return http1(u, body, timeoutMs);
        }
    }

    private static String http1(String u, String body, int timeoutMs) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(timeoutMs);
        if (body != null) {
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        int code = c.getResponseCode();
        String res;
        try (InputStream is = code < 400 ? c.getInputStream() : c.getErrorStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            if (is != null) {
                is.transferTo(bo);
            }
            res = bo.toString(StandardCharsets.UTF_8);
        }
        if (code >= 400) {
            if (code == 404 && res.contains("not found")) {
                throw new IllegalStateException("máy chủ chưa có model " + model + ", bấm Chọn model để tải hoặc chọn model đã cài");
            }
            throw new IllegalStateException("model trả lỗi " + code + ": " + clip(res, 160));
        }
        return res;
    }

    private static volatile long lastServe;

    /** Bật "ollama serve" nếu địa chỉ là máy này và có lệnh ollama (Termux: pkg install ollama). Chờ tối đa 15 giây. */
    static synchronized boolean serve() {
        String host = url.replaceFirst("^https?://", "").replaceFirst("[:/].*$", "");
        if (!host.equals("127.0.0.1") && !host.equals("localhost") || url.endsWith("/v1") || System.currentTimeMillis() - lastServe < 60_000) {
            return false;
        }
        lastServe = System.currentTimeMillis();
        try {
            ProcessBuilder pb = new ProcessBuilder("ollama", "serve");
            pb.redirectErrorStream(true).redirectOutput(new java.io.File("ollama.log"));
            pb.start();
        } catch (Exception e) {
            return false; // chưa cài ollama
        }
        for (int i = 0; i < 30; i++) {
            try {
                Thread.sleep(500);
                http1(url.replaceAll("/+$", "") + "/api/tags", null, 3000);
                Logger.success("Bot: đã bật Ollama\n");
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ chọn / tải model
    /**
     * Model gợi ý: tên, dung lượng tải (MB), RAM cần khi chạy (MB, đo bằng ollama ps với num_ctx 2048).
     * Thử thật với đề của game: qwen3 4b instruct trả lời chat đúng ý 5/5, chấm việc đúng; qwen2.5 1.5b sai 3/5, chấm ngược (PK +3).
     */
    private static final Object[][] SUGGEST = {
        {"qwen2.5:0.5b", 400, 900}, {"qwen3:1.7b", 1300, 2000}, {"qwen3:4b-instruct-2507-q4_K_M", 2400, 3400}, {"qwen2.5:7b", 4700, 6000}};
    private static volatile String pullName = "", pullStatus = "";
    private static volatile int pullPct = -1;

    /** RAM máy (MB): {tổng, còn trống}. Đọc /proc/meminfo (Linux, Android / Termux), không có thì hỏi JVM. */
    static long[] ram() {
        long tot = 0, av = 0;
        try {
            for (String l : java.nio.file.Files.readAllLines(java.nio.file.Paths.get("/proc/meminfo"))) {
                if (l.startsWith("MemTotal:")) {
                    tot = Long.parseLong(l.replaceAll("\\D", "")) / 1024;
                } else if (l.startsWith("MemAvailable:")) {
                    av = Long.parseLong(l.replaceAll("\\D", "")) / 1024;
                }
            }
        } catch (Exception e) {
            java.lang.management.OperatingSystemMXBean os = java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            if (os instanceof com.sun.management.OperatingSystemMXBean x) {
                tot = x.getTotalMemorySize() / 1048576;
                av = x.getFreeMemorySize() / 1048576;
            }
        }
        return new long[]{tot, av};
    }

    public static Map<String, Object> models() {
        Map<String, Object> m = new LinkedHashMap<>();
        long[] r = ram();
        m.put("ramTotal", r[0]);
        m.put("ramFree", r[1]);
        List<Map<String, Object>> inst = new ArrayList<>();
        try {
            String base = url.replaceAll("/+$", "");
            boolean openai = base.endsWith("/v1");
            JsonObject o = new JsonParser().parse(http(base + (openai ? "/models" : "/api/tags"), null, 8000)).getAsJsonObject();
            for (JsonElement e : o.getAsJsonArray(openai ? "data" : "models")) {
                JsonObject x = e.getAsJsonObject();
                Map<String, Object> i = new LinkedHashMap<>();
                i.put("name", x.get(openai ? "id" : "name").getAsString());
                i.put("mb", x.has("size") ? x.get("size").getAsLong() / 1048576 : 0);
                inst.add(i);
            }
            m.put("online", true);
        } catch (Exception e) {
            m.put("online", false);
            m.put("error", e.getMessage());
        }
        m.put("installed", inst);
        List<Map<String, Object>> sg = new ArrayList<>();
        for (Object[] s : SUGGEST) {
            Map<String, Object> i = new LinkedHashMap<>();
            i.put("name", s[0]);
            i.put("mb", s[1]);
            i.put("need", s[2]);
            sg.add(i);
        }
        m.put("suggest", sg);
        m.putAll(pull());
        return m;
    }

    public static Map<String, Object> pull() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pullName", pullName);
        m.put("pullStatus", pullStatus);
        m.put("pullPct", pullPct);
        return m;
    }

    /** Tải model về Ollama (chạy nền, xem tiến độ ở panel). */
    public static void pull(String name) {
        pull(name, false);
    }

    /** Model hợp RAM trống (MB) của máy; null nếu máy quá yếu để chạy AI. */
    static Object[] fit(long freeMb) {
        Object[] best = null;
        for (Object[] s : SUGGEST) { // tự chọn tới qwen3 4b (7b chỉ khi tự chọn), chừa 500 MB cho server game và hệ thống
            if ((int) s[2] <= 3400 && (int) s[2] + 500 <= freeMb) {
                best = s;
            }
        }
        return best;
    }

    /** Panel hỏi trước khi bật: RAM máy, model sẽ cài, máy có quá yếu không. Không chạy gì trên máy. */
    public static Map<String, Object> check() {
        Map<String, Object> m = new LinkedHashMap<>();
        long[] r = ram();
        m.put("ramTotal", r[0]);
        m.put("ramFree", r[1]);
        Object[] f = fit(r[1]);
        m.put("weak", f == null);
        if (f != null) {
            m.put("model", f[0]);
            m.put("mb", f[1]);
            m.put("need", f[2]);
        }
        m.put("hasOllama", hasOllama());
        m.put("termux", termux());
        return m;
    }

    private static boolean termux() {
        String p = System.getenv("PREFIX");
        return p != null && p.contains("com.termux");
    }

    private static boolean hasOllama() {
        for (String d : System.getenv().getOrDefault("PATH", "").split(java.io.File.pathSeparator)) {
            if (new java.io.File(d, "ollama").canExecute() || new java.io.File(d, "ollama.exe").canExecute()) {
                return true;
            }
        }
        return false;
    }

    /** Người quản trị đã đồng ý cảnh báo: cài Ollama (nếu chưa có), tải model rồi mới bật AI thầy. */
    public static void setup(String name) {
        if (fit(ram()[1]) == null) {
            throw new IllegalArgumentException("Máy quá yếu (RAM trống dưới 1,4 GB), không bật AI thầy");
        }
        pull(name, true);
    }

    /** Cài Ollama: Termux dùng pkg, Linux dùng bộ cài chính thức của ollama.com (cần root / sudo). Chờ tối đa 15 phút. */
    private static void installOllama() throws Exception {
        if (hasOllama()) {
            return;
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win") || os.contains("mac")) {
            throw new IllegalStateException("tự cài Ollama chỉ hỗ trợ Linux / Termux, hãy cài từ ollama.com");
        }
        pullStatus = "Đang cài Ollama";
        ProcessBuilder pb = termux() ? new ProcessBuilder("pkg", "install", "-y", "ollama")
                : new ProcessBuilder("sh", "-c", "curl -fsSL https://ollama.com/install.sh | sh");
        pb.redirectErrorStream(true).redirectOutput(new java.io.File("ollama_install.log"));
        Process p = pb.start();
        if (!p.waitFor(15, java.util.concurrent.TimeUnit.MINUTES)) {
            p.destroyForcibly();
            throw new IllegalStateException("cài Ollama quá 15 phút, xem ollama_install.log");
        }
        if (p.exitValue() != 0 || !hasOllama()) {
            throw new IllegalStateException("không cài được Ollama, xem ollama_install.log");
        }
    }

    private static void pull(String name, boolean enable) {
        if (name == null || !name.matches("[\\w.:/-]{1,80}")) {
            throw new IllegalArgumentException("Tên model không hợp lệ");
        }
        if (url.replaceAll("/+$", "").endsWith("/v1")) {
            throw new IllegalArgumentException("Tải model chỉ dùng được với Ollama");
        }
        if (!pullStatus.isEmpty() && pullPct >= 0 && pullPct < 100 && !pullStatus.startsWith("Lỗi")) {
            throw new IllegalArgumentException("Đang tải " + pullName);
        }
        pullName = name;
        pullStatus = "Bắt đầu tải";
        pullPct = 0;
        POOL.execute(() -> {
            try {
                String base = url.replaceAll("/+$", "");
                if (enable) {
                    installOllama();
                }
                try {
                    http1(base + "/api/tags", null, 3000);
                } catch (java.net.ConnectException e) {
                    serve();
                }
                HttpURLConnection c = (HttpURLConnection) new URL(base + "/api/pull").openConnection();
                c.setConnectTimeout(5000);
                c.setReadTimeout(300_000);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = c.getOutputStream()) {
                    os.write(("{\"name\":" + GSON.toJson(name) + ",\"stream\":true}").getBytes(StandardCharsets.UTF_8));
                }
                try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(
                        c.getResponseCode() < 400 ? c.getInputStream() : c.getErrorStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        JsonObject o = new JsonParser().parse(line).getAsJsonObject();
                        if (o.has("error")) {
                            throw new IllegalStateException(o.get("error").getAsString());
                        }
                        pullStatus = o.has("status") ? o.get("status").getAsString() : pullStatus;
                        if (o.has("total") && o.has("completed") && o.get("total").getAsLong() > 0) {
                            pullPct = (int) Math.min(99, o.get("completed").getAsLong() * 100 / o.get("total").getAsLong());
                        }
                    }
                }
                if (!"success".equals(pullStatus)) {
                    throw new IllegalStateException(pullStatus);
                }
                pullPct = 100;
                pullStatus = "Xong";
                model = name; // tải xong thì dùng luôn
                log("cai", "Đã tải model " + name);
                if (enable) {
                    enabled = true;
                    nextCoach = System.currentTimeMillis() + 60_000L;
                    log("bat", "Bật AI thầy (model " + name + ")");
                }
                save();
            } catch (Exception e) {
                pullStatus = "Lỗi: " + e.getMessage();
                log("loi", "Cài / tải " + name + ": " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------ lịch sử
    private static volatile String lastErr = "";

    /** Ghi lịch sử AI thầy (panel xem, app báo về điện thoại). kind: day dạy bot, chat, loi, cai tải model, bat bật / tắt. */
    static void log(String kind, String text) {
        if (kind.equals("loi") && text.equals(lastErr)) {
            return; // model tắt thì lỗi chat lặp mỗi phút: chỉ ghi 1 lần
        }
        if (kind.equals("loi")) {
            lastErr = text;
        } else if (!kind.equals("chat")) {
            lastErr = "";
        }
        try {
            LocalManager.executeUpdate("insert into bot_ai_log (t, kind, text) values (?, ?, ?)", System.currentTimeMillis(), kind, clip(text, 300));
        } catch (Exception e) {
            Logger.error("Bot: không ghi được bot_ai_log: " + e.getMessage() + "\n");
        }
    }

    /** Lịch sử mới hơn since (ms), mới nhất trước, tối đa 200 dòng; kind rỗng = mọi loại. */
    public static List<Map<String, Object>> history(long since, String kind) {
        List<Map<String, Object>> l = new ArrayList<>();
        try (java.sql.Connection con = LocalManager.getConnection();
                java.sql.PreparedStatement ps = con.prepareStatement("select t, kind, text from bot_ai_log where t > ? and (? = '' or kind = ?) order by id desc limit 200")) {
            ps.setLong(1, since);
            ps.setString(2, kind);
            ps.setString(3, kind);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("t", rs.getLong(1));
                    r.put("kind", rs.getString(2));
                    r.put("text", rs.getString(3));
                    l.add(r);
                }
            }
        } catch (Exception e) {
            Logger.error("Bot: không đọc được bot_ai_log: " + e.getMessage() + "\n");
        }
        return l;
    }

    // ------------------------------------------------------------------ lưu / nạp / panel
    static void load() {
        try (java.sql.Connection con = LocalManager.getConnection(); java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("create table if not exists bot_ai_cfg (k varchar(32) primary key, v text not null)");
            st.executeUpdate("create table if not exists bot_ai_log (id bigint auto_increment primary key, t bigint not null, kind varchar(8) not null, text varchar(300) not null, key (t))");
            st.executeUpdate("delete from bot_ai_log where t < " + (System.currentTimeMillis() - 30L * 86_400_000L)); // giữ 30 ngày
            try (java.sql.ResultSet rs = st.executeQuery("select k, v from bot_ai_cfg")) {
                while (rs.next()) {
                    String k = rs.getString(1), v = rs.getString(2);
                    try {
                        switch (k) {
                            case "policy" -> apply(v);
                            case "last" -> lastCoach = Long.parseLong(v);
                            default -> set(k, v);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("Bot: không đọc được bot_ai_cfg: " + e.getMessage() + "\n");
        }
        nextCoach = System.currentTimeMillis() + 120_000L; // đợi bot vào game rồi mới hỏi lần đầu
    }

    static void save() {
        try (java.sql.Connection con = LocalManager.getConnection();
                java.sql.PreparedStatement ps = con.prepareStatement("replace into bot_ai_cfg (k, v) values (?, ?)")) {
            for (String[] kv : new String[][]{{"enabled", "" + enabled}, {"chat", "" + chat}, {"paused", "" + paused}, {"url", url}, {"model", model},
            {"minutes", "" + minutes}, {"policy", policyJson}, {"last", "" + lastCoach}}) {
                ps.setString(1, kv[0]);
                ps.setString(2, kv[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            Logger.error("Bot: không lưu được bot_ai_cfg: " + e.getMessage() + "\n");
        }
    }

    public static void set(String k, String v) {
        switch (k) {
            case "enabled" -> enabled = Boolean.parseBoolean(v);
            case "chat" -> chat = Boolean.parseBoolean(v);
            case "paused" -> paused = Boolean.parseBoolean(v);
            case "url" -> {
                if (!v.matches("https?://[^\\s]{1,200}")) {
                    throw new IllegalArgumentException("Địa chỉ phải bắt đầu bằng http:// hoặc https://");
                }
                url = v;
            }
            case "model" -> {
                if (!v.matches("[\\w.:/@-]{1,80}")) {
                    throw new IllegalArgumentException("Tên model không hợp lệ");
                }
                model = v;
            }
            case "minutes" -> minutes = Math.max(5, Math.min(720, Integer.parseInt(v)));
            default -> throw new IllegalArgumentException("Không có tham số " + k);
        }
    }

    /** Panel lưu cài đặt. */
    public static void setAll(Map<String, Object> b) {
        boolean was = enabled, chatWas = chat, pausedWas = paused;
        for (String k : new String[]{"url", "model", "minutes", "enabled", "chat", "paused"}) {
            Object v = b.get(k);
            if (k.equals("enabled") && !enabled && Boolean.parseBoolean(String.valueOf(v))) {
                continue; // bật chỉ qua ai/setup (có cảnh báo), mặc định luôn tắt
            }
            if (v != null) {
                set(k, v instanceof Number n ? String.valueOf(n.intValue()) : String.valueOf(v));
            }
        }
        if (was && !enabled) {
            log("bat", "Tắt AI thầy");
        }
        if (pausedWas != paused) {
            log("bat", paused ? "Tạm dừng cập nhật lời khuyên (bot vẫn dùng lời khuyên cũ)" : "Tiếp tục cập nhật lời khuyên");
        }
        if (chatWas != chat) {
            log("bat", (chat ? "Bật" : "Tắt") + " chat bằng AI");
        }
        save();
    }

    /** Panel thử kết nối: hỏi model 1 câu ngắn. */
    public static Map<String, Object> test() {
        Map<String, Object> m = new LinkedHashMap<>();
        long t0 = System.currentTimeMillis();
        try {
            String s = clean(ask("Trả lời ngắn bằng tiếng Việt.", "Chào bạn, nói 1 câu chào game thủ Ngọc Rồng.", false, 20_000));
            m.put("ok", s != null); // model chạy nhưng trả về rỗng (chỉ <think>, chỉ emoji) thì chat bot cũng sẽ rỗng: báo lỗi
            m.put("note", (s == null ? "Model trả lời rỗng sau " : "Model trả lời sau ") + (System.currentTimeMillis() - t0) / 100 / 10.0 + " giây: " + (s == null ? "(rỗng)" : s));
        } catch (Exception e) {
            m.put("ok", false);
            m.put("note", "Không gọi được model: " + e.getMessage());
        }
        return m;
    }

    public static Map<String, Object> panel() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", enabled);
        m.put("chat", chat);
        m.put("paused", paused);
        m.put("url", url);
        m.put("model", model);
        m.put("minutes", minutes);
        m.put("busy", COACH_BUSY.get());
        m.put("last", lastCoach);
        m.put("note", note);
        m.put("error", error);
        m.putAll(pull());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int t = 0; t < T; t++) {
            if (bias[t] == null && skills[t] == null && style[t] == null && prefer[t] == null && avoid[t] == null) {
                continue;
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("tier", BotBrain.tierName(t));
            r.put("actions", bias[t]);
            r.put("prefer", names(prefer[t]));
            r.put("avoid", names(avoid[t]));
            List<String> sk = new ArrayList<>();
            if (skills[t] != null) {
                Set<Integer> seen = new HashSet<>();
                for (int id : skills[t]) {
                    for (nro.models.skill.NClass n : nro.models.server.Manager.gI().NCLASS) {
                        for (nro.models.player_system.Template.SkillTemplate st : n.skillTemplatess) {
                            if (st.id == id && seen.add(id)) {
                                sk.add(st.name);
                            }
                        }
                    }
                }
            }
            r.put("skills", sk);
            r.put("style", style[t]);
            rows.add(r);
        }
        m.put("policy", rows);
        return m;
    }

    private static List<String> names(Set<Integer> maps) {
        List<String> l = new ArrayList<>();
        if (maps != null) {
            for (int id : maps) {
                nro.models.map.Map mp = nro.models.map.service.MapService.gI().getMapById(id);
                if (mp != null) {
                    l.add(mp.mapName);
                }
            }
        }
        return l;
    }
}
