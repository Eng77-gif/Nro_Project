package nro.models.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import nro.models.utils.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

/**
 * Chuyển bảng item option sang đúng bảng chính thức (ItemOptionTemplates.json, mã 0 - 268), 04/12/2026.
 * Dòng cùng nghĩa ở mã khác được dời sang mã chính thức; dòng riêng của server dời sang 280 - 295.
 * Đổi mã trong: item_template_option, item_shop_option, đồ người chơi (thân, hành trang, rương, rương may mắn, đá bán, đệ tử),
 * player_extra (bóng chân, bộ sưu tầm), ký gửi, danh hiệu (data_badges), thẻ rađa.
 * Sao lưu các bảng trước khi đổi (bak_opt0412_*), làm trong 1 giao dịch: lỗi thì hoàn tác toàn bộ và dừng server.
 * Code chạy sau mốc này dùng mã MỚI; các đợt cập nhật cũ (chạy trước) vẫn dùng mã cũ và được đổi ở đây.
 */
public final class OptionRemapMigration {

    private static final String NAME = "option_bang_chinh_thuc_0412";

    /** Bảng option chính thức (ItemOptionTemplates.json anh gửi 04/12/2026): {tên, loại} theo mã 0 - 268. */
    static final Object[][] OFFICIAL = {
        {"Tấn công+#", 0},
        {"Thời gian sử dụng # phút", 0},
        {"HP, KI+#000", 0},
        {"Hấp thụ #% sát thương chưởng KI (pvp)", 0},
        {"Hồi phục #% KI khi bị đánh", 0},
        {"+#% sức đánh chí mạng", 0},
        {"HP+#", 1},
        {"KI+#", 1},
        {"Hút #% HP, KI xung quanh mỗi 5 giây", 1},
        {"Hiệu lực trong # phút", 1},
        {"Sát thương chuẩn #%", 1},
        {"Công đức +#", 2},
        {"Số lần sử dụng còn lại +#", 2},
        {"Số yêu quái đã hạ +#", 2},
        {"Chí mạng+#%", 2},
        {"Phản đòn cận chiến+#", 2},
        {"Tốc độ di chuyển+#%", 2},
        {"Né đòn: +#", 2},
        {"Chính xác: +#%", 2},
        {"Tấn công+#% khi đánh quái", 2},
        {"PIN #", 2},
        {"Yêu cầu sức mạnh # tỉ", 2},
        {"HP+#K", 2},
        {"KI+#K", 2},
        {"Làm tăng trọng lực, gây chậm mọi người xung quanh", 2},
        {"Tàng hình mỗi 5 giây", 2},
        {"Hóa đá mọi người xung quanh mỗi 30 giây", 2},
        {"+# HP/30s", 2},
        {"+# KI/30s", 2},
        {"Biến Sôcôla mọi người xung quanh mỗi 30 giây", 5},
        {"Không giao dịch", 0},
        {"Số lượng #", 0},
        {"Không bị hóa Xương", 0},
        {"Dịch chuyển tức thời", 6},
        {"Tinh ấn", 6},
        {"Nguyệt ấn", 6},
        {"Nhật ấn", 6},
        {"Số lần đã ký gửi #", 4},
        {"Chỉ có tác dụng khi hợp thể", 5},
        {"<Cập nhật bản mới để xem>", 6},
        {"Siêu cải trang # đá ngũ sắc", 7},
        {"Chỉ số thưởng +#:", 7},
        {"Tấn công+#% lên quái bay", 7},
        {"Tấn công+#% lên quái khỉ", 7},
        {"Tấn công+#% lên quái mặt đất", 7},
        {"Tấn công+#% lên tộc Namếc", 7},
        {"Tấn công+#% lên tộc Trái đất", 7},
        {"Giáp+#", 0},
        {"HP, KI+#", 2},
        {"Tấn công+#%", 1},
        {"Sức đánh+#%", 1},
        {"Sôn Gô Ku ss#", 0},
        {"Ca Đic siêu ss#", 0},
        {"Broly", 0},
        {"Mr. Santa", 0},
        {"Broly ss#", 0},
        {"Ca Lích", 0},
        {"Thên Xin Hăng", 0},
        {"Pic", 0},
        {"Siêu na mếc #", 0},
        {"Sôn Gô Tên", 0},
        {"Sôn Gô Ku", 0},
        {"Phục hồi thể lực #%", 2},
        {"Còn lại # ngày", 0},
        {"Còn lại # giờ", 0},
        {"Còn lại # phút", 0},
        {"Chưa có", 0},
        {"Dùng nâng cấp găng tay", 0},
        {"Dùng để nâng cấp áo", 0},
        {"Dùng để nâng cấp quần", 0},
        {"Dùng để nâng cấp giày", 0},
        {"Dùng để nâng cấp rađa", 0},
        {"Cấp #", 0},
        {"", 0},
        {"Dùng để ép thành đá", 0},
        {"Dùng để làm phép", 0},
        {"Vip", 0},
        {"HP+#%", 0},
        {"Sức hủy diệt+#%", 0},
        {"Đệ tử #% sức đánh", 0},
        {"HP+#%/30s", 0},
        {"KI+#%/30s", 0},
        {"Không bị quái chủ động đánh và giảm 20% sát thương khi bị đánh", 0},
        {"Tăng 20% sức mạnh và tiềm năng nhận được khi đánh quái", 0},
        {"Dùng để bay không tốn KI", 0},
        {"Dùng để bay và phục hồi KI", 0},
        {"Ký gửi vàng", 0},
        {"Ký gửi ngọc", 0},
        {"Cộng #% exp khi đánh quái", 0},
        {"Dùng để bay và phục hồi HP, KI", 0},
        {"Tặng cho người khác (bỏ ra đất) sẽ được nhận may mắn", 0},
        {"Mở ra để nhận may mắn", 0},
        {"Chúc tết bang hội và mọi người kèm theo pháo hoa", 0},
        {"Hạn sử dụng # ngày", 0},
        {"Giảm #% sát thương", 0},
        {"Biến #% tấn công thành HP", 0},
        {"Biến #% tấn công thành KI", 0},
        {"Phản #% sát thương", 0},
        {"Xuyên giáp #% chưởng", 0},
        {"Xuyên giáp #% cận chiến", 0},
        {"+#% vàng rơi", 0},
        {"+#% tiềm năng, sức mạnh", 0},
        {"# Sao Pha Lê", 0},
        {"KI +#%", 0},
        {"Biến #% tấn công quái thành HP", 0},
        {"Vô hình khi không đánh quái và boss", 0},
        {"Chống lạnh", 0},
        {"# Sao Pha Lê", 0},
        {"#% Né đòn", 0},
        {"Hôi, giảm #% HP", 0},
        {"Dò pha lê", 0},
        {"Phân tâm", 0},
        {"Giảm #% khi mua Avatar hoặc Cải trang", 0},
        {"Ném cho Sói Hẹc Quyn", 0},
        {"+#% TĐ chạy", 0},
        {"Biến cà rốt", 0},
        {"Kháng TDHS", 0},
        {"Đẹp: bản thân và người xung quanh tăng sức đánh +#%", 0},
        {"Tới ngay mục tiêu và gây choáng trong # mili giây", 0},
        {"Gây mù xung quanh trong # giây", 0},
        {"Ra đòn sau # giây", 0},
        {"Ru ngủ trong # giây", 0},
        {"Bảo vệ trong # giây", 0},
        {"Trói gô mục tiêu trong # giây", 0},
        {"Tỉnh giấc bị yếu đi -#% sức đánh trong 10 giây", 0},
        {"Tăng và hồi phục #% HP tạm thời cho mình và xung quanh trong 30 giây", 0},
        {"Biến sôcôla làm yếu đi -#% sức đánh trong 30 giây", 0},
        {"Set Thên Xin Hăng", 0},
        {"Set Kirin", 0},
        {"Set Sôngôku", 0},
        {"Set Picolo", 0},
        {"Set Ốc tiêu", 0},
        {"Set Pikkoro Daimao", 0},
        {"Set Kakarot", 0},
        {"Set Ca Đíc", 0},
        {"Set Nappa", 0},
        {"$(5 món +100% sát thương đấm Galick)", 9},
        {"$(5 món x5 thời gian hóa khỉ)", 9},
        {"$(5 món +80% HP)", 9},
        {"$(5 món x2 thời gian chói mắt)", 9},
        {"$(5 món +100% sát thương Quả Cầu Kênh Khi)", 9},
        {"$(5 món +100% sát thương Kamejoko)", 9},
        {"$(5 món +100% sát thương Masenkosappo +50% KI)", 9},
        {"$(5 món Bất tử xung quanh khi đánh quái)", 9},
        {"$(5 món +150% sát thương +20% chí mạng và bất tử đệ từ Đẻ Trứng)", 9},
        {"$(Ở gần 1 CT Dr Slum khác loại +20% sức đánh +66% tốc độ chạy)", 0},
        {"$(Ở gần 2 CT Dr Slum khác loại +30% sức đánh +100% tốc độ chạy)", 0},
        {"+#% sức đánh", 0},
        {"+#% tốc độ chạy", 0},
        {"(Chỉ số tăng khi ở gần CT Hải Tặc khác loại)", 0},
        {"(Chỉ số tăng khi ở gần Android Sát Thủ khác loại)", 0},
        {"$(Ở gần 1 CT nhóm Piláp khác loại +20% sức đánh +66% tốc độ chạy)", 0},
        {"$(Ở gần 2 CT nhóm Piláp khác loại +30% sức đánh +100% tốc độ chạy)", 0},
        {"#% tỉ lệ phát nổ sau khi chết", 0},
        {"Không thể bán lại", 0},
        {"Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái", 0},
        {"Cộng dồn 1% sức đánh khi chỉ dùng chiêu đấm, tối đa #%", 0},
        {"Giảm #% mọi sát thương khi KI dưới 20%", 0},
        {"Khi ở trần và không đeo cải trang sẽ có cơ hội tìm thấy vật phẩm sự kiện", 0},
        {"x# sức đánh đòn chưởng cơ bản mỗi phút", 0},
        {"+#% TN, SM cho đệ tử khi sư phụ mặc", 0},
        {"Thêm # ngọc mỗi ngày khi đánh quái.", 0},
        {"Cute hồi #% KI/s bản thân và xung quanh", 0},
        {"Biến người xung quanh thành Bí Ngô", 0},
        {"Đổi bằng # điểm sự kiện", 0},
        {"Cơ hội ra đòn +#% sát thương lửa khi cận chiến quái", 0},
        {"Ngầu +#% sức đánh lên quái khi bay với Cải Trang Tàu Pảy Pảy", 0},
        {"Tạo không khí lạnh", 0},
        {"Hấp thụ sức mạnh rồi bộc phá", 0},
        {"Cơ hội hạ độc đối thủ", 0},
        {"Ngầu +#% sức đánh lên quái khi bay với Cải Trang nhà Fide", 0},
        {"Số lượng #K", 0},
        {"#", 0},
        {"Phục hồi #% HP và KI cho đồng đội", 0},
        {"Sự kiện năm #", 0},
        {"Giảm #% thời gian bị mù", 0},
        {"$(Ở gần đủ 5 loại +20% sức đánh +50% tốc độ chạy)", 0},
        {"$(Tối đa +2% tất cả khi ở gần Mabư mập)", 0},
        {"KI+#%/10s", 0},
        {"+2% sức đánh, tối đa 10% khi ở gần Cải Trang tộc Demons Frost", 0},
        {"+#% sức đánh khi ở gần Cải Trang Black Gohan Rose", 0},
        {"Dịch chuyển tức thời +#% sát thương", 0},
        {"+#% sát thương đệ từ trứng", 0},
        {"Giảm #% thời gian hồi Khiên", 0},
        {"+#% sức đánh, tối đa 10% khi ở gần Gohan xanh, Poc đỏ, Arale búp bê", 0},
        {"+# giờ sử dụng", 0},
        {"Biến kẹo 30 giây", 0},
        {"Giảm # giây thời gian bị mù", 0},
        {"Đệ tử chưởng kamejoko +#% sát thương", 0},
        {"Đệ tử chưởng antomic +#% sát thương", 0},
        {"Đệ tử chưởng masenko +#% sát thương", 0},
        {"Né chí mạng+#%", 0},
        {"+#% Chí mạng", 0},
        {"+#% sức đánh, tối đa 11% khi ở gần Cải trang cầu thủ khác", 0},
        {"+#% sức đánh, tối đa 10% khi ở gần Cải trang hè khác", 0},
        {"+#% sức đánh, tối đa 10% khi ở gần Cải trang siêu nhân khác", 0},
        {"Xinh +#% sức đánh, tối đa 18% khi ở gần Cải trang Thỏ khác", 0},
        {"Tấn công+#% lên tộc Xayda", 7},
        {"Giảm #% sát thương từ tộc Trái Đất", 7},
        {"Giảm #% sát thương từ tộc Namếc", 7},
        {"Giảm #% sát thương từ tộc Xayda", 7},
        {"Tấn công+#% gần 2 thành viên bang", 7},
        {"HP+#% gần 2 thành viên bang", 7},
        {"KI+#% gần 2 thành viên bang", 7},
        {"Tấn công+#% lên Boss", 7},
        {"Đi cùng CT Diệt Quỷ +#% SĐ, tối đa 18%", 7},
        {"Vật phẩm hiếm rơi từ quái (+#%)", 0},
        {"Vật phẩm hiếm rơi từ boss (+#%)", 0},
        {"Trang bị đã chuyển hóa", 0},
        {"Bị rớt cấp # lần", 0},
        {"# Dòng chỉ số ẩn", 0},
        {"Giám định #/5", 0},
        {"Độ bền #/1000", 0},
        {"Giá bán: # triệu vàng", 0},
        {"Phạm vi tuyệt kỹ +#%", 0},
        {"Số lượng mục tiêu +#", 0},
        {"Tuyệt kỹ +#% sát thương", 0},
        {"- Chưa giám định", 0},
        {" ---------", 0},
        {"Số lần tẩy #", 0},
        {"Hoàn thành #%", 0},
        {"Phục hồi #% HP và  KI mỗi 30 giây cho bản thân và đồng bang", 0},
        {"120 giây kích nộ sức đánh #% trong 30 giây", 0},
        {"120 giây kích hồi #% HP trong vòng 30 giây", 0},
        {"Giảm thời gian cooldown của tất cả kỹ năng về 0,1 giây", 0},
        {"Giảm # giây bị phong ấn của Ma Phong Ba", 0},
        {"Cute +#% SĐ cho mình và người xung quanh", 0},
        {"Giảm #% tác dụng của các đòn khống chế khi dùng khiên năng lượng", 0},
        {"Cường hóa tới ô sao pha lê #", 0},
        {"Lạnh gây giảm #% HP , KI mỗi 30s cho những người xung quanh", 0},
        {"+# triệu tiềm năng, sức mạnh", 0},
        {"Hạn sử dụng hoặc vĩnh viễn", 0},
        {"Số lần giao dịch còn lại: #", 0},
        {"Set Gohan", 0},
        {"$(5 món +300% may mắn +50% vàng rơi từ quái)", 9},
        {"Số lần ký gửi còn lại: #", 0},
        {"+#% May mắn", 0},
        {"Set Nail chiến binh Namếc", 0},
        {"$[2] Tăng nhẹ sát thương chí mạng", 10},
        {"$[4] Tăng vừa sát thương Masenko", 10},
        {"$[5] Tăng mạnh sát thương Masenko", 10},
        {"Set Cađic M", 0},
        {"$[2] Tăng nhẹ HP và phạm vi ảnh hưởng chiêu phát nổ", 10},
        {"$[4] Tăng nhẹ sát thương chiêu phát nổ", 10},
        {"$[5] Tăng mạnh sát thương chiêu phát nổ", 10},
        {"Set Thần Vũ Trụ Kaio", 0},
        {"$[2] Tăng mạnh chí mạng", 10},
        {"$[4] Giảm nhẹ hao HP,KI chiêu Kaioken", 10},
        {"$[5] Tăng mạnh sát thương và giảm mạnh hao HP,KI chiêu Kaioken", 10},
        {"Hắc hóa: +#% HP cho người chơi xung quanh", 0},
        {"Cool: +#% sức đánh bản thân và đồng minh", 0},
        {"Hồi HP +#%/10s cho bản thân và đồng minh", 0},
        {"Hạn sử dụng # giờ", 0},
        {"# Kilis", 0},
        {"Set Thần hủy diệt Champa", 0},
        {"$[2] Tăng vừa phải sát thương lên boss", 10},
        {"$[4] Tăng đáng kể sát thương lên boss", 10},
        {"$[5] Tăng mạnh sát thương lên boss và tăng đáng kể sức đánh chí mạng", 10},
        {"Dành cho đệ tử 2", 0},
        {"Ngầu +#% giảm sát thương cho người xung quanh", 0},
        {"#% cơ hội ra Chống Lạnh", 0},
        {"Sát thương chuẩn (5-10%)", 0},
        {"Wow: Tăng #% Chí mạng cho người xung quanh", 0},
        {"Sát thương cuối +#%", 0},
        {"Hạn sử dụng: #", 0},
        {"$[2] Tăng vừa phải sức đánh và sát thương chí mạng", 10},
        {"$[4] Tăng đáng kể sức đánh và sát thương chí mạng", 10},
        {"$[5] Tăng mạnh sức đánh và sát thương chí mạng", 10},
        {"Set Thần hủy diệt Beerus", 0},
    };
    /** Mã cũ của server -> mã mới (chính thức; dòng riêng của server dời sang 280 - 295). */
    static final int[][] MAP = {{39, 280}, {42, 281}, {90, 282}, {91, 283}, {92, 284}, {115, 268}, {163, 265}, {167, 266}, {168, 267}, {169, 285}, {172, 286}, {250, 253}, {251, 263}, {252, 287}, {253, 160}, {254, 288}, {255, 289}, {256, 290}, {257, 254}, {258, 255}, {259, 256}, {260, 257}, {261, 291}, {262, 292}, {263, 163}, {264, 293}, {265, 294}, {266, 295}, {267, 258}, {268, 100}, {269, 259}, {270, 262}, {271, 169}, {272, 168}, {273, 42}, {274, 260}, {275, 250}, {278, 108}, {279, 106}};
    /** Dòng riêng của server (không có trong bảng chính thức): {mã mới, tên}. */
    static final Object[][] CUSTOM = {
        {276, "Giáp #%"},
        {277, "Tạo ra phân thân gây mù đối phương CD # giây"},
        {280, "Đi cùng Cờ Vạn Hoa Đồng tăng #% sát thương cuối"},
        {281, "Đi cùng Pet Xên Max tăng #% giảm sát thương"},
        {282, "Ảo Thuật: tăng #% sức đánh, giảm 50% sát thương nhận vào trong 3 giây (hồi 120 giây)"},
        {283, "Đi cùng Cờ World Cup 2026 tăng #% chí mạng"},
        {284, "Đi cùng SKH Beerus tăng #% chí mạng"},
        {285, "Đi cùng Pet Xên hoàn thiện tăng #% sát thương chí mạng"},
        {286, "Đi cùng Pet Cửu Vĩ Hồ tăng #% HP"},
        {287, "Chống năng lượng xấu"},
        {288, "Khi HP dưới 50% tăng #% sức đánh trong 3 giây (hồi 180 giây)"},
        {289, "Đi cùng Lưỡi hái hồng tăng #% sức đánh chí mạng"},
        {290, "+#% sức đánh, tối đa 12% khi ở gần Lý Tiểu Nương : Hầu Gái xanh,hồng,bikini"},
        {291, "Hào quang chân Sao Pha Lê 10: SĐ +6%, HP +6%, KI +6%, ST cuối +2% (không cộng dồn)"},
        {292, "Biến người xung quanh thành Zombi mỗi 30 giây"},
        {293, "Đi cùng CT Black Goku tăng #% sức đánh, HP, KI"},
        {294, "Giảm #% sức đánh của người xung quanh, tối đa 10 người. Mặc CT hè Pic, Poc, King Kong không bị ảnh hưởng"},
        {295, "Vĩnh viễn"},
    };


    private static final Map<Integer, Integer> M = new HashMap<>();

    static {
        for (int[] p : MAP) {
            M.put(p[0], p[1]);
        }
    }

    static int map(int id) {
        Integer n = M.get(id);
        return n == null ? id : n;
    }

    private OptionRemapMigration() {
    }

    private static volatile Boolean done;

    /** Đã chuyển sang bảng option chính thức chưa (đọc 1 lần). */
    public static boolean done(Connection con) {
        if (done == null) {
            try {
                done = Dot77Migration.exists(con, "select 1 from server_migration where name = '" + NAME + "'");
            } catch (Exception e) {
                done = false;
            }
        }
        return done;
    }

    /** Mã option đúng lúc chạy: các đoạn cập nhật chạy mỗi lần khởi động viết theo mã cũ dùng hàm này để ghi đúng mã. */
    public static int cur(Connection con, int oldId) {
        return done(con) ? map(oldId) : oldId;
    }

    public static void run(Connection con) {
        try {
            if (Dot77Migration.exists(con, "select 1 from server_migration where name = '" + NAME + "'")) {
                return;
            }
        } catch (Exception e) {
            throw new RuntimeException("Không kiểm tra được server_migration: " + e.getMessage(), e);
        }
        boolean auto = true;
        try {
            auto = con.getAutoCommit();
            backup(con); // create table ... as select: tự commit, làm trước giao dịch
            if (!hasColumn(con, "item_option_template", "type")) { // DDL tự commit: làm trước giao dịch (nếu không sẽ chốt luôn phần đã đổi)
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("alter table item_option_template add column type int not null default 0");
                }
            }
            con.setAutoCommit(false);
            rebuildTable(con); // thêm / đổi tên dòng trước (khoá ngoại item_shop_option -> item_option_template), không xoá dòng nào
            int n = 0;
            try (Statement st = con.createStatement()) {
                StringBuilder c = new StringBuilder("case option_id");
                for (int[] p : MAP) {
                    c.append(" when ").append(p[0]).append(" then ").append(p[1]);
                }
                c.append(" else option_id end");
                n += st.executeUpdate("update item_template_option set option_id = " + c + " where option_id in (" + keys() + ")");
                n += st.executeUpdate("update item_shop_option set option_id = " + c + " where option_id in (" + keys() + ")");
            }
            n += remapColumns(con, "player", "id", new String[]{"items_body", "items_bag", "items_box", "items_box_lucky_round", "items_daban"}, 'A');
            n += remapColumns(con, "player", "id", new String[]{"pet"}, 'P');
            n += remapColumns(con, "player_extra", "player_id", new String[]{"item_foot"}, 'B');
            n += remapColumns(con, "player_extra", "player_id", new String[]{"collection"}, 'L');
            n += remapColumns(con, "shop_ky_gui", "id", new String[]{"itemOption"}, 'C');
            n += remapColumns(con, "data_badges", "id", new String[]{"Options"}, 'C');
            n += remapColumns(con, "radar", "id", new String[]{"options"}, 'C');
            try (Statement st = con.createStatement()) {
                st.executeUpdate("insert into server_migration (name) values ('" + NAME + "')");
            }
            con.commit();
            done = true;
            Logger.success("Bảng item option chính thức: đã đổi mã " + n + " dòng / ô dữ liệu (sao lưu bak_opt0412_*)\n");
        } catch (Exception e) {
            try {
                con.rollback();
            } catch (Exception ignored) {
            }
            throw new RuntimeException("Chuyển bảng item option THẤT BẠI, đã hoàn tác: " + e.getMessage(), e);
        } finally {
            try {
                con.setAutoCommit(auto);
            } catch (Exception ignored) {
            }
        }
    }

    private static String keys() {
        StringBuilder b = new StringBuilder();
        for (int[] p : MAP) {
            b.append(b.length() > 0 ? "," : "").append(p[0]);
        }
        return b.toString();
    }

    private static boolean hasTable(Connection con, String t) throws Exception {
        try (ResultSet rs = con.getMetaData().getTables(con.getCatalog(), null, t, null)) {
            return rs.next();
        }
    }

    private static boolean hasColumn(Connection con, String t, String c) throws Exception {
        try (ResultSet rs = con.getMetaData().getColumns(con.getCatalog(), null, t, c)) {
            return rs.next();
        }
    }

    private static void backup(Connection con) throws Exception {
        for (String t : new String[]{"item_option_template", "item_template_option", "item_shop_option", "player", "player_extra", "shop_ky_gui", "data_badges", "radar"}) {
            if (hasTable(con, t) && !hasTable(con, "bak_opt0412_" + t)) {
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("create table bak_opt0412_" + t + " as select * from " + t);
                }
            }
        }
    }

    private static int remapColumns(Connection con, String table, String key, String[] cols, char fmt) throws Exception {
        if (!hasTable(con, table)) {
            return 0;
        }
        int changed = 0;
        for (String col : cols) {
            if (!hasColumn(con, table, col)) {
                continue;
            }
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("select " + key + ", " + col + " from " + table);
                    PreparedStatement up = con.prepareStatement("update " + table + " set " + col + " = ? where " + key + " = ?")) {
                while (rs.next()) {
                    String v = rs.getString(2);
                    if (v == null || v.isEmpty()) {
                        continue;
                    }
                    String nv = switch (fmt) {
                        case 'A' -> remapItemList(v);
                        case 'P' -> remapPet(v);
                        case 'B' -> remapNestedItem(v);
                        case 'L' -> remapNestedList(v);
                        default -> remapObjects(v);
                    };
                    if (nv != null && !nv.equals(v)) {
                        up.setString(1, nv);
                        up.setObject(2, rs.getObject(1));
                        up.addBatch();
                        changed++;
                    }
                }
                up.executeBatch();
            }
        }
        return changed;
    }

    /** Danh sách món dạng chuỗi (như PlayerDAO lưu): ["[id,sl,\"[\\\"[op,param]\\\",...]\",time]", ...]. */
    static String remapItemList(String json) {
        Object o = JSONValue.parse(json);
        if (!(o instanceof JSONArray arr)) {
            return json;
        }
        for (int i = 0; i < arr.size(); i++) {
            Object el = arr.get(i);
            Object it = el instanceof String s ? JSONValue.parse(s) : el;
            if (!(it instanceof JSONArray item) || item.size() < 3) {
                continue;
            }
            Object ops = item.get(2);
            if (ops instanceof String s) {
                Object parsed = JSONValue.parse(s);
                if (!(parsed instanceof JSONArray pa)) {
                    continue;
                }
                item.set(2, remapPairs(pa, true).toJSONString());
            } else if (ops instanceof JSONArray pa) {
                item.set(2, remapPairs(pa, false));
            }
            arr.set(i, el instanceof String ? item.toJSONString() : item);
        }
        return arr.toJSONString();
    }

    /** Mảng các dòng [op, param] (dạng chuỗi hoặc mảng): đổi mã op. */
    private static JSONArray remapPairs(JSONArray pa, boolean asString) {
        JSONArray out = new JSONArray();
        for (Object p : pa) {
            Object q = p instanceof String s ? JSONValue.parse(s) : p;
            if (q instanceof JSONArray pair && pair.size() >= 2) {
                JSONArray np = new JSONArray();
                np.add((long) map(Integer.parseInt(String.valueOf(pair.get(0)))));
                for (int k = 1; k < pair.size(); k++) {
                    np.add(pair.get(k));
                }
                out.add(asString || p instanceof String ? np.toJSONString() : np);
            } else {
                out.add(p);
            }
        }
        return out;
    }

    /** Đệ tử: phần tử 2 là danh sách đồ đệ tử (dạng chuỗi như hành trang). */
    static String remapPet(String json) {
        Object o = JSONValue.parse(json);
        if (!(o instanceof JSONArray arr) || arr.size() < 3) {
            return json;
        }
        Object body = arr.get(2);
        arr.set(2, body instanceof String s ? remapItemList(s) : JSONValue.parse(remapItemList(((JSONArray) body).toJSONString())));
        return arr.toJSONString();
    }

    /** player_extra.item_foot: [id, sl, [[op, param], ...], time]. */
    static String remapNestedItem(String json) {
        Object o = JSONValue.parse(json);
        if (!(o instanceof JSONArray item) || item.size() < 3 || !(item.get(2) instanceof JSONArray pa)) {
            return json;
        }
        item.set(2, remapPairs(pa, false));
        return item.toJSONString();
    }

    /** player_extra.collection: danh sách item_foot. */
    static String remapNestedList(String json) {
        Object o = JSONValue.parse(json);
        if (!(o instanceof JSONArray arr)) {
            return json;
        }
        for (int i = 0; i < arr.size(); i++) {
            if (arr.get(i) instanceof JSONArray item && item.size() >= 3 && item.get(2) instanceof JSONArray pa) {
                item.set(2, remapPairs(pa, false));
            }
        }
        return arr.toJSONString();
    }

    /** Ký gửi / danh hiệu / thẻ rađa: [{"id": op, "param": ...}, ...]. */
    static String remapObjects(String json) {
        Object o = JSONValue.parse(json);
        if (!(o instanceof JSONArray arr)) {
            return json;
        }
        boolean ch = false;
        for (Object e : arr) {
            if (e instanceof JSONObject jo && jo.get("id") != null) {
                int id = Integer.parseInt(String.valueOf(jo.get("id")));
                if (map(id) != id) {
                    jo.put("id", (long) map(id));
                    ch = true;
                }
            }
        }
        return ch ? arr.toJSONString() : json;
    }

    private static void rebuildTable(Connection con) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("insert into item_option_template (id, NAME, type) values (?, ?, ?) on duplicate key update NAME = values(NAME), type = values(type)")) {
            for (int i = 0; i < OFFICIAL.length; i++) {
                ps.setInt(1, i);
                ps.setString(2, (String) OFFICIAL[i][0]);
                ps.setInt(3, (Integer) OFFICIAL[i][1]);
                ps.addBatch();
            }
            java.util.Set<Integer> custom = new java.util.HashSet<>();
            for (Object[] c : CUSTOM) {
                custom.add((Integer) c[0]);
                ps.setInt(1, (Integer) c[0]);
                ps.setString(2, (String) c[1]);
                ps.setInt(3, 0);
                ps.addBatch();
            }
            int max = 0;
            for (Object[] c : CUSTOM) {
                max = Math.max(max, (Integer) c[0]);
            }
            for (int i = OFFICIAL.length; i <= max; i++) { // giữ bảng liền mạch (client J2ME đọc theo thứ tự): mã trống = dòng rỗng
                if (!custom.contains(i)) {
                    ps.setInt(1, i);
                    ps.setString(2, "");
                    ps.setInt(3, 0);
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }
}
