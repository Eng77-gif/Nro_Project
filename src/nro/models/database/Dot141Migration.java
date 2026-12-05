package nro.models.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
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

    private static final String TITLE = "Cập nhật tháng 12: nạp ngọc, Fan cứng, Capsule cải trang VIP, Black Friday";
    private static final String POST = """
            NẠP NGỌC TRÊN WEB
            - Mỗi lần nạp từ 10 ngọc: nhận danh hiệu Fan cứng 30 ngày (vào thẳng mục danh hiệu, nạp nhiều lần được cộng dồn ngày) và 1 Hộp quà đầu tháng (Không giao dịch, hạn 30 ngày), mở ra 100 - 1.000 hồng ngọc.
            - 1 ngọc nạp = 1 điểm Quy Lão. Điểm Quy Lão giờ chỉ có qua nạp web.

            DANH HIỆU
            - Phải có danh hiệu Fan cứng mới nhập được giftcode.
            - Shop danh hiệu sắp xếp lại, bỏ dòng "Hoàn thành #%". Danh hiệu không thời hạn hiện HSD 10.000 ngày trong mục sở hữu.
            - Đổi danh hiệu có thông báo "Đã đổi danh hiệu sang ...".
            - Mùa đông không lạnh không bán ở shop, chỉ nhận qua đua top Giáng sinh (vào thẳng mục danh hiệu).

            HỘP QUÀ VÀ CAPSULE
            - Cải trang, pet, đeo lưng, ván bay có hạn trong các hộp quà: 1% ra vĩnh viễn (CT Berus, CT Nappa Aura: 0,1%). Mở ra món vĩnh viễn có thông báo toàn server.
            - Capsule cải trang VIP chứa tất cả cải trang có chỉ số chuẩn, tỉ lệ các cải trang như nhau, luôn ra vĩnh viễn và có thông báo toàn server. Capsule cải trang VIP khó ra hơn từ các hộp.
            - Capsule cải trang VIP, Rương sao pha lê VIP, Mảnh Đội trưởng Vàng, Mảnh Rồng thần Namếc, Mảnh Khỉ Oozaru: Ký gửi ngọc, Không giao dịch.
            - Cuốn sách cũ, Cápsule Kích hoạt 1 món tự chọn, Khoáng tái chế: Không giao dịch.
            - Capsule 1 món kích hoạt, Con dấu VIP: Không giao dịch, hạn 30 ngày.
            - Áp dụng cho cả món đang có trong hành trang, rương và đang treo ở ký gửi.

            BLACK FRIDAY (27/11 - 05/12)
            - 13 món giảm giá ở shop Chi Chi chỉ dành cho nhân vật trên 10 tỷ sức mạnh hoặc có danh hiệu Fan cứng, các món còn lại ai cũng mua được.
            - Hộp quà Black Friday có thêm Hộp sao pha lê vàng, mở ra Sao pha lê vàng, Sao pha lê vàng cấp 2 hoặc Sao pha lê vàng lấp lánh.

            KHÁC
            - Thông báo góc màn hình (info me) không còn bị mất khi nhiều thông báo đến cùng lúc.""";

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

    /** đăng bài ghim; tác giả = admin của bài admin gần nhất (như các bài sự kiện cũ), không có thì admin đầu tiên. false: chưa có admin */
    private static boolean post(Connection con, String title, String content) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("(select p.account_id, p.author from web_post p join account a on a.id = p.account_id where a.is_admin = 1 order by p.id desc limit 1) "
                + "union all (select a.id, coalesce((select name from player p where p.account_id = a.id limit 1), a.username) from account a where a.is_admin = 1 order by a.id limit 1) limit 1");
                ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return false;
            }
            try (PreparedStatement in = con.prepareStatement("insert into web_post (kind, account_id, author, title, content, pinned) values ('forum', ?, ?, ?, ?, 1)")) {
                in.setInt(1, rs.getInt(1));
                in.setString(2, rs.getString(2));
                in.setString(3, title);
                in.setString(4, content);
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
            if (!exists(con, "select 1 from server_migration where name = 'web_bai_cap_nhat_12'")) {
                // thông báo cập nhật trước, bài sự kiện sau (cùng giờ: id lớn hơn đứng trên)
                if (post(con, TITLE, POST) && post(con, BF_TITLE, BF_POST)) {
                    update(con, "insert into server_migration (name) values ('web_bai_cap_nhat_12')");
                    Logger.success("Đợt 141: đăng bài Black Friday + cập nhật tháng 12 lên web\n");
                }
            }
        } catch (Exception e) {
            Logger.error("Đợt 141: " + e.getMessage() + "\n");
        }
    }
}
