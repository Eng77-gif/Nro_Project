package nro.models.database;

import java.sql.Connection;
import nro.models.utils.Logger;

import static nro.models.database.Dot77Migration.exists;
import static nro.models.database.Dot77Migration.update;

/** Đợt 142: Lãnh địa Bang Hội (map 153) như Dũng Phạm: thêm Dr. Brief (nâng cấp bang, tên viết tắt), Rương đồ và Panchy (cửa hàng biểu tượng / bùa bang, rương bang hội). */
public class Dot142Migration {

    public static void run(Connection con) {
        try {
            if (exists(con, "select 1 from server_migration where name = 'lanh_dia_bang_npc_v2'")) {
                return;
            }
            // Panchy: mẫu 68 đã đổi thành King Furry nên dùng mẫu mới 112; hình Panchy gốc: part 787 / 788 / 789, avatar 7188
            update(con, "insert ignore into npc_template (id, NAME, head, body, leg, avatar) values (112, 'Panchy', 787, 788, 789, 7188)");
            update(con, "update npc_template set head = 787, body = 788, leg = 789, avatar = 7188 where id = 112");
            // vị trí như Dũng Phạm: Giu-ma Đầu Bò, Dr. Brief trên bục, Rương đồ và Panchy ở nền dưới
            update(con, "update map_template set npcs = '[[47,437,432],[10,913,192],[3,655,744],[112,745,744]]' where id = 153");
            update(con, "insert into server_migration (name) values ('lanh_dia_bang_npc_v2')");
            Logger.success("Đợt 142: Lãnh địa Bang Hội có Giu-ma Đầu Bò, Dr. Brief, Rương đồ, Panchy\n");
        } catch (Exception e) {
            Logger.error("Đợt 142: " + e.getMessage() + "\n");
        }
    }
}
