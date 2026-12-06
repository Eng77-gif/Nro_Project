package nro.models.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import nro.models.panel.PanelApi;
import nro.models.panel.PanelServer;
import nro.models.player.Player;
import nro.models.server.Client;
import nro.models.services.SeasonEventService;
import nro.models.utils.Logger;

/**
 * Trang web cho người chơi (cổng web.port, giao diện data/web/index.html): trang chủ, giới thiệu, diễn đàn, tố cáo, báo lỗi,
 * góp ý, nạp ngọc. Đăng nhập bằng tài khoản game. Nạp: chuyển khoản QR (admin duyệt trên panel) hoặc thẻ cào qua cổng gạch thẻ
 * chuẩn "chargingws/v2" (thesieure, cardvip, doithe1s...), tiền nạp cộng vào số dư account.vnd + tongnap (đổi ra ngọc trong game).
 */
public class WebServer {

    private static WebServer instance;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** Loại bài: diễn đàn công khai, còn lại là phiếu riêng (chỉ người gửi và admin xem). */
    public static final List<String> KINDS = List.of("forum", "report", "bug", "idea");

    private HttpServer http;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, long[]> limits = new ConcurrentHashMap<>(); // khoá -> {số lần, mốc thời gian}
    private final Properties cfg = new Properties();
    private String serverName = "NRO";
    private volatile Map<String, Object> statusCache;
    private volatile long statusAt;

    private record Session(int accountId, String username, long expire) {
    }

    /** Khuyến mãi nạp x3 bật tay trên panel (web.nap.x3=true trong Config.properties). */
    public static boolean napX3() {
        return "true".equalsIgnoreCase(gI().conf("web.nap.x3"));
    }

    private static final String PAYOS = "https://api-merchant.payos.vn";

    static boolean payosOn() {
        WebServer w = gI();
        return !w.conf("web.payos.client_id").isEmpty() && !w.conf("web.payos.api_key").isEmpty() && !w.conf("web.payos.checksum_key").isEmpty();
    }

    /** json == null: GET (xem trạng thái link), còn lại POST. */
    private static JsonObject payosCall(String path, String json) throws Exception {
        WebServer w = gI();
        HttpRequest.Builder rq = HttpRequest.newBuilder(URI.create(PAYOS + path)).timeout(Duration.ofSeconds(25)).header("Content-Type", "application/json")
                .header("x-client-id", w.conf("web.payos.client_id")).header("x-api-key", w.conf("web.payos.api_key"));
        HttpResponse<String> res = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build().send(
                json == null ? rq.GET().build() : rq.POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
        try {
            return new JsonParser().parse(res.body()).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("payOS trả HTTP " + res.statusCode());
        }
    }

    static String hmac(String key, String msg) throws Exception {
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder sb = new StringBuilder();
        for (byte x : mac.doFinal(msg.getBytes(StandardCharsets.UTF_8))) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }

    /** Chuỗi ký của payOS: các trường của data xếp theo tên, key=value nối bằng &, null -> rỗng. */
    static String payosSignData(JsonObject d) {
        StringBuilder sb = new StringBuilder();
        for (String k : new java.util.TreeSet<>(d.keySet())) {
            JsonElement v = d.get(k);
            String sv = v == null || v.isJsonNull() ? "" : v.isJsonPrimitive() ? v.getAsString() : v.toString();
            if (sv.equals("null") || sv.equals("undefined")) {
                sv = "";
            }
            sb.append(sb.length() == 0 ? "" : "&").append(k).append('=').append(sv);
        }
        return sb.toString();
    }

    /** Panel > Đăng ký webhook: gửi link web.public.url/callback/payos cho payOS (payOS gọi thử ngay, server phải trả 200). */
    public static Map<String, Object> payosWebhook() {
        String base = gI().conf("web.public.url").replaceAll("/+$", "");
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("url", base.isEmpty() ? "" : base + "/callback/payos");
        if (base.isEmpty() || !payosOn()) {
            r.put("ok", false);
            r.put("message", base.isEmpty() ? "Chưa điền web.public.url (link trang web, vd https://nro-web.dov77471.workers.dev) ở panel > Cấu hình"
                    : "Chưa điền đủ web.payos.client_id / api_key / checksum_key ở panel > Cấu hình");
            return r;
        }
        try {
            JsonObject res = payosCall("/confirm-webhook", GSON.toJson(Map.of("webhookUrl", base + "/callback/payos")));
            boolean ok = "00".equals(str(res.get("code") == null ? "" : res.get("code").getAsString()));
            r.put("ok", ok);
            r.put("message", ok ? "Đã đăng ký webhook với payOS: " + base + "/callback/payos" : "payOS từ chối: " + res.get("desc"));
        } catch (Exception e) {
            r.put("ok", false);
            r.put("message", "Không gọi được payOS: " + e.getMessage());
        }
        return r;
    }

    public static WebServer gI() {
        if (instance == null) {
            instance = new WebServer();
        }
        return instance;
    }

    public void start() {
        try {
            try (InputStream in = new FileInputStream("Config.properties")) {
                cfg.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
            if ("false".equalsIgnoreCase(cfg.getProperty("web.enable", "true").trim())) {
                Logger.log(Logger.YELLOW, "Web người chơi đang tắt (web.enable=false)\n");
                return;
            }
            serverName = cfg.getProperty("server.name", "NRO").trim();
            int port = Integer.parseInt(cfg.getProperty("web.port", "8080").trim());
            http = HttpServer.create(new InetSocketAddress(cfg.getProperty("web.host", "0.0.0.0").trim(), port), 0);
            http.setExecutor(Executors.newFixedThreadPool(6, r -> {
                Thread t = new Thread(r, "Web nguoi choi");
                t.setDaemon(true);
                return t;
            }));
            http.createContext("/", this::handle);
            http.start();
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "payOS tu duyet");
                t.setDaemon(true);
                return t;
            }).scheduleWithFixedDelay(WebServer::payosPoll, 20, 15, java.util.concurrent.TimeUnit.SECONDS);
            Logger.success("Web người chơi: http://<ip máy chủ>:" + port + "/\n");
        } catch (Exception e) {
            Logger.error("Không mở được web người chơi: " + e.getMessage() + "\n");
        }
    }

    private long cfgTime;

    /** Đọc Config.properties, tự nạp lại khi file đổi (sửa trên panel > Cấu hình là nạp / ngân hàng có hiệu lực ngay). */
    private String conf(String k) {
        File f = new File("Config.properties");
        if (f.lastModified() != cfgTime) {
            synchronized (cfg) {
                if (f.lastModified() != cfgTime) {
                    try (InputStream in = new FileInputStream(f)) {
                        Properties p = new Properties();
                        p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
                        cfg.clear();
                        cfg.putAll(p);
                        cfgTime = f.lastModified();
                    } catch (Exception e) {
                        cfgTime = f.lastModified(); // file lỗi: giữ cấu hình cũ, không đọc lại liên tục
                    }
                }
            }
        }
        return cfg.getProperty(k, "").trim();
    }

    // ------------------------------------------------------------------ định tuyến

    private void handle(HttpExchange ex) {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                api(ex, path.substring(5));
            } else if (path.startsWith("/icon/")) {
                PanelServer.serveIcon(ex, path.substring(6));
            } else if (path.startsWith("/assets/")) { // ảnh giao diện (data/web/assets), chỉ tên file chữ / số
                String name = path.substring(8);
                File f = new File("data/web/assets", name);
                if (!name.matches("(guide/)?[A-Za-z0-9_-]+\\.(png|gif|jpg|webp)") || !f.isFile()) {
                    PanelServer.sendText(ex, 404, "text/plain; charset=utf-8", "Không có".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                String type = name.endsWith(".gif") ? "image/gif" : name.endsWith(".jpg") ? "image/jpeg" : name.endsWith(".webp") ? "image/webp" : "image/png";
                ex.getResponseHeaders().add("Cache-Control", "public, max-age=86400");
                PanelServer.sendText(ex, 200, type, Files.readAllBytes(f.toPath()));
            } else if (path.equals("/callback/card")) {
                cardCallback(ex);
            } else if (path.equals("/callback/payos")) {
                payosCallback(ex);
            } else {
                File f = new File("data/web/index.html");
                if (!f.exists()) {
                    PanelServer.sendText(ex, 404, "text/plain; charset=utf-8", "Thiếu data/web/index.html".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                ex.getResponseHeaders().add("Cache-Control", "no-cache");
                PanelServer.sendText(ex, 200, "text/html; charset=utf-8", Files.readAllBytes(f.toPath()));
            }
        } catch (ApiError e) {
            send(ex, e.code, Map.of("error", e.getMessage()));
        } catch (java.io.IOException e) {
            // người xem đóng tab / mất mạng giữa chừng (Connection reset, Broken pipe): không phải lỗi máy chủ, không cần trả lời
            String m = String.valueOf(e.getMessage());
            if (!(m.contains("reset") || m.contains("Broken pipe") || m.contains("aborted") || m.contains("closed"))) {
                Logger.error("Web người chơi: " + e + "\n");
            }
        } catch (Exception e) {
            Logger.error("Web người chơi: " + e + "\n");
            send(ex, 500, Map.of("error", "Lỗi máy chủ, thử lại sau"));
        } finally {
            ex.close();
        }
    }

    private static void send(HttpExchange ex, int code, Object o) {
        try {
            PanelServer.sendJson(ex, code, o);
        } catch (Exception ignored) {
        }
    }

    private static class ApiError extends RuntimeException {

        final int code;

        ApiError(int code, String msg) {
            super(msg);
            this.code = code;
        }
    }

    private void api(HttpExchange ex, String route) throws Exception {
        Map<String, String> q = PanelServer.query(ex);
        Map<String, Object> b = new HashMap<>();
        boolean post = "POST".equals(ex.getRequestMethod());
        if (post) {
            int cap = route.equals("post/create") ? 360_000 : 64_000;
            if (route.equals("post/create")) need(session(ex));
            byte[] raw = ex.getRequestBody().readNBytes(cap + 1);
            if (raw.length > cap) throw new ApiError(413, "Dữ liệu quá lớn");
            Map<String, Object> m = raw.length == 0 ? null : GSON.fromJson(new String(raw, StandardCharsets.UTF_8), new TypeToken<Map<String, Object>>() {
            }.getType());
            if (m != null) {
                b = m;
            }
        }
        String ip = clientIp(ex);
        Session s = session(ex);
        Object res = switch (route) {
            case "status" -> status();
            case "auth/options" -> Map.of("name", conf("web.world.name").isBlank() ? serverName : conf("web.world.name"), "worlds", conf("web.worlds"), "sitekey", conf("web.turnstile.sitekey"), "register", conf("web.register.url"), "recover", conf("web.recover.url"));
            case "login" -> login(ip, b);
            case "register" -> register(ip, b);
            case "auth/challenge" -> challenge(ip);
            case "logout" -> {
                String t = ex.getRequestHeaders().getFirst("X-Token");
                if (t != null) {
                    sessions.remove(t);
                }
                yield Map.of("ok", true);
            }
            case "me" -> me(need(s));
            case "posts" -> posts(s, q);
            case "post" -> post(s, intv(q.get("id")));
            case "post/create" -> createPost(need(s), b);
            case "post/like" -> like(need(s), b);
            case "post/reply" -> reply(need(s), b);
            case "topup/info" -> topupInfo();
            case "topup/bank" -> topupBank(need(s), b);
            case "topup/card" -> topupCard(need(s), b);
            case "topup/status" -> topupStatus(need(s), intv(b.get("id")));
            case "topup/cancel" -> topupCancel(need(s), intv(b.get("id")), false);
            case "topup/history" -> PanelApi.rows("select id, method, amount, telco, concat(left(serial, 4), '****') serial, status, note, credited, "
                    + "date_format(created_at, '%d/%m/%Y %H:%i') created_at from web_topup where account_id = ? order by id desc limit 50", need(s).accountId);
            default -> throw new ApiError(404, "Không có chức năng này");
        };
        send(ex, 200, res);
    }

    // ------------------------------------------------------------------ Cloudflare

    /** Dải IP của Cloudflare (https://www.cloudflare.com/ips/). */
    private static final String[] CF_RANGES = {"173.245.48.0/20", "103.21.244.0/22", "103.22.200.0/22", "103.31.4.0/22", "141.101.64.0/18",
        "108.162.192.0/18", "190.93.240.0/20", "188.114.96.0/20", "197.234.240.0/22", "198.41.128.0/17", "162.158.0.0/15", "104.16.0.0/13",
        "104.24.0.0/14", "172.64.0.0/13", "131.0.72.0/22", "2400:cb00::/32", "2606:4700::/32", "2803:f800::/32", "2405:b500::/32",
        "2405:8100::/32", "2a06:98c0::/29", "2c0f:f248::/32"};

    /**
     * IP thật của người chơi. Khi web.cloudflare=true và yêu cầu đến từ Cloudflare (proxy DNS) hoặc từ chính máy chủ (Cloudflare
     * Tunnel / cloudflared chạy trên VPS) thì lấy theo header CF-Connecting-IP; nguồn khác không được tin header này (chống giả IP).
     */
    String clientIp(HttpExchange ex) {
        java.net.InetAddress remote = ex.getRemoteAddress().getAddress();
        // trang chủ chạy riêng trên Cloudflare Pages (thư mục cloudflare/): Pages Function gửi kèm IP người chơi và khoá web.proxy.key
        String key = conf("web.proxy.key"), given = ex.getRequestHeaders().getFirst("X-NRO-Proxy-Key"), pip = ex.getRequestHeaders().getFirst("X-NRO-Client-IP");
        if (!key.isEmpty() && given != null && pip != null && !pip.isBlank()
                && MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8))) {
            return pip.trim();
        }
        String cf = ex.getRequestHeaders().getFirst("CF-Connecting-IP");
        if (cf != null && "true".equalsIgnoreCase(conf("web.cloudflare")) && (remote.isLoopbackAddress() || fromCloudflare(remote))) {
            return cf.trim();
        }
        return remote.getHostAddress();
    }

    static boolean fromCloudflare(java.net.InetAddress a) {
        byte[] ip = a.getAddress();
        for (String c : CF_RANGES) {
            try {
                String[] p = c.split("/");
                byte[] net = java.net.InetAddress.getByName(p[0]).getAddress();
                if (net.length != ip.length) {
                    continue;
                }
                int bits = Integer.parseInt(p[1]), i = 0;
                for (; bits >= 8; bits -= 8, i++) {
                    if (ip[i] != net[i]) {
                        break;
                    }
                }
                if (bits >= 8) {
                    continue; // khác ở byte nguyên
                }
                int mask = bits == 0 ? 0 : (0xFF << (8 - bits)) & 0xFF;
                if (i >= ip.length || (ip[i] & mask) == (net[i] & mask)) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    private Session session(HttpExchange ex) {
        String t = ex.getRequestHeaders().getFirst("X-Token");
        Session s = t == null ? null : sessions.get(t);
        if (s != null && s.expire < System.currentTimeMillis()) {
            sessions.remove(t);
            return null;
        }
        return s;
    }

    private static Session need(Session s) {
        if (s == null) {
            throw new ApiError(401, "Vui lòng đăng nhập");
        }
        return s;
    }

    /** Giới hạn số lần trong một khoảng thời gian (chống spam). */
    private void limit(String key, int max, long windowMs, String msg) {
        long now = System.currentTimeMillis();
        long[] v = limits.compute(key, (k, o) -> o == null || now - o[1] > windowMs ? new long[]{1, now} : new long[]{o[0] + 1, o[1]});
        if (v[0] > max) {
            throw new ApiError(429, msg);
        }
    }

    // ------------------------------------------------------------------ trang chủ

    private Map<String, Object> status() throws Exception {
        if (statusCache != null && System.currentTimeMillis() - statusAt < 60_000) {
            Map<String, Object> m = new LinkedHashMap<>(statusCache);
            m.put("online", Client.gI().getPlayers().size());
            return m;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", serverName);
        m.put("online", Client.gI().getPlayers().size());
        m.put("accounts", PanelApi.rows("select count(*) n from account").get(0).get("n"));
        m.put("download", Map.of("apk", conf("web.download.apk"), "pc", conf("web.download.pc"), "ios", conf("web.download.ios"),
                "jar", conf("web.download.jar"), "play", conf("web.download.play")));
        List<Map<String, Object>> events = new ArrayList<>();
        for (SeasonEventService.Season e : SeasonEventService.gI().activeSeasons()) {
            events.add(Map.of("name", e.name, "description", e.description == null ? "" : e.description, "end", e.end == null ? "" : e.end.toString()));
        }
        m.put("events", events);
        m.put("top", topPower());
        m.put("news", PanelApi.rows("select id, kind, title, author, replies, pinned, left(content, 160) excerpt, "
                + "coalesce((select is_admin from account where account.id = web_post.account_id), 0) is_admin, date_format(created_at, '%d/%m/%Y') created_at from web_post "
                + "where kind = 'forum' order by pinned desc, id desc limit 6"));
        statusCache = m;
        statusAt = System.currentTimeMillis();
        return m;
    }

    private List<Map<String, Object>> topPower() throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : PanelApi.rows("select p.name, p.gender, p.data_point from player p where p." + nro.models.server.Manager.NOT_ADMIN + " and p.account_id not in "
                + "(select pl.account_id from bot_account b join player pl on pl.id = b.player_id)")) {
            try {
                @SuppressWarnings("deprecation") JsonArray pt = new JsonParser().parse(String.valueOf(r.get("data_point"))).getAsJsonArray();
                out.add(new LinkedHashMap<>(Map.of("name", r.get("name"), "gender", r.get("gender"), "power", pt.size() > 1 ? pt.get(1).getAsLong() : 0L)));
            } catch (Exception ignored) {
            }
        }
        out.sort((x, y) -> Long.compare((Long) y.get("power"), (Long) x.get("power")));
        return new ArrayList<>(out.subList(0, Math.min(10, out.size())));
    }

    // ------------------------------------------------------------------ tài khoản

    private Map<String, Object> login(String ip, Map<String, Object> b) throws Exception {
        limit("login:" + ip, 8, 5 * 60_000L, "Đăng nhập sai quá nhiều lần, thử lại sau 5 phút");
        verifyHuman(b);
        String u = str(b.get("user")).trim(), pw = str(b.get("pass"));
        if (u.isEmpty() || u.length() > 20 || pw.isEmpty() || pw.length() > 100) {
            throw new ApiError(400, "Nhập tài khoản và mật khẩu");
        }
        List<Map<String, Object>> r = PanelApi.rows("select id, username, password, ban from account where username = ?", u);
        // so khớp mật khẩu như khi đăng nhập game (account.password)
        if (r.isEmpty() || !MessageDigest.isEqual(str(r.get(0).get("password")).getBytes(StandardCharsets.UTF_8), pw.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiError(401, "Sai tài khoản hoặc mật khẩu");
        }
        int id = ((Number) r.get(0).get("id")).intValue();
        if (intv(r.get(0).get("ban")) == 1) {
            throw new ApiError(403, "Tài khoản đang bị khoá");
        }
        if (nro.models.Bot.BotWorld.gI().isBotAccount(id)) {
            throw new ApiError(403, "Đây là tài khoản bot của máy chủ");
        }
        limits.remove("login:" + ip);
        return Map.of("ok", true, "token", newSession(id, str(r.get(0).get("username"))));
    }

    /** Đăng ký tài khoản game ngay trên web (khi chưa đặt web.register.url): tạo account như bot / đăng ký trong game, đăng nhập luôn. */
    private Map<String, Object> register(String ip, Map<String, Object> b) throws Exception {
        if (!conf("web.register.url").isBlank()) {
            throw new ApiError(403, "Máy chủ dùng trang đăng ký riêng");
        }
        long[] used = limits.get("register:" + ip);
        if (used != null && used[0] >= 3 && System.currentTimeMillis() - used[1] <= 60 * 60_000L) {
            throw new ApiError(429, "Mỗi máy chỉ đăng ký tối đa 3 tài khoản mỗi giờ, thử lại sau");
        }
        if (conf("web.turnstile.sitekey").isBlank() && conf("web.turnstile.secret").isBlank()) {
            verifyPow(b); // không cấu hình Turnstile: chống bot tự động
        } else {
            verifyHuman(b);
        }
        String u = str(b.get("user")).trim(), pw = str(b.get("pass")), pw2 = str(b.get("pass2"));
        if (!u.matches("[a-zA-Z0-9_]{4,20}")) {
            throw new ApiError(400, "Tài khoản 4 - 20 ký tự, chỉ gồm chữ không dấu, số và dấu _");
        }
        if (pw.length() < 4 || pw.length() > 30 || pw.contains(" ")) {
            throw new ApiError(400, "Mật khẩu 4 - 30 ký tự, không có dấu cách");
        }
        if (!pw.equals(pw2)) {
            throw new ApiError(400, "Nhập lại mật khẩu không khớp");
        }
        if (!PanelApi.rows("select id from account where username = ?", u).isEmpty()) {
            throw new ApiError(409, "Tài khoản đã có người dùng, hãy chọn tên khác");
        }
        try {
            PanelApi.update("insert into account (username, password, email, token, xsrf_token, newpass, active, ip_address) values (?, ?, '', '', '', '', 1, ?)", u, pw, ip);
        } catch (Exception dup) { // 2 người bấm cùng lúc một tên
            throw new ApiError(409, "Tài khoản đã có người dùng, hãy chọn tên khác");
        }
        int id = ((Number) PanelApi.rows("select id from account where username = ?", u).get(0).get("id")).intValue();
        try {
            limit("register:" + ip, 3, 60 * 60_000L, ""); // chỉ đếm lần tạo được tài khoản (gõ sai không tính)
        } catch (ApiError counted) {
            // đã tạo xong, lần sau mới bị chặn
        }
        nro.models.utils.Logger.log("Web: đăng ký tài khoản mới " + u + "\n");
        return Map.of("ok", true, "token", newSession(id, u));
    }

    /** Chống bot không cần cấu hình: trình duyệt phải tìm n sao cho SHA-256(c:n) có POW_BITS bit 0 đầu (~1 giây), dùng 1 lần, hạn 5 phút. */
    private static final int POW_BITS = 16;
    private final Map<String, Long> challenges = new java.util.concurrent.ConcurrentHashMap<>();

    private Map<String, Object> challenge(String ip) {
        limit("challenge:" + ip, 30, 10 * 60_000L, "Thử lại sau ít phút");
        long now = System.currentTimeMillis();
        challenges.values().removeIf(t -> t < now);
        if (challenges.size() > 20_000) {
            throw new ApiError(503, "Máy chủ đang bận, thử lại sau");
        }
        byte[] raw = new byte[16];
        random.nextBytes(raw);
        StringBuilder c = new StringBuilder();
        for (byte x : raw) {
            c.append(String.format("%02x", x));
        }
        challenges.put(c.toString(), now + 5 * 60_000L);
        return Map.of("c", c.toString(), "bits", POW_BITS);
    }

    private void verifyPow(Map<String, Object> b) throws Exception {
        String c = str(b.get("pc")), n = str(b.get("pn"));
        Long exp = c.isEmpty() ? null : challenges.remove(c);
        if (exp == null || exp < System.currentTimeMillis() || n.isEmpty() || n.length() > 20) {
            throw new ApiError(400, "Xác minh hết hạn, hãy bấm lại");
        }
        byte[] h = MessageDigest.getInstance("SHA-256").digest((c + ":" + n).getBytes(StandardCharsets.UTF_8));
        for (int i = 0; i < POW_BITS; i++) {
            if ((h[i / 8] >> (7 - i % 8) & 1) != 0) {
                throw new ApiError(400, "Xác minh không hợp lệ, hãy bấm lại");
            }
        }
    }

    private String newSession(int accountId, String username) {
        byte[] raw = new byte[24];
        random.nextBytes(raw);
        StringBuilder t = new StringBuilder();
        for (byte x : raw) {
            t.append(String.format("%02x", x));
        }
        sessions.put(t.toString(), new Session(accountId, username, System.currentTimeMillis() + 7 * 24 * 3600_000L));
        return t.toString();
    }

    /** Cloudflare Turnstile (nếu đã cấu hình web.turnstile.*): chặn máy đăng nhập / đăng ký hàng loạt. */
    private void verifyHuman(Map<String, Object> b) throws Exception {
        String secret = conf("web.turnstile.secret"), site = conf("web.turnstile.sitekey");
        if (!secret.isBlank() || !site.isBlank()) {
            if (secret.isBlank() || site.isBlank()) throw new ApiError(503, "Thiếu cấu hình Turnstile");
            String proof = str(b.get("proof"));
            if (proof.isBlank() || proof.length() > 2048) throw new ApiError(400, "Hãy xác minh đăng nhập");
            String data = "secret=" + URLEncoder.encode(secret, StandardCharsets.UTF_8) + "&response=" + URLEncoder.encode(proof, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://challenges.cloudflare.com/turnstile/v0/siteverify"))
                    .timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(data)).build();
            HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
            Map<?,?> check = GSON.fromJson(response.body(), Map.class);
            if (response.statusCode()!=200 || check==null || !Boolean.TRUE.equals(check.get("success")) || !"login".equals(check.get("action")))
                throw new ApiError(403, "Xác minh hết hạn hoặc không hợp lệ");
        }
    }

    private Map<String, Object> me(Session s) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>(PanelApi.rows("select username, vnd, tongnap, is_admin from account where id = ?", s.accountId).get(0));
        // avatar nhân vật: đầu đang hiện (cải trang ở ô 5 nếu có), như panel; đang online thì lấy đầu thật lúc này
        List<Map<String, Object>> chars = PanelApi.rows("select id, name, gender, head, items_body from player where account_id = ?", s.accountId);
        for (Map<String, Object> c : chars) {
            Object head = c.remove("head"), body = c.remove("items_body");
            nro.models.player.Player on = nro.models.server.Client.gI().getPlayer(((Number) c.remove("id")).longValue());
            c.put("avatar", on != null ? PanelApi.avatarOfHead(on.getHead()) : PanelApi.avatarOf(head, body));
        }
        m.put("characters", chars);
        return m;
    }

    /** Tên hiển thị: tên nhân vật của tài khoản, chưa có nhân vật thì tên tài khoản. */
    private static String author(Session s) throws Exception {
        List<Map<String, Object>> r = PanelApi.rows("select name from player where account_id = ? limit 1", s.accountId);
        return r.isEmpty() ? s.username : str(r.get(0).get("name"));
    }

    // ------------------------------------------------------------------ diễn đàn, tố cáo, báo lỗi, góp ý

    private Map<String, Object> posts(Session s, Map<String, String> q) throws Exception {
        String kind = str(q.get("kind"));
        if (!KINDS.contains(kind)) {
            throw new ApiError(400, "Sai mục");
        }
        if (!kind.equals("forum") && s == null) {
            throw new ApiError(401, "Vui lòng đăng nhập để xem phiếu của bạn");
        }
        int size = 15, page = Math.max(1, intv(q.getOrDefault("page", "1")));
        String where = kind.equals("forum") ? "kind = 'forum'" : "kind = ? and account_id = " + s.accountId;
        List<Object> argl = new ArrayList<>();
        if (!kind.equals("forum")) {
            argl.add(kind);
        }
        String f = str(q.get("f")), kw = str(q.get("q")).trim();
        if (kind.equals("forum") && f.equals("admin")) { // bài của ban quản trị
            where += " and account_id in (select id from account where is_admin = 1)";
        } else if (kind.equals("forum") && f.equals("mine")) {
            if (s == null) {
                throw new ApiError(401, "Đăng nhập để xem bài của bạn");
            }
            where += " and account_id = " + s.accountId;
        }
        if (!kw.isEmpty()) {
            String like = "%" + kw.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            where += " and (title like ? escape '!' or content like ? escape '!')";
            argl.add(like);
            argl.add(like);
        }
        Object[] args = argl.toArray();
        String select = "select (select count(*) from web_post_like l where l.post_id=web_post.id) likes, exists(select 1 from web_post_like l where l.post_id=web_post.id and l.account_id=" + (s == null ? -1 : s.accountId) + ") liked, photo, id, title, author, target, status, pinned, replies, left(content, 240) excerpt, "
                + "coalesce((select is_admin from account where account.id = web_post.account_id), 0) is_admin, date_format(created_at, '%d/%m/%Y %H:%i') created_at, "
                + "date_format(updated_at, '%d/%m/%Y %H:%i') updated_at from web_post where ";
        String order = " order by web_post.created_at desc, id desc"; // mới trên, cũ dưới (ghim chỉ là nhãn)
        boolean mixed = kind.equals("forum") && (f.isEmpty() || f.equals("all"));
        String admin = "exists(select 1 from account ac where ac.id=web_post.account_id and ac.is_admin=1)";
        List<Map<String,Object>> rows = new ArrayList<>();
        long pages = 1, total = 0;
        for (int group = 0; group < (mixed ? 2 : 1); group++) {
            int limit = mixed ? (group == 0 ? 2 : 8) : size;
            boolean fixedPins = mixed && group == 0; // trang Diễn đàn: chỉ 2 bài admin mới nhất (bài ghim trên), còn lại xem ở mục Bài của Admin
            String condition = where + (fixedPins ? " and " + admin : mixed ? " and not " + admin : "");
            long count = ((Number) PanelApi.rows("select count(*) n from web_post where " + condition, args).get(0).get("n")).longValue();
            total += fixedPins ? Math.min(count, limit) : count;
            if (!fixedPins) pages = Math.max(pages, (count + limit - 1) / limit);
            long offset = fixedPins ? 0 : (long)(page - 1) * limit;
            if (offset >= count) continue;
            List<Object> params = new ArrayList<>(argl);
            params.add(limit);
            params.add(offset);
            rows.addAll(PanelApi.rows(select + condition + order + " limit ? offset ?", params.toArray()));
        }
        return Map.of("rows", rows, "page", page, "pages", pages, "total", total);
    }

    private Map<String, Object> post(Session s, int id) throws Exception {
        List<Map<String, Object>> r = PanelApi.rows("select photo, id, kind, account_id, title, author, target, content, status, pinned, replies, "
                + "date_format(created_at, '%d/%m/%Y %H:%i') created_at from web_post where id = ?", id);
        if (r.isEmpty()) {
            throw new ApiError(404, "Bài viết không tồn tại");
        }
        Map<String, Object> p = new LinkedHashMap<>(r.get(0));
        boolean mine = s != null && intv(p.get("account_id")) == s.accountId;
        if (!"forum".equals(p.get("kind")) && !mine) {
            throw new ApiError(403, "Bạn không xem được phiếu này");
        }
        p.remove("account_id");
        p.put("mine", mine);
        p.put("replyList", PanelApi.rows("select author, is_admin, content, date_format(created_at, '%d/%m/%Y %H:%i') created_at from web_reply where post_id = ? order by id", id));
        return p;
    }

    private String validatedPhoto(String value) {
        if (value.isEmpty()) return null;
        String prefix = "data:image/jpeg;base64,";
        if (value.length() > 320000 || !value.startsWith(prefix)) throw new ApiError(400, "Ảnh không hợp lệ");
        try {
            byte[] bytes = java.util.Base64.getDecoder().decode(value.substring(prefix.length()));
            try (var in = new javax.imageio.stream.MemoryCacheImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
                var reader = javax.imageio.ImageIO.getImageReadersByFormatName("JPEG").next();
                try {
                    reader.setInput(in);
                    if (reader.getWidth(0) > 1200 || reader.getHeight(0) > 1200) throw new IllegalArgumentException();
                    var out = new java.io.ByteArrayOutputStream();
                    javax.imageio.ImageIO.write(reader.read(0), "jpg", out);
                    return prefix + java.util.Base64.getEncoder().encodeToString(out.toByteArray());
                } finally { reader.dispose(); }
            }
        } catch (Exception invalid) { throw new ApiError(400, "Không đọc được ảnh JPEG"); }
    }

    /** 2 bài mới nhất của admin (2 bài hiện ở trang Diễn đàn) được ghim; admin đăng bài mới thì bài cũ nhất trong 2 bài tự bỏ ghim */
    public static final String PIN_NEWEST = "update web_post p left join (select w.id from web_post w join account a on a.id = w.account_id and a.is_admin = 1 "
            + "where w.kind = 'forum' order by w.created_at desc, w.id desc limit 2) x on x.id = p.id set p.pinned = (x.id is not null) where p.kind = 'forum'";

    public static void pinNewestAdminPost() throws Exception {
        PanelApi.update(PIN_NEWEST);
    }

    private Map<String, Object> createPost(Session s, Map<String, Object> b) throws Exception {
        String kind = str(b.get("kind")), title = str(b.get("title")).trim(), content = str(b.get("content")).trim(), target = str(b.get("target")).trim();
        if (!KINDS.contains(kind)) {
            throw new ApiError(400, "Sai mục");
        }
        if (title.length() < 4 || title.length() > 150) {
            throw new ApiError(400, "Tiêu đề từ 4 đến 150 ký tự");
        }
        if (content.length() < 10 || content.length() > 5000) {
            throw new ApiError(400, "Nội dung từ 10 đến 5.000 ký tự");
        }
        if (kind.equals("report") && (target.isEmpty() || target.length() > 64)) {
            throw new ApiError(400, "Nhập tên nhân vật bị tố cáo");
        }
        limit("post:" + kind + ":" + s.accountId, 1, 30_000L, "Bạn đăng quá nhanh, đợi 30 giây");
        String photo = validatedPhoto(str(b.get("photo")));
        PanelApi.update("insert into web_post (kind, account_id, author, title, target, content, photo) values (?, ?, ?, ?, ?, ?, ?)",
                kind, s.accountId, author(s), title, kind.equals("report") ? target : null, content, photo);
        if (kind.equals("forum")) {
            pinNewestAdminPost();
        }
        statusCache = null;
        return Map.of("ok", true, "id", PanelApi.rows("select max(id) id from web_post where account_id = ?", s.accountId).get(0).get("id"));
    }

    private Map<String, Object> like(Session s, Map<String, Object> b) throws Exception {
        int id = intv(b.get("id"));
        if (PanelApi.rows("select id from web_post where id=? and kind='forum'", id).isEmpty()) {
            throw new ApiError(404, "Không tìm thấy bài diễn đàn");
        }
        if (intv(b.get("liked")) == 1) {
            PanelApi.update("insert ignore into web_post_like(post_id,account_id) values (?,?)", id, s.accountId);
        } else {
            PanelApi.update("delete from web_post_like where post_id=? and account_id=?", id, s.accountId);
        }
        return PanelApi.rows("select count(*) likes, coalesce(max(account_id=?),0) liked from web_post_like where post_id=?", s.accountId, id).get(0);
    }

    private Map<String, Object> reply(Session s, Map<String, Object> b) throws Exception {
        int id = intv(b.get("id"));
        String content = str(b.get("content")).trim();
        if (content.length() < 2 || content.length() > 2000) {
            throw new ApiError(400, "Bình luận từ 2 đến 2.000 ký tự");
        }
        List<Map<String, Object>> r = PanelApi.rows("select kind, account_id from web_post where id = ?", id);
        if (r.isEmpty()) {
            throw new ApiError(404, "Bài viết không tồn tại");
        }
        if (!"forum".equals(r.get(0).get("kind")) && intv(r.get(0).get("account_id")) != s.accountId) {
            throw new ApiError(403, "Bạn không trả lời được phiếu này");
        }
        limit("reply:" + s.accountId, 1, 10_000L, "Bạn bình luận quá nhanh, đợi 10 giây");
        PanelApi.update("insert into web_reply (post_id, account_id, author, content) values (?, ?, ?, ?)", id, s.accountId, author(s), content);
        PanelApi.update("update web_post set replies = replies + 1, updated_at = now() where id = ?", id);
        return Map.of("ok", true);
    }

    // ------------------------------------------------------------------ nạp ngọc

    private Map<String, Object> topupInfo() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bank", payosOn() ? Map.of("payos", true) : null);
        m.put("card", true); // chưa có cổng gạch thẻ thì admin tự kiểm tra thẻ trên panel (Config.properties: "De trong partner = admin tu kiem tra the")
        m.put("cardAuto", !conf("web.card.partner_id").isEmpty() && !conf("web.card.partner_key").isEmpty());
        m.put("bankAmounts", List.of(10000, 20000, 50000, 100000, 200000, 500000, 1000000));
        m.put("cardRate", cardRate());
        m.put("x3", nro.models.services_func.Input.napX3());
        m.put("amounts", List.of(10000, 20000, 50000, 100000, 200000, 500000));
        m.put("telcos", List.of("VIETTEL", "VINAPHONE", "MOBIFONE", "VNMOBI", "ZING", "GATE"));
        return m;
    }

    private int cardRate() {
        try {
            return Math.max(1, Math.min(100, Integer.parseInt(conf("web.card.rate").isEmpty() ? "100" : conf("web.card.rate"))));
        } catch (NumberFormatException e) {
            return 100;
        }
    }

    /** web.nap.auto.users=tk1,tk2 (Termux: phím W > 5): yêu cầu nạp của đúng các tài khoản này được duyệt ngay, để thử khi chạy local */
    private boolean napAuto(String username) {
        for (String u : conf("web.nap.auto.users").split(",")) {
            if (!u.isBlank() && u.trim().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Object> topupBank(Session s, Map<String, Object> b) throws Exception {
        if (!payosOn()) {
            throw new ApiError(400, "Máy chủ chưa mở nạp chuyển khoản");
        }
        int amount = intv(b.get("amount"));
        boolean test = amount == ADMIN_TEST_VND && isAdmin(s.accountId);
        if (!test && (amount < 10_000 || amount > 50_000_000)) {
            throw new ApiError(400, "Số tiền từ 10.000đ đến 50.000.000đ");
        }
        limit("topup:" + s.accountId, 3, 60_000L, "Tạo yêu cầu quá nhanh, đợi 1 phút");
        PanelApi.update("insert into web_topup (account_id, username, method, amount) values (?, ?, 'bank', ?)", s.accountId, s.username, amount);
        int id = intv(PanelApi.rows("select max(id) id from web_topup where account_id = ?", s.accountId).get(0).get("id"));
        String memo = "NAP" + id; // payOS: nội dung tối đa 9 ký tự với tài khoản ngân hàng không liên kết
        PanelApi.update("update web_topup set note = ? where id = ?", memo, id);
        if (napAuto(s.username)) {
            approve(id, amount, "Tự duyệt (máy chủ local)");
            return Map.of("ok", true, "id", id, "memo", memo, "amount", amount, "auto", true);
        }
        String back = conf("web.public.url").replaceAll("/+$", "");
        back = (back.isEmpty() ? "https://my.payos.vn" : back) + "/#/nap";
        long order = System.currentTimeMillis(); // mã đơn payOS không được trùng, kể cả khi CSDL làm lại từ đầu
        String sig = hmac(conf("web.payos.checksum_key"), "amount=" + amount + "&cancelUrl=" + back + "&description=" + memo + "&orderCode=" + order + "&returnUrl=" + back);
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("orderCode", order);
        req.put("amount", amount);
        req.put("description", memo);
        req.put("cancelUrl", back);
        req.put("returnUrl", back);
        req.put("expiredAt", System.currentTimeMillis() / 1000 + PAY_SECONDS); // hết 10 phút payOS tự huỷ link
        req.put("signature", sig);
        JsonObject res;
        try {
            res = payosCall("/v2/payment-requests", GSON.toJson(req));
        } catch (Exception e) {
            Logger.error("payOS tạo link: " + e + "\n");
            PanelApi.update("update web_topup set status = 2, note = ? where id = ? and status = 0", "Lỗi gọi payOS: " + e.getMessage(), id);
            throw new ApiError(400, "Không gọi được payOS: " + e.getMessage()); // không dùng 502: Worker hiểu là máy chủ tắt
        }
        JsonObject d = res.get("data") != null && res.get("data").isJsonObject() ? res.getAsJsonObject("data") : null;
        if (d == null || !"00".equals(res.get("code").getAsString())) {
            PanelApi.update("update web_topup set status = 2, note = ? where id = ? and status = 0", "payOS từ chối: " + res.get("desc"), id);
            Logger.error("payOS từ chối: " + res + "\n");
            throw new ApiError(400, "payOS từ chối: " + (res.get("desc") == null ? "" : res.get("desc").getAsString()));
        }
        PanelApi.update("update web_topup set payos_link = ? where id = ?", d.get("paymentLinkId").getAsString(), id);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ok", true);
        r.put("id", id);
        r.put("memo", d.get("description").getAsString());
        r.put("amount", amount);
        r.put("bank", d.get("bin").getAsString());
        r.put("account", d.get("accountNumber").getAsString());
        r.put("owner", d.get("accountName").getAsString());
        r.put("checkout", d.get("checkoutUrl").getAsString());
        r.put("qr", d.get("qrCode").getAsString());
        r.put("seconds", PAY_SECONDS);
        return r;
    }

    static final int PAY_SECONDS = 600;

    /** Trang nạp hỏi trạng thái mỗi vài giây; quá 10 phút chưa trả thì huỷ. */
    private Map<String, Object> topupStatus(Session s, int id) throws Exception {
        List<Map<String, Object>> r = PanelApi.rows("select status, credited, note, timestampdiff(second, created_at, now()) age from web_topup where id = ? and account_id = ?", id, s.accountId);
        if (r.isEmpty()) {
            throw new ApiError(404, "Không có yêu cầu nạp này");
        }
        if (intv(r.get(0).get("status")) == 0 && intv(r.get(0).get("age")) > PAY_SECONDS + 15) {
            return topupCancel(s, id, true);
        }
        return Map.of("status", intv(r.get(0).get("status")), "credited", intv(r.get(0).get("credited")), "note", str(r.get(0).get("note")));
    }

    private Map<String, Object> topupCancel(Session s, int id, boolean expired) throws Exception {
        List<Map<String, Object>> r = PanelApi.rows("select payos_link from web_topup where id = ? and account_id = ? and method = 'bank'", id, s.accountId);
        if (r.isEmpty()) {
            throw new ApiError(404, "Không có yêu cầu nạp này");
        }
        String note = expired ? "Hết thời gian thanh toán (10 phút)" : "Đã huỷ thanh toán";
        if (PanelApi.update("update web_topup set status = 2, note = ?, updated_at = now() where id = ? and status = 0", note, id) > 0 && !str(r.get(0).get("payos_link")).isEmpty()) {
            try { // huỷ luôn link bên payOS để không quét mã cũ được nữa
                payosCall("/v2/payment-requests/" + str(r.get(0).get("payos_link")) + "/cancel", GSON.toJson(Map.of("cancellationReason", note)));
            } catch (Exception e) {
                Logger.error("payOS huỷ link: " + e + "\n");
            }
        }
        List<Map<String, Object>> now = PanelApi.rows("select status, credited, note from web_topup where id = ?", id);
        return Map.of("status", intv(now.get(0).get("status")), "credited", intv(now.get(0).get("credited")), "note", str(now.get(0).get("note")));
    }

    private Map<String, Object> topupCard(Session s, Map<String, Object> b) throws Exception {
        String telco = str(b.get("telco")).toUpperCase(), serial = str(b.get("serial")).replaceAll("\\s", ""), code = str(b.get("code")).replaceAll("\\s", "");
        int amount = intv(b.get("amount"));
        if (!((List<?>) topupInfo().get("telcos")).contains(telco) || !((List<?>) topupInfo().get("amounts")).contains(amount)) {
            throw new ApiError(400, "Chọn nhà mạng và mệnh giá");
        }
        if (!serial.matches("[0-9A-Za-z]{6,20}") || !code.matches("[0-9A-Za-z]{6,20}")) {
            throw new ApiError(400, "Số seri và mã thẻ chỉ gồm chữ số / chữ cái, 6 - 20 ký tự");
        }
        if (!PanelApi.rows("select 1 from web_topup where method = 'card' and serial = ? and code = ? and status <> 2", serial, code).isEmpty()) {
            throw new ApiError(400, "Thẻ này đã được gửi");
        }
        limit("topup:" + s.accountId, 3, 60_000L, "Nạp quá nhanh, đợi 1 phút");
        PanelApi.update("insert into web_topup (account_id, username, method, amount, telco, serial, code) values (?, ?, 'card', ?, ?, ?, ?)",
                s.accountId, s.username, amount, telco, serial, code);
        int id = intv(PanelApi.rows("select max(id) id from web_topup where account_id = ? and method = 'card'", s.accountId).get(0).get("id"));
        if (napAuto(s.username)) {
            approve(id, amount, "Tự duyệt (máy chủ local)");
        } else if (!conf("web.card.partner_id").isEmpty() && !conf("web.card.partner_key").isEmpty()) {
            sendCard(id, telco, serial, code, amount);
        } else {
            PanelApi.update("update web_topup set note = 'Chờ admin kiểm tra thẻ' where id = ?", id);
        }
        return Map.of("ok", true, "id", id);
    }

    /** Gửi thẻ sang cổng gạch thẻ (giao thức chargingws/v2): sign = md5(partner_key + code + serial). */
    private void sendCard(int id, String telco, String serial, String code, int amount) {
        try {
            String url = conf("web.card.url").isEmpty() ? "https://thesieure.com/chargingws/v2" : conf("web.card.url");
            Map<String, String> f = new LinkedHashMap<>();
            f.put("telco", telco);
            f.put("code", code);
            f.put("serial", serial);
            f.put("amount", String.valueOf(amount));
            f.put("request_id", String.valueOf(id));
            f.put("partner_id", conf("web.card.partner_id"));
            f.put("sign", md5(conf("web.card.partner_key") + code + serial));
            f.put("command", "charging");
            StringBuilder body = new StringBuilder();
            for (Map.Entry<String, String> e : f.entrySet()) {
                body.append(body.length() > 0 ? "&" : "").append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
            }
            HttpResponse<String> res = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build().send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
            Map<String, Object> r = GSON.fromJson(res.body(), new TypeToken<Map<String, Object>>() {
            }.getType());
            int st = r == null ? -1 : intv(r.get("status"));
            String msg = r == null ? "Cổng thẻ không phản hồi" : str(r.get("message"));
            if (st == 99) {
                PanelApi.update("update web_topup set note = 'Đang chờ cổng thẻ xử lý' where id = ?", id);
            } else if (st == 1 || st == 2) {
                finishCard(id, st, intv(r.get("value")), msg);
            } else {
                PanelApi.update("update web_topup set status = 2, note = ?, updated_at = now() where id = ? and status = 0", "Thẻ lỗi: " + msg, id);
            }
        } catch (Exception e) {
            Logger.error("Gửi thẻ cào #" + id + ": " + e.getMessage() + "\n");
            try {
                PanelApi.update("update web_topup set note = 'Chưa gửi được sang cổng thẻ, admin sẽ kiểm tra' where id = ?", id);
            } catch (Exception ignored) {
            }
        }
    }

    /** Cổng thẻ gọi về khi xử lý xong: kiểm tra callback_sign = md5(partner_key + code + serial). */
    private void cardCallback(HttpExchange ex) throws Exception {
        Map<String, String> q = new HashMap<>(PanelServer.query(ex));
        if ("POST".equals(ex.getRequestMethod())) {
            String raw = new String(ex.getRequestBody().readNBytes(16_000), StandardCharsets.UTF_8).trim();
            if (raw.startsWith("{")) {
                Map<String, Object> m = GSON.fromJson(raw, new TypeToken<Map<String, Object>>() {
                }.getType());
                if (m != null) {
                    m.forEach((k, v) -> q.put(k, v instanceof Double d && d == Math.floor(d) ? String.valueOf(d.longValue()) : str(v)));
                }
            } else {
                for (String kv : raw.split("&")) {
                    String[] a = kv.split("=", 2);
                    if (a.length == 2) {
                        q.put(java.net.URLDecoder.decode(a[0], StandardCharsets.UTF_8), java.net.URLDecoder.decode(a[1], StandardCharsets.UTF_8));
                    }
                }
            }
        }
        int id = intv(q.get("request_id"));
        List<Map<String, Object>> r = PanelApi.rows("select code, serial from web_topup where id = ? and method = 'card'", id);
        String key = conf("web.card.partner_key");
        if (r.isEmpty() || key.isEmpty() || !MessageDigest.isEqual(md5(key + r.get(0).get("code") + r.get(0).get("serial")).getBytes(StandardCharsets.UTF_8),
                str(q.get("callback_sign")).toLowerCase().getBytes(StandardCharsets.UTF_8))) {
            send(ex, 403, Map.of("error", "sai chữ ký"));
            return;
        }
        int st = intv(q.get("status"));
        if (st == 1 || st == 2) {
            finishCard(id, st, intv(q.get("value")), str(q.get("message")));
        } else if (st != 99) {
            PanelApi.update("update web_topup set status = 2, note = ?, updated_at = now() where id = ? and status = 0", "Thẻ lỗi: " + str(q.get("message")), id);
        }
        send(ex, 200, Map.of("ok", true));
    }


    /** 30 lần gọi webhook payOS gần nhất (cả lần bị từ chối) để xem trên panel. */
    public static final java.util.Deque<Map<String, Object>> HOOK_LOG = new java.util.concurrent.ConcurrentLinkedDeque<>();

    private static void hookLog(int code, String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("time", java.time.LocalDateTime.now().withNano(0).toString().replace('T', ' '));
        m.put("code", code);
        m.put("message", msg);
        HOOK_LOG.addFirst(m);
        while (HOOK_LOG.size() > 30) {
            HOOK_LOG.pollLast();
        }
    }

    /**
     * Webhook payOS: kiểm chữ ký HMAC-SHA256 (checksum key) trên data, tìm yêu cầu nạp theo paymentLinkId rồi duyệt theo số tiền thật.
     * web_bank_txn (khoá theo orderCode) để payOS gửi lại nhiều lần cũng chỉ cộng 1 lần. Lần gọi thử của payOS khi đăng ký webhook trả 200.
     */
    private void payosCallback(HttpExchange ex) throws Exception {
        JsonObject t;
        try {
            t = new JsonParser().parse(new String(ex.getRequestBody().readNBytes(32_000), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            t = null;
        }
        if (!"POST".equals(ex.getRequestMethod()) || t == null || t.get("data") == null || !t.get("data").isJsonObject() || t.get("signature") == null) {
            hookLog(400, "Thiếu dữ liệu giao dịch");
            send(ex, 400, Map.of("success", false, "message", "thiếu dữ liệu"));
            return;
        }
        JsonObject d = t.getAsJsonObject("data");
        String key = conf("web.payos.checksum_key");
        if (key.isEmpty() || !MessageDigest.isEqual(hmac(key, payosSignData(d)).getBytes(StandardCharsets.UTF_8),
                t.get("signature").getAsString().toLowerCase().getBytes(StandardCharsets.UTF_8))) {
            hookLog(401, key.isEmpty() ? "Từ chối: chưa điền web.payos.checksum_key (panel > Cấu hình)" : "Từ chối: sai chữ ký (checksum key khác payOS?)");
            send(ex, 401, Map.of("success", false, "message", "sai chữ ký"));
            return;
        }
        String result = payosPaid(d);
        send(ex, 200, Map.of("success", true, "message", result));
    }

    /** Ghi nhận 1 khoản payOS đã nhận tiền (webhook hoặc tự hỏi payOS) rồi duyệt đúng 1 lần (khoá theo orderCode trong web_bank_txn). */
    private static String payosPaid(JsonObject d) throws Exception {
        String link = d.get("paymentLinkId") == null || d.get("paymentLinkId").isJsonNull() ? "" : d.get("paymentLinkId").getAsString();
        long order = d.get("orderCode").getAsLong(), amount = d.get("amount").getAsLong();
        String content = d.get("description") == null || d.get("description").isJsonNull() ? "" : d.get("description").getAsString();
        List<Map<String, Object>> r = PanelApi.rows("select id, amount, status from web_topup where method = 'bank' and payos_link = ?", link);
        if (r.isEmpty()) { // payOS gọi thử khi đăng ký webhook (dữ liệu mẫu), hoặc link không phải của server này
            hookLog(200, "Webhook thử / không có yêu cầu nạp cho link " + link + " (đơn " + order + ")");
            return "OK";
        }
        int id = intv(r.get(0).get("id"));
        try {
            PanelApi.update("insert into web_bank_txn (sepay_id, gateway, account_number, amount, content, transfer_type, reference_code, txn_time) values (?, ?, ?, ?, ?, ?, ?, ?)",
                    order, "payOS", d.get("accountNumber") == null ? "" : d.get("accountNumber").getAsString(), amount, content.length() > 500 ? content.substring(0, 500) : content,
                    "in", d.get("reference") == null ? "" : d.get("reference").getAsString(), d.get("transactionDateTime") == null ? "" : d.get("transactionDateTime").getAsString());
        } catch (java.sql.SQLException dup) {
            if (dup.getErrorCode() != 1062 && !(dup instanceof java.sql.SQLIntegrityConstraintViolationException)) {
                throw dup;
            }
            hookLog(200, "Đơn " + order + " đã xử lý trước đó (payOS gửi lại)");
            return "đã xử lý trước đó";
        }
        String result;
        if (amount <= 0) {
            result = "Số tiền 0";
        } else if (intv(r.get(0).get("status")) == 1) {
            result = "Yêu cầu NAP" + id + " đã được xử lý trước đó";
        } else if (intv(r.get(0).get("status")) == 2 && PanelApi.update("update web_topup set status = 0 where id = ? and status = 2", id) <= 0) {
            result = "Không mở lại được NAP" + id;
        } else if (approve(id, (int) Math.min(amount, Integer.MAX_VALUE), "payOS tự duyệt (đơn " + order + ")"
                + (amount != intv(r.get(0).get("amount")) ? ", chuyển " + amount + "đ khác số tiền yêu cầu" : ""))) {
            result = "OK";
            PanelApi.update("update web_bank_txn set topup_id = ? where sepay_id = ?", id, order);
        } else {
            result = "Không duyệt được NAP" + id;
        }
        PanelApi.update("update web_bank_txn set result = ? where sepay_id = ?", result, order);
        hookLog(200, "Đơn " + order + " NAP" + id + " (" + amount + "đ): " + result);
        return result;
    }

    /**
     * Tự duyệt không cần webhook (máy chủ Termux / mạng nhà không nhận được webhook): cứ 15 giây hỏi payOS các yêu cầu chuyển khoản
     * đang chờ trong 15 phút gần nhất. Đã trả → duyệt như webhook; payOS báo huỷ / hết hạn → đánh dấu huỷ.
     */
    private static void payosPoll() {
        if (!payosOn()) {
            return;
        }
        try {
            for (Map<String, Object> r : PanelApi.rows("select id, payos_link from web_topup where method = 'bank' and status = 0 and payos_link is not null"
                    + " and created_at > now() - interval 15 minute")) {
                JsonObject res = payosCall("/v2/payment-requests/" + str(r.get("payos_link")), null);
                if (res.get("data") == null || !res.get("data").isJsonObject()) {
                    continue;
                }
                JsonObject l = res.getAsJsonObject("data");
                String st = l.get("status") == null ? "" : l.get("status").getAsString();
                long paid = l.get("amountPaid") == null || l.get("amountPaid").isJsonNull() ? 0 : l.get("amountPaid").getAsLong();
                if ("PAID".equals(st) && paid > 0) {
                    JsonObject d = new JsonObject();
                    d.addProperty("paymentLinkId", str(r.get("payos_link")));
                    d.add("orderCode", l.get("orderCode"));
                    d.addProperty("amount", paid);
                    if (l.get("transactions") != null && l.get("transactions").isJsonArray() && l.getAsJsonArray("transactions").size() > 0) {
                        JsonObject t = l.getAsJsonArray("transactions").get(0).getAsJsonObject();
                        for (String k : new String[]{"description", "accountNumber", "reference", "transactionDateTime"}) {
                            if (t.get(k) != null && !t.get(k).isJsonNull()) {
                                d.add(k, t.get(k));
                            }
                        }
                    }
                    payosPaid(d);
                } else if ("CANCELLED".equals(st) || "EXPIRED".equals(st)) {
                    PanelApi.update("update web_topup set status = 2, note = ?, updated_at = now() where id = ? and status = 0",
                            "CANCELLED".equals(st) ? "Đã huỷ thanh toán" : "Hết thời gian thanh toán (10 phút)", r.get("id"));
                }
            }
        } catch (Exception e) {
            Logger.error("payOS tự kiểm tra: " + e.getMessage() + "\n");
        }
    }

    /** Thẻ đúng (1) hoặc sai mệnh giá (2): cộng theo mệnh giá thật nhân tỉ lệ web.card.rate %. */
    private void finishCard(int id, int st, int value, String msg) throws Exception {
        int credit = (int) ((long) Math.max(0, value) * cardRate() / 100);
        if (credit <= 0) {
            PanelApi.update("update web_topup set status = 2, note = ?, updated_at = now() where id = ? and status = 0", "Thẻ lỗi: " + msg, id);
            return;
        }
        approve(id, credit, st == 2 ? "Sai mệnh giá, thẻ thật " + value + "đ" : "Thẻ đúng");
    }

    /**
     * Duyệt 1 yêu cầu nạp (dùng cho cả panel): đánh dấu thành công đúng 1 lần rồi cộng tiền vào account.vnd + tongnap, cập nhật luôn
     * người đang online. Trả về false nếu yêu cầu đã được xử lý trước đó.
     */
    /** Gói thử nạp chuyển khoản chỉ tài khoản admin thấy trên web. */
    static final int ADMIN_TEST_VND = 2_000, ADMIN_TEST_GEM = 100_000;

    static boolean isAdmin(int accountId) throws Exception {
        List<Map<String, Object>> r = PanelApi.rows("select is_admin + 0 a from account where id = ?", accountId); // tinyint(1) đọc ra Boolean
        return !r.isEmpty() && intv(r.get(0).get("a")) == 1;
    }

    public static boolean approve(int id, int credit, String note) throws Exception {
        if (credit <= 0) {
            return false;
        }
        int gem = nro.models.services_func.Input.napGem(credit);
        int rest = credit - nro.models.services_func.Input.napGemUsed(credit); // phần lẻ dưới 10.000đ để lại số dư
        List<Map<String, Object>> r = PanelApi.rows("select account_id, method, amount from web_topup where id = ?", id);
        if (r.isEmpty()) {
            return false;
        }
        int acc = intv(r.get(0).get("account_id"));
        if (credit == ADMIN_TEST_VND && intv(r.get(0).get("amount")) == ADMIN_TEST_VND && "bank".equals(r.get(0).get("method")) && isAdmin(acc)) {
            gem = ADMIN_TEST_GEM; // gói thử của admin: 2.000đ = 100.000 ngọc
            rest = 0;
        }
        Player on = Client.gI().getPlayerByUser(acc);
        // offline: ngọc chờ ở gem_pending, cộng + báo khi đăng nhập (claimPendingGem)
        if (PanelApi.update("update web_topup set status = 1, ep_given = 1, box_given = ?, credited = ?, ve = ?, gem_pending = ?, note = ?, updated_at = now() where id = ? and status = 0",
                gem >= BOX_MIN_GEM ? 0 : 1, credit, nro.models.services_func.Input.veNap(credit), on == null ? gem : 0, note + (gem > 0 ? ", " + gem + " ngọc" : ""), id) <= 0) {
            return false;
        }
        PanelApi.update("update account set vnd = vnd + ?, tongnap = tongnap + ? where id = ?", rest, credit, acc);
        if (on != null) {
            if (on.getSession() != null) {
                on.getSession().vnd += rest;
                on.getSession().tongnap += credit;
            }
            giveGem(on, gem);
            if (gem >= BOX_MIN_GEM) {
                claimTopupBoxes(on);
            }
        }
        return true;
    }

    /** Mỗi lần nạp qua web (từ 10.000đ, có ra ngọc) được 1 Hộp quà đầu tháng; offline / hành trang đầy thì nhận ở lần vào game sau. */
    public static final int HOP_QUA_DAU_THANG = 2011;
    public static final int VE_TANG_NGOC = 718;
    public static final int BOX_MIN_GEM = 10; // đơn nạp từ 10 ngọc mới tặng hộp

    private static void claimTopupBoxes(Player pl) {
        if (pl == null || pl.getSession() == null) {
            return;
        }
        try {
            // box_given: 0 = chưa nhận gì, 2 = đã nhận danh hiệu (hộp chờ hành trang trống), 1 = xong
            for (Map<String, Object> r : PanelApi.rows("select id, ve from web_topup where account_id = ? and status = 1 and box_given in (0, 2)", pl.getSession().userId)) {
                synchronized (pl) {
                    if (PanelApi.update("update web_topup set box_given = 2 where id = ? and box_given = 0", r.get("id")) > 0) {
                        nro.models.player_badges.BadgesService.giveBadge(pl, 228, 30, true); // Fan cứng +30 ngày (cộng dồn) vào thẳng mục danh hiệu
                        nro.models.services.Service.gI().sendThongBao(pl, "Bạn nhận được Danh hiệu Fan cứng (30 ngày)");
                    }
                    int ve = intv(r.get("ve")); // vé tặng ngọc chốt lúc duyệt nạp
                    int need = 1 + (ve > 0 && nro.models.services.InventoryService.gI().findItemBag(pl, VE_TANG_NGOC) == null ? 1 : 0);
                    if (nro.models.services.InventoryService.gI().getCountEmptyBag(pl) < need) {
                        nro.models.services.Service.gI().sendThongBao(pl, "Hành trang cần " + need + " ô trống để nhận quà nạp (nhận ở lần vào game sau)");
                        return;
                    }
                    if (PanelApi.update("update web_topup set box_given = 1 where id = ? and box_given = 2", r.get("id")) <= 0) {
                        continue; // đã nhận ở luồng khác
                    }
                    nro.models.item.Item it = nro.models.services.Event2026Service.gI().createItem(HOP_QUA_DAU_THANG, 1, 30);
                    it.itemOptions.add(0, new nro.models.item.Item.ItemOption(30, 0)); // Không giao dịch, trên dòng hạn sử dụng
                    nro.models.services.InventoryService.gI().addItemBag(pl, it);
                    if (ve > 0) {
                        nro.models.item.Item veIt = nro.models.services.ItemService.gI().createNewItem((short) VE_TANG_NGOC, ve);
                        veIt.itemOptions.add(new nro.models.item.Item.ItemOption(30, 0)); // Không thể giao dịch
                        nro.models.services.InventoryService.gI().addItemBag(pl, veIt);
                    }
                    nro.models.services.InventoryService.gI().sendItemBags(pl);
                    nro.models.services.Service.gI().sendThongBao(pl, "Bạn nhận được Hộp quà đầu tháng" + (ve > 0 ? " và " + ve + " vé tặng ngọc" : ""));
                }
            }
        } catch (Exception e) {
            nro.models.utils.Logger.error("Phát Hộp quà đầu tháng: " + e.getMessage() + "\n");
        }
    }

    /** Gọi khi nhân vật vào game: cộng ngọc của các lần nạp lúc offline rồi báo. */
    public static void claimPendingGem(Player pl) {
        if (pl == null || pl.getSession() == null) {
            return;
        }
        try {
            int total = 0;
            for (Map<String, Object> r : PanelApi.rows("select id, gem_pending from web_topup where account_id = ? and gem_pending > 0", pl.getSession().userId)) {
                if (PanelApi.update("update web_topup set gem_pending = 0, ep_given = 1 where id = ? and gem_pending > 0", r.get("id")) > 0) {
                    total += intv(r.get("gem_pending"));
                }
            }
            giveGem(pl, total);
            claimTopupBoxes(pl);
            // bù điểm sự kiện cho các lần nạp trước khi có "1 ngọc nạp = 1 điểm": mỗi lệnh 1 lần, không thông báo
            int ep = 0;
            for (Map<String, Object> r : PanelApi.rows("select id, credited, note from web_topup where account_id = ? and status = 1 and ep_given = 0 and gem_pending = 0", pl.getSession().userId)) {
                if (PanelApi.update("update web_topup set ep_given = 1 where id = ? and ep_given = 0", r.get("id")) > 0) {
                    ep += gemOf(intv(r.get("credited")), str(r.get("note")));
                }
            }
            if (ep > 0 && pl.event != null) {
                pl.event.addEventPoint(ep);
                nro.models.utils.Logger.log("Bù " + ep + " điểm sự kiện nạp cũ cho " + pl.name + "\n");
            }
        } catch (Exception e) {
            nro.models.utils.Logger.error("Cộng ngọc nạp chờ: " + e.getMessage() + "\n");
        }
    }

    /** Số ngọc 1 lệnh nạp cũ đã cho: ghi trong note ("..., 195 ngọc"), không có thì tính theo bảng quy đổi gốc (không x3). */
    static int gemOf(int credited, String note) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) ngọc").matcher(note == null ? "" : note);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        int gem = 0, vnd = credited;
        int[][] t = nro.models.services_func.Input.NAP_GEM;
        for (int k = t.length - 1; k >= 0; k--) {
            gem += (vnd / t[k][0]) * t[k][1];
            vnd %= t[k][0];
        }
        return gem;
    }

    private static void giveGem(Player pl, int gem) {
        if (gem <= 0) {
            return;
        }
        pl.inventory.gem += gem;
        nro.models.task.BadgesTaskService.updateCountBagesTask(pl, nro.models.consts.ConstTaskBadges.DAI_GIA_MOI_NHU, gem); // danh hiệu Đại Gia Mới Nhú: nạp 3250 ngọc
        // 1 ngọc nạp = 1 điểm sự kiện (điểm Quy Lão, dùng đổi quà Quy Lão và mua VIP Tori Bot)
        if (pl.event != null) {
            pl.event.addEventPoint(gem);
        }
        nro.models.services.Service.gI().sendMoney(pl);
        nro.models.services.Service.gI().sendThongBao(pl, "Bạn đã nạp " + nro.models.utils.Util.numberToMoney(gem) + " ngọc vào tài khoản");
    }

    // ------------------------------------------------------------------ tiện ích

    private static String md5(String s) {
        try {
            StringBuilder sb = new StringBuilder();
            for (byte x : MessageDigest.getInstance("MD5").digest(s.getBytes(StandardCharsets.UTF_8))) {
                sb.append(String.format("%02x", x));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    static int intv(Object o) {
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return (int) Double.parseDouble(str(o).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
