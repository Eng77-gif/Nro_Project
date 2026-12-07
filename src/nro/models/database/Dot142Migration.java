package nro.models.database;

import java.sql.Connection;
import nro.models.utils.Logger;

import static nro.models.database.Dot77Migration.exists;
import static nro.models.database.Dot77Migration.update;

/** Đợt 142: Lãnh địa Bang Hội (map 153) như Dũng Phạm: thêm Dr. Brief (nâng cấp bang, tên viết tắt) và Panchy (cửa hàng biểu tượng / bùa bang, rương bang hội). */
public class Dot142Migration {

    public static void run(Connection con) {
        try {
            if (exists(con, "select 1 from server_migration where name = 'lanh_dia_bang_npc'")) {
                return;
            }
            // Panchy: mẫu 68 đã đổi thành King Furry nên dùng mẫu mới 112, hình Bunma
            update(con, "insert ignore into npc_template (id, NAME, head, body, leg, avatar) values (112, 'Panchy', 42, 43, 44, 562)");
            update(con, "update map_template set npcs = concat(left(npcs, length(npcs) - 1), ',[10,871,192]]') where id = 153 and npcs like '[[%' and npcs not like '%[10,%'");
            update(con, "update map_template set npcs = concat(left(npcs, length(npcs) - 1), ',[112,1010,192]]') where id = 153 and npcs like '[[%' and npcs not like '%[112,%'");
            update(con, "insert into server_migration (name) values ('lanh_dia_bang_npc')");
            Logger.success("Đợt 142: thêm Dr. Brief và Panchy ở Lãnh địa Bang Hội\n");
        } catch (Exception e) {
            Logger.error("Đợt 142: " + e.getMessage() + "\n");
        }
    }
}
