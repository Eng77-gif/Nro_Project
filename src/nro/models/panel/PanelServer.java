package nro.models.panel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import nro.models.utils.Logger;

/**
 * Panel web quản lý server (chạy chung tiến trình với server game, dùng HttpServer có sẵn của JDK).
 * Cấu hình trong Config.properties: panel.enable, panel.host, panel.port, panel.user, panel.pass.
 * Giao diện: data/panel/index.html. API: /api/... (JSON), ảnh icon: /icon/{iconId}.
 */
public class PanelServer {

    private static PanelServer instance;
    static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private HttpServer http;
    private String user = "admin";
    private String passHash;
    private int port = 8088;
    private String host = "0.0.0.0";
    private final Map<String, Long> sessions = new ConcurrentHashMap<>();
    private final Map<String, int[]> failed = new ConcurrentHashMap<>(); // ip -> {số lần sai, phút}
    private final SecureRandom random = new SecureRandom();
    private final PanelApi api = new PanelApi(this);

    /** Nhật ký console gần nhất cho trang "Nhật ký" */
    static final LogBuffer LOG = new LogBuffer(3000);

    public static PanelServer gI() {
        if (instance == null) {
            instance = new PanelServer();
        }
        return instance;
    }

    public void start() {
        try {
            Properties p = new Properties();
            try (InputStream in = new FileInputStream("Config.properties")) {
                p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
            if ("false".equalsIgnoreCase(p.getProperty("panel.enable", "true").trim())) {
                Logger.log(Logger.YELLOW, "Panel web đang tắt (panel.enable=false)\n");
                return;
            }
            port = Integer.parseInt(p.getProperty("panel.port", "8088").trim());
            host = p.getProperty("panel.host", "0.0.0.0").trim();
            user = p.getProperty("panel.user", "admin").trim();
            String pass = p.getProperty("panel.pass", "").trim();
            if (pass.isEmpty()) {
                pass = Long.toString(Math.abs(random.nextLong()), 36);
                Logger.log(Logger.YELLOW, "Panel web: chưa đặt panel.pass trong Config.properties, mật khẩu tạm lần này: " + pass + "\n");
            }
            passHash = sha256(pass);
            captureConsole();
            http = HttpServer.create(new InetSocketAddress(host, port), 0);
            http.setExecutor(Executors.newFixedThreadPool(4, r -> {
                Thread t = new Thread(r, "Panel web");
                t.setDaemon(true);
                return t;
            }));
            http.createContext("/", this::handle);
            http.start();
            Logger.success("Panel web quản lý: http://" + (host.equals("0.0.0.0") ? "<ip máy chủ>" : host) + ":" + port + "/ (tài khoản " + user + ")\n");
        } catch (Exception e) {
            Logger.error("Không mở được panel web: " + e.getMessage() + "\n");
        }
    }

    public void stop() {
        if (http != null) {
            http.stop(0);
        }
    }

    // ------------------------------------------------------------------ định tuyến

    private void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                handleApi(ex, path.substring(5));
            } else if (path.startsWith("/icon/")) {
                serveIcon(ex, path.substring(6));
            } else if (path.startsWith("/mobimg/")) { // ảnh quái (PNG trong data/mob/x2/{id})
                String d = path.substring(8).replaceAll("[^0-9]", "");
                byte[] png = PanelLooks.mobPng(d.isEmpty() ? -1 : Integer.parseInt(d));
                ex.getResponseHeaders().add("Cache-Control", "max-age=3600");
                sendText(ex, 200, "image/png", png);
            } else if (path.startsWith("/tile/")) { // ô đất bản đồ: /tile/{tileId}/{giá trị ô} -> data/res/x2/{tileId}${giá trị}
                String[] a = path.substring(6).split("/");
                serveFile(ex, "data/res/x2/" + a[0].replaceAll("[^0-9]", "") + "$" + (a.length > 1 ? a[1].replaceAll("[^0-9]", "") : ""));
            } else if (path.startsWith("/skillfx/")) { // ảnh hiệu ứng chiêu của client (dải khung dọc) cho sân khấu boss
                serveFile(ex, "data/panel/skillfx/e_" + path.substring(9).replaceAll("[^0-9]", "") + ".png");
            } else if (path.equals("/app/panel.json") || path.equals("/app/panel.apk")) { // bản app Android mới nhất (data/panel/app), app tự kiểm tra và cập nhật
                File f = new File("data/panel/app/" + path.substring(5));
                if (f.isFile()) {
                    ex.getResponseHeaders().add("Cache-Control", "no-cache");
                    sendText(ex, 200, path.endsWith(".json") ? "application/json; charset=utf-8" : "application/vnd.android.package-archive", Files.readAllBytes(f.toPath()));
                } else {
                    ex.sendResponseHeaders(404, -1);
                }
            } else if (path.startsWith("/fx/eff/")) {
                serveFile(ex, "data/effect/x2/ImgEffect_" + path.substring(8).replaceAll("[^0-9]", "") + ".png");
            } else if (path.startsWith("/mount/")) { // ảnh thú cưỡi mount_{part}_{0|1}
                String[] a = path.substring(7).split("/");
                serveFile(ex, "data/img_by_name/x2/mount_" + a[0].replaceAll("[^0-9]", "") + "_" + (a.length > 1 && a[1].equals("1") ? 1 : 0) + ".png");
            } else if (path.startsWith("/ibn/")) { // ảnh theo tên (aura_, mount_...), dải khung dọc
                serveFile(ex, "data/img_by_name/x2/" + path.substring(5).replaceAll("[^A-Za-z0-9_]", "") + ".png");
            } else if (path.startsWith("/fx/aura/")) {
                serveAura(ex, path.substring(9).replaceAll("[^0-9]", ""));
            } else {
                serveStatic(ex);
            }
        } catch (Exception e) {
            try {
                sendJson(ex, 500, Map.of("error", String.valueOf(e.getMessage())));
            } catch (Exception ignored) {
            }
        } finally {
            ex.close();
        }
    }

    private void handleApi(HttpExchange ex, String route) throws Exception {
        String method = ex.getRequestMethod();
        Map<String, String> q = query(ex);
        Map<String, Object> body = new HashMap<>();
        if ("POST".equals(method)) {
            byte[] raw = ex.getRequestBody().readNBytes(2_000_000);
            if (raw.length > 0) {
                Map<String, Object> m = GSON.fromJson(new String(raw, StandardCharsets.UTF_8), new TypeToken<Map<String, Object>>() {
                }.getType());
                if (m != null) {
                    body = m;
                }
            }
            // chống CSRF: chỉ nhận yêu cầu từ trang panel (fetch gửi kèm header này)
            if (!"panel".equals(ex.getRequestHeaders().getFirst("X-Panel"))) {
                sendJson(ex, 403, Map.of("error", "Thiếu header X-Panel"));
                return;
            }
        }
        if (route.equals("login")) {
            login(ex, body);
            return;
        }
        String token = cookie(ex, "panel_token");
        Long exp = token == null ? null : sessions.get(token);
        if (exp == null || exp < System.currentTimeMillis()) {
            sendJson(ex, 401, Map.of("error", "Chưa đăng nhập"));
            return;
        }
        sessions.put(token, System.currentTimeMillis() + 12 * 3600_000L);
        if (route.equals("logout")) {
            sessions.remove(token);
            ex.getResponseHeaders().add("Set-Cookie", "panel_token=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
            sendJson(ex, 200, Map.of("ok", true));
            return;
        }
        if ("POST".equals(method)) {
            audit(ex, route, body);
        }
        Object res = api.route(route, method, q, body);
        sendJson(ex, 200, res);
    }

    private void login(HttpExchange ex, Map<String, Object> body) throws Exception {
        String ip = ex.getRemoteAddress().getAddress().getHostAddress();
        int minute = (int) (System.currentTimeMillis() / 60_000);
        int[] f = failed.get(ip);
        if (f != null && minute - f[1] < 5 && f[0] >= 5) {
            sendJson(ex, 429, Map.of("error", "Sai mật khẩu quá nhiều lần, thử lại sau 5 phút"));
            return;
        }
        String u = String.valueOf(body.getOrDefault("user", ""));
        String pw = String.valueOf(body.getOrDefault("pass", ""));
        if (!u.equals(user) || !MessageDigest.isEqual(sha256(pw).getBytes(), passHash.getBytes())) {
            failed.put(ip, f == null || minute - f[1] >= 5 ? new int[]{1, minute} : new int[]{f[0] + 1, f[1]});
            appendAudit(ip + " đăng nhập sai (" + u + ")");
            sendJson(ex, 401, Map.of("error", "Sai tài khoản hoặc mật khẩu"));
            return;
        }
        failed.remove(ip);
        byte[] b = new byte[24];
        random.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format("%02x", x));
        }
        String token = sb.toString();
        sessions.put(token, System.currentTimeMillis() + 12 * 3600_000L);
        ex.getResponseHeaders().add("Set-Cookie", "panel_token=" + token + "; Path=/; HttpOnly; SameSite=Strict");
        appendAudit(ip + " đăng nhập");
        sendJson(ex, 200, Map.of("ok", true, "user", user));
    }

    // ------------------------------------------------------------------ tệp tĩnh

    private void serveStatic(HttpExchange ex) throws IOException {
        File f = new File("data/panel/index.html");
        if (!f.exists()) {
            sendText(ex, 404, "text/plain; charset=utf-8", "Thiếu data/panel/index.html".getBytes(StandardCharsets.UTF_8));
            return;
        }
        ex.getResponseHeaders().add("Cache-Control", "no-cache");
        sendText(ex, 200, "text/html; charset=utf-8", Files.readAllBytes(f.toPath()));
    }

    /** Khung đầu của aura (ảnh aura là dải nhiều khung xếp dọc; ghép lớp sau _0 và lớp trước _1). */
    private void serveAura(HttpExchange ex, String id) throws IOException {
        java.util.List<java.awt.image.BufferedImage> frames = new java.util.ArrayList<>();
        int w = 0, h = 0;
        for (int k = 0; k <= 1; k++) {
            File f = new File("data/img_by_name/x2/aura_" + id + "_" + k + ".png");
            if (id.isEmpty() || !f.exists()) {
                continue;
            }
            int n = 4;
            try (java.sql.Connection con = nro.models.data.LocalManager.getConnection();
                    java.sql.PreparedStatement ps = con.prepareStatement("select n_frame from img_by_name where NAME = ?")) {
                ps.setString(1, "aura_" + id + "_" + k);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        n = rs.getInt(1);
                    }
                }
            } catch (Exception ignored) {
            }
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(f);
            if (img == null || img.getWidth() < 4 || img.getHeight() < 4) {
                continue; // lớp rỗng (ảnh giữ chỗ 1x1)
            }
            java.awt.image.BufferedImage fr = img.getHeight() >= img.getWidth()
                    ? img.getSubimage(0, 0, img.getWidth(), Math.max(1, img.getHeight() / n))
                    : img.getSubimage(0, 0, Math.max(1, img.getWidth() / n), img.getHeight());
            frames.add(fr);
            w = Math.max(w, fr.getWidth());
            h = Math.max(h, fr.getHeight());
        }
        if (frames.isEmpty()) {
            ex.sendResponseHeaders(404, -1);
            return;
        }
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = out.createGraphics();
        for (java.awt.image.BufferedImage fr : frames) {
            g.drawImage(fr, (w - fr.getWidth()) / 2, (h - fr.getHeight()) / 2, null);
        }
        g.dispose();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(out, "png", bo);
        ex.getResponseHeaders().add("Cache-Control", "max-age=86400");
        sendText(ex, 200, "image/png", bo.toByteArray());
    }

    private void serveFile(HttpExchange ex, String path) throws IOException {
        File f = new File(path);
        if (f.exists() && f.isFile()) {
            // no-cache + Last-Modified: trình duyệt hỏi lại mỗi lần, ảnh thay trong data (vd thú cưỡi mới) hiện ngay thay vì ảnh cũ 24h
            long lm = f.lastModified() / 1000 * 1000;
            ex.getResponseHeaders().add("Cache-Control", "no-cache");
            ex.getResponseHeaders().add("Last-Modified", java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME.format(java.time.Instant.ofEpochMilli(lm).atZone(java.time.ZoneOffset.UTC)));
            String ims = ex.getRequestHeaders().getFirst("If-Modified-Since");
            try {
                if (ims != null && java.time.ZonedDateTime.parse(ims, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() >= lm) {
                    ex.sendResponseHeaders(304, -1);
                    return;
                }
            } catch (Exception ignored) {
            }
            sendText(ex, 200, "image/png", Files.readAllBytes(f.toPath()));
        } else {
            ex.sendResponseHeaders(404, -1);
        }
    }

    public static void serveIcon(HttpExchange ex, String name) throws IOException {
        String id = name.replaceAll("[^0-9]", "");
        // "s123" = cỡ nhỏ x1 như avatar/small của diễn đàn chính thức (phóng to ra hạt pixel)
        String[] order = name.startsWith("s") ? new String[]{"x1", "x2", "x3", "x4"} : new String[]{"x2", "x3", "x1", "x4"};
        for (String z : order) {
            File f = new File("data/icon/" + z + "/" + id + ".png");
            if (!id.isEmpty() && f.exists()) {
                ex.getResponseHeaders().add("Cache-Control", "max-age=86400");
                sendText(ex, 200, "image/png", Files.readAllBytes(f.toPath()));
                return;
            }
        }
        ex.sendResponseHeaders(404, -1);
    }

    // ------------------------------------------------------------------ tiện ích

    public static void sendJson(HttpExchange ex, int code, Object o) throws IOException {
        sendText(ex, code, "application/json; charset=utf-8", GSON.toJson(o).getBytes(StandardCharsets.UTF_8));
    }

    public static void sendText(HttpExchange ex, int code, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        if ("HEAD".equalsIgnoreCase(ex.getRequestMethod())) { // HEAD (bot kiểm tra web / Cloudflare): không gửi thân, tránh cảnh báo JDK "content length for a HEAD request"
            ex.getResponseHeaders().set("Content-Length", String.valueOf(data.length));
            ex.sendResponseHeaders(code, -1);
            ex.close();
            return;
        }
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    public static Map<String, String> query(HttpExchange ex) {
        Map<String, String> m = new LinkedHashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) {
            return m;
        }
        for (String kv : raw.split("&")) {
            int i = kv.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? kv : kv.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8);
            m.put(k, v);
        }
        return m;
    }

    private static String cookie(HttpExchange ex, String name) {
        List<String> hs = ex.getRequestHeaders().get("Cookie");
        if (hs == null) {
            return null;
        }
        for (String h : hs) {
            for (String c : h.split(";")) {
                String[] kv = c.trim().split("=", 2);
                if (kv.length == 2 && kv[0].equals(name)) {
                    return kv[1];
                }
            }
        }
        return null;
    }

    static String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void audit(HttpExchange ex, String route, Map<String, Object> body) {
        Map<String, Object> safe = new LinkedHashMap<>(body);
        safe.remove("password");
        safe.remove("token");  // token GitHub (Dữ liệu GitHub)
        appendAudit(ex.getRemoteAddress().getAddress().getHostAddress() + " " + route + " " + GSON.toJson(safe));
    }

    static synchronized void appendAudit(String line) {
        new File("logs").mkdirs();
        try (FileWriter w = new FileWriter("logs/panel_actions.log", StandardCharsets.UTF_8, true)) {
            w.write(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " " + line + "\n");
        } catch (IOException ignored) {
        }
    }

    /** Ghi lại console (System.out / err) vào bộ nhớ đệm để xem trên panel. */
    private static boolean captured;

    /** Gọi ngay đầu main để log tải về có cả các dòng lúc khởi động (bản build, nạp dữ liệu...). */
    public static synchronized void captureConsole() {
        if (captured) {
            return;
        }
        captured = true;
        System.setOut(new PrintStream(new TeeStream(System.out, false), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new TeeStream(System.err, true), true, StandardCharsets.UTF_8));
    }

    /** Console Windows (cmd): không hiểu mã màu ANSI và in từng dòng nạp dữ liệu làm rối -> lọc gọn. Linux / Termux giữ nguyên (menu Termux đọc log). */
    private static final boolean WIN = System.getProperty("os.name", "").toLowerCase().contains("win");
    private static final java.util.regex.Pattern ANSI = java.util.regex.Pattern.compile("\u001B\\[[0-9;]*[A-Za-z]");
    private static int loaded;

    private static final java.util.regex.Pattern ERR_WORDS = java.util.regex.Pattern.compile(
            "(?iu)(lỗi|error|exception|thất bại|failed|không (đọc|tải|lưu|kết nối|ghi|mở|nạp|tạo)( được)?|hết ô)");
    private static final java.util.List<String> roses = new java.util.ArrayList<>();

    private static void flushRoses(StringBuilder w) {
        if (!roses.isEmpty()) {
            w.append("  ").append(new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date())).append("  Hoa hồng mọc ở: ")
                    .append(String.join(", ", roses)).append('\n');
            roses.clear();
        }
    }

    private static boolean bannerShown, readyShown;
    private static String gamePort = "?", panelUrl = "?", webUrl = "?", build = "?";
    private static final long BOOT = System.currentTimeMillis();
    private static final int BOX = 62;

    private static String row(String text) {
        String t = text.length() > BOX - 4 ? text.substring(0, BOX - 4) : text;
        return "  | " + t + " ".repeat(BOX - 4 - t.length()) + " |\n";
    }

    private static String box(String title, String... rows) {
        StringBuilder b = new StringBuilder("\n");
        String head = title.isEmpty() ? "" : "- " + title + " ";
        b.append("  +").append(head).append("-".repeat(BOX - 2 - head.length())).append("+\n");
        for (String r : rows) {
            b.append(row(r));
        }
        b.append("  +").append("-".repeat(BOX - 2)).append("+\n\n");
        return b.toString();
    }

    private static synchronized void winConsole(OutputStream out, String raw, boolean err) throws IOException {
        String s = ANSI.matcher(raw).replaceAll("").replace("\r", "").stripTrailing();
        if (s.contains(": Data update successfully") || s.contains(" save successfully!") || s.contains("idleTimeout is close to") || s.contains("Failed to validate connection") || s.isBlank()) {
            return; // lưu nhân vật (mỗi lần lưu 1 dòng), cảnh báo HikariCP vô hại, dòng trống
        }
        if (s.contains("Successfully") || s.startsWith("Tạo player mới thành công")) {
            loaded++; // từng bảng nạp xong: chỉ đếm, in 1 dòng tổng khi nạp xong
            return;
        }
        StringBuilder w = new StringBuilder();
        if (!bannerShown) {
            bannerShown = true;
            w.append(box("", "NGỌC RỒNG ONLINE  -  MÁY CHỦ GAME",
                    "Khởi động lúc " + new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new java.util.Date(BOOT))));
        }
        if (s.contains("Thread starvation or clock leap detected")) { // HikariCP: cả server bị đứng / đồng hồ nhảy
            java.util.regex.Matcher d = java.util.regex.Pattern.compile("delta=(?:(\\d+)m)?(\\d+)s").matcher(s);
            String secs = d.find() ? String.valueOf((d.group(1) == null ? 0 : Integer.parseInt(d.group(1)) * 60) + Integer.parseInt(d.group(2))) : "?";
            s = "Máy chủ vừa bị đứng / nhảy giờ khoảng " + secs + " giây (VPS thiếu CPU, bị treo tạm thời hoặc Windows chỉnh đồng hồ)";
            raw = " WARN ";
        }
        if (s.startsWith("Total database loading time")) {
            s = "Đã nạp dữ liệu: " + loaded + " mục (" + s.replaceAll("[^0-9]", "") + " ms)";
        }
        java.util.regex.Matcher m;
        if ((m = java.util.regex.Pattern.compile("build lúc: (.+)$").matcher(s)).find()) {
            build = m.group(1).trim();
        } else if ((m = java.util.regex.Pattern.compile("đang mở cổng (\\d+)").matcher(s)).find()) {
            gamePort = m.group(1);
        } else if (s.startsWith("Panel web quản lý: ")) {
            panelUrl = s.substring(19).replaceAll(" \\(.*$", "");
        } else if (s.startsWith("Web người chơi: http")) {
            webUrl = s.substring(16).trim();
        }
        if (s.startsWith("\tat ") || s.startsWith("Caused by") || s.startsWith("\t... ")) {
            w.append("             ").append(s.trim()).append('\n'); // dòng stack trace: thụt vào, không lặp giờ
        } else {
            // nhãn theo nội dung (màu trong code cũ dùng tuỳ hứng: dòng thường cũng in đỏ / vàng)
            boolean red = ERR_WORDS.matcher(s).find() || raw.contains(" ERROR ") || (err && !raw.contains(" INFO ") && !raw.contains(" WARN "));
            boolean yellow = !red && raw.contains(" WARN ");
            if (s.startsWith("Hoa hồng mọc ở ")) { // sự kiện 20/11: gộp các dòng vị trí hoa hồng thành 1 dòng
                roses.add(s.substring(15));
                return;
            }
            flushRoses(w);
            w.append("  ").append(new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date())).append("  ")
                    .append(red ? "[LOI] " : yellow ? "[!] " : "").append(s).append('\n');
        }
        if (!readyShown && s.startsWith("Bot: giữ")) {
            readyShown = true;
            w.append(box("SERVER ĐÃ SẴN SÀNG",
                    "Cổng game       " + gamePort,
                    "Panel quản lý   " + panelUrl,
                    "Web người chơi  " + webUrl,
                    "Bản 20.jar      " + build,
                    "Khởi động trong " + String.format("%.1f", (System.currentTimeMillis() - BOOT) / 1000.0) + " giây"));
        }
        out.write(ascii(w.toString()).getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    /** Console Windows cũ (font Raster, bảng mã 437 / 1258) không hiện được UTF-8: in tiếng Việt không dấu, chỉ ký tự ASCII. */
    static String ascii(String s) {
        String n = java.text.Normalizer.normalize(s.replace('đ', 'd').replace('Đ', 'D'), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        StringBuilder b = new StringBuilder(n.length());
        for (char c : n.toCharArray()) {
            b.append(c < 128 ? c : '?');
        }
        return b.toString();
    }

    private static class TeeStream extends OutputStream {

        private final OutputStream orig;
        private final boolean err;
        private final ByteArrayOutputStream line = new ByteArrayOutputStream();

        TeeStream(OutputStream orig, boolean err) {
            this.orig = orig;
            this.err = err;
        }

        @Override
        public synchronized void write(int b) throws IOException {
            if (!WIN) {
                orig.write(b);
            }
            if (b == '\n') {
                String s = line.toString(StandardCharsets.UTF_8);
                LOG.add(s);
                if (WIN) {
                    winConsole(orig, s, err);
                }
                line.reset();
            } else if (line.size() < 4000) {
                line.write(b);
            }
        }

        @Override
        public void flush() throws IOException {
            orig.flush();
        }
    }

    static class LogBuffer {

        private final String[] lines;
        private long count;

        LogBuffer(int size) {
            lines = new String[size];
        }

        synchronized void add(String s) {
            String clean = s.replaceAll("\u001B\\[[;\\d]*m", "");
            lines[(int) (count % lines.length)] = clean;
            count++;
            toFile(clean);
        }

        // ghi thêm ra logs/console.log (giờ + dòng) để tải về xem lỗi lâu hơn 3000 dòng; quá 20 MB thì đổi thành console.log.1
        private static final java.io.File FILE = new java.io.File("logs/console.log");
        private static final long MAX_FILE = 20L * 1024 * 1024;
        private java.io.Writer out;
        private static final java.time.format.DateTimeFormatter TS = java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

        private void toFile(String line) {
            try {
                if (out == null || FILE.length() > MAX_FILE) {
                    if (out != null) {
                        out.close();
                        java.io.File old = new java.io.File("logs/console.log.1");
                        old.delete();
                        FILE.renameTo(old);
                    }
                    FILE.getParentFile().mkdirs();
                    out = new java.io.OutputStreamWriter(new java.io.FileOutputStream(FILE, true), StandardCharsets.UTF_8);
                }
                out.write(LocalDateTime.now().format(TS) + " " + line + "\n");
                out.flush();
            } catch (IOException ignored) {
            }
        }

        /** Toàn bộ dòng đang giữ trong bộ nhớ. */
        synchronized List<String> all() {
            List<String> l = new ArrayList<>();
            for (long i = Math.max(0, count - lines.length); i < count; i++) {
                l.add(lines[(int) (i % lines.length)]);
            }
            return l;
        }

        /** Các dòng có số thứ tự > since; trả về {next, lines}. */
        synchronized Map<String, Object> since(long since) {
            long from = Math.max(since, count - lines.length);
            List<String> out = new ArrayList<>();
            for (long i = from; i < count; i++) {
                out.add(lines[(int) (i % lines.length)]);
            }
            return Map.of("next", count, "lines", out);
        }
    }
}
