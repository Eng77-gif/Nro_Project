package nro.models.database;

import java.sql.Connection;
import nro.models.utils.Logger;

import static nro.models.database.Dot77Migration.exists;
import static nro.models.database.Dot77Migration.update;

/**
 * Đợt 143: ký gửi tin vàng thanh toán bằng vàng trong ví thay vì thỏi vàng. Giá tin vàng cũ (đơn vị thỏi) đổi sang vàng theo giá bán
 * thỏi cho cửa hàng 37 triệu / thỏi; giá lô tối đa 2 tỷ vàng (trường int) nên lô trên 54 thỏi bị giữ ở 2 tỷ.
 */
public class Dot143Migration {

    static final long GOLD_PER_TV = 37_000_000L;

    public static void run(Connection con) {
        try {
            if (exists(con, "select 1 from server_migration where name = 'ky_gui_vang_vi'")) {
                return;
            }
            update(con, "update shop_ky_gui set gold = least(gold * " + GOLD_PER_TV + ", 2000000000) where gold > 0");
            update(con, "insert into server_migration (name) values ('ky_gui_vang_vi')");
            Logger.success("Đợt 143: giá tin ký gửi vàng đổi từ thỏi sang vàng\n");
        } catch (Exception e) {
            Logger.error("Đợt 143: " + e.getMessage() + "\n");
        }
    }
}
