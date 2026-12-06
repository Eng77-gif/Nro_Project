package nro.models.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import nro.models.utils.Logger;

import static nro.models.database.Dot77Migration.exists;
import static nro.models.database.Dot77Migration.update;

/** Đợt 141: bài viết trên web — sửa mô tả Black Friday cho đúng luật mới, đăng bài admin tổng hợp các cập nhật gần đây. */
public class Dot141Migration {

    private static final String BF = "Ghé shop Chi Chi săn ưu đãi Black Friday. 13 món giảm giá chỉ dành cho nhân vật trên 10 tỷ sức mạnh "
            + "hoặc có danh hiệu Fan cứng: Cải trang 549 (499), Cải trang Frost 1 / 2 / 3 (200 / 300 / 299), Bông tai Porata (399), "
            + "Viên Capsule đặc biệt (499), Môtô Bunma (1999), Cột nhà (99), Cải trang 584 (2499), Cải trang 524 / 525 (799 / 899), "
            + "Phiếu sao vàng may mắn (9000), Cá Chà Bá (1799); các món còn lại ai cũng mua được. Mở rộng rương và hành trang giảm 50%, "
            + "kỹ năng shop Urôn giảm 50%, đua top Hộp quà Black Friday. Hộp quà Black Friday mở ra Hộp nâng cấp đồ thiên sứ, Rương sao pha lê VIP, "
            + "CT Black Goku, Lưỡi hái, CT Android 21 Thân Thiện, Cánh thiên sứ hắc ám (15 - 30 ngày, có tỉ lệ vĩnh viễn), Cuốn sách cũ, Đá bảo vệ, "
            + "Mảnh Đội trưởng vàng, Rương mảnh thiên sứ, Capsule cải trang VIP, Hộp sao pha lê vàng (ra Sao pha lê vàng, Sao pha lê vàng cấp 2, "
            + "Sao pha lê vàng lấp lánh). Thời gian: 27/11 đến hết 05/12.";

    private static final String TITLE = "CẬP NHẬT THÁNG 12: NẠP NGỌC, FAN CỨNG, CAPSULE CẢI TRANG VIP";
    private static final String POST = """
            Chào các Cư Dân,

            Admin đã tiến hành bảo trì để cập nhật một số nội dung mới trong tháng 12. Các Cư Dân cùng xem chi tiết bên dưới nhé!

            Thời gian: Áp dụng ngay sau bảo trì.

            Nội dung:

            1/ QUÀ NẠP NGỌC TRÊN WEB

            **A. DANH HIỆU FAN CỨNG**

            Mỗi lần nạp từ 10 ngọc trở lên, Cư Dân nhận ngay danh hiệu Fan Cứng 30 ngày (vào thẳng mục danh hiệu). Nạp nhiều lần sẽ được cộng dồn ngày sử dụng.

            **B. HỘP QUÀ ĐẦU THÁNG**

            Kèm theo mỗi lần nạp từ 10 ngọc, Cư Dân nhận x1 Hộp Quà Đầu Tháng [Không giao dịch, hạn sử dụng 30 ngày]. Mở ra nhận ngẫu nhiên 100 - 1.000 hồng ngọc.

            **C. ĐIỂM QUY LÃO**

            Mỗi 1 ngọc nạp được cộng 1 điểm Quy Lão. Điểm Quy Lão chỉ nhận được thông qua nạp web.

            2/ DANH HIỆU

            - Cư Dân cần có danh hiệu Fan Cứng mới có thể nhập Giftcode.
            - Shop Danh Hiệu được sắp xếp lại, bỏ dòng "Hoàn thành #%".
            - Danh hiệu không có thời hạn sẽ hiện hạn sử dụng 10.000 ngày trong mục sở hữu.
            - Khi đổi danh hiệu sẽ có thông báo "Đã đổi danh hiệu sang ...".
            - Danh hiệu Mùa Đông Không Lạnh không bán tại shop, chỉ nhận được qua Đua Top sự kiện Giáng Sinh.

            3/ HỘP QUÀ VÀ CAPSULE

            **A. TỈ LỆ VĨNH VIỄN**

            Cải trang, pet, đeo lưng, ván bay có hạn sử dụng trong các hộp quà có tỉ lệ 1% nhận vĩnh viễn (Cải trang Berus, Cải trang Nappa Aura: 0,1%). Khi mở ra vật phẩm vĩnh viễn, toàn máy chủ sẽ nhận được thông báo chúc mừng.

            **B. CAPSULE CẢI TRANG VIP**

            Capsule Cải Trang VIP [Ký gửi ngọc, Không giao dịch] nay chứa tất cả cải trang có chỉ số chuẩn, tỉ lệ các cải trang như nhau và luôn nhận vĩnh viễn. Capsule Cải Trang VIP sẽ khó ra hơn từ các hộp quà.

            **C. THÔNG TIN VẬT PHẨM**

            - Rương Sao Pha Lê VIP, Mảnh Đội Trưởng Vàng, Mảnh Rồng Thần Namếc, Mảnh Khỉ Oozaru [Ký gửi ngọc, Không giao dịch].
            - Cuốn Sách Cũ, Capsule Kích Hoạt 1 Món Tự Chọn, Khoáng Tái Chế [Không giao dịch].
            - Capsule 1 Món Kích Hoạt, Con Dấu VIP [Không giao dịch, hạn sử dụng 30 ngày].

            Áp dụng cho cả vật phẩm đang có trong hành trang, rương đồ và đang treo tại Ký Gửi.

            4/ HỘP SAO PHA LÊ VÀNG

            Hộp Quà Black Friday có thêm Hộp Sao Pha Lê Vàng. Mở ra nhận ngẫu nhiên Sao Pha Lê Vàng, Sao Pha Lê Vàng Cấp 2 hoặc Sao Pha Lê Vàng Lấp Lánh.

            Chúc các Cư Dân có những giờ phút vui vẻ cùng Ngọc Rồng Online!""";

    // bài chính thức trên diễn đàn Ngọc Rồng Online (trang anh gửi)
    private static final String BF_TITLE = "SỰ KIỆN BLACK FRIDAY";
    private static final String BF_POST = """
            Sự kiện Black FriDay đã đến! Ghé shop Chi Chi săn ưu đãi, mở rộng rương và hành trang với nửa giá, rồi cùng tranh hạng Đua Top Hộp Black Friday nhé!

            Thời gian: Sau bảo trì hôm nay đến hết ngày 05/12

            1. Shop giảm giá tại NPC Chi Chi
            Gặp NPC Chi Chi để xem danh sách vật phẩm đang được giảm giá trong sự kiện.
            (Nhân vật trên 10 tỷ sức mạnh hoặc có danh hiệu Fan cứng mới có thể mua được các vật phẩm tại cửa hàng này)

            2. Giảm 50% phí mở rộng rương và hành trang bằng ngọc
            Chi phí mở rộng rương đồ và mở rộng hành trang được giảm 50% trong thời gian diễn ra sự kiện.

            3. Shop URON giảm 50% giá kỹ năng
            Các kỹ năng tại Shop URON được giảm 50%.

            4. Đua Top Hộp Black Friday
            - TOP 1: Ra Đa Ngọc Rồng Vip 100, Sách Cũ x70, Capsule 1 món kích hoạt x3, 3 Capsule vỡ, 10 Khóa Chỉ Số 1 Bông Tai Cấp 3, 999 Item Tà Ác, 2 Con Dấu Vip
            - TOP 2: Ra Đa Ngọc Rồng Vip 50, Sách Cũ x60, Capsule 1 món kích hoạt x2, 2 Capsule vỡ, 5 Khóa Chỉ Số 1 Bông Tai Cấp 3, 500 Item Tà Ác, 1 Con Dấu Vip
            - TOP 3: Ra Đa Ngọc Rồng Vip 30, Sách Cũ x50, Capsule 1 món kích hoạt x1, 1 Capsule vỡ, 2 Khóa Chỉ Số 1 Bông Tai Cấp 3, 200 Item Tà Ác
            - TOP 4-10: Ra Đa Ngọc Rồng Vip 20, Sách Cũ x20, Phiếu đổi capsule x50, 100 Mảnh Capsule vỡ, 20 Item Tà Ác
            - TOP 11-50: Ra Đa Ngọc Rồng Vip 10, Sách Cũ x10, Phiếu đổi capsule x20, 20 Mảnh Capsule vỡ
            - TOP 51-100: Ra Đa Ngọc Rồng Vip 5, Sách Cũ x5, Phiếu đổi capsule x10
            - Đặc biệt: TOP 1 đạt 41.250 điểm nhận thêm 1 Set Gohan Cấp 12.""";

    private static final String AUTHOR = "Black Goku"; // tên đăng như các bài sự kiện cũ

    /** đăng bài ghim; tác giả = admin của bài admin gần nhất (như các bài sự kiện cũ), không có thì admin đầu tiên. false: chưa có admin */
    private static boolean post(Connection con, String title, String content, int pinned) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("(select a.id, 'Black Goku' from account a join player p on p.account_id = a.id where a.is_admin = 1 and p.name = 'Black Goku' limit 1) union all "
                + "(select p.account_id, p.author from web_post p join account a on a.id = p.account_id where a.is_admin = 1 order by p.id desc limit 1) "
                + "union all (select a.id, coalesce((select name from player p where p.account_id = a.id limit 1), a.username) from account a where a.is_admin = 1 order by a.id limit 1) limit 1");
                ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return false;
            }
            try (PreparedStatement in = con.prepareStatement("insert into web_post (kind, account_id, author, title, content, pinned) values ('forum', ?, ?, ?, ?, ?)")) {
                in.setInt(1, rs.getInt(1));
                in.setString(2, AUTHOR);
                in.setString(3, title);
                in.setString(4, content);
                in.setInt(5, pinned);
                in.executeUpdate();
            }
            return true;
        }
    }

    public static void run(Connection con) {
        try {
            if (!exists(con, "select 1 from server_migration where name = 'web_bf_mo_ta'")) {
                try (PreparedStatement ps = con.prepareStatement("update season_event set description = ? where name = 'Black Friday'")) {
                    ps.setString(1, BF);
                    ps.executeUpdate();
                }
                update(con, "insert into server_migration (name) values ('web_bf_mo_ta')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_bai_cap_nhat_12_v2'")) { // viết lại theo phong cách diễn đàn
                try (PreparedStatement ps = con.prepareStatement("update web_post set title = ?, content = ? where title = 'Cập nhật tháng 12: nạp ngọc, Fan cứng, Capsule cải trang VIP, Black Friday'")) {
                    ps.setString(1, TITLE);
                    ps.setString(2, POST);
                    ps.executeUpdate();
                }
                update(con, "insert into server_migration (name) values ('web_bai_cap_nhat_12_v2')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_bai_black_goku'")) {
                try (PreparedStatement ps = con.prepareStatement("update web_post set author = ? where title in (?, ?)")) {
                    ps.setString(1, AUTHOR);
                    ps.setString(2, TITLE);
                    ps.setString(3, BF_TITLE);
                    ps.executeUpdate();
                }
                update(con, "insert into server_migration (name) values ('web_bai_black_goku')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_bai_cap_nhat_12'") && post(con, TITLE, POST, 0)) {
                update(con, "insert into server_migration (name) values ('web_bai_cap_nhat_12')");
            }
            // bài Black Friday đăng riêng (bản trước gộp chung mốc với bài cập nhật nên máy đã đăng bài cập nhật thì bỏ qua bài này);
            // bỏ ghim bài cập nhật: trang Tất cả chỉ hiện 2 bài ghim admin mới nhất (Black Friday + 20/11)
            if (!exists(con, "select 1 from server_migration where name = 'web_bai_black_friday'")
                    && exists(con, "select 1 from server_migration where name = 'web_bai_cap_nhat_12'")
                    && (exists(con, "select 1 from web_post where title = '" + BF_TITLE + "'") || post(con, BF_TITLE, BF_POST, 1))) {
                update(con, "update web_post set pinned = 0 where title = '" + TITLE + "'");
                update(con, "insert into server_migration (name) values ('web_bai_black_friday')");
                Logger.success("Đợt 141: đăng bài SỰ KIỆN BLACK FRIDAY lên web\n");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_ghim_bai_moi'")) { // chỉ ghim bài admin mới nhất
                update(con, "update web_post p join (select max(w.id) m from web_post w join account a on a.id = w.account_id and a.is_admin = 1 "
                        + "where w.kind = 'forum') x set p.pinned = (p.id = x.m) where p.kind = 'forum' and x.m is not null");
                update(con, "insert into server_migration (name) values ('web_ghim_bai_moi')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_ghim_cap_nhat_12'")
                    && exists(con, "select 1 from web_post where title = '" + TITLE + "'")) { // anh chọn ghim bài cập nhật tháng 12
                update(con, "update web_post set pinned = (title = '" + TITLE + "') where kind = 'forum'");
                update(con, "insert into server_migration (name) values ('web_ghim_cap_nhat_12')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_ghim_2_bai'")) { // ghim cả 2 bài admin mới nhất
                update(con, nro.models.web.WebServer.PIN_NEWEST);
                update(con, "insert into server_migration (name) values ('web_ghim_2_bai')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'web_xoa_bai_trss'")) { // bài thử "Trss" của admin
                update(con, "delete from web_post_like where post_id in (select id from web_post where title = 'Trss' and author = 'admin')");
                update(con, "delete from web_reply where post_id in (select id from web_post where title = 'Trss' and author = 'admin')");
                update(con, "delete from web_post where title = 'Trss' and author = 'admin'");
                update(con, "insert into server_migration (name) values ('web_xoa_bai_trss')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'xoa_su_kien_tu_them'")) { // 3 sự kiện bật tay không có trên diễn đàn chính thức
                String ids = "(select id from season_event where name in ('Mưa vàng', 'Lễ hội Ngọc Rồng', 'Đá Ngũ Sắc'))";
                for (String t : new String[]{"season_event_drop", "season_event_exchange", "season_event_npc", "season_event_mob", "season_event_force"}) {
                    update(con, "delete from " + t + " where event_id in " + ids);
                }
                update(con, "delete from season_event_top_reward where top_id in (select id from season_event_top where event_id in " + ids + ")");
                update(con, "delete from season_event_top where event_id in " + ids);
                update(con, "delete from season_event where name in ('Mưa vàng', 'Lễ hội Ngọc Rồng', 'Đá Ngũ Sắc')");
                update(con, "insert into server_migration (name) values ('xoa_su_kien_tu_them')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'chi_giu_4_su_kien'")) {
                // anh chọn: chỉ giữ 4 sự kiện đã sửa gần đây, xoá mọi sự kiện khác cùng rơi đồ / đổi quà / NPC / quái / đua top
                List<Integer> del = new ArrayList<>();
                try (PreparedStatement ps = con.prepareStatement("select id from season_event where name not in ('Halloween', 'Nhà giáo Việt Nam 20/11', 'Giáng sinh', 'Black Friday')");
                        ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        del.add(rs.getInt(1));
                    }
                }
                if (!del.isEmpty()) {
                    StringBuilder in = new StringBuilder();
                    for (int id : del) {
                        in.append(in.length() == 0 ? "" : ",").append(id).append(",").append(-id); // dòng ẩn của sự kiện dùng mã âm
                    }
                    String ids = "(" + in + ")";
                    String tops = "(select id from season_event_top where event_id in " + ids + ")";
                    for (String t : new String[]{"season_event_top_reward", "season_event_top_closed", "season_event_reward_pending", "season_event_point"}) {
                        update(con, "delete from " + t + " where top_id in " + tops);
                    }
                    for (String t : new String[]{"season_event_top", "season_event_drop", "season_event_exchange", "season_event_npc", "season_event_mob", "season_event_force"}) {
                        update(con, "delete from " + t + " where event_id in " + ids);
                    }
                    update(con, "delete from season_event where id in " + ids);
                    update(con, "delete from season_event_cook"); // nồi đang nấu có thể trỏ công thức vừa xoá
                }
                update(con, "insert into server_migration (name) values ('chi_giu_4_su_kien')");
                Logger.success("Đợt 141: xoá " + del.size() + " sự kiện, giữ Halloween / 20/11 / Giáng sinh / Black Friday\n");
            }
            if (!exists(con, "select 1 from server_migration where name = 'danh_lai_id_su_kien'")) {
                renumberEvents(con);
                update(con, "insert into server_migration (name) values ('danh_lai_id_su_kien')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'giao_nr_ve_quy_lao'")) {
                // "Giao 7 viên ngọc rồng" là của sự kiện phụ Quy Lão: bỏ đua top này khỏi 20/11
                String t = "(select id from season_event_top where name = 'Giao 7 viên ngọc rồng')";
                for (String tb : new String[]{"season_event_top_reward", "season_event_top_closed", "season_event_reward_pending", "season_event_point"}) {
                    update(con, "delete from " + tb + " where top_id in " + t);
                }
                update(con, "delete from season_event_top where name = 'Giao 7 viên ngọc rồng'");
                update(con, "insert into server_migration (name) values ('giao_nr_ve_quy_lao')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'qua_top_quy_lao'")) {
                // quà đua top Quy Lão trước viết cứng trong code: đưa vào bảng để sửa trên panel
                int ql = nro.models.services.Event2026Service.QL_TOP_ID;
                if (!exists(con, "select 1 from season_event_top_reward where top_id = " + ql)) {
                    for (int[] r : nro.models.services.Event2026Service.QL_DEFAULT) {
                        update(con, "insert into season_event_top_reward (top_id, rank_from, rank_to, item_id, qty, hsd_days, min_point) values ("
                                + ql + ", " + r[0] + ", " + r[1] + ", " + r[2] + ", " + r[3] + ", '" + (r[4] > 0 ? String.valueOf(r[4]) : "") + "', 0)");
                    }
                }
                update(con, "insert into server_migration (name) values ('qua_top_quy_lao')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'su_kien_phu'")) {
                // anh yêu cầu: mục sự kiện phụ (tặng ngọc rồng Quy Lão, đập đồ 10 sao pha lê), chỉ chạy khi bật tay, đặt được ngày
                update(con, "alter table season_event add column if not exists phu tinyint not null default 0, add column if not exists start_at date null, add column if not exists end_at date null");
                subEvent(con, nro.models.services.SeasonEventService.QUY_LAO_NAME, 1, 8, 15, 35, 23,
                        "Tặng Quy Lão Kame 1 bộ ngọc rồng 1 - 7 sao được 1 điểm đua top. Top 1 - 100 nhận Ván Rồng 7 Sao và nhiều phần quà, top 1 - 3 nhận thêm hào quang. "
                        + "Admin chốt top trên web panel (Sự kiện phụ) hoặc lệnh chottopql.");
                subEvent(con, nro.models.services.SeasonEventService.SPL10_NAME, 0, 10, 31, 0, 20,
                        "Trang bị đập lên 10 sao trong thời gian sự kiện được dòng Hào quang chân Sao Pha Lê 10 (+6% SĐ, HP, KI, +2% sát thương cuối) "
                        + "và tính vào nhiệm vụ mốc ở Bà Hạt Mít (hộp ngọc rồng xanh, Capsule Vỡ, Hộp Set kích hoạt, hào quang chân vĩnh viễn).");
                update(con, "insert into server_migration (name) values ('su_kien_phu')");
                Logger.success("Đợt 141: thêm 2 sự kiện phụ (bật tay)\n");
            }
            if (!exists(con, "select 1 from server_migration where name = 'bat_quy_lao_theo_20_11'")) {
                // anh yêu cầu: bật tặng ngọc rồng Quy Lão theo lịch 20/11 đang chạy (Giao 7 viên ngọc rồng trước thuộc 20/11), hết ngày tự tắt + chốt top
                try (PreparedStatement ps = con.prepareStatement("select month, day, days_before, days_after from season_event where name = 'Nhà giáo Việt Nam 20/11'"); ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        java.time.LocalDate today = java.time.LocalDate.now(), a = java.time.LocalDate.of(today.getYear(), rs.getInt(1), rs.getInt(2));
                        java.time.LocalDate from = a.minusDays(rs.getInt(3)), to = a.plusDays(rs.getInt(4));
                        if (!today.isAfter(to)) {
                            try (PreparedStatement up = con.prepareStatement("update season_event set start_at = ?, end_at = ? where name = ?")) {
                                up.setDate(1, java.sql.Date.valueOf(from));
                                up.setDate(2, java.sql.Date.valueOf(to));
                                up.setString(3, nro.models.services.SeasonEventService.QUY_LAO_NAME);
                                up.executeUpdate();
                            }
                            update(con, "create table if not exists season_event_force (event_id int primary key, force_on tinyint not null)");
                            update(con, "replace into season_event_force (event_id, force_on) select id, 1 from season_event where name = '" + nro.models.services.SeasonEventService.QUY_LAO_NAME + "'");
                            Logger.success("Đợt 141: bật tặng ngọc rồng Quy Lão " + from + " → " + to + "\n");
                        }
                    }
                }
                update(con, "insert into server_migration (name) values ('bat_quy_lao_theo_20_11')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'top_quy_lao_o_chi_chi'")) {
                // anh: Quy Lão chỉ có Giao, top nằm ở Chi Chi như đua top khác -> đua top chung (season_event_top), quà đã ở top_id 9017
                int ql = nro.models.services.Event2026Service.QL_TOP_ID;
                update(con, "insert into season_event_top (id, event_id, name) select " + ql + ", id, 'Giao 7 viên ngọc rồng' from season_event where name = '"
                        + nro.models.services.SeasonEventService.QUY_LAO_NAME + "' and not exists (select 1 from season_event_top where id = " + ql + ")");
                // điểm đã giao (ql_points) chuyển sang bảng điểm đua top
                update(con, "insert into season_event_point (top_id, player_id, name, points) select " + ql + ", e.player_id, p.name, e.ql_points from player_extra e join player p on p.id = e.player_id"
                        + " where e.ql_points > 0 on duplicate key update points = season_event_point.points + values(points)");
                update(con, "update player_extra set ql_points = 0 where ql_points > 0");
                update(con, "insert into server_migration (name) values ('top_quy_lao_o_chi_chi')");
            }
            if (!exists(con, "select 1 from server_migration where name = 'payos_link'")) { // nạp chuyển khoản qua payOS: mã link thanh toán của yêu cầu
                update(con, "alter table web_topup add column payos_link varchar(64) null");
                update(con, "insert into server_migration (name) values ('payos_link')");
            }
            if (!exists(con, "select 1 from server_migration where name = 've_tang_ngoc_10b'")) { // vé tặng ngọc: 1 vé tặng 10 ngọc, không phí
                update(con, "alter table item_template modify description varchar(77)"); // câu gốc dài 77 ký tự, cột cũ chỉ 75
                update(con, "update item_template set description = 'Dùng để tặng ngọc của mình cho người khác, 1 vé tương ứng số lượng là 10 ngọc' where id = 718");
                update(con, "insert into server_migration (name) values ('ve_tang_ngoc_10b')");
            }
            if (!exists(con, "select 1 from server_migration where name = 've_nap'")) { // vé tặng ngọc mỗi lần nạp web (chốt lúc duyệt, có x2 khi sự kiện x3)
                update(con, "alter table web_topup add column ve int not null default 0");
                update(con, "alter table item_template modify description varchar(77)"); // vừa đúng câu gốc của Vé tặng ngọc (77 ký tự)
                update(con, "insert into server_migration (name) values ('ve_nap')");
            }
            update(con, "create table if not exists boss_override (boss_id int not null, lv int not null, data text not null, primary key (boss_id, lv))"); // panel > Boss: số đã sửa từng dạng
            update(con, "create table if not exists combine_rate (k varchar(64) primary key, v double not null)"); // panel > Đập đồ: tỉ lệ / chi phí chỉnh tay
        } catch (Exception e) {
            Logger.error("Đợt 141: " + e.getMessage() + "\n");
        }
    }

    private static void subEvent(Connection con, String name, int lunar, int month, int day, int before, int after, String desc) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("select id from season_event where name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { // đã có thì chỉ chuyển sang sự kiện phụ
                    update(con, "update season_event set phu = 1, enabled = 0 where id = " + rs.getInt(1));
                    return;
                }
            }
        }
        int id = 1; // bảng không tự tăng mã: lấy mã kế tiếp
        try (PreparedStatement ps = con.prepareStatement("select coalesce(max(id), 0) + 1 from season_event"); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                id = rs.getInt(1);
            }
        }
        try (PreparedStatement ps = con.prepareStatement("insert into season_event (id, name, lunar, month, day, days_before, days_after, enabled, bosses, description, phu) values (" + id + ", ?, ?, ?, ?, ?, ?, 0, '', ?, 1)")) {
            ps.setString(1, name);
            ps.setInt(2, lunar);
            ps.setInt(3, month);
            ps.setInt(4, day);
            ps.setInt(5, before);
            ps.setInt(6, after);
            ps.setString(7, desc);
            ps.executeUpdate();
        }
    }

    /** Đánh lại mã sự kiện 1, 2, 3... theo ngày trong năm (anh yêu cầu); dòng ẩn dùng mã âm đổi theo. */
    static void renumberEvents(Connection con) throws Exception {
        List<int[]> map = new ArrayList<>(); // {cũ, mới}
        try (PreparedStatement ps = con.prepareStatement("select id from season_event order by month, day, id"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.add(new int[]{rs.getInt(1), map.size() + 1});
            }
        }
        final int OFF = 100000; // đổi qua vùng tạm trước để không đụng mã đang có
        String[] tabs = {"season_event_top", "season_event_drop", "season_event_exchange", "season_event_npc", "season_event_mob", "season_event_force"};
        con.setAutoCommit(false);
        try {
            for (int[] m : map) {
                update(con, "update season_event set id = " + (m[1] + OFF) + " where id = " + m[0]);
                for (String t : tabs) {
                    update(con, "update " + t + " set event_id = " + (m[1] + OFF) + " where event_id = " + m[0]);
                    update(con, "update " + t + " set event_id = " + -(m[1] + OFF) + " where event_id = " + -m[0]);
                }
            }
            update(con, "update season_event set id = id - " + OFF + " where id > " + OFF);
            for (String t : tabs) {
                update(con, "update " + t + " set event_id = event_id - " + OFF + " where event_id > " + OFF);
                update(con, "update " + t + " set event_id = event_id + " + OFF + " where event_id < " + -OFF);
            }
            con.commit();
        } catch (Exception e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
        update(con, "alter table season_event auto_increment = " + (map.size() + 1));
        Logger.success("Đợt 141: đánh lại mã " + map.size() + " sự kiện theo ngày\n");
    }
}
