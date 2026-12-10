# Danh sách lỗi đã sửa — Teamobi2026

Commit `26569b3` là mã nguồn gốc. Mỗi commit sau đó gom một nhóm lỗi; xem `git log -p` để biết chi tiết từng thay đổi.

## 1. Nhân bản đồ / in tiền

| Khu vực | Lỗi | File |
|---|---|---|
| Ký gửi | Người mua trả **vàng thường**, người bán lại nhận **thỏi vàng** → in tiền bằng 2 tài khoản | `shop_ky_gui/ConsignShopService.java` |
| Ký gửi | Điều kiện `x > 99 && x < 0` luôn sai nên không có giới hạn số lượng/giá; không kiểm tra ô hành trang (lỗi id); hành trang đầy thì mất đồ/tiền | `ConsignShopService.java` |
| Ký gửi | Lưu bằng `TRUNCATE` + insert không transaction, lỗi giữa chừng là mất toàn bộ shop | `ConsignShopManager.java` |
| Ký gửi | Đưa lên trang đầu: kiểm tra 50 ngọc nhưng trừ 5, `isUpTop` kiểu byte bị cộng dồn đến tràn âm, không lưu DB | `npc/NpcFactory.java` |
| Giao dịch | Một người bấm "Đồng ý" 2 lần là giao dịch tự chốt dù bên kia chưa đồng ý | `services_func/Trade.java` |
| Giao dịch | Không kiểm tra số vàng thật đang có (vàng âm); hành trang bị ghi đè bằng bản sao lúc mở giao dịch; vẫn thêm được đồ sau khi khóa | `Trade.java` |
| Giao dịch với bot | Người chơi không bao giờ nhận được đồ của bot; số lượng bị làm tròn lên | `Trade.java`, `Bot/BotGiaoDich.java` |
| Nhặt đồ | `isPickedUp` không bao giờ được bật → gửi 2 gói nhặt cùng lúc thì nhận đồ 2 lần | `map/Zone.java` |
| Ghép đồ | Gửi cùng một ô hành trang 2 lần thì 1 vật phẩm được tính là 2 nguyên liệu; vẫn ghép được với đồ đã chuyển khỏi hành trang | `combine/CombineService.java` |
| Shop đặc biệt | Mua bằng ngọc **không bị trừ ngọc** | `shop/ShopService.java` |
| Shop | Giá hồng ngọc lại so với ngọc xanh; shop điểm sự kiện có giá mặc định 0; shop Chipi không thu tiền; SANTA_HEAD đổi kiểu tóc tùy ý miễn phí; trừ tiền trước rồi mới kiểm tra điều kiện | `ShopService.java` |
| Cộng tiềm năng | `point * (...)` bị tràn int → giá âm hoặc rất rẻ | `player/NPoint.java` |
| Thách đấu | Lớp cha gọi `start()` trước khi tiền cược được gán → không trừ cược nhưng người thắng vẫn nhận thưởng | `matches/ThachDau.java` |
| Form nhập | Form của admin (bot, tặng đồ, đổi tên…) không kiểm tra quyền; tặng ngọc bị tràn int (âm); tặng hồng ngọc lại trừ ngọc xanh; bán thỏi vàng nhận số âm; đổi VND không kiểm tra kết quả trừ tiền trong DB | `services_func/Input.java`, `database/PlayerDAO.java` |
| Vòng quay | Gửi số lượt âm → giá âm → được cộng ngọc/vàng | `services_func/LuckyRound.java` |
| Hàm dùng chung | `subQuantityItem` với số âm biến phép trừ thành phép cộng | `services/InventoryService.java` |
| Võ đài sinh tử | Hiển thị phí bằng "thỏi vàng" nhưng trừ vàng thường | `DeathOrAliveArenaService.java` |
| Chuyển hóa trang bị | Không kiểm tra đủ 2 tỷ vàng (vàng âm); bản "Ngọc" hiển thị 5000 ngọc nhưng lại trừ 2 tỷ vàng | `combine/ChuyenHoaTrangBi_*.java` |

## 2. Bảo mật / phân quyền

- **Bang hội**: chỉ cần gửi `clanId` là vào được bất kỳ bang nào (không cần lời mời) → giờ phải có lời mời, hiệu lực 5 phút.
- Giải tán bang ở NPC không kiểm tra quyền bang chủ; các thành viên khác vẫn giữ tham chiếu tới bang đã bị xóa.
- Bang chủ tự đuổi được chính mình (bang mất chủ).
- Mã bảo vệ 6 số dò được không giới hạn → khóa 10 phút sau 5 lần sai; trước đây còn chấp nhận cả mã âm.
- Path traversal ở lệnh xin ảnh theo tên (`../`).
- Tạo nhân vật: chấp nhận giới tính ngoài 0–2 và cho tạo nhiều nhân vật trên 1 tài khoản.
- Giftcode không bao giờ hết hạn (code so ngày tạo với ngày hết hạn); số lượt giftcode bị trừ trong race condition.

## 3. Crash / NullPointerException / logic

- Đổi đệ tử Uub/Kid Beerus/Jiren: gán `pet = null` rồi đọc `pet.gender` → crash và người chơi mất đệ tử; đổi Jiren lại tạo ra Kid Beerus.
- `MapService.getAllMaps()` gọi đệ quy vô hạn.
- `itemBodyToBox` có điều kiện kiểm tra bị đảo ngược nên chức năng cất đồ đang mặc vào rương không chạy.
- Vật phẩm loại 25 bị mặc 2 lần do switch fall-through (đồ cũ bị mặc lại).
- Danh hiệu bị thêm 2 lần; NPE khi nâng skill đệ tử; NPE ở các boss Majin Buu khi nhận sát thương không phải từ người chơi; NPE khi rồng thần rời đi; NPE ở màn hình nâng cấp vật phẩm.
- Kiểm tra trùng kẻ thù so sánh một phần tử với chính nó.
- VuaHung: `List<Integer>.contains(long)` luôn trả về false → trồng dưa nhiều lần trong một phase.
- `removeClanPlayer` gọi đệ quy lại khi lỗi DB → StackOverflowError.
- Học kỹ năng có thể làm tiềm năng âm; menu "Hủy học kỹ năng" không có code xử lý.
- Máu/sát thương boss phó bản bị tràn int ở cấp cao; x3/x5/x7 HP/KI ở Ngọc Rồng Sao Đen bị tràn khiến người chơi chết luôn.
- Minigame "Chọn ai đây": quỹ thưởng bị tràn int (người thắng nhận số âm); thông báo thắng đi qua đường chat của người chơi nên bị trừ ngọc và giới hạn thời gian.
- Giftcode giới hạn tiền ở 2 tỷ vàng / 200 triệu ngọc nên **làm giảm** tiền của người đang có nhiều hơn mức đó.

## 4. Đa luồng & cơ sở dữ liệu

- Pool kết nối DB `database.max=1` → chỉ cần một truy vấn lồng nhau là cả server treo; đã nâng lên 2/10.
- Reset quà hằng ngày kết nối cứng tới DB `ngocrong` (root, mật khẩu rỗng) thay vì DB đang dùng.
- Danh sách giao dịch, bang hội, rồng thần, giải đấu và chat thế giới được dùng chung giữa nhiều luồng mà không đồng bộ (ConcurrentModificationException); id bang bị trùng khi 2 bang được tạo cùng lúc; danh sách bang tải lên không theo thứ tự nhưng lại được tìm bằng binary search.
- `SimpleDateFormat` tĩnh dùng chung nhiều luồng; log admin không bao giờ được ghi.
- Rò rỉ statement và SQL ghép chuỗi trong phần dọn lịch sử giao dịch và cập nhật bảng xếp hạng.

## 5. Chạy được trên Linux / MySQL mới

- Code đọc `tile_set_info` nhưng file thật tên `tile_set_Info` → chỉ chạy được trên Windows.
- Vòng lệnh console ném `NoSuchElementException` khi chạy nền (không có stdin).
- `mysql-connector-java` 5.1.23 → 5.1.49 (thay thế trực tiếp, checksum khớp Maven Central). Bản 5.1.23 bị crash với MariaDB ≥ 10.10 / MySQL 8. Không nâng lên 8.x vì code dùng `rs.first()` trên ResultSet forward-only.

## Việc cần làm thêm (không sửa trong code)

- **`sql/team2026.sql` có sẵn 3 tài khoản admin `1`, `11`, `111` với mật khẩu `1`.** Hãy đổi mật khẩu hoặc xóa trước khi mở server.
- Mật khẩu tài khoản đang lưu dạng plain text (do web đăng ký quyết định).
- Lệnh khởi động lại dùng `cmd /c start restart_server.bat`, chỉ chạy được trên Windows.
- File `client/LÂU CỒ MOD/XUNGLORDLOCAL_Data/resources.assets.resS` (126 MB, vượt giới hạn 100 MB của GitHub) đã được cắt thành `.part00` + `.part01`. **Trước khi chạy client, hãy chạy `client/ghep_file_client.bat`** (Windows) hoặc `ghep_file_client.sh` để ghép lại.

## Cấu trúc sau khi gộp

- `sql/team2026.sql` là file SQL duy nhất. `nro1.sql` có cùng 41 bảng và cùng cấu trúc nhưng là bản cũ hơn; khác biệt duy nhất là 123 dòng bảng `part` mà `team2026.sql` đã cập nhật. Đã sửa 1 dòng `part` bị trùng id (vị trí 1919 bị ghi nhầm thành id 1949).
- `20.jar` được build lại từ code đã sửa (bản cũ chứa code còn lỗi). `run.bat` vẫn chạy `java -jar 20.jar` như trước.
- `data/` là tài nguyên game của server; `client/` là bản client mod; `Lệnh admin.docx` là tài liệu lệnh admin.
- `build/` và `dist/` là output cũ do NetBeans tự sinh từ code chưa sửa nên không đưa lên.

## Đã kiểm tra

- Toàn bộ mã nguồn biên dịch không lỗi (Java 17).
- SpotBugs chạy lại: tất cả lỗi mức High/Correctness liên quan đã biến mất, không có cảnh báo mới.
- Đã khởi động thật với MariaDB và `team2026.sql`: tải đủ dữ liệu, server lắng nghe cổng 14445, không có exception.
- Client test theo giao thức game: đăng nhập, tạo nhân vật (giới tính sai bị từ chối), một bên bấm đồng ý giao dịch 2 lần thì bị chặn, giao dịch hợp lệ chuyển đúng 5.000.000 vàng, đưa ra số vàng nhiều hơn số đang có thì giao dịch bị hủy.

> **Lưu ý:** id vật phẩm trong các mục đợt 1–5 ở trên là id cũ. Từ đợt 6, id đã xếp lại theo DataNRO; bảng đổi id cũ → mới nằm ở `sql/doi_id_vat_pham.txt`.

## Vật phẩm mới (gói res team 18th7 / 22th8 / 18th9)

Đã thêm 542 icon cho cả 4 mức zoom (x1–x3 tự thu nhỏ từ x4), 59 part mới (id 2099–2157) và 19 vật phẩm vào các slot trống id 1961–1979 trong `sql/team2026.sql`:

| Id | Tên | Loại |
|---|---|---|
| 1961 | Cải trang Broly Xanh | cải trang |
| 1962 | Cải trang Naruto | cải trang |
| 1963 | Cải trang Sasuke | cải trang |
| 1964 | Cải trang Hề Xanh | cải trang |
| 1965 | Cải trang Akatsuki | cải trang |
| 1966 | Cải trang Pan Trung Thu (+100% KI) | cải trang |
| 1967 | Cải trang Kính Vàng | cải trang |
| 1968 | Cải trang Hồn Ma Tóc Xanh | cải trang |
| 1969 | Cải trang Tóc Bạc | cải trang |
| 1970 | Cải trang Tóc Trắng | cải trang |
| 1971 | Cải trang Zamasu Hợp Thể | cải trang |
| 1972 | Cải trang Akaza | cải trang |
| 1973 | Cải trang Beerus (+70% sức đánh, đầu động 3 frame) | cải trang |
| 1974 | Cải trang Nappa Aura (+100% HP) | cải trang |
| 1975 | Pet Cửu Vĩ | pet đi theo |
| 1976 | Pet Robot Đỏ | pet đi theo |
| 1977 | Pet Cừu Bông | pet đi theo |
| 1978 | Pet Hề Súng Nước | pet đi theo |
| 1979 | Pet Ngựa Gỗ | pet đi theo |

- Tên do mình đặt theo hình, hãy đổi lại trong bảng `item_template` nếu cần. Vật phẩm chưa có chỉ số (option) và chưa được bán ở shop nào. Hãy thêm qua admin, giftcode hoặc `item_shop`.
- Pet loại 27 giờ tự hoạt động theo part trong `item_template`, không cần thêm `case` trong code. Thay đổi này cũng sửa pet Ghost Rider (1900) trước đây không bao giờ hiện ra.
- `vsData` và `vsItem` được tăng lên 10 để client tải lại dữ liệu vật phẩm và part.
- 4 frame động tác bị thiếu trong gói đầu (17275, 17281, 17369, 17386) đã được bổ sung từ gói `Icon19th7`, part dùng lại frame gốc. Gói này có thêm avatar 17122 cho bộ Hề Xanh và các icon 17390–17393.
- Các icon 17232–17235 trên server cũ là ảnh trống, không dùng ở đâu; đã được thay bằng hình của bộ Hồn Ma Tóc Xanh.
- Còn khoảng 80 icon trong gói không gắn với part nào (frame Sharingan 17054–17088, cúp World Cup, khóa, đèn lồng Doraemon, thỏ mặt trăng…). Mình đã chép các icon này vào `data/icon`, nhưng chưa tạo vật phẩm vì gói không có thông tin để biết chúng là gì.

- Beerus, Nappa Aura và Pan Trung Thu được bán ở SHOP_VIP › tab Cải trang với giá 300 ngọc, giống các cải trang VIP khác. Chỉ số nằm trong `item_shop_option`, nên vật phẩm phát qua admin hoặc form tặng đồ cũng nhận đúng chỉ số này.

## Đợt Trung Thu / World Cup 2026 (chỉ số, vật phẩm mới, vòng quay, boss)

### Chỉ số mặc định theo vật phẩm
Bảng mới `item_template_option` (template_id, option_id, param, param_max, chance, group_id) lưu chỉ số của từng vật phẩm, hỗ trợ:
- khoảng ngẫu nhiên, ví dụ Pet Xên "17–23%";
- tỉ lệ có dòng, ví dụ Pet Kuma "10% có chống lạnh";
- nhóm chọn 1 dòng, ví dụ Lồng Đèn "1 dòng ẩn trong các dòng sau".

Hàm `getListOptionItemShop` ưu tiên đọc bảng này, nên vòng quay, boss rơi đồ và lệnh admin/tặng đồ đều ra đúng chỉ số.

### Chỉ số mới có tác dụng thật
| Option | Tên | Cách tính |
|---|---|---|
| 10 | Sát thương chuẩn #% | Khi đánh người chơi, phần % này bỏ qua né, giáp % và giáp trừ. Khi đánh boss, cộng thẳng vào sát thương. |
| 204 | Tấn công +#% lên Boss | Nhân thêm khi mục tiêu là boss |
| 251 | Sát thương cuối +#% | Nhân vào sát thương cuối cùng |
| 252 | Chống năng lượng xấu | Miễn hiệu ứng "hôi, giảm HP" của người xung quanh (ví dụ E10) |
| 253 | +#% TN, SM cho đệ tử khi sư phụ mặc | Cộng vào TN, SM đệ tử nhận |
| 254 | Akaza: HP dưới 50% tăng #% sức đánh 3 giây | Hồi chiêu 180 giây |
| 255 / 256 / 258 | Hiệu ứng đi cùng | Naruto + Pet Kuma +7% HP; Sasuke + Cờ Vạn Hoa Đồng +1% sát thương cuối; Ván bay WC 2026 + Cờ World Cup 2026 +7% chí mạng |
| 257 | Ảo Thuật (Cờ Vạn Hoa Đồng) | +50% sức đánh và giảm 50% sát thương nhận vào trong 3 giây, hồi chiêu 120 giây, tự kích hoạt khi bị đánh |

Các option của danh hiệu (chí mạng, sát thương chuẩn…) trước đây bị bỏ qua, chỉ có sức đánh/HP/KI/né có tác dụng. Giờ mọi option của danh hiệu đều được tính. Đã sửa dữ liệu danh hiệu KOL bị ghi nhầm.

### Vật phẩm
- Chỉ số theo ảnh cho Akaza, Naruto, Sasuke, Akatsuki, Beerus, Nappa Aura, Pan Trung Thu 2026, Pet Kuma (đổi tên từ Pet Cửu Vĩ), Pet Ngựa Thành Troy. Hề Xanh đổi tên thành "Cải trang chú hề Picolo" theo DataNRO.
- Vật phẩm mới, id 1980–1995:

| Id | Tên | Ghi chú |
|---|---|---|
| 1980 | Bóng Mờ Trung Thu | |
| 1981 | Lồng Đèn Dôremon | hình động đèn Doraemon trên lưng |
| 1982 | Cờ Vạn Hoa Đồng | hình động Sharingan |
| 1983–1984 | Đại Bàng Đất Sét Nổ, bản VIP | |
| 1985 | Ván bay WC 2026 | |
| 1986 | Cờ World Cup 2026 | |
| 1987 | Ván bay Trung Thu 2026 | |
| 1988 | Bóng WC 2026 | |
| 1989 | Pet Minion 2026 | |
| 1990–1992 | Pet Xên bọ hung con / hoàn thiện / Max | |
| 1993–1995 | Danh hiệu Phá Cổ Trung Thu / VIP / Perfect | |

- Vật phẩm danh hiệu (type 36) giờ dùng được để kích hoạt danh hiệu: hạn theo vật phẩm, không có hạn thì vĩnh viễn.
- Có đủ 3 Pet Xên vĩnh viễn (trong hành trang, rương hoặc trên người) thì tự nhận danh hiệu Perfect khi vào game hoặc khi mặc Pet Xên.

### Nguồn nhận
- **Vòng quay ngọc/vé:** mỗi ô có 3% ra vật phẩm đặc biệt (danh sách trong `RewardService.SPECIAL_WHEEL_ITEMS`). Mỗi món có 3% vĩnh viễn (×3 so với 1% của vật phẩm thường), còn lại có hạn 3–15 ngày.
- **Boss Super Broly:** giáp 65%. Rơi đá nâng cấp, item chí mạng, đồ thần linh (cả găng), ngọc rồng 1–4 sao, sao pha lê cấp 2 ×4–8, sao pha lê, đồ cấp 8–11 (3% ra đồ 8 sao), set Hủy Diệt 1% (từ đợt 3 là SKH Thần hủy diệt Beerus), 1 triệu vàng 5%.

### Phần tạm hoặc chưa làm được
- Gói tài nguyên không có hình nên mình tạm mượn:
  - Đại Bàng dùng hình bay của sao chổi trắng (mount 25).
  - Ván bay WC 2026 dùng tàu vàng (33); Ván bay Trung Thu 2026 dùng mây vàng (34).
  - 3 Pet Xên cùng dùng hình CT Xên nhí (chưa có bản xanh/xanh lá/đỏ).
  - Pet Minion 2026 dùng hình Pet Minion.
  - Bóng WC 2026 và Cờ World Cup 2026 dùng icon cúp.
  - Bóng Mờ Trung Thu chưa có hình trên lưng.
  - Danh hiệu mới chưa có hiệu ứng hình (idEffect 300–302).
- Tỉ lệ rơi của boss và vòng quay do mình đặt (ảnh không ghi), chỉnh trong `SuperBroly.reward` và `RewardService`.
- "Hộp đá cấp 9" và "Hộp NRO Xanh" chưa có trong database. Boss rơi đá nâng cấp thay cho hộp đá; Hộp NRO Xanh chưa rơi.
- Tanjiro, Inosuke (2 bản), Zenitsu, Nezuko, Pet cậu vàng, "Cờ Mãi Dell Thành Công" chưa có hình nên chưa tạo. Thượng Tam = Akaza đã có.
- "Hề Hước: +5% né cho người xung quanh" của chú hề Picolo mới chỉ là mô tả, chưa có hiệu ứng.

## Đợt 3: Đường Phố, SKH Beerus, bóng bước chân, hộp quà, đua top Quy Lão

### Vật phẩm
| id | Tên | Chỉ số |
|---|---|---|
| 1996 | Cải trang Bulma Đường Phố | SĐ 25%, SĐ +25.000, SĐ chí mạng 11%, chí mạng 7% |
| 1997 | Cải trang Lý Tiểu Nương Đường Phố | HP 25%, HP +30.000, giảm ST 10%, né 10% |
| 1998 | Cải trang Android 18 Đường Phố | (ảnh chưa ghi chỉ số) |
| 1973 | Cải trang Beerus (cập nhật) | SĐ 70%, SĐ lên Boss 20%, đi cùng SKH Beerus +10% chí mạng |
| 1999 | Bóng bước chân Hoa Hồng Xanh | SĐ 3–7%, SĐ +3.000–10.000, đi cùng Pet Xên hoàn thiện +6% ST chí mạng |
| 1940 | Bóng bước chân Hoa Hồng Đỏ | HP 3–7%, HP +5.000–15.000, đi cùng Pet Xên Max +5% giảm ST |
| 1941 | Ván Rồng 7 Sao | SĐ 12%, SĐ lên quái 7%, lên Boss 7%, SĐ chí mạng 7%, chí mạng 7%, hút máu 7%, vàng rơi 7% |
| 1942–1945 | Capsule vỡ, Mảnh capsule vỡ, Khóa chỉ số bông tai cấp 3, Trứng Xên | nguyên liệu |
| 1946–1951 | Thiệp chúc VIP, Hộp quà TT 2026 VIP, Hộp bánh TT 2026, Hộp bánh TT chay 2026, Quà Trăng Tròn, Quà Trăng Khuyết | hộp mở ngẫu nhiên |

Phần hình 3 cải trang Đường Phố là part 2158–2166, lấy từ `Nr_Part.sql` của gói team new 16th10. `vsData` và `vsItem` tăng lên 11 để client tải lại dữ liệu.

### SKH Thần hủy diệt Beerus
- Đồ Hủy Diệt rơi từ Super Broly (1%) mang dòng set 260 và 3 dòng mô tả 261–263. (Đợt 9 đổi sang đồ cấp 12.)
- Mặc 2 món: +10% SĐ, +10% ST chí mạng.
- Mặc 4 món: +15% SĐ, +20% ST chí mạng.
- Mặc 5 món: +30% SĐ, +30% ST chí mạng.
- Set không có aura. Aura lấy theo thứ tự: thẻ radar, rồi aura thưởng top.

### Bóng bước chân (ô riêng)
- Dùng vật phẩm để mang vào ô riêng, không chiếm ô cờ hay ô pet. Mang món khác thì món cũ trả về hành trang.
- Chat `thao buoc chan` để tháo ra.
- Ô này lưu ở bảng `player_extra`.
- Client cũ không có ô này nên chỉ có chỉ số, chưa hiện hình dưới chân.

### Hộp quà (bảng `item_box_reward`)
- Mỗi dòng gồm vật phẩm (-1 vàng, -2 ngọc, -3 hồng ngọc), số lượng, tỉ trọng, các mức HSD và % ra vĩnh viễn. Sửa bảng rồi khởi động lại server là có tác dụng.
- Hộp 20/10 (1720) cũng dùng bảng này.
- Tỉ lệ do mình đặt, ảnh không ghi.
- Vật phẩm chưa có trong database nên chưa đưa vào hộp: Chi Chi Áo Cưới, Pan VIP, Năng lượng tà ác, Bunma Rider mới, Janemba, Pet ngựa KPI, Ván bay Magikarp, Hộp nâng cấp đồ thiên sứ, Tờ mảnh VIP, Cánh hào khí, Chi Chi giỗ tổ, Thiên sư phụ, Cờ ngọc rồng 4 sao / Super, Bóng sinh nhật NRO, Picolo Kid.
- Hiện chưa có nguồn rơi Thiệp chúc VIP và các hộp Trung Thu. Admin phát bằng lệnh `item`, hoặc thêm vào shop / boss.

### Quy Lão
- **Đua top ngọc rồng:** tặng 1 bộ ngọc rồng 1–7 sao được 1 điểm, có nút tặng tất cả và nút xem top 10.
- **Chốt top:** admin chat `chottopql` để chốt top 100 và đưa điểm về 0.
  - Người đang online nhận quà ngay. Người offline nhận khi vào game, nếu hành trang đủ chỗ.
  - Top 1–3 nhận thêm aura 122/121/120 trong 30 ngày (`Event2026Service.TOP_AURA_DAYS`).
- **Quà Trung Thu:** đổi Quà Trăng Tròn bằng 99 điểm sự kiện, Quà Trăng Khuyết bằng 20 triệu vàng.

## Đợt 4: gói Icon11th7
- Bù 6 icon đang thiếu: Đai lưng 1752–1754 (14523–14525), item 673 (15313) và 2 khung chân của part 2017 (15199, 15200).
- Thêm Pet Charmander (id 1952, part 2167–2169) vào Hộp bánh Trung Thu 2026 và Hộp bánh chay (HSD 7/15/30 ngày, 5% vĩnh viễn). Ảnh chưa ghi chỉ số nên pet chưa có chỉ số.
- `vsData` và `vsItem` tăng lên 13.
- Icon 17662 (1 khung chân của Cải Trang Póc đường phố, part 2166) đã bổ sung từ gói `resteam`.
- Hợp thể Bông tai cấp 3 của Trái Đất đổi sang Goku Blue cầm kiếm: 3 khung đầu động, part 2170–2174, array_head_2_frames 53. Trước đây Trái Đất dùng chung thân và chân với Xayda.
- Thêm Cải trang Poc Thỏ Đen (id 1953, part 2175–2177) vào Hộp quà Trung Thu 2026 VIP (HSD 7/15/30 ngày, 20% vĩnh viễn vì có bảo hiểm). Ảnh chưa ghi chỉ số nên chưa có chỉ số.

## Đợt 6: xếp lại id vật phẩm theo DataNRO
Nguồn: `ItemTemplates.json` của DataNRO (TeaMobi), gồm 2103 vật phẩm, id 0–2102.

**Cách ghép:**
- Ghép từng món của server với danh sách chính thức theo tên và icon. Những món từng mượn icon thì ghép tay.
- Tên lấy theo DataNRO. Riêng 5 món DataNRO chỉ đặt tên tạm "Cải trang N" (2048–2052) thì giữ tên của server.
- Icon cũng lấy theo DataNRO nếu server đã có file icon đó.
- Cột `description` chỉ dài 75 ký tự nên mô tả dài hơn bị cắt.

**Kết quả** (chi tiết ở `sql/doi_id_vat_pham.txt`):
- Giữ nguyên id: 1759 món.
- Đổi sang id chính thức: 133 món. Phần lớn nằm ở dải 1758–1999, nơi server cũ tự đánh số riêng; vd. Bông tai Porata cấp 3 1819 → 1884, Cải trang Beerus 1973 → 2082, bóng bước chân → Bóng mờ hoa hồng 2096/2097.
- Thêm 223 món của DataNRO mà server chưa có. Các món này mới chỉ có tên, icon và loại, chưa có hình mặc hay chức năng.
  - Loại 18 (pet), 19 và 38 (bóng mờ) của client mới được đổi thành loại 27.
  - Cờ không giữ `part` vì id flag_bag của server khác bản chính thức.
- 9 món riêng của server không có trong DataNRO nhưng code hoặc DB vẫn dùng: dời ra sau, id 2103–2111. Gồm Hộp thần linh, 2 thẻ Oozaru phụ, Phiếu thức ăn, Super 2/3/4 sao, Vé KOL VIP và Capsule vỡ.
- 19 món không có trong DataNRO và không còn chỗ nào dùng: bỏ, trong đó có Thiệp chúc VIP và các "Cải trang Gốc" thiếu icon.
- Các món trùng gộp lại: Pet Minion 2026 vào Pet Minion 2059, Pet Xên Max cũ vào Pet Xên bọ hung MAX 2038.

**Những chỗ đã đổi theo id mới:**
- **Bảng DB:** `item_template_option`, `item_box_reward`, `item_shop`, `data_badges`, `radar`, `shop_ky_gui`, cùng đồ trong dữ liệu người chơi và ô bước chân.
- **Code Java:** 114 dòng dùng id cứng; các số không phải id vật phẩm (thời gian 1800, id part, toạ độ…) giữ nguyên.
- **Kiểm tra Rồng nhí:** trước là khoảng 1765–1771, nay là 1814–1819 và 1929.

File `sql/team2026.sql` được xuất lại từ DB đã đổi. `vsData` và `vsItem` tăng lên 14.

**Lưu ý khi cập nhật server đang chạy:** nếu database đang có người chơi thật thì đừng import đè. Sao lưu database, rồi chạy trên chính database đó (đúng thứ tự):

1. `python3 tools/remap.py tools/DataNRO_ItemTemplates.json <tên_db> out tools/remap_code_ids.txt`
2. `mysql <tên_db> < out/remap.sql`
3. `python3 tools/remap_players.py <tên_db> out/map.json`

Bước 3 đổi luôn đồ trong hành trang, rương và trên người.

## Đợt 7: bù icon từ gói Hunr2025 và Icon11th7
- Gói Hunr2025 chỉ có 12.550 icon x4 (`Small0`–`Small32249`). Phần lớn giống icon server đã có; những icon id lớn còn lại thuộc server khác, không có vật phẩm nào dùng nên không lấy.
- Đã bù 79 icon mà vật phẩm, part, avatar, cờ hoặc thẻ radar đang dùng nhưng còn thiếu: 60 icon từ Icon11th7, 19 icon từ Hunr2025. Đã tạo đủ x1–x4.
- Phần lớn là icon của các món mới thêm từ DataNRO, vd. Ván bay Magikarp, Bóng sinh nhật NRO, Pet Pikachu/Squirtle/MewTwo, Kochiro, Musashi, Thú cưỡi rồng.
- Còn 574 icon thiếu (17410–17735 và 20097–32052) mà cả hai gói đều không có. Phần lớn thuộc các part riêng của source cũ.

## Đợt 8: Thẻ khỉ con và bảng chỉ số (theo video)
**Thẻ khỉ con** (radar id 2040, thẻ no.20):
- Sưu tầm bằng Mảnh hồn khỉ con (id 2040). Cần 10 mảnh mỗi cấp, tối đa Lv.3. Hình thẻ là Goku GT Kid.
- Chỉ số:
  - Mở khóa: Sát thương cuối +1%.
  - Sử dụng Lv.1: Sát thương cuối +1%, HP +10%, KI +10%.
  - Sử dụng Lv.2: Sát thương cuối +2%, Sức đánh +10%.
  - Sử dụng Lv.3: Sát thương cuối +2%, Chí mạng +10%, Giảm 5% sát thương.
- Shop Đổi thưởng của Quy Lão bán Mảnh hồn khỉ con giá 8250 điểm sự kiện, không giao dịch được.

**Đổi cách tính thẻ radar cho giống bản chính thức:**
- Dòng "Mở khóa" (activeCard 0) nay có tác dụng với mọi thẻ đã sưu tầm, kể cả khi không dùng. Trước đây chỉ có tác dụng với thẻ đang dùng mà còn ở cấp đầu.
- Dòng "Sử dụng Lv.x" có tác dụng khi đang dùng thẻ ở đúng cấp x.
- Chỉ số của thẻ không có xử lý riêng (vd. Sát thương cuối) nay được cộng như chỉ số đồ.
- Cấp tối đa của thẻ lấy theo cấp cao nhất ghi trong thẻ, tối thiểu là 2.

**Bảng chỉ số chi tiết:** client là Unity đã biên dịch nên không thêm được bảng nổi như video. Thay vào đó:
- Chat `chiso` để xem chỉ số của mình, `chiso de` để xem chỉ số đệ tử.
- Bảng gồm: HP, MP, Sức đánh, Chí mạng, STCM, Giáp, Giảm sát thương, Sát thương chuẩn, Sát thương cuối, Sát thương Boss, Né đòn, Hút máu, Hút KI, TNSM, Vàng rơi từ quái, và các set đang kích hoạt.

## Đợt 9: Hộp đen bí ẩn và SKH Beerus theo bản chính thức
**Hộp đen bí ẩn** (id 2095):
- NPC Chi Chi bán giá 20 ngọc, có nút mua 1 hộp hoặc 10 hộp.
- Mở ra nhận ngẫu nhiên một trong các món:
  - Bóng WC 2026: có bảo hiểm, 20% vĩnh viễn
  - Cải trang Hit
  - Mảnh thẻ VIP (Tờ mảnh VIP)
  - Năng lượng tà ác
  - Pet rắn cute
  - Phượng hoàng băng
  - Pet Pikachu
  - Cải trang Goku cận vô cực
- Đồ mặc được có HSD 7/15/30 ngày hoặc vĩnh viễn. Tỉ lệ do mình đặt vì bài đăng không ghi.

**Đua top mua hộp:**
- Mỗi hộp mua được tính 1 điểm. Xem top ở Chi Chi; admin chat `chottophdba` để chốt top.
- Quà:
  - Top 1 (theo bài đăng): Danh hiệu Đón Xuân 180 ngày, Đá bảo vệ x100, Capsule 1 món kích hoạt x3, Capsule vỡ x3, Bông tai Porata cấp 3, Giáp tập luyện cấp 5.
  - Top 2–3: Đá bảo vệ x70/x50, Capsule 1 món kích hoạt x2/x1, Capsule vỡ x2/x1.
  - Top 4–10: Đá bảo vệ x20, Capsule vỡ x1.
  - Quà top 2 trở đi do mình đặt vì ảnh bài đăng bị cắt.
- Danh hiệu Đón Xuân (1978) đã có dòng trong `data_badges` (idEffect 303) để kích hoạt được, nhưng chưa có chỉ số.

**SKH Thần hủy diệt Beerus:**
- Dòng mô tả đổi theo bản chính thức: "[2] Tăng vừa phải…", "[4] Tăng đáng kể…", "[5] Tăng mạnh sức đánh và sát thương chí mạng". Đồ mang set này không giao dịch được.
- Super Broly rơi set này trên đồ cấp 12 (jean Calic / vàng Zealot / lưỡng long, Rada cấp 12) thay cho đồ Hủy Diệt.
- "Set kích hoạt Beerus 1 món tự chọn" (2102): dùng để chọn Áo/Quần/Găng/Giày/Rada đúng hành tinh.

**Chưa có chức năng:**
- Pet rắn cute và Pet Pikachu chưa có hình đi theo, vì chưa có part.
- Năng lượng tà ác chưa có hiệu ứng khi dùng.

## Đợt 10: tool tải và nhập res, sửa part 1999
**Sửa lỗi part 1999:** part đầu 1999 chỉ có 2 khung, trong khi client luôn đọc đầu đủ 3 khung. Vì vậy client đọc lệch mọi part từ 2000 trở đi, gồm cả các cải trang mới thêm. Đã thêm khung trống cho đủ 3 và tăng `vsData` lên 15 để client tải lại part.

### `tools/res_download.py`: tải res từ một server NRO
Tool đăng nhập server như một client thật, rồi tải về:
- icon (`--icons 0-20000`)
- toàn bộ part, ghi ra `Nr_Part.sql` (`--parts`)
- mount, aura và ảnh theo tên (`--mounts 0-120 --auras 0-130 --names ...`)
- effect (`--effects 0-1200`, cần đăng nhập)
- file trong `data/res` (`--res`)

Ví dụ:
```
python tools/res_download.py --host <ip> --port 14445 --user <tk> --password <mk> --icons 0-20000 --parts --mounts 0-120 --auras 0-130 --effects 0-1200 --out res_out
```
- Chỉ dùng với server bạn có quyền tải dữ liệu, bằng tài khoản của bạn.
- Server chính thức của TeaMobi có thể đòi chuỗi phiên bản hoặc thông tin client khác; đổi bằng `--platform` và `--version`.
- Tải nhanh quá có thể bị server chặn; chỉnh nhịp tải bằng `--batch`, `--wait`, `--delay`.

### `tools/res_import.py`: nhập gói res vào server
Tool đọc một thư mục gói res (gói team hoặc thư mục do `res_download.py` tải về):
- Icon, mount/aura và effect: chép vào `data/`. Ảnh chỉ có cỡ x4 được tự thu nhỏ ra x1–x3.
- Part trong `Nr_Part.sql`:
  - Mặc định chỉ thêm part dùng icon có trong gói và chưa có y hệt trong database.
  - Part mới được đánh id nối tiếp id lớn nhất hiện có; bảng đổi id thư viện → id mới ghi ở đầu file SQL.
- Mount/aura: tự thêm dòng `img_by_name` với số khung (lấy từ `img_by_name.json` hoặc tự đoán).

Ví dụ:
```
python tools/res_import.py "D:/res team new 16th10" --db team2026 --apply
```
- Thêm `--apply` để chạy SQL bằng lệnh `mysql`; không có thì chỉ ghi file `res_import.sql`.
- `--parts 2064-2072` để chỉ nhập các part chỉ định; `--overwrite` để ghi đè file đã có.
- Nhập xong nhớ tăng `vsData` để client tải lại part.

## Đợt 11: giao diện web cho tool res, sửa 2 lỗi làm client đọc sai dữ liệu
### `tools/res_web.py`: giao diện web
Chạy `python tools/res_web.py` rồi mở `http://127.0.0.1:8765` (thêm `--bind 0.0.0.0` để máy khác trong mạng LAN mở được). Trang có 3 tab:
- **Tải res:** điền host/port/tài khoản, chọn icon, part, mount, aura, effect, file res. Có ô "Server TeaMobi chính thức".
- **Nhập res:** nhập thư mục gói, hoặc kéo thả file .zip để tải lên; chọn database rồi bấm Nhập.
- **Xem:** duyệt icon, mount/aura, effect của một thư mục, có lọc theo tên/id.

Mỗi lần chạy hiện nhật ký trực tiếp và có nút Dừng. Tool chỉ cần Python 3 và Pillow.

### Lỗi 1: danh sách vật phẩm vượt 65.535 byte
- Gói `-28` chỉ có 2 byte độ dài. Từ khi có 2112 vật phẩm, gói thứ hai (id 750–2111) bị cắt, client đọc lệch mọi gói sau đó.
- Đã chia thành nhiều gói "thêm vật phẩm", mỗi gói dưới 60 KB.
- Server giờ in cảnh báo nếu còn gói nào vượt 65.535 byte.

### Lỗi 2: quá 255 dòng chỉ số
- Server gửi số lượng dòng chỉ số bằng 1 byte, nên client LÂU CỒ chỉ đọc được tối đa 255 dòng. Có 266 dòng (id 0–265), client chỉ đọc được 10.
- 11 dòng mới đã dời về các id trống hoặc chưa nơi nào dùng:

| Dòng chỉ số | Id cũ → mới |
|---|---|
| Pet Cửu Vĩ Hồ | 255 → 172 |
| Cờ Vạn Hoa Đồng | 256 → 39 |
| Ảo Thuật | 257 → 90 |
| Cờ World Cup | 258 → 91 |
| Đi cùng SKH Beerus | 259 → 92 |
| Set Beerus | 260 → 115 |
| Mô tả [2] / [4] / [5] | 261 / 262 / 263 → 163 / 167 / 168 |
| Pet Xên hoàn thiện | 264 → 169 |
| Pet Xên Max | 265 → 42 |

- Các dòng 251–254 giữ nguyên. Id ghi ở các đợt trên là id cũ.
- **Database đang chạy thật:** chạy `python tools/migrate_option_ids.py --db <tên_db>`. Script đổi luôn chỉ số trong đồ người chơi, ký gửi, danh hiệu và thẻ radar.
- `vsItem` tăng lên 15.

## Đợt 12: `tools/NroResTool.exe`, tool tải res chạy thẳng trên Windows
- Một file exe duy nhất, không cần cài Python hay Java. Bấm đúp là tool tự mở giao diện trên trình duyệt; tắt bằng cách đóng cửa sổ đen.
- Tab **Tải res**: phần **Server** điền host/port/tài khoản một lần; phần **Tải từng mục** có nút tải riêng cho:
  - res (`data/res`)
  - part (ghi ra `Nr_Part.sql`)
  - icon (id)
  - effect (id, cần tài khoản để vào game)
  - mount (id)
  - aura (id)
  - ảnh theo tên
- Mỗi lần chỉ chạy một mục để không dồn yêu cầu làm server quá tải. Ô "Bỏ qua file đã có" (bật sẵn) chỉ tải những id còn thiếu, nên server bảo trì giữa chừng thì tải lại cùng khoảng id là chạy tiếp. Nhật ký các lần tải được ghi nối vào `nhat_ky.txt`.
- Server chính thức ngừng trả lời sau khoảng 100 yêu cầu mỗi phiên: tool tự mở phiên mới (đăng nhập lại) khi 2 đợt liền không nhận được gì, và khi tích "Server TeaMobi chính thức" thì cứ 90 yêu cầu lại mở phiên mới.
- Ô "Server TeaMobi chính thức" bật thêm định dạng gói của server gốc. Nếu bị server chặn vì tải nhanh, chỉnh mục "Nâng cao" (số yêu cầu mỗi đợt, thời gian chờ).
- Tab **Xem**: duyệt icon, mount/aura, effect vừa tải.
- Kết quả lưu vào thư mục `res_out` cạnh file exe, cùng cấu trúc với `data/` của server: `icon/x4`, `img_by_name/x4`, `effect/x4`, `effdata`, `res/x4`, `Nr_Part.sql`, `img_by_name.json`.
- Server chính thức giới hạn lưu lượng (ảnh aura, mount có thể gần 1 MB mỗi ảnh). Tool xử lý như sau:
  - Tải mount/aura từng ảnh một.
  - Mỗi phiên server chỉ trả vài ảnh rồi im, nên khi server ngừng trả lời thì tool mở phiên mới ngay và gửi lại đúng chỗ đó. Phiên mới vẫn im thì chờ 1, 2, 5 rồi 10 phút trước khi mở phiên tiếp.
  - "Mở phiên mới sau N yêu cầu" chỉ áp dụng cho icon. Effect, mount, aura không tự đổi phiên nữa, vì mỗi lần đổi phiên server bắt chờ 28 giây.
  - Nhật ký và giao diện ghi số phiên bản tool để biết đang chạy bản nào.
  - Một ảnh không có trả lời: tool gửi lại một ảnh chắc chắn có (ảnh nhỏ nhất đã tải) để kiểm tra. Server trả ảnh kiểm tra thì ảnh kia không có trên server (ví dụ aura_8): bỏ qua ngay và ghi vào `khong_co_tren_server_<mục>.txt`. Không trả cả ảnh kiểm tra mới là bị giới hạn: đăng nhập lại, chờ dần lâu hơn.
  - Một ảnh không có trả lời thì tạm bỏ qua và thử cái kế tiếp (có thể server không có ảnh đó). Cái kế tiếp cũng im mới coi là bị giới hạn. Cuối cùng thử lại các ảnh đã bỏ qua với phiên mới; còn thiếu thì ghi vào `chua_tai_duoc_<mục>.txt`. Nhật ký ghi dung lượng ảnh nhận được mỗi phiên.
  - Hiểu lệnh 122 của server ("chờ N giây mới cho đăng nhập" khi đăng nhập lại quá nhanh): chờ đủ rồi tự đăng nhập lại. Nhật ký cảnh báo nếu đăng nhập xong mà chưa vào được game.
  - Chỉ bỏ qua khi chờ hết các lần trên mà vẫn không có trả lời.
- Chỉ dùng với server bạn có quyền tải dữ liệu.
- Mã nguồn ở `tools/nro-res-exe` (Go). Build lại bằng: `cd tools/nro-res-exe && GOOS=windows GOARCH=amd64 go build -ldflags "-s -w" -o ../NroResTool.exe .`


## Đợt 13: Sự kiện theo mùa (theo các bài thông báo sự kiện chính thức)
Sự kiện tự bật và tắt theo lịch mỗi năm: Tết, Giỗ tổ, Trung Thu tính theo âm lịch (thuật toán Hồ Ngọc Đức), các sự kiện khác theo dương lịch. Tất cả tham gia ở **NPC Santa** (Đảo Kamê, Đảo Guru, Vách núi đen), nút đầu tiên "Sự kiện".

| id | Sự kiện | Thời gian | Nội dung chính |
|---|---|---|---|
| 1 | Tết Nguyên Đán | mùng 1 Tết đến +17 ngày | Nấu bánh chưng, bánh tét (nhận thêm Capsule Tết 2026); top Lì xì 2026, Pháo hoa, Hộp Nón Tết; boss Lân con |
| 2 | Valentine | 10/2 - 17/2 | Hoa hồng giấy, Sôcôla đổi hộp quà |
| 3 | Phái đẹp 8/3 | 6/3 - 31/3 | Giấy màu, Hộp đựng quà, Hộp quà Nhẹ Nhàng / Chỉn Chu, tặng quà, trồng hoa hồng; top tặng hộp Chỉn Chu (danh hiệu Em xinh em đẹp) |
| 10 | Cá tháng 4 | 1/4 - 20/4 | Hộp Cá Tháng Tư (ngọc), Hộp Tháng Tư (điểm sự kiện), 2 top |
| 4 | Giỗ tổ Hùng Vương | 8/3 âm - 14/4 âm | Dâng sính lễ (Ngà voi, Cựa gà, Hồng mao), nấu và dâng Bánh chưng Lang Liêu, Bánh dầy, Hộp Hào Khí; 3 top; boss Sơn Tinh, Thủy Tinh |
| 11 | Quốc tế Thiếu nhi | 1/6 - 15/6 | Phiếu bé ngoan đổi Hộp quà thiếu nhi |
| 5 | Sự kiện Hè | 16/6 - 18/8 | Săn cá (Cá nóc, Cá bảy màu, Cá diêu hồng, Xô cá), tìm vỏ ốc, nước mía, vé World Cup; 2 top. Thức ăn cho Thần (Tayaki...) chỉ rơi trong Hè |
| 6 | Trung Thu | 21/8 - 18/10 (theo rằm tháng 8) | Làm bánh Gà Quay / hảo hạng (30% thêm Thập Cẩm) / Hạt Sen, đổi Pet Thỏ xám, Thỏ trắng, Mèo đen; Đuôi khỉ, Cà rốt; top Hộp bánh 2026 và Chay; boss Khỉ đột, Nguyệt thần |
| 7 | Halloween | 29/10 - 19/11 | Kẹo bàn tay chế Hộp Kẹo Ma Quỷ, đổi Kẹo mù, Ngọc bí ngô gọi Rồng Xương, ước nguyện 50 ngọc; 3 top; boss Bí ma, Ma trơi, Dơi |
| 8 | Nhà giáo 20/11 | 15/11 - 22/11 | Bông hoa, Thiệp chúc, Sách giáo khoa |
| 9 | Giáng sinh | 18/12 - 1/1 | Chuông, Kẹo giáng sinh, Tất; boss Ông già Noel |

- **Dữ liệu** nằm trong các bảng, sửa xong gõ `sukien reload` là áp dụng, không cần khởi động lại:
  - `season_event`: lịch (dương/âm, số ngày trước/sau ngày chính), boss gọi ra.
  - `season_event_drop`: vật phẩm rơi từ quái hoặc boss, tỉ lệ /10000, giới hạn mỗi ngày, lọc theo mẫu quái / boss / bản đồ.
  - `season_event_exchange`: công thức (nhóm nút, nguyên liệu, vàng/ngọc/hồng ngọc/điểm sự kiện); quà có HSD hoặc vĩnh viễn, quà thêm theo tỉ lệ, "mở ngay" (tặng quà NPC), điểm sự kiện, điểm top.
  - `season_event_top` + `season_event_top_reward`: đua top và quà theo hạng.
  - `item_box_reward`: quà trong hộp.
- **Đua top**:
  - Tự chốt khi hết sự kiện, quà vào hành trang khi người chơi vào game.
  - Admin chốt sớm bằng `sukien chottop <id>`, xem danh sách id bằng `sukien top`.
- **Lệnh admin**:
  - `sukien`: xem trạng thái các sự kiện.
  - `sukien bat|tat|tudong <id>`: bật tay, tắt tay, hoặc trả về theo lịch.
  - `sukien ngay yyyy-mm-dd`: giả lập ngày để thử; `sukien ngay` trả về ngày thật.
  - `sukien reload`: nạp lại dữ liệu.
- **Sửa lỗi kèm theo**:
  - Các luồng boss sự kiện (Tết, Hùng Vương, Trung Thu, Halloween, Noel) trước đây không chạy nên boss đứng im; giờ đã chạy.
  - Hộp quà giáng sinh (648) và Hộp quà giỗ tổ (1823, 1824) dùng id vật phẩm cũ trước khi xếp lại id; giờ lấy quà từ `item_box_reward`.
  - Menu Santa xếp lại theo danh sách chức năng, không còn lệch nút khi có Phiếu giảm giá.
- **Phần đơn giản hóa so với bản chính thức**:
  - Nguyên liệu lấy từ võ đài, nhiệm vụ Bò Mộng, phó bản được chuyển thành rơi khi đánh quái, có giới hạn mỗi ngày.
  - Không làm các phần sau: Ra Đa Ngọc Rồng VIP (không có vật phẩm), KOL, Hái lộc, Ngũ Hành Sơn, Thành Cổ, rước đèn, thời gian chờ trồng hoa.


## Đợt 14: Ngựa ăn cỏ (Tết), Đại chiến Zombie (Halloween), hình pet ngựa
- **Ngựa ăn cỏ** (Tết):
  - Ba ngựa con (Ngựa Đỏ, Ngựa Be, Ngựa Trắng) xuất hiện ngẫu nhiên ở các bản đồ ba hành tinh, có thông báo toàn server.
  - Ngựa không đánh ai và không bị đánh chết.
  - Đứng gần ngựa (trong khoảng 150) và dùng **Bó rơm** để cho ngựa ăn, nhận 1 Capsule Tết 2026.
  - Ngựa Đỏ có 1% cho **Pet Ngựa Đỏ** vĩnh viễn.
  - Mỗi con ăn 30 bó rơm (hoặc sau 10-15 phút) thì chạy sang bản đồ khác.
  - Bó rơm: đánh quái (99/ngày) hoặc mua 1 ngọc ở Santa.
- **Đại chiến Zombie** (Halloween):
  - Từ 21h00 đến 22h00 mỗi ngày (giờ Việt Nam), 30 Zombie lang thang ở khu 2 trở lên, không vào làng tân thủ.
  - Zombie cắn ai thì người đó hóa bộ xương 5 phút.
  - Mỗi đòn đánh chỉ trừ tối đa 1% máu Zombie nên phải hợp lực.
  - Người hạ Zombie nhận 1 phần quà ngẫu nhiên (Cá Koi zombie, Cải trang bộ xương có hạn hoặc vĩnh viễn, Ngọc bí ngô, hồng ngọc...), kèm Kẹo bàn tay rơi ra đất.
  - **Rađa dò Zombie** (1 ngọc ở Santa) hiện bản đồ và khu của các Zombie đang lang thang.
  - Admin gọi Zombie ngay để thử: `sukien zombie [phút]`.
- **Hình pet**: thêm part cho Pet Ngựa Đỏ, Ngựa Be, Ngựa Trắng, Ngựa Thần Tài, Kirby, Rồng xương. Trước đây các pet này mặc vào không hiện hình. `vsData` lên 16 để client tải lại part. Quà top Hộp bánh Trung Thu Chay đổi từ Pet ngựa chiến (chưa có hình) sang Pet Ngựa Be.
- **Sửa lỗi**: hiệu ứng hóa ma Halloween (Bí ma, Ma trơi, Dơi, Zombie) trước đây không bao giờ hết; giờ hết đúng thời gian.
- **SQL**: tất cả nằm trong một file `sql/team2026.sql`.


## Đợt 15: Halloween theo video hướng dẫn chính thức
- **Rồng Xương**:
  - Đủ 7 viên Bí ngô 1–7 sao thì dùng một viên để gọi rồng (chỉ trong sự kiện Halloween, không gọi ở làng hay nhà).
  - Rồng chờ 5 phút. Ước xong hoặc hết giờ thì rồng đi; phải chờ 1 phút mới gọi lại được.
  - 9 điều ước, chia hai trang như trong game:
    1. Đổi 3 kỹ năng đầu của đệ tử (cấp 1, có thể trùng).
    2. X3 tiềm năng sức mạnh đệ tử 30 phút.
    3. +15% HP khi hợp thể bông tai Porata 30 phút.
    4. +15% KI khi hợp thể bông tai Porata 30 phút.
    5. +15% sức đánh khi hợp thể bông tai Porata 30 phút.
    6. X3 tiềm năng sức mạnh bản thân 30 phút.
    7. Giảm 100 triệu sức mạnh (cần trên 40 tỷ).
    8. Pet Cerberus (chó địa ngục) hạn 15–90 ngày.
    9. 2% Quả trứng Mabư, hụt thì ra Rương sao pha lê VIP.
  - Thời gian các điều ước 2–6 lưu vào `player_extra.hlw_buffs`, hiện lại khi vào game.
  - Loại rồng gửi cho client mặc định là 1. Nếu client hiện sai hình, admin đổi bằng `sukien rongtype <số>`.
- **Bí ngô 1–7 sao** (tối đa 50/ngày):
  - Hạ Dơi, Ma trơi: phải mang **Giỏ đựng ngọc bí**, mất 1 giỏ mỗi lần nhặt.
  - Hạ Xên, Black Goku, Cumber: 30% ra 1 viên ngẫu nhiên, không cần giỏ.
- **Bà Hạt Mít / Santa**: Ước bằng 50 ngọc, Ước miễn phí (Vé ước miễn phí, có trong Kẹo mù).
- **Cửa hàng** theo giá trong video:
  - Giấy trang trí: 3 ngọc.
  - Giỏ đựng ngọc bí: 10 ngọc.
  - Máy dò ngọc rồng sự kiện: 30 ngọc.
  - Hòm Halloween: 99 ngọc.
  - Túi mù: 99 ngọc.
  - Capsule Halloween: 349 ngọc (Ván bay cung trăng, CT Android 21 Evil, Cánh thiên thần – Ác quỷ, Gohan Beast, Pet Ma tốc độ).
- **Túi mù Halloween** ra quà như video: Cờ hồn Xên bọ hung, Đá may mắn cấp 1, Cờ Ma đèn nhảy múa, Pet Cerberus, CT Cađíc SSJ4, Cánh thiên thần sa ngã, Cuốn sách cũ.
- **Zombie**: 10 triệu HP như trong game.
- **Hình pet**: thêm part cho Pet Cerberus.
- `season_event_drop` thêm cột `item_to` (rơi ngẫu nhiên trong khoảng id) và `need_item` (vật phẩm phải mang theo, mất 1 cái mỗi lần rơi).


## Đợt 16: Mục sự kiện ở đúng NPC như bản chính thức
- NPC nào có mục sự kiện đang diễn ra thì menu chính của NPC đó có thêm một nút ở cuối (tên sự kiện, ví dụ "Halloween"). Các nút cũ giữ nguyên vị trí. Bấm vào ra "<Sự kiện> vui vẻ / Ta có thể giúp gì cho con?" với các mục của NPC đó.
- Santa vẫn có đủ mọi mục như trước.
- Gán theo các bài thông báo và video:

| Sự kiện | NPC | Mục |
|---|---|---|
| Halloween | Bà Hạt Mít | Làm Hộp Kẹo Ma Quỷ (x1 / x10 / hết), Đổi Hộp Kẹo lấy Kẹo mù, Ước bằng 50 ngọc, Ước miễn phí |
| Halloween | Chi Chi | Shop sự kiện (Giỏ đựng kẹo, Giấy trang trí, Giỏ đựng ngọc bí, Máy dò, Capsule Halloween, Túi mù, Thiệp, Hòm, Rađa dò Zombie) |
| Tết | Nồi Bánh / Chi Chi | Nấu bánh / Cửa hàng |
| Valentine | Lý Tiểu Nương | Đổi quà |
| 8/3 | Lý Tiểu Nương, Bà Hạt Mít, Bunma / Chi Chi | Tặng quà / Cửa hàng |
| Cá tháng 4 | Chi Chi, Quy Lão | Hộp Cá Tháng Tư, Hộp Hề / Hộp Tháng Tư |
| Giỗ tổ | Hùng Vương / Nồi Bánh / Chi Chi, Quy Lão | Dâng sính lễ, Dâng bánh / Nấu bánh / Cửa hàng, Hộp Hào Khí |
| Hè | Quy Lão / Chi Chi | Xô cá, Vỏ ốc / Cửa hàng |
| Trung Thu | NPC Trung Thu / Chi Chi | Làm bánh, Đổi bánh, Đổi quà / Hộp bánh |
| Thiếu nhi, 20/11 | Chi Chi | Đổi quà |

- Gán NPC bằng cột `npc` (danh sách id mẫu NPC) trong `season_event_exchange`. Sửa rồi gõ `sukien reload` là áp dụng.

## Đợt 17: NPC sự kiện tự xuất hiện ở nhiều bản đồ
- Bảng mới `season_event_npc` (event_id, npc_id, map_id, x, y). Khi sự kiện bật, NPC trong bảng được đặt thêm vào bản đồ; khi sự kiện tắt thì tự gỡ. `x = 0` thì tự tìm chỗ trống gần giữa map (cách NPC khác ≥ 70px), `y = 0` thì lấy mặt đất.
- Dữ liệu mặc định:
  - Santa ở 3 làng (0, 7, 14).
  - Các NPC có mục sự kiện của mùa đó (Chi Chi, Bà Hạt Mít, Lý Tiểu Nương, Nồi Bánh, Hùng Vương, Trung Thu) ở 3 làng và Đảo Kamê / Đảo Guru / Vách núi đen.
  - Bản đồ đã có sẵn NPC đó thì bỏ qua. Quy Lão, Bunma giữ nguyên chỗ cũ.
- NPC đặt thêm (trừ Santa) chỉ mở các mục sự kiện của nó, nên không dính các chức năng gắn với bản đồ gốc. Santa mở được ở mọi map.
- `Map.npcs` đổi sang CopyOnWriteArrayList để thêm/gỡ NPC lúc server đang chạy. NPC mặc định (không có menu riêng) mở menu qua `createOtherMenu`, nên cũng có nút sự kiện.
- Người đang đứng trong map sẽ thấy NPC mới sau khi chuyển map hoặc đăng nhập lại.

## Đợt 18: Bổ sung icon/res tải từ server chính thức (NroResTool)
- Thêm 436 icon có trên server chính thức mà server chưa có, và 150 file res mới. Bản gốc x4, tự thu nhỏ ra x1/x2/x3.
- `DataGame.vsRes` lên 2 để client tải lại res.
- Không ghi đè 232 icon trùng số nhưng khác hình (ví dụ 11120, 11576–11655). Bộ part 1656–2081 của server này khác bản chính thức, nên thay ảnh sẽ làm lệch hình các đồ đang dùng. Cũng không nhập Nr_Part.sql chính thức, vì 434 part khác số với dữ liệu hiện tại.

## Đợt 19: Xoá dữ liệu không có trên bản chính thức
- 81 part (trong khoảng 1779–1942) dùng icon không tồn tại cả trên server lẫn bản chính thức (đa số số 20097 trở lên) được làm rỗng: mọi khung về `[0,0,0]`. Không xoá dòng, vì part được đánh số theo thứ tự dòng; xoá sẽ làm lệch mọi part phía sau. Các part này không vật phẩm, boss hay NPC nào dùng.
- Xoá 11 dòng `head_avatar` của các part đầu đó.
- 3 vật phẩm 2093 (Cải Trang Goku Ninja), 2094 (Pet ma dơi), 2099 (Cải Trang công chúa quỷ) không có icon và không có cách nhận: đổi tên thành "Vật phẩm đã xoá", icon 0. Giữ dòng để id các vật phẩm sau không lệch.
- Sau khi dọn, không còn part, vật phẩm hay avatar nào trỏ tới icon bị thiếu. `vsData` lên 17 để client tải lại part.

## Đợt 20: Giỗ tổ Hùng Vương theo video hướng dẫn 2026
- **Hùng Vương**: xuất hiện ở 3 làng khi có sự kiện, menu giống bản chính thức: Đến cổ thành, (Trồng dưa), Đổi dưa hấu, Dâng sính lễ, Dâng sính lễ xịn, Dâng bánh dầy, Dâng bánh chưng Lang Liêu. Các mục dâng tính điểm sự kiện và đua top.
- **Trồng dưa**:
  - Trồng vào phút 25–29 và 55–59 mỗi giờ (mỗi khung một lần), dưa chín đúng phút 00 / 30.
  - Thu hoạch ở nhà xong thì trồng được lượt mới.
  - Đổi dưa + Tem chứng nhận Mai An Tiêm nhận **hồng ngọc** 5 / 40 / 120 / 185 / 250 (trước là ngọc xanh).
- **Tìm sính lễ**:
  - Voi Chín Ngà (20 triệu máu, rơi Ngà voi) và Gà Chín Cựa (12 triệu máu, rơi Cựa gà) có ở mọi khu Rừng nấm khi bật sự kiện, chết thì 5 phút sau hồi sinh.
  - Hồng mao rơi từ boss.
  - Bảng mới `season_event_mob` (quái to theo sự kiện).
- **Sơn Tinh – Thủy Tinh**: hạ Thủy Tinh rơi Cải trang Sơn Tinh 7 ngày, hạ Sơn Tinh rơi Cải trang Thủy Tinh 7 ngày; 10% thêm Yêu quái núi lãng lãng 45 ngày.
- **Thành cổ**:
  - Mua Lệnh bài thành cổ (50 ngọc) ở Chi Chi, nhờ Hùng Vương đưa đến Thành cổ 1.
  - Hùng Vương ở mỗi map: Đi tiếp → Thành cổ 2 → Đấu trường thành cổ.
  - Lên sàn đấu với Gohan chiến binh (máu bằng máu người chơi, chỉ người lên sàn đánh được); thắng nhận Hộp quà thường Giỗ tổ.
- **Shop Chi Chi**:

  | Món | Giá |
  |---|---|
  | Cải trang Sơn Tinh, Cải trang Thủy Tinh (30 ngày) | 99 ngọc |
  | Tem chứng nhận | 2 ngọc |
  | Chả lụa (35 ngày) | 10 ngọc |
  | Bản đồ truyền thuyết (2 ngày) | 2 ngọc |
  | Pháo bông (30 ngày) | 10 triệu vàng |
  | Lệnh bài thành cổ (30 ngày) | 50 ngọc |

- **Hộp hào khí** (Quy Lão): thêm Cải trang Goku / Chi Chi giỗ tổ, CT Hắc Mị Nương, Mảnh hồn bông tai, Rương sao pha lê VIP, Đá Linh Hồn / Hiện Thực / Sức Mạnh / Thời Gian.
- **Top Hộp quà Cao Cấp, Dâng Bánh Dầy**: thêm Rađa ngọc rồng VIP (100 / 50 / 30 / 20 / 10 / 5).
- **Chỉ số đúng bản chính thức**:

  | Món | Chỉ số |
  |---|---|
  | Cải trang Sơn Tinh | SĐ 22%, giảm 15% sát thương, HP 27%, KI 22%, +20% TN SM, 12% né |
  | Cải trang Thủy Tinh | SĐ 27% (các chỉ số còn lại đặt giống Sơn Tinh) |
  | Yêu quái núi lãng lãng | SĐ 19%, HP 25%, KI 21%, +72% TN SM |
  | Cải trang Goku giỗ tổ | KI 35%, KI +17.000, 21% né |
  | Cải trang Chi Chi giỗ tổ | biến 15% tấn công thành HP, +30% vàng, giảm 50% SĐ / HP / KI và +150% SM TN vàng |
  | Cánh hào khí | KI 40%, KI +40.000, +10% vàng |

- **Sửa lỗi**: option "Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng" trong code dùng nhầm id 156 (trong DB là 155).

## Đợt 21: Bản đồ truyền thuyết
- Map mới **186 Rừng nguyên sinh**: bản sao map 17, 30 khu, không có cổng.
  - Thêm bằng SQL vào `map_template`, chép `data/map/tile_map_data/186` và `data/map/item_bg_map_data/186` từ map 17.
  - `vsMap` lên 3 để client tải lại danh sách map.
- Dùng **Bản đồ truyền thuyết** (1565, mua 2 ngọc ở Chi Chi):
  - Được đưa vào một khu trống riêng của Rừng nguyên sinh, có 1 trong 3 quái to (ngẫu nhiên): Voi Chín Ngà (20 triệu máu), Gà Chín Cựa (12 triệu), Ngựa Chín Hồng Mao (15 triệu).
  - Thời gian 10 phút. Hạ xong quái thì 30 giây sau, hoặc hết giờ, tự đưa về nhà.
- **Rơi đồ trong map này**: Ngà voi / Cựa gà / Hồng mao 3–5 cái (100%). Ngựa Chín Hồng Mao ở mọi nơi đều rơi Hồng mao.
- Quái 84 đổi tên "Ngựa Chín Lmao" thành "Ngựa Chín Hồng Mao".

## Đợt 22: Vòng quay Thượng Đế mùa Giỗ tổ
- Khi sự kiện Giỗ tổ Hùng Vương đang diễn ra, "Vòng quay đặc biệt" ở Thượng Đế (và quay bằng ngọc / vé) có 5% mỗi ô ra 1 trong 9 món:
  - Cải trang Mị Nương, Búa Stormbreaker, Kiếm ánh sáng, Pet Minion, Cờ mèo Hoàng Thượng
  - Cây nắp ấm, Cải trang Drabura hóa băng, Hào quang rực rỡ, CT Hắc Mị Nương
- **Quay càng nhiều tỉ lệ vĩnh viễn càng cao (cộng dồn đến hết sự kiện)**: 1% + 1% mỗi 20 lần quay, tối đa 10%; còn lại có hạn 3–15 ngày. Sau mỗi lượt quay có thông báo số lần đã quay và tỉ lệ hiện tại.
  - Số lần quay lưu trong `season_event_point` (top_id âm = bộ đếm theo mùa, ví dụ -401), khởi động lại server vẫn giữ.
  - Sự kiện kết thúc thật (hết lịch, hoặc admin `sukien tudong` khi đã quá ngày) thì tự xoá cùng lúc chốt top.
- Chỉ số:
  - Cải trang Mị Nương theo ảnh bản chính thức: SĐ 24%, Đẹp +20% SĐ cho mình và người xung quanh, +20% tốc độ chạy, HP 24%.
  - 7 món còn lại chưa có chỉ số được đặt mặc định:
    - Drabura: 20–25%
    - Các món đeo: 8–12%
    - Pet Minion: 6–10%
- **Sửa lỗi**: nút "Vòng quay đặc biệt" trước đây đi vào nhánh quay thường, nên vật phẩm đặc biệt (cả danh sách Trung Thu / World Cup) không bao giờ ra.

## Đợt 23: Hình đi theo cho 54 pet (lấy từ dữ liệu chính thức)
- Đối chiếu ảnh icon pet của server với 133 pet trong `Nr_Part.sql` tải từ server chính thức (NroResTool).
- Mỗi pet có 3 part mới (id 2193–2348): đầu trống, thân và chân chép từ part chính thức. Gắn vào `head/body/leg` của vật phẩm. Pet trùng hình dùng chung part.
- **Icon**: 36 icon trùng số nhưng khác hình được chép sang số mới (sau 32237) để không đè icon đang dùng, đủ x1–x4.
- **Đã có hình**:
  - Pokemon: Pikachu, Squirtle, Bulbasaur, MewTwo, Meowth
  - Thú: Rắn cute, Đại bàng, Hổ, Hươu, Mèo thần tài, Cậu vàng
  - Godzilla, Kong, Po, Shimo, Shiba (2 bản), Ông già Noel, Albart (2 bản), Minion, Minion Otto, Baby Shark (3 bản)
  - Capybara (3 bản), Zịt vàng, Mini Desutoron Gas, Hải Ly (2 bản), Giru, Rồng Xanh, Tuần Lộc Cute, Cá mập Koi
  - Secret, Rabbit, Dino, Panda, Mắt Long Lanh, Mắt Rưng, Thỏ Vui Vẻ, Cá Dory, Cá Nemo, Gấu Dâu
  - Ngựa KPI, Bư Noel, Tuần lộc ngố, Ngựa chiến, Ma vàng phù thủy, Bọ cánh cứng, Ngài đêm, Heo bướm
- **Chưa tìm thấy hình chính thức**:
  - Khỉ bong bóng, các Pet mèo đuôi vàng, Pet Voi / Gà / Ngựa chín
  - Mông Quỷ, Mèo Phù Thủy, Chim cánh cụt, Rồng Pikachu thanh long, Rồng con thần tài
  - Thỏ Ú, Ma cầu mưa, Khủng Long ngok
- `vsData` lên 18 để client tải lại part.
- Script: `pets_import.py` (bảng ghép vật phẩm → part chính thức nằm trong script).

## Đợt 24: Hình đeo lưng còn thiếu
- **Hình đeo lưng mới** (khung động lấy từ icon chính thức, thêm vào `flag_bag`):

  | Món | flag_bag | Hình | Icon khung |
  |---|---|---|---|
  | Bóng WC 2026 | 159 | quả bóng nhỏ xoay | 32274–32277 (chép sang số mới vì số chính thức 16931–16934 trùng icon khác) |
  | Cờ World Cup 2026 | 160 | cúp vàng nhỏ | 17089–17092 |
  | Đeo lưng Mãi Dell thành công | 161 | ngựa "mã đáo thành công" | 16573–16576 |

- **Icon vật phẩm** của Bóng WC 2026 (16935) và Pet đại bàng (16930) trước là ảnh trống 1×1, nay dùng ảnh chính thức.
- **Chưa làm**:
  - Bóng mờ Trung Thu chưa tìm thấy khung đeo lưng.
  - Ván bay WC / Trung Thu là thú cưỡi, cần ảnh `mount_...` (mục Mount của NroResTool), vẫn đang mượn hình cũ.

## Đợt 25: Chỉ số theo ảnh vật phẩm bản chính thức
| id | Món | Chỉ số |
|---|---|---|
| 2086 | Cải Trang Póc đường phố | HP 27%, giảm 20% sát thương, 20% né, giảm 20% tác dụng khống chế khi dùng khiên |
| 1503 / 1504 / 1512 | CT Lý Tiểu Nương hầu gái xanh / hồng / Bikini | SĐ 22%, HP 21%, KI 21%, chí mạng 10%, né chí mạng 10%, +5% SĐ (tối đa 12%) khi ở gần Lý Tiểu Nương hầu gái / bikini khác loại |
| 1922 | Chổi bay phù thủy | SĐ 13%, HP 10%, KI 10%, +5% tấn công lên Boss, +10% sát thương chí mạng, bay không tốn KI |
| 2006 | Giáp tập luyện cấp 5 | HP 15%, KI 15%, giảm 5% sát thương, Giáp +50.000 |
| 1731 | CT Black Goku Rose | SĐ 33%, KI 29%, +18% sát thương chí mạng, chí mạng 15%, chống lạnh, đi cùng Lưỡi hái hồng +5% sát thương chí mạng |
| 1832 | Cải trang Gohan Beast | SĐ 29%, KI 29%, sát thương chuẩn 7%, chí mạng 10%, giảm 5% thời gian hồi Khiên |
| 2085 | Cải Trang Bunma bụi | SĐ 25%, tấn công +25.000, +11% sát thương chí mạng, chí mạng 7%, sát thương chuẩn 5% |

**Option mới / mới có tác dụng:**
- **255** "Đi cùng Lưỡi hái hồng tăng #% sức đánh chí mạng": kiểm tra trên server test, Black Goku Rose + Lưỡi hái hồng cho chí mạng 16%, sát thương chí mạng 23%.
- **256** "+#% sức đánh, tối đa 12% khi ở gần Lý Tiểu Nương: Hầu Gái xanh, hồng, bikini": tính lúc ra đòn, mỗi loại CT khác loại đứng trong 200px cộng thêm.
- **191** Né chí mạng: có tỉ lệ biến đòn chí mạng của người đánh thành đòn thường.
- **183** Giảm % thời gian hồi Khiên năng lượng.
- **227** Giảm % thời gian bị choáng / thôi miên / socola / mù khi đang bật khiên.

`vsData` lên 19 để client tải lại tên option.

**Chưa làm:** "Triệu hồi quái 120% sức đánh, CD 360s" của Chổi bay phù thủy cần cơ chế triệu hồi mới, chưa có.

## Đợt 26: Kiểm tra toàn bộ option và nội tại (test thật trên server)
Cách test:
- **Từng option:** mặc cải trang chỉ có đúng option đó, đọc biến chỉ số của server (lệnh admin `chisoraw`) và so với lúc không có option. Đã chạy 92 option đang có trên đồ.
- **Option chiến đấu:** 2 nhân vật đánh nhau thật (lệnh admin `pkall`), đọc sát thương từng đòn trong gói tin.
- **Set đứng gần:** 2 nhân vật mặc 2 cải trang khác loại đứng cạnh nhau.

**Lỗi đã sửa:**
| Lỗi | Trước | Sau |
|---|---|---|
| Nội tại tải trùng 8 lần | 7/87 lần mở nội tại ra "Chưa kích hoạt" | Mỗi nội tại 1 lần |
| Nội tại 23 (+% vàng từ quái) | Không có tác dụng | Cộng vàng rơi từ quái |
| Nội tại 3 (Thái Dương Hạ San −% KI) | Không giảm KI | Giảm KI tiêu hao |
| Nội tại 9 Masenko | Cộng sát thương 2 lần, còn giảm nhầm hồi chiêu | Chỉ cộng sát thương 1 lần |
| Nội tại 24 / 25 | Dùng nội tại cũ: đòn đầu tiên hoặc vừa đổi nội tại thì sai | Lấy nội tại hiện tại |
| Set Picolo 5 món (Makankosappo ×1,5) | Viết `*= 3 / 2` = nhân 1, không tăng | Tăng 50% |
| Bùa trí tuệ x4 | Bị cộng 2 lần (thành x8) | x4 |
| Option 117 / 226 Sức đánh đẹp | Bị cộng 2 lần (+10% thành +21%) | +10% |
| Option 155 "Giảm 50% SĐ, HP, KI…" | Chỉ giảm SĐ | Giảm cả HP, KI |
| Option 100 / 155 +% vàng | Không có tác dụng | Cộng vàng rơi |
| Option 114 / 148 +% tốc độ | Không có tác dụng | Tăng tốc chạy |
| Option 191 Né chí mạng | Khi né vẫn hiện chữ chí mạng | Hiện đòn thường |

**Kết quả test chiến đấu** (B tộc Namếc đánh A, mỗi kịch bản 8 đòn):
| Option trên A | Sát thương / đòn | Kết quả |
|---|---|---|
| không có | ~96.000 | gốc |
| 199 giảm 50% ST từ Namếc | ~47.000 | đúng |
| 198 giảm 50% ST từ Trái Đất | ~96.000 | đúng (không giảm đòn Namếc) |
| 157 giảm 50% ST khi KI < 20% | ~48.000 khi KI thấp, ~96.000 khi KI đầy | đúng |
| 4 hồi 10% KI khi bị đánh | KI +88 triệu sau 8 đòn | đúng |
| 15 phản 100.000 ST cận chiến | B mất đúng 800.000 HP | đúng |
| B chí mạng 100%, A không có 191 | ~188.000 | gốc chí mạng |
| B chí mạng 100%, A có 191 100% | ~96.000 | đúng |

**Kết quả set đứng gần:** đúng hết, gồm:
- 145/146 Dr Slum: +20% SĐ, +66% tốc độ.
- 150 Póc–Píc–King Kong: +10% SĐ/HP/KI cho cả 2 người.
- 177 Gohan Bư gần Mabư: +2%.
- 179 Demons Frost: +2%.
- 193 Cầu thủ, 196 Thỏ.
- 256 Hầu gái: +5%; cùng loại thì không cộng.

**Option chỉ để hiện chữ** (hạn dùng, không giao dịch, sách kỹ năng…), không cần code: 1, 9, 30, 93, 210, 231…

## Đợt 27: Tối ưu cho VPS yếu, effect chính thức, tool tải repo
- **Rò rỉ luồng (lỗi nặng):** mỗi lần đăng nhập, hiện hiệu ứng (LogicEffect), ghi log, hẹn giờ (setTimeout), Mabư ăn người, luyện tập, trả thù, phó bản… server tạo 1 luồng không bao giờ đóng.
  - Test cũ: 15 lần đăng nhập để lại 13 luồng.
  - Nay dùng chung `Util.POOL` (luồng rảnh 60 giây tự đóng) và `Util.TIMER`. Test lại: không còn luồng thừa.
- Khu Ngọc Rồng Sao Đen không có người: cập nhật 1 lần/giây thay vì 7 lần/giây.
- `run_vps_yeu.bat` / `run_vps_yeu.sh`: dùng SerialGC, giới hạn RAM. Lúc không có người chơi tốn khoảng 160 MB RAM, so với khoảng 420 MB khi chạy mặc định.
- Hướng dẫn chọn JDK / NetBeans và chỉnh MySQL: xem `HUONG_DAN_VPS_YEU.md`.
- **Effect chính thức:** thêm effect 500–519; cập nhật 19 effect khác bản chính thức (ảnh x4 gốc, x1–x3 thu nhỏ từ x4).
  - Danh hiệu 300–303 không có trên server chính thức nên vẫn thiếu ảnh.
- **`tools/NroRepoDownloader.exe`:** tải toàn bộ file server từ GitHub, mặc định bỏ `tools/` và `client/` (LÂU CỒ MOD).
  - Lần đầu tải 1 file zip (khoảng 690 MB) rồi giải nén: test được 79.325 file trong 55 giây.
  - Lần sau so mã hash từng file, chỉ tải file mới / đã sửa.
  - Không ghi đè `Config.properties` và `maintenanceConfig.txt` nếu trên máy đã có.
  - Mã nguồn: `tools/repo-downloader`.

## Đợt 28: NroResTool v8 dò danh hiệu
- **Vì sao tool cũ không tìm được danh hiệu:**
  - Danh hiệu dùng số effect của server chính thức. Số này khác bản server lậu (218–303), nên đoán theo dải 0–1200 không trúng.
  - Server gửi danh hiệu bằng lệnh 24 loại 2 (id người chơi, giây, id effect), cứ 10 giây gửi lại. Tool cũ không đọc lệnh này.
- **Mục mới "Dò danh hiệu":**
  - Tool đăng nhập rồi đi qua các khu (vd `0-15`) của map nhân vật đang đứng, mỗi khu chờ 12 giây.
  - Ghi lại số effect người khác đang đeo: danh hiệu (lệnh 24) và hiệu ứng set / cải trang (lệnh -128). Sau đó tự tải đúng các effect đó.
  - Danh sách tìm được lưu ở `danh_hieu_do_duoc.txt`.
  - Test trên server thử: nhân vật khác đeo danh hiệu 222 ở khu 3, tool tìm thấy và tải đúng ảnh và effdata.

## Đợt 29: NroResTool v9 thử các kiểu hỏi danh hiệu
- Bản v8 dò được danh hiệu server chính thức đang dùng (224, 228), nhưng server không trả ảnh khi hỏi effect kiểu thường.
- **Tải không được thì tool tự thử thêm các kiểu hỏi:**
  - effect + 1 byte loại (1, 2, 3, 0);
  - id dạng int;
  - ảnh theo tên (`danhhieu_`, `danh_hieu_`, `title_`, `Title_`, `dh_`, `ImgEffect_` + id).
- Tool ghi mọi gói server trả về trong lúc thử vào cuối `danh_hieu_do_duoc.txt` (bỏ gói di chuyển / chiến đấu) để phân tích.
- **Gói effect định dạng lạ:** tool lấy ảnh PNG nằm cuối gói. Không đọc được thì lưu nguyên gói vào `effect_loi/goi_<id>.bin`.

## Đợt 30: NroResTool v10 giả client 2.5.2
- **Đã kiểm tra client chính thức Dragonboy252** (đóng gói Enigma Virtual Box, đã bung ra):
  - Trong client không có sẵn ảnh danh hiệu, chỉ có effect cũ e_0–28.
  - Client không tải ảnh qua web.
  - Danh sách lệnh -111 lúc đăng nhập chỉ là các file res (ô gạch bản đồ), repo đã có đủ.
- **Server đọc phiên bản client từ chuỗi platform** lúc đăng nhập (`pc|2.3.3` → 233). Tool trước báo là 2.3.3, nên server chính thức có thể không gửi effect / danh hiệu mới.
  - Nay mặc định `pc|2.5.2` / `2.5.2` cho khớp client chính thức (sửa được ở mục Nâng cao).
- **Dự phòng:** client chính thức lưu dữ liệu đã tải ở `%USERPROFILE%\AppData\LocalLow\Team\Dragonboy252`. Nén thư mục này gửi lên để lấy ảnh danh hiệu client đã tải.

## Đợt 31: NroResTool v11 thử zoom x2 cho danh hiệu
- **Dữ liệu AppData của client chính thức:**
  - Client không lưu effect / danh hiệu xuống ổ đĩa, chỉ giữ trong RAM.
  - File `lastZoomlevel` = 2: client chính thức chạy zoom x2, còn tool hỏi x4.
- Hỏi x4 không được thì tool tự kết nối lại với zoom x2, x1, x3 rồi hỏi lại. Ảnh lưu ở `effect/x<zoom>`.
- Test trên server thử: danh hiệu chỉ có ảnh x2 → tool không tải được ở x4, tự chuyển sang x2 và tải được.

## Đợt 32: NroResTool v12 sửa lỗi không vào game
- **Lỗi của v10–v11:** khi tool báo phiên bản `pc|2.5.2`, server chính thức không cho vào game (bản 2.5.2 thật đăng nhập bằng gói khác). Vì vậy dò 50 khu đều không thấy gì.
- **Sửa:**
  - Trả mặc định về `pc|2.3.3`.
  - Nếu với phiên bản đã chọn mà không vào được game, tool tự kết nối lại bằng 2.3.3.
  - Phần thử zoom x2 / x1 / x3 cho danh hiệu (v11) vẫn giữ.

## Đợt 33: Kiểm tra icon, NPC, map
**Icon item** (đối chiếu 2.112 item với file ảnh 4 mức zoom):
- 125 item thiếu icon x1, khoảng 15 item có icon x1/x3 là ảnh trống 1x1. Đã tạo lại từ bản lớn nhất. Làm cho mọi icon trên ổ: thêm 1.566 file. Part cải trang / pet không còn thiếu file nào.
- Icon thật cho Trực thăng thỏ đế, Pet hươu, Pet hổ (trước là ảnh trống).
- Còn 13 item trống icon ở mọi zoom (abcd, TT, Đai lưng, CT Sida/Heles/Rumsshi/Mosco/Champa/Belmod/Fide chai/Test). Bản chính thức cũng trống; không có trong shop, hộp quà hay rơi đồ nên người chơi không gặp.

**NPC:** test tự động 176 lượt NPC trên 91 map: mở menu, bấm từng lựa chọn cấp 1, theo dõi lỗi server.
- **Boss luyện tập tự động:** `leaveMap` gây NullPointer lặp vô hạn (khoảng 1.200 lần trong một lần test). Server chậm hẳn, nhiều NPC bấm không phản hồi. Đã sửa.
- **Quả trứng:** bấm khi chưa có trứng Mabư thì lỗi NullPointer. Nay báo "Bạn chưa có trứng Ma Bư!".
- **Đại Thiên Sứ** (NPC 64, Võ Đài Siêu Cấp / Lãnh địa Fize): lớp rỗng, bấm không có gì, mà map không có cổng ra. Thêm menu "Về nhà".
- **Whis:** ở map 164, nút "Từ chối" mở nhầm menu học tuyệt kỹ. Map khác chưa có menu nay có "Về nhà".
- **Bà Hạt Mít, nút "Top 100" ở Võ đài:** trước không làm gì. Nay hiện top 100 lượt thách đấu võ đài trong ngày.
- **NPC chưa có chức năng** (chỉ "Từ chối"): Rương Sưu Tầm (Nhà Bunma), Berry (Khu hang động); Ngộ Không, Đường Tăng ở map không vào được.

**Map:** kiểm tra cổng, điểm đến, ô gạch; test thoát game ở từng map (170 map) rồi đăng nhập lại.
- Phòng thí nghiệm Myuu (166) và Rừng nguyên sinh (186): đăng nhập lại vẫn ở đó, mà map không có lối ra → kẹt. Nay đưa về nhà.
- 7 map thiếu dữ liệu ô gạch (78, 95, 101, 121, 125, 130, 134): vào là kẹt. Nay không cho dịch chuyển vào (báo "Bản đồ này chưa mở"); đăng nhập ở đó thì đưa về nhà.
- Các map còn lại (phó bản, doanh trại, Ngọc Rồng Sao Đen, Bụng Mabư, kho báu…) đăng nhập lại đều được đưa ra đúng chỗ. Mọi cổng dẫn tới map có thật và có đất để đứng.

## Đợt 34: Rương sưu tập (NPC Rương Sưu Tầm, Nhà Bunma)
Theo ảnh bản chính thức:
- **Menu:** "Vàng bạc châu báu gì cứ yên tâm giao hết cho tôi" — **Mở rương** / **Nâng cấp rương** / **Từ chối**.
- **Mở rương:** mở giao diện rương đồ của client, nhưng là một rương riêng, mặc định 20 ô.
  - Chỉ cất được: cải trang, đeo lưng, thú cưỡi (ván bay, cân đẩu…), pet (đồ loại 27 có hình đi theo), có hạn sử dụng hay không đều được.
  - Đồ khác bị từ chối: "Rương sưu tập chỉ cất được cải trang, đeo lưng, pet và thú cưỡi".
  - Cất từ hành trang hoặc cởi thẳng từ trên người; lấy về hành trang.
- **Nâng cấp rương:** hỏi "Bạn có chắc muốn mở thêm ô 21 với giá 1,5 Tỷ vàng?", mỗi lần +1 ô.
  - Ô sau đắt thêm 10% giá gốc (ô 22: 1,65 tỷ…), tối đa 100 ô. Giá ô 22 trở đi tự đặt; sửa ở `CollectionService.BASE_PRICE`.
- **Lưu dữ liệu:** cột mới `player_extra.collection`, không đụng rương đồ thường. Mở lại rương đồ ở nhà hoặc chuyển map là quay về rương đồ thường.
- **Test trên server:** mở 20 ô → cất cải trang, pet được, đồ ăn bị từ chối → nâng cấp lên 21 ô → đăng nhập lại vẫn còn đồ → lấy về hành trang được. Rương đồ thường vẫn đúng 30 ô.

## Đợt 35: Danh hiệu Perfect (effect 302) làm lại từ video
- **Nguồn:** video quay danh hiệu "PERRFECT" (server ngocrong.net). Gồm chữ PERRFECT trên bệ tối, Xên hoàn thiện, 3 đầu Xên đỏ / xanh lá / xanh dương, kén tím lăn và nhịp chớp trắng.
- **Cách làm:**
  - Dựng ảnh nền sạch từ những lúc danh hiệu ẩn, rồi tách danh hiệu ra bằng cách so với nền.
  - 1 vòng chuyển động khoảng 0,74 giây.
  - Chia 3 vùng (trên / chữ + bệ / Xên phải), mỗi vùng chỉ lưu các trạng thái khác nhau.
  - Canh lưới 1 px game để các mảnh ghép khít.
- **Giới hạn:** tấm effect x1 tối đa 255x255 (toạ độ mảnh là 1 byte), nên dùng 11 khung, mỗi khung giữ 2 nhịp (vòng lặp vẫn dài như video). Tỉ lệ ước tính 2,5 px màn hình = 1 px game; ảnh x3/x4 phóng từ video nên hơi mềm.
- **File:** `data/effdata/DataEffect_302`, `data/effect/x1..x4/ImgEffect_302.png` (26 mảnh, ảnh 256 màu). Đã test server gửi effect 302 cho client.

## Đợt 36: Danh hiệu tạm, đập sao 10, nâng cấp +13
**Danh hiệu tạm** (đến khi có effect thật):
- Vẽ bảng tên đúng tên cho 300 Phá Cổ Trung Thu (cam), 301 Phá Cổ Trung Thu VIP (tím), 303 Đón Xuân (đỏ), cùng kiểu bảng chữ danh hiệu sẵn có.
- Có đủ x1–x4; muốn thay chỉ cần chép đè file `ImgEffect_<số>` và `DataEffect_<số>`.
- Perfect (302) dùng bản làm từ video.

**Pha lê hóa tối đa 10 sao** (trước là 9):
- Sao thứ 10: tỉ lệ 0,05% (hiện 1%), 500 triệu vàng, 280 ngọc (giá ngọc có sẵn trong bảng cũ).
- **Cường hóa lỗ (Hematite + Dùi đục):** viết lại theo bậc 8 → 9 → 10, không vượt quá số sao đang có.
  - Tỉ lệ lỗ 8: 100%, lỗ 9: 25%, lỗ 10: 15%.
  - Thông tin hiện đúng lỗ sắp cường hóa và tỉ lệ thật (trước ghi chung "50%").
- **Ép sao:** cho ép vào lỗ 10 (đá ở lỗ 8–10 thành dòng riêng như lỗ 8, 9), 10 ngọc.

**Nâng cấp vật phẩm tối đa +13** (trước +8): bảng cho +8 → +13.
| Cấp | Đá | Vàng | Tỉ lệ |
|---|---|---|---|
| +8 → +9 | 90 | 300 Tr | 0,3% |
| +9 → +10 | 110 | 400 Tr | 0,25% |
| +10 → +11 | 130 | 500 Tr | 0,2% |
| +11 → +12 | 160 | 700 Tr | 0,15% |
| +12 → +13 | 200 | 900 Tr | 0,1% |

- Bảng cũ có sẵn tỉ lệ vô lý cho +8 trở lên (5%, 1%), đã đặt lại cho giảm dần.
- Thất bại ở cấp chẵn (+2, +4, … +12) rớt 1 cấp như +2/+4/+6 cũ, trừ khi có đá bảo vệ.
- Mỗi cấp vẫn +10% chỉ số.
- Hào quang trọn bộ vẫn tính tới +8 (client chỉ có hiệu ứng tới +8).

**Test qua NPC Bà Hạt Mít:**
- Áo +12 hiện "Sau khi nâng cấp (+13)", thất bại rớt +11.
- Pha lê hóa từ 9 sao hiện đúng giá và tỉ lệ.
- Cường hóa lỗ 10 thành công sau 2 lần.
- Ép sao lỗ 10 → 10/10 sao (+2% né đòn).
- Không có lỗi server.

## Đợt 37: Sao pha lê 10 theo bài cập nhật chính thức (Đá cấp 9, Ngọc rồng xanh)
Code mới: `services/SaoPhaLe10Service.java`.

**Chi phí**
- Pha lê hóa 9 → 10 sao: 500 Tr vàng + 50 ngọc bất kỳ. Trừ ngọc xanh trước, thiếu thì trừ hồng ngọc. Trước đây là 280 ngọc xanh.
- Cường hóa lỗ 10: 1 Hematite + 1 Dùi đục + 100 ngọc bất kỳ, không tốn vàng. Lỗ 8 và 9 vẫn tốn 500 Tr vàng.

**Luật khảm theo lỗ** (Ép sao, Bà Hạt Mít)

| Lỗ | Chỉ nhận |
|---|---|
| 1 – 8 | Đá pha lê thường. Không nhận Đá cấp 9 hay Ngọc rồng xanh |
| 9 | Đá cấp 9 (2000 – 2004) |
| 10 | Ngọc rồng xanh 1 – 7 sao (2064 – 2070) |

Chỉ số Đá cấp 9 (cố định):

| Đá | Chỉ số |
|---|---|
| Linh Hồn | Chí mạng +2% |
| Hiện Thực | Giảm 5% sát thương |
| Sức Mạnh | Sức đánh +5% |
| Không Gian | HP +10% |
| Thời Gian | KI +10% |

Chỉ số Ngọc rồng xanh (ngẫu nhiên mỗi lần khảm):

| Viên | Chỉ số |
|---|---|
| 1 sao | Sát thương cuối 1 – 3% |
| 2 sao | Sức đánh 3 – 10% |
| 3 sao | HP 5 – 20% |
| 4 sao | KI 5 – 20% |
| 5 sao | Chí mạng 1 – 5% |
| 6 sao | Giảm sát thương 3 – 10% |
| 7 sao | Biến tấn công thành HP và KI 5 – 10% (2 dòng cùng giá trị) |

**Hộp**
- Hộp đá cấp 9 (2034, đổi tên từ "Hộp đá nâng cấp +9"): mở ra chọn 1 trong 5 đá cấp 9.
- Hộp ngọc rồng xanh (2071): chọn 1 trong 7 viên.

**Nguồn rơi từ boss**
- Boss từ 50 Tr HP: 5% rơi Hộp đá cấp 9.
- Boss từ 500 Tr HP: 5% rơi 1 Ngọc rồng xanh ngẫu nhiên.

**Nhiệm vụ Sao pha lê 10** (Bà Hạt Mít đảo Kame, nút mới)
- Đếm số món đủ 10 sao ở người, hành trang và rương.
- Phần thưởng theo mốc:

| Số món | Phần thưởng |
|---|---|
| 1 | 1 Hộp ngọc rồng xanh |
| 2 | 2 Hộp ngọc rồng xanh |
| 3 | 1 Capsule vỡ |
| 5 | 2 Capsule vỡ |
| 7 | Capsule kích hoạt tự chọn + Bóng mờ hoa hồng (bước chân) |

- Mỗi mốc nhận 1 lần, lưu ở `player_extra.spl10_reward`. Cột này đã thêm vào cả 2 DB.

**Đã thử trên server**
- Khảm sai đá bị chặn đúng thông báo.
- Lỗ 9 + Đá Sức Mạnh → Sức đánh +5%.
- Lỗ 10 + NRX 7 sao → 2 dòng Biến 5% thành HP và KI.
- Còn 0 ngọc xanh, 1000 hồng ngọc: sau pha lê hóa và cường hóa lỗ 10 còn 850 hồng ngọc.
- Mở 2 hộp chọn đúng viên.
- Nhận mốc 1 món, lưu lại sau khi thoát.

## Đợt 38: Nâng cấp vật phẩm chỉ tới +9
- `MAX_LEVEL_ITEM` từ 13 về 9 theo yêu cầu.
- Đồ +8 vẫn nâng được lên +9. Đồ +9 báo "đã đạt cấp tối đa".
- Kiểm tra DB: không có người chơi nào giữ đồ trên +9.
- Bảng giá và tỉ lệ cho +10 trở lên vẫn để trong code nhưng không còn dùng tới.

## Đợt 39: Đá cấp 9 dùng nâng cấp +8 lên +9 (thay cho khảm lỗ 9)
- Nâng đồ từ +8 lên +9 phải dùng đá cấp 9 đúng loại đồ, mỗi lần 10 viên, 300 Tr vàng. Tỉ lệ và rớt cấp như cũ.

| Đồ | Đá |
|---|---|
| Áo | Đá Hiện Thực (2001) |
| Quần | Đá Không Gian (2003) |
| Găng | Đá Sức Mạnh (2002) |
| Giày | Đá Thời Gian (2004) |
| Rada | Đá Linh Hồn (2000) |

- Cấp khác vẫn dùng đá thường (Titan, Ruby, Thạch anh tím, Saphia, Lục bảo). Đá cấp 9 không dùng được ở cấp khác.
- Bỏ sai đá ở +8, Bà Hạt Mít báo đúng tên đá cần.
- Item 2034 lấy lại tên "Hộp đá nâng cấp +9", vẫn chọn 1 trong 5 đá.
- Lỗ sao pha lê 9 trở về khảm đá pha lê thường. Đá cấp 9 không còn khảm được.
- Lỗ 10 vẫn chỉ khảm Ngọc rồng xanh.
- Đã thử:
  - +8 với Titan hoặc Sức Mạnh bị chặn.
  - +8 với Hiện Thực hiện "Cần 10 Đá Hiện Thực". Bấm thất bại thì trừ đúng 10 viên và rớt về +7.
  - +7 với Hiện Thực bị chặn.
  - Lỗ 9 khảm đá thường được.

## Đợt 40: Capsule Vỡ, phân rã kích hoạt theo video; kiểm tra hành tinh thực vật, Kilis, đổi đệ
**Tính năng theo video** ("Nhận quà top 10, chế tạo Capsule Vỡ, làm phôi SKH")
- **Mảnh Cápsule Vỡ (1909):** đủ 999 mảnh thì bấm Sử dụng. Hỏi "Ngươi có muốn đổi 999 Mảnh Cápsule Vỡ lấy 1 Cápsule Vỡ không?", Đồng ý thì nhận Cápsule Vỡ (1634). Chưa đủ thì báo số đang có.
- **Phiếu đổi Cápsule (1690):** đủ 99 phiếu thì đổi 1 Cápsule kích hoạt 1 món tự chọn (1655), hỏi như trên.
- **Phân rã trang bị kích hoạt (Bà Hạt Mít):** chọn một hay nhiều món cùng lúc như video, mỗi món ra 1 Khoáng tái chế, 2 tỷ vàng/món. Trước chỉ được 1 món. Món không phải đồ kích hoạt thì báo tên món đó.
- **Tái tạo Capsule kích hoạt:** nhận cả "Capsule vỡ" bản sự kiện (2111) ngoài Cápsule Vỡ (1634). Trước 2111 không dùng được gì.

**Hành tinh thực vật (156 – 166)**
- Quái **Cadic M** (quái duy nhất ở Sa mạc hoang vu 165, map úp Kilis): ảnh zoom x3 là hình con thỏ của quái khác. Ai chơi zoom x3 sẽ thấy quái lỗi. Đã dựng lại x3 từ bản x2. Quét 108 quái, không còn con nào bị như vậy.
- Thử 12 cổng của Thánh địa (156 – 159) và Khu hang động → Làng Plant (160 – 163): đều đến đúng map, đúng chỗ.
- Nhẫn thời không đi và về đúng.

**Kilis / bình hút năng lượng / đổi đệ**
- **Bùa hỗ trợ của Osin (5 ngọc, 10 phút):**
  - Trước đây luôn tắt sau đúng 60 phút, không theo thời gian đã mua. Nay mua 10 phút được 10 phút, cộng dồn tối đa 60 phút.
  - Trước đây thoát game là mất bùa. Nay lưu đúng thời gian còn lại.
- **Lưu thời gian item (data_item_time):** server lưu 32 ô nhưng đọc lệch từ ô 12. Sau khi đăng nhập lại, thời gian bị tráo:
  - Bùa Santa vào thức ăn.
  - Thức ăn vào tự động luyện tập.
  - Bùa Kilis vào nước mía.
  - Nhiều bùa khác cũng bị lệch.
  
  Nay đọc đúng thứ tự lưu.
- **Map tích Kilis:** trước là mọi map có id ≥ 165 (cả Thành cổ, Rừng nguyên sinh…). Nay chỉ Sa mạc hoang vu (165).
- **Đã thử:**
  - Mua bùa nhận icon 10 phút. Thoát game còn đúng thời gian.
  - Đánh Cadic tích Kilis vào bình.
  - Bình 3000 Kilis + đệ Mabư 40 tỷ sức mạnh: đổi được đệ (ra Uub), bình bị trừ. Bình 2999 Kilis bị từ chối.

## Đợt 41: Broly Super (SSJ Broly) tách khỏi Super Broly; Baby rơi Set Champa và nhiều sao pha lê
**Hai boss khác nhau**

| | Super Broly | Broly Super (mới, theo video "Boss mới SSJ Broly") |
|---|---|---|
| Xuất hiện | Hóa từ Broly ngay khu Broly chết | Các map tuyết của Cooler: Cánh đồng tuyết, Rừng tuyết, Núi tuyết, Dòng sông băng, Rừng băng, Hang băng (105 – 110) |
| HP | Như bản gốc (1,5 – 16 triệu) | 2 tỷ |
| Ngoại hình | Super Broly cũ (part 294 – 296) | Broly tóc xanh lá (part 2099 – 2101) |
| Phần thưởng | Như bản gốc: chưa có đệ thì nhận Đệ tử | Theo bảng phần thưởng trong video, xem dưới |
| Hồi sinh | Theo Broly | 15 phút |

Bảng rơi của Super Broly ở đợt trước đã chuyển hết sang Broly Super.

Phần thưởng Broly Super:
- Hộp đá nâng cấp +9
- Cuồng bạo (item tăng chí mạng mới)
- Đồ thần linh (cả găng)
- Ngọc rồng 1 – 4 sao
- Item cấp 2 (Cuồng nộ, Bổ khí, Bổ huyết, Giáp Xên, Ẩn danh cấp 2)
- Đồ 1 – 3 sao
- Đồ cấp 8 – 11
- Vàng ngẫu nhiên
- Mảnh khỉ Oozaru
- Đồ cấp 11 – 12 từ 5 – 8 sao
- 1% Set Beerus

Sát thương mỗi đòn tối đa 1% HP, giáp boss 65%.

**Baby**
- 10% rơi 1 món **Set Thần hủy diệt Champa**: hành tinh, loại đồ (áo / quần / găng / giày / rada) và cấp 1 – 8 đều ngẫu nhiên.
- Mỗi lần hạ rơi 3 – 6 sao pha lê, 30% thêm sao pha lê cấp 2.

**Set Thần hủy diệt Champa** (option mới 257 – 260, đã thêm vào cả 2 DB):

| Số món | Hiệu lực |
|---|---|
| 2 | +10% sát thương lên boss |
| 4 | +20% sát thương lên boss |
| 5 | +35% sát thương lên boss, +20% sức đánh chí mạng |

Bảng "chiso" có dòng "Set Thần hủy diệt Champa: N món".

**Lệnh admin mới** (dùng để thử boss):
- `goiboss <BossID>`: gọi boss.
- `den boss <tên>`: dịch chuyển tới boss.
- `giet boss`: hạ mọi boss trong khu, tính như mình giết, có nhận thưởng.

**Đã thử trên server**
- Broly Super ở Hang băng / Rừng tuyết / Dòng sông băng, HP 2.000.000.000. Hạ 3 lần ra đồ theo bảng.
- Broly → Super Broly cùng khu, HP khoảng 9,8 triệu, hạ thì nhận Đệ tử.
- 25 lần hạ Baby: 2 món Champa, 200 sao pha lê.
- Mặc 0 / 2 / 4 / 5 món Champa: sát thương lên boss 0 / 10 / 20 / 35%, chí mạng +20% khi đủ 5 món.

## Đợt 42: Thông báo top 1 đăng nhập, nhặt set kích hoạt riêng, mở hộp ra cải trang
Code mới: `services/AnnounceService.java`.

**Top 1 đăng nhập** (chat thế giới, tên người đó hiện ở đầu dòng)
- Áp dụng cho các bảng top ở Chi Chi: Hộp quà thiếu nhi, Nước mía, Kem trái cây, Hộp đen bí ẩn.
- Ví dụ: "Top 1 sự kiện Nước mía, Hộp đen bí ẩn vừa đăng nhập!"
- Top đang 0 điểm thì không báo. Mỗi lần đăng nhập chỉ báo 1 lần.

**Đánh quái nhặt được set kích hoạt riêng** (thông báo server, dòng chạy chữ)
- Chỉ áp dụng cho 3 set riêng: Thần Vũ Trụ Kaio, Nail chiến binh Namếc, Cađic M. Đây là 30% đồ kích hoạt rơi từ quái ở map up SKH và map riêng tư.
- Ví dụ: "admin vừa đánh quái may mắn nhận được 1 trang bị Set kích hoạt Set Thần Vũ Trụ Kaio".
- Báo lúc nhặt lên, không báo lúc rơi.

**Mở hộp được cải trang, pet, đeo lưng, thú cưỡi** (thông báo server)
- Áp dụng cho mọi hộp quà dữ liệu (`item_box_reward`, 38 loại hộp) và đổi quà sự kiện theo mùa.
- Ví dụ: "Chúc mừng admin đã may mắn mở Hộp quà 20/10 nhận được CT Frieren hạn dùng 15 ngày", hoặc "... hạn dùng vĩnh viễn".

**Sửa thêm:** danh sách thông báo server (`ServerNotify`) không an toàn khi nhiều người cùng thêm. Đã đổi sang danh sách đồng bộ.

**Lệnh admin `roiskh`:** thả 1 món set kích hoạt riêng như quái rơi, để thử thông báo nhặt.

**Đã thử trên server**
- Đăng nhập khi đứng top 1 Nước mía và Hộp đen thì có chat thế giới.
- Nhặt món set Thần Vũ Trụ Kaio thì có thông báo server.
- Mở 40 Hộp quà 20/10 ra 13 lần cải trang / thú cưỡi, lần nào cũng có thông báo kèm hạn dùng.

## Đợt 43: Thông báo top 1 – 10 và set kích hoạt cũ
- **Đăng nhập:** đứng top 1 – 10 bảng nào ở Chi Chi cũng có chat thế giới. Trước đây chỉ top 1. Ví dụ: "Top 2 sự kiện Nước mía, Top 1 sự kiện Hộp đen bí ẩn vừa đăng nhập!"
- **Nhặt set kích hoạt từ quái:**
  - Set cũ (Sôngôku, Kakarot, Kirin, Picolo, Ốc tiêu, Pikkoro Daimao, Ca Đíc, Nappa, Gohan…): báo chung "admin vừa đánh quái may mắn nhận được 1 trang bị Set kích hoạt", không kèm tên set.
  - 3 set riêng (Thần Vũ Trụ Kaio, Nail chiến binh Namếc, Cađic M): vẫn báo kèm tên set.
- **Lệnh admin:** `roiskh cu` thả 1 món set cũ để thử (`roiskh` thả set riêng như trước).
- **Đã thử:** top 2 Nước mía + top 1 Hộp đen báo đúng hạng. Nhặt set cũ báo câu chung, nhặt set Kaio báo kèm tên set.

## Đợt 44: Panel web quản lý
- Panel chạy cùng server, mặc định cổng 8088. Code ở `src/nro/models/panel/`, giao diện ở `data/panel/index.html`, hướng dẫn ở `HUONG_DAN_PANEL.md`.
- Các mục: tổng quan, người chơi, tài khoản, bảng xếp hạng, bang hội, ký gửi, nạp thẻ, vật phẩm, hộp quà, giftcode, cửa hàng, bản đồ & NPC, sự kiện, boss, quái, thông báo & quà toàn server, bảo trì, nhật ký console, nhật ký thao tác, cấu hình, truy vấn SQL chỉ đọc.
- Bảo mật:
  - Đăng nhập bằng tài khoản / mật khẩu trong Config.properties, phiên lưu 12 giờ.
  - Sai 5 lần khóa IP 5 phút.
  - Yêu cầu sửa đổi phải có header riêng của panel (chống CSRF).
  - Ghi nhật ký thao tác.
- **Đã thử:**
  - 30 API và 21 trang trên trình duyệt thật, không có lỗi JavaScript.
  - Người chơi offline: cộng tiền, gửi đồ thẳng vào database.
  - Người chơi online: cộng tiền, gửi đồ, thông báo, dịch chuyển, kick. Người chơi nhận được ngay.
  - Tạo / xóa giftcode và thêm / xóa quà trong hộp: server nạp lại ngay.
  - Đặt / xóa NPC ở Đảo Kamê, bật / tắt sự kiện, gọi boss, tỉ lệ EXP, nạp lại shop.
  - SQL chặn câu sửa dữ liệu.

## Đợt 45: Client J2ME (Dragonboy247 v7.0) cho server riêng
- Thư mục `tools/j2me-client/`:
  - `NRO_J2ME.jar`: đã trỏ về 36.50.135.16:14445.
  - `patch_client.py`: đổi IP / port / tên server.
  - `HUONG_DAN.md`: hướng dẫn cài và cấu hình J2ME Loader cho mượt.
- Chuỗi trong client mã hóa bằng khóa `hunghero` (ký tự − i%9 − khóa[i%8]). Công cụ thay 8 chuỗi danh sách server / IP mặc định, không biên dịch lại class. 755/759 file giữ nguyên.
- **Đã đối chiếu tĩnh với server:**
  - Gói `setClientType` gửi đúng thứ tự trường, phiên bản 2.4.6 (server tính 246).
  - Gói đăng nhập khớp.
- **Chưa chạy thử client thật:** không được phép chạy jar của bên thứ ba trong môi trường làm việc.
- Tính năng Firebase "Điều khiển từ xa" của mod mặc định tắt.

## Đợt 46: Server tương thích giao thức client J2ME (Dragonboy247 / 2.4.6)
Lỗi khi vào game bằng client J2ME (theo video):
- Danh sách đồ trống ở bảng Bà Hạt Mít.
- HP / KI sai.
- "Xin chờ" treo ở mục Đệ tử.
- Ảnh quái sai.

Nguyên nhân: client J2ME 2.4.6 đọc một số trường khác client PC.

**Cách làm:** server tự nhận client J2ME qua gói khai báo (`typeClient == 1`, phiên bản ≥ 240 → `MySession.longNumbers`). Mỗi gói tin ghi song song 2 bản: bản cũ cho client PC (giữ nguyên từng byte như trước) và bản J2ME. `MessageSendCollect` chọn bản theo phiên.
- `Message`: thêm `writeNum`, `writeItemOption`, `writeDual`, `writeOnlyLong`, `getData(longNumbers)`.

**Server → client (J2ME):**
- HP / KI / sát thương / phòng thủ: long. Khoảng 70 chỗ: nhân vật, đệ tử, quái, quái của người chơi, boss lớn, bot.
- Chỉ số đồ (option): short id + int param, 18 chỗ (túi, rương, người, shop, ký gửi, giao dịch).
- Ô túi trống gửi `-1` thay vì bỏ qua (client đọc đủ số ô).
- Id quái trong map, cờ / túi, biểu tượng bang, số lượng map / quái (-28/6): short.
- Gói -42 (chỉ số), -107 (đệ tử), 87, -9 / -10 / -11 (quái): thêm hoặc đổi trường theo đúng client.
- Dữ liệu item (-28/8): gửi theo định dạng J2ME. Tên item gói trong giới hạn 65535 byte của client: bỏ dấu bớt ở tên dài, mô tả để trống.
- Gói -30/7 (bản thứ 2) thiếu trường, sai với mọi client: đã sửa đủ.
- Gói -8: id người chơi ghi `int` (trước ghi `short`, sai với mọi client).
- Giao dịch -86: kiểm tra phiên bản theo người nhận.
- Gấu Tượng Cướp (-13/5): không gửi cho client J2ME, vì client này hiểu thành "hồi sinh quái thường" và làm hỏng quái.

**Client J2ME → server:**
- 11 (xin dữ liệu quái): client gửi short, server trước đọc byte → trả sai quái (ảnh quái lỗi). Đã đọc short.
- -63 (xin ảnh cờ / túi): đọc short.
- -46 tạo bang / đổi thông tin bang: id biểu tượng đọc short.

**Đã đối chiếu tĩnh** toàn bộ gói của client J2ME (giải mã bytecode) với server: hai chiều, gói chính, -28 / -29 / -30. Các gói còn lại khớp.

**Ghi chú:** thông báo "Máy chủ sẽ bảo trì trong … phút" là bảo trì tự động hằng ngày lúc 04:30 (`AutoMaintenance`), không phải lỗi client.

## Đợt 47: Client APK / PC không hiện hành trang, đệ tử "Xin chờ" (bảng option quá 255 dòng)
**Triệu chứng** (APK "Dragon Ball" 4.8.4, video):
- Bảng ghép đồ Bà Hạt Mít không có hành trang.
- Mở đệ tử bị treo "Xin chờ".

**Nguyên nhân:** client APK / PC (Unity) đọc số dòng bảng option và id option bằng 1 byte không dấu, tối đa 255 dòng (id 0 – 254).
- Bản gốc có 255 dòng.
- Sau đó thêm option 255, 256, rồi Set Champa 257 – 260 (Đợt 41) → 261 dòng. Server ghi `writeByte(261)` = 5, nên client chỉ nhận 5 option.
- Món đồ nào có option id ≥ 5 làm client lỗi khi đọc thông tin nhân vật (-30/0), đệ tử (-107), hành trang (-36). Kết quả: hành trang trống, đệ tử treo.

Đã kiểm tra bằng cách đọc mã máy của APK (IL2CPP): mọi gói khác (-30/0, -36, -107, -81, -28/8) khớp định dạng server gửi.

**Cách sửa** (không đổi database, không đổi id thật trên server):
- `OptionIdMap`: khi gửi cho client byte, bảng option chỉ 255 dòng. Option id ≥ 255 được đặt vào các ô id không có item / shop / code nào dùng: 255→201, 256→202, 257→203, 258→205, 259→195, 260→197.
- `Message.writeItemOption` đổi id theo bảng đó cho client byte. Client J2ME vẫn nhận id thật (short).
- `DataGame.vsItem` 15 → 16 để mọi client tải lại bảng item / option (bảng lỗi đã lưu trong máy bị thay).

**Lưu ý khi thêm option mới:** id từ 255 trở lên cần còn ô trống trong `OptionIdMap.SPARE` (hiện còn 4 ô: 192, 229, 62, 208). Hết ô thì server báo lỗi trong log.

**Ghi chú:** APK 4.8.4 là client Unity, không phải J2ME. Phần tương thích J2ME (Đợt 46) chỉ áp dụng cho client J2ME (typeClient 1), không ảnh hưởng APK / PC.

## Đợt 48: Sự kiện theo source V10 (ENZEEFXNROxBARCOLL V10), danh hiệu mới, sự kiện chạy lẫn lộn
### Sự kiện chạy lẫn lộn (trồng dưa hấu đang có giữa Halloween)
- **Nguyên nhân:**
  - Hùng Vương ở Thành cổ có sẵn trong bản đồ và cho trồng dưa / đổi dưa / dâng lễ quanh năm, chỉ xét phút 25 / 55.
  - Xe nước mía (Sự kiện Hè) đặt cứng ở Làng Aru / Mori / Kakarot.
  - Lịch theo ngày cho nhiều sự kiện trùng nhau (Halloween 29/10 – 19/11 trùng 20/11 từ 15/11).
- **Sửa:**
  - Trồng dưa, đổi dưa hấu, dâng sính lễ / bánh chỉ có khi sự kiện **Giỗ tổ Hùng Vương** đang chạy. Dưa đã trồng vẫn thu hoạch được.
  - Xe nước mía chỉ hiện trong **Sự kiện Hè**.
  - Giống V10: **mỗi lúc chỉ 1 sự kiện**. Khi lịch trùng, sự kiện bắt đầu muộn nhất được chạy. Ví dụ 15/11 Nhà giáo 20/11 thay Halloween.
  - `Config.properties`: `event.active=` để trống thì chạy theo lịch. Ghi id (ví dụ `event.active=7`) thì chỉ chạy đúng sự kiện đó, giống `active_event.txt` của V10. Sửa file có hiệu lực sau ≤ 30 giây, không cần khởi động lại.
  - Bật / tắt tay trên panel vẫn được ưu tiên.

### Sự kiện lấy từ V10
- **Halloween:** thêm boss **Xương khô** (`BoXuong`, BossID -352, 10 con).
  - Đánh trúng biến người chơi thành bộ xương 30 phút.
  - Hạ rơi Bí ngô + 3 – 5 Kẹo bàn tay.
- **Nhà giáo 20/11:** NPC **Hoa Hồng** (npc_template 111) mọc ở Làng Aru, Mori, Kakarot, Đảo Kamê, Đảo Guru.
  - Dùng Kéo tỉa hoa → 1 – 5 Bông hoa hồng. Dùng Kéo tỉa hoa đặc biệt → 1 – 3 Bó hoa hồng.
  - Mỗi cây hái 7 lần thì tàn 5 phút.
  - Santa bán kéo (2 / 10 ngọc), đổi 20 Bông hoa hồng lấy Hộp quà, 10 Bó hoa hồng lấy danh hiệu Gõ đầu trẻ (7 ngày).

### Danh hiệu mới
Hiệu ứng lấy từ V10: `data/effdata` + `data/effect/x1..x4` cho 215, 255, 505, 506, 1099.

| Danh hiệu | Chỉ số | Cách nhận |
|---|---|---|
| Chiến binh sao đen (1904) | SĐ +10%, HP +10%, KI +10%, +5% vàng từ quái, 7 ngày | Thắng Ngọc rồng 1 sao đen ở khu 1 ngày chủ nhật (người giữ ngọc), có thông báo server |
| Tay nhanh hơn não (1673) | SĐ / HP / KI +11%, Đẹp +5%, 7 ngày | Halloween: Santa đổi 199 Kẹo bàn tay |
| Mùa đông không lạnh (1765) | Né 5%, HP / KI +12%, 7 ngày | Giáng sinh: Santa đổi 50 Chuông + 50 Kẹo giáng sinh + 3 Tất |
| Kẻ thao túng sói (1286) | SĐ +10%, chí mạng +5% | Đã bán ở tab Danh hiệu nhưng thiếu dòng `data_badges` nên mua không ra: đã thêm |

Dùng vật phẩm danh hiệu trong hành trang để kích hoạt (theo hạn sử dụng).

### Database
- `Dot48Migration` tự thêm dữ liệu khi khởi động server (chạy lại không sao): `data_badges`, `item_template` (part / mô tả), `npc_template` 111, `season_event_npc`, `season_event_exchange` 201 – 206, boss và rơi đồ Halloween.
- Không cần chạy file SQL.
- `vsData` 19 → 20, `vsItem` 16 → 17 để client tải lại NPC và item.

### Chưa làm
Boss sự kiện khác của V10: Tuần Lộc (Giáng sinh), Bé Na (Tết), Thỏ Đại Ca / Meowth (Trung Thu), Rồng nhí 1 – 7 sao (Giỗ tổ). Chúng dùng hệ boss riêng của V10, sẽ làm khi gần tới các sự kiện đó.

## Đợt 49: Lỗi NullPointerException khi mở hộp quà sự kiện
- Log: `NullPointerException: Cannot read field "name" because "<parameter2>.template" is null` tại `Event2026Service.openBox` (dòng 151).
- **Nguyên nhân:** mở hộp cuối cùng thì `subQuantityItemsBag` xóa hộp khỏi hành trang (template = null), sau đó thông báo lại đọc `box.template.name`.
- Quà vẫn được cộng, chỉ có thông báo lỗi và log dài.
- **Sửa:** lấy tên hộp trước khi trừ số lượng.

## Đợt 50: Boss Tuần Lộc, Bé Na; thông báo mở hộp; hiệu ứng mở hộp; danh hiệu mới ở Santa
### Boss Tuần Lộc (Giáng sinh) và Bé Na (Tết) – theo source V10
- Cùng cơ chế với Lân con:
  - Đánh hết máu thì con vật đi theo người hạ.
  - Dẫn về Quy Lão Kame, bấm **Giao Tuần Lộc / Giao Bé Na**.
  - Đi xa quá 300px thì mất lượt giao.
- **Phần thưởng:**
  - Tuần Lộc: như Lân con (thú cưỡi ngẫu nhiên có chỉ số).
  - Bé Na: 1 Capsule Tết 2026.
- Mỗi sự kiện 10 con: Giáng sinh `-372:10`, Tết `-373:10`.
- Bỏ cách gian lận "chat thang là con vật đi theo luôn" ở 2 boss mới.
- Câu chat thô tục của Tuần Lộc trong V10 đã thay.

### Mở hộp quà sự kiện
- Thông báo toàn server chỉ khi nhận đồ **vĩnh viễn**. Đồ có hạn dùng (ngày) không thông báo nữa.
- Thêm **hiệu ứng mở hộp giống Capsule kì bí** (gói -81 OPEN_ITEM: icon hộp → icon quà, vàng / ngọc / hồng ngọc có icon riêng).
- Áp dụng khi dùng hộp và khi đổi quà "mở ngay" từng cái một.

### Danh hiệu mới trong tab Danh hiệu (Santa)
- Đã thêm vào tab (đánh dấu NEW), có chỉ số theo `data_badges`: Chiến binh sao đen, Tay nhanh hơn não, Mùa đông không lạnh, Perfect, Phá cỗ trung thu VIP, Phá cỗ trung thu, Đón Xuân.
- Danh hiệu có nhiệm vụ: vẫn hiện % hoàn thành và mua khi đủ 100%.
- Danh hiệu sự kiện / phần thưởng (không có nhiệm vụ):
  - Không hiện dòng "Hoàn thành #%".
  - Bấm mua thì báo **cách nhận** (lấy từ mô tả vật phẩm), không bán bằng ngọc.
- Mô tả cách nhận đã ghi cho Perfect, Phá cỗ trung thu (VIP), Đón Xuân.

### Database
- Tự cập nhật khi khởi động (`Dot48Migration.runDot50`): `season_event.bosses`, `item_template`, `item_shop` + `item_shop_option` tab 44.
- `vsItem` 17 → 18.

## Đợt 51: Boss Thỏ đại ca, Meowth, Rồng nhí; danh hiệu chỉ qua đua top; Chi Chi / Quy Lão theo sự kiện (như video)
### Boss mới (theo source V10)
- **Trung Thu:**
  - **Thỏ đại ca** (-374): đánh trúng biến người chơi thành củ cà rốt 30 phút (outfit 406/407/408); mỗi đòn mất tối đa 1.000 HP; hạ rơi 10 Củ cà rốt.
  - **Meowth** (-377): mỗi đòn chỉ mất 1 HP (HP 2.000). Hạ rơi 30% Ván bay cá đuối VIP (1 – 5 ngày); không thì 90% Pet rồng Pikachu (SĐ / HP / KI +22%); còn lại vật phẩm 1099 – 1103.
- **Giỗ tổ:** **Rồng nhí 1 – 7 sao** (-390 … -396): không đánh, chỉ chạy theo người chơi; mỗi đòn tối đa 25.000 HP. Hạ rơi 90% 1 – 3 Mảnh trứng rồng nhí, 10% Trứng rồng nhí.
- Mỗi loại 5 – 10 con, chỉ khi sự kiện đó chạy.

### Danh hiệu chỉ nhận qua đua top
| Danh hiệu | Đua top |
|---|---|
| Đón Xuân | Tết – top Lì xì (1–10: 30 ngày, 11–100: 7 ngày); vẫn còn top 1 Hộp đen |
| Phá cỗ trung thu VIP / Phá cỗ trung thu | Trung Thu – top Hộp bánh (top 1–3 VIP 30 ngày, top 4–100 thường 15 ngày) |
| Tay nhanh hơn não | Halloween – top Túi mù |
| Mùa đông không lạnh | Giáng sinh – top mới **Hộp quà Giáng sinh** |

- Đã xóa mọi công thức đổi lấy danh hiệu.
- Bỏ Phá cỗ trung thu khỏi vòng quay ngọc.
- Thêm đua top **Hộp quà 20-11** (quà như các top khác).
- Cần ít nhất **10 điểm** mới được xếp top. Quà nhận trong **7 ngày** sau khi chốt.

### Chi Chi (Đảo Kamê) theo sự kiện đang chạy, như video
- Menu gồm:
  - Các **Top** của sự kiện. Chọn top: thông tin (kết thúc sau N ngày, hạn chót nhận giải), **Top 100** (bảng xếp hạng), **Xem điểm** ("Chưa đủ điểm vào TOP (ít nhất là 10 điểm)").
  - **Nhận giải đua top** (khi có quà chờ).
  - **Cửa hàng** (shop sự kiện dạng cửa hàng thật).
  - **Hủy bỏ trang bị có hsd**, **Hủy bỏ bóng mờ hsd dưới 35 ngày** (có hỏi xác nhận).
- Đã bỏ các top cứng chạy quanh năm (Hộp quà thiếu nhi 2025, Nước mía, Kem trái cây) và nút Hộp đen bí ẩn.
- Cửa hàng lấy từ nhóm "Cửa hàng" của sự kiện đang chạy. Mua vẫn tính hạn dùng, điểm top, điểm sự kiện.
- Halloween thêm như video: Lưỡi hái hồng, CT Bill Bí Ngô, CT Caufila Dơi, Ma trơi, Hồn ma Goku / Ca đíc / Pôcôlô, Capsule Squid Game, Cánh thiên thần 1 – 2.

### Quy Lão: Đổi điểm sự kiện
- Mở cửa hàng **Đổi thưởng** trả bằng **điểm sự kiện** (trước đây là shop trả ngọc).
- Danh sách như video (Hộp quà Cađíc VIP, Goku Day VIP, Ván bay cung trăng, CT Android 21 Evil, Cánh Thiên thần – Ác quỷ, Gohan Beast, Black Goku Rose, …, Bóng mờ sao may mắn, Bư tập tạ). Có cho mọi sự kiện, sửa được trong bảng `season_event_exchange` (nhóm "Đổi điểm").
- **Đổi sự kiện thì cửa hàng Chi Chi và Quy Lão đổi theo.**
- "Đua top ngọc rồng" và "Quà Trung Thu" chỉ hiện trong Trung Thu.
- Nhóm "Cửa hàng" / "Đổi điểm" không còn hiện trong menu sự kiện của Santa (đã thành cửa hàng).

### Database
- Tự cập nhật khi khởi động (`Dot48Migration.runDot51`).
- `vsItem` 18 → 19.

## Đợt 52: Item mặc không hiện, Xe nước mía, gộp thẻ Oozaru, chữ ký số "Việt"
### Item mặc vào không hiện (gán đúng part)
- So item_template với source V10:
  - 34 pet (Thỏ xám / trắng, Hổ mặp, Lính bảo vệ, Pet mèo, Pet Voi / Gà / Ngựa chín…, Pikachu thanh long, Thỏ Ú…) và 9 cải trang (Goku / Pôcôlô / Cađíc võ sĩ, Gohan / Biđen / Bản Cô Nương Siêu Nhân, Chan Xư, Arale, Xuka): part giống hệt, gán thẳng.
  - 9 cải trang (Android 21 Evil / Thân Thiện, Đặng Văn Chiến, Bunma Rider, Kochiro, Musashi, Kirin chú cuội, Ác Ma Pico, Janemba): part V10 khác part cùng id của mình nên chép sang **part mới 2352 – 2378**.
  - 13 đeo lưng (bạch tuộc, Bông cúc, Cờ Pokemon, Thùng rác, Lồng đèn 2 lon, Cú con cưng, Bó hoa hồng 2, Ba lô ngọc rồng, Bông tuyết, Cúp vàng, Hỏa tiêm thương): thêm **flag_bag 162 – 173**.
- Ảnh:
  - 60 ảnh thiếu chép từ V10 vào `data/icon/x1..x4`.
  - 21 ảnh trùng id nhưng khác hình (Cờ Pokemon, chân Android 21) chép sang id mới 32278 – 32298.
- **Xe nước mía** (NPC 84) đang dùng part của *Quán phở anh 2* (sự kiện Phở Anh Hai trong V10). Đổi sang part xe nước mía đúng (part mới 2349 – 2351).
- `Dot52Migration` tự chạy khi khởi động:
  - Thêm part / flag_bag nếu chưa có, cập nhật item chỉ khi đang trống.
  - Bảng `part` không có khóa chính nên dùng `insert ... where not exists`.
  - Nếu id mới đã có dữ liệu khác thì bỏ qua và báo lỗi, không ghi đè.

### Gộp 3 thẻ Oozaru
- Thẻ Oozaru / Oozarun 1 / Oozarun 2 → 1 thẻ **Thẻ Oozaru (1771)**, chỉ số và aura của Oozarun 2.
- Mảnh khỉ Oorazu 1 / 2 dùng vẫn tính vào Thẻ Oozaru.
- Người chơi đã có thẻ cũ được gộp khi vào game (giữ cấp cao nhất).

### Bỏ "Mr Blue", chữ ký "Việt"
- 196 dòng `@author ... Mr Blue` → `@author Việt`.
- Lớp `MrBlue` (nạp dữ liệu người chơi) đổi tên `VietLoader`.
- Tên bot `mrblue1, 2…` → `viet1, 2…`.
- `20.jar` được **ký số bằng chứng chỉ riêng "Việt"** (RSA 3072, SHA-256, hạn đến 2036).
  - Chứng chỉ công khai và script ký lại: `tools/codesign/`.
  - Khóa riêng `viet-codesign.p12` **không đưa lên git** (đã gửi riêng cho chủ server).
- `vsData` 20 → 21, `vsItem` 19 → 20.

## Đợt 53: Kiểm tra chữ ký Việt khi khởi động, aura Set kích hoạt / Beerus
### Kiểm tra chữ ký khi server khởi động (`JarSignatureCheck`)
- Trước khi chạy, server đọc toàn bộ file trong `20.jar` và kiểm tra:
  - Mã băm của từng file.
  - Mọi file đều phải được ký bằng chứng chỉ **CN=Việt** (so vân tay SHA-256).
- Không cho chạy (thoát, báo "KIỂM TRA CHỮ KÝ VIỆT THẤT BẠI") khi: jar chưa ký, bị sửa file, bị thêm file lạ, hoặc ký bằng khóa khác.
- Đã thử cả 4 trường hợp: jar đã ký chạy bình thường (3.434 file hợp lệ); jar chưa ký, sửa 1 byte class, thêm file lạ đều bị chặn.
- Chạy từ thư mục class (lập trình trong NetBeans) chỉ cảnh báo, vẫn chạy.
- **Từ bản này, mọi bản build phải ký bằng `tools/codesign/sign_jar.*` mới chạy được.**

### Hiệu ứng Set kích hoạt / Beerus
- Mặc đủ **5 món cùng một Set kích hoạt** (mọi set, kể cả Champa) → **hiệu ứng 504** quanh nhân vật.
- Đủ **5 món set Beerus** → **hiệu ứng 512**.
- 504 / 512 là mã **hiệu ứng** (`data/effdata`), không phải aura. Aura là ảnh riêng `aura_<id>_0/1` trong `data/img_by_name`, chỉ có các id 0 – 94, 120 – 122.
- Hệ hiệu ứng set có sẵn trong source dùng mã 1200 / 10277 / 5017 / 1202 **không tồn tại** nên chưa bao giờ hiện. Hàm gửi hiệu ứng của người khác cho người mới vào map cũng rỗng. Đã viết lại cả hai.
- Mặc / tháo đồ thì hiệu ứng bật / tắt ngay cho cả map.
- Đếm thêm set Champa (option 257) và Beerus (option 115).
- **Sửa lỗi cũ:** số món set kích hoạt chỉ được đếm khi vào game, thay đồ phải thoát ra vào lại mới có hiệu lực. Giờ đếm lại mỗi lần tính chỉ số.
- `getAura()` đổi từ byte sang short.

## Đợt 54: Aura thẻ radar theo cấp
| Thẻ | Lv.1 | Lv.2 | Lv.3 |
|---|---|---|---|
| Thẻ Đội Trưởng Vàng | aura 0 | aura 0 | aura 0 |
| Thẻ Rồng Thần Namek | aura 1 | aura 1 | aura 1 |
| Thẻ Oozaru (đã gộp) | aura 2 | aura 3 | aura 4 |
| Thẻ khỉ con | aura 120 | aura 121 | aura 122 |

- **Lv.1:** đã sưu tầm thẻ (Level -1). **Lv.2:** Level 1. **Lv.3:** Level 2, giống dòng "Sử dụng Lv.x" trong bảng thẻ.
- Trước đây phải đạt Lv.3 mới có aura, giờ có từ Lv.1.
- Có nhiều thẻ thì hiện aura của **thẻ có chỉ số cao nhất**: tổng chỉ số các dòng đã mở tới cấp hiện tại, bằng nhau thì thẻ cấp cao hơn.
- Aura thưởng đua top chỉ hiện khi không có aura thẻ.
- Sưu tầm / lên cấp thẻ làm đổi aura thì cập nhật ngay cho mình và người trong map, không cần đổi map.
- Bỏ thẻ 1142 khỏi danh sách aura (không có trong bảng radar).

## Đợt 55: Hiệu ứng bóng mờ, số mảnh thẻ radar, panel admin v2
### Bóng mờ có hiệu ứng
| Bóng mờ | Hiệu ứng |
|---|---|
| Tuyết rơi (1960) | 508 |
| NRO (1971) | 509 |
| Sao may mắn (2023) | 513 |
| Trung thu (2054) | 514 |
| Hoa hồng đỏ (2096) | 518 |
| Hoa hồng băng (2097) | 519 |

- Cả 6 bóng mờ mang ở ô **bóng bước chân** (trước chỉ 2 bóng hoa hồng), không chiếm ô pet / đeo lưng.
- Mang / tháo (chat "thao buoc chan") là bật / tắt hiệu ứng ngay. Người vào map sau cũng thấy.

### Thẻ radar: số mảnh và điều kiện
- Cấp thẻ: -1 = đang sưu tầm (chưa có chỉ số), 1 / 2 / 3 = Lv.1 / Lv.2 / Lv.3 (tối đa).
- Dòng chỉ số Lv.1 có tác dụng từ Lv.1. Dòng Lv.2 / Lv.3 khi đang dùng thẻ ở đúng cấp đó.

| Thẻ | Mảnh lên Lv.1 / Lv.2 / Lv.3 | Điều kiện dùng mảnh |
|---|---|---|
| Đội Trưởng Vàng | 3 / 30 / 30 | — |
| Rồng Thần Namek | 3 / 30 / 30 | — |
| Oozaru | 10 / 125 / 125 | Rồng Thần Namek Lv.1 |
| Khỉ con | 10 / 125 / 125 | Oozaru Lv.2 |
| Thẻ khác | 1 / tối đa của thẻ / tối đa của thẻ | như cũ |

- Dữ liệu cũ (-1 / 1 / 2) đổi **1 lần** sang (1 / 2 / 3), người chơi giữ nguyên cấp và chỉ số. Đánh dấu ở bảng mới `server_migration`.
- Thẻ chưa đạt Lv.1 không bật dùng được, không có aura.

### Panel admin v2
- **Giao diện:**
  - Thanh trên luôn hiện: tên server, số online, sự kiện đang chạy, trạng thái chữ ký Việt, RAM, phiên bản Java / dữ liệu.
  - Menu có biểu tượng.
  - Điện thoại: menu thu gọn, mở bằng nút ☰.
- **Tổng quan:** biểu đồ người online, thẻ sự kiện, thao tác nhanh (lưu tất cả, nạp lại sự kiện / shop, thông báo nhanh, bảo trì), Top 10 sức mạnh.
- **Trang mới:**
  - **Đua top sự kiện:** danh sách top, Top 100, chốt top.
  - **Thẻ radar:** số mảnh, điều kiện, aura từng cấp, sửa tên / chỉ số và nạp lại ngay.
  - **Danh hiệu:** ảnh hiệu ứng, chỉ số, cách nhận, sửa và nạp lại ngay.
  - **Hiệu ứng & aura:** bảng mã đang dùng và thư viện ảnh 174 hiệu ứng, 71 aura (cắt khung đầu), có tìm theo mã.
- API mới: `server`, `eventtops`, `eventtop`, `radar`, `radar/save`, `badges`, `badge/save`, `fx`; ảnh `/fx/eff/<id>`, `/fx/aura/<id>`.

## Đợt 56
- Bà Hạt Mít (sự kiện Nâng cấp trang bị lên Sao Pha Lê 10, 31/10 - hết 20/11/2026): mốc 7 món thưởng Hộp Set kích hoạt tùy chọn + **Hào quang chân Sao Pha Lê 10** vĩnh viễn (item 2112, thay cho bóng mờ hoa hồng).
- Đồ đập lên 10 sao trong thời gian sự kiện được gắn dòng "Hào quang chân Sao Pha Lê 10" (option 261). Mốc nhiệm vụ chỉ đếm đồ có dòng này.
- Mặc đồ có dòng này hoặc mang Hào quang chân SPL10: hiệu ứng 515 + SĐ 6%, HP 6%, KI 6%, sát thương cuối 2% (cộng 1 lần, không cộng dồn).
- 4 cải trang mới (2113 - 2116, part 2379 - 2390) và 123 icon mới / cập nhật từ gói 31/10. data v22, item v21.
- Panel: giao diện riêng cho điện thoại (thanh dưới, menu dạng lưới ô, bảng thành thẻ, hộp thoại trượt từ dưới).
- Halloween theo ảnh sự kiện:
  - Đổi tên: 2113 Cải trang Goku Ninja, 2114 Pet Đầu Quỷ (pet đi theo), 2115 Cải trang Melee, 2116 Tiểu thư Malfoy.
  - Vật phẩm mới: 2117 Cờ đeo lưng 3 con ma (cờ 174, 18 khung), 2118 Hộp Ngọc Rồng Bí (Bí ngô 1 - 7 sao), 2119 Hộp Halloween (Chi Chi bán 10 triệu vàng).
  - Chỉ số theo ảnh "Chỉ số vật phẩm HLW" (item_template_option). Option mới 262 biến người xung quanh thành Zombi; làm thêm option 221 (hồi HP/KI cho mình và đồng bang mỗi 30 giây) và 161 (ngọc mỗi ngày khi hạ quái).
  - Nội dung Túi mù, Kẹo mù, Thiệp Ma, Hộp Halloween, Hộp NR Bí, quà Zombi; quà đua top Túi mù và Hộp Kẹo Ma Quỷ (top 1 Túi mù đạt 21000 điểm nhận thêm Set kích hoạt Beerus + Trứng Xên Vàng).
  - Hộp quà có "bảo hiểm" (cột pity, bảng box_pity): mở đủ số lần chưa ra thì lần đó chắc chắn ra. Sửa được trên panel.
  - Hộp / top / chỉ số chỉ ghi 1 lần (server_migration 'dot56_halloween'), sau đó sửa trên panel không bị ghi đè.

## Đợt 57
- **Sửa lỗi NullPointerException khi mở shop (Quy Lão "Đổi điểm", Chi Chi, mọi shop)**: vật phẩm tạo từ chỉ số mặc định / mua shop / nhặt dưới đất dùng chung đối tượng chỉ số với shop; khi vật phẩm bị hủy, chỉ số của shop bị xóa theo (optionTemplate = null) và lần mở shop sau bị lỗi. Giờ mọi nơi đều sao chép chỉ số (ItemOption.copyAll), hủy vật phẩm không xóa mẫu chỉ số, shop bỏ qua chỉ số hỏng, tra mẫu chỉ số theo đúng id (không theo vị trí).
- Shop Chi Chi mùa Halloween giống ảnh: Hòm Halloween 10 triệu vàng (hạn 30 ngày, chứa quà "Hộp Halloween"), Giỏ đựng kẹo trái bí 5 triệu vàng, giỏ / giấy hạn 35 ngày, thêm Cánh thiên sứ hắc ám 999 ngọc (SĐ 15%, HP 13%, KI 13%, giảm 3% sát thương, phản 5%, không giao dịch). Bỏ Hộp Halloween 2119 (trùng Hòm Halloween; ai đã có vẫn mở được).
- Thẻ sưu tầm thường (2120, icon 17638): mở ra 1 mảnh Đội trưởng Vàng / Rồng thần Namếc / Khỉ Oozaru; có trong Thiệp Ma.
- Kẹo mù Halloween thêm Avatar mang kính đo sức mạnh (894 / 895 / 896, SĐ 20%, HP 17%).

## Đợt 58
- Chỉ số đúng theo ảnh (trước đây các món này mua / nhận về không có dòng chỉ số nào): Ma trơi giảm 14% sát thương, Hồn ma Goku HP 24%, Hồn ma Ca đíc SĐ 14%, Hồn ma Pôcôlô KI 24%, Capsule Halloween / Squid Game không giao dịch (Capsule Halloween hạn 30 ngày), Bill Bí Ngô SĐ/HP/KI 20% + biến người xung quanh thành Bí Ngô (option mới 263) + không bị hóa Xương + không thể bán lại, Pet Cerberus SĐ 16% HP 15% KI 15% chống lạnh, Cánh thiên thần sa ngã +30% tấn công lên boss, biến 15% tấn công thành HP, giảm 10% sát thương, không giao dịch, Cánh thiên thần 1 / 2 SĐ 11%.
- Option 32 "Không bị hóa Xương" giờ có tác dụng (miễn mọi biến hình Halloween).
- Đeo lưng trỏ tới cờ chưa có trong flag_bag (21 món) trước đây đeo vào không hiện: thêm cờ Labubu (141) theo V10, các cờ còn thiếu tạm hiện icon vật phẩm.
- Một dòng hạn dùng sai định dạng trong item_box_reward không còn làm hỏng cả bảng hộp quà.
- Panel: sửa chỉ số mặc định của vật phẩm (Vật phẩm → Chi tiết → Sửa chỉ số), trang Cửa hàng sự kiện (sửa giá, hạn, quà, thêm / xóa), trang Kiểm tra dữ liệu (vật phẩm không tồn tại, chỉ số hỏng, đồ sự kiện thiếu chỉ số, part / cờ thiếu, icon thiếu, số ô option >= 255).

## Đợt 59
- "Cải trang Melee" (2115) chính là Cải trang Công Chúa Quỷ: đổi tên, chỉ số HP 20%, KI 20%, SĐ 25%, TNSM 150%; có trong Thiệp Ma (bảo hiểm 100 lần mở).
- Thẻ radar Oozaru và Khỉ con đổi icon + hình theo cấp (Oozaru: Oozaru → Oozarun 1 → Oozarun 2; Khỉ con: Goku GT Kid → Goku GT → Goku cận vô cực). Lên cấp thì gửi lại bảng thẻ. Mã chỉ số thẻ gửi client qua OptionIdMap.
- Chỉ số theo ảnh tham khảo: Caufila Dơi, Lưỡi hái hồng, Rađa dò Zombie, CT Bunma Rider, Poc Bikini, Hắc Mị Nương, Janemba, Máy bay giấy, Đeo lưng dụng cụ học tập, Pikkon, Thú cưỡi rồng Đen / Băng, Pet Minion, CT Frieren, Pet ngựa KPI, Đeo lưng Mãi Dell thành công. Thiệp Ma 50 ngọc hạn 30 ngày, Rađa dò Zombie hạn 30 ngày.

## Đợt 60
- Chỉ số ngẫu nhiên theo ảnh: Pet Xên con / hoàn hảo / Max, Bóng bước chân hoa hồng xanh (đi cùng Xên hoàn hảo +6% STCM) và đỏ (đi cùng Xên Max +5% giảm sát thương).
- Pháo hoa NRO thành cờ đeo lưng (flag 175, hoạt ảnh pháo hoa) SĐ 20% + SĐ 10.000 - 25.000; Đeo lưng bông tuyết HP 20% + HP 10.000 - 25.000.
- Trứng Xên Vàng: mở ra 1 trong 3 Pet Xên, chỉ số tối đa, vĩnh viễn.
- Option mới 264 (Lưỡi hái hồng: đi cùng CT Black Goku +4% SĐ, HP, KI) và 265 (Poc Bikini: giảm 5% SĐ của 10 người gần nhất, mặc CT hè Pic / Poc / King Kong không bị ảnh hưởng).
- OptionIdMap thêm 4 ô trống (67, 68, 69, 225) cho mã chỉ số >= 255 (đang dùng 11 / 14).

## Đợt 61
- Hợp thể bông tai (cấp 1 / 2 / 3):
  - Sửa NullPointerException khi đang hợp thể mà không có đệ (thiếu ngoặc trong getHead / getBody / getLeg; cộng chỉ số đệ khi đệ null).
  - Đệ Vegeta / Kid Beer (typePet 3) bị cộng +20% SĐ hai lần (khối "pet pic" trùng "pet beer").
  - levelBT không được đặt lại khi tính chỉ số.
  - Bông tai không còn trong hành trang (bán, cất rương, giao dịch) mà vẫn hợp thể, chỉ số bông tai mất: giờ tự tách hợp thể. Đệ bị xóa khi đang hợp thể: tự bỏ trạng thái hợp thể.
- Thưởng boss theo bậc (BossRewardService, bảng boss_reward): thay "20.000 - 30.000 vàng + 5 điểm" như nhau cho mọi boss bằng thưởng theo máu tối đa (5 bậc); quà riêng của từng boss giữ nguyên. Sửa trên panel trang "Thưởng boss".
- Panel trang "Database": xem mọi bảng, tìm, sắp xếp, phân trang, sửa ô (đặt NULL), thêm / xóa dòng (dòng cũ ghi vào nhật ký thao tác), xem cấu trúc, xuất SQL / CSV.

## Đợt 62
- Boss chỉ rơi vàng theo bậc: bỏ điểm sự kiện (kể cả Ăn Trộm) và bỏ quà thêm (Đá bảo vệ, Capsule, Thỏi vàng, Rương SPL VIP... là đồ đua top).

## Đợt 63
- Boss không rơi vàng (bỏ cả vàng của Broly Super). Quà thêm theo bậc là nguyên liệu farm: đá nâng cấp, ngọc rồng 4 - 7 sao, sao pha lê, đậu thần 7 - 9, mảnh vỡ / mảnh hồn bông tai, cuồng nộ / bổ huyết / bổ khí, viên capsule kì bí, đá may mắn cấp 1 - 2. Không có đồ đua top.
- Broly Super không rơi Mảnh khỉ Oozaru (đồ đua top).

## Đợt 64
- Boss "Broly Super" đổi tên thành "SSJ Broly". Quà giữ nguyên như cũ (vàng 100.000 - 2.000.000, Mảnh khỉ Oozaru, trang bị cấp 11 - 12...), không nhận quà theo bậc của BossRewardService.

## Đợt 65
- Phiếu sao vàng may mắn (2021): dùng để vào Ngục tù may mắn (map 187, bản sao Hành tinh ngục tù) trong thời gian ghi trên phiếu (1440 phút). Còn hạn dùng lại phiếu để quay lại (không mất phiếu); hết hạn tự đưa về nhà. Hạn lưu ở player_extra.lucky_map_until.
- Ngục tù may mắn: quái rơi 300.000 - 600.000 vàng (50%), nhân theo may mắn; vẫn rơi đồ của Hành tinh ngục tù.
- Option 236 "May mắn" trước đây gần như không có tác dụng: chỉ đếm đồ đang mặc (bỏ sót bóng mờ, danh hiệu, thẻ), chỉ dùng ở Map riêng tư / map đồ kích hoạt, và công thức làm 10% may mắn chỉ tăng 0,6% tỉ lệ. Giờ tính từ mọi nguồn (NPoint.tlMayMan), +1% may mắn = +1% tỉ lệ rơi đồ hiếm (tối đa +200%), áp dụng thêm cho đồ hiếm ở Ngục tù và vàng ở Ngục tù may mắn.
- Chỉ số theo ảnh shop Quy Lão: Bư tập tạ, Bóng mờ sao may mắn, Ván bay sao băng, Pet Mèo thần tài, Cân Đẩu Vân / Khủng Long Thơ Mộng, Pet Hải Ly, CT Urôn Trư Bát Giới, Cánh thiên thần sa ngã (Đệ), Pet Ma tốc độ, Ván bay Sọ Dừa, Cánh Thiên thần - Ác quỷ, CT Android 21 Evil, Ván bay cung trăng.

## Đợt 66
- Lỗi hành trang (đang xem thì đứng, văng về màn hình đăng nhập) sau khi mở Trứng Xên Vàng: client APK / PC đọc chỉ số 2 byte có dấu, Pet Xên chỉ số tối đa có HP +150.000, KI +35.000, Giáp +35.000 vượt 32.767 thành số âm làm client lỗi. Giờ gửi tối đa 32.767; HP+# / KI+# lớn hiện dạng HP+#K / KI+#K. Server và client J2ME vẫn dùng số thật.
- Quái không rơi ngọc nữa (bỏ ngọc miễn phí mỗi ngày và ngọc rơi ngẫu nhiên). Ngọc nhận từ nhiệm vụ hàng ngày: dễ 2, thường 4, khó 6, rất khó 10, địa ngục 15.
- Chặn qua map khi chưa làm tới nhiệm vụ: thêm Rừng xương, Vực Maima, Rừng thông Xayda, Đảo Kamê, Đảo Guru, Vách núi đen, Nam Kamê, Nam Guru, Thung lũng đen, Vách núi Aru / Moori, Vực Plant (trước đây đi capsule tới được). Sửa thiếu break ở Núi khỉ vàng.
- Dòng "đi cùng" / "đủ món": 4 món sao may mắn +10% vàng rơi; Cân Đẩu Vân + Chi Chi Võ Đài, Khủng Long + Cân Đẩu Vân +5% giảm sát thương; Urôn + Bồ cào 9 răng +5% SĐ +10% SĐCM; Ván bay Sọ Dừa + Cánh Thiên thần - Ác quỷ +3% SĐCM, +10% HP; Rồng Đen + Pet Rồng nhí +5% né +5% chí mạng; đủ 4 thú cưỡi rồng +2% SĐ HP KI; Android 21 Evil ở gần Android 21 Thân Thiện +10% chí mạng.
- Pet Ma tốc độ: bất tử 3 giây khi HP dưới 5% (hồi 120 giây), 10% có dòng chống lạnh. Năng lượng E10: 10 phút KI +10%, SĐ +5%, giảm 5% HP. Cánh thiên thần sa ngã (Đệ), Bư tập tạ, Cánh thiên thần 3 (Đệ) chỉ đệ tử mặc được.

## Đợt 67
- Lỗi "lần đầu bình thường, thoát ra vào lại thì không mở được shop Đảo Kamê và hành trang lỗi": client APK / PC lưu bộ nhớ đệm danh sách item theo 2 gói (loại 1 và loại 2), gói loại 2 chỉ giữ gói cuối. Phần item sau id 750 đã vượt 65535 byte nên bị chia nhiều gói loại 2 -> vào lại game client mất các item ở giữa (shop / hành trang có item đó bị lỗi). Giờ luôn gửi đúng 2 gói: dời điểm chia và rút gọn 77 mô tả dài nhất (còn khoảng 80 byte) cho vừa. Tăng vsItem lên 22 để client tải lại.

## Đợt 68
- Quái chỉ rơi sao pha lê (441 - 447) khi người đánh mặc cải trang có dòng "Dò pha lê" (option 110, trước đây có dòng nhưng không có tác dụng). Tỉ lệ 10% (cỏ bốn lá +15%).

## Đợt 69
- Đệ tử 2: đệ tử đạt 40 tỷ (săn Super Broly) -> đánh Hirudegarn (22h) có 20% rơi Quả trứng Mabư (của riêng người đánh). Trứng nở xong (đếm về 0:00) hoặc đã có đệ Mabư -> đánh Hirudegarn lần nữa có 20% rơi Bình hút năng lượng. Tích 3000 Kilis ở Sa mạc hoang vu rồi dùng Bình hút: đổi ngẫu nhiên Uub / Kid Beer / Jiren (khởi đầu 40 tỷ, chỉ số gốc cao hơn đệ thường, 9 ô trang bị, có chiêu 5). Trước đây Hirudegarn rơi trứng / bình cho bất kỳ ai và đổi đệ đòi đệ Mabư 40 tỷ.
- Tapion chỉ đưa vào map Hirudegarn lúc 22h - 23h.
- Cánh thiên thần sa ngã (Đệ), Bư tập tạ, Cánh thiên thần 3 (Đệ) chỉ đệ tử 2 mặc được.

## Đợt 70
- Trả lại ngọc miễn phí mỗi ngày (con quái đầu tiên rơi 2 ngọc) và thông báo khi vào game. Ngọc từ nhiệm vụ hàng ngày vẫn giữ.
- Hirudegarn rơi Quả trứng Mabư 20%, ai cũng nhặt được. Bình hút năng lượng vẫn chỉ rơi cho người có trứng đã nở (hoặc đệ Mabư).

## Đợt 71
- Hiệu ứng danh hiệu động: Đón Xuân (303) dùng ảnh 511 (chữ ĐÓN XUÂN đổi màu + hoa mai, hoa đào rơi), Phá Cỗ Trung Thu / VIP (300, 301): bảng tên sáng nhấp nháy + đèn lồng rơi. Giữ nguyên mã hiệu ứng nên người đã có danh hiệu không bị ảnh hưởng. Công cụ tạo lại: tools/effect/build_title_effects.py.
- Ảnh thú cưỡi 48 - 79 (trước đây thiếu ảnh nên các thú cưỡi mã part 48 - 73 như Ván bay Cây Thông, Magikarp, Rồng Thiêng, Lugia, rồng Băng / Đen / Vô Cực, Chổi bay, Máy bay giấy, Ván bay sao băng... cưỡi vào không hiện), thêm dòng img_by_name (số frame tự đo theo ảnh).
- 7 thú cưỡi mới (2121 - 2127): Rồng Hắc Ám, Bạch Điểu, Ván bay Bóng Đá 2026, Kim Phượng, Kỳ Lân, Hỏa Điểu, Rồng Lửa (SĐ / HP / KI 6 - 10%, bay và phục hồi KI).
- Thêm ảnh Skills / aura còn thiếu từ gói data. vsData 23, vsItem 23.

## Đợt 72
- Thú cưỡi mới theo ảnh: 2122 Đại bàng đất sét nổ (SĐ 10%, HP 13%, KI 10%, giảm ST 10%, né 10%, HP +12.000, hồi 7% HP/30s, bay hồi KI), 2121 Đại bàng đất sét nổ VIP (SĐ 10%, HP 15%, KI 10%, giảm ST 11%, né 12%, HP +25.000, hồi 7% HP/30s, bay hồi KI), 2123 Thú cưỡi Kỳ Lân (giữ tạm). Bỏ Rồng Hắc Ám, Kim Phượng, Hỏa Điểu, Rồng Lửa; dồn mã cho liền (client dùng thứ tự = mã).
- Ván bay World Cup 2026 (2044) đã có sẵn với đúng chỉ số trong ảnh nhưng gán sai hình (tàu ngầm số 19, part 33): đổi sang hình ván bay 2026 (part 75). Bỏ bản trùng 2123 cũ.
- vsData 24, vsItem 24.

## Đợt 73
- Client Unity 2.4.7 (Thời Đại Ngọc Rồng): sửa IP máy chủ thành 160.191.243.165:14445, bỏ logo trên màn hình trong game, gửi "|long" để server dùng giao thức số lớn (client này đọc mã chỉ số 2 byte + giá trị 4 byte như J2ME 2.4.x). File sửa và hướng dẫn: tools/client-2.4.7.
- Server: nhận "|long" trong chuỗi phiên bản -> session.longNumbers. Config server.ip = 160.191.243.165 (server gửi IP này cho client).

## Đợt 74
- Santa > Danh hiệu > tab "Sở hữu": tên tab đếm đúng số danh hiệu nhưng bấm xem trống với các danh hiệu không nằm sẵn trong tab 45 (danh hiệu đua top / sự kiện mới). Giờ dựng thẳng từ danh hiệu người chơi đang có (kèm chỉ số và hạn dùng), bấm để đổi sang dùng.
- Thẻ radar: aura chỉ hiện khi thẻ đang được bấm "Sử dụng" (trước đây đạt Lv.1 là tự hiện); bật / tắt thẻ thì aura hiện / ẩn ngay. Lên cấp thẻ hiện bảng thông báo (kèm nhắc bấm Sử dụng nếu chưa dùng).

## Đợt 75
- Nâng giới hạn server cho bằng client 2.4.7 (đọc số 8 byte):
  - HP, KI, SĐ (cả chỉ số gốc) đổi sang số long, trần mới 900 nghìn tỷ (trước 2,1 tỷ). Đọc / lưu database bằng long. Sát thương mỗi đòn vẫn tối đa 2,1 tỷ.
  - Vàng tối đa 999 nghìn tỷ (trước 200 tỷ).
  - Giao dịch vàng mỗi lần tối đa 2 tỷ (trước 10 triệu); ký gửi giá tối đa 2 tỷ, tối đa x999 (trước 100.000 thỏi vàng / 1.000.000 ngọc, x99).
  - Ngọc / hồng ngọc giữ 2,1 tỷ (client đọc 4 byte). Client cũ (byte) vẫn nhận số đã giới hạn như trước.

## Đợt 76
- Client Android DragonBoy249 (bản chính thức 2.4.8, Java thường, không mã hoá) sửa IP sang 160.191.243.165:14445 (cả 2 danh sách máy chủ trong classes.dex), đổi đuôi phiên bản gửi lên thành 2.4.9 rồi ký lại APK (v1 + v2, khoá mới).
- Server nhận client phiên bản 2.4.9 dùng giao thức số lớn (long) như J2ME 2.4.x, để HP / KI / SĐ / vàng hiển thị đúng với giới hạn mới của Đợt 75.
- Đối chiếu bytecode client DragonBoy249 với server: mọi gói server gửi (chỉ số long, dòng chỉ số đồ short/int, id short, dữ liệu item 1 gói) và gói client gửi lên đều khớp chế độ long, không cần nhánh riêng. Thêm tools/client-db249 (đổi IP + ký lại APK, ghi chú giao thức).

## Đợt 77
- Đeo lưng hiện nhầm hình Ngọc Rồng Super: Cánh thiên thần sa ngã, bản đệ tử và Cánh hào khí trỏ vào cờ 154 - 156 (NR Super 5 - 7 sao). Tạo cờ riêng 176 - 178 đúng khung hình cánh. Sửa thêm Diều rồng băng (đang dùng hình Rìu Sơn Tinh, nay cờ 179) và Cá Koi zombie (đang dùng hình rồng hồng).
- Bóng mờ:
  - Hiện ở ô cuối danh sách trang bị (sau ô Sách tuyệt kỹ). Bấm "Mặc" từ hành trang là vào ô này (trước đây có thể vào nhầm ô pet), bấm vào ô để tháo ra.
  - Đứng im không có hiệu ứng; chạy / bay mới có vệt kéo theo sau lưng, đúng hướng di chuyển (hiệu ứng 1201 - 1212). Dừng khoảng 0,75 giây thì tắt.
- Ván bay / thú cưỡi mới làm lỗi hành trang:
  - Phiên bản dữ liệu item (vsItem) tự tăng khi bảng vật phẩm đổi (lưu ở bảng data_version), lần chạy này tăng lên 26 để mọi client tải lại danh sách item. Trước đây phải sửa tay, quên tăng thì client giữ danh sách cũ và gặp vật phẩm mới (Kỳ Lân, Đại bàng đất sét nổ...) là lỗi hành trang.
  - Vật phẩm đã xóa khỏi item_template (thú cưỡi 2124 - 2127) còn trong hành trang / rương không còn làm lỗi tải nhân vật, được bỏ đi.
  - Nạp item_template theo thứ tự mã (ORDER BY id).
- Panel: thêm trang "Đeo lưng & thú cưỡi" (xem khung hình, vật phẩm dùng cờ nào, cảnh báo trùng khung / thiếu icon, sửa khung, gán cờ khác; kiểm tra ảnh thú cưỡi; xem phiên bản item và nút buộc client tải lại) và trang "Lệnh admin trong game".
- Admin trong game: menu "a" thêm "Công cụ admin": thông báo toàn server, tặng vàng / ngọc / hồng ngọc, hồi đầy HP KI, dịch chuyển map, danh sách online, đổi EXP server, nạp lại dữ liệu (cửa hàng, chỉ số, thưởng boss, hộp quà, sự kiện), khóa / mở khóa tài khoản theo tên (cả khi offline). Mọi thao tác ghi log [ADMIN].
- Sửa nút "Ban" trong game: trước đây ghi ban = 0 (không khóa thật), nay ghi ban = 1.

## Đợt 78
- APK DragonBoy249 sửa IP mở lên bị văng: chuỗi danh sách server mới ("NRO:...") làm sai thứ tự bảng chuỗi trong classes.dex, Android từ chối nạp. Giữ tên "Vũ trụ 1" để chuỗi nằm đúng chỗ, chuỗi thứ hai đệm số 0 ở tham số cuối; công cụ mod_apk.py kiểm tra thứ tự trước khi ký.
- Bóng mờ kiểu "bóng bước chân" (theo video): khi chạy / bay, cứ vài nhịp một vật (hoa hồng, bông tuyết, ngôi sao, ngọc rồng, lồng đèn) rơi xuống ngay chân, nằm yên trên mặt đất phía sau rồi nhỏ dần và biến mất; đứng im không có.
- Đeo lưng chưa có hình sau lưng nay có hoạt ảnh: Lưỡi hái (cờ 300 không tồn tại), Lồng đèn Thỏ trắng, Lồng đèn Tết, Bao lì xì, Bư tập tạ, Cờ cớt hồng / VIP, Yêu quái núi lãng lãng, Kẹo Noel, Cờ sao may mắn, Bóng sinh nhật NRO, Đuôi rắn xanh / rực lửa (cờ 180 - 192); Bạch tuộc Xanh cáu kỉnh dùng hình bạch tuộc xanh, Cánh thiên thần 3 (Đệ) dùng hình bản thường.
- Đeo lưng hiệu ứng (cờ 201 - 254, vd Thanh Long Yển Nguyệt đao): không vẽ thêm icon vật phẩm tĩnh sau lưng nữa (client vẽ bằng hiệu ứng), bỏ cảnh báo trên panel.
- Panel → Đeo lưng & thú cưỡi: thêm tab "Đeo lưng hiệu ứng" (xem trước động các hiệu ứng 201 - 254 khi đứng / chạy / bay, vật phẩm nào đang dùng) và nút "Chọn hiệu ứng" cho từng đeo lưng: bấm hiệu ứng là gán cho vật phẩm.
- Panel: thư viện hình động dùng chung, bấm để chọn:
  - Đeo lưng & thú cưỡi: "Chọn hình" cho đeo lưng (mọi cờ, khung chạy vòng) và cho thú cưỡi (ảnh mount lớp sau / trước, đổi part + bảng thú cưỡi ngay).
  - Thẻ radar: chọn aura từng cấp Lv.1 / 2 / 3 (bảng radar_aura, ưu tiên hơn aura mặc định trong code; có "Dùng mặc định" / "Không có aura").
  - Danh hiệu: "Xem hiệu ứng động" (danh hiệu trên đầu nhân vật). Chỉ xem, vì mã hiệu ứng cũng là mã danh hiệu người chơi đang sở hữu.
  - Hiệu ứng & aura: tab "Aura động".

## Đợt 79
- Bóng mờ làm lại đúng kiểu "chạy để lại bóng rồi mờ dần": trước đây hiệu ứng gắn theo người nên vật chạy theo nhân vật và đứng lại là tắt hết. Giờ server gửi lệnh 113 (hiệu ứng cố định trên map) tại các điểm nhân vật đi qua, cách nhau 30 px: vật nằm yên tại chỗ khoảng 1,5 giây, nhỏ dần rồi biến mất; điểm đi qua lâu hơn dùng bản đã mờ hơn (hiệu ứng 1221 - 1244, bỏ 1201 - 1212). Đứng im không rơi thêm.
- Sửa lệnh hiệu ứng trên map (113): mã hiệu ứng ghi 1 byte trong khi client đọc 2 byte làm lệch tọa độ (hiệu ứng bẫy map, kỹ năng đặt hiệu ứng trên map).

## Đợt 80
- Vào game không thấy quái (client long: DragonBoy249, Unity 2.4.7, J2ME 2.4.x): gói dữ liệu quái (lệnh 11) gửi mã quái 1 byte trong khi client đọc 2 byte, client đọc lệch nên không dựng được quái. Nay gửi 2 byte cho client long, client cũ vẫn 1 byte.
- Tăng tốc tải khi vào game: file dữ liệu gửi cho client (icon, quái, hiệu ứng, map, ảnh theo tên) giữ trong bộ nhớ đệm (tối đa 192 MB, file sửa trên đĩa thì tự đọc lại), không đọc đĩa mỗi lần; đọc file đủ toàn bộ (trước đây đọc một lần có thể thiếu).
- Đứa bé (#78, nhiệm vụ phi thuyền) cõng sau lưng: cờ 193 dùng icon 736, hết cảnh báo trên panel.

## Đợt 81
- Bảng kỹ năng đệ tử: đệ thường (săn Broly) không mở được kỹ năng 5 nên bỏ hẳn ô "Không thể mở kỹ năng này", chỉ hiện 4 ô; đệ VIP (Uub, Kid Beer, Jiren) vẫn 5 ô ("Cần đạt sức mạnh 40tỷ để mở").
- Cửa hàng Đổi thưởng của Quy Lão trừ điểm sự kiện nhưng giá hiện kèm icon đồng vàng: chuyển sang kiểu cửa hàng có icon riêng, giá hiện kèm icon ngôi sao (điểm sự kiện).

## Đợt 82
- Rađa trống (client DragonBoy249 / J2ME / Unity): dòng chỉ số thẻ gửi (byte mã, short giá trị) trong khi client số lớn đọc (short, int), client đọc lệch cả gói nên không hiện thẻ nào. Nay ghi theo từng loại client (Message.writeItemOption).
- Bỏ bảng "Thẻ ... đạt Lv.1 / Bấm nút Sử dụng..." bắt bấm OK: chỉ hiện dòng chữ nhỏ "Thẻ ... đạt Lv.N".
- Bóng mờ: vật hiện ngang lưng nhân vật (không ở chân), mờ dần mượt (8 mức nhỏ dần + trong dần, bay lên rất nhẹ), điểm cách nhau 22 px, 8 bản theo thời gian đi qua nên vệt liền mạch không khựng (hiệu ứng 1221 - 1268).
- Menu game (Chức năng → Mini game / Lý Tiểu Nương): thêm "Điểm Quy Lão" (điểm sự kiện đổi thưởng + điểm đua top tặng ngọc rồng, nút "Đổi thưởng" mở thẳng cửa hàng Quy Lão). Menu game mở được ở mọi map kể cả khi không đặt NPC Lý Tiểu Nương trên map nào (trước đây không mở được).

## Đợt 83
- Bóng mờ về lại dưới chân (đáy vật chạm đất), mượt hơn: điểm cách nhau 16 px, 12 bản theo thời gian đi qua, 10 mức nhỏ dần + trong dần; bỏ chấm lẻ cạnh bông tuyết làm vật lơ lửng (hiệu ứng 1221 - 1292).
- Lên cấp thẻ radar: bỏ cả dòng thông báo.
- NroRepoDownloader 1.1: nhớ mã hash từng file trong .nro_manifest.json (file trên máy không đổi thì khỏi tính lại, kiểm tra gần như tức thì); kiểm tra song song; chỉ tải file mới / đã đổi, báo rõ bao nhiêu file mới và bao nhiêu file đã đổi; chỉ tải file zip cả nhánh khi máy gần như chưa có gì (trước đây thiếu hơn 3000 file là tải lại cả zip); tham số -force để tính lại mã từ đầu.

## Đợt 84
- Giảm RAM cho máy 2 GB: dữ liệu thật của server chỉ khoảng 40 - 60 MB, trước đây chạy không giới hạn nên Java giữ heap tới ~420 MB và không trả lại. run.bat / run_vps_yeu.* giờ đặt RAM tối đa (mặc định 448m / 384m, sửa RAM_MAX), G1 tự trả RAM thừa cho máy khi rảnh (G1PeriodicGCInterval), giới hạn metaspace / code cache / stack luồng. Đo thử: ~420 MB còn ~180 MB.
- Bộ nhớ đệm file (Đợt 80) giảm còn tối đa 48 MB (1/10 RAM Java), không giữ file > 512 KB.
- Menu admin (gõ "a"): dòng RAM tách "Máy" (RAM cả máy, gồm Windows / MySQL) và "Server" (dữ liệu game / phần Java đang giữ / tối đa) để biết server dùng bao nhiêu thật.
- Công cụ admin: thêm "Tặng điểm Quy Lão" (tên, điểm sự kiện đổi thưởng, điểm đua top ngọc rồng; nhập số âm để trừ, không cho âm).

## Đợt 85
- Dọn NPC không hợp bản đồ: bỏ Bò Mộng trong 3 nhà (Gôhan / Moori / Broly; vẫn còn ở Rừng Karin, Siêu Thị). Sự kiện không thả thêm Chi Chi, Santa, Bà Hạt Mít ra các làng nữa (đã có sẵn ở Đảo Kamê, Đảo Guru, Vách núi đen, các vách núi).
- Bật / tắt sự kiện tự ý: bật tay / tắt tay / tự động giờ lưu vào database (bảng season_event_force), khởi động lại server vẫn giữ. Menu admin trong game ("a" → Công cụ admin → "Bật / tắt sự kiện") hiện danh sách sự kiện, trạng thái và đổi theo mã; panel → Sự kiện vẫn dùng được.
- Sự kiện mới:
  - Ngũ Hành Sơn (12, tự chạy 1/5 - 26/5): quái rơi Quả Hồng Đào (150/ngày); boss mới Tề Thiên Đại Thánh (3 con, đồi núi 3 hành tinh, nghỉ 15 phút) rơi Vòng Kim Cô + Quả Hồng Đào Chín; Chi Chi nhóm "Tây Du" đổi Như Ý Kim Cô Bổng, Cửu Xỉ Đinh Ba, Nguyệt Nha Sản, Cửu Hoàn Thiên Tích Trượng, CT Urôn Trư Bát Giới, Bồ cào 9 răng, Quạt ba tiêu (có tỉ lệ ra vĩnh viễn); đua top Ngũ Hành Sơn (top 1 CT Trư Bát Giới + Kim Cô Bổng vĩnh viễn).
  - Chỉ bật tay: Mưa vàng (13, quái rơi thỏi vàng, 20/ngày), Lễ hội Ngọc Rồng (14, ngọc rồng 4 - 7 sao, 3 viên mỗi loại / ngày), Đá Ngũ Sắc (15, đá nâng cấp 5 loại, 30 viên mỗi loại / ngày).
- Panel → Boss: hiện cả boss sự kiện (Halloween, Trung Thu, Ngũ Hành Sơn, Giáng sinh, Hùng Vương, Tết).

## Đợt 86
- Ngũ Hành Sơn làm lại theo bản chính thức (video), bỏ boss Tề Thiên Đại Thánh:
  - Trong sự kiện, Đường Tăng xuất hiện ở Làng Aru / Làng Mori / Làng Kakarot: "Đồng ý" đưa vào bản đồ Ngũ Hành Sơn (122 - 124, có sẵn Đường Tăng và Ngộ Không bị phong ấn), trong Ngũ Hành Sơn bấm "Về làng" để về nhà.
  - Quái ở Ngũ Hành Sơn rơi Quả Hồng Đào (300/ngày); Chi Chi bán Quả Hồng Đào (1 triệu vàng) và Quả Hồng Đào Chín (5 ngọc).
  - Ngộ Không: "Tặng quả Hồng Đào" (1 điểm công đức / quả), "Tặng quả Hồng Đào Chín" (5 điểm / quả). Điểm công đức lưu ở player_extra.cong_duc.
  - Đường Tăng "Nhận thưởng": 500 cộng 7 ngày cải trang đang dùng, 600 cộng 9 ngày cải trang đệ tử, 700 CT Bát Giới (Đệ), 1.000 CT Tôn Ngộ Không (Đệ), 1.300 CT Sa Tăng (Đệ), 800 Yêu quái núi Lãng Lãng (30 ngày).
  - 3 cải trang mới chỉ dành cho đệ tử (2128 - 2130), người chơi không mặc được.
- Chỉ số tạm (sửa trên panel khi có chỉ số thật): CT Bát Giới / Ngộ Không / Sa Tăng (Đệ), Như Ý Kim Cô Bổng, Cửu Xỉ Đinh Ba, Nguyệt Nha Sản, Cửu Hoàn Thiên Tích Trượng, Quạt ba tiêu, Bồ cào 9 răng.

## Đợt 87
- Cổng game chuyển sang Netty (thư viện Netty 4.1.114 trong lib/, mã SHA-1 khớp Maven Central): vài luồng mạng phục vụ mọi kết nối thay vì 2 luồng / người chơi (kiểu cũ dễ sập khi bị mở hàng nghìn kết nối rác). Gói tin mỗi phiên vẫn xử lý tuần tự như cũ. Muốn quay về kiểu cũ: `server.netty=false` trong Config.properties.
- Chống DDoS tầng ứng dụng (AntiDdos): giới hạn tổng kết nối (3000), kết nối / IP, kết nối mới / IP trong 10 giây (20), phải bắt tay trong 10 giây, gói tin tối đa 16 KB, tối đa 120 gói / giây mỗi kết nối, chưa vào game mà im lặng 120 giây thì ngắt, máy khách không nhận dữ liệu (dồn > 32 MB) thì ngắt. Vi phạm bị chặn IP 2 phút, tái phạm gấp đôi (tối đa 1 ngày). Chỉnh bằng server.ddos.maxconn / maxperip / newconn10s / msgpersec. Menu admin hiện số kết nối, IP đang bị chặn.
  - Tấn công băng thông lớn (UDP / SYN flood vài Gbps) phải chặn ở nhà mạng / VPS (tường lửa nhà cung cấp, Cloudflare Spectrum...), phần mềm trên máy chủ không chặn được lưu lượng chưa tới máy.
- Chống kéo res (ResGuard): tool kéo res vẫn nhận đủ file nhưng mọi ảnh là ảnh cùng kích thước ghi "Good, but not today." (icon, ảnh theo tên, nền vật phẩm, hiệu ứng, ảnh trong gói res; dữ liệu quái không gửi). Bị coi là tool khi xin ảnh lúc chưa đăng nhập tài khoản, xin quá 900 ảnh trong 2 phút, quét icon theo dãy số liên tiếp (150 mã), hoặc 1 IP tải gói res của từ 2 cỡ màn hình trở lên trong 6 giờ.

## Đợt 88
- Ngũ Hành Sơn theo luật mới, dùng vật phẩm có sẵn trong game (không tạo item mới):
  - Tặng Quả Hồng Đào (541) cho Ngộ Không: mỗi quả nhận ngẫu nhiên 1 chữ Giải / Khai / Phong / Ấn (537 - 540), Quả Hồng Đào Chín (542): 3 chữ. Tối đa 99 quả mỗi lần bấm.
  - Đủ 10 chữ mỗi loại, gặp Đường Tăng bấm "Đổi CT Tôn Ngộ Không" nhận Cải trang Tôn Ngộ Không theo hành tinh (544 Trái Đất / 545 Namếc / 546 Xayda).
  - Chi Chi bán Vòng Kim Cô (543) giá 10 ngọc. Mặc CT Tôn Ngộ Không + có Vòng Kim Cô trong hành trang, đánh quái ở Ngũ Hành Sơn (122 - 124) được +1 công đức / con (tối đa 500 / ngày).
  - Nhiệm vụ hộ tống ở Đường Tăng: đi qua 3 vùng Ngũ Hành Sơn rồi quay lại gặp Ngộ Không trong 15 phút, thưởng 20 - 40 công đức (tối đa 5 lần / ngày).
  - Cải trang sự kiện (CT Tôn Ngộ Không 544 - 546, CT đệ 547 / 548 / Sa Tăng 2130): chỉ số ngẫu nhiên sức đánh 15 - 20%, HP / KI 50 - 100%, tiềm năng 30 - 100%, vàng 70 - 130%, tốc độ chạy 50 - 120%, 20% có "Không ảnh hưởng bởi cái lạnh", hạn 5 - 15 ngày, không bao giờ vĩnh viễn. Không mặc được trong Ngọc Rồng Sao Đen (đang mặc thì tự cất vào hành trang / rương đồ khi vào, đầy cả hai thì đưa về nhà).
- Chống kéo res siết chặt hơn: bỏ giới hạn "chỉ giữ tới hết phiên" - tài khoản bị đánh dấu lưu vào bảng res_guard_flag, nhận ảnh giả 7 ngày kể cả đăng nhập lại (gỡ: `delete from res_guard_flag where account_id = ...`). Thêm luật: xin quá 200 ảnh khi chưa vào nhân vật, xin quá 60 mã ảnh không tồn tại (dò mã), tài khoản quá 6.000 ảnh / ngày, IP quá 12.000 ảnh / ngày, tải gói res quá 8 lần / ngày / IP. Tài khoản admin không bị giới hạn.
- Chống DDoS chặn nhầm chính IP người chơi / admin ("chặn ... 2 phút: không bắt tay trong 10 giây"): kết nối chậm gửi gói bắt tay (mạng điện thoại yếu, client mở sẵn kết nối, nhiều máy chung IP) giờ chỉ bị ngắt kết nối đó; chỉ chặn IP khi 1 IP có từ 10 kết nối như vậy trong 1 phút (server.ddos.strikes). IP đã đăng nhập thành công được tin cậy 24 giờ: không bao giờ bị chặn cả IP (vi phạm chỉ ngắt đúng kết nối đó), giới hạn kết nối / IP nới gấp 4; đăng nhập thành công cũng gỡ chặn IP đó. Thêm server.ddos.whitelist trong Config.properties (IP không bao giờ bị chặn, cách nhau dấu phẩy).

## Đợt 89
- Sự kiện mới "Quán phở Anh 2" (id 16, mặc định tắt, bật trên web panel mục Sự kiện): đánh quái nhặt Bột gạo (120 / ngày), Thịt tươi (80 / ngày), Cục xương (50 / ngày), mang tới Chi Chi (nút "Quán phở Anh 2") nấu Tô phở tái nhiều hành (10 bột + 5 thịt + 3 xương + 5 triệu vàng), Tô phở tái bò viên (15 + 10 + 5 + 10 triệu vàng), Tô phở nạm 2 quẩy (20 + 15 + 10 + 10 ngọc). Tô phở là vật phẩm có sẵn: ăn vào đổi chiêu 2 / 3 / 4 cho đệ tử. Mỗi tô được 1 / 2 / 3 điểm đua top Quán phở; quà top: top 1 20 tô nạm 2 quẩy, top 2 - 3 10 tô nạm, top 4 - 10 10 tô bò viên, top 11 - 100 5 tô tái. Công thức, tỉ lệ rơi, quà top sửa được trên panel.
- Sao Pha Lê 10 thành sự kiện riêng (id 18) thay cho ngày cố định trong code: tự chạy 31/10 - 20/11 hằng năm, admin bật / tắt / tự động trên web panel.
- Đua top tặng bộ ngọc rồng 1 - 7 sao cho Quy Lão tách khỏi Trung Thu thành sự kiện riêng (id 17): tự chạy cùng lịch Trung Thu, admin bật / tắt / tự động trên web panel; tắt thì Quy Lão ẩn nút "Đua top ngọc rồng" (điểm đã có vẫn giữ, chốt top bằng lệnh chottopql như cũ).
- Tab cửa hàng sự kiện hiện nguyên chữ "Shop<>sự kiện" / "Đổi<>thưởng": sửa thành xuống dòng đúng.
- Ngũ Hành Sơn đủ 3 vùng: map 122 / 124 / 123 đặt tên Ngũ Hành Sơn 1 / 2 / 3 (cả tên cổng dịch chuyển). Đường Tăng ở làng có 3 nút chọn thẳng vùng 1 / 2 / 3, trong map vẫn đi bộ qua cổng 1 <-> 2 <-> 3. Nhiệm vụ hộ tống: đi qua đủ Ngũ Hành Sơn 2 và 3 (thứ tự nào cũng được) rồi về gặp Ngộ Không ở Ngũ Hành Sơn 1.
- Yêu quái núi Lãng Lãng (1988): chỉ số mới sức đánh 21%, HP 17%, KI 17%, tiềm năng sức mạnh ngẫu nhiên 50 - 120% (áp cho món nhận mới: đổi công đức ở Đường Tăng, Sơn Tinh / Thủy Tinh rơi, admin tặng).

## Đợt 90
- **Chống DDoS chặn nhầm chính mình (lần 2):** mọi lỗi của 1 kết nối (gói tin lớn, gửi dồn nhiều gói khi mạng lag, chậm bắt tay, sai giao thức) giờ chỉ ngắt kết nối đó và tính 1 "lỗi". Chỉ chặn cả IP khi 1 IP có từ 30 lỗi trong 1 phút (server.ddos.strikes) hoặc mở quá 60 kết nối / 10 giây. Nới giới hạn: 20 kết nối / IP, 300 gói / giây, gói tối đa 64 KB. Mạng LAN (192.168.x, 10.x, 172.16 - 31.x) coi như máy chủ, không bao giờ bị chặn. IP đã đăng nhập vẫn được tin cậy 24 giờ. Thêm `server.ddos.ban=false` để tắt hẳn chặn IP, nút "🛡️ Gỡ chặn IP" trên web panel, lịch sử chặn ghi vào logs/ddos.log (gửi file này nếu còn bị chặn nhầm).
- **Túi mù Halloween / hộp quà / capsule mở ra quà bị tách lẻ:** các vật phẩm trong bảng item_box_reward (Túi mù Halloween, Kẹo mù, Hòm / Thiệp Halloween, Hộp quà 20/10, 20/11, Lì xì, Hộp hào khí...) giờ gộp chung 1 ô và không có hạn sử dụng (hạn khác nhau mỗi ngày làm chúng không gộp được). Hộp cũ đang có hạn trong hành trang tự gộp vào khi nhận thêm hộp cùng loại.
- **Vật phẩm bấm "Sử dụng" không có phản hồi** (dò tự động 260 vật phẩm bán ở shop / phần thưởng / hộp quà):
  - Gói 30 đậu thần cấp 1 - 9: nhận 30 hạt đậu thần cấp tương ứng.
  - Capsule hồng, Capsule Trung Thu: mở ra quà (vàng, ngọc, hồng ngọc, thỏi vàng, đá bảo vệ, đá nâng cấp / Hộp bánh Trung Thu 2026, Bóng mờ trung thu...). Nội dung sửa được trên panel (bảng item_box_reward).
  - Bánh tét, Bánh chưng, kẹo / súp / hamburger Halloween, Mì thanh long, Cơm gà quay, Gà tây nướng, Bánh sinh nhật NRO, Chai Cuke: ăn được (+10% sức đánh như thức ăn).
  - Pet cậu vàng, Hộp quà Goku Day VIP 2025 bị gán loại 75 (không dùng được): về loại 27 như DataNRO.
  - Vật phẩm chỉ là nguyên liệu (Quả Hồng Đào, Cápsule Vỡ, Bánh trung thu hạt sen...): bấm dùng báo "là nguyên liệu sự kiện, mang tới <NPC> để đổi <quà>" hoặc công dụng của nó, thay vì im lặng.
- **Tên / icon chuẩn theo DataNRO:** sửa icon Đổi đệ tử, Phá cỗ trung thu; "Capsule vỡ" (2111) đổi tên / icon thành Cápsule Vỡ chuẩn; 749 mô tả "VPSK" / bị cắt ngắn thay bằng mô tả DataNRO (file sql/dot89_datanro.sql, chạy 1 lần).
- **Shop sự kiện mất dòng hạn sử dụng / vĩnh viễn:** mỗi món hiện "Hạn sử dụng X ngày", "Hạn sử dụng hoặc vĩnh viễn" (có tỉ lệ vĩnh viễn) hoặc "Vĩnh viễn".
- **Danh hiệu:** Đón Xuân có chỉ số như bản chính thức (+50% TN SM, +25% TN SM đệ tử khi sư phụ mặc, +5% vàng rơi, SĐ 11%, chí mạng 5%, 30 ngày); vật phẩm Phá cỗ trung thu / Phá cỗ trung thu VIP / Đón Xuân hiện đủ chỉ số.
- **CT Android 21 Evil gây lỗi hành trang:** thiếu ảnh đại diện (head_avatar). Bổ sung ảnh đại diện cho 13 cải trang còn thiếu (Android 21 Evil / Thân Thiện, Bunma Rider, Kochiro, Musashi, Ác Ma Pico, Janemba, Trâu Nâu, Bản Cô Nương, Broly, Đặng Văn Chiến, Kirin chú cuội).
- **Shop đổi điểm Quy Lão:** giá hiện kèm icon đồng xu NRO như bản chính thức (trước là ngôi sao).
- **Đua top kết thúc:** Chi Chi vẫn hiện mục đua top đó trong 7 ngày, nút "Xem điểm" đổi thành "Nhận quà đua top"; Top 100 vẫn xem được (lấy bảng xếp hạng lúc chốt).

## Đợt 91
- **Dùng Mảnh Khỉ Oozaru làm rađa nhảy lung tung / trống:** mỗi mảnh dùng server gửi lại cả bảng rađa (vì Thẻ Oozaru đổi hình theo cấp), client dựng lại rađa nên nhảy về thẻ đầu (Thẻ Quỷ đất) hoặc hiện trống. Giờ chỉ gửi lại cả bảng khi thẻ lên cấp (đúng lúc đổi hình), các mảnh khác chỉ cập nhật số mảnh của thẻ.
- **Rađa dùng cùng lúc tối đa 5 thẻ** (trước chỉ 1, phải tắt thẻ này mới bật được thẻ khác). Chỉ số "Sử dụng Lv.x" của từng thẻ đang bật đều cộng; aura lấy theo thẻ mạnh nhất.
- **Nhận quà đua top như bản chính thức (video):** Chi Chi → chọn đua top → 3 nút "Top 100", "Xem điểm", "Nhận thưởng Sự kiện Đua Top" (cả khi đang đua lẫn sau khi kết thúc, giữ 7 ngày). "Nhận thưởng" mở bảng "N Vật phẩm": mỗi món ghi "Cách nhận: Đua Top nhận" và "TOP #hạng tên đua top (xSL)", có nút Nhận / Xoá / Nhận tất (vàng, ngọc, hồng ngọc cũng là 1 món). Không còn tự phát quà khi đăng nhập / khi chốt top; đăng nhập chỉ nhắc ra Chi Chi nhận. "Xem điểm" sau khi chốt hiện hạng / điểm lúc chốt.

## Đợt 92
- **Bấm "Sử dụng" mảnh thẻ (Mảnh Khỉ Oozaru...) tự bật bảng rađa:** server không gửi lại cả bảng rađa khi dùng mảnh nữa (client nhận gói đó là mở rađa và nhảy về thẻ đầu); hình thẻ theo cấp cập nhật khi tự mở rađa.
- **Hộp / capsule / rương bấm dùng không ra gì:** dò tự động ~150 hộp, thêm quà cho 76 hộp (file sql/dot92_boxes.sql, chỉ thêm cho hộp chưa có quà, sửa tiếp trên panel): Capsule Bạc / Vàng / 1 - 3 sao / quà tặng / Squid Game / SEA games / World Cup, Rương Bạc / Vàng / Siêu Hạng / Rồng Thần (mảnh Rồng thần Namếc + ngọc rồng) / Mảnh Thiên Sứ / cải trang Hải Tặc / sao pha lê, các Hộp quà Tết / 20-10 / FA / Black Friday / Cađíc / tháng 9 / thường / cao cấp / Trung Thu, Hộp mù Pet, Hộp Pet Tết, Hộp Nón Tết, Capsule cải trang VIP (vĩnh viễn) / HSD, Capsule Trang Sức VIP, Hộp nâng cấp đồ thiên sứ, Hộp hoa hồng, Túi ngọc rồng băng, Hộp quà thiếu nhi, Rương mùa hè, Hộp quà tháng 9...
  - Rương áo / quần / găng / giày / rađa: 1 món đồ thường ngẫu nhiên đúng hành tinh; Rương bí kíp tuyệt kỹ: 1 sách kỹ năng đúng hành tinh; Hộp trang bị Thần: 1 món đồ Thần Linh đúng hành tinh.
  - Quà theo hành tinh (Nón Chuột / Trâu may mắn, Nón mèo...) tự đổi sang bản đúng hành tinh của người mở.
- **Tên item không dấu, thiếu dòng trên client 2.4.x (J2ME):** client này nhận cả danh sách ~2100 item trong 1 gói 64 KB nên không đủ chỗ cho dấu của mọi tên. Giờ ưu tiên giữ dấu cho quà đổi sự kiện / đua top (toàn bộ), item bán trong shop (611 / 655), rồi quà trong hộp; item cũ không còn dùng mới bị bỏ dấu ("Cai trang" rút thành "CT"). Phiên bản dữ liệu item tăng để client tải lại. Thêm dòng "Dành cho đệ tử 2" cho Cánh thiên thần sa ngã (Đệ), Cánh thiên thần 3 (Đệ), Bư tập tạ (client 2.4.x không nhận mô tả item).
  - Capsule 1 món kích hoạt: 1 món set kích hoạt ngẫu nhiên đúng hành tinh. Hộp quà Set kích hoạt / 3 sao / 5 sao: đủ 5 món (áo, quần, găng, giày, rađa) cùng 1 set kích hoạt, bản 3 / 5 sao có sẵn 3 / 5 lỗ sao pha lê.
- Hộp Ngọc Rồng Bí đổi icon sang 16895 (hộp bí ẩn), trước dùng trùng icon Hộp ngọc rồng xanh. Rương Rồng Thần / VIP có thêm pet hình rồng (Pet rồng Pikachu thanh long, Pet rồng con thần tài, Pet Rồng xương, Pet Rồng Xanh, Rồng nhí 2 - 7 sao) và ván bay / thú cưỡi hình rồng (Rồng PiLong, Cá chép rồng, Rồng Thiêng, Ván bay Rồng Thiêng VIP, rồng Băng, rồng Đen, rồng Vô Cực, Ván Rồng 7 sao hiếm), hạn 7 / 15 / 30 ngày, tỉ lệ vĩnh viễn 2% (VIP 10%).
- **Đổi điểm Quy Lão như bản chính thức:** trang bị / pet / ván bay / cải trang đổi bằng điểm sự kiện trước luôn vĩnh viễn (shop hiện "Vĩnh viễn"), giờ là "Hạn sử dụng hoặc vĩnh viễn" thật sự: hạn 30 ngày, 10% ra vĩnh viễn (chỉnh từng món trên panel: reward_days / perm_rate). Shop sự kiện và bảng quà đua top không còn hiện dòng "Vĩnh viễn" tự chế; món vĩnh viễn không hiện dòng hạn như bản chính thức.
- **Thẻ rađa theo bản chính thức:** Đội trưởng Vàng: Mở khóa SĐ +1%, Sử dụng Lv.1 SĐ +2%, Lv.2 SĐ +3%. Rồng thần Namếc: Mở khóa HP +1%, Lv.1 chí mạng +1%, Lv.2 chí mạng +2%. Oozaru: Mở khóa chí mạng +1%, Lv.1 chí mạng +4%, Lv.2 SĐ +5%, Lv.3 HP +10%, KI +5%, giảm 3% sát thương. Dòng "Sử dụng Lv.k" giờ có tác dụng đúng khi bật thẻ ở Lv.k (trước lệch 1 cấp) và chỉ số luôn lấy theo bảng rađa hiện tại (sửa trên panel là có tác dụng).
- **Bật nhiều thẻ rađa:** thẻ bật sau cùng được ưu tiên hiện aura (vd đang bật Đội trưởng Vàng, bật thêm Rồng thần Namếc thì hiện Rồng thần); vừa vào game thì ưu tiên thẻ số lớn hơn.
- **Bộ sao may mắn như bản chính thức:** Pet Mèo thần tài, Ván bay sao băng, Bóng mờ sao may mắn dùng dòng "+#% vàng rơi" (option 268, tác dụng như vàng từ quái); Ván bay sao băng bỏ dòng "Dùng để bay và phục hồi KI".

## Đợt 93
- **Web panel → Người chơi → mở 1 nhân vật:** thêm
  - sửa chỉ số gốc: sức mạnh, tiềm năng, HP / KI / sức đánh / giáp / chí mạng gốc, thể lực, giới hạn sức mạnh;
  - sửa nhiệm vụ: chọn nhiệm vụ, bước, số đã làm (danh sách lấy từ bảng nhiệm vụ của server);
  - đổi tên nhân vật (kiểm tra trùng tên);
  - nút ✕ xoá từng vật phẩm ở Đang mặc / Hành trang / Rương;
  - xoá nhân vật (phải gõ XOA để xác nhận; đang online thì kick, đợi lưu xong mới xoá; tài khoản giữ lại).
  Người chơi đang online được sửa trực tiếp và lưu ngay, offline thì sửa trong database.
- **Bot cho đỡ trống server (web panel → Bot):** luôn giữ đủ số bot đặt trên panel (mặc định 15, 0 = tắt), vào / ra dần. Mỗi bot có tên giống người chơi, hành tinh và cải trang ngẫu nhiên, lưu tiến độ (bảng bot_profile) nên sức mạnh tăng dần qua các lần khởi động. Bot luyện tập đánh quái map hợp sức mạnh, nhặt đồ, săn boss, săn đệ (ưu tiên Broly), cộng điểm đua top sự kiện: hiện trong Top 100 nhưng chốt top bỏ qua bot nên không chiếm quà của người chơi thật. Bỏ các câu chat chửi bậy của bot cũ, bot chat câu bình thường thỉnh thoảng.
- **Log lỗi bot:** lỗi của từng bot ghi vào logs/bot.log (tên bot, đang làm gì, map nào, chỗ lỗi), xem nhanh 50 lỗi gần nhất trên trang Bot của panel; lỗi 1 bot không làm dừng bot khác, bot lỗi liên tục tự thoát rồi vào lại. Sửa lỗi khi bot nhặt vàng (không có kết nối) và đánh quái ở map thiếu dữ liệu ô gạch.
- **Boss không dùng chiêu khống chế:** bỏ thôi miên, dịch chuyển tức thời, trói, socola, thái dương hạ san, ma phong ba khỏi mọi boss; bỏ hoá đá / biến kẹo của Mabư, Drabura, Cadic, Goku (sự kiện Mabư).
- **SSJ Broly HP 15 tỷ.** Sửa lỗi HP tối đa bị ép về số int (> 2,1 tỷ bị cắt sai), gửi client vẫn tự xử lý số lớn.
- **Dr. Myuu và boss Baby:** Dr. Myuu xuất hiện ngẫu nhiên ở 1 bản đồ thường (cứ 30 - 45 phút đổi chỗ, báo kênh thế giới), không xuất hiện ở Tương lai, hành tinh Cold, hành tinh ngục tù, hành tinh thực vật, nhà, phó bản và các map đặc biệt. Nói chuyện với Dr. Myuu → Đồng ý để vào Phòng thí nghiệm Myuu (map 166); boss Baby giờ xuất hiện trong phòng thí nghiệm (trước ở Làng Kakarot). Trong phòng thí nghiệm có Dr. Myuu để về nhà (map không có lối ra).
- **Bot thêm hoạt động:** vào Ngọc Rồng Sao Đen lúc mở (cắm cờ ngẫu nhiên, đánh quái, người chơi đánh được bot; bot không nhặt ngọc rồng sao đen / đồ trong NRSD), đi doanh trại / Đại hội võ thuật (rời map 5 - 10 phút, về thì mạnh hơn và chat kể lại; 2 nơi này là phó bản / giải đấu riêng nên bot không vào thật), PK với bot khác ~3 phút (bật PK, chỉ đánh bot, không tấn công người chơi thật), đập đồ / úp vàng (chat + tăng sức mạnh), đem đồ thường lên ký gửi (sao pha lê, đá nâng cấp, mảnh Cápsule vỡ, thỏi vàng; tối đa 20 món của bot cùng lúc, món đã bán tự gỡ), đua top kịch liệt: mỗi bot có sức đua 50% - 140% điểm của người chơi thật đứng đầu và cộng dần về mức đó (vài bot vượt cả người đứng đầu) nhưng vẫn không nhận quà.
- Sửa boss Ăn Trộm (và boss nào chỉ có chiêu khống chế) bị lỗi khi bị đánh sau khi bỏ chiêu khống chế: cho 1 chiêu đánh thường (lỗi do log bot phát hiện).

## Đợt 94
- Drabura và Mabư được giữ lại chiêu khống chế (hoá đá, biến kẹo); các boss khác vẫn bỏ.
- **Mô tả vật phẩm trên client J2ME (Dragonboy247 v7.0):** ngoài gói danh sách item rút gọn (1 gói 64 KB: không mô tả, một phần tên không dấu), server gửi thêm gói lớn lệnh 12 (độ dài 3 byte, như bản chính thức) có đủ tên có dấu và mô tả. Client hiểu lệnh 12 sẽ thay danh sách bằng bản đầy đủ; client không hiểu thì bỏ qua, giữ bản rút gọn.
- **Dòng "5 món ..." của bộ đồ:** chữ màu đen khi chưa mặc đủ, xanh khi mặc đủ (đếm áo, quần, găng, giày, rađa có cùng dòng; dòng "[2] / [4] / [5]" theo đúng số món ghi trong ngoặc). Cập nhật mỗi khi gửi trang bị / hành trang / rương.
- **Chỉ số cờ:** Pháo hoa NRO thêm chí mạng 10 - 20%, sức đánh chí mạng 10 - 20%; Đeo lưng bông tuyết thêm giảm sát thương 10 - 15%, né đòn 20 - 25%, không ảnh hưởng bởi cái lạnh (ngẫu nhiên trong khoảng khi nhận món mới).
- **Mở hộp quà / capsule:** bỏ dòng thông báo "Mở ... nhận được ...", chỉ còn hiệu ứng mở hộp hiện món nhận được (cả Capsule 1 món kích hoạt, Hộp quà Set kích hoạt).
- **Bóng mờ:** điểm dày hơn (12 px), luôn có 1 điểm ngay dưới chân nên vệt bám sát người chơi, bớt khựng khi chạy nhanh.

## Đợt 95
- **Bot là tài khoản thật do admin chọn:** panel → Người chơi → nút "🤖 Đặt làm bot" (hoặc trang Bot → thêm theo tên / id). Khi chủ tài khoản không online, server nạp chính nhân vật đó vào game và cho tự chơi: đánh quái theo sức mạnh, săn boss, săn đệ, vào NRSD, PK. Bot dùng đúng đồ đang mặc, hành trang, vàng ngọc của nhân vật và lưu lại vào nhân vật như người chơi thật.
- Bot tài khoản không được cộng sức mạnh / điểm đua top / đồ ký gửi "ảo" như bot giả lập: chỉ có những gì tự đánh, tự nhặt được. Nhận thưởng boss, đua top như người chơi thật.
- **NRSD:** bot tài khoản nhặt ngọc rồng sao đen và thủ ngọc (đánh người chơi khác cờ ở gần), không phân biệt người thật hay bot.
- Chủ tài khoản đăng nhập: bot thoát ngay, lưu nhân vật rồi mới nạp cho chủ. Chủ thoát game: sau khoảng 30 giây bot vào lại.
- Panel → Bot: bảng tài khoản bot (trạng thái, đang làm gì, map), nút "Xem hành trang" (đồ đang mặc, hành trang, rương: lấy dữ liệu trực tiếp khi bot đang chơi), "Bỏ bot".
- Bot giả lập mặc định 0 con (chỉ bật khi admin đặt số lượng trên panel).
- Sửa chọn map luyện tập theo sức mạnh của bot: trước đây ngưỡng sức mạnh bị trùng nên bot từ 100 triệu trở lên phần lớn đứng ở Nhà Gôhan (không có quái); nay < 2 tỷ đi map Fide / Nappa, < 40 tỷ đi map tương lai, trên 40 tỷ đi map Cold.
- Bot tài khoản chết 3 lần trong 5 phút (map Cold / tương lai bị trừ sức mạnh khi chết như người thật) thì tự chuyển xuống vùng map dễ hơn.

## Đợt 96
- **Tài khoản bot tách biệt với người chơi:** panel → Bot → "Tạo bot" (tên, hành tinh, sức mạnh / nhiệm vụ ban đầu, số lượng). Mỗi bot là 1 tài khoản + nhân vật riêng với mật khẩu ngẫu nhiên; đăng nhập bằng tài khoản bot bị từ chối. Nút Bật / Tắt / Xoá (bot đang làm bang chủ thì không xoá được, bot thành viên bị xoá sẽ rời bang). Không còn kiểu đặt nhân vật của người chơi làm bot.
- **Bang hội:** bot đủ nhiệm vụ vào bang thì xin vào bang có bang chủ đang online (bang của bot được duyệt ngay, bang của người chơi do bang chủ duyệt), không có thì tự lập bang (trả vàng mua cờ như người chơi). Bot làm bang chủ tự duyệt đơn xin vào, kể cả của người chơi thật. Người chơi mời bot vào bang thì bot đồng ý.
- **Doanh trại:** bang đủ 5 người, thành viên vào bang trên 1 ngày: bang chủ bot gom bot cùng bang tới Lính canh (Rừng Bamboo) rồi mở doanh trại; trong trại bot đánh hết quái, đánh boss, sang map tiếp theo, nhặt ngọc. Bang (kể cả người chơi thật) đang đánh doanh trại thì bot cùng bang vào đánh cùng.
- **Buôn bán:** bot đem đồ thật trong hành trang lên ký gửi (phí 1 thỏi vàng như người chơi), đồ bán được tự nhận tiền, săn đồ ký gửi rẻ. Giá theo chợ nhưng giới hạn 0.5 - 2 lần giá thường (người chơi không ép giá được).
- **Giao dịch với bot:** người chơi mời giao dịch → bot nhận (đang bận thì từ chối). Đưa đồ: bot trả vàng 80% giá; chỉ đưa vàng: bot bán lại đồ vừa giá. Bot không đủ vàng thì từ chối, không vét sạch túi. Trong lúc giao dịch bot đứng yên (không nhặt đồ làm huỷ giao dịch); bang hội / ký gửi của bot không chạy khi bot đang giao dịch (tránh nhân bản đồ). Đã kiểm tra bằng client thật: 10 lần giao dịch, vàng và đồ 2 bên khớp.
- Bot chọn map luyện tập theo chỉ số thật (HP, sức đánh), cộng tiềm năng nhanh khi còn nhiều, chỉ dùng chiêu đã học.
- Panel → dịch chuyển: thêm "tới chỗ người chơi / bot" (cùng khu).

## Đợt 97
- **Thỏi vàng:** bán cho cửa hàng 37 triệu vàng / thỏi (một giá cho bán từng thỏi, bán nhiều và cho bot; trước đây bán từng thỏi qua gói bán trực tiếp vẫn được 500 triệu). **Thỏi vàng NRJ** (id 2032) bán được 150 triệu, bán nhiều một lúc như thỏi vàng thường. Giá lấy từ item_template.gold (Đợt 96 migration).
- **Giá đập đồ theo mức vàng mới** (100 triệu cũ ≈ 1 thỏi vàng = 37 triệu, làm tròn lên): nâng cấp +6: 37tr, +7/+8: 111tr, +9: 148tr, +10: 185tr, +11: 259tr, +12: 333tr; pha lê hoá 3-5 sao: 37tr, 6-7: 74tr, 8: 111tr, 9: 185tr. Mức thấp giữ nguyên.
- **Mô tả vật phẩm trên client J2ME:** mỗi mô tả item thành 1 dòng chỉ số riêng, hiện ở cuối các dòng chỉ số của món (hành trang, trang bị, rương, cửa hàng, ký gửi, giao dịch). Chỉ gửi cho client J2ME (loại 1); client Unity / APK đã hiện mô tả sẵn nên không bị lặp. Tự kiểm tra: tools/tests/run.sh, tools/tests/t_desc_j2me.py.
- **Bot tài khoản tự làm nhiệm vụ chính từ đầu** (mũi tên chỉ dẫn, về nhà, mở rương, hái đậu, mộc nhân, đùi gà, em bé, quái mẹ, ngọc 7 sao, Quy Lão, bang hội, heo rừng...): bước gặp NPC thì tới nói chuyện; bước đánh quái thì tới map có con quái đó yếu nhất và ưu tiên đánh đúng con đó; bước tới map / nhặt vật phẩm thì tới đó nhặt. Bot mới (dưới nhiệm vụ 10) chỉ luyện tập + làm nhiệm vụ. Kẹt 1 bước quá 30 phút thì chơi bình thường 30 phút rồi thử lại. Đã chạy thử: bot mới làm liền từ nhiệm vụ 0 tới nhiệm vụ 15.
- **Úp SKH:** bot rảnh đi map úp set kích hoạt của hành tinh mình (1/2/3, 8/9/11, 15/16/17), nhặt đồ kích hoạt rơi ra và tự mặc nếu ô đó trống hoặc đang mặc đồ thường.
- **Nâng chiêu:** bot đủ sức mạnh và ngọc thì học chiêu mới / cấp tiếp theo, trả ngọc bằng giá sách (mỗi lượt 1 cấp).
- Bot tài khoản lên sức mạnh / tiềm năng như người chơi (có giới hạn sức mạnh, ghi nhiệm vụ, cộng điểm bang); trước đây cộng thẳng, không bao giờ xong nhiệm vụ "Đạt ... sức mạnh".
- **Sửa lỗi bot làm mất vật phẩm nhiệm vụ của người chơi:** bot nhặt em bé (Vách núi) / vật phẩm nhà rồi tự xoá khỏi map, người chơi vào khu đó không làm được nhiệm vụ; bot còn nhặt cả vật phẩm nhiệm vụ đang ẩn. Giờ bot chỉ thấy và nhặt như người chơi.
- Bot chỉ làm nhiệm vụ ở map người chơi đi tới được bằng cổng (bỏ Tây Karin và các map không có cổng, bỏ phó bản bang: doanh trại, kho báu, rắn độc, khí gas). Quái nhiệm vụ có ở nhiều map thì chọn map con quái đó yếu nhất.
- Bot không tự học chiêu đặc biệt (khiên năng lượng, dịch chuyển tức thời, thôi miên, trói, huýt sáo, siêu chiêu): người chơi phải có sách đặc biệt thì bot cũng vậy.
- Bot chạm giới hạn sức mạnh thì tự mở giới hạn miễn phí (chờ như người chơi); bước "Đạt ... sức mạnh" được kiểm tra lại mỗi lượt (trước đây chạm giới hạn thì kẹt bước này mãi).

## Đợt 98
- **Danh hiệu Phá Cỗ Trung Thu VIP / Perfect:** dùng hiệu ứng mới anh gửi (data/effect 516 = Phá Cỗ Trung Thu VIP đèn lồng, 517 = Perfect Cell); hiệu ứng cũ 301 chỉ là khung chữ, 302 bị vỡ hình. Mã mới nên client tải lại ảnh, không dùng ảnh cũ đã lưu. Hiệu ứng 515 / 518 / 519 trong gói trùng mã với hiệu ứng đang dùng (hình khác) nên không chép đè.
- **Bot không vào map chưa mở theo nhiệm vụ:** dùng chung luật người chơi (ChangeMapService.checkMapCanJoin) khi luyện tập, làm nhiệm vụ, săn boss; kèm chặn theo chỉ số HP / sức đánh đã có. Bot tài khoản không bị gỡ ngang khỏi game khi map hết khu.
- **Bot học chiêu bằng tiềm năng** (1/10 sức mạnh yêu cầu của cấp đó) vì ngọc chỉ kiếm qua nhiệm vụ hằng ngày; vẫn không tự học chiêu cần sách đặc biệt.
- **Nội tại:** bot từ 10 tỷ sức mạnh mở nội tại bằng vàng (giá như người chơi, chừa 50tr dự trữ) tới khi được nội tại tăng sát thương cho 1 chiêu đánh bot đang dùng.
- **Bot phần sau:** đệ đi đánh cùng để lên sức mạnh; 22h đánh Hirudegarn (Thành phố Santa), nhặt Quả trứng Mabư thì dùng (nở sau 10 ngày như người chơi, sau đó Hirudegarn rơi Bình hút); có Bình hút thì đi Sa mạc hoang vu tích Kilis, đủ 3000 Kilis và đệ 40 tỷ thì đổi đệ tử 2; mua Bông tai Porata cấp 1, lên Thánh địa nhặt mảnh vỡ, đủ 9999 mảnh ghép bông tai cấp 2 (200tr vàng, 50%); có đủ 20000 mảnh BT3 thì ghép cấp 3. Chỗ cần ngọc bot trả bằng tiềm năng (1 ngọc = 1 triệu tiềm năng). Các việc này chỉ đi khi chỉ số đủ đánh map Cold.

## Đợt 99
- **Nhiệm vụ theo source V10:** nhiệm vụ 29 (trước là "..") thành chuỗi Bardock như V10: nhặt Nhẫn thời không khi hạ Black Goku → dùng nhẫn (tới hành tinh thực vật quá khứ) → tìm Bardock → hạ 5.000 Tobi / Cabira → nói chuyện Bardock → tìm Berry → đưa Berry về hang → nhặt 99 thức ăn ở Bìa rừng nguyên thủy → hạ 10.000 Tobi / Cabira → báo Bardock (thưởng 10 Tr sức mạnh / tiềm năng). Source V10 chỉ làm 2 bước đầu, các bước sau không có code (người chơi V10 kẹt ở bước 3): đã làm đủ. Nhiệm vụ 30: chờ nhiệm vụ mới.
- Bỏ NPC đặt sai trong dữ liệu nhiệm vụ 11 (Lý Tiểu Nương ở bước đạt sức mạnh, Tiên Bry ở bước về nhà): bước về nhà gặp ông nội.
- **Boss đánh toàn "Xí hụt":** Goku, Cadic (Mabư 12h), Tào Pai Pai tính né đòn chia 1 thay vì 1000, có chút né đòn là né mọi đòn. Đã sửa như các boss khác.
- **Máy đo sức mạnh:** đứng yên, bị đấm từ phía bên kia thì quay mặt về người đấm.
- **Bot ép sao pha lê / ngọc rồng** vào lỗ trống (1 - 7) của đồ đang mặc, theo món: áo quần chống chịu (ngọc 7 sao HP, ngọc 2 sao giảm sát thương), găng và rada sức đánh (ngọc 3 sao, xuyên giáp), giày né đòn / KI (ngọc 1 sao, ngọc 6 sao). Thiếu ngọc thì đổi tiềm năng.
- **Bot tự rút kinh nghiệm chọn map** (thay cho model AI): mỗi lần rời map, chấm điểm map = sức mạnh kiếm được mỗi phút (chết thì giảm điểm), điểm dùng chung mọi bot, lưu bảng bot_map_stat; khi chọn map luyện, rút 3 map hợp sức lấy map điểm cao nhất, map chưa thử được ưu tiên, 1/5 số lần chọn ngẫu nhiên để khám phá.
- **Đấm Black Goku / SSJ Broly toàn hụt:** chiêu đánh gần bị tính trượt khi khoảng cách trên server > 100 px, mà boss di chuyển / bay liên tục nên vị trí trên server lệch so với màn hình người chơi (đứng sát đấm vẫn bị tính xa). Mục tiêu là boss nay cho 200 px. Black Goku còn trừ ngẫu nhiên tới 100.000 sát thương mỗi đòn (người đánh dưới 100k chỉ ra 1): nay trừ tối đa 10% sát thương.
- **Sức đánh lớn (1,4 tỷ) đánh boss vẫn báo hụt:** sát thương sau giáp và số trả về khi bị đánh bị ép kiểu int, đòn > 2,1 tỷ (chí mạng) tràn thành số âm, client hiện hụt. Hàm trừ giáp trả long, mọi chỗ trả / hiện sát thương giới hạn ở 2,1 tỷ thay vì tràn số.
- **Có đủ 3 Pet Xên mà không nhận danh hiệu Perfect:** lỗi do Đợt 96 đổi mã hiệu ứng danh hiệu (302 -> 517) nhưng code cấp danh hiệu và vật phẩm danh hiệu vẫn dùng 302. Đã đổi đồng bộ (PERFECT_EFFECT, vật phẩm danh hiệu 2081 / 2076, danh hiệu người chơi đã có 301 / 302 -> 516 / 517). Đã thử: đủ 3 pet vĩnh viễn, vào game nhận ngay danh hiệu Perfect.
- **Bot như người chơi thêm:** chat thế giới (tốn ngọc như người chơi, ~40 phút / lần), mở hộp quà / capsule / túi mù trong hành trang, mua và bật máy dò khi làm nhiệm vụ Capsule kì bí (đánh Xên con), thỉnh thoảng bật / tắt cờ khi luyện tập, mặc đồ thừa cho đệ.

## Đợt 100
- **EXP server x1** (Config.properties server.expserver=1; panel / menu admin vẫn đổi tạm được).
- **Vàng rơi:** mỗi cục tối đa 9.999 vàng; trong khu riêng tư vào bằng Vé vàng (map 164) tối đa 500.000 / cục (áp cho mọi nguồn rơi vàng: quái, boss, phó bản).
- **Vé vàng** bán ở Santa (tab Hỗ trợ) giá 19.999 ngọc.
- **Dòng "Không giao dịch"** cho đồ đổi / mua ở sự kiện (cả hiện trong shop sự kiện), trừ cải trang, đeo lưng, ván bay, danh hiệu, pet.
- **Ký gửi đồ sự kiện ở Siêu thị:** Cửa hàng ký gửi (Siêu thị) nhận nguyên liệu sự kiện (bí ngô, kẹo...), người chơi bán cho nhau bằng ngọc / thỏi vàng.
- **Bot:** bỏ bot giả lập (chỉ còn tài khoản bot chơi thật); tạo tới 1.000 bot một lần (panel / menu admin), tên ngẫu nhiên như người chơi (hunter2k5, gauconboy, kazephu2k6...); bot vào game 20 con / 30 giây.
- **Panel Bot mới:** ô tổng hợp (tổng, đang chơi, chờ, đã tắt, tổng sức mạnh, số bang), biểu đồ đang làm gì, tìm / lọc / sắp xếp, thanh sức mạnh, bật / tắt tất cả, tự làm mới 10 giây.
- **Menu Bot trong game** (công cụ admin → Bot): xem tổng hợp, tạo bot (1 - 1000), bật / tắt tất cả, tới chỗ 1 bot đang chơi.
- **"Không giao dịch" mặc định cho mọi đồ sự kiện**, kể cả CT, đeo lưng, pet, ván bay, bóng mờ, danh hiệu (trừ tiền tệ: vàng, thỏi vàng, ngọc rồng), cả trong shop lẫn khi nhận.
- **Chợ đồ sự kiện tách riêng:** NPC King Furry ở Siêu thị (cạnh Cửa hàng ký gửi) chỉ ký gửi / mua bán nguyên liệu sự kiện; Cửa hàng ký gửi thường không còn nhận / hiện đồ sự kiện.
- **King Furry đúng hình:** head 1251 / body 1252 / leg 1253 (ảnh 11375-11377, avatar 11378); part 1391-1393 bản V10 là của 1 CT khác.
- **Thông báo top khi đăng nhập (chat thế giới):** trước chỉ đọc bảng top sự kiện cũ (Hộp quà thiếu nhi, Nước mía, Kem trái cây) nên đua top sự kiện ở Chi Chi không bao giờ được báo; nay báo top 1-10 của mọi đua top sự kiện đang bật (+ Hộp đen bí ẩn), và báo lại mỗi lần đăng nhập (trước chỉ 1 lần mỗi lần server chạy).
- **Bot giống người thật hơn:** chơi theo ca (40 phút - 4 tiếng rồi thoát, nghỉ 10 phút - 2 tiếng; 1h-7h sáng ca ngắn, nghỉ lâu như đi ngủ; mở server không phải bot nào cũng online ngay); người chơi gọi tên bot trong khu thì bot trả lời, chào / hỏi chung thì thỉnh thoảng có bot đáp (trễ 1,5-5 giây, mỗi bot cách nhau ≥ 20 giây).
- **Chỉ số và tiền tệ dùng long (server):** sức đánh mỗi đòn (`getDameAttack`) trước bị kẹp ở 2,1 tỷ, nay không giới hạn; sát thương trả về từ `injured` (người chơi, boss, quái), HP / sức đánh quái, giáp, chỉ số cộng thêm, hút HP/KI, phản sát thương, ngọc, hồng ngọc đều là long. Gói tin client đọc long (J2ME / 2.4.9) nhận đủ số; gói nào client chỉ đọc int thì kẹp ở 2,1 tỷ khi gửi (`Util.toInt`) để không hiện số âm. BossData (sức đánh, HP gốc của mọi boss) cũng là long: boss Siêu hạng và Ninja Áo Tím phân thân sao chép đủ chỉ số, không bị cắt ở 2,1 tỷ.
- **Bot không đi map quá sức:** bot 7 triệu sức mạnh vào Thung lũng Nappa (quái 40.000 HP) vì bước nhiệm vụ / săn boss chỉ chặn theo nhiệm vụ, không theo sức. Nay bot chỉ tới map khi quái tiêu biểu chết trong ~30 đòn và 6 đòn của quái chưa hạ được bot (`Bot.strongEnough`); chưa đủ sức thì luyện thêm ở map hợp sức rồi mới làm bước nhiệm vụ; săn boss bỏ qua boss quá sức (HP > 500 đòn hoặc 3 đòn hạ được bot); chọn map luyện tập cũng ưu tiên map đánh nổi.

## Đợt 102
- **Máy đấm quay qua quay lại:** người đấm đứng chồng lên máy thì mỗi đòn máy lệch 1 px làm người đấm đổi bên, đòn sau máy quay ngược lại. Nay chỉ quay khi người đấm lệch hẳn sang một bên (> 24 px), luôn tính từ chỗ gốc nên máy không trôi.
- **15 khu mỗi map** (trước 10 khu: 0 - 9), riêng **Đảo Kamê 30 khu**.
- **Đấm xuyên giáp cho admin:** `admin.xuyengiap` (0 - 100%) trong Config.properties, sửa ở panel → Cấu hình, áp dụng ngay không cần khởi động lại. Admin bỏ qua đúng % đó của giáp % và giáp trừ của đối thủ (người chơi, boss).
- **Đổi danh hiệu mất 2 ngọc** (tab Sở hữu ở Santa hiện giá 2 ngọc).
- **Phiếu sao vàng may mắn thay vé vàng:** shop Santa bán Phiếu sao vàng may mắn (vào Ngục tù may mắn) giá 19.999 ngọc thay vé vàng (vé vàng không dùng được); vàng rơi ở Ngục tù may mắn tối đa 500.000 / cục.
- **Năng lượng E10** bán ở Santa (tab Hỗ trợ) giá 10 ngọc.
- **Boss Mặt Trời** chỉ xuất hiện trong Sự kiện Hè (20 con), không còn có mặt quanh năm.
- **Bóng mờ hiện sau lưng khi chạy:** vị trí đi lên server rồi lệnh vẽ về client mất ~100 - 200 ms, nhân vật đã chạy thêm 30 - 50 px nên vật luôn tụt lại sau lưng. Nay đặt vật lên trước theo tốc độ chạy (đón trước 150 ms, tối đa 60 px) và bám mặt đất, vật rơi đúng dưới chân.
- **Bỏ thông báo** khi mặc / tháo bóng mờ và khi đổi đồ ở Quy Lão (shop đổi điểm và menu đổi).
- **Bỏ thông báo "Nhận được …"** ở mọi nơi đổi đồ sự kiện (Chi Chi, Quy Lão, shop sự kiện) và khi mở hộp quà (Hộp Thần linh, Hộp quà thường / VIP, Goku Day, Cadic, Noel, Rương ngọc rồng, Trứng rồng nhí, Xương chó).
- **Bóng mờ mượt hơn:** vật đặt dày hơn (8 px / vật), độ đón trước theo tốc độ đã làm mượt (trung bình trượt, 180 ms, tối đa 72 px) nên không giật khi đổi tốc độ; đứng im rồi chạy lại thì bỏ tốc độ cũ.
- **AI huấn luyện bot (tự viết, không dùng model AI nào):** `BotBrain` học tăng cường dạng bảng. Trạng thái = bậc sức mạnh, hành động = việc bot chọn (luyện tập, săn boss, săn đệ, NRSD, úp SKH, PK), phần thưởng = sức mạnh tăng / phút (‰ sức mạnh lúc bắt đầu) trừ 2 điểm mỗi lần chết. Mọi bot dùng chung bảng, chọn việc điểm cao nhất, ε% số lần thử việc khác để khám phá; lưu ở `bot_brain`. Panel → **AI huấn luyện bot**: bật / tắt, chỉnh ε (khám phá) và α (tốc độ học), học lại từ đầu, bảng giá trị theo bậc sức mạnh (tô màu, ô đang chọn viền vàng), biểu đồ phần thưởng gần đây, top map luyện tập do bot tự chấm.
- **Bot chết liên tục (AI phát hiện):** AI chấm thưởng thấy bot chết 25 - 30 lần / phút. Nguyên nhân: bot cộng tiềm năng sai, trả giá 2.000 HP mà chỉ được 100 HP, nên bot hàng tỷ sức mạnh chỉ có vài trăm đến vài trăm nghìn HP. Nay bot cộng như người chơi (HP / KI +20 mỗi điểm, sức đánh +1, có giới hạn theo bậc), tính lại chỉ số sau khi cộng; Đợt 103 trả lại tiềm năng cho tài khoản bot để cộng lại đúng (1 lần, không đụng người chơi). Bot đủ vàng thì trả 50 triệu vàng mở giới hạn sức mạnh ngay ở bậc dưới 5 như người chơi (trước chỉ chờ mở miễn phí 2,4 giờ, bot kẹt ở 18 tỷ).
- **Phạt chết của AI tính theo số lần chết / phút**, panel hiện chi tiết từng lượt (tăng ‰/phút, số lần chết, số phút).

## Đợt 103
- **Bóng mờ:** bỏ phần đặt vật lên trước theo tốc độ; vật rơi đúng chỗ nhân vật đi qua, bám mặt đất.
- **Bot không đấm máy đo sức mạnh:** bỏ Vách núi 42 / 44 và Đại hội võ thuật 52 khỏi map luyện tập của bot; bot không chọn đánh máy đo sức mạnh, mộc nhân (trừ khi nhiệm vụ cần), bù nhìn, cỗ máy hủy diệt.
- **Dr. Myuu (vào săn boss Baby)** không xuất hiện ở map đặc biệt (trạm tàu, Vách núi, Đại hội võ thuật, võ đài Hạt Mít / Xên / Siêu cấp, đấu trường, doanh trại, thánh địa, Siêu thị, lãnh địa bang) và chỉ ở map có quái thường.
- **Nhặt set kích hoạt từ quái báo lên chat thế giới** (trước là thông báo server).
- **Mở giới hạn sức mạnh nhanh bằng ngọc** (Quốc Vương, Tổ Sư Kaio, cả đệ tử): dưới 50 tỷ sức mạnh 100 ngọc / lần, từ 50 tỷ 200 ngọc / lần (trước 50 triệu vàng); bot cũng trả ngọc.
- **Nhiệm vụ hằng ngày (Bò Mộng) thưởng ngọc:** dễ 100 - 300, bình thường 300 - 600, khó 600 - 1.000, **cực khó 1.000 - 3.000** (thêm lựa chọn Cực khó vào menu), địa ngục 3.000 - 5.000.
- **Panel V3** (thiết kế anh gửi: bục vinh danh Top 3, avatar theo hành tinh, tổng quan mới, bảng người chơi / bot dễ nhìn) ghép cùng trang AI huấn luyện bot.
- **Nhật ký chat & thông báo** (panel → Máy chủ): lưu chat thế giới, thông báo server và thông báo gửi cả server vào bảng `chat_log`, lọc theo loại, tìm theo tên / nội dung, 500 dòng mới nhất.
- **Danh hiệu Phá Cổ Trung Thu** dùng hiệu ứng thật **505** có sẵn trong data (trăng, đèn lồng, ông sao, thỏ ngọc, chữ Phá Cỗ Trung Thu, 90 khung hình) thay banner 300; người chơi đã có danh hiệu đổi theo. Bản VIP giữ hiệu ứng 516.
- **Máy đo sức mạnh đứng yên hẳn:** bỏ lệnh quay mặt về người đấm (client vẽ mỗi lệnh thành 1 lần máy chạy / nhảy qua lại).
- **Nhặt set kích hoạt** báo song song: thông báo hệ thống (chạy chữ) và chat thế giới.
- **Panel V4 chia trang:** Người chơi, Vật phẩm theo V4; thêm chia trang giống vậy cho Tài khoản, Bảng xếp hạng, Bang hội, Ký gửi (lọc đang bán / đã bán), Giftcode, Boss (gộp đang sống / đang nghỉ, lọc trạng thái), Quái và Nhật ký chat. Mỗi mục có ô tìm kiếm, chọn 25 / 50 / 100 dòng, nút trang và ô nhảy trang; server chỉ trả trang đang xem (`*/page`, COUNT + LIMIT/OFFSET) nên xem được hết dữ liệu thay vì bị cắt ở 200 - 500 dòng.
- **Panel trên điện thoại:** sửa lỗi phải thu nhỏ mới thấy thanh 4 mục dưới màn hình (dòng chữ dài ở trang Sự kiện, chỉ số Thẻ radar làm trang rộng hơn màn hình); mọi trang trong mục Thêm đã kiểm tra không còn tràn ngang.
- **Tách tài khoản bot / người thật:** trang Tài khoản có lọc Loại tài khoản (mặc định tài khoản thật) và cột Loại; Tổng quan ghi rõ người thật / bot cho Tổng tài khoản, Tổng nhân vật và thêm 2 thẻ **Bot online**, **Tổng tài khoản bot**.
- **Xoá hết tài khoản bot** (panel → Bot, gõ `XOA HET` để xác nhận): bot thoát game, xoá nhân vật + tài khoản; bang do bot làm chủ nhường cho người thật (ưu tiên phó bang), bang chỉ còn bot thì giải tán.
- **Tên bot đậm chất Ngọc Rồng:** ghép nhân vật / chiêu / hành tinh / vật phẩm với dạng biến hình, vd `gokussj3`, `vegetablue`, `hacgoku`, `kamejoko88`, `ngocrong4sao`, `picolonamec`, `xaydavip`.
- **Bang hội:** tin "Từ chối … vào bang" ghi đúng tên người xin (trước ghi nhầm tên bang chủ nên trông như bang chủ tự từ chối mình); bot chưa đủ 1,5 triệu sức mạnh không xin vào bang do bot làm chủ nữa (chắc chắn bị từ chối).
- **Nhiệm vụ hằng ngày (Bò Mộng)** theo mẫu: "Bạn còn lại N nhiệm vụ chưa nhận / Phần thưởng sẽ tương xứng tùy vào từng nhiệm vụ / Bạn muốn chọn nhiệm vụ khó hay dễ ?" với Siêu khó (1.000 - 3.000 ngọc) / Khó / Dễ / Từ chối.
- **Siêu hạng:** bỏ nút Top 100 Cao Thủ ở Trọng tài.
- **Kết bạn với tài khoản bot** (trước báo không tìm thấy vì bot không nằm trong danh sách phiên); danh sách bạn hiện bot đang online.
- **Panel:** kho đồ (đang mặc / hành trang / rương) hiện dạng danh sách gọn, không còn chồng lên nhau trên điện thoại.
- **Đổi cờ trên client J2ME:** client J2ME bỏ qua gói bảng chọn cờ nên kẹt ở "xin chờ"; nay J2ME chọn cờ bằng menu (Tắt cờ, Cờ xanh, Cờ đỏ...). Client khác giữ bảng cũ.
- **Siêu hạng:** Đợt 104 xoá bảng xếp hạng cũ trong database (`super_rank`, hơn 1.300 dòng của nhân vật mẫu không còn tồn tại), chạy 1 lần khi khởi động.
- **Rồng Xương** hiện bằng hiệu ứng 51 (hình rồng xương trong data/effect) thay hình rồng Namek của client; `sukien rongtype 0/1` để quay lại hình rồng client.
- **Ký gửi:** món ký gửi có mã vật phẩm / dòng chỉ số không còn tồn tại được bỏ qua thay vì làm hỏng cả gói mở cửa hàng; lỗi ghi vào log. Admin mở được ký gửi kể cả tài khoản chưa kích hoạt; tài khoản chưa kích hoạt nhận thông báo rõ ràng.
- **Phòng thí nghiệm Myuu (map 166) dùng bản v10:** bản cũ thiếu ô nền đất của bộ ô gạch 23 nên không có chỗ đứng; nay ô gạch lấy từ v10, bộ ô gạch 33, nền 20 (Đợt 105), `tile_set_Info` bổ sung mặt đất cho bộ ô gạch 33 (trước để trống), client tải lại map / dữ liệu (vsMap 6, vsData 25).
- **Boss Baby** rơi đồ có sao pha lê 30% mỗi lần (trước 5%), nhiều ô sao hơn (60% 1-3, 30% 4-5, 10% 6 sao).
- **Boss Chilled** (hình theo v10) ở hành tinh thực vật quá khứ; chuỗi Bardock (nhiệm vụ 29) thêm bước **Hạ Chilled** rồi báo tin cho Bardock mới nhận thưởng 10 Tr sức mạnh / tiềm năng.
- **Ngọc rồng Siêu Cấp:** ở Bà Hạt Mít (Nhập ngọc rồng) bỏ 7 Ngọc Rồng 1 sao: cần 150 Tr vàng + 1 Lọ nước phép, thành công 50%; thất bại mất 1 viên 1 sao, chọn "Nâng cấp dùng đá bảo vệ" thì không mất. Lọ nước phép bán cạnh Đá bảo vệ (10 ngọc).
- **Rồng thần siêu cấp:** dùng Ngọc rồng Siêu Cấp, đủ 3 viên thì gọi rồng, 5 điều ước: 100.000 ngọc / 5 tỷ vàng / TNSM x3 bản thân 60 phút / TNSM x3 đệ tử 60 phút / 10 Đá bảo vệ.
- **Bỏ kích hoạt thành viên:** mọi tài khoản dùng được ký gửi, giao dịch, thách đấu... như đã kích hoạt.
- **Chi Chi đua top:** đua top đang diễn ra chỉ có Top 100 và Xem điểm; nút nhận thưởng chỉ hiện khi đua top đã kết thúc.
- **Panel:** ảnh đại diện người chơi / bot là ảnh đầu thật (theo cải trang đang mặc) thay hình vẽ chung.
- **AI huấn luyện bot bản 2:** chấm điểm nhiều mục tiêu (sức mạnh, vàng, ngọc kiếm được mỗi phút, thang log; chết bị trừ 4 / lần / phút), chọn việc bằng UCB, bậc mới mượn kinh nghiệm bậc kề bên, tốc độ học tự giảm theo số mẫu; bảng cũ khác thang điểm nên tự học lại từ đầu.
- **Rồng thần siêu cấp 8 điều ước:** 1) 100.000 ngọc, 2) 5 tỷ vàng, 3) TNSM x3 bản thân 60 phút, 4) 1 Mũi khoan siêu cấp, 5) 10 Đá bảo vệ, 6) TNSM x3 đệ tử 60 phút, 7) +1% chí mạng gốc (tối đa 5 lần / nhân vật, lưu ở `player_extra.wish_crit`), 8) ngẫu nhiên 1 ngọc rồng xanh hoặc 1 Sao pha lê ánh kim (vàng rơi 10% - 25%).
- **Chỉ số tạm** (Đợt 105, chạy 1 lần, chỉ cho món đang không có chỉ số nào; sửa lại ở panel khi có chỉ số thật): 18 cải trang / đeo lưng / thú cưỡi lấy đúng chỉ số của v10; sao pha lê có dòng chỉ số theo màu; Sao pha lê ánh kim vàng rơi 10 - 25%; còn lại mức chung sức đánh / HP / KI: cải trang 15%, pet 10%, đeo lưng 8%, thú cưỡi / ván bay 5%. Cải trang / đeo lưng / pet / thú cưỡi rơi ra hay được tặng mà chưa có dòng nào thì nhận chỉ số mặc định khi vào hành trang.
- **Sửa ép sao pha lê:** viên sao pha lê rơi từ quái / boss không có dòng chỉ số nên ép vào đồ chỉ được dòng "không chỉ số"; nay lấy chỉ số theo màu viên.
- **Bot trang bị như người chơi:** mặc đồ tốt nhất (set kích hoạt > thiên sứ > hủy diệt > đồ thường); ô cải trang / pet / đeo lưng / ván bay còn trống thì mua món tốt nhất dư sức trả ở cửa hàng rồi mặc; mua sách nâng chiêu cho đệ tử bằng ngọc; từ 150 tỷ sức mạnh và dư vàng thì chế đồ thiên sứ cho ô chưa có đồ hạng cao.
- **Ván Rồng 7 sao** (2100) dùng hình riêng `mount_80`: mây Cân Đẩu Vân ngọc rồng 7 sao, 8 khung (ảnh tạm anh gửi, tới khi có hình thật); trước dùng chung hình ván với Ván bay té nước / Ván Bay Trung Thu (Đợt 106, client tải lại: vsItem 26, vsRes 3).
- **Gỡ sao pha lê 10** (Bà Hạt Mít → Ép sao trang bị... → "Gỡ sao pha lê 10"): trang bị đủ 10 sao + 1 Mũi khoan siêu cấp → gỡ viên ngọc rồng xanh ở lỗ 10, trả lại viên đó, trang bị còn 9 sao (bỏ hào quang SPL 10); chỉ gỡ được lỗ 10.
- **Rồng thần siêu cấp thưởng lớn hơn** (3 viên siêu cấp rất khó kiếm): 300.000 ngọc / 30 tỷ vàng / TNSM x3 bản thân 3 giờ / Mũi khoan siêu cấp + 1 ngọc rồng xanh / 99 Đá bảo vệ / TNSM x3 đệ tử 3 giờ / +1% chí mạng gốc (5 lần) / 1 ngọc rồng xanh + 1 Sao pha lê ánh kim; hành trang thiếu chỗ thì rồng chờ, không mất quà.
- **Hộp quà gộp chung 1 ô:** 22 hộp / rương / capsule / túi trước mỗi cái chiếm 1 ô (Set kích hoạt Beerus 1 món tự chọn, Hộp quà Set kích hoạt, Hộp ngọc rồng xanh, Hộp đá nâng cấp +9, Hộp thần linh, Rương ngọc rồng...) nay xếp chồng (Đợt 107, client tải lại vsItem 27); hộp quà bỏ hạn sử dụng để luôn gộp được, các ô hộp cùng loại đang tách sẽ gộp lại khi nhận thêm 1 hộp.
- **Panel: trang Boss làm mới** theo kiểu trang Người chơi: ảnh boss thật, trạng thái (đang ở bản đồ / đang nghỉ / sắp xuất hiện), thanh HP, vị trí, tìm theo tên / mã / bản đồ, lọc trạng thái, sắp xếp, chia trang, tự làm mới 15 giây. Thao tác: cho rời bản đồ, xuất hiện ngay (boss đang nghỉ), xoá hẳn (không hồi sinh tới lần khởi động sau).
- **Gọi boss trên panel:** gõ tên boss (gợi ý đủ 151 loại, kèm số con đang có), chọn bản đồ + khu (bỏ trống: bản đồ mặc định / khu ngẫu nhiên), số lượng 1 - 10, tuỳ chọn "chỉ xuất hiện 1 lần" (bị hạ / rời map là mất, không hồi sinh). Boss tự chọn map như Broly cũng được đưa về đúng khu đã chọn.
- **Gọi được Super Broly** (boss cho đệ tử) trên panel: trước chỉ hiện khi hạ Broly nên panel báo "chưa hỗ trợ"; gọi không chọn map thì ra ngẫu nhiên trong các map của Super Broly.
- **Ván bay gây lỗi hành trang:** 7 ván bay / thú cưỡi chỉ có 1 trong 2 lớp hình (`mount_{part}_0` / `_1`), client đi tìm lớp còn thiếu nên lỗi khi vẽ nhân vật cưỡi: Ván bay Cây Thông, Máy bay 41, Chổi bay phù thủy, Máy bay giấy, Bảng đen, Ván khủng long Noel, Máy bay NRO; thêm lớp ảnh trống như các thú cưỡi khác (Đợt 108). Cá chép đồng tiền: ảnh x3 cao 332 không chia đều 3 khung, làm lại 333. Client tải lại hình (vsRes 4).
- **Máy đo sức mạnh hết quay đầu:** trong database máy là quái loại 1 "đi lại" với vùng di chuyển 1, client tự cho máy đi qua lại 1 điểm nên cứ quay 2 đầu; đổi thành loại 0 đứng yên như Mộc nhân (Đợt 109, client tải lại dữ liệu vsData 26).
- **Hộp quà theo danh sách anh gửi:** Thiệp chúc VIP (1718) mất hết quà khi đổi mã vật phẩm (mã cũ 1946 nay là Cải trang Thiên sư phụ), khôi phục đủ 13 món; Hộp bánh Trung Thu VIP 2026 thêm Cờ ngọc rồng 4 sao, Cờ ngọc rồng Super, Bóng sinh nhật NRO, Hộp nâng cấp đồ thiên sứ (trước chưa có trong database); Hộp quà thiếu nhi (1606 - 1608) và Hộp quà tháng 9 / VIP (1695, 1696) mã cũ chưa có quà dùng chung quà với bản mới. Hộp 20/10, Trung Thu 2026, Trăng tròn / khuyết đã đủ. Còn thiếu vì chưa có vật phẩm: Tờ mảnh VIP, Picolo Kid.
- **Panel:** trang Hộp quà làm mới (danh sách hộp có tìm kiếm và icon bên trái, chi tiết hộp bên phải: thêm / sửa quà, tỉ lệ ra dạng thanh, hạn dùng, bảo hiểm); mọi trang còn tiêu đề kiểu cũ tự đổi sang khối tiêu đề như trang Người chơi (nhóm, tên, mô tả ngắn, biểu tượng).
- **Mảnh thẻ VIP** (2089, chính là "Tờ mảnh VIP" trong danh sách) thêm vào Hộp bánh Trung Thu VIP 2026, ra 1 - 3 mảnh (Đợt 110). Picolo Kid không có trong game nên bỏ.
- **Nhiệm vụ KOL tháng 11** (Quy Lão → Nhận quà KOL / KOL VIP), đợt `KOL_SEASON = "2026-11"`: sang đợt mới mọi người tự làm lại từ nhiệm vụ 1. Thưởng thường / VIP:
  1. 70 nhiệm vụ Bò Mộng (mọi cấp): 5 Trứng Rồng Nhí / CT Goku SSJ 4 Red vĩnh viễn + 10 Trứng Rồng Nhí
  2. Đánh 6.000 Mộc Nhân: 10 / 20 Rương Rồng Thần
  3. Hạ hết quái + boss Đảo Kho Báu cấp 20 trở lên 10 lần: 10 / 20 Máy dò Ngọc rồng sự kiện (thay "RaDa Ngọc Rồng" chưa có trong game), VIP thêm 100 - 1.000 ngọc xanh
  4. Thắng 10 người ở Đại Hội Võ Thuật: CT Lý Tiểu Nương hầu gái xanh / CT Gohan học đường (vĩnh viễn)
  5. Hạ 10 Ninja Áo Tím trong Doanh Trại (tính cả bóng): 5 / 10 Hộp quà Goku Day VIP + 5 / 10 Hộp quà Cađíc VIP
  6. Đánh 100.000 quái: Pet Cửu Vĩ Hồ 60 ngày / Thú cưỡi rồng Đen 365 ngày
  7. Tặng Quy Lão 7 viên Ngọc Rồng 1 sao: CT Goku SSJ God / CT Goku cận vô cực (vĩnh viễn)

  Nhiệm vụ 2 (mộc nhân) và 6 (đánh quái) chỉ tính khi đang bật **Tự động luyện tập** (đã dùng vật phẩm Tự động luyện tập, còn thời gian).

  KOL VIP mở bằng cách nạp **450 ngọc xanh** cho Quy Lão lần đầu nhận thưởng VIP trong tháng (hoặc 1 Vé KOL VIP nếu có). Quà có chỉ số mặc định và "Không thể giao dịch"; cần đủ ô trống hành trang mới nhận.
- **Panel → Thế giới → Ngọc Rồng Sao Đen:** mỗi trận NRSD thắng được ghi vào bảng `nrsd_result` (lúc, viên mấy sao, khu, người giữ ngọc, bang). Trang có số trận hôm nay / 7 ngày / tổng, top bang và người thắng 30 ngày, bảng kết quả lọc theo viên ngọc, ngày, tên. **Giải Ngọc Rồng Sao Đen Đặc Biệt** (bảng `nrsd_tournament`): đặt ngày diễn ra và phần thưởng (`mã:số lượng`), đúng ngày đó mỗi người giữ ngọc thắng nhận thưởng vào hành trang; đã tạo giải đầu tiên (thêm 08/11/2026, diễn ra 15/11/2026: 5 Hộp ngọc rồng xanh, 99 Thỏi vàng, 200 Đá bảo vệ), sửa ngày / quà ngay trên trang.
- **Ước ở Bà Hạt Mít (sự kiện Halloween):** "Ước bằng 50 ngọc" / "Ước miễn phí" báo ngay quà nhận được ("Điều ước đã thành hiện thực! Bạn nhận được: ..."); ước ra Lưỡi hái hồng thì báo cả server.
- **Dòng chỉ số đồ Halloween** như bản chính thức: Bí ngô, Bí ngô 1 - 7 sao, bánh kẹo Halloween, Kẹo bàn tay, Hộp Kẹo Ma Quỷ, Kẹo bí ngô, Kẹo mù / Túi mù / Gói quà / Hòm / Thiệp / Capsule / Hộp Halloween, Giấy trang trí, Giỏ đựng kẹo / ngọc bí, Vé ước miễn phí, Rađa dò Zombie có "Không giao dịch", "Ký gửi ngọc", "Sự kiện năm 2026" khi vào hành trang / rương (ô cũ cùng loại được bổ sung để gộp chung). Đồ có dòng "Ký gửi ngọc" dù không giao dịch vẫn ký gửi được, chỉ bán bằng ngọc.
- **Hộp quà gộp ô giữ hạn sử dụng:** hộp / túi / capsule vẫn gộp chung 1 ô nhưng không còn bị xoá hạn; hộp nhận thêm gộp vào ô đang có và lấy hạn của hộp trước (vd. ô đang còn 34 ngày, nhận thêm hộp 35 ngày → ô x2 còn 34 ngày). Hộp Kẹo Ma Quỷ làm ra có hạn 35 ngày (Đợt 111).
- **Trang web người chơi** (`http://ip-may-chu:8080/`, cấu hình `web.*` trong Config.properties, giao diện `data/web/index.html`, server `nro.models.web.WebServer`):
  - Trang chủ: số người online, số tài khoản, sự kiện đang chạy, top 10 sức mạnh (không tính bot), bài mới diễn đàn, nút tải game (`web.download.apk/pc/ios`).
  - Giới thiệu: 3 hành tinh, tính năng nổi bật, luật chơi.
  - Đăng nhập bằng tài khoản game (chặn tài khoản bị khoá và tài khoản bot, sai 8 lần khoá 5 phút).
  - Diễn đàn công khai (đăng bài, bình luận); Tố cáo (tên nhân vật bị tố cáo), Báo lỗi, Góp ý là phiếu riêng, chỉ người gửi và admin xem, có trạng thái Mới gửi / Đang xử lý / Đã xử lý / Từ chối. Chống spam: 1 bài / 30 giây mỗi mục, 1 bình luận / 10 giây.
  - Nạp ngọc: chuyển khoản QR VietQR (`web.bank.code/account/owner`, nội dung `NAP<mã> <tài khoản>`) và thẻ cào (`web.card.*`, giao thức chargingws/v2 của thesieure / cardvip..., callback `/callback/card` kiểm tra chữ ký; chưa cấu hình cổng thì admin tự kiểm tra thẻ). Tiền cộng vào số dư `vnd` + `tongnap`, người đang online thấy ngay, đổi ra ngọc ở NPC như trước. Mỗi yêu cầu chỉ cộng 1 lần.
  - Panel → Người chơi → **Diễn đàn & hỗ trợ** (trả lời với tư cách Ban quản trị, đổi trạng thái, ghim, xoá) và **Nạp qua web** (duyệt / từ chối, sửa số tiền khi duyệt). Bảng mới: `web_post`, `web_reply`, `web_topup` (Đợt 112).
- **Web người chơi gắn Cloudflare + SePay** (hướng dẫn từng bước: `docs/HUONG_DAN_WEB_CLOUDFLARE_SEPAY.md`):
  - Cloudflare: `web.cloudflare=true` lấy IP thật của người chơi từ `CF-Connecting-IP`, chỉ tin header khi yêu cầu đến từ dải IP Cloudflare hoặc từ chính máy (Cloudflare Tunnel), nên chống spam / khoá đăng nhập theo đúng người. `web.host=127.0.0.1` khi dùng Tunnel để không lộ cổng 8080.
  - SePay: webhook `/callback/sepay` (chứng thực `Authorization: Apikey <web.sepay.apikey>`). Tiền vào có `NAP<mã>` trong nội dung thì tự duyệt yêu cầu nạp, cộng theo số tiền thật nhận. Mọi giao dịch lưu ở `web_bank_txn` (Đợt 113) theo mã giao dịch SePay nên gửi lại không cộng trùng. Giao dịch không khớp (sai nội dung, chuyển 2 lần) hiện ở panel → Nạp qua web → "Giao dịch ngân hàng từ SePay".
- **Trang chủ chạy riêng trên Cloudflare Pages** (thư mục `cloudflare/`): trang tĩnh + Pages Function chuyển tiếp `/api/*`, `/icon/*` sang server game qua Tunnel (`BACKEND_URL`), cùng 1 tên miền nên không cần CORS; server game sập / bảo trì thì trang chủ vẫn mở. IP người chơi gửi kèm, server chỉ tin khi đúng khoá `web.proxy.key` (= `PROXY_KEY` của Pages). Nối GitHub thì mỗi lần đẩy `main` Cloudflare tự dựng lại (Root `cloudflare`, build `bash build.sh`, output `public`). Hướng dẫn: `docs/HUONG_DAN_WEB_CLOUDFLARE_SEPAY.md` mục 1b.
- **Trang chủ đang chạy trên Cloudflare Worker** `https://nro-web.dov77471.workers.dev` (chưa cần tên miền): `cloudflare/worker.js` gói `data/web/index.html` + `lib/proxy.js`, đưa lên bằng `cloudflare/deploy_worker.sh` (gọi API Cloudflare, không cần wrangler). VPS Windows chạy 1 lần `cloudflare/setup_vps_windows.bat` (mở cổng 8080, ghi `web.proxy.key`).
- **Bảo trì không còn mở cửa sổ thứ hai:** trước đây server mở cửa sổ `restart_server.bat` mới, cửa sổ cũ đứng ở "Press any key" không tự tắt. Nay `run.bat` / `run_vps_yeu.bat` / `run_vps_yeu.sh` tự bật lại server ngay trong cửa sổ đang chạy (server thoát mã 3 khi bảo trì), chờ 5 phút hoặc bấm phím bất kỳ để bật ngay, giữ đúng mức RAM của file đã chạy. File chạy bản cũ vẫn dùng `restart_server.bat` như trước.
- **Bot hành xử có logic hơn:**
  - Chọn map: khi rút ngẫu nhiên không ra map vừa sức (trước đây sau 8 lần thử bot vào luôn map bất kỳ đã mở, kể cả quái trâu gấp nhiều lần), bot tới map dễ nhất đã mở trên hành tinh mình. Úp SKH chỉ ở map đánh nổi quái; không chạy sang map chưa mở / quá sức để PK hay vào NRSD.
  - Mua cải trang / đeo lưng / pet / ván bay / sách đệ tử: chỉ ở cửa hàng vàng / ngọc thật (Santa, Urôn) và chỉ khi bot đã mở được map có NPC đó (sau nhiệm vụ 7, tới Đảo Kamê / Đảo Guru / Vách núi đen). Trước đây bot "mua" ở mọi cửa hàng, gồm shop đổi điểm Quy Lão, shop bang, shop VIP, shop sự kiện (giá ở đó là điểm chứ không phải ngọc).
  - Đồ bot đang mặc mà không thể có thật (mua từ các shop trên, hoặc mua ở Santa / Urôn khi chưa tới được) được gỡ khi bot chạy lại; đồ rơi / quà giữ nguyên.
  - Panel API `bot/accounts` thêm `mapFit` (map hiện tại có vừa sức không) và `look` (cải trang đang mặc) để soi.
- **Bot tự mất HP khi đánh quái (mộc nhân, máy đo sức mạnh, mọi quái):** lệnh đánh quái của bot truyền chính bot làm "người chơi bị đánh" nên mỗi đòn bot tự đánh vào mình. Sửa: mục tiêu chỉ là quái. Bot vào game đầy HP / KI.
- **Dịch chuyển tức thời tới người chơi:** tài khoản admin không còn được miễn điều kiện, phải mặc CT Yardrat hoặc đồ có dòng "Dịch chuyển tức thời" như mọi người (người chơi thường vốn đã bị chặn).
- **Rồng Xương** gọi như bộ ngọc 1 sao (lệnh gọi rồng của client: trời tối, rồng thần hiện, hành trang tự đóng) thay cho hiệu ứng 51 đứng sau lưng. Đổi lại bằng lệnh sự kiện `rongtype -1`.
- **Panel trang Boss trên điện thoại:** ô "Chỉ xuất hiện 1 lần" không còn phình to / chữ dọc; form gọi boss xếp 2 cột gọn, nút Gọi boss rộng hết hàng.
- **Cửa hàng ký gửi không mở trên client APK / PC (và J2ME từ 2.3.7):** client đọc thêm tên người ký gửi sau mỗi món (gói -44 loại 2 và -100), server không gửi nên hễ shop có hàng là client đọc lệch cả gói, không hiện gì (shop trống thì mở được nên khó phát hiện). Nay gửi tên người bán, client cũng hiện tên dưới món hàng.
- **Đổi cờ không hiện bảng trên client APK "số lớn" (DragonBoy 2.4.9 / Unity gửi `|long`):** gói bảng cờ ghi chỉ số kiểu cũ (1 + 2 byte) trong khi client đọc 2 + 4 byte. Nay ghi theo giao thức của từng client.
- Kiểm chứng bằng bộ đọc gói viết theo đúng mã nguồn client Unity 2.4.7 (đọc hết gói, không lệch byte nào) cho cả client thường và client số lớn.
- **Đổi sách Tuyệt Kỹ** (Bà Hạt Mít) theo bản chính thức: 10 Cuốn sách cũ + 1 Kìm bấm giấy, 20% thành công (sách 1 dòng, 4% ra 2 dòng). Thêm con dấu: 100% và x5 tỉ lệ thêm dòng (20% ra 2 - 3 dòng). Thêm **Con dấu VIP** (vật phẩm mới 2131): 100%, tối thiểu 2 dòng (10% ra 3, 5% ra 4). Menu chỉ hiện nút cho loại con dấu đang có.
- **Mô tả chiêu thức** trong bảng kỹ năng: server gửi cứng chữ "null"; nay lấy mô tả từ v10 (cột mới `skill_template.description`, vd. "Biến hình thành khỉ").
- **Bảng đổi cờ**: dòng chỉ số 88 đổi tên như v10 "Cộng #% exp khi đánh quái" (cờ thường 5%, cờ xám 10%).
- **Cửa hàng**: Phiếu sao vàng may mắn hiện "Không giao dịch, Thời gian sử dụng 1440 phút"; Năng lượng E10 hiện "KI +10%, Sức đánh +5%, Hiệu lực trong 10 phút, Không giao dịch".
- **Sa mạc hoang vu**: quái Cađíc M đi lại như v10 (trước đứng im, vùng di chuyển 0).
- **Thông báo top sự kiện khi đăng nhập**: mỗi đua top 1 tin thế giới từ chính người chơi, dạng "TOP 8 Túi mù Halloween kiily888 vừa đăng nhập". **Nhặt set kích hoạt**: "[HT] tên vừa đánh quái may mắn nhận được 1 trang bị Set kích hoạt Set ..." (kèm tên set, cả set cũ).
- **Gộp vật phẩm**: 280 loại vật phẩm chuyển sang gộp chung 1 ô. Không gộp: áo, quần, găng, giày, rada / nhẫn, sách tuyệt kỹ, sách kỹ năng, bông tai Porata, capsule VIP, và đồ mặc được (cải trang, đeo lưng, thú cưỡi, pet, danh hiệu, giáp tập luyện, cờ) vì mặc vào sẽ mất cả chồng.
- **Cường hoá ô sao pha lê thất bại vẫn báo "Chúc mừng"**: hiệu ứng ghép ngọc rồng gửi sau cùng đè lên hiệu ứng thất bại; đã bỏ, thất bại báo đúng.
- **Rồng Xương**: hình rồng xương (hiệu ứng 51) đứng cố định trên bản đồ cạnh chỗ gọi, không bám sau lưng nhân vật; hành trang tự đóng khi rồng hiện. (v10 dùng lệnh gọi rồng loại 1, nhưng client hiện tại vẽ loại đó thành Rồng Namek nên không dùng được.)
- **Lỗi lệch mã vật phẩm**: mã 2124 - 2127 bị xoá khỏi bảng, mà server và client tra vật phẩm theo vị trí, nên mọi món từ 2128 trở đi (3 cải trang đệ tử Ngũ Hành Sơn) tra sai / không thấy. Lấp chỗ trống bằng vật phẩm giữ chỗ (Đợt 114). Client tải lại dữ liệu (vsItem 28, vsData 27, vsSkill 2).

- **Sa mạc hoang vu đứng hình (cả thông báo server cũng đứng)**: file ảnh quái Cađíc M bản x4 (`data/mob/x4/95`) có byte cuối = 2 (kiểu "boss mới") nhưng không kèm bảng khung hình. Client tra bảng rỗng nên lỗi ở mọi khung hình, vòng cập nhật dừng: quái đứng im, máu về 0 vẫn không chết, chữ chạy không chạy. Đổi byte về 0 như các quái thường.

- **Thông báo set kích hoạt (Đợt 125)**: set cũ 3 hành tinh (Sôngôku, Thên Xin Hăng, Kirin, Picolo, Ốc tiêu, Pikkoro Daimao, Kakarot, Ca Đíc, Nappa) chỉ báo "... nhận được 1 trang bị Set kích hoạt"; set riêng (Thần Vũ Trụ Kaio, Cađic M, Nail chiến binh, Champa, Beerus, Gohan) kèm tên set. Thông báo server (không có "[HT]") + chat thế giới (có "[HT]"); bot nhặt cũng báo như người chơi.
- **Thông báo đồ boss**: "[HT] X vừa hạ boss Baby may mắn nhận được 1 trang bị Set kích hoạt Set Thần hủy diệt Champa" (chat thế giới); "Chúc mừng X đã may mắn hạ Boss Zombie nhận được CT ... hạn dùng vĩnh viễn" (thông báo server, cải trang / pet / đeo lưng / thú cưỡi vĩnh viễn). Đồ rơi trong 3 giây sau khi boss chết ở khu đó được gắn tên boss.
- **Whis chế tạo đồ Thiên Sứ**: thông báo server "Whis: X đã chế tạo thành công Găng Thiên Sứ với N dòng chỉ số thưởng, mọi người đều kinh ngạc." / "..., mọi người đều trầm trồ.".
- **Top 100 Cao Thủ hai người cùng hạng 2**: tạo hạng mới khi nhiều người đăng nhập cùng lúc lấy trùng "hạng cao nhất + 1"; nay khoá đồng bộ, và mỗi lần khởi động đánh số lại hạng 1, 2, 3...
- **Đồ Thần Linh** luôn có dòng "Vật phẩm hiếm rơi từ quái (+1 - 15%)" (cả đồ boss rơi, trước là dòng "từ boss" hoặc không có).
- **Sa mạc hoang vu** dùng nền đồi cỏ xanh đá vàng (nền 14) như bản chính thức.

- **Sa mạc hoang vu**: mặt đất đổi sang ô cỏ / đất bộ ô gạch Trái Đất (trước là 1 ô bụi cây lặp lại), vsMap 7 để client tải lại; Cađíc M đứng yên lại như cũ (cho đi lại thì cứ đi tới đi lui quanh người chơi).
- **Lỗi NullPointerException TaskService.isCurrentTask** khi đệ tử mới (NewPet) đi theo chủ qua map: đệ tử không có nhiệm vụ chính.
- **Thông báo server khi nhặt đồ Thần Linh rơi từ quái**: "X vừa đánh quái may mắn nhận được 1 trang bị Quần Thần Linh". Mọi đồ quái rơi được đánh dấu "từ quái"; đồ boss chỉ tính khi rơi trong lúc boss chết.

- **Sự kiện Phụ nữ Việt Nam 20/10** (13/10 - 27/10): Quy Lão "Đổi điểm sự kiện" 25 món theo ảnh (hộp Cađíc / Goku Day VIP, Hộp 20-11, Trứng Vàng, Rương Rồng Thần VIP, Khủng Long / Cân Đẩu Vân Thơ Mộng, Pet Hải Ly, Mèo thần tài, CT Himmel / Black Goku Rose / Frieren / Bunma rực rỡ / Pan VIP / Chi Chi giỗ tổ / Chi Chi hoa hồng xanh, Ba lô ngọc rồng, Dụng cụ học tập, Bảng đen, Ván bay sao băng, 3 bóng mờ, cờ Bư tập tạ, lồng đèn Tết).

- **Sự kiện hè 2025 (Đợt 127)** theo 3 bài diễn đàn, chia 3 đợt:
  - Hè 1 - Ẩm thực mùa hè (07/06 - 07/07): boss Mặt trời; nước mía (2 Nước đá + 5 Khúc mía + 5tr vàng, đua top); Kem trái cây 50 ngọc ở Chi Chi (ăn = 1 điểm top + 1 Que kem, Que kem mở quà / CT Bun ma đi biển); Hộp quà thiếu nhi 2025 20 ngọc (đua top, top 1-3 CT Cađíc đi biển vĩnh viễn); thức ăn cho thần (Tayaki, Kẹo táo từ NVHN siêu khó, Kem que đôi, Mochi, Râu bạch tuộc, Ramen, giới hạn / ngày) đổi Phiếu thức ăn ở Whis (Đảo Kamê, Đảo Guru, Vách núi đen) lấy Rada ngọc rồng 199, Pet Baby Shark 1999, Rương CT Hải Tặc 99, Cờ ẩm thực 999, Hộp thần linh 9999.
  - Hè 2 - Vi vu bãi biển (12/07 - 11/08): câu cá (đăng nhập 2 Cá nóc / ngày, NVHN dễ / khó / siêu khó ra cá), đua top Xô cá xanh; vỏ ốc đổi Ván bay té nước (50% vĩnh viễn) / Cờ NR 7 sao (10% vĩnh viễn); Quy Lão đổi Trứng vàng (đua top, Ván bay cá đuối).
  - Hè 3 - Săn thú cưng (16/08 - 16/09, gộp Pokémon): Rác rơi từ quái (999 Rác = Thùng rác vĩnh viễn); Musashi / Kochiro rơi Pet Pikachu (50% vĩnh viễn); Vỏ Xên từ Xên con map Tương Lai (99 / ngày) và boss Xên (200 / ngày), boss Xên rơi set kích hoạt Gohan; Chi Chi bán Pet Zịt 1,5 tỉ vàng, Bóng Ultra 99 ngọc, Bóng Poke 20tr vàng, Hộp Goku Day / Cađíc 20 ngọc, Rađa dò vỏ Xên 2 ngọc; đua top Quả cầu Pokemon Master (Pet MewTwo).

- **Mục phụ sự kiện hè 2025 (Đợt 128)**: khuyến mãi x3 giá trị thẻ nạp và x3 tiềm năng 2 ngày đầu mỗi đợt (07-08/06, 12-13/07 (tiềm năng đến 14/07), 16-17/08); Vòng quay Thượng Đế thêm Tanjiro / Inosuke / Zenitsu / Nezuko / Gậy phép Frieren (Hè 1, Hè 3) và Bạch tuộc hồng / CT Android 21 / Phượng hoàng lửa / Pic thợ lặn / Poc bikini (Hè 2), đua top vòng quay ngọc / vàng (Hè 2); mùa VIP Tori Bot theo tích nạp hè 3 (16/08 - 16/09); hành trang tối đa 90 ô, giảm 30% giá mở rộng hành trang / rương trong Hè 3.

- **Đợt 129**:
  - Bóng Poke / Bóng Ultra / Bóng Master mở ra Pet Pikachu, Charmander, Squirtle, Bulbasaur (Ultra / Master thêm MewTwo), vĩnh viễn 1% / 3% / 5%.
  - Whis: nút "Đổi Phiếu thức ăn" mở cửa hàng như Chi Chi, giá tính bằng Phiếu thức ăn.
  - Gia hạn mầm: xếp ngay sau Phiếu sao vàng, mỗi tài khoản gia hạn 1 lần (gia hạn rồi hoặc đã hết mầm thì không hiện), gia hạn xong thông báo server "X vừa gia hạn thời gian tìm set kích hoạt thêm N ngày tại Santa" và chat thế giới có "[HT]".
  - Rađa dò vỏ Xên: dùng để vào Map Mùa hè (188, chép Ngọn núi phía bắc - map Xên con cấp 6) trong Hè 3; boss Xên Hoàn Thiện ở đó, hạ xong 1 tiếng sau ra lại, rơi vỏ Xên / set Gohan.
  - Bỏ "Điểm danh" ở Bò Mộng (10.000 ngọc + 100 thỏi vàng / ngày).
  - Sa mạc hoang vu trả lại như cũ (ô gạch 12, nền 11), vsMap 8.
  - Bot làm nhiệm vụ: bước "tới map" (9.0 Lên đường, 12.0 Về nhà...) không được ghi vì bot dịch chuyển thẳng, không đi bộ trong map (kẹt nhiệm vụ 9); bước 0.0 Vách núi bị khoá tới nhiệm vụ 13 nên bot tạo ở nhà kẹt ở nhiệm vụ 0.

- **Đợt 130**:
  - Thoát vào lại đánh quái lại rơi 2 ngọc miễn phí: vào lại nhanh khi dữ liệu lúc thoát chưa lưu xong thì tải lại dữ liệu cũ (còn lượt). Nay nhớ thêm trong bộ nhớ đã nhận hôm nay.
  - Xoá toàn bộ bang hội và ký gửi (1 lần).
  - Map Mùa hè bỏ 2 cổng; Rađa dò vỏ Xên: mỗi lần dùng mất 1 rađa, được ở map 3 tiếng (dùng lại khi còn hạn không mất rađa), hết giờ tự về nhà.
  - Bot: bật bao nhiêu vào game bấy nhiêu (bỏ hẹn giờ vào ngẫu nhiên lúc mở server và thoát nghỉ theo ca - trước đây bật 200 chỉ ~160 vào); ưu tiên xin vào bang có sẵn, chỉ lập bang khi không còn bang nào còn chỗ; tên bang kiểu Ngọc Rồng.

- **Bot chơi theo nhu cầu (Đợt 130)**: trước khi để "bộ não tự học" chọn, bot làm việc cần làm:
  - chưa có đệ tử và đủ mạnh hạ Super Broly: đi đánh Broly (bị đánh lớn dần rồi hóa Super Broly, hạ được đệ). Trước đây bot "săn đệ" không bao giờ thấy Broly vì Broly / Super Broly nằm ở danh sách boss riêng (BrolyManager);
  - NRSD đang mở và sức mạnh từ 2 tỉ: vào NRSD; sức mạnh từ 1 tỉ: săn boss lấy đồ;
  - thiếu ngọc (dưới 20.000, sức mạnh từ 100 triệu): đi giải Siêu hạng **đấu thật** như người chơi: tốn vé / 1 ngọc, thách 1 - 3 hạng trên qua SuperRankService, vào khu thi đấu đánh bản sao đối thủ bằng chiêu của mình, thắng / thua ghi vào lịch sử và đổi hạng như người chơi;
  - thiếu vàng (dưới 1 tỉ, sức mạnh từ 50 triệu): đi ĐHVT lần thứ 23 **đấu thật**: trả vàng như ở NPC Ghi Danh, đánh lần lượt từng đối thủ, hết trận nhận Rương gỗ cấp đã đạt, qua ngày mở rương lấy quà rồi mới đánh tiếp;
  - lệnh admin `daubot <tên bot> sh|dh`: cho bot vào giải Siêu hạng / ĐHVT 23 ngay để xem bot đánh.
  - 10 phút / lần mua đồ tính đua top ở cửa hàng sự kiện (hộp Chi Chi...), chừa 5.000 ngọc / 500 triệu vàng.

## Công cụ
- **NroRepoDownloader 1.2:** mặc định tải repo `Eng77-gif/Nro_Project`, nhánh `main` (trước là nro_dev_al / nhánh claude cũ đã bỏ).
- **NroResTool v13:** **Dò bản đồ** (lấy cả map): nhân vật tự đi qua các cổng, mỗi map lưu ô gạch, vật trang trí nền (`item_bg_map_data`), hiệu ứng (`eff_map`), `info/<mã>.json` (tên, hành tinh, nền, cổng + chỗ đến, quái, NPC) và `map/maps.sql` (thêm / cập nhật `map_template`; cổng chỉ ghi khi đã biết hết chỗ đến). Mục **Bản đồ**: nhập mã map (vd 0-185), công cụ hỏi lần lượt từng map và lưu ô gạch vào `map/tile_map_data/<mã>`, dùng để thay map bị lỗi trong source. `tools/res_import.py` nhận thư mục này và chép vào `data/map/tile_map_data` (cần `--overwrite` khi map đã có; file cũ giữ lại thành `.bak`).

## Đợt 131: Nhiệm vụ thử thách + Nhiệm vụ cam go, map Phòng thí nghiệm hở, lỗi NR Namek
- **2 nhiệm vụ còn thiếu sau "Tiêu diệt quái vật" (16)**, như bản chính thức (Dot131Migration, chạy 1 lần trong 1 giao dịch):
  - **17 Nhiệm vụ thử thách:** đạt 15 triệu sức mạnh → thắng đại hội võ thuật (giải Nhi đồng / Siêu cấp 1 - 3 / Ngoại hạng: thắng vòng 2, hoặc 3 trận vòng 1, hoặc vô địch; ĐHVT lần thứ 23 không tính) → báo cáo sư phụ. Thưởng 3 Tr sức mạnh, 3 Tr tiềm năng.
  - **18 Nhiệm vụ cam go:** 25 triệu sức mạnh → diệt Trung Úy Trắng ở doanh trại (cả đội trong doanh trại cùng được tính) → báo cáo → 30 triệu sức mạnh → báo cáo → đến đại hội võ thuật → nhặt Mảnh giấy có chữ 'MA' (chỉ rơi ở ĐHVT khi đang ở đúng bước này) → dùng mảnh giấy tìm Đại Ma Vương (map Siêu thánh thủy) → diệt đám đệ tử → diệt Đại Ma Vương Pôcôlô → báo cáo. Thưởng 4 Tr sức mạnh, 4 Tr tiềm năng.
  - Nhiệm vụ 17 - 30 cũ thành 19 - 32: dữ liệu nhiệm vụ, mọi chỗ trong code (ConstTask) và tiến trình đã lưu của mọi nhân vật dời theo, người đang làm dở không mất tiến trình. Người đã qua nhiệm vụ 16 không phải làm lại.
  - Tải nhiệm vụ có `ORDER BY` (trước dựa vào thứ tự ngẫu nhiên của câu join).
  - Bot làm được cả 2 nhiệm vụ: tới Đại hội võ thuật đăng ký giải đang mở như người chơi (đúng giải theo sức mạnh, trả vàng / ngọc) rồi đấu thật với người chơi / bot khác, theo bang vào doanh trại, nhặt / dùng mảnh giấy, đánh đệ tử Ma Vương và Pôcôlô (BotArena). Thử trên server: bot đi hết từ 18.5 tới nhiệm vụ 19 trong khoảng 1 phút rưỡi.
- **Bot kẹt ở Trại độc nhãn 3:** bot chọn map 62 (thuộc doanh trại) làm map luyện tập, vào rồi bị coi là "đang đánh doanh trại" nên đứng yên mãi. Nay bot không chọn phó bản bang làm map luyện tập; lạc vào doanh trại mà bang không đánh thì tự ra.
- **Phòng thí nghiệm Myuu (166) chui được xuống dưới map:** 2 cột viền và hàng đáy dùng ô gạch 34 nhưng `tile_set_Info` của bộ ô gạch 33 không khai báo ô này là mặt đất / tường, nên đi sát mép là rơi xuống đáy (boss Baby cũng rơi). Nay ô 34 là tường + mặt đất; client tải lại dữ liệu (vsData 28).
- **Lỗi IndexOutOfBounds ở NgocRongNamecService.removeStoneNrNamec (ảnh terminal):** xoá đá NR Namek bằng vòng lặp chỉ số trong khi luồng khu cũng thêm / xoá vật phẩm. Nay duyệt bản sao danh sách.
- **Bot đăng ký ĐHVT bị loại ngay:** danh sách thi đấu tìm người bằng Client (chỉ có người chơi thật), bot không có trong đó nên bị xoá khỏi danh sách đăng ký. Nay tìm cả bot.
- **J2ME (Dragonboy247 v7.0) lặp mô tả item:** client này đã hiện mô tả dưới vạch kẻ (gói lệnh 12), dòng mô tả gắn thêm vào chỉ số làm mô tả hiện 2 lần. Bỏ dòng gắn thêm.
- **Danh sách thách đấu Siêu hạng ghi "Top 100 Cao Thủ":** bảng 11 đối thủ ở Trọng tài dùng chung tiêu đề với bảng Top 100; nay ghi "Giải siêu hạng".
- **Siêu hạng mất hạng sau khi khởi động lại (vừa lên top 1, hôm sau về top 2):** ghi kết quả trận dùng bản nhân vật đọc lại từ database, còn bản đang online (người chơi / bot) vẫn giữ hạng cũ; lần lưu tự động sau ghi đè hạng cũ lên nên 2 người cùng hạng, khởi động lại đánh số lại thì người lên hạng bị đẩy xuống. Nay nhân vật đang online được sửa đúng bản trong bộ nhớ (hạng, thắng / thua, lịch sử, ngọc), chỉ người offline mới đọc từ database.
- **Bảng chọn cờ trên client J2ME giống APK:** soi lại mã máy Dragonboy247 v7.0: gói -103 không nằm ở bảng lệnh chính mà ở hàm nhận gói chạy trước (client có sẵn bảng "Đổi cờ" như APK), đọc mỗi lá cờ (short mã, byte số dòng, mỗi dòng short + int) đúng như server gửi cho client số lớn. Lỗi "xin chờ" trước đây do dòng chỉ số gửi sai kiểu, đã sửa từ lần sửa bảng cờ cho APK. Bỏ menu chữ / bảng kiểu cửa hàng thay thế, J2ME nhận bảng cờ thật.
- **Bot dùng đồ ngon nhất:** chấm điểm từng món (hạng set kích hoạt > thiên sứ > hủy diệt, rồi chỉ số: % tính nặng, chỉ số cộng thẳng tính nhẹ, dòng "Mặc giảm ..." trừ điểm). Áo / quần / găng / giầy / rada đổi sang món chỉ số cao hơn cùng hạng (set kích hoạt giữ nguyên để không vỡ bộ). Cải trang, cờ, pet, đeo lưng, ván bay, bóng mờ: mặc món ngon nhất trong hành trang (trước chỉ mặc khi ô trống).
- **Bot dùng và bật mảnh thẻ Rađa:** mảnh thẻ (loại 33) trong hành trang được dùng hết như bấm "Sử dụng" (đủ điều kiện thẻ trước), rồi bật 5 thẻ ngon nhất.
- **Bot dọn hành trang:** đồ mặc được mà kém hơn đồ đang mặc (hoặc khác hành tinh): đồ hạng cao / đồ không hạn dùng cất rương, đồ thường hoặc có hạn dùng thì vứt; không đụng vật phẩm khác. Hành trang còn dưới 5 ô thì mua Mở rộng hành trang (100 ngọc), rương còn 1 ô thì mua Mở rộng rương đồ (50 triệu vàng) như cửa hàng Santa.

## Đợt 132: sự kiện hè 3 làm lại theo video review
- **Quy Lão "Đổi thường"** (điểm sự kiện), đúng 10 món và giá như video: Hộp quà Cađíc VIP 99, Hộp quà Goku Day VIP 2025 99 (30 ngày), Bóng Master 99 (30 ngày), Cải Trang Chi Chi Võ Đài 449, CT Urôn Trư Bát Giới 499, Pet Hải Ly 499, Khủng Long Thơ Mộng 499, Cân Đẩu Vân Thơ Mộng 750, CT Black Goku Rose 999, Vé nhiệm vụ tháng VIP 999 (40 ngày).
- **Cửa hàng Chi Chi** như video: Pet Zịt vàng bối rối 1,5 tỉ vàng, Bóng Ultra 99 ngọc, Bóng Poke 20 triệu vàng, Hộp quà Goku Day 10 ngọc, Hộp quà Cađíc 20 triệu vàng, Rađa dò vỏ Xên 2 ngọc, Túi đựng vỏ Xên bọ hung 2 ngọc (bỏ 2 Hộp quà tháng 9).
- **3 boss Đội Hỏa Tiễn sai hình / sai máu:** Musashi, Kochiro dùng hình Cải trang Musashi / Kochiro, Meowth dùng hình Pet Meowth (trước mượn nhầm hình nên ra Picolo, Gogeta...). HP như video (Musashi 40 triệu, Kochiro / Meowth 100 triệu), đánh mất máu thật thay vì mỗi đòn 1 HP. Đồ rơi theo video: CT Kochiro HP +31%, né đòn 15%; Pet Meowth SĐ / HP +17%; Pet Pikachu SĐ / HP / KI +13%, tấn công +13% lên boss. Mỗi boss 50% rơi thêm Rác (hạn 33 ngày).
- **Rác:** bấm Sử dụng đổi 1 Rác lấy 1 Thùng rác (2 dòng chỉ số ẩn, không giao dịch; chỉ số hiện ra khi đeo). Rác không còn rơi ở quái, bỏ mục đổi 999 Rác ở Chi Chi.
- **Thùng rác:** 99 Rác đổi 1 Thùng rác (bấm Sử dụng Rác). Đeo vào, 2 dòng chỉ số ẩn mở ra 2 chỉ số ngẫu nhiên khác nhau (thử nhân phẩm): sức đánh %, HP %, KI %, chí mạng, sức đánh chí mạng, né đòn, giảm sát thương, phản sát thương, hồi HP / KI mỗi 30 giây, tiềm năng sức mạnh, vàng từ quái. Rác rơi lại ở quái (tối đa 99 / ngày), boss Đội Hỏa Tiễn rơi 5 - 10 Rác.
- **Bỏ thông báo "Bạn vừa nhận được 1 chỉ số Kilis!"** khi đánh quái ở map Cađíc (chỉ số vẫn cộng như cũ).
- **Thông báo khi mua / đổi ở cửa hàng sự kiện (Chi Chi, Quy Lão...)** như bản chính thức (video hướng dẫn sự kiện hè 2): chữ "Bạn nhận được ..." hiện trên đầu nhân vật (chỉ mình thấy), không ghi số ngày hạn dùng hay "vĩnh viễn", nhận 1 món thì không ghi "x1".

## Đợt 133: làm lại Bot learn (bot tự rút kinh nghiệm chọn map luyện tập)
Bản cũ gần như không có tác dụng: điểm map tính bằng sức mạnh tăng tuyệt đối dùng chung mọi bot (map của bot 100 tỷ luôn "tốt nhất"), chỉ ghi được khi bot tự đổi map luyện tập (bị kéo đi săn boss, nhiệm vụ... là mất lượt), map chưa thử luôn được điểm cao nhất, mỗi lần chỉ so 3 map ngẫu nhiên.
- **Kinh nghiệm theo bậc sức mạnh** (như BotBrain): mỗi bậc có bảng map riêng, bậc ít dữ liệu mượn kinh nghiệm 2 bậc kề bên.
- **Ghi lượt chắc chắn:** cứ 15 giây kiểm tra, bot đang luyện tập / làm nhiệm vụ ở map nào thì ghi lượt, rời map hoặc đổi việc là chấm ngay (từ 1 phút trở lên).
- **Điểm nhiều mục tiêu:** 8·log10(1 + ‰ sức mạnh tăng / phút) + 2·log10(1 + vàng / phút / 1 Tr) − 4 · số lần chết / phút.
- **Chọn map:** gom các map hợp sức, bỏ map chưa đi được / quá mạnh, chọn theo UCB1 (điểm + thưởng cho map ít thử), 10% ngẫu nhiên để khám phá.
- Lưu bảng bot_map_learn 5 phút / lần. Panel trang AI: "Map luyện tập tốt nhất" hiện 3 map tốt nhất của từng bậc sức mạnh; nút "Học lại từ đầu" xoá cả kinh nghiệm chọn map.

## Đợt 134: panel — trang Bang hội làm lại

- **Tổng quan:** số bang, thành viên, đang online, tổng sức mạnh; tìm theo tên bang / bang chủ / ID, sắp xếp theo sức mạnh / thành viên / cấp / ngày lập.
- **Thẻ bang:** hạng, cờ bang, cấp, khẩu hiệu, bang chủ (avatar), thành viên / online / bot / sức mạnh, 5 gương mặt thành viên.
- **Chi tiết bang (bấm thẻ):** cấp bang, Kho báu / Rắn độc / Khí gas đã qua, doanh trại hôm nay, ngọc NRSD 30 ngày, danh sách thành viên (chức vụ, sức mạnh, đóng góp, ngày vào bang).
- **Quản lý:** sửa tên / khẩu hiệu / cấp / số thành viên tối đa, đổi chức vụ (đặt bang chủ mới thì bang chủ cũ thành phó bang), đuổi thành viên (cả khi offline), giải tán bang (phải gõ đúng tên bang).
- File: `panel/PanelClan.java` (mới), `panel/PanelApi.java`, `data/panel/index.html`.

## Đợt 135: panel — trau chuốt các trang còn sơ sài

- **Bảng xếp hạng:** tab theo loại bảng, thẻ tổng quan (số người, dẫn đầu, trung bình top 10, tổng), bục top 3 có avatar, danh sách có thanh so với top 1 và khoảng cách với hạng trên, tìm trong bảng.
- **Thông báo & quà:** chọn kiểu thông báo kèm mô tả, đếm ký tự, xem trước; tặng quà gọn theo ô; EXP có nút nhanh x1/x2/x3/x5/x10; danh sách thông báo gần đây.
- **Bảo trì:** thẻ trạng thái / online / RAM / thời gian chạy, lưới công cụ (lưu, nạp lại sự kiện, nạp lại shop, gỡ chặn IP), đếm ngược bảo trì có nút chọn nhanh.
- **Nhật ký thao tác:** tách thành bảng (lúc, IP, thao tác có màu, chi tiết), lọc theo nội dung và loại thao tác, thẻ thống kê.
- **Nạp thẻ:** thống kê thẻ / tiền thành công, hiện tên tài khoản, nhà mạng, trạng thái có màu, lọc.
- **Bản đồ:** thẻ thống kê, lọc theo hành tinh, sắp theo số người / NPC, chỉ map có người.
- **Quái, Ký gửi, Tài khoản:** kiểu di chuyển của quái, HP rút gọn; ký gửi hiện giá + trạng thái đang bán / đã bán; tài khoản chưa đăng nhập không còn hiện ngày 2002.
- **Truy vấn SQL:** câu lệnh mẫu, Ctrl+Enter, số dòng + thời gian chạy, tải kết quả CSV.
- File: `data/panel/index.html`, `panel/PanelApi.java` (nạp thẻ kèm tên tài khoản).

## Đợt 136: hào quang, Siêu hạng, chat thế giới, chim nhắc set kích hoạt, xoá tài khoản

- **Hào quang đặc biệt bị ngược:** client chỉ vẽ lớp sau (`aura_X_0`) khi ô "Hào quang đặc biệt" được tích, lớp trước (`aura_X_1`) khi bỏ tích; phần lớn aura (thẻ radar...) chỉ có lớp trước nên tích thì mất, bỏ tích lại hiện. Gộp 2 lớp thành `aura_<X+1000>_0` (lớp trước để ảnh trống), server gửi id + 1000 (`Player.getAura`) → tích là hiện, bỏ tích là ẩn. Dùng id mới để máy người chơi tải ảnh mới, không vướng ảnh cũ đã lưu. Công cụ: `tools/aura_merge.py` (tự dò số khung, kết quả ở `data/img_by_name/aura_merged.txt`).
- **Siêu hạng (map 113):** người chơi bị đối thủ hạ không chết thật nữa mà thua như ĐHVT 23 → trận kết thúc ngay và được đưa xuống đài (trước đây chết rồi vẫn đứng trên đài).
- **Danh sách Siêu hạng:** thông tin từng người như bản chính thức: `HP / Sức đánh / Giáp / Win x Lose y` + 3 trận gần nhất ("Hạ abc 2gi trước"), thay cho "1:1". Lịch sử chỉ giữ 5 trận.
- **Chat thế giới:** chỉ hiện cải trang + avatar, không hiện đeo lưng.
- **Con báo tin theo hành tinh + nhắc hạn set kích hoạt:** con báo tin của client (bong bóng "Bạn nhận được ..." khi nhặt / nhận vật phẩm) trước đây là con tím Xayda cho mọi hành tinh; nay Trái Đất là mèo trắng (281/361/351), Namếc con xanh (512/513/536), Xayda con tím (514/515/537) như v10 (`Service.CON_MEO`). Lời nhắc "Thời gian tìm set kích hoạt đến ..." (mầm) do chính con này nói thay cho đệ tử.
- **Panel → Tài khoản:** nút Xoá (gõ đúng tên tài khoản để xác nhận): xoá tài khoản + mọi nhân vật và dữ liệu đi kèm (player_extra, siêu hạng, ký gửi, sự kiện...), đưa nhân vật ra khỏi bang. Không xoá tài khoản bot và nhân vật đang là bang chủ; đang online thì bị kick trước.
- File: `player/Player.java`, `server/Manager.java`, `matches/dai_hoi_vo_thuat/SuperRank.java`, `SuperRankService.java`, `database/SuperRankDAO.java`, `player/SuperRank.java`, `services/ChatGlobalService.java`, `shop/ShopService.java`, `panel/PanelApi.java`, `data/panel/index.html`, `tools/aura_merge.py`, `data/img_by_name/*`.

## Đợt 137: Rồng Xương hiện hình, thông báo nhặt vật phẩm, Cađíc M hết quay đầu, mô tả Cỏ bốn lá

- **Rồng Xương làm như Rồng Băng:** lệnh gọi rồng loại 1 của client (quả cầu sáng, chớp trắng, trời tối, rồng hiện tại chỗ gọi như video); zone.shenronType = 51 nên khi client xin hình hiệu ứng 25 server trả hình Rồng Xương (hiệu ứng 51), giống Rồng Băng trả hình 59 / 60. Đẩy thêm hình rồng xương cho hiệu ứng 25 phòng client đã nhớ hình rồng Namếc, rồng đi thì trả lại hình gốc. Rồng đi: chớp trắng, trời sáng lại, khung giấy "Điều ước ... tạm biệt" nút OK. Câu xác nhận "Ngươi có chắc muốn ước ?".
- **Thông báo nhặt vật phẩm (như v10, trừ vàng / ngọc / hồng ngọc):** gói nhặt (-20) với vật phẩm không phải trang bị thiếu hẳn dòng chữ nên client đọc lệch, không hiện "Bạn nhận được ..."; nay trang bị "<tên> ngon...", vật phẩm khác "Bạn nhận được <tên>" (con báo tin nói).
- **Cađíc M (Sa mạc hoang vu) quay vòng vòng:** vùng di chuyển bị ép về 0 mỗi lần khởi động (Đợt 125) nên client cho quái đi qua lại tại chỗ, quay đầu liên tục. Trả về như v10: quái đi lại (loại 1), vùng di chuyển 33, tốc độ 1 như các quái thường; bỏ lệnh ép về 0 (vsData 30 để client tải lại).
- **Mô tả Cỏ bốn lá** đúng tác dụng thật: "30 phút/lá (cộng dồn tối đa 500 phút): +50% rơi đồ kích hoạt từ quái" (cột mô tả tối đa 75 ký tự; mặc đủ cải trang, pet, đeo lưng, ván bay thì x3).
- File: `services/shenron/RongXuong.java`, `map/Zone.java`, `database/Dot133Migration.java`, `server/Manager.java`, `data/DataGame.java`.

## Đợt 138: shop Hỗ trợ, E10, gói rađa dò ngọc, bot cầm ngọc Namếc

- **Cửa hàng Santa tab Hỗ trợ xếp lại theo nhóm:** Tự động luyện tập 1-3, Giáp tập luyện 1-4 (ngọc), Giáp tập luyện 1-3 (vàng), Cỏ bốn lá, Bùa x2, Năng lượng E10, Phiếu sao vàng, Gia hạn mầm, Loa thế giới, Loa liên vũ trụ, Vé riêng tư (Dot133Migration.sortHoTro, đặt create_time vì shop xếp theo cột này).
- **Năng lượng E10 bấm Sử dụng không có tác dụng:** id 2035 thiếu trong danh sách vật phẩm thời gian. Nay dùng như Cuồng nộ / Bổ huyết: mất 1 cái, hiện ô thời gian 10 phút (cộng dồn), có lại khi đổi map / vào lại.
- **Gói 10 Rađa dò ngọc (loại 25) bị nhét vào ô sách tuyệt kỹ:** vật phẩm loại 25 tự mặc vào ô 10 trước khi xử lý theo id. Nay gói rađa chỉ mở bảng vị trí 7 viên ngọc Namếc, không mặc.
- **Bot mang ngọc rồng Namếc sang map khác:** bot đổi map bằng đường riêng (goToMap) không kiểm tra ngọc. Nay ra khỏi vùng ngọc Namếc thì rơi ngọc lại như người chơi, đi trong vùng thì cập nhật vị trí ngọc cho rađa.
- File: `services_func/UseItem.java`, `services/ItemTimeService.java`, `map/service/ChangeMapService.java`, `database/Dot133Migration.java`.

## Đợt 139: làm lại đổi đệ tử 2 theo video

- **Bình hút năng lượng** (3000 Kilis, đệ ≥ 40 tỷ): đệ còn mặc đồ thì báo "Hãy thu lại trang bị từ đệ tử trước khi đổi." (con báo tin), không đổi.
- Đệ tử 2 có **hành tinh ngẫu nhiên**, hình theo hành tinh: Trái Đất = Uub, Namếc = Jiren, Xayda = Kid Beer (trước lấy hành tinh của sư phụ nên hình và hành tinh lệch nhau).
- Lúc mới đổi: 40 tỷ sức mạnh ("Thần <hành tinh> cấp 2"), HP/KI 650000, sức đánh 31200, giáp 2204, chí mạng 6.
- 4 chiêu cấp 1 theo hành tinh:
  - Trái Đất: Dragon, Kamejoko, Tái tạo năng lượng, Đẻ trứng
  - Namếc: Demon, Antomic, Tái tạo năng lượng, Khiên năng lượng
  - Xayda: Galick, Masenko, Kaioken, Đẻ trứng
- Chiêu 5 mở ở **60 tỷ** (trước là 40 tỷ), ô khoá ghi "Cần 60 tỉ sức mạnh để mở".
- **Đổi đệ tử 2** (Santa > Cửa hàng, 999 ngọc, đứng sau "Đặt tên đệ tử", Dot139Migration):
  - Khi dùng, hiện ô nhập "Bạn có chắc muốn đổi đệ tử ? / Hãy thu lại trang bị của đệ tử trước. / Nhập OK để xác nhận:".
  - Nhập OK thì đổi sang đệ tử 2 khác ngẫu nhiên, giữ sức mạnh.
  - Chỉ dùng được khi đã có đệ tử 2 và đệ không mặc đồ.
- Bot tự thu đồ của đệ về hành trang trước khi dùng bình hút.

### Đợt 139b: chỉ số đệ tử 2 theo đệ tử 1, ẩn món đổi đệ trong Santa

- Đổi đệ tử 1 sang đệ tử 2 (Bình hút năng lượng): HP, KI, sức đánh, giáp, chí mạng gốc = của đệ tử 1 +30%.
  - HP và KI gốc tối đa 747k, sức đánh gốc tối đa 33800.
  - Đổi lại bằng "Đổi đệ tử 2" thì giữ nguyên chỉ số gốc, không cộng 30% lần nữa.
- Mức cộng tiềm năng tối đa của đệ tử 2 = mức của đệ tử 1 +30% (trần 747k / 33800). Giáp và chí mạng vẫn theo mức cũ.
- Santa: chưa có đệ tử 2 thì ẩn "Đổi đệ tử 2"; đã có đệ tử 2 thì ẩn "Đổi đệ tử". Mua qua gói tin cũng bị chặn.
- Dùng Bình hút năng lượng: hiện hiệu ứng mở giống Capsule kì bí (icon bình hút chuyển thành mặt đệ tử 2 mới), không còn câu chào / thông báo đổi đệ. "Đổi đệ tử 2" cũng không còn câu chào.

### Đợt 139c: giáp tập luyện 5, map Phòng thí nghiệm, câu chào đệ tử 2

- **Giáp tập luyện cấp 5** (thưởng sự kiện) thiếu dòng "Hiệu lực trong # phút", nên mặc tập mà tháo ra không được cộng sức đánh.
  - Quà sự kiện giờ có sẵn dòng này.
  - Giáp đã có trong hành trang sẽ tự được bổ sung khi mặc vào.
- **Phòng thí nghiệm Myuu (166):** đi ngang vào chân bậc đá cao hơn thì rơi xuyên xuống đáy map.
  - Nguyên nhân: bộ ô gạch 33 khai báo tường sai ô.
  - Nay theo bố cục bộ 32: mép trái 1/6/11/16/21, mép phải 5/10/15/20/25. vsData 31 để client tải lại.
- Đổi sang đệ tử 2: đệ lại nói "Xin hãy thu nhận con làm đệ tử" (vẫn giữ hiệu ứng mở như Capsule kì bí).

### Đợt 139d: Santa xếp đúng theo ảnh bản chính thức

- **Cửa hàng** (Dot139Migration, chạy mỗi lần khởi động), từ trên xuống:
  1. Mảnh vỡ bông tai 49 (số lượng 10)
  2. Đá xanh lam 149
  3. Nâng kỹ năng 4/3/2/1 đệ tử (500/150... như cũ)
  4. Đổi đệ tử 100 (chỉ người có đệ tử 1 thấy)
  5. Đặt tên đệ tử 20
  6. Đổi đệ tử 2 999 (chỉ người có đệ tử 2 thấy)
  7. Thỏi vàng 37tr vàng
  8. Rađa kho báu 2
  9. Cap thời trang 5 ngày 150tr vàng, Cap thời trang 7 ngày 99
  10. Lọ nước phép 50
  11. Cá Chà Bá 1999 (SĐ+12%)
  12. Bìa sách 10tr vàng
  13. Kìm bấm giấy 20 ngọc, Bùa giám định 20 ngọc
  14. Môtô Bun ma 2499 (HP+7%)
  15. Chìa khóa vàng 2
  16. Cánh thiên thần 3 (Đệ) 5999 (2 dòng chỉ số ẩn, dành cho đệ tử 2)
  17. Khẩu trang 2 (tấn công +10% khi đánh quái)
  - Trang sách cũ không còn bán ở tab này.
- **Hỗ trợ** (Dot133Migration.HO_TRO), từ trên xuống:
  1. Năng lượng E10
  2. Phiếu sao vàng may mắn
  3. Gia hạn mầm
  4. Giáp tập luyện cấp 4
  5. Loa to thế giới, Loa to liên vũ trụ
  6. Cỏ bốn lá
  7. Bùa x2 tn,sm đệ tử
  8. Tự động luyện tập 1/2/3
  9. Giáp tập luyện 1/2/3 (ngọc), Giáp tập luyện 1/2/3 (vàng)
  10. Vé riêng tư
  - Loa to và Bùa x2 có dòng "Không thể giao dịch".

### Đợt 139e: Vé riêng tư, Môtô Bun ma, hình Uub, avatar Kid Jiren

- **Hỗ trợ:** Vé riêng tư lên trên Gia hạn mầm, chỉ người còn mầm mới thấy và mua được.
- **Môtô Bun ma** theo ảnh bản chính thức: HP+7%, KI+7%, Dùng để bay không tốn KI, 1 dòng chỉ số ẩn.
- **Đệ Uub vỡ hình:** part 946-948 (đầu/thân/chân Uub) đã bị ghi đè bằng hình khác (icon 11625…).
  - Nay trả lại như v10 (icon 8586-8616), ảnh đại diện 8617.
  - vsData 32 để client tải lại.
- **Kid Jiren:** đầu trong bảng đệ quá to do ảnh đại diện 8094 bản x2/x3/x4 bị phóng gấp 3 lần (x2 là 306×264).
  - Nay đúng tỉ lệ với bản x1 (x2 102×88).
  - vsRes 6 để client tải lại ảnh.

### Đợt 139f: chiêu combo của đệ tử khó ra hơn rõ rệt

| Ô chiêu | Trước | Nay |
|---|---|---|
| Chiêu 2 | Kamejoko / Masenko / Antomic 33/33/34% | 8/46/46% |
| Chiêu 3 | Thái dương hạ san / Tái tạo năng lượng / Kaioken 30/40/30% | 8/8/84% |
| Chiêu 4 | Biến khỉ / Đẻ trứng / Khiên năng lượng 10/70/20% | 3/72/25% |

- Áp dụng khi đệ lên sức mạnh mở chiêu, khi ước rồng đổi chiêu đệ, và khi ước Rồng Xương đổi chiêu (trước chọn đều 1/3).
- Đệ tử 2 vẫn có bộ chiêu cố định theo hành tinh như video.
- Hạ thêm: chiêu 2 Kamejoko 5% (Masenko 50%, Antomic 45%); chiêu 3 Thái dương hạ san 5%, Tái tạo năng lượng 5%, Kaioken 90%; chiêu 4 Biến khỉ 2% (Đẻ trứng 73%, Khiên 25%).
- Chốt lại theo yêu cầu: mỗi chiêu ngon **13%**.
  - Chiêu 2: Kamejoko 13%, Masenko 44%, Antomic 43%.
  - Chiêu 3: Thái dương hạ san 13%, Tái tạo năng lượng 13%, Kaioken 74%.
  - Chiêu 4: Biến khỉ 13%, Đẻ trứng 62%, Khiên năng lượng 25%.

### Đợt 139g: web panel mục Đệ tử

- Mục mới **Người chơi > Đệ tử** (API `pets/page`): danh sách đệ tử của mọi tài khoản, tìm theo tên / ID nhân vật, lọc theo loại đệ (đệ tử 2, đệ thường, Mabư, Uub, Kid Beer, Kid Jiren).
- Mỗi dòng hiện:
  - sư phụ (bấm để mở hồ sơ), ảnh đệ, loại đệ + hành tinh, sức mạnh
  - chỉ số gốc HP / KI / sức đánh / giáp / chí mạng; đang online thì thêm chỉ số đang có
  - các chiêu kèm cấp, đồ đang mặc
- Người đang online lấy dữ liệu trực tiếp, còn lại đọc từ database.

### Đợt 139h: tài khoản admin không lên bảng xếp hạng nào

- **Trong game:** loại nhân vật của tài khoản `is_admin = 1` (`Manager.NOT_ADMIN`) khỏi các top:
  - máy đấm (Trái Đất / Namếc / Xayda), thách đấu Whis, Võ đài sinh tử, top sự kiện cũ
  - top bang Bản đồ kho báu / Khí gas / Con đường rắn độc
- **Đua top sự kiện theo mùa:** admin không được cộng điểm. Điểm cũ của admin bị xoá khi khởi động.
- **Siêu hạng:** admin không được xếp hạng khi đăng nhập. Chỗ cũ của admin bị xoá và các hạng sau dồn lên (Dot139Migration).
- **Web panel:** Bảng xếp hạng (sức mạnh, nạp, sự kiện, hộp đen) và đua top sự kiện không còn admin.
- **Trang web người chơi:** top sức mạnh không còn admin.

### Đợt 139i: Cađíc M hết quay vòng vòng

- **Nguyên nhân:** client cho quái đi qua lại trong ±`range_move` pixel quanh điểm xuất phát (Mob.cs). 33px quá ngắn so với thân Cađíc M, vừa nhích đã chạm mép quay đầu nên nhìn như xoay vòng.
- **Sửa:** cả 2 mẫu Cađíc M (95 và 118) nới vùng đi lên 100px (Dot133Migration, chạy mỗi lần khởi động). vsData 33 để client tải lại.

### Đợt 139j: chibi xuất hiện ít, con báo tin hết bị che

- **Nguyên nhân:** chibi bay theo người chơi được bốc 20% **mỗi giây**, nên chibi hết 10 phút là vài giây sau lại có con mới, gần như lúc nào cũng có. Chibi bay đúng chỗ con báo tin nên che mất con báo tin (nhìn như mất thông báo).
- **Sửa:** nay mỗi phút chỉ bốc 1 lần với tỉ lệ 3%, trung bình khoảng 33 phút mới gặp 1 con.

### Đợt 139k: Cađíc M vừa phải, con báo tin khi đổi quà cửa hàng sự kiện

- **Cađíc M (95, 118):** vùng 100px tốc độ 1 thì đi lê thê, chồng lên nhau. Nay vùng 50px, tốc độ 2 (như quái đi lại thường). vsData 34.
- **Đổi quà ở cửa hàng sự kiện (Quy Lão, Chi Chi...):** "Bạn nhận được ..." trước gửi dạng nhân vật tự chat (`chatJustForMe(pl, pl)`). Client chỉ vẽ con báo tin cho thông báo không gắn nhân vật, nên chỉ có bong bóng chữ. Nay gửi bằng `sendThongBao` để con báo tin nói.
- Kiểm tra: gói đăng nhập gửi đúng con báo tin theo hành tinh (Trái Đất 281/361/351). Ảnh ghép Big x2/x3/x4 đúng hình mèo trắng / chim xanh / dơi tím. Con rồng xanh ở ảnh trước là chibi (icon 5001), không phải con báo tin.

### Đợt 139l: Cađíc M — lỗi gốc là client không tải lại mẫu quái

- Mẫu quái (loại, vùng đi, tốc độ) gửi trong gói bản đồ (`DataGame.updateMap`), gắn với **vsMap** chứ không phải vsData. Các lần chỉnh vùng / tốc độ Cađíc M trước đó không tới được client: client vẫn dùng mẫu quái cũ đã lưu.
- Nay Cađíc M (95, 118) để như đa số quái đi lại: vùng 33px, tốc độ 2. vsMap 9 để client tải lại thật.
- Đã kiểm tra: gói bản đồ gửi về có vsMap 9, Cađíc M hp 6.000.000, vùng 33, tốc độ 2.

### Đợt 139m: Cađíc M đi giật giật (ảnh x4)

- `data/mob/x4/95` là bộ hình mới (giống mẫu 118). Bộ hình này cần bảng khung hình riêng cho đứng / đi / đánh (byte loại 2 + bảng).
- Đợt sửa map đứng hình trước chỉ đổi byte về 0 mà không chép bảng. Client dùng thứ tự khung mặc định không khớp bộ hình: lúc đi nhảy lẫn sang tư thế khoanh tay, nhìn giật giật.
- Nay x4/95 dùng nguyên dữ liệu x4/118: loại 2 + bảng 7 động tác. Đã kiểm tra bảng đọc trọn 83/83 byte theo `readFrameBoss` của client, không lặp lại lỗi đứng hình.
- Client không lưu ảnh quái, đăng nhập lại là nhận ảnh mới.
- Thu hẹp vùng đi Cađíc M (95, 118) xuống 20px, tốc độ 2 giữ nguyên. vsMap 10. Đã kiểm tra gói bản đồ gửi về vùng 20.

### Đợt 139n: cho phép bot làm gì, boss Halloween rơi đồ hiếm, máy dò NR sự kiện, giỏ đựng ngọc bí

- **Panel > Bot > Cho phép bot làm gì:** bật / tắt từng việc, lưu ở `bot_setting` (`allow_<việc>`), API `bot/perms`, `bot/perm`. Tắt việc nào thì bot không chọn việc đó nữa; tắt hết thì bot vẫn đi luyện tập. Các việc:
  - luyện tập, săn boss, săn đệ (Broly), NRSD, úp set kích hoạt / doanh trại, PK
  - làm nhiệm vụ, giải Siêu hạng / ĐHVT 23, Hirudegarn / hút Kilis / up bông tai
  - úp vàng, mua hộp đua top
- **Boss Halloween Ma trơi, Dơi, Bí ma** (đã có trong sự kiện Halloween, mỗi loại 10 con): hạ boss có 20% rơi CT Lý Tiểu Nương Bikini (1512) hoặc Pet Đầu Quỷ (2114), hạn 7-15 ngày, 5% vĩnh viễn.
- **Bí ngô 1-7 sao (ngọc rồng bí):**
  - Rơi từ cả 3 boss trên (trước chỉ Ma trơi, Dơi), tỉ lệ 50%, cần có Giỏ đựng ngọc bí.
  - Giỏ không còn mất lúc boss chết mà **mất khi nhặt** Bí ngô (`ItemMap.needItem`, `Zone.pickItem`).
- **Máy dò Ngọc rồng sự kiện (1115):** trước dùng không có tác dụng. Nay mỗi máy 30 phút (cộng dồn) x2 tỉ lệ rơi Bí ngô 1-7 sao từ boss, có ô thời gian. Thời gian còn lại mất khi thoát game.
- Năng lượng E10 và Máy dò Ngọc rồng sự kiện **không mất thời gian còn lại khi thoát game**: lưu ở `data_item_time` ô 30 (E10) và ô 31 (máy dò), trước đây 2 ô này để trống là 0. Đã thử: dùng xong thoát, vào lại vẫn còn máy dò 1794 giây, E10 591 giây.

### Đợt 139o: trang web người chơi theo giao diện cộng đồng (nền kem, đầu trang nâu)
- `data/web/index.html` đổi sang giao diện từ bản mẫu anh gửi: nền kem, thanh trên cùng, đầu trang nâu với logo "Chú Bé Rồng", menu dạng nút (mục đang mở màu cam, Nạp ngọc viền). Trang chủ có ảnh lớn lễ hội, nút tải game / nạp / tìm hiểu, 4 lối tắt (Tải game, Nạp ngọc, Diễn đàn, Trung tâm hỗ trợ), sự kiện dạng thẻ có ảnh, top sức mạnh và thẻ chào mừng. Trang Giới thiệu dùng ảnh động 3 hành tinh. Chân trang nâu đậm. Mọi chức năng cũ (đăng nhập, diễn đàn, phiếu, nạp QR / thẻ cào) giữ nguyên.
- Ảnh giao diện để trong `data/web/assets/`, server web phục vụ qua `/assets/<tên>`. Chỉ nhận tên file gồm chữ, số, `_` và `-` với đuôi png / gif / jpg / webp, nên không đọc được file ngoài thư mục này.
- Đã thử: trang chủ, giới thiệu, nạp và diễn đàn trên máy tính và điện thoại (390px) không lỗi JS và không tràn ngang; `/assets/..%2fx.png` và `/assets/a.html` trả về 404.

### Đợt 139p: bảng giá nạp ngọc theo ảnh "Bảng giá nạp"
- NPC Bò Mộng (Đổi ngọc) nay đổi theo bảng: 10.000đ = 13 ngọc, 20.000đ = 32, 50.000đ = 91, 100.000đ = 195, 200.000đ = 455, 500.000đ = 1.430, 1.000.000đ = 3.250. Trong đợt khuyến mãi nạp x3 dùng cột X3: 32 / 82 / 231 / 495 / 1.155 / 3.630 / 8.250. Chỉ nhận đúng 7 mệnh giá này, bảng hiện ngay trong khung nhập (`Input.NAP_GEM`). Vé tặng ngọc và điểm sự kiện vẫn tặng như cũ.
- Khuyến mãi x3 không còn nhân số dư lúc nạp trên web (trước đây nạp 10.000đ được cộng 30.000đ). Nay số dư cộng đúng số tiền nạp, x3 tính lúc đổi ngọc, để không bị nhân 2 lần.
- Trang Nạp ngọc trên web có bảng giá (mệnh giá / X1 / X3); ô lối tắt ở trang chủ đổi thành "10.000đ = 13 ngọc".

### Đợt 139q: bỏ Nạp Ngọc ở Bò Mộng
- Menu Bò Mộng (map 47 / 84) chỉ còn Nhiệm vụ hàng ngày, Nhiệm vụ thành tích, Từ chối. Không còn nút đổi số dư ra ngọc ở đây.

### Đợt 139r: nạp trên web cộng ngọc thẳng vào nhân vật
- Duyệt nạp (SePay tự duyệt, thẻ cào, admin duyệt trên panel) nay cộng ngọc xanh thẳng vào nhân vật theo bảng giá (`Input.NAP_GEM`, cột X3 khi khuyến mãi nạp x3). Số tiền không tròn mệnh giá được chia theo mệnh giá lớn trước (30.000đ = 32 + 13 ngọc). Phần lẻ dưới 10.000đ để lại ở số dư (`account.vnd`); `tongnap` vẫn cộng đủ số tiền.
- Đang online: trong game báo "Bạn đã nạp # ngọc vào tài khoản". Đang offline: cộng vào `data_inventory` của nhân vật. Tài khoản chưa có nhân vật: giữ toàn bộ tiền ở số dư như trước.
- Bỏ form đổi ngọc cũ (`TRADE_GEM`). Ghi chú phiếu nạp và kết quả duyệt trên panel ghi rõ số ngọc đã cộng. Trang Nạp ngọc trên web sửa lời giải thích.
- Đã thử: duyệt 35.000đ cho tài khoản offline thì ngọc 1.899 lên 1.944 (+45), số dư còn 5.000đ, tổng nạp 35.000đ.

### Đợt 139s: nạp lúc offline, vào game mới cộng ngọc và báo
- Nạp lúc nhân vật offline: ngọc giữ ở cột mới `web_topup.gem_pending`, không ghi thẳng vào `data_inventory` nữa. Khi vào game (`Controller`, sau thông báo đăng nhập) `WebServer.claimPendingGem` cộng hết và báo "Bạn đã nạp # ngọc vào tài khoản". Mỗi phiếu chỉ lấy 1 lần (`update ... where gem_pending > 0`). Bỏ được rủi ro lần lưu lúc thoát game ghi đè số ngọc; tài khoản chưa có nhân vật cũng nhận ngọc khi tạo xong và vào game.
- Cột thêm tự động lúc khởi động (`Dot139Migration`).
- Đã thử: duyệt 100.000đ khi offline thì `gem_pending` = 195. Đăng nhập: hiện "Bạn đã nạp 195 ngọc vào tài khoản", ngọc 705.426 lên 705.621, `gem_pending` về 0.

### Đợt 139t: nâng cấp "Cho phép bot làm gì"
- **Thêm 6 quyền** (tổng 17): Buôn bán (ký gửi, nhận giao dịch với người chơi), Bang hội & doanh trại, Chat (bản đồ + thế giới), Sắm / mặc đồ, nâng chiêu đệ, chế đồ thiên sứ (`BotGear.step`), Ép sao, bông tai, đổi đệ, mở hộp quà (`BotEndgame.step`), Nhặt đồ dưới đất.
  - Tắt Buôn bán: bot từ chối giao dịch ("mình không giao dịch đâu").
  - Tắt Chat: chặn ở `Service.chat` / `ChatGlobalService.chat`, chat1 nếu người nói là bot.
- **Khung giờ cho từng việc** (vd `20-23`, `22-2` là qua đêm; để trống là cả ngày): ngoài giờ bot không chọn việc đó.
- **Tối đa số bot làm cùng lúc** cho Săn boss, Săn đệ, NRSD, Úp SKH, PK: đủ số thì bot khác chọn việc khác.
- **Quyền riêng từng bot:** nút "Quyền" ở danh sách bot. Mỗi việc chọn Theo chung / Cho phép / Cấm, lưu ở bảng `bot_perm`, đè lên cài đặt chung.
- **Mẫu cài sẵn** (cho chung hoặc từng bot): Bật hết, Chỉ cày, Săn boss, Hiếu chiến, Buôn bán & giao lưu, Tắt hết (chỉ luyện tập). Có nút "Theo chung hết" cho từng bot.
- API panel: `bot/perms?id=`, `bot/perm` (thêm `id`, `on: -1` = theo chung), `bot/permcfg`, `bot/preset`, `bot/permreset`.
- Đã thử: đặt / đọc khung giờ và giới hạn; khung giờ sai bị từ chối và không đổi gì; quyền riêng, mẫu cài sẵn cho 1 bot, reset; giao diện panel và hộp Quyền không lỗi JS.
- Chưa thử: giới hạn số bot săn boss lúc chạy thật, vì bot máy thử còn cấp thấp, chỉ luyện tập / làm nhiệm vụ.

### Đợt 139u: chat thế giới của bot không lặp nữa
- Trước: 10 câu cố định, mỗi bot khoảng 40 phút 1 câu. Nhiều bot cộng lại thành kênh thế giới lặp liên tục.
- Nay `BotWorldChat`:
  - **Ghép câu từ mẫu:** 7 nhóm (rủ săn boss, rủ đi cùng, mua bán, bang hội, kể chuyện / khoe, hỏi han, tán gẫu), khoảng 60 mẫu.
  - **Điền theo tình huống thật của bot:** bản đồ, khu, việc đang làm, tên bang, sức mạnh, giờ trong ngày, tên boss và vật phẩm ngẫu nhiên, cộng đuôi câu ("ae", "nha", ":))"...).
  - **Không lặp:** không nói lại câu trùng 60 câu gần nhất.
  - **Nhịp chung:** cả server tối đa 1 câu bot mỗi 1 - 3 phút, nhiều bot cũng không dồn kênh.
  - **Đáp người chơi thật:** người chơi thật chat thế giới thì khoảng 35% có 1 bot đáp lại sau 5 - 25 giây, theo từ khoá (boss, bang, nrsd, bán, mua, pk, chào) hoặc câu chung.
- Chat thế giới của bot không còn phụ thuộc quyền "Ép sao, bông tai..."; chỉ theo quyền Chat.
- Đã thử: 7 phút chạy máy thử ra các câu khác nhau như "khuya rồi còn ai on không haha", "ai đi khí gas không", "vừa lên 7,8 Tr sức mạnh =))", cách nhau 1 - 3 phút. Chưa thử phần bot đáp người chơi thật.

### Đợt 139v: giao việc cho từng bot
- Nút "Quyền" ở danh sách bot đổi thành "Điều khiển", thêm mục **Giao việc** (`bot/job`):
  - **Việc có thể giao:** Luyện tập, Làm nhiệm vụ, Săn boss, Săn đệ, NRSD (lúc đang mở), Úp SKH / doanh trại, PK, Úp vàng, Giải Siêu hạng / ĐHVT 23, Hirudegarn / Kilis / bông tai.
  - Có thể đặt số phút (0 = làm đến khi đổi). Nút "Trả về tự do".
  - Bot làm đúng việc được giao, bỏ qua quyền và giới hạn số bot (`BotWorld.doJob`, gọi đầu `switchActivity`). Giao xong bot đổi việc ngay lượt kế.
  - Chỉ giữ trong bộ nhớ: khởi động lại server thì bot về tự do.
- **Làm ngay 1 lần** (`bot/once`, chạy ở luồng bot `socialTick`):
  - Mua & mở hộp đua top: `botBuyTopItems` rồi mở hộp quà; cần đủ ngọc / vàng và đang có đua top.
  - Mở hết hộp quà trong hành trang.
  - Sắm / mặc đồ tốt nhất: `BotGear.stepNow`, bỏ thời gian chờ.
  - Chat thế giới 1 câu: bỏ nhịp chung và thời gian chờ 30 giây.
- Tách đoạn bắt đầu hoạt động thành `startAction` để dùng chung cho bộ não và giao việc.
- Đã thử: giao PK 5 phút cho bot brolydark thì 10 giây sau đang "PK"; trả về tự do; việc sai tên bị từ chối; bot chưa vào game thì báo "Bot chưa vào game"; lệnh chat 1 câu ra chat thế giới; giao diện hộp Điều khiển không lỗi JS.

### Đợt 139w: đưa giao diện web mới lên Cloudflare Worker
- `cloudflare/worker.js` đóng gói luôn ảnh giao diện `data/web/assets/*` và phục vụ ở `/assets/<tên>` (chỉ tên có trong danh sách, `Object.hasOwn`). Trước đây Worker chỉ có `index.html`, nên giao diện mới mất logo / ảnh trên Cloudflare.
- `deploy_worker.sh`: bỏ trống `PROXY_KEY` thì giữ `BACKEND_URL` / `PROXY_KEY` đã đặt trên Cloudflare (`keep_bindings`), chỉ cập nhật giao diện. Mỗi lần chạy tự gửi kèm ảnh trong `data/web/assets`.
- `build.sh` (Cloudflare Pages) chép thêm `assets/` vào `public/`.
- Đã đưa lên worker `nro-web` (13/11 23:59 UTC). Kiểm tra qua API: bản trên Cloudflare có giao diện mới (`game-hero`, bảng giá nạp) và đủ 11 ảnh; 2 biến `BACKEND_URL`, `PROXY_KEY` vẫn còn.

### Đợt 139x: trang Nạp ngọc gọn lại, sửa tràn ngang trên điện thoại, "Máy chủ chưa mở nạp"
- **Tràn ngang khi đã đăng nhập:** ô số dư to (số dư + tổng nạp cỡ chữ lớn, không xuống dòng) đẩy trang rộng hơn màn hình. Nay thay bằng các nhãn nhỏ tự xuống dòng: Tài khoản, Tổng đã nạp, Số dư (chỉ hiện khi còn số dư cũ / tiền lẻ). Đầu trang chỉ còn tên tài khoản.
- **Bố cục:** khung nạp nằm trước, bảng giá gọn hơn nằm cạnh (máy tính) hoặc bên dưới (điện thoại), lịch sử nạp ở cuối. Trên điện thoại lịch sử hiện từng thẻ (giờ, số tiền / cách, trạng thái) thay vì bảng bị cắt. 2 nút "Chuyển khoản" / "Thẻ cào" nằm cùng hàng. Chuyển khoản có thêm mệnh giá 1.000.000đ.
- **"Máy chủ chưa mở nạp":** VPS chưa điền `web.bank.code/account/owner`. Thẻ cào cũng bị ẩn vì chưa có cổng gạch thẻ, trong khi cấu hình ghi "để trống partner = admin tự kiểm tra thẻ".
  - Nay tab Thẻ cào luôn mở: chưa có cổng thì ghi chú "ban quản trị kiểm tra rồi cộng ngọc", admin duyệt ở panel.
  - Web server tự đọc lại `Config.properties` khi file đổi, nên điền tài khoản ngân hàng ở panel > Cấu hình là có chuyển khoản QR ngay, không cần khởi động lại.
- Đã thử (390px và 1280px, đã đăng nhập): không tràn ngang, không lỗi JS.

### Đợt 139y: Config.properties trên VPS tự có mục cấu hình mới
- **Nguyên nhân:** bộ tải repo cố ý giữ nguyên `Config.properties` trên máy (cấu hình riêng, `-keep`). Vì vậy mục mới (`web.bank.*`, `web.card.*`, `web.download.*`, `web.sepay.apikey`...) không bao giờ có trên VPS, panel > Cấu hình cũng không hiện để điền.
- **Thêm `Config.default.properties`** (mẫu, bộ tải repo cập nhật bình thường). Mỗi lần khởi động `ConfigMerge` thêm vào cuối `Config.properties` các mục mẫu có mà file chưa có, kèm dòng ghi chú ngay phía trên, dưới dòng `#--- Them tu dong ... ---`. Không sửa mục đã có.
- **Panel > Cấu hình sửa được thêm:** `event.active`, link tải game, ngân hàng, SePay API key, cổng thẻ cào. Ẩn giá trị (`******`) cả các khoá bí mật (`web.proxy.key`, `*apikey`, `*partner_key`), trước đây chỉ ẩn mật khẩu.
- Nạp qua web (ngân hàng, thẻ) áp dụng ngay sau khi lưu, nhờ Đợt 139x.
- Đã thử: xoá các mục web.* khỏi Config.properties máy thử rồi khởi động thì được thêm lại đủ kèm ghi chú. Lưu ngân hàng ở panel thì `topup/info` có chuyển khoản ngay, không khởi động lại.

### Đợt 139z: lỗi NullPointerException ở giải Siêu hạng, webhook SePay qua Cloudflare Worker
- **Lỗi trong ảnh** (`Service.setPos0` ← `SuperRank.handleMatchStart`, "Cannot assign field x because location is null"): người chơi thoát game đúng lúc trận Siêu hạng bắt đầu, nhân vật đã bị huỷ (location = null) nhưng trận vẫn chạy và lỗi lặp mỗi giây.
  - Nay `handleMatchStart` kiểm tra trước: người chơi đã thoát thì tính thua và kết thúc trận, đối thủ mất thì tính thắng.
  - `setPos0` bỏ qua nhân vật null / đã huỷ.
- **Webhook SePay qua Cloudflare:** Worker và Pages chuyển tiếp thêm `/callback/*` (SePay, cổng thẻ cào) về server game, kèm header `Authorization` (SePay gửi `Apikey <key>`). Không có tên miền riêng thì dùng `https://nro-web.dov77471.workers.dev/callback/sepay`. Hướng dẫn SePay cập nhật: dán API key ở panel > Cấu hình, có hiệu lực ngay.
- Đã thử: webhook sai key trả 401; đúng key, không có mã NAP thì trả 200 và lưu giao dịch. Worker đã đưa lên Cloudflare.

### Đợt 140: trang web người chơi bố trí đúng theo bản mẫu (file zip anh gửi)
- `data/web/index.html` dựng lại theo cấu trúc bản mẫu: dùng nguyên CSS của bản mẫu, cùng thanh đầu trang, cùng bố cục từng trang. Toàn bộ chức năng thật giữ nguyên.
  - **Đầu trang:** 4 mục Trang chủ / Giới thiệu / Diễn đàn / Nạp ngọc, kèm nút Đăng nhập / tên tài khoản + Thoát.
  - **Trang chủ:** ảnh lớn lễ hội (số người online), 4 lối tắt, "Bảng tin cộng đồng" lọc Tất cả / Thông báo / Sự kiện / Thảo luận (sự kiện đang chạy + bài diễn đàn mới), thẻ "Mới đến Ngọc Rồng?" có ảnh động, "Cùng xây dựng cộng đồng", "Đồng đội đang chờ bạn".
  - **Giới thiệu:** hàng nút tải game (Java, Android, Google Play, Máy tính, iPhone; chỉ hiện nút đã có link), Nạp ngọc; giới thiệu 3 hành tinh kèm 3 ảnh động; luật chơi.
  - **Diễn đàn:** khung "Nơi chiến binh hội tụ." + Viết bài mới, tab Diễn đàn / Báo lỗi / Tố cáo / Góp ý, cột trái (Góc chiến binh, Khám phá: Tất cả / Từ ban quản trị / Sự kiện / Bài viết của tôi), ô tìm kiếm, thẻ bài viết có tác giả, nhãn ADMIN, đoạn trích, số bình luận. Có phân trang.
  - **Báo lỗi / Tố cáo / Góp ý:** chưa đăng nhập hiện khung "Đăng nhập để tiếp tục" như bản mẫu; đã đăng nhập hiện biểu mẫu thật + danh sách phiếu của mình và trạng thái.
  - **Nạp ngọc:** "Tiếp sức hành trình.", bước 01 cách nạp (Chuyển khoản QR / Thẻ cào, thẻ cào có nhà mạng, seri, mã thẻ), bước 02 chọn gói ngọc theo bảng giá (kèm số ngọc X3), thẻ "Chi tiết gói ngọc" bên phải với nút Tạo mã QR / Nạp thẻ (mã QR hiện ngay trong thẻ), lịch sử nạp, câu hỏi thường gặp.
- **Server:**
  - `posts` thêm lọc `f=admin|mine`, tìm `q` (tiêu đề / nội dung), trả `excerpt`, `is_admin`. Bảng tin trang chủ trả thêm `excerpt`, `pinned`, `is_admin`.
  - Thêm cấu hình `web.download.jar`, `web.download.play` (panel > Cấu hình sửa được).
- Thêm ảnh của bản mẫu vào `data/web/assets`: gif_maphongba, gif_gif_Saiyain, gif_supber_kame, ip, play.
- Đã thử: 6 trang × máy tính / điện thoại (390px), có đăng nhập và không, không lỗi JS, không tràn ngang; lọc / tìm diễn đàn qua API.
- (Đợt 140, bổ sung) Bảng giá nạp kiểu cũ: đã thêm rồi bỏ theo ý anh (trùng với các gói ngọc, mỗi gói đã ghi số ngọc X1 / X3).
- (Đợt 140, sửa) Trên Cloudflare mất ảnh nhân vật / nút iPhone / Google Play: danh sách ảnh trong `cloudflare/worker.js` viết cứng từ lần trước, thiếu 5 ảnh mới. Nay `deploy_worker.sh` tự tạo `assets_index.js` theo thư mục `data/web/assets` mỗi lần đưa lên, nên thêm ảnh mới không phải sửa Worker nữa. Đã đưa lên lại, đủ 16 ảnh.
- (Đợt 140, sửa) Thay mọi biểu tượng ngọc vẽ nét (SVG) bằng hình ngọc xanh trong game (`/icon/932`, giữ nét pixel): nút Nạp ngọc trên thanh menu, ô lối tắt trang chủ, các gói ngọc, thẻ "Chi tiết gói ngọc", tiêu đề bảng giá.

### Đợt 140b: bật / tắt khuyến mãi nạp X3 trên panel
- Panel > Nạp qua web có ô **Khuyến mãi nạp X3** (hỏi xác nhận trước khi đổi). Lưu ở `Config.properties` (`web.nap.x3=true/false`, mục mới tự thêm qua Config.default.properties), có hiệu lực ngay, không cần khởi động lại.
- Đang bật: mọi lần nạp (SePay tự duyệt, thẻ cào, admin duyệt, ngọc chờ lúc offline) cộng ngọc theo cột X3 (`Input.napX3()`: bật tay hoặc đợt x3 sự kiện hè).
- Trang Nạp ngọc của người chơi: hiện dải "Đang khuyến mãi nạp X3", các gói và thẻ chi tiết hiện số ngọc X3 (kèm số thường). Lúc tắt thì ghi số ngọc khi có X3.
- Đã thử: bật X3 rồi duyệt 10.000đ thì cộng 32 ngọc; tắt thì `topup/info` báo x3 = false. Ô bật / tắt trên panel và dải thông báo trên web hiện đúng.

### Đợt 140c: quyền bot có tác dụng ngay, tắt Luyện tập là bot thôi luyện tập
- **Lỗi:** tắt hết việc (kể cả Luyện tập), chỉ để "Ép sao, bông tai, đổi đệ, mở hộp quà", bot vẫn hiện "Luyện tập". Hai nguyên nhân:
  - Không còn việc nào được phép thì code ép bot về Luyện tập.
  - Quyền mới chỉ áp khi bot tự đổi việc (3 - 10 phút / lần).
- **Sửa:**
  - Không còn việc nào được phép thì bot về nhà (map 21 - 23 theo hành tinh), đứng yên, không đánh quái (`stayHome`, mode -1). Có quyền "life" / "gear" thì hoạt động là "Mở hộp quà, ép sao" (ở nhà vẫn mở hộp, ép sao, sắm đồ mỗi 15 giây), không thì "Nghỉ ở nhà".
  - Đổi quyền trên panel (bật/tắt, mẫu cài sẵn, quyền riêng, khung giờ / giới hạn) thì lượt kế mọi bot chọn lại việc ngay (`KICK`). Bot mới vào game chọn việc sau 5 - 30 giây thay vì 2 - 7 phút.
- Đã thử (7 bot): chỉ bật "life" thì 30 giây sau cả 7 bot "Mở hộp quà, ép sao"; tắt nốt thì "Nghỉ ở nhà"; bật hết thì về Luyện tập / Làm nhiệm vụ.

### Đợt 140d: kiểm tra webhook SePay ngay trên panel
- Webhook SePay đi SePay → link trang web (Cloudflare Worker) → VPS:8080 → server. Trước đây webhook bị từ chối (chưa điền key / sai key / thiếu header) hoặc không tới nơi đều không để lại dấu vết.
- Panel > Nạp qua web có mục **Webhook SePay**:
  - Nút **Gửi thử webhook**: server tự gọi `web.public.url` + `/callback/sepay` kèm `Authorization: Apikey <web.sepay.apikey>`, đi đúng đường SePay gọi, rồi báo thông hay đứt và lý do. Gói thử có `"test": true`, không ghi giao dịch.
  - Hiện đúng link cần điền ở SePay.
  - **Nhật ký 30 lần gọi gần nhất** (cả lần bị từ chối): chưa điền web.sepay.apikey / không có header Authorization / sai API Key / kết quả từng giao dịch.
- Thêm cấu hình `web.public.url` (link trang web công khai, sửa ở panel > Cấu hình).
- Đã thử: chưa điền link thì báo chưa điền; điền đúng thì "Webhook thông suốt"; gọi thiếu header / sai key thì nhật ký ghi đúng lý do. Worker trên Cloudflare đã có chuyển tiếp `/callback/` kèm header Authorization.
- (Đợt 140c, sửa) Chế độ "Mở hộp quà, ép sao" không về nhà nữa mà ra **Đảo Kamê** (khu ngẫu nhiên, đứng cạnh Bà Hạt Mít). Ở đó bot ép sao, mở hộp quà (mỗi 15 giây), và đủ ngọc / vàng là mua hộp đua top sự kiện ngay (`botBuyTopItems`, mỗi lượt 15 giây, tối đa 10 hộp / món / lượt) rồi mở dần. Chỉ chế độ "Nghỉ ở nhà" mới về nhà. Đã thử: 7 bot ra Đảo Kamê ở các khu khác nhau; tắt quyền thì về Nhà Gôhan / Moori / Broly.

### Đợt 140e: bot làm nhiệm vụ hằng ngày Bò Mộng (thưởng ngọc)
- Trước đây bot không biết nhận / làm nhiệm vụ hằng ngày nên hết ngọc dần.
- Nay (`BotWorld.planDaily`):
  - **Nhận nhiệm vụ** theo sức mạnh (bot đã tới được map Bò Mộng): dưới 50 triệu Dễ, từ 50 triệu Bình thường, từ 1 tỷ Khó, từ 20 tỷ Cực khó.
  - **Làm:** đi map tới được, đánh nổi, có loại quái cần đánh; ưu tiên đánh loại quái đó (`questMap` / `questMob`).
  - **Xong** thì trả nhận vàng + ngọc rồi nhận tiếp ngay (`dailyTick`, mỗi 15 giây).
  - Nhiệm vụ nhặt vàng hoặc quái ở map chưa tới được thì huỷ như người chơi rồi nhận cái khác.
- **Khi nào làm:**
  - Bot dưới 50.000 ngọc: ưu tiên trước cả nhiệm vụ chính.
  - Đủ ngọc: 1/3 số lần đổi việc.
  - Đang dở nhiệm vụ thì làm cho xong.
- Thêm quyền **"Nhiệm vụ hằng ngày (Bò Mộng, thưởng ngọc)"** vào panel > Bot (mẫu Chỉ cày, Săn boss có sẵn).
- `TaskService`: bảng quái của 58 mẫu nhiệm vụ gom thành `SIDE_TASK_MOB` (thay chuỗi 58 điều kiện), dùng chung cho người chơi và bot; kết quả đếm như cũ.
- Đã thử: hạ ngọc 5 bot về 0 thì 3 bot chuyển "Nhiệm vụ hằng ngày" (đúng map có quái cần đánh); kamevn làm xong nhận thưởng (4.033 → 4.142 ngọc).

### Đợt 140f: sửa 3 quyền bot "không có tác dụng"
- **Mua hộp đua top** (chỉ bật quyền này): trước đây bot về nhà đứng. Nay bot ra Đảo Kamê (như chế độ mở hộp), đủ ngọc / vàng là mua hộp đua top, mua xong mở luôn (tối đa 10 hộp mỗi 15 giây). Cần đang có đua top sự kiện.
- **Làm nhiệm vụ** (tắt Luyện tập): trước đây bot hiện "Luyện tập". Hai nguyên nhân:
  - Nhánh nhiệm vụ chỉ chạy khi bước nhiệm vụ làm được ngay.
  - BotQuest ghi "Luyện tập" ở các bước cần lên sức mạnh.
  - Nay tắt Luyện tập mà bật Làm nhiệm vụ thì bot luôn theo nhiệm vụ chính; bước cần sức mạnh vẫn đánh quái để lên, nhưng ghi đúng "Làm nhiệm vụ".
- **Săn đệ (Broly)**: trước đây hạ Broly xong bot bỏ đi. Hai nguyên nhân:
  - Super Broly chưa kịp hiện thì bot không thấy boss nào nên về luyện tập.
  - Super Broly máu 15 tỷ bị bộ lọc "boss quá sức" (máu > sát thương × 500) loại.
  - Nay hạ Broly xong bot đứng chờ Super Broly tại chỗ tối đa 2 phút. Khi đi săn đệ, Broly / Super Broly không bị loại vì máu dày (vẫn giữ điều kiện boss không đánh chết bot quá nhanh).
- Đã thử (7 bot): chỉ bật Làm nhiệm vụ thì cả 7 "Làm nhiệm vụ"; chỉ bật Mua hộp đua top thì cả 7 ra Đảo Kamê. Máy thử không có Broly / đua top đang chạy nên chưa thấy cảnh hạ Super Broly và mua hộp thật.

### Đợt 140g: bot làm bước "Tiêu diệt boss" của nhiệm vụ chính (kẹt nhiệm vụ 21), nhiều bot cùng đánh Super Broly
- **Kẹt nhiệm vụ 21:** NV 21 là "Tiêu diệt Kuku / Mập Đầu Đinh / Rambo" (người hạ boss mới được ghi). BotQuest không biết bước đánh boss nên cho bot luyện tập mãi.
  - Nay bước "Tiêu diệt <tên boss>" (bỏ "cấp N" / "hoàn thiện", lấy tên trong ngoặc như "Số 2 (Android 19)") tìm boss cùng tên đang sống rồi đi săn đúng boss đó (`BotQuest.questBoss`).
  - Boss chưa xuất hiện thì bot làm việc khác, 15 giây kiểm tra lại. Xong bước thì bot thôi chế độ săn boss.
  - Áp dụng cho mọi nhiệm vụ đánh boss: 16, 21, 22, 23, 25 - 30.
- **Nhiều bot cùng đánh Super Broly:** mỗi lượt BotWorld, Super Broly đang sống thì gọi thêm bot rảnh tới vây, tối đa 8 bot / 1 Super Broly (`rallySuperBroly`).
  - Bot được gọi phải đang Luyện tập / Săn boss / Nghỉ ở nhà, có quyền Săn đệ, HP ≥ 2 triệu và sức đánh ≥ 80.000, tới được map, không đang được admin giao việc.
- Đã thử: gọi Kuku trên panel thì bot đang NV 21.0 tự tới hạ Kuku, lên 21.1 rồi đi tìm Mập Đầu Đinh. Gọi Super Broly: 7 bot máy thử chưa đủ HP / sức đánh nên chưa ai được gọi, chưa xem được cảnh vây đánh thật.

### Đợt 140h: bot qua nhiệm vụ Tiểu đội sát thủ (22) và các nhiệm vụ sau
- **Kẹt NV 22:** game có 2 bộ Tiểu đội sát thủ.
  - Bộ thường: Số 4 máu 25 triệu, có tính nhiệm vụ.
  - Bộ "Namek" (Số 4 Namek...): máu 2,5 triệu, ở Thung lũng Namếc, **không** tính nhiệm vụ.
  - Bot tìm boss theo "tên có chứa Số 4" nên chọn lẫn cả bộ Namek. Nay `BotSanBoss` ưu tiên đúng tên, `questBoss` lấy đúng tên trước và không lấy bản Namek.
- **Bước "đến ..." của NV 25 - 29:** dữ liệu bước để map -1 hoặc sai (25.0 ghi 97 nhưng game ghi nhận ở map 93). Bot đi đúng map game ghi nhận (`checkDoneTaskGoToMap`): 25.0 → 93, 26.0 → 104, 27.0 → 97, 28.0 → 100, 29.2 → 103.
- **29.0 "Nâng sức đánh gốc":** bot gặp Thần mèo Karin như người chơi.
- **29.3 "Tiêu diệt 7 đứa con của xên":** bot săn các boss Xên con.
- Đã thử: bot NV 22.1 tự tới Núi khỉ đỏ đánh đúng Số 4 (chết thì hồi sinh rồi quay lại), hạ được, lên 22.2 và chuyển sang Số 3.
- Chưa làm: NV 30 (Drabura / Pui Pui / Yacôn / Mabư trong sự kiện Mabư 12h, phải vào qua Ôsin) và NV 31 (nhẫn thời không của Black Goku, chuỗi Bardock). Bot tới đó vẫn kẹt.

### Đợt 141: chỉ giữ sự kiện Halloween
- Anh phát hiện nhiều sự kiện làm sai (vd giao diện Trung Thu không giống bản gốc), nên tắt hết, chỉ chạy Halloween.
  - Migration một lần `dot141_only_halloween`: `season_event.enabled = 0` cho mọi sự kiện trừ Halloween (id 7), xoá các bật tay khác trong `season_event_force` (Ngũ Hành Sơn, Quán phở...).
  - `SeasonEventService.runSet` chỉ cho sự kiện trong `ONLY_EVENTS` (= {7}) chạy, nên bật tay trên panel / lệnh admin / `event.active` cũng không mở lại được sự kiện khác. NPC, quái, rơi đồ, đổi quà, đua top của các sự kiện đó không xuất hiện; trang chủ chỉ còn Halloween.
- Dữ liệu sự kiện (NPC, rơi đồ, đổi quà, đua top...) **không xoá**: mở lại sự kiện nào thì thêm id vào `ONLY_EVENTS` và bật lại trên panel.
- Đã thử: khởi động lại thì chỉ Halloween bật, `season_event_force` trống, `/api/status` chỉ còn "Halloween".

### Đợt 141b: bot làm đúng 100% việc admin giao, sắp xếp lại trang Bot trên panel
- **Bot bị kéo khỏi việc được giao.** Trước đây việc giao chỉ áp lúc bot tự đổi việc (3 - 10 phút), giữa chừng bị nhiều chỗ khác giành mất. Nay:
  - **Giữ việc:** ghi lại hoạt động ngay khi bot nhận việc (`JOB_ACT`). Mỗi lượt BotWorld (10 giây) thấy bot làm khác là cho quay lại việc được giao ngay. Việc nhiệm vụ / luyện tập coi "Luyện tập" và "Làm nhiệm vụ" là một; Úp SKH coi cả "Doanh trại" là một.
  - **PK:** bot khác không kéo bot đang được giao việc (trừ việc PK) hoặc bot đã tắt quyền PK đi PK.
  - **Bang:** bang hội / doanh trại không kéo bot đang được giao việc (trừ việc Úp SKH / doanh trại).
  - **Nhiệm vụ chính:** BotQuest không tự dẫn bot đi làm nhiệm vụ khi bot được giao việc khác.
  - **Săn boss / Săn đệ:** chưa có boss thì bot đứng chờ, 10 giây tìm lại, không bỏ về luyện tập.
  - **Super Broly:** gọi vây đánh không lấy bot đang được giao việc (đã có từ Đợt 140g).
- **Panel > Bot** chia tab: Danh sách & giao việc, Hoạt động, Quyền & mẫu, Tạo bot, Nhật ký lỗi (nhớ tab đang mở).
  - Thêm **giao việc cho các bot đang lọc** (`bot/jobs`, cả nhóm cùng lúc, có số phút) và "Trả tất cả về tự do".
  - Danh sách hiện "📌 Giao: ..." ở bot đang được giao việc; lọc trạng thái có thêm "Đang được giao việc".
- Đã thử: giao Săn boss cho cả 7 bot, theo dõi 3 phút (6 lần) thì cả 7 vẫn "Săn boss"; trả về tự do bình thường. Trang Bot mới không lỗi JS.

## Mô tả Cỏ bốn lá / Bùa x2 đệ tử đúng nguyên văn ảnh
- 1635 Cỏ bốn lá: "Trong vòng tối đa 30 phút +100% cơ hội rơi vật phẩm hiếm, +50% vàng từ quái". Tác dụng sửa theo: SKH x2 (đủ CT/pet/đeo lưng/ván bay vẫn x3), vàng rơi từ quái +50%.
- 1628 Bùa x2 tn,sm đệ tử: "Trong vòng tối đa 30 phút x2 sức mạnh và tiềm năng của đệ tử".

## Bùa x2 đệ tử đúng x2; SKH từ quái khó hơn
- Bùa x2 tn,sm đệ tử trước cộng thêm 2 lần (thành x3), nay đúng x2.
- Rơi SKH (map úp SKH ngoài, khu riêng tư): may mắn, vật phẩm hiếm, cỏ bốn lá trước NHÂN với nhau (5 món Gohan + cỏ đủ bộ = x12). Nay cộng lại rồi giảm dần: +100% → x1,67, +300% → x2,2, +500% → x2,43, tối đa x3 (Mob.skhBonus).

## Giới hạn may mắn ở Ngục tù
- Mob.luckFactor (chỉ dùng ở Ngục tù: vàng Ngục tù may mắn, đồ 1066-1070, item 1229) trước tăng thẳng (+500% may mắn = x6, rơi 60%/con). Nay tăng chậm dần như SKH: +100% → x1,67, +300% → x2,2, +500% → x2,43, không quá x3.

## Đồ thần linh rơi ở Ngục tù và Hành tinh thực vật
- Trước chỉ Cold rơi đồ thần linh (1/50.000). Nay Ngục tù (155, Ngục tù may mắn) và Hành tinh thực vật (160-163) cùng tỉ lệ. Mảnh thiên sứ + Bí kíp tuyệt kỹ ở Ngục tù giữ nguyên (nguồn duy nhất cho Whis).

## Bí kíp tuyệt kỹ rơi mọi map khi đủ 40 tỉ sức mạnh
- Trước chỉ rơi ở Ngục tù, ai cũng nhặt được. Nay rơi mọi map nhưng chỉ khi sức mạnh (của sư phụ nếu đệ tử đánh) từ 40 tỉ; tỉ lệ giữ nguyên (10% x may mắn, đủ set hủy diệt 20%). Mô tả item 1229 cập nhật.
- Mảnh áo/quần/giày/nhẫn/găng giữ nguyên: chỉ rơi ở Ngục tù khi mặc đủ 5 món hủy diệt.

## Panel > Tỉ lệ rơi; dòng thêm của đồ thần linh có tỉ lệ
- Trang mới "Tỉ lệ rơi" (nhóm Thế giới): đếm thật mỗi lần quái (theo tên + bản đồ) / boss chết và đồ rơi ra, tỉ lệ = số lần có rơi ÷ số lần chết (DropStats, trong bộ nhớ, nút Đặt lại).
- Đồ thần linh (quái + boss) trước luôn có dòng Vật phẩm hiếm từ quái, 21% ký gửi vàng/ngọc. Nay 4 dòng tung riêng: Ký gửi vàng 20%, Ký gửi ngọc 10%, Vật phẩm hiếm rơi từ quái 30%, từ boss 20% (+1-15%); sửa trên trang Tỉ lệ rơi (drop.tl.* trong Config.properties).

## Tỉ lệ rơi theo vật phẩm, chỉnh trên panel; Tổ sư Kaio báo nhầm đệ tử "cần 50 tỷ"
- Panel > Tỉ lệ rơi: tab Quái liệt kê từng vật phẩm (nơi rơi, điều kiện, tỉ lệ %, "1 / N lần"), sửa + Lưu là có hiệu lực ngay (bảng drop_rate; DropRates.roll thay số cứng trong Mob.getItemMobReward, mặc định = tỉ lệ cũ). Tab Boss: sửa tỉ lệ các dòng Thưởng boss tại chỗ. Tab Số liệu thực tế: số đếm cũ.
- 4 dòng thêm của đồ thần linh chuyển từ Config.properties (drop.tl.*) sang cùng bảng.
- Tổ sư Kaio > Đệ tử: đệ tử đã ở giới hạn tối đa vẫn báo "cần đạt 50 tỷ". Nay báo "đã đạt tối đa"; đủ điều kiện thì hỏi xác nhận (giá ngọc) trước khi trừ ngọc thay vì trừ ngay.

## Vòng quay đặc biệt (Thượng Đế) quay bằng ngọc
- Trước quay bằng vàng (250tr/lượt). Nay quay bằng ngọc (4 ngọc/lượt, giá vòng quay ngọc có sẵn), quà vẫn là danh sách vòng quay đặc biệt. Menu ghi "Vòng quay đặc biệt (ngọc)". Vòng "Quay bằng vàng" thường giữ nguyên.

## King Furry chỉ nhận ký gửi Bí ngô 1-7 sao và Kẹo bàn tay
- Chợ đồ sự kiện (King Furry, Siêu thị) chỉ cho đem ký gửi mới Bí ngô 1-7 sao (702-708) và Kẹo bàn tay (901). Vật phẩm sự kiện Halloween khác không ký gửi được, phải tự kiếm. Món đã ký gửi trước đó vẫn bán / rút về bình thường.

## Siêu thị (map 84): NPC đứng đúng toạ độ
- Bò Mộng 103, Bunma 204, Bà Hạt Mít 298, Uron 391, Appule 506, Dende 600, Cửa hàng ký gửi 696, King Furry 796, Dr. Brief 889 (y 336). Đặt mỗi lần khởi động (Dot139Migration).

## Halloween: hoá Bộ xương / Dơi / Ma trơi có lây, bất tử trước quái
- Boss Bộ xương, Dơi, Ma trơi đánh trúng: hoá hình 30 phút (setHalloweenPlague).
- Người đang hoá lây sang người chơi khác đứng gần (100px, kiểm tra mỗi 3 giây), cùng hình, đủ 30 phút.
- Bật cờ đánh đệ tử người khác: đệ bị lây 30 phút.
- Trong thời gian hoá: bị quái đánh không chết (còn 1 máu, như bùa bất tử). Sư phụ còn 1 máu không đánh được (như bùa bất tử), đệ tử còn 1 máu vẫn đánh quái.

## Panel: trang Bot tràn ngang trên điện thoại; quà riêng từng boss chỉnh tỉ lệ được
- Khung "Giao việc hàng loạt" làm trang Bot rộng 627px trên điện thoại 412px: lưới co lại, dưới 480px xếp 1 cột.
- Tỉ lệ rơi > Boss: liệt kê quà riêng của 52 boss (98 dòng, viết trong reward() từng boss), sửa % + Lưu có hiệu lực ngay. Mỗi Util.isTrue(a, b) trong reward() đổi thành BossDrops.roll(key, a, b), mặc định = tỉ lệ cũ, lưu ở bảng drop_rate (key "boss:..."). Thưởng thêm theo bậc để phía dưới.

## Bill: "Đổi thức ăn lấy phiếu ăn / Đổi phiếu ăn lấy quà" chỉ hiện khi sự kiện hè chạy
- Hai nút này của sự kiện hè trước luôn hiện ở Bill (Hành tinh Kaio). Nay chỉ hiện (và chỉ bấm được) khi sự kiện hè đang chạy.

## Bot chat thế giới đúng thực tế
- Boss trong câu chat là boss đang sống thật, kèm bản đồ thật nó đang đứng; chỉ nhắc boss mà bot đủ sức đánh (máu boss <= 50 lần sức đánh bot); câu "đánh ... khó quá ai phụ" chỉ khi bot đứng cùng bản đồ với boss. Bỏ "X rớt đồ ngon không", "X mấy giờ ra".
- Rủ vào bang chỉ khi bang còn chỗ; "cần tìm bang" chỉ khi bot chưa có bang.
- Mua / bán chỉ món giao dịch được (thỏi vàng, ngọc rồng, sao pha lê, đá nâng cấp, đậu thần...), bỏ pet / cải trang / đồ thần / set kích hoạt / bông tai.

## Panel Bot: tab "Tạo bot" trống
- Khung "Tạo bot mới" bị lồng nhầm trong khung tab "Quyền & mẫu" (thiếu 1 thẻ đóng), nên bấm tab Tạo bot không hiện gì. Đã tách ra; 5 tab mỗi tab hiện đúng phần của mình.

## Bot vẫn luyện tập / làm nhiệm vụ khi đã tắt quyền
- Bot mới vào game mặc định "Luyện tập"; làm xong NVHN thì bị đưa về luyện tập; BotQuest tự dẫn đi nhiệm vụ chính dù tắt quyền Nhiệm vụ. Nay: mới vào ghi "Đang vào game" rồi chọn việc theo quyền; xong NVHN chọn lại việc theo quyền; BotQuest chỉ chạy khi bật quyền Nhiệm vụ (hoặc được giao); mỗi 10 giây bot đang "Luyện tập"/"Làm nhiệm vụ" mà quyền đó tắt thì chọn lại việc ngay.
- Chỉ bật NVHN: bot luôn nhận NVHN (trước bốc thăm 1/3 nên đa số đứng ở nhà); bot hết lượt NVHN trong ngày ghi "Nghỉ ở nhà (hết lượt NVHN hôm nay)".

## Vé riêng tư: thêm 2 map, mỗi map 50 khu
- Map 189 "Thung lũng Maima (riêng tư)" (bản sao map 11) và 190 "Rừng nguyên sinh (riêng tư)" (bản sao map 17): không cổng, không NPC, cùng luật khu riêng tư (SKH rơi như map riêng tư, vàng tối đa 500k/cục, không thấy người khác). Kèm data/map/tile_map_data + item_bg_map_data 189, 190.
- Dùng Vé riêng tư: vào ngẫu nhiên 1 trong 3 map, khu còn trống. Cả 3 map 50 khu, mỗi khu 1 người (đệ tử không tính).
- Bot úp SKH bằng Vé riêng tư cũng vào ngẫu nhiên 1 trong 3 map riêng tư, khu còn trống (1 người / khu).

## Black Goku: Nhẫn thời không sai lệch (nhiệm vụ 31)
- Nhẫn nằm lẫn trong dòng ngọc rồng (10% x 1/7 ≈ 1,4%) nên rất khó làm nhiệm vụ. Nay tách dòng riêng: người giết đang ở bước NV 31 cần nhẫn thì chắc chắn rơi; người khác 5% (chỉnh ở panel > Tỉ lệ rơi > Boss > Black Goku).

## Chợ King Furry: tab 1-2-3-4
- Tab đổi tên 1, 2, 3, 4: tab 1 Bí ngô 1-3 sao, tab 2 Bí ngô 4-5 sao, tab 3 Bí ngô 6-7 sao, tab 4 Kẹo bàn tay (xếp theo vật phẩm, kể cả món đã ký gửi trước).
- Bí ngô chỉ ký gửi bằng ngọc, Kẹo bàn tay chỉ ký gửi bằng vàng (được ký gửi dù có dòng "Không thể giao dịch"). Chợ ký gửi thường giữ nguyên.

## Bot: Up đệ khi đệ còn yếu
- Đệ mới săn (~2k sức mạnh) đi theo sư phụ vào map mạnh nên chết liên tục, không lên được. Nay đệ yếu hơn 1/10 sức mạnh sư phụ thì: bot thường xuyên (80% mỗi lần đổi việc, khi bật Luyện tập hoặc Nhiệm vụ) "Up đệ": về map khó nhất hành tinh mình mà đệ còn đánh nổi, sư phụ đứng yên cho đệ đánh, đệ chết thì hồi sinh; bot đang Up đệ không bị kéo đi PK. Làm việc khác thì đệ yếu ở nhà, không theo vào map mạnh.

## Siêu hạng: hiện 5 trận gần nhất (Hạ / Thua ai)
- Lịch sử trận lưu dạng chuỗi JSON lồng nhưng phần đọc (bảng Top, nạp nhân vật) ép sang đối tượng nên lỗi ngầm: không hiện trận nào, và lịch sử mất sau khi khởi động lại. Nay lưu đúng dạng đối tượng, đọc được cả dữ liệu cũ; bảng hiện tối đa 5 trận gần nhất dưới Win / Lose (mới nhất trước).

## Thông báo nhặt vật phẩm về bản gốc
- Bỏ kiểu "Găng bạc Goku ngon..." khi nhặt trang bị; mọi vật phẩm báo "Bạn nhận được <tên>".

## KI trên 2,1 tỷ thành số âm
- NPoint.setMpMax ép KI tối đa về int nên KI 2 tỷ mặc thêm cải trang +17% KI bị tràn thành số âm. Bỏ ép int ở KI tối đa và setHP / setMP / setDame (cùng lỗi khi vượt 2,1 tỷ).

## Cửa hàng: món riêng hành tinh khác bị lẫn vào
- Shop mở theo nhân vật chỉ lọc hành tinh ở vài tab đặc biệt; tab thường (vd Cải trang của Santa) hiện cả CT riêng Xayda / Namếc cho người Trái Đất. Nay tab thường cũng chỉ hiện món đúng hành tinh hoặc món chung (Santa, Quy Lão, Uron, Whis, shop bang).

## Khẩu trang, Rađa kho báu
- Khẩu trang (764): trước dùng chỉ bật cờ, không có tác dụng, không hết hạn. Nay 30 phút tấn công +10% khi đánh quái, có ô thời gian.
- Rađa kho báu (1532): trước x3 tiềm năng / sức mạnh trong 30 phút, không hiện ô thời gian. Nay đúng mô tả: 15 phút, x2 trong 4 map kho báu (Động hải tặc, Hang Bạch Tuộc, Động kho báu, Cảng hải tặc), có ô thời gian.

## Danh hiệu Đón Xuân, Tay nhanh hơn não theo ảnh
- Đón Xuân (1978): shop trước không hiện chỉ số; nay +50% TN SM, +25% TN SM đệ khi sư phụ mặc, +5% vàng rơi, Sức đánh +11%, Chí mạng +5%, HSD 30 ngày.
- Tay nhanh hơn não (1673): đổi từ SĐ/HP/KI +11%, Đẹp +5% thành HP +5%, +20% May mắn, +10% TN SM, HSD 7 ngày.
- Đặt ở data_badges (chỉ số khi đeo), item_template_option và item_shop_option (hiện ở shop) mỗi lần khởi động.
- Danh hiệu Đón Xuân / Tay nhanh hơn não đang nằm trong hành trang, rương của người chơi: khi nhân vật vào game tự đổi sang chỉ số mới (giữ hạn sử dụng còn lại và dòng không giao dịch). Danh hiệu đã đeo lấy chỉ số từ data_badges nên đã đúng.

## Loa to thế giới, Loa to liên vũ trụ có tác dụng (1 server)
- Trước: Loa thế giới mở bảng không xử lý, Loa liên vũ trụ không làm gì. Nay dùng loa nhập nội dung (tối đa 80 chữ), mất 1 loa:
  - Loa to thế giới (1652, sức mạnh 20tr): dòng chữ chạy "[Loa] tên: nội dung" cho cả server.
  - Loa to liên vũ trụ (1653): dòng chữ chạy + bảng thông báo lớn giữa màn hình mọi người đang online.
  - Cách nhau tối thiểu 15 giây; hiện trong Nhật ký chat & thông báo của panel.
- Khẩu trang: lưu thời gian còn lại khi thoát game (item_time vị trí 32), vào lại vẫn còn hiệu lực.

## Santa bỏ nút sự kiện; Bà Hạt Mít ẩn Phân rã / Tái tạo
- Santa: bỏ nút "Sự kiện Halloween" (hướng dẫn đã đăng trên web; đổi quà sự kiện vẫn ở nút sự kiện của NPC đổi quà như Bà Hạt Mít).
- Bà Hạt Mít (Đảo Kamê): "Phân rã Trang bị Kích hoạt" và "Tái tạo Capsule Kích hoạt" chỉ hiện khi người chơi có Cápsule Vỡ lần đầu, sau đó hiện vĩnh viễn (player_extra.skh_menu). Các nút khác bấm đúng chức năng dù nút ẩn / hiện.

## Dồn số map 183–190 → 167–174
- Map 183–190 đổi số thành 167–174 (Thành cổ 1/2, Đấu trường, Rừng nguyên sinh, Ngục tù may mắn, Map Mùa hè, 2 map riêng tư), không còn khoảng trống sau 166.
- `MapRenumMigration` (chỉ chạy 1 lần, đánh dấu `map_renum_167`) cập nhật map_template, vị trí người chơi, NPC/quái sự kiện, nhiệm vụ, dữ liệu bot, map rơi sự kiện.
- File data/map (tile, item_bg) đã đổi tên theo. `vsMap` = 11 để client tải lại map.

## Panel: mục Nhiệm vụ KOL
- Trang mới "Nhiệm vụ KOL" (nhóm Thế giới): sửa đợt KOL, số ngọc mở VIP, từng nhiệm vụ (loại, số lượng cần, vật phẩm cần tặng, mô tả), quà thường / VIP (ID, số lượng, hạn ngày; -1 = ngọc ngẫu nhiên); thêm / xoá / đổi thứ tự nhiệm vụ. Lưu là có hiệu lực ngay.
- Đổi đợt: người online làm lại từ nhiệm vụ 1 ngay, người offline làm lại khi đăng nhập.
- Tab "Tiến độ người chơi": nhiệm vụ đang làm (thường / VIP) và số đếm Bò Mộng, Mộc Nhân, Đảo Kho Báu, ĐHVT, Ninja tím, quái.
- Lưu ở bảng `kol_config` (tự tạo). Chưa lưu lần nào thì dùng 7 nhiệm vụ tháng 11 như cũ.
- Tab Tiến độ người chơi: nút "Đặt lại" từng người (về nhiệm vụ 1 thường + VIP, xoá số đếm). Vẫn giữ trạng thái đã mở VIP của đợt này. Online đổi ngay, offline ghi thẳng vào DB.

## Thành cổ: bỏ sàn, đi bằng cổng thay cho NPC Hùng Vương
- Đấu trường thành cổ (169): bỏ cái sàn nổi giữa map (13 ô gạch), cả map một mặt đất y=672. vsMap = 12 để client tải lại.
- Cổng 2 đầu map: Thành cổ 1 (trái: Về làng theo hành tinh, phải: Thành cổ 2) ↔ Thành cổ 2 (phải: Đấu trường) ↔ Đấu trường (trái: Thành cổ 2).
- Xoá NPC Hùng Vương khỏi 3 map (map_template.npcs = []); vào Đấu trường là Gohan chiến binh tự lên sàn (khu đang có người đấu thì báo chờ / sang khu khác).
- Vào cổ thành vẫn nhờ Hùng Vương ở làng (tốn 1 Lệnh bài thành cổ).
- Sửa lại theo ảnh: bỏ cổng "Về làng" ở Thành cổ 1; Hùng Vương trở lại Đấu trường thành cổ (921, 672) với menu "Tôi sẽ đưa bạn về": Lên sàn đấu / Đồng ý (về làng theo hành tinh) / Từ chối. Vào Đấu trường không tự gọi Gohan nữa.
- Trả lại đài giữa Đấu trường thành cổ (y=456, x 792 - 1080; vsMap = 13). Bấm "Lên sàn đấu" ở Hùng Vương là được đưa thẳng lên đài (880, 456), Gohan chiến binh xuất hiện trên đài (1000, 456).
- J2ME hiện map Thành cổ một màu xanh: thiếu ảnh ô gạch cỡ x1 của bộ 33 - 42. Đã sinh 306 ảnh x1 (24px) từ bản lớn. Bộ 41 / 42 ở x2 đang sai cỡ 72px, sửa về 48px. vsRes = 7 để client tải lại.
- Chặn tự bay lên đài Đấu trường thành cổ: trong vùng đài (x 744 - 1128, cao hơn mặt đất trên 120px) chỉ người đang đấu Gohan (và đệ tử của họ) được ở. Ai khác bay vào bị đặt xuống đất ở mép đài kèm thông báo "Chỉ được lên đài qua Hùng Vương". Đấu xong rời đài thì không báo.
- Đài Đấu trường thành cổ đổi sang tường vô hình (thay cho kéo xuống đất): khi đang đấu, người đấu + đệ tử + Gohan bị giữ trong đài (x 804 - 1068, không rơi xuống dưới mặt đài), Gohan không còn nhảy xuống đài được. Người ngoài chạm tường ở 2 mép (x 744 / 1128) hoặc trần vô hình khi bay từ dưới lên. Người đang ở trên đài (đấu xong) đi xuống tự do.
- Gohan chiến binh không đỏ máu, không đánh được: boss chỉ đổi cờ PK trong server mà không báo client. Giờ lúc lên đài gửi cờ PK_PVP của Gohan cho cả map (giống người đấu), client hiện đỏ và cho đánh.
- Đài Đấu trường thành cổ: tường thật trong dữ liệu map thay cho chặn ở server (chặn ở server làm client bay lên rồi bị kéo về, giật lag).
  - Bộ ô gạch 42 thêm ô 51 - 57 (ảnh = ô gốc tương ứng / trong suốt, khai báo tường trái + phải + trần trong `tile_set_Info`; 53 là ô sàn đài có thêm mặt đứng).
  - Map 169: cột 32 và 46 (hàng 0 - 20) thành tường, hàng 20 dưới đài thành trần. Nhìn y như cũ (so ảnh vẽ lại không lệch điểm nào). Client tự chặn: ngoài không bay vào được, trong (người đấu) không ra được.
  - Server: chỉ giữ Gohan trong đài (boss không va chạm ô gạch), đấu xong đưa người đấu xuống đất trước Hùng Vương, ai lọt vào đài bằng cách khác (dịch chuyển tức thời...) đưa xuống đất.
  - vsData 35 (tải lại tile_set_Info), vsMap 14, vsRes 8.

## Gohan chiến binh đánh được, hết chạy lung tung; panel Mùa VIP Tori Bot
- Gohan đánh không mất máu / không nhận sát thương: cờ PK_PVP chỉ đánh được khi 2 bên đang trong trận PvP (SkillService.canAttackPlayer2), Gohan không có trận nên 2 bên không đánh nhau được. Đổi Gohan sang PK_ALL (lớp cha đặt lại cờ sau khi vào map nên afk() gửi lại). Chỉ người lên đài gây được sát thương.
- Gohan chạy lung tung: lớp cha bước 50 - 100px mỗi lần nên vượt qua người đấu rồi quay lại. Gohan giờ tiến tới cách người đấu ~40px rồi đứng lại, luôn trên mặt đài.
- Panel "Mùa VIP Tori Bot" (nhóm Thế giới): ngày giờ bắt đầu / kết thúc, giá 4 gói (điểm mùa), số lần mua tối đa / mùa, danh sách người có VIP (cấp, hạn, số lần mua mùa này). Lưu ở bảng `vip_season`, chưa lưu thì như cũ (16/08 - 16/09, 50k / 100k / 150k / 200k, 4 lần).
- Sửa lỗi reset VIP: trước đây sau ngày 05/07 mỗi lần đăng nhập ngày mới đều xoá VIP + số lần mua. Giờ mỗi mùa có mã (= ngày bắt đầu, lưu ở data_vip vị trí 8), sang mùa mới mới đếm lại số lần mua; VIP tự hết khi quá hạn timevip.
- Đấm Gohan chiến binh toàn hụt (giống Black Goku trước đây): chiêu đánh gần bị tính trượt khi trên server cách > 200px, mà vị trí trên server lệch với màn hình. Đấu trên đài có tường nên Gohan bỏ kiểm tra xa / gần, và bỏ 10% "Xí hụt" ngẫu nhiên của boss đấu trường. Đã thử bằng bot: 8 / 8 cú đấm Dragon trừ máu (cách 262px trên server, trước đây đều hụt).
- Panel Mùa VIP: bấm Lưu không được do biến đếm người có VIP đặt tên `act` trùng hàm `act()` của nút Lưu (báo "act is not a function"). Đã đổi tên.
- Panel Mùa VIP: thêm mục chỉnh phần quà từng gói (ID vật phẩm, số lượng, dòng chỉ số dạng `id:giá trị`, ví dụ 93:30 = hạn 30 ngày; tick tặng đệ tử nếu chưa có), thêm / xoá quà. Lời giới thiệu gói ở Tori Bot tự viết theo danh sách quà. Mặc định = đúng quà cũ trong code. Tori Bot kiểm tra hành trang đủ ô trước khi trừ điểm mùa (trước đây đầy hành trang vẫn trừ, mất quà).

## Bot săn đệ (Super Broly)
21 Super Broly đứng không bot nào săn được đệ. Thử trên server local tìm ra 5 lỗi nối nhau:
- Ngưỡng "đủ mạnh" đòi HP 2 triệu + sức đánh 80k: bot chưa có đệ gần như không ai đạt (vd 900k HP / 35k đánh). Nay tính theo từng con Super Broly: chịu được 3 đòn (Super Broly bị đánh là tăng HP, đánh = 10% HP tối đa), cả nhóm hạ trong ~1.200 đòn; đi săn khi sức đánh ≥ 10k, HP ≥ 450k.
- Bot nhắm Broly thường: mỗi đòn chỉ mất 1% HP, Broly hay Tái tạo năng lượng (hồi máu + tăng HP), 1 bot đánh mãi không chết (thử: 36k -> 297k HP sau 6 phút). Nay bot săn đệ chỉ nhắm Super Broly đánh nổi; không có thì về luyện tập, không đánh bừa boss khác (trước đây lạc sang Số 3 Namek).
- Bot chết / bị đưa đi map khác giữa trận thì đứng "đánh" từ xa mãi: nay hồi sinh xong quay lại khu có boss đánh tiếp (áp dụng cho mọi việc săn boss).
- Gom nhóm tối đa 8 bot đánh Super Broly chỉ lấy bot chưa có đệ (bot có đệ hạ cũng không nhận gì, còn cướp mất cú cuối).
- Bot đứng chờ giải ĐHVT (tới 40 phút) bỏ qua việc admin giao: nay chỉ đang chờ (chưa lên sàn) mà được giao việc khác thì bỏ giải đi làm.
Đã thử: bot được giao "Săn đệ" rời ĐHVT, tìm đúng Super Broly vừa sức, chết thì quay lại đánh. 1 bot một mình đánh Super Broly 2 triệu HP lúc xuống 820k, lúc thua tốc độ hồi máu: Tái tạo năng lượng hồi có trần còn sát thương cộng dồn theo số bot, nên cần nhóm ~3 bot trở lên (server thử chỉ có 1 bot đủ sức nên chưa thử được cả nhóm).
- Săn đệ theo kiểu tranh nhau: bot ưu tiên dò Super Broly đang có (chỉ bot chưa có đệ). Chưa có Super Broly thì gom nhóm tới 12 bot (cả bot đã có đệ vào giúp, vì hạ Broly thường ai ra cú cuối cũng được) cùng hạ con Broly thường ít HP nhất. Broly chết hoá Super Broly tại chỗ, bot chưa có đệ trong nhóm lao vào tranh nhau hạ, bot đã có đệ đi hạ Broly khác. Super Broly vừa ra mới biết HP (ngẫu nhiên 1,5 - 16 triệu): quá sức thì bỏ, hạ Broly khác cho ra con mới.
  Đã thử 2 bot: cùng hạ Broly 1,4k, Super Broly hiện ra, bot chưa có đệ chuyển sang đánh ngay (đánh con 1,6 triệu xuống 378k), bot có đệ đi hạ Broly khác. 1 bot chưa có đệ chưa kết liễu được do Super Broly hồi máu: cần nhiều bot chưa có đệ cùng đánh (VPS đông bot).
- Super Broly ra liên tục rồi bot bỏ đi hết: Super Broly HP ngẫu nhiên 1,5 - 16 triệu, phần lớn quá sức bot chưa có đệ (~900k HP chịu nổi con dưới ~3 triệu), còn bot có đệ thì trước đó không được đánh Super Broly.
  - Bot đã có đệ chịu nổi thì vào đánh Super Broly cho yếu, còn 20% HP thì dừng tay nhường cú cuối; bot chưa có đệ vào khi đánh nổi hoặc khi nó còn dưới 30% HP để tranh cú kết liễu. Gom nhóm Super Broly tới 10 bot, lấy cả bot mạnh đang rảnh ở map khác.
  - Đang có từ 3 Super Broly mà nhóm không đánh nổi con nào thì bot thôi hạ Broly thường (không đẻ Super Broly tràn map).
  - Hạ Broly thường: bot nhập hội con đang có nhiều bot đánh nhất (trước đây mỗi bot tự chọn con ít HP nhất nên tản ra đánh 1 mình, không chết).
  Đã thử 2 bot: dồn vào cùng 1 Broly, hạ mỗi con ~1 - 2 phút, đủ 3 Super Broly quá sức thì dừng.

## Avatar Ma trơi / Dơi ở chat thế giới; bot lo đồ cho đệ
- Chat thế giới chỉ vẽ phần đầu: hoá Ma trơi (đầu 651) / Dơi (đầu 654) có đầu trong suốt 1x1 (con vật vẽ ở phần thân 6097 / 6098) nên ô avatar trống, Bộ xương (đầu 545) có hình đầu thật nên hiện. Thêm đầu 2391 (hình 6097) / 2392 (hình 6098) + head_avatar 6100 / 6099 (Dot139Migration), chat thế giới đổi sang khi người chat đang hoá hình. vsData 36.
- Bot: đệ thường khác hành tinh với chủ và còn yếu (< 1 tỷ sức mạnh) thì thu đồ của đệ, mua "Đổi đệ tử" (Santa, 100 ngọc / lần) đổi tới khi cùng hành tinh, để đồ thừa của chính bot mặc được cho đệ. Đã thử: đệ Trái Đất của bot Namếc đổi thành Namếc.
- Bot: đệ còn ô trang bị trống thì 10 - 20 phút 1 lần mua của bot khác món đồ đúng hành tinh của đệ đang thừa trong hành trang (món bot kia không mặc được), trả thỏi vàng theo giá chợ.

## Panel dễ dùng, dễ sửa hơn
- Tìm nhanh (Ctrl+K, phím "/", nút "Tìm nhanh" trên thanh trên cùng, nút 🔍 ở thanh dưới điện thoại): gõ tên mục hoặc việc cần làm, không dấu cũng được (vd "tang qua", "ti le roi", "bao tri"); gõ tên người chơi là mở hồ sơ; gõ tên vật phẩm là chép ID. ↑↓ / Enter / Esc.
- Ghim mục hay dùng (nút "☆ Ghim mục này" ở đầu mỗi trang hoặc ☆ trong ô tìm): hiện nhóm "★ Đã ghim" đầu menu và lên thanh dưới điện thoại (thay cho 3 mục mặc định). Lưu trong trình duyệt.
- Sửa ngay trong bảng: Cửa hàng (bấm giá để sửa, bấm "bán / ẩn" và "mới" để bật tắt), Thưởng boss (bấm tỉ lệ, nhập %). Enter lưu, Esc huỷ, Ctrl+Z hoàn tác lần sửa vừa rồi. Hàm table() nhận cột sửa được (c[4]) để dùng cho trang khác.
- Mọi ô nhập ID vật phẩm: gõ tên hoặc ID là hiện gợi ý kèm hình, chọn bằng chuột / Enter, bên cạnh hiện tên vật phẩm (báo đỏ nếu ID không có).
- Tìm vật phẩm trên server không phân biệt dấu ("thoi vang" ra Thỏi vàng).
- Điện thoại: thanh dưới có nút Tìm + mục đã ghim, nút / ô sửa to hơn, ô tìm nhanh toàn màn hình.
- Sửa lỗi lưu cửa hàng khi cột "bán / mới" trả về true / false.

## Bot tham gia NRSD hợp lý
- Vào NRSD cắm cờ như người chơi (BlackBallWarService.joinMapBlackBallWar: cùng cờ với người cùng bang trong khu), trước đây cờ ngẫu nhiên nên đánh nhầm đồng đội.
- Có người cùng bang đang ở NRSD thì vào đúng khu đó (ưu tiên khu có đồng đội đang cầm ngọc) để thủ cùng.
- Bot đang cầm ngọc rồng sao đen giữ tới hết giờ, không đổi việc / rời map (rời map là rơi ngọc); đứng giữ, chỉ đánh trả người áp sát.
- Bot không cầm ngọc ưu tiên đánh người khác cờ đang cầm ngọc để cướp; đang đánh NRSD thì ở lại tới hết giờ (trước đây vài phút là đổi việc bỏ đi).

## Chỉ số vật phẩm sự kiện theo ảnh (16/11)
- Thủy Thủ Mặt Trăng (1991): KI +30%, KI +25.000. Bó Hoa Hồng (954): SĐ 22%, HP 15%, KI 15%. Balo Capybara hồng (1670): SĐ / KI / HP 12%, tăng 20% SM + TN khi đánh quái. Bong bóng thiên thần (1519): SĐ / HP / KI 19%, +18% sức đánh chí mạng. Bó Hoa Hồng 2 Mới (1925): SĐ 15%, HP 22%, KI 15%, né đòn 15%, Ngầu 2%. Pet Gấu Dâu (1914): SĐ 15%, HP 15%, KI 5%, Ngầu 2%. Chậu hoa hồng (1515): SĐ 18%, HP 15%, KI 15%, HP +10%/30s. Con Cat hường (1344): HP 18%, KI 18%, +10% sức đánh chí mạng, Đẹp 5%.
- Ghi vào item_template_option + item_shop_option (Dot139Migration, 1 lần). Món cũ trong túi người chơi tự đổi chỉ số khi đăng nhập (chỉ thay các dòng chỉ số, giữ sao pha lê, không giao dịch, hạn dùng...).
- Chỉ số mới 269 "Ngầu +#% giảm sát thương cho người xung quanh": ai đứng trong 200px của người đeo (kể cả người đeo) nhận ít sát thương hơn theo %, nhiều người đeo thì lấy mức cao nhất. vsItem 29.
- Chỉ số 83 "Tăng 20% sức mạnh và tiềm năng khi đánh quái" trước đây không có tác dụng, nay +20% TN / SM như dòng +% TN, SM.
- Đợt 2 (21 cải trang / đeo lưng / pet theo ảnh): CT Cađic SSJ3, Nón mèo, CT Gohan đi biển, Ván bay Magikarp, CT Hắc Mị Nương, CT Mabư nhí, Goku Tết, CT Pikkon, Chi Chi giỗ tổ, Pet Kirby, CT Lý Tiểu Nương Rực Rỡ, Cánh hào khí, Mị Nương, Karin Kid Lân 2025, CT Broly SSJ God, Goku giỗ tổ, CT Xên nhí, CT Cađic SSJ4, Kirin tuần lộc, Sói Lavender, Sói Bergamo. Dòng chữ nâu (đi chung, hợp thể, 3 con sói, Fide nhí...) là mô tả vật phẩm, đã đúng. Chạy 1 lần (server_migration 'event_items_1116b'), món cũ trong túi tự đổi khi đăng nhập.
- Chỉ số mới: 270 "Wow: Tăng #% Chí mạng cho người xung quanh" (trong 200px, lấy mức cao nhất), 271 "Cơ hội hạ độc đối thủ" (10% mỗi đòn trúng mất thêm 2% HP tối đa, boss tối đa 1 triệu), 272 "Hấp thụ sức mạnh rồi bộc phá" (cứ 10 đòn thì đòn thứ 10 x2 sát thương). vsItem 30.
- "+% vàng rơi" dùng chỉ số 268 cho đúng chữ trong ảnh (Goku Tết, Chi Chi giỗ tổ, Cánh hào khí). "Chống lạnh" (CT Cađic SSJ4) dùng chỉ số 106 có sẵn, trong game hiện "Không ảnh hưởng bởi cái lạnh".
- Đợt 3 (11 món theo ảnh): CT Android 21 Thân Thiện, CT Kirin múa lân, Chi Chi Tết, CT Goku SSJ Blue (4 dòng chỉ số ẩn + chống lạnh), Póc Noel, Bong bóng hoa hồng, Cờ hồn Mabư, Kirin chú cuội, CT Goku SSJ 4 Red, Cánh thiên thần sa ngã, Mị Hoàng Kim. Chi Chi giỗ tổ / Kirin tuần lộc đã đúng từ đợt 2. Chạy 1 lần ('event_items_1116c'); món cũ tự đổi khi đăng nhập, trừ Goku SSJ Blue (4 dòng ẩn đã mở sẽ bị quay lại nên chỉ áp dụng món mới).
- Đợt 4 (15 món theo ảnh): Chi Chi Áo Cưới Mới, Pet Po, Chi Chi Võ Đài, Bóng sinh nhật NRO, Cờ ngọc rồng 4 sao, Xe tăng Santa, Chan Xư S+, Giáo sư Bunma, Biden dracula, Ác Ma Pico, Poc satan, Pet Mông Quỷ, Mighty Mask, Bun ma phù thủy, Lồng đèn 2 lon. Chỉ số 43 / 44 (tấn công +% lên quái khỉ / mặt đất) trước không có tác dụng, nay có; thêm chỉ số 273 tấn công +% lên quái bay (vsItem 31). Chạy 1 lần ('event_items_1116d'); món cũ tự đổi khi đăng nhập.
- Mô tả vật phẩm có tác dụng thật: Pet Po biến người xung quanh (200px) thành bánh bao 5 giây, mỗi 30 giây (thân mới 2393 dùng hình Bánh dầy, vsData 37); Biden dracula +3% phản sát thương trong 5 giây, hồi 20 giây; Bun ma phù thủy +10% né đòn cho mọi người trong 300px trong 5 giây, hồi 20 giây; Kirin tuần lộc gần Póc Noel giảm 10% sát thương, Póc Noel gần Kirin tuần lộc +10% sức đánh chí mạng. Chi Chi Võ Đài + Pet Giru đã có từ trước.
- Cải trang không còn hạn sử dụng, trừ đồ ra từ mở hộp: InventoryService.stripCostumeHsd bỏ dòng 93 của cải trang mới tạo khi vào hành trang / rương (shop, boss, nhiệm vụ, sự kiện, giftcode...), giữ nếu đang mở hộp (UseItem, hộp item_box_reward, hộp đua top) hoặc mua lại từ ký gửi. Xoá dòng 93 của cải trang trong item_shop_option. Món cũ đang có trong túi giữ nguyên.
- Đợt 5 (ảnh Goku Day / Cađic): Avatar mũ rồng, CT Cađic SSJ / SSJ2, Goku cận vô cực (6 dòng ẩn, 15% né, option 274 '10% cơ hội ra Chống lạnh' khi mở dòng ẩn), CT Goku / SSJ / SSJ2 / SSJ3 / SSJ God, CT Goku SSJ 4 Red về 4 dòng ẩn, Vua Vegeta (giảm 50% sát thương từ quái có tác dụng). Hộp quà Goku Day / Goku Day VIP / Cađic VIP lấy đúng chỉ số từng món thay vì gắn cứng 25-27%; hạn 15 ngày (VIP 30 ngày), có tỉ lệ vĩnh viễn; hộp VIP thêm Goku SSJ 4 Red và Goku cận vô cực. Món có dòng ẩn không tự làm mới khi đăng nhập ('event_items_1116e', vsItem 32).
- Đồ Thần Linh (555 - 567) không có chỉ số khi ra từ hộp quà, shop, giftcode, panel, bot... (item_template không có dòng nào, chỉ đồ rơi từ quái / boss mới được gắn): gom bảng chỉ số đồ rơi vào ItemService.thanLinhStats, ItemService.fillThanLinh bổ sung chỉ số gốc +1 - 15% và yêu cầu sức mạnh khi vào hành trang / rương và khi nạp nhân vật (trang bị, hành trang, rương, đệ tử). Áo Thần Xayda bán ở shop có dòng chỉ số hiển thị.
- Sửa lỗi của bản trước: đồ nạp từ database bị coi là đồ mới, chuyển cải trang mở hộp từ rương sang túi có thể mất dòng hạn sử dụng; nay đồ đã lưu không bị đụng tới.
- Giày Thần Linh Trái Đất / Namếc: dòng hồi KI/30s lên bằng giày Thần Xayda (15% KI thay vì 5%, khoảng gấp 3); giày cũ dưới 3000 KI/30s tự nhân 3 khi đăng nhập / nhận đồ.
- Bot kẹt nhiệm vụ 25: bước "Tiêu diệt Số 2 (Android 19)" bot tìm nhầm boss Số 2 của Tiểu đội sát thủ (hạ cũng không được ghi), bước "Tiêu diệt Số 1 (Android 20)" có map 97 nên bot chỉ đứng ở map chờ mà không săn Dr.Kôrê. Nay bước hạ boss của nhiệm vụ 25 - 27 (Android 19, Dr.Kôrê, Android 15 / 14 / 13, Póc, Píc, King Kong) tìm boss theo mã boss như TaskService; boss chưa ra thì bot luyện tập chờ.
- Web panel: trình sửa quà dùng chung (rwEditor) cho Giftcode, giải NRSD đặc biệt, mùa VIP Tori Bot, nhiệm vụ KOL: mỗi món một dòng, gõ tên vật phẩm có gợi ý kèm hình, số lượng, hạn (KOL), chỉ số dạng thẻ chọn theo tên (nút nhanh Không giao dịch / Hạn 30 / 7 ngày), lên / xuống / nhân bản / xoá, thêm nhanh vật phẩm hay dùng, chọn từ thư viện, dán danh sách 'ID:số lượng | chỉ số'. Giftcode bỏ ô JSON thủ công (còn ở mục JSON nâng cao), NRSD bỏ chuỗi '2071:5,457:99'.
- Client PC / APK hiện sai 6 chỉ số mới (269 Ngầu giảm sát thương, 270 Wow chí mạng, 271 hạ độc, 272 bộc phá, 273 tấn công quái bay, 274 cơ hội ra Chống lạnh): OptionIdMap chỉ có 14 ô gửi option >= 255 nên báo 'hết ô trống' lúc khởi động; thêm 6 ô (45, 178, 181, 190, 215, 158) không món nào dùng, đổi ô 68 (Đá Titan đang dùng 'Dùng để nâng cấp áo') sang 41. vsItem 33.
- Script chạy server (run.bat, run_vps_yeu.bat / .sh) thêm -XX:-OmitStackTraceInFastThrow: lỗi lặp nhiều lần vẫn in đủ vị trí (trước chỉ in 'java.lang.NullPointerException' trống).
- KOL: quà hồng ngọc ngẫu nhiên (mã -2, ít nhất - nhiều nhất) bên cạnh ngọc xanh ngẫu nhiên (-1); panel có nút '+ Hồng ngọc ngẫu nhiên' và ô chọn đổi loại ngọc từng dòng.
- Giftcode và mùa VIP Tori Bot: quà ngọc xanh / hồng ngọc ngẫu nhiên (mã -11 / -12, số lượng = ít nhất, max = nhiều nhất; giftcode giữ -1 vàng, -2 ngọc, -3 hồng ngọc số cố định). Panel có nút '+ Ngọc xanh ngẫu nhiên' / '+ Hồng ngọc ngẫu nhiên' như KOL; Tori Bot ghi '10 - 50 ngọc xanh' trong mô tả gói.
- Panel trang Boss sai avatar (Ăn Trộm ra con rồng, Broly ra mẩu hình): bảng head_avatar ghép sai nhiều đầu boss; nay boss lấy hình đầu thật (ảnh đầu tiên của part đầu), đầu trong suốt (Bí ma, Ma trơi, Dơi) thì lấy hình thân.
- Gỡ 2 thú cưỡi Đại bàng đất sét nổ VIP (2121) / thường (2122): Dot56Migration thôi tự thêm lại; giữ dòng item_template (danh sách tra theo vị trí = mã) nhưng đổi thành 'Vật phẩm đã gỡ', bỏ chỉ số, xoá khỏi shop / hộp quà / ký gửi; ItemService.REMOVED làm getTemplate trả null nên món người chơi đang có tự mất khi đăng nhập. vsItem 34.
- Máy bay NRO (1954) có hình thú cưỡi riêng mount_84 theo bộ ảnh phi thuyền vàng NRO 12th (spritesheet 6 khung, ô 512): thêm chuyển động cho chữ 'NRO 12th' (gợn sóng theo cột + vệt sáng quét qua). Lớp 0 = cả phi thuyền sau nhân vật, lớp 1 = kính buồng lái mờ (alpha 90) + mép thân dưới buồng lái trước nhân vật; chân nhân vật ở ghế buồng lái (tâm khung). x1 - x4 (0,475 / 0,95 / 1,425 / 1,9 lần ô 512). Ảnh xem thử docs/may_bay_nro_12th_preview.gif. vsItem 37, vsRes 10.
- mount_84 hiện cả người: bỏ mép thân che chân ở lớp 1 (chỉ còn kính mờ alpha 55), chân nhân vật trên mặt ghế, phi thuyền thu nhỏ 20% (x2 = 0,76 lần ô 512). vsRes 11.
- mount_84 chỗ đứng theo ảnh chụp trong game: client đặt chân nhân vật ở tâm khung (đo được 1 px ô 512 = 1,92 px màn hình, Gohan nhỏ cao ~77 px ô). Chân nhân vật đặt trên sàn buồng lái (82, 298 trong ô 512), về lại cỡ 0,95 (bản thu 20% làm nhân vật nhô khỏi kính nhiều hơn). Nhân vật nhỏ nằm gọn trong kính, nhân vật thường nhô chỏm tóc. vsRes 12.
- mount_84 to thêm 20% (x2 = 1,14 lần ô 512) để nhân vật thường cũng lọt trong kính buồng lái. vsRes 13.
- mount_84: chân nhân vật hạ xuống dưới mép ghế (82, 316 trong ô 512) như đang ngồi; lớp 1 thêm vỏ vàng trước buồng lái (chỉ phần vỏ, không lấy nệm ghế tối) che chân. vsRes 14.
- mount_84 về cỡ 0,95 (x2) vì to quá, giữ chân dưới mép ghế. vsRes 15.
- Máy bay NRO (1954) chỉ số theo video: Sức đánh +7%, HP +7%, KI +14%, +5% May mắn, +12% TN, SM cho đệ tử khi sư phụ mặc (253), Không giao dịch ('event_items_1117a'); món cũ tự đổi khi đăng nhập.
- Chạy server trên điện thoại bằng Termux: termux_setup.sh (cài openjdk-21 + MariaDB, nạp team2026.sql, tạo user database nro vì MariaDB trên Termux chỉ cho user Termux đăng nhập qua socket, sửa Config.properties), run_termux.sh (wake lock, bật MariaDB, chạy run_vps_yeu.sh với RAM 512m), HUONG_DAN_TERMUX.md.
- Termux tự cài hết bằng một lệnh run_termux.sh (bỏ termux_setup.sh): chạy từ Download tự chép vào ~/nro_server, tự cài Java 21 + MariaDB, khởi tạo + nạp database, sửa Config.properties mỗi lần, tự đăng ký Termux:Boot, wake lock, in IP để kết nối.
- Termux cài một dòng từ GitHub (termux_install.sh: cài git + Java 21 + MariaDB, git clone --depth 1 Eng77-gif/Nro_Project về ~/nro_server, setup, bật server) và lệnh `nro` có menu (nro_termux.sh: bật / tắt / khởi động lại / log / cập nhật từ GitHub / sao lưu + khôi phục database vào Download/nro_backup / đổi RAM / IP; Termux:Boot tự bật server). run_termux.sh (chép tay từ Download) dùng chung nro_termux.sh.
- Termux: lỗi "Access denied for user 'nro'@'localhost'" khi bật server (user database không được tạo / sai mật khẩu, hoặc user ẩn danh ''@localhost của mysql_install_db chen vào). Mỗi lần bật server nro_termux.sh tự ensure_db: tạo / đặt lại mật khẩu user nro, xoá user ẩn danh, nạp database nếu trống, thử đăng nhập qua 127.0.0.1 và báo rõ nếu vẫn lỗi; bỏ cờ .termux_db_ok.
- Termux: "Cập nhật từ GitHub" trong menu nro tải bản mới nhưng menu đang mở vẫn chạy code cũ trong bộ nhớ (bật server sau đó không có bước tự sửa database). Cập nhật xong menu tự chạy lại bằng script mới (đang chạy thì bật lại server).
- Termux: giao diện menu nro mới: khung tiêu đề, màu, bảng trạng thái (server chạy / tắt kèm thời gian chạy và RAM đang dùng, MariaDB, địa chỉ game + panel, RAM tối đa, phiên bản), xoá màn hình mỗi lần vẽ, Enter để quay lại; vừa màn hình điện thoại dọc.
- Termux: "Unknown database team2026" khi cài: msql thử user Termux rồi mới tới root, lần thử đầu thất bại đã đọc hết lệnh SQL (heredoc) nên lần chạy bằng root rỗng, không tạo database / user. Nay dò trước user quản trị nào đăng nhập được (db_admin), hiện lỗi SQL, dùng lệnh mariadb / mariadb-dump (hết cảnh báo Deprecated).
- Termux: "ERROR 1044 Access denied for user ''@'localhost'" khi tạo database: MariaDB có user ẩn danh nên đăng nhập bằng tên user Termux vẫn "thành công" nhưng không có quyền gì, db_admin chọn nhầm. Nay db_admin chỉ nhận user đọc được mysql.user (thử user Termux, root, nro qua socket và 127.0.0.1); không user nào có quyền thì reset_grants: tắt MariaDB, bật lại --skip-grant-tables --skip-networking, xoá user ẩn danh, tạo nro toàn quyền (WITH GRANT OPTION, lần sau tự quản trị bằng nro), bật lại bình thường. Sao lưu / khôi phục dùng cùng user quản trị.
- Termux: chơi ngay trên điện thoại chạy server qua 127.0.0.1:14445. config_db đặt server.ip=127.0.0.1 (danh sách server gửi cho client sau đăng nhập trỏ về máy này); menu / nro ip hiện 127.0.0.1:14445 kèm IP wifi cho máy khác. Client DragonBoy249 bản 127.0.0.1 tạo bằng tools/client-db249/mod_apk.py (không đưa APK lên repo).
- Termux: menu nro làm lại: logo NRO chuyển màu + 7 viên ngọc hiện dần, bấm 1 phím, tự làm mới 15 giây, vòng xoay khi chờ, thanh tiến trình khi bật server (theo log tới "Bot: giữ"), server chết ngay thì báo + in cuối log (trước đây menu im lặng). RAM: nhập "8000" thiếu đơn vị làm Java lỗi "Initial heap size set to a larger value than the maximum heap size" -> số không đơn vị hiểu là MB, chặn quá 70% RAM máy, chọn mức có sẵn. Mật khẩu panel cố định (.termux_panel, đổi bằng mục 9) hiện trên menu thay cho mật khẩu tạm đổi mỗi lần bật. Log tô đỏ dòng lỗi. Database 127.0.0.1 / localhost: useSSL=false (hết cảnh báo SSL của MariaDB).
- Termux: menu nro đẹp hơn: logo NRO có hiệu ứng lửa chạy qua chữ, 7 viên ngọc hiện từng viên (★ rồi ●); khung trạng thái bo góc (đang chạy / khởi động / tắt, thời gian chạy "2g 05p", thanh RAM đang dùng / tối đa đổi màu xanh-vàng-đỏ, địa chỉ game, wifi, panel, tài khoản, MariaDB, phiên bản); menu chia nhóm Server / Dữ liệu / Cài đặt với nút số có nền màu.
- Termux: chơi trên chính điện thoại chạy server bị lag, không qua map được: log có "Thread starvation or clock leap detected (delta=1m22s)" = Android tạm dừng Termux khi mở game (server đo được chỉ ~6% 1 nhân lúc rảnh). Menu nro hiện cảnh báo khi log có "clock leap", phím L mở hướng dẫn: wakelock, pin không hạn chế, tắt "Suspend execution for cached apps", tắt hạn chế tiến trình con, khoá đa nhiệm, chia đôi màn hình.
- Lệnh admin xem thông tin server: "Máy" tính RAM dùng = tổng - MemAvailable (/proc/meminfo) thay vì tổng - free (Android / Linux coi bộ nhớ đệm là đang dùng -> 10/11 GB 91% dù server chỉ giữ 142 MB). "CPU: -100%" trên Android (getCpuLoad cần /proc/stat bị chặn trả -1): ẩn phần cả máy khi không đọc được, thêm % CPU của server tính từ thời gian CPU tiến trình giữa 2 lần xem.
- Đồng bộ database qua GitHub (repo công khai nên mã hoá): có file backup.key thì sau mỗi lần bảo trì (ServerManager.close) server tự mariadb-dump / mysqldump (tìm theo PATH hoặc @@basedir/bin), gzip, AES-256-GCM (PBKDF2-SHA256 200k vòng) thành sql/team2026.sql.enc, commit đúng file đó (user nro-server) và push; bị từ chối thì pull -X ours rồi push lại; GIT_TERMINAL_PROMPT=0 không treo khi chưa đăng nhập. Nạp lại: SqlBackup import (giải mã hết rồi mới nạp, sai mật khẩu báo lỗi). Windows: day_du_lieu_github.bat / nap_du_lieu_github.bat. Termux: phím G (mật khẩu, đẩy ngay, tải + nạp đè, lưu token), cài mới tự nạp bản mã hoá nếu có backup.key. backup.key được .gitignore.
- Dữ liệu GitHub dễ dùng trên VPS: trang panel "Dữ liệu GitHub" (3 bước: mật khẩu mã hoá, token GitHub, đẩy thử; trạng thái lần đẩy gần nhất + lý do lỗi, kích thước file, tự đẩy sau bảo trì bật / tắt). Đẩy bằng GitHub API (PUT contents) với token nên không cần cài git / clone; không có token thì dùng git như cũ. "Tải từ GitHub về": tải file mã hoá, thử giải mã (sai mật khẩu báo ngay, không ghi đè), đánh dấu sql/import.pending, server nạp đè lúc khởi động trước khi đọc database. Token lưu backup.properties (gitignore), không ghi vào nhật ký thao tác panel.
- Gộp SQL: sql/team2026.sql tạo lại từ database sạch đã chạy đủ mọi bản vá (dot89_datanro mô tả vật phẩm DataNRO, dot92_boxes quà hộp, các đợt migration tới nay), xoá sql/dot89_datanro.sql và sql/dot92_boxes.sql (Dot89 / Dot92Migration tự bỏ qua khi không có file; database đang chạy đã áp từ trước). Cài mới chỉ cần 1 file.
- Đăng nhập báo "Xin chờ 13731s": giờ đăng nhập / thoát lưu trong database nằm ở tương lai so với giờ server (dữ liệu tải từ VPS giờ Việt Nam, Java trên Termux chạy UTC lệch 7 tiếng) -> secondsPass âm, thời gian chờ = 5 - (số âm). VietLoader coi giờ tương lai là đã qua thời gian chờ. nro_termux.sh đặt TZ theo múi giờ Android (getprop persist.sys.timezone) cho Java + MariaDB.
- Chat thế giới / thông báo [HT] trên client J2ME: người đang bị hoá Halloween (Ma trơi, Dơi, Bí ngô, bánh bao) có avatar trống vì đầu hoá hình là ảnh trong suốt và đầu thay thế 2391 / 2392 client J2ME không vẽ được. Avatar chat thế giới giờ lấy đầu / thân thật của người chat (bỏ qua hoá hình).
- Theo yêu cầu: chat thế giới vẫn hiện hình con vật khi đang hoá Halloween (bỏ cách lấy mặt thật vừa làm). Ma trơi -> đầu 2391, Dơi -> 2392, thêm Bí ngô (đầu 760) -> đầu 2394 hình bí ngô 7060 (avatar 7062), bánh bao Pet Po (đầu 760 + thân 2393) -> đầu 2395 hình bánh dầy 12848; vsData 38 để client tải lại part.
- Popup chat thế giới J2ME của người đang hoá Dơi / Ma trơi hiện con báo tin mặc định (Bư đội nón) + con dơi nhỏ: ảnh đại diện 6099 (Dơi) 102x56 và 6100 (Ma trơi) 64x50 ở x1 to hơn khung avatar (50x45, như Kid Jiren 8094 trước đây) nên client không vẽ. Cắt sát + thu về 50x45 (x1..x4 tương ứng), vsRes 16 để client tải lại.
- Bấm vào avatar chat thế giới người đang hoá Ma trơi / Dơi thấy "dơi cõng ma trơi": popup vẽ cả người = đầu con vật (2391 / 2392...) + thân hoá hình (cũng là con vật). Thêm thân trong suốt 2396, chat thế giới gửi thân này khi đang hoá hình nên chỉ còn 1 con; vsData 39.
- Theo anh: 6099 (Dơi) / 6100 (Ma trơi) mới là ảnh đại diện; 6097 / 6098 là hình hiệu ứng khi bị đánh. Đầu chat thế giới 2391 / 2392 đổi sang ảnh 6100 / 6099, Bí ngô 2394 sang avatar 7062 (vsData 40). Trả 6099 / 6100 về ảnh gốc (lần thu nhỏ 50x45 trước là sai hướng, ảnh gốc vẫn hiện được), vsRes 17.
- Danh hiệu sức mạnh "Thiên đạo" (đệ tử / người chơi trên 90 tỷ): đổi theo v10 thành Thần hủy diệt cấp 1 / 2 / 3 (bỏ "Thiên đạo", "kẻ hũy diệt vũ trụ", "vô địch đa giới"), mốc sức mạnh như v10: GVT cấp 3 tới 100 tỷ, Thần hủy diệt cấp 1 tới 11.100 tỷ, trên đó cấp 2 (cấp 3 có trong danh sách như v10).
- Pet Po biến người xung quanh thành bánh bao: thay hình tạm Bánh dầy (12848, thân 2393) bằng bộ bánh bao có sẵn của game (đầu 1488, thân 1489, chân 1490 = ảnh bánh bao 13433-13439 có hoạt ảnh, avatar 13441; bộ đệ tử 2 cũng dùng). Chat thế giới: đầu 1488 -> 2395 dùng ảnh 13441, avatar 13441; vsData 41.
- Danh sách tin nhắn (chat thế giới) vẽ ảnh phần đầu: đầu 2391 / 2392 / 2394 dùng ảnh avatar 50px nên bí ngô / ma trơi to tràn ô. Đầu dùng ảnh nhỏ: Ma trơi / Dơi = avatar thu nhỏ còn 26px (icon mới 32308 / 32309), Bí ngô = 7060, bánh bao = 13440; avatar popup giữ ảnh to 6100 / 6099 / 7062 / 13441; vsData 42.
- Pet Po biến người xung quanh thành bánh bao: mỗi người chỉ bị biến tối đa 1 lần / 1 phút (5 giây biến + hồi), trước đây nhiều người / bot đeo Pet Po cùng khu thì cứ hết 5 giây lại bị biến tiếp.
- Bot đeo Pet Po (và các món chỉ có trong hộp quà bot không lấy được, vd Quà Trăng Khuyết đổi ở NPC): bản cũ bot "mua" được ở mọi shop; phần gỡ đồ mua sai chỉ gỡ món còn bán ở shop nên món nay không bán ở đâu bị coi là đồ rơi và giữ lại. BotGear.dropIllGotten gỡ thêm cải trang / pet / đeo lưng / thú cưỡi chỉ có trong hộp quà mà hộp không lấy được qua Santa / Urôn, quà boss, rơi / đổi / đua top sự kiện, vòng quay (tính lan hộp lồng hộp), cả trên người lẫn hành trang / rương bot.
- Panel: ô "Ai đang có vật phẩm?" ở trang Người chơi (lọc người chơi / bot) và trang Bot: chọn vật phẩm, liệt kê mọi nhân vật đang có (số lượng trên người / hành trang / rương, online, bot), bấm mở hồ sơ. API items/owners: người online + bot lấy trong bộ nhớ, còn lại đọc items_body / items_bag / items_box trong database (lọc LIKE rồi đếm đúng mã), tối đa 500 dòng, xếp theo số lượng.
- Console VPS báo lỗi liên tục (ConcurrentModificationException / NullPointerException trước đây) tại Inventory.dispose <- Player.dispose <- boss Siêu hạng leaveMap <- SuperRank.finishCombat: đối thủ ảo dùng chung hành trang với bản sao người chơi đọc từ database, kết thúc trận dọn hành trang trong lúc luồng boss vẫn dùng. Inventory.dispose duyệt bản chụp danh sách và bỏ ô null. (Bản sao đọc từ database, không đụng nhân vật đang online.)
- Không ai có Pet Po mà vẫn bị biến bánh bao: đệ tử đeo Pet Po cũng kích hoạt (NPoint của đệ), ô tìm vật phẩm trước đây không quét đồ đệ tử. Panel "Ai đang có vật phẩm?" thêm cột Đệ tử (bộ nhớ + cột pet phần tử 2 trong database); bot tự gỡ món chỉ có trong hộp không lấy được trên cả đệ tử.
- Bot Xayda có đồ Trái Đất / Namếc trong rương: bot tự nhặt mọi đồ rơi khi hết thời gian giữ đồ của người khác (đồ quái rơi theo hành tinh người đánh), đồ hạng cao thì cất rương. Bot không nhặt áo / quần / găng / giày / rada hành tinh khác nữa (trừ đúng hành tinh đệ tử của bot), đồ loại này đang có trong hành trang / rương bị dọn.
- Siêu Thị (map 84): NPC Dr. Drief (x 889) đứng ngay dưới cổng sang Sân sau siêu thị (936 - 960). Nới map thêm 5 ô (120px) về phía cổng: tile_map_data/84 40 -> 45 ô (lặp lại 5 cột nền / sàn), cổng dời ra 1056 - 1080, từ Sân sau về xuất hiện ở x 1020 (Dot139Migration sửa waypoints map 84 / 104), vsMap 15.
- Không ai đeo Pet Po mà vẫn thấy bánh bao: pet đi theo (ô pet) dùng số part gán cứng theo bộ dữ liệu cũ (Player.sendNewPet + UseItem), 33 / 68 pet lệch hình; Pet Minion Otto và Pet Baby Shark trỏ vào bộ bánh bao 1488 - 1490 nên có bánh bao đi theo người đeo. Pet giờ lấy đầu / thân / chân theo item_template (đã đúng, cùng hình bộ cũ); pet có template -1 (Xe tăng Santa, Khủng Long ngok, Ma cầu mưa) giữ case cũ. Sửa template Pet Thỏ mập chân 1093 -> 1094.
- Rà lỗi toàn bộ: chạy 32 bot liên tục ~10 phút không có exception (log server + nhật ký lỗi bot); biên dịch -Xlint tìm rơi nhánh switch. Sửa: (1) mở bảng Capsule chuyển map rơi xuống nhánh Ngọc rồng sao đen, gói tin bị nối thêm danh sách map NRSD (ChangeMapService); (2) Gói 10 viên capsule (193) rơi xuống 194 mở bảng chuyển map 2 lần (UseItem); (3) client cũ (< 2.1.4) nhận vàng dạng int bị ép kiểu tràn âm khi trên 2,1 tỷ, nay kẹp Util.toInt (Service / PlayerService, 4 chỗ). Các chỗ rơi nhánh khác (máy trạng thái boss, menu rồng thần, đệ tử, lời thoại nhiệm vụ rơi vào nhánh chỉ có break) là cố ý.
- Vẫn thấy người bị biến bánh bao (avatar bánh dầy trên lá) sau khi cập nhật: (1) Pet Po chỉ kích hoạt khi người chơi thật đeo (isPl), đệ tử / bot đeo không biến người khác nữa; (2) client J2ME nhớ avatar cũ 12848 của đầu chat 2395, chat thế giới đổi sang đầu mới 2397 (ảnh 13440, avatar 13441), vsData 43.
- Bỏ chặn vừa thêm: bot phải chơi như người thật nên Pet Po lại có tác dụng với mọi người đeo (người chơi, bot, đệ tử). Bot chỉ còn Pet Po khi có được hợp lệ (BotGear gỡ đồ chỉ có trong hộp quà bot không lấy được, cả trên đệ tử); mỗi người chỉ bị biến 1 lần / phút.
- Avatar hoá hình trong danh sách Tin nhắn lệch lên trên / sang trái ra ngoài khung (bí ngô đầu 2394 đặt -4,-4): căn tâm ảnh về giữa như đầu thường (~17x20 ở dx 4, dy 0): bí ngô 2394 (2,-1), bánh bao 2395 / 2397 (2,0), ma trơi 2391 (0,0), dơi 2392 (0,3); vsData 44.
- Vẫn thấy avatar bánh dầy trên lá (12848) sau khi cập nhật: trên server chỉ còn thân 2393 (hình bánh bao tạm cũ) dùng ảnh này, code không còn dùng thân đó. Đổi ảnh thân 2393 sang bánh bao 13440 để không còn đường nào vẽ ra bánh dầy (vsData 45). Thêm dòng "Bản server (20.jar) build lúc: ..." khi bật server và trong thông tin admin (file nro/build.txt đóng gói kèm) để biết VPS đang chạy đúng bản.
- yardratrose hoá Ma trơi mà chat thế giới hiện bánh dầy: ảnh nhỏ Ma trơi / Dơi cho đầu chat 2391 / 2392 mang số 32308 / 32309, vượt số ảnh lớn nhất của game (32307), client J2ME vẽ nhầm sang ảnh khác. Chuyển sang số trống 17531 / 17532 trong vùng ảnh có sẵn; vsData 46.
- Cả APK lẫn J2ME hiện avatar Bánh dầy cho người hoá Ma trơi -> lỗi ở dữ liệu server VPS (database máy thử không có): khi nạp head_avatar mỗi đầu giữ 1 dòng (database cũ có thể trùng), bỏ mọi dòng avatar 12848 (Dot139 xoá luôn trong DB), xếp theo mã đầu; in "Avatar hoá hình: Ma trơi 2391->..." lúc bật server và "Chat hoá hình: tên đầu X -> Y" mỗi tin chat của người đang hoá hình để đối chiếu.
- Panel → Nhật ký console: nút tải log về máy (chỉ các dòng lỗi kèm ngữ cảnh + dòng "at ..."; log đầy đủ từ file; 3000 dòng gần nhất). Server ghi toàn bộ console kèm giờ vào logs/console.log từ đầu lúc khởi động (bắt console trước khi nạp dữ liệu, có cả dòng bản build / avatar hoá hình), quá 20 MB đổi thành console.log.1; tải về tối đa 8 MB cuối mỗi file.
- Chỉ số 126 "Biến sôcôla làm yếu đi -#% sức đánh trong 30 giây" (Cờ hồn Mabư) trước đây không có tác dụng: nay biến sôcôla người xung quanh như chỉ số 29 và giảm #% sức đánh của họ trong 30 giây.
- Bot Up đệ chơi như người: mua Bùa Đệ Tử (522, đệ x2 sát thương quái) + Bùa Trí Tuệ (213, x2 TNSM) ở Bà Hạt Mít (gói 8h nếu dư ngọc, không thì 1h; gia hạn khi còn <10 phút), giữ sẵn ~90 đậu thần (mua Gói 30 đậu ở Urôn theo cấp cây đậu), đệ dưới 1/3 thể lực hoặc <50% HP thì ăn đậu. Bùa Trí Tuệ x2/x3/x4 của sư phụ nay áp dụng cả cho đệ tử (người chơi thật cũng được).
- Chat thế giới / Tin nhắn: admin hoá Ma trơi mà ô avatar hiện bánh bao dù log server đúng "đầu 651 -> 2391". Gốc: file part gửi client ghi theo thứ tự "select * from part" (không order by) còn client lấy part theo VỊ TRÍ -> trên MySQL/XAMPP của VPS thứ tự dòng khác id (bảng MyISAM / dòng chèn thêm), part 2391 rơi vào ô của part bánh bao. Nay đọc order by id, ghi đúng vị trí = id, id bị hở điền part trống (có log cảnh báo); vsData 47 để client tải lại part.
- Console VPS: ConcurrentModificationException ở PVPManager.update (danh sách trận PK bị thêm / bớt trong lúc duyệt) -> CopyOnWriteArrayList.
- Bỏ log "Avatar hoá hình" (lúc bật server) và "Chat hoá hình" (mỗi tin chat) sau khi đã xác nhận avatar hoá hình đúng.
- Panel Boss: không hiện boss đã huỷ còn sót trong danh sách quản lý (thẻ "#-10179934" không tên, 0 HP, Đang nghỉ).
- Hòm Halloween (1116): mở hòm phát hiệu ứng 70 (hòm bật nắp, ma bay ra) + 71 (đàn ma) tại chỗ người mở (cả map thấy), bảng quà hiện sau 1,5 giây.
- Hòm Halloween: thứ tự mở = đóng hành trang -> hiệu ứng mở như Capsule kì bí (hòm -> quà) -> hiệu ứng 70 (sau 2,5 giây) -> gần hết 70 chuyển sang 71 (sau thêm 1,3 giây).
- Hòm Halloween chỉ thấy hiệu ứng 71, không thấy 70: dữ liệu hiệu ứng 70 dùng toạ độ ảnh 2 byte (ảnh rộng > 255) nhưng server chỉ báo kiểu 2 byte cho hiệu ứng 60 -> client đọc sai, không vẽ. Nay tự nhận kiểu dữ liệu theo file (60, 62, 63, 65, 70 là kiểu 2 byte).
- Chat thế giới: bấm vào tin nhắn của người đang hoá hình (Ma trơi, Dơi, Bí ngô, bánh bao) hiện cả nhân vật hoá hình thay vì chỉ avatar: gửi đầu / thân / chân thật, avatar con vật trong danh sách đi qua trường headICON.
- Hòm Halloween làm theo video mẫu: hành trang không đóng, không hiện bảng quà; trời tối ~2 giây, hòm (hiệu ứng 70) bật nắp trên đầu người mở ~3 giây, đàn ma (71) bay quanh; xong nhân vật nói "Bạn nhận được <quà>". Rađa dò Zombie: hỏi "Đã tìm thấy Boss Zombie, bạn có muốn đến đó ngay ?" Đồng ý / Từ chối, Đồng ý thì dịch chuyển tới Zombie và mất 1 rađa (trước chỉ hiện danh sách).
- Hòm Halloween: hiệu ứng 70 hiện dưới chân khi gắn vào nhân vật -> trả về hiệu ứng bản đồ đặt tại người mở (hòm trên đầu như trước), 2 lượt.
- Zombie (sự kiện Halloween) xuất hiện cả ngày thay vì chỉ 21h - 22h.
- Hòm Halloween: video cho thấy chỉ có trời tối, không thấy hòm (70) và ma (71) -> gửi hiệu ứng với loop 2 thì client không vẽ; trả về loop 1 (như lần hòm hiện trên đầu) và phát lại lần 2 sau 1,5 giây.
- Hòm Halloween: hòm (70) hiện cạnh chân lệch phải -> dời lên trên đầu (x - 25, y - 70) như video mẫu.
- Rồng thần siêu cấp gọi như Rồng Băng (lệnh gọi rồng loại 1: quả cầu sáng, chớp trắng, trời tối, tự đóng hành trang) nhưng hình rồng là hiệu ứng 60 (rồng đen vàng + sét tím) lúc hiện, sau 6 giây chuyển 61 (rồng đứng yên); rồng đi thì trả hình gốc.
- Vật phẩm hiện hàng chục dòng "Không thể giao dịch" (Cánh thiên thần sa ngã...): refreshTitle (đổi chỉ số món sự kiện khi đăng nhập) lấy chỉ số mặc định đã có dòng 30 rồi còn giữ thêm dòng 30 cũ -> mỗi lần đăng nhập nhân 1 dòng. Nay không giữ dòng 30 cũ khi chỉ số mặc định đã có, và khi tải nhân vật gộp mọi dòng 30 trùng thành 1 (trang bị, hành trang, rương, đệ tử).
- Chỉ số theo ảnh: Cải trang Yardrat (592-594) Giáp+350, 10% né đòn, dịch chuyển tức thời; CT Gohan học đường (1933) HP+20%, KI+20%, SĐ+25%, +50% TN SM, sát thương chuẩn 10%, không giao dịch; CT Videl học đường (1934) HP+25%, KI+20%, SĐ+25%, +50% TN SM, giảm 10% sát thương, không giao dịch. Món cũ đổi chỉ số khi đăng nhập. Thú cưỡi chim đất VIP (2058) đã đúng ảnh.
- Chỉ số theo ảnh (đợt 8): Cải trang Sarah 676 / Android 21 678 / Muscular Lady 679 / Caulifla 680 (SĐ, HP, KI, giảm sát thương 10 / 14 / 16 / 18%), CT Xuka 819, Số 3 Poc 977, Thỏ hồng Bun ma 1041, Thỏ đỏ Chi Chi 1042, Bunma tóc nâu băng đô 1209, Bunma tóc tím thắt bím 1210, CT Poc Bikini 1235, CT Bunma rực rỡ 1476, CT Bunma Rider 1797, Nón Noel Xám / Đỏ / Xanh (386 - 394). Món cũ đổi chỉ số khi đăng nhập. docs/chi_so_tam.md cập nhật (bỏ CT bán ở Santa): còn 467 món.
- Mô tả cộng dồn có hiệu lực: Bunma tóc xanh neon / nâu băng đô / tím thắt bím (1208 - 1210) +3% sức đánh mỗi loại Bunma tóc khác ở gần, tối đa 10%; CT Poc Bikini thêm dòng giảm 5% sức đánh người xung quanh (option 265, tối đa 10 người, người mặc CT hè Pic / Poc / King Kong không bị ảnh hưởng). Số 3 Poc (cầu thủ) và Thỏ (Xinh) đã có hiệu lực từ trước. Chỉ số theo ảnh: Cải trang thành Chi Chi (408, 580, 724) SĐ / HP +20%, Cải trang thành Yarirobe (283) HP+10%.
- CT Chi Chi 724 bán ở Santa đã có chỉ số đúng (SĐ+20%, HP+17%, KI+17%) nhưng đợt 9 ghi nhầm thành SĐ / HP +20%: trả lại chỉ số Santa (cửa hàng + món cũ khi đăng nhập), đợt 9 chỉ còn 408, 580, 283.
- Cải trang Hải Tặc Tí Hon (One Piece: Luffy 618, Zoro 619, Sanji 620, Brook 621, Chopper 622, Nami 623, Franky 624, Usopp 625, Robin 626, Hải Tặc 628) theo ảnh: +5% sức đánh, +12% tốc độ chạy, (Chỉ số tăng khi ở gần CT Hải Tặc khác loại): mỗi loại Hải Tặc khác ở gần cộng thêm +5% sức đánh, +12% tốc độ, tối đa 4 loại. Món cũ đổi khi đăng nhập.
- Cải trang Hải Tặc (628) là hộp: bấm Sử dụng mở ra ngẫu nhiên 1 cải trang Hải Tặc Tí Hon (Luffy, Zoro, Sanji, Brook, Chopper, Nami, Franky, Usopp, Robin; giữ hạn dùng / không giao dịch của hộp), hiệu ứng mở như Capsule kì bí. Bỏ chỉ số đã đặt nhầm cho 628, không tính 628 vào nhóm Hải Tặc ở gần.
- CT Hải Tặc Tí Hon: chỉ số tăng đều theo số CT Hải Tặc khác loại ở gần, đủ 8 loại khác = tối đa 49% sức đánh, 108% tốc độ chạy (1 loại: 11% / 24%, 4 loại: 27% / 60%). Mô tả 628 trả về như data gốc "Cải trang Hải Tặc Tí Hon".
- CT Hải Tặc Tí Hon: tối đa 48% sức đánh (không phải 49%), tốc độ chạy vẫn 108%.
- CT Hải Tặc Tí Hon: sức đánh tăng 5-10-15-20-25-30-35-40-45% (mỗi loại Hải Tặc khác ở gần +5%, đủ 8 loại = 45%), tốc độ chạy 12% mỗi bậc tới 108%.
- Nhóm Đôrêmon theo ảnh: Xekô 863 HP+20% KI+20%, Chaien 864 SĐ+20% HP+5%, Đôrêmon 806 giáp 20% + 10% né, Nobita 862 chí mạng 5% + SĐ 15%, Xuka 1992 như Xuka 819; dòng set (Ở gần đủ 5 loại +20% sức đánh +50% tốc độ chạy) nay có hiệu lực: người mặc 1 món nhóm Đôrêmon đứng gần đủ 4 loại còn lại thì +20% SĐ, +50% tốc độ chạy.
- Cải trang Đôrêmon 806: dòng giáp dùng option 47 (Giáp+20) thay cho 94 (Giảm 20% sát thương).
- Cải trang Đôrêmon 806: giáp về lại option 94 (giáp 20%, như ngọc rồng 2 sao).
- Ngũ Hành Sơn: bỏ 3 cải trang đệ tử tự tạo 2128 - 2130 (trùng món có sẵn), đổi quà / chỉ dành cho đệ dùng cải trang gốc 548 Bát Giới, 547 Ngộ Không, 1302 Sa Tăng; món 2128 - 2130 người chơi đang có tự đổi về món gốc khi tải nhân vật, dòng 2128 - 2130 thành vật phẩm đã gỡ.
- Xoá hẳn các mã vật phẩm cuối bảng không còn dùng: Đại bàng đất sét nổ 2121 / 2122, thú cưỡi đã xoá 2124 - 2127, cải trang đệ tử tự tạo 2128 - 2130. Danh sách vật phẩm tra theo vị trí nên dồn 2 món còn dùng: Thú cưỡi Kỳ Lân 2123 -> 2121, Con dấu VIP 2131 -> 2122 (đổi mã ở cửa hàng, hộp quà, sự kiện, ký gửi và đồ người chơi; Đại bàng cũ thành ô trống, CT đệ tử 2128 / 2129 / 2130 thành 548 / 547 / 1302). vsItem 38 để client tải lại bảng vật phẩm.
- Dòng cải trang Tôn Ngộ Không (544 - 546, Ngộ Không đệ 547, Bát Giới đệ 548, Sa Tăng đệ 1302) chung chỉ số, thêm dòng giảm 10 - 15% sát thương (đồ mới đổi ở Đường Tăng và món cũ khi tải nhân vật).
- 8 cải trang chưa từng có hình (ảnh 1x1 đen, không đầu / thân / chân), không nơi nào phát: Fide chai 1839, Test 1849, Sida 1905, Heles 1908, Rumsshi 1911, Mosco 1912, Champa 2062, Belmod 2063 -> "Vật phẩm đã gỡ" (giữ mã vì bảng tra theo vị trí), bỏ chỉ số, món cũ tự mất khi tải nhân vật; panel Vật phẩm ẩn các ô "đã gỡ / đã xoá".
- Cải trang Trâu (vàng 843, đen 844, trắng 845, nâu 853 - 855, đốm 856 - 858): HP+31%, HP+50%/30s, sức đánh+21%. Món cũ đổi khi đăng nhập.
- Cải trang Pan VIP (1921): hút 14% HP (biến tấn công thành HP), +100% may mắn, không giao dịch. Món cũ đổi khi đăng nhập.
- Cải trang Fide vàng (629): sức đánh 22%, KI 19%, HP 19%, giáp 19% (option 94), không giao dịch; cả món rơi từ boss Fide Vàng / Death Beam. Món cũ đổi khi đăng nhập.
- Cải trang Fide vàng rơi từ boss Fide Vàng / Death Beam: hạn sử dụng ngẫu nhiên 7 - 30 ngày (trước cố định 20 ngày).
- Chỉ số theo ảnh: CT Thỏ đại ca 463 (kháng TDHS, +25% TĐ chạy, biến cà rốt người xung quanh mỗi 30 giây trong 5 giây), CT Nàng Tiên Cá 681 (SĐ / HP / KI +20%, giáp 20%, không giao dịch), CT ma trơi 642 / dơi nhí 643 / bộ xương 644 - 646 (hút 4% HP, KI xung quanh mỗi 5 giây, SĐ 20%, HP 17%, KI 17%). Món cũ đổi khi đăng nhập.
- Rađa dò ngọc rồng Namếc làm lại như bản gốc (ảnh): mỗi dòng "N Sao:map (khoảng cách m)(người cầm)" (khác hành tinh thì "Namếc ( ? m)"), nút "Đến ngay Viên N Sao 10 ngọc", "Đến ngay Viên N Sao 100k vàng", "Kết thúc"; tới viên sao nhỏ nhất đang có (không tính viên mình cầm), đang cầm ngọc thì chỉ xem.
- CT Sơn Tinh 421 / Thủy Tinh 422: SĐ 12%, giáp 12% (option 94), HP/KI 22%, tăng 20% TNSM khi đánh quái (migration `event_items_1119o`).
- Nhóm Piláp (CT Pi láp 635, Mai 636, Su 637) theo ảnh: SĐ 10%, +33% TĐ chạy, TN,SM ngẫu nhiên 5 - 15%, ở gần 1 CT nhóm Piláp khác loại +20% SĐ +66% tốc độ, gần 2 loại +30% SĐ +100% tốc độ, không giao dịch. Món cũ đổi 1 lần khi đăng nhập (giữ TN,SM đã quay).
- Chỉ số theo ảnh: CT Póc Android sát thủ 583 (SĐ / HP 8%, giáp 8%, cộng khi ở gần Android Sát Thủ khác loại, không bán lại), CT Bum ma 581 (SĐ / HP 21%), CT Lý Tiểu Nương 582 (SĐ / HP 22%), CT Urôn 719 (SĐ / HP / KI 18%, +20% vàng từ quái, thêm 2 ngọc mỗi ngày khi đánh quái), CT Sói Basil 730 (SĐ 20%, HP / KI 17%, cơ hội +10% sát thương lửa khi cận chiến quái - option 165 nay có tác dụng: chiêu đấm lên quái, 30% cơ hội), Xe tuần lộc 746 (bay không tốn KI, chí mạng 1%, +25% tốc độ chạy), Bông tuyết 745 (không ảnh hưởng bởi cái lạnh).
- CT Siêu Thần Xayda 911 theo ảnh: SĐ 22%, giáp +450, 30% né đòn, giảm 10% thời gian hồi Khiên, không bán lại.
- CT Píc 633 / King kong 634 (trước không có chỉ số) giống CT Póc: SĐ / HP 8%, giáp 8%, cộng khi ở gần Android Sát Thủ khác loại, không bán lại.
- CT Siêu Thần 591 (Siêu Thần Xayda tóc xanh) theo ảnh: giáp +450, 30% né đòn, dịch chuyển tức thời (bỏ SĐ / HP / KI 15% tạm). CT Giáo sư Bunma 1937: thêm dòng không giao dịch (chỉ số đã đúng ảnh).
- Theo ảnh: CT Siêu Thần Trái Đất 905 / Namếc 907 giống CT Siêu Thần Xayda; CT Goku GT 1957 (HP 29%, HP +15000, giáp +15000, giảm 15% sát thương); Máy bay 41 1798 (SĐ 10%, HP / KI 8%, +25% TN,SM cho đệ tử); Phượng hoàng lửa 1144 (bay không tốn KI, +25% tốc độ chạy, SĐ 5%); Gậy phép Frieren 1571 (SĐ 14%, HP / KI 12%; đi cùng CT Frieren +6% SĐ +6% chí mạng - nay có tác dụng); CT Himmel 1632 (SĐ / HP / KI 25%, chí mạng 10%, phản 10% sát thương, may mắn 15%, SĐ chí mạng 15%); Pet Bư Noel 1953 (SĐ 11%, HP 12%, KI 20%). Tất cả không giao dịch. Máy bay giấy, Pet Gấu Dâu đã đúng ảnh.
- Bật sự kiện Nhà giáo 20/11 (tự chạy 15/11 - 22/11) song song Halloween (Halloween hết lịch 19/11 nên bật tay, tắt trên panel / lệnh tudong 7). Sửa mẫu NPC bị hở mã 85 - 102: NPC 103 - 111 (Cây hoa hồng 20/11...) trước lỗi Index out of bounds không đặt được, nay điền chỗ trống cho đúng vị trí (client tải lại mẫu NPC: vsMap 16).
- Chỉ số theo ảnh shop 20/11 (Quy Lão): CT Chi Chi Hoa Hồng Xanh 1795 (SĐ 26%, HP 24%, Cool +16% SĐ bản thân và đồng minh - option mới 275 tác dụng như Đẹp 117, may mắn 22%), Đeo lưng lồng đèn Tết 1963 (HP 10%, HP +7000, dành cho đệ tử 2), Bóng mờ NRO 1971 (SĐ 5%), Hiệu ứng hoa Tết 1976 (HP 5%, HP +7500), Ba lô ngọc rồng 1941 (SĐ 17%, HP 20%, SĐ chí mạng 14%, tấn công +10% lên boss), Bảng đen 1943 (SĐ 8%, HP 10%, KI 8%, chí mạng 9%, sát thương chuẩn 5%), CT Quy lão Kamê 710 (SĐ 22%, HP / KI 20%, x3 chưởng, +35% TN,SM đệ tử, không bán lại), CT Jacky Chun 711 (SĐ 23%, HP / KI 21%, x4 chưởng, +50% TN,SM đệ tử, không bán lại). Không giao dịch cho đồ sự kiện. Client tải lại bảng option (vsItem 39).
- Đua top 20/11 như bản chính thức: Giao 7 viên ngọc rồng (Quy Lão nút "Giao 7 viên ngọc rồng", mỗi bộ 1 - 7 sao 1 điểm), Hộp quà 20-11 VIP / Hộp quà 20-11 (mỗi lần mở hộp 1 điểm), thay top Tặng hộp trà; quà như top cũ. Chốt đua top Halloween ngày 19/11 (lần đầu chạy jar từ 19/11), Halloween vẫn chạy song song nhưng không cộng điểm top nữa, Chi Chi hiện top Halloween để nhận quà. Chi Chi hiện top của mọi sự kiện đang chạy; cửa hàng Chi Chi khi 2 sự kiện cùng bật: đồ sự kiện trước ở trên, sự kiện sau ở dưới.
- Cửa hàng Chi Chi 20/11 theo ảnh bản chính thức: Hộp quà 20-11 20tr vàng (HSD 30 ngày), Hoa cúc 30tr vàng, Bao bì thiệp 10 ngọc, Kéo tỉa hoa đặc biệt 10 ngọc, Kéo tỉa hoa 40tr vàng (HSD 35 ngày), CT Quy lão Kamê 3000 ngọc, CT Jacky Chun 1000 ngọc, CT Android 21 Tiến Sĩ 5999 ngọc (SĐ 24%, HP / KI 22%, x5 chưởng, +60% TN,SM đệ tử, không bán lại), thêm Giỏ hoa 20/11 (2123, 20 ngọc, mở ra quà như Hộp quà 20-11) và Giấy tốt nghiệp (2124, 50 ngọc, mỗi tờ 1 điểm top Giấy tốt nghiệp); bỏ Rađa phóng xạ và dòng Kéo tỉa hoa giá cũ trùng. Bà Hạt Mít: Túi trà khô không tốn vàng, Hộp trà 30tr vàng, Hộp trà hoa cúc 5 ngọc, Thiệp chúc thường 15 ngọc, Thiệp chúc đặc biệt 30 ngọc. Top 20/11 ở Chi Chi xếp: Giao 7 viên ngọc rồng, Hộp quà 20-11 VIP, Hộp quà 20-11, Giấy tốt nghiệp.
- Sự kiện 20/11 theo bài diễn đàn chính thức: quà 4 đua top (Hộp quà 20/11 VIP, Giấy tốt nghiệp, Hộp quà 20-11 top vàng, Tặng bộ ngọc rồng) đúng từng hạng, quà thêm cho top 1 đạt 25.000 / 41.250 / 65.000 điểm; điểm top tính khi mua: Hộp quà 20-11 ở Chi Chi (vàng), Hộp quà 20-11 VIP đổi 99 điểm ở Quy Lão; x3 TNSM đến hết 22/11, x3 thẻ nạp 00:05 21/11 - 23:59 22/11 (khi 20/11 đang chạy); Giỏ hoa 20/11 là vật phẩm đua top (không mở ra quà); CT đệ tử Tí 1371 (SĐ 24%, HP / KI 22%, chống lạnh, tấn công +30% khi đánh quái); 2 dòng Kéo tỉa hoa giá cũ và Hộp quà (hoa hồng) trùng không bị tạo lại.
- Quà hộp 20/11 theo ảnh: Hộp 20/11 VIP (CT Giáo sư Bunma / Tiểu thư Malfoy bảo hiểm 200, Trứng ve sầu, Cờ hoa tuyết bảo hiểm 70, Rương mảnh thiên sứ x10, Bút chì hồng 3% vĩnh viễn, Hộp nâng cấp đồ thiên sứ, CT Nappa Aura có bảo hiểm, Rương sao pha lê VIP, Pháo hoa NRO bảo hiểm 70); Hộp tháng 20/11 (CT đệ tử Sửu / Dần / Tí, Thầy giáo Raddit / Goku, Avatar Cử nhân, Bóng WC bảo hiểm 300, Lồng đèn Hốc trưởng, Cánh hào khí bảo hiểm 100; hạn dùng + 1% vĩnh viễn); Giấy tốt nghiệp mở ra quà (Chi Chi Áo Cưới, Mị Nương, CT đệ tử, Thầy giáo, Avatar Cử nhân; hạn 15 / 30 / 45 ngày + 2% vĩnh viễn).
- Top Hộp quà 20-11 (vàng): top 1 thêm Sao pha lê vàng lấp lánh +10% vàng từ quái, top 2 +9% (chỉ số đặt lúc nhận quà).
- Năng lượng tà ác (2098) trước dùng không có tác dụng: nay dùng được, 10 phút (cộng dồn) giảm 10% chí mạng, +100% sức đánh lên quái, hiện ô thời gian.
- Năng lượng tà ác tối đa 10 phút như cuồng nộ (dùng lại thì về 10 phút, không cộng dồn). Nâng chỉ số Bông tai Porata cấp 3 ở Bà Hạt Mít theo bản chính thức: 50%, 500 ngọc; có Khóa chỉ số 1 Bông tai cấp 3 thì hiện nút "Dùng khóa chỉ số dòng 1 (số khóa)" (giữ nguyên dòng 1, quay lại dòng 2, mất 1 khóa mỗi lần) và "Nâng cấp không dùng khóa" - trước đây khóa không dùng được.
- 20/11 phần còn lại theo diễn đàn: sấy Túi trà khô 90 giây ở Bà Hạt Mít (quay lại nhận, hoặc 5tr vàng sấy cấp tốc); tặng Hộp trà hoa cúc ở Quy Lão ra Sách giáo khoa, mở Sách giáo khoa ra cải trang (thêm CT Gohan học đường); Thiệp chúc thường / đặc biệt mở ra vật phẩm (đặc biệt có Pet Capybara hồng); tặng hoa cho Whis (1 đóa: x2 TNSM sư phụ và đệ tử 30 phút; 10 đóa: thêm quà đặc biệt - CT Videl / Gohan học đường); danh hiệu Gõ Đầu Trẻ 60 ngày khi trong 1 ngày tặng 99 Hộp trà hoa cúc / mở 49 Thiệp đặc biệt / tặng 49 hoa; Lời chúc xin ở menu người chơi khác (nút xuất hiện ngẫu nhiên, tối đa 10 / ngày) thay vì rơi từ quái; Mảnh giấy rơi ở Rừng Bamboo / Dương xỉ / Cọ / Đá (999 / ngày), Keo dán từ Ốc sên, Nia tre thêm từ boss; Vòng quay Thượng Đế 20/11: Bó hoa hồng, Bó hoa vàng, CT Bunma Ả Rập, Bút chì hồng, Hematite (khóa). Sửa bản thử ghi nhầm quà vào hộp Giao Người tuyết (Giáng sinh).
- Gói hình x4 anh gửi (17784 - 17843): thêm / thay icon (tự thu nhỏ x1 - x3); Giỏ hoa 20/11 dùng hình 17842, Giấy tốt nghiệp 17843, Con dấu VIP 17805 (trước mượn hình Con dấu). Client tải lại (vsData 48, vsItem 41).
- Gói x4 thứ 2 (Nr_Part.sql + 3 ảnh biến hình): thêm part 2398 - 2409 (khỉ xanh, Broly xanh, Broly xanh áo choàng, Gohan SSJ) kèm avatar đầu; thêm Cải trang Gohan SSJ (2125, chỉ dành cho đệ tử, SĐ 20 - 25%, tấn công +5.000 - 10.000) vào quà Hộp tháng 20/11 (hạn dùng + 1% vĩnh viễn) và Giấy tốt nghiệp (15 / 30 / 45 ngày + 2% vĩnh viễn); ảnh biến hình aura_11 - 13 của gói nhập thành aura_123 - 125 (8 khung) vì 11 - 13 đã là hào quang thẻ radar. Client tải lại (vsData 49, vsItem 42).
- Thẻ Broly (radar no.21) theo ảnh: Mảnh Broly (2126) đổi ở Bà Hạt Mít (nút "Đổi Mảnh Broly": 5 Mảnh Đội trưởng Vàng + 5 Mảnh Rồng thần Namếc + 10 Mảnh Khỉ Oozaru); Mở khóa +1% vàng rơi; Lv.1 tấn công +5% khi đánh quái, +3% vàng rơi; Lv.2 chí mạng +5%, +3% vàng rơi; Lv.3 +5% SĐ chí mạng, +4% vàng rơi; hình theo cấp khỉ xanh -> Broly xanh -> Broly xanh áo choàng, hào quang 123 / 124 / 125; số mảnh lên cấp như Oozaru (10 / 125 / 125).
- Đổi Mảnh Broly chỉ ở Bà Hạt Mít Siêu Thị (map 84), các map khác không hiện nút.
- Sự kiện 20/11 theo video Ơn Thầy Nghĩa Trò: NPC có nhiều sự kiện hiện nút riêng từng sự kiện ("Sự kiện 20-11", "Sự kiện Halloween"; Quy Lão "Tặng hộp trà"); Bà Hạt Mít "Làm Túi trà khô / Hộp trà / Hộp trà hoa cúc / Thiệp chúc thường / Thiệp chúc đặc biệt" với hộp thoại "Để làm ra 1 ... cần" (Túi trà khô: "90 giây tới nhận hàng" / "Sấy lấy liền 5tr vàng"); tỉa Bông hồng chờ 3 giây, kéo thường được 1 Đóa hoa hồng và có thể hụt (mất kéo), kéo đặc biệt được 1 Bó hoa hồng không hụt; Whis Hành tinh Kaio: "Tặng Bó hoa hồng" (x2 kinh nghiệm sư phụ + đệ tử 30 phút) / "Tặng 10 Bó hoa hồng" (60 phút + quà: CT đệ tử Sửu / Dần / Tí 15 ngày, CT Videl học đường...) / Hướng dẫn thêm; Que tre chỉ ở nhiệm vụ Bò Mộng khó / siêu khó (1 que); Keo dán từ Ốc mượn hồn / Ốc sên; danh hiệu Gõ Đầu Trẻ SĐ 8%, HP / KI 10%, chí mạng 10%; CT đệ tử Sửu / Dần SĐ 25%, HP / KI 23%, chống lạnh, hút 5% HP KI xung quanh; shop Quy Lão thêm CT Chi Chi giỗ tổ, Chi Chi Hoa Hồng Xanh, Frieren, Bunma rực rỡ, Pan VIP, Pet Hải Ly 499, Rương Rồng Thần HSD 30 ngày; KOL VIP nhiệm vụ 6 thêm 10 Hộp Goku VIP + 10 Hộp Cađíc VIP.
- Cửa hàng đổi điểm Quy Lão 20/11 đúng 25 món và đúng thứ tự như video: Hộp quà Cađíc VIP, Hộp quà Goku Day VIP 2025, Hộp quà 20-11 VIP, Trứng Vàng Rồng Nhí, Rương Rồng Thần VIP (99 điểm, HSD 30 ngày) - Khủng Long Thơ Mộng, Pet Hải Ly, CT Himmel, Pet Mèo thần tài (499) - Ba lô ngọc rồng, Đeo lưng dụng cụ học tập, Cân Đẩu Vân Thơ Mộng (750) - Bảng đen, Ván bay sao băng, CT Chi Chi giỗ tổ (HSD 30), CT Black Goku Rose, CT Chi Chi Hoa Hồng Xanh (HSD 30), CT Frieren, Bunma rực rỡ, Pan VIP (999) - Bóng mờ sao may mắn, Hiệu ứng hoa Tết, Bóng mờ NRO, Bư tập tạ, Đeo lưng lồng đèn Tết (1999); bỏ các món không có trong video. Halloween và 20/11 cùng bật thì cửa hàng Quy Lão theo sự kiện mới nhất (20/11).
- Thẻ Broly theo ảnh: Mở khóa + Lv.1 cần 15 mảnh, Lv.2 50, Lv.3 50. Mô tả Con dấu VIP: "Tạo Sách Tuyệt Kỹ 2 dòng, tăng tỉ lệ ra sách 3 dòng và 4 dòng" (công dụng đã có: đổi sách 100%, tối thiểu 2 dòng, 10% ra 3 dòng, 5% ra 4 dòng).
- Mô tả Con dấu VIP về "Vật phẩm sự kiện".
- Sửa lỗi giá shop Chi Chi 20/11 trên VPS (giá cũ 37Tr / 2,1 tỉ, Sách giáo khoa lọt vào shop, Rađa phóng xạ còn): các bản trước sửa công thức sự kiện theo id dòng, nhưng id của sự kiện 20/11 / Giáng sinh trên mỗi máy chủ khác nhau nên VPS bị sửa nhầm dòng (lệch 19: cả vài món Giáng sinh bị đổi giá / mất). Đợt 140 xoá toàn bộ công thức 2 sự kiện rồi thêm lại đúng bản chuẩn theo nội dung (giá, HSD, thứ tự shop Chi Chi / Quy Lão / Bà Hạt Mít, Giáng sinh như gốc); bỏ hết lệnh sửa theo id.
- Halloween qua 19/11 vẫn chạy (chế độ tự động): event.active trong Config.properties trước đây cho chạy mãi không xét ngày. Nay các sự kiện ghi trong event.active vẫn theo lịch, hết lịch tự tắt; muốn chạy ngoài lịch thì bấm Bật trên panel.
- Đua top mọi sự kiện chỉ tính đến 15 ngày trước khi hết sự kiện: qua ngày đó tự chốt top (Chi Chi chuyển sang nhận quà, không cộng điểm nữa), sự kiện vẫn chạy tiếp; sự kiện ngắn hơn 15 ngày thì chốt khi hết sự kiện như cũ; Chi Chi hiện số ngày còn lại theo ngày chốt top. Sự kiện 20/11 theo diễn đàn: 19/11 - hết 17/12 (đua top tính đến hết 2/12).
- Hết sự kiện thì các nút top của sự kiện đó ở Chi Chi tự tắt (trước còn hiện thêm vài ngày); quà top chưa nhận vẫn nhận ở nút "Nhận thưởng Sự kiện Đua Top" trong hạn.
- Hết sự kiện (hết lịch) thì quà đua top chưa nhận của sự kiện đó mất luôn (top đã chốt 15 ngày trước khi hết nên người chơi có 15 ngày để nhận). Sự kiện ngắn hơn 15 ngày (top chốt lúc hết sự kiện) vẫn còn hạn nhận ở nút "Nhận thưởng Sự kiện Đua Top"; tắt tay trên panel không xoá quà.
- Chỉ số theo ảnh (đợt 24): Ván Rồng 7 sao (+7% vàng rơi đúng dòng), CT Fide nhí (SĐ / HP / KI 21%, chống lạnh, 2 dòng chỉ số ẩn), Pet Capybara xì mũi, CT Broly SSJ4, CT Broly SSJ God, Ván bay Magikarp, CT Cađíc Dragon, CT Pôcôlô Dragon, Avatar mũ rồng (3 hành tinh), Cờ dây pháo, CT Thần tài (3 hành tinh), Cờ bao lì xì, Thỏi vàng bay, Cửu Hoàn Thiên Tích Trượng, Như Ý Kim Cô Bổng, CT Hổ vàng, Nón Hổ vàng, Pet Ngựa Thần Tài, Pet ngựa chiến, Đeo lưng Bao lì xì. Món cũ đổi khi đăng nhập (trừ CT Fide nhí).
- Đợt 25 (ảnh): chỉ số Nón Hổ trắng, Nón Chuột / Nón Trâu may mắn (HP 30%, HP+50%/30s, SĐ 20%), Cây trúc, CT Hit, Bút chì hồng (giảm 5% hồi Khiên), CT Gohan SSJ thêm dòng Dành cho đệ tử 2 + Không giao dịch (migration event_items_1123c).
- CT Hổ trắng (ảnh): HP / KI / SĐ 23%, giáp 11%, HP+11%/30s, không thể bán lại (migration event_items_1123d).
- Cập nhật 3 gói: panel icon NRO Art V3.1 (data/panel/index.html), trang web Đăng nhập mới (đổi Vũ trụ, Turnstile, thích bài, ảnh đính kèm, bài ghim 20/11 / Halloween; bảng web_post_like + cột photo tự tạo ở Dot112), menu Termux có hiệu ứng nro-ui.sh. Sửa ảnh data/web/assets/guide/ bị 404.
- Đợt 26 (ảnh): chỉ số CT Thầy giáo Goku, Chi Chi Võ Đài, Zenitsu, Máy Bay Xám, Cờ hồn Xên Bọ Hung, Phong Xích Lan, Bí Ngô Cánh Dơi, Đuôi rắn rực lửa, Đeo lưng Kẹo Noel, Kiếm Kitetsu, Avatar Cử nhân (migration event_items_1123e).
- Mô tả có tác dụng thật: Zenitsu làm người đứng gần (300px) bị 30% hụt khi đánh quái; dòng 'Đi cùng CT Diệt Quỷ +2% SĐ, tối đa 18%' (mỗi người mặc Tanjiro / Inosuke / Zenitsu / Nezuko đứng gần +2%). Mô tả CT đệ tử Tí theo ảnh.
- CT Thầy giáo Goku (dòng 'Làm tăng trọng lực'): người đứng gần (300px) bị chậm 70% tốc độ chạy.
- Chỉ số CT Black Goku SSJ White (+2% SĐ khi ở gần CT Black Gohan Rose, có tác dụng thật), CT Zamasu theo ảnh (migration event_items_1123f).
- Chỉ số CT Black Gohan Rose theo ảnh (migration event_items_1123g).
- Sự kiện chế độ Tự động: tới lịch (Lần diễn ra) là tự chạy, hết lịch tự tắt, không còn bị event.active / giới hạn chỉ Halloween chặn; bấm Tự động trên panel là bật lịch cho sự kiện đó; 20/11 bật tự động.
- Chi Chi hiện 7 nút top (4 của Hè 2): bật tay cũ của Hè 2 trước bị khoá nên không chạy, bỏ khoá thì chạy lại. Xoá các bật tay cũ (trừ Halloween, 20/11), Chi Chi chỉ còn 4 top 20/11.
- Mở hộp quà sự kiện (Hộp quà 20-11, Giấy tốt nghiệp...) hiện lại thông báo 'Bạn nhận được ...' sau hiệu ứng mở hộp.
- Thông báo mở hộp chỉ ghi 'Bạn nhận được <tên món>', không ghi hạn (ngày / vĩnh viễn).
- Thông báo mở hộp bỏ luôn đuôi [bảo hiểm], chỉ còn 'Bạn nhận được <tên món>'.
- Thông báo mở hộp bỏ luôn số lượng (x2, số vàng / ngọc): chỉ 'Bạn nhận được <tên>'.
- Thông báo mở hộp: quà vàng / ngọc vẫn ghi số (vd Bạn nhận được 5.000.000 vàng), món khác chỉ ghi tên.
- Trang web mới đưa lên Cloudflare Worker (nro-web.dov77471.workers.dev); deploy_worker.sh gửi kèm ảnh trong assets/guide/ (trước bỏ sót thư mục con).
- Tỉa hoa như video: bỏ thông báo 'Đang tỉa hoa'; tỉa được thì hoa rơi ngay chỗ người tỉa rồi tự bay vào người (hiệu ứng nhặt đồ + 'Bạn nhận được ...' trên đầu), kéo hiện dưới chân ~1,8 giây.
- Tỉa hoa dùng đúng hiệu ứng của v10 (effect 241: mây hoa hồng + kéo rồi hiện bó hoa trên người, giống video), nhân vật nói 'Bạn nhận được ...'; bỏ cách cho hoa rơi rồi tự nhặt.
- Thêm dự phòng 188 file hiệu ứng / aura có trong v10 mà mình thiếu (effect 29, 89, 143-149, 190, 387-392, 647, 1003-1026, aura_95; không ghi đè file sẵn có). Tỉa hoa đặt hiệu ứng 241 lệch ngẫu nhiên tới 50px như v10. v10 không có hiệu ứng tỉa hụt.
- Tỉa hoa: câu nhận hoa chỉ còn 'Bạn nhận được Đóa hoa hồng / Bó hoa hồng' (bỏ số lượng).
- Tỉa hụt cũng hiện hiệu ứng tỉa hoa 241 nhưng không ra hoa.
- Hoa hồng 20/11: mỗi cây chỉ tỉa 1 lần (trúng hay hụt); hiệu ứng 241 hiện ngay trên cây; tỉa xong cây biến mất và mọc lại ngẫu nhiên ở map thường khác (lúc bật sự kiện 5 cây cũng mọc ngẫu nhiên, không cố định ở làng).
- Lệnh chat admin: 'hoa hong' xem chỗ các cây hoa hồng 20/11, 'den hoa' / 'den hoa <số>' dịch chuyển tới cây.
- Tỉa hoa theo video quay màn hình: tỉa xong cây biến mất ngay; hiệu ứng 241 gắn trên người tỉa, đi theo người ~3,5 giây (trúng hay hụt), nhân vật nói 'Bạn nhận được ...'.
- Tỉa hoa đúng video (2 đoạn cuối): bấm Đồng ý là hiệu ứng 241 chạy ngay trên cây hoa suốt 3 giây chờ (phát lại mỗi giây), xong cây biến mất và nhân vật nói 'Bạn nhận được ...' (hụt thì không có hoa).
- Hiệu ứng tỉa hoa 241 vẽ ở lớp trước (đè lên cây hoa / nhân vật), trước bị che sau cây.
- Cửa hàng sự kiện (Chi Chi / Quy Lão) như video: bấm mua hiện ô 'Bạn muốn mua bao nhiêu [tên] ?' (gợi ý tối đa có thể mua), mua đủ số lượng 1 lần, nhân vật nói 'Bạn đã mua thành công N <tên>'.
- Cửa hàng sự kiện: chỉ món gộp được (is_up_to_up) mới hỏi số lượng; món không gộp (cải trang, đeo lưng, pet...) bấm mua là mua 1 cái như cũ.
- Dữ liệu GitHub: thêm 'Quên mật khẩu' (Termux menu G mục 5, Windows quen_mat_khau_github.bat): xem mật khẩu đang lưu trên máy, hoặc đặt mật khẩu mới rồi mã hoá lại database máy này + đẩy đè lên GitHub (đẩy lỗi thì giữ mật khẩu cũ).
- Shop Santa (Cửa hàng): món gộp được cũng hỏi 'Bạn muốn mua bao nhiêu [tên] ?' (gợi ý tối đa), mua n cái 1 lần, nhân vật nói 'Bạn đã mua thành công n <tên>'; món không gộp / đặc biệt (gói 10, tự luyện tập, gia hạn mầm, đổi đệ tử) mua như cũ.
- Shop Santa: món có hạn / thời gian (dòng 1 hoặc 93, vd. Phiếu sao vàng may mắn) không gộp được nên không hỏi số lượng, mua 1 cái như cũ.
- Ôsin (Sa mạc hoang vu) làm phép x2 hút năng lượng tà ác như ảnh: 5 ngọc 10 phút / 28 ngọc 60 phút / 250 ngọc 530 phút, cộng dồn tối đa 530 phút.
- Cập nhật repo không tải file .md và file Termux: .gitattributes export-ignore (Download ZIP / git archive bỏ *.md, nro_termux.sh, run_termux.sh, termux_install.sh, nro-ui.sh); VPS Windows chạy cap_nhat.bat (git sparse-checkout bỏ các file đó rồi git pull, không đụng Config.properties).
- Hủy bỏ vật phẩm như ảnh: ô 'Bạn có chắc muốn hủy bỏ (mất luôn) <tên> ?' gõ OK hoặc 1 để xác nhận. Rương phụ (Thượng Đế): rương trống không hiện nút, bỏ nút 'Xóa hết trong rương'; xóa 1 món hỏi 'Bạn có chắc muốn xóa (mất luôn) vật phẩm <tên> ?' với Đồng ý / Xóa không cần hỏi lại / Xóa đồ có hsd dưới 7 ngày / dưới 15 ngày / Từ chối.
- Rương phụ bấm vào không mở: ô trống / dòng chỉ số lỗi trong rương làm hỏng gói tin. Dọn ô trống trước khi mở, bỏ dòng chỉ số lỗi; tên tab 'N Vật phẩm' như ảnh.
- Rương phụ vẫn không mở (client 2.4.x): dòng số lượng (option 31) ghi thẳng 3 byte trong khi client đọc 6 byte -> lệch gói. Ghi qua writeItemOption như mọi dòng chỉ số.
- Thượng Đế: nút vòng quay đổi tên thành 'Vòng quay Vàng' và 'Vòng quay May mắn'.
- Tặng hoa Whis (20/11): 1 bông x2 TNSM sư phụ + đệ tử 30 phút, 10 bông 60 phút, cộng dồn tối đa 530 phút; thông báo 'Bạn nhận được x2 tiềm năng và sức mạnh cho sư phụ và đệ tử trong vòng N phút [Tối đa 530 phút].'; 10 bông thêm 1 quà: vàng 5-20tr / 5-20 ngọc / ngọc rồng 1-3 sao / CT Videl, Gohan học đường HSD 7-15 ngày 15% vĩnh viễn (migration whis_hoa10_box).
- Quà tặng 10 bông Whis thêm lại CT đệ tử Mão / Dần / Tí (15 ngày), Bó Hoa Vàng (7-15 ngày), Đá bảo vệ 1-3 (migration whis_hoa10_box2). Đồng hồ x2 TNSM tặng hoa dùng icon Bùa Trí Tuệ (1403) như ảnh.
- Bó hoa hồng (1388) bị coi là hộp quà (bảng item_box_reward cũ có box_id 1388) nên dùng là mở ra quà. Xoá quà của 1388 / 1395 / 1530 mỗi lần khởi động và trong sql/team2026.sql: hoa chỉ để tặng Whis, không mở được.
- Quà tặng 10 bông Whis: mọi món có hạn (CT Videl / Gohan học đường, CT đệ tử Mão / Dần / Tí, Bó Hoa Vàng) HSD 7-15 ngày, 15% ra vĩnh viễn (migration whis_hoa10_vv).
- Quà tặng 10 bông Whis: CT đệ tử Mão / Dần / Tí, Bó Hoa Vàng 7% vĩnh viễn (CT Videl / Gohan học đường giữ 15%) (migration whis_hoa10_vv7).
- Ô 'Gõ OK hoặc 1 để hủy bỏ' chỉ cho cải trang, đeo lưng, ván bay / thú cưỡi, pet; vật phẩm khác hỏi 'Bạn chắc chắn muốn vứt ...?' như cũ.
- Vòng quay May mắn (Thượng Đế): 7 viên hiện đủ ngọc rồng 1-7 sao (trước gửi toàn icon 1 sao).
- cap_nhat.bat: tải thẳng ZIP từ GitHub (Eng77-gif/Nro_Project nhánh main) bằng PowerShell, không cần cài git; chép đè lên thư mục, bỏ qua .md, file Termux, Config.properties, backup.key.
- Ô gõ OK / 1 khi hủy bỏ chỉ cho CT, đeo lưng, ván bay, pet vĩnh viễn (không có dòng hạn sử dụng); đồ có hạn hỏi như cũ.
- cap_nhat.bat không hiện link GitHub nữa: hiện mã commit (bản đang dùng / bản mới nhất, vd 8f91c04cd), đã mới nhất thì không tải; tải đúng commit đó, ghi VERSION. Repo tải ZIP có file VERSION tự điền mã commit (export-subst).
- cap_nhat.bat có thanh tiến trình 0-100% (ASCII [####----] + %, 1 dòng, hiện tốt trên cmd VPS): 0-70% tải (MB), 70-80% giải nén, 80-100% chép file; phần PowerShell tách ra cap_nhat.ps1.
- cap_nhat.bat không tải cả repo ~1 GB nữa (bản cũ Invoke-WebRequest đếm từng byte rất chậm): GitHub Actions (update-manifest.yml) ghi danh sách file vào nhánh update-manifest; cap_nhat.ps1 so mã file trên máy (lưu .capnhat_cache) và chỉ tải file đã đổi, thanh tiến trình 0-100% cho bước kiểm tra và bước tải.
- cap_nhat.ps1: tự thử lại tối đa 5 lần khi mạng VPS ngắt giữa chừng (connection forcibly closed).
- cap_nhat.ps1: bỏ qua thư mục client/ (bản PC, server không cần), giải mã danh sách file UTF-8 rõ ràng (đường dẫn có dấu), file tải lỗi (vd 404) không làm dừng cả lần cập nhật mà ghi lại cuối, chưa ghi VERSION để lần sau tải lại.
- Xoá thư mục client/ (bản game PC LÂU CỒ MOD ~235 MB) khỏi repo theo yêu cầu.
- cap_nhat.ps1: tải file bằng DownloadData rồi ghi (cách đã chạy được khi tải danh sách), in lý do lỗi từng file.
- cap_nhat.ps1 lỗi 404 mọi file: biến tên repo $R trùng biến vòng lặp $r (PowerShell không phân biệt hoa thường) nên URL sai. Đổi tên $Repo; tải file bằng DownloadFile, danh sách bằng byte + UTF-8 (không để PowerShell tách mảng byte). Đã đối chiếu mã blob tính theo cách của script với danh sách trên GitHub: khớp.
- Gộp cap_nhat.ps1 vào cap_nhat.bat (1 file): phần PowerShell nằm sau dòng #PSSTART, bat tự đọc và chạy; lần chạy đầu tự xoá cap_nhat.ps1 cũ trên VPS.
- Vòng quay Thượng Đế: quay ra cải trang / đeo lưng / ván bay / pet thì báo toàn server 'Chúc mừng <tên> đã may mắn quay Vòng quay <Vàng / May mắn> nhận được <món> hạn dùng <N ngày / vĩnh viễn>'.
- Nâng cấp đồ (Bà Hạt Mít) thành công +6 đến +9: kênh thế giới hiện 'tên: Vừa nâng cấp thành công <món> lên +N'.
- Thông báo nâng cấp +6 đến +9 chuyển sang báo server (dòng chữ chạy), cả bot cũng báo.
- Pha lê hóa thành công từ +5 ô trở lên: báo server 'Chúc mừng <tên> đã pha lê hóa thành công <món> +N ô Sao Pha Lê' (cả bot).
- Thông báo vòng quay may mắn chỉ báo đồ hạn dùng vĩnh viễn (đồ có hạn không báo).
- Vòng quay Thượng Đế mùa 20/11: chỉ ra quà chủ đề 20/11 (CT thầy giáo, đệ tử Tí/Sửu/Dần, Gohan/Videl học đường, Bunma Ả Rập, Avatar Cử nhân, Bút chì hồng, Bó Hoa Vàng), bỏ Bó hoa hồng/Hematite và pool đặc biệt thường; sửa mô tả rương '|2||7| LUCKY REWARD' thành 'Vòng quay Thượng Đế'.
- Vòng quay Thượng Đế 20/11 không trùng hộp quà: chỉ còn CT thầy giáo Quy Lão/Ca Lích/Cađíc/Pô cô lô, Bunma Ả Rập Xê út, ván bay Bảng đen (đồ không có trong hộp quà/shop nào).
- Giải Siêu hạng theo bài diễn đàn: thưởng ngày TOP1 200 hồng ngọc + 10 Rương Siêu Hạng + danh hiệu Cao thủ siêu hạng 3 ngày, TOP2 100+5, TOP3 50+2, TOP4-10 20+1, TOP11-20 10, TOP21-100 5, TOP101-1000 2 hồng ngọc; Rương Siêu Hạng mở ra 50k-200k vàng, Rương SPL VIP, NR 1 sao, CT Black Fide (7-15 ngày / 5% vĩnh viễn); hành trang đầy thì vào rương đồ.
- Vòng quay Thượng Đế 20/11 đổi theo anh: Bó hoa hồng, Bó Hoa Vàng, CT Bulma Ả Rập, Bút chì hồng, Hematite (khóa).
- Chỉ số theo ảnh 24/11: Xe heo tuần lộc, Pet Mèo Phù Thủy, Quạt ba tiêu, CT Thầy giáo Quy Lão/Cađíc, CT Gohan áo xanh/Búp bê Arale/Póc áo đỏ (dòng Giáp #% mới 276, +2% SĐ tối đa 10% khi gần nhau), Pet Rồng Xanh/Rồng xương, Cat hường, Quả bóng siêu việt, Bồ cào 9 răng, Cải trang Gohan; thêm tác dụng KI+#%/10s (178) và 120 giây kích hồi #% HP trong 30 giây (223).
- CT Thiên sư phụ theo ảnh: phân thân gây mù đối phương CD 300 giây (option 277: khi ra đòn hiện phân thân cạnh mục tiêu 5 giây, làm mù 3 giây người chơi đánh được và quái quanh đó), SĐ+22%, HP+28%, KI+49%, giảm 10% sát thương, né đòn +15% (option 278).
- Phân thân CT Thiên sư phụ: bỏ câu chat "Mù mắt rồi", Kháng TDHS không chặn được mù của phân thân.
- Phân thân CT Thiên sư phụ: người có Kháng TDHS không bị mù (trả lại).
- Thiệp chúc thầy cô 20/11 theo bài: Mảnh giấy, Keo dán, Thiệp chúc thường có dòng Ký gửi vàng, Thiệp chúc đặc biệt Ký gửi ngọc, đem bán được ở chợ đồ sự kiện (King Furry) đúng loại tiền; quà trong thiệp có 5% vĩnh viễn, Pet Capybara hồng luôn vĩnh viễn.
- Quà Thiệp chúc thường / đặc biệt 20/11 theo danh sách: CT thầy giáo theo hành tinh (Ca Lích / Cađíc / Pô cô lô), CT đệ tử Tí / Sửu / Dần, bùa 1h / 8h ngẫu nhiên, đá nâng cấp và đá may mắn cấp 1-3, Drabura Frost, thẻ sưu tầm thường, mảnh thẻ VIP, item hỗ trợ cấp 1 / cấp 2, Rương mảnh thiên sứ x10 / x20, Gậy như ý, Đá bảo vệ khóa (thiệp đặc biệt), Pet Capybara hồng vĩnh viễn.
- Thiệp chúc 20/11: Mảnh sưu tầm thường / VIP là mảnh thẻ rađa ngẫu nhiên (thường: Khủng long ... Quỷ bay; VIP: Lính độc nhãn ... Đội trưởng Vàng), thay Thẻ sưu tầm thường / Mảnh thẻ VIP.
- Tặng Quy Lão 20/11: Hộp trà / Hộp trà hoa cúc nhận quà theo danh sách (bùa 1h/8h, Hào quang rực rỡ, Drabura Frost, mảnh sưu tầm thường/VIP, item hỗ trợ cấp 1/2, Rương mảnh thiên sứ x3/x10, Gậy như ý; hoa cúc thêm CT đệ tử Tí, Bút chì hồng, Avatar Cử nhân), hoa cúc mở quà ngay thay cho Sách giáo khoa; Tặng 10 Hộp trà hoa cúc nhận đủ 10 phần quà.
- Tặng Hộp trà hoa cúc 20/11: vẫn nhận Sách giáo khoa (mỗi hộp 1 quyển) kèm 1 phần quà theo danh sách.
- Tặng 10 hoa cho Whis: thêm bùa 1h/8h, đá nâng cấp / đá may mắn cấp 1-3, mảnh sưu tầm thường / VIP, item hỗ trợ cấp 2, Rương mảnh thiên sứ x10, Búa hắc hường (Blackpink) và Cờ Con Cat hường có hạn, Đá bảo vệ khóa.
- Nguyên liệu 20/11 theo bài: Nia tre rơi thêm khi hạ siêu quái (chung giới hạn 999/ngày), Nia tre ký gửi vàng, Que tre ký gửi ngọc (dòng Ký gửi vàng/ngọc, bán ở chợ đồ sự kiện).
- Hộp trà / Hộp trà hoa cúc 20/11: ký gửi vàng, giao dịch được (làm ra không còn dòng Không thể giao dịch).
- Sách giáo khoa chỉ ra CT đệ tử Tí / Sửu / Dần, CT Thầy giáo Quy Lão, Cải trang Pan VIP, Bó Hoa Hồng (954), Bó Hoa Hồng 2 Mới (1925); hạn 7-15 ngày, 5% vĩnh viễn.
- Rađa dò Ngọc Rồng VIP: bỏ Super 2 / 3 / 4 sao (2107 - 2109), chỉ còn Cờ ngọc rồng Super và 1998 / 1930 / 1927.
- Gỡ hẳn Super 2 / 3 / 4 sao (2107 - 2109): thành ô Vật phẩm đã gỡ, ẩn khỏi panel, game coi như không có.
- Gỡ 11 cải trang không có hình trong data (không đầu / thân / chân): Black goku ssj 3 White, Dr Myuu, CT Sư, Android 21 Tiến Sĩ, Lý Tiểu Nương Rực Rỡ, Karin Kid Lân 2025, Chan Xư S+, Bill, Champa, Thủy Thủ Mặt Trăng, Goku giỗ tổ; bỏ khỏi hộp quà và shop Chi Chi.
- Khôi phục 3 CT có part: Android 21 Tiến Sĩ (part v10 thành 2410 - 2412, ảnh có sẵn trong data), Karin Kid Lân 2025 (part Karin Kid Lân), Chan Xư S+ (part Chan Xư); trả lại hộp quà / shop Chi Chi; vsData 50.
- Khôi phục CT Lý Tiểu Nương Rực Rỡ và Cải trang Goku giỗ tổ bằng ảnh trong bộ icon x4 gốc (part 2413 - 2418, toạ độ theo Lý Tiểu Nương hầu gái / Chi Chi giỗ tổ); Goku giỗ tổ trở lại Hộp hào khí; vsData 51.
- Part gốc từ Nr_Part.sql (bộ x4): LTN Rực Rỡ và Goku giỗ tổ dùng toạ độ gốc; khôi phục Cải trang Bill (part 508 - 510) và Cải trang Champa (511 - 513, avatar 5068), Bill trở lại Túi mù Halloween; vsData 52. Black Goku SSJ3 White / Thủy Thủ Mặt Trăng / Dr Myuu / CT Sư không có part trong file.
- Khôi phục Thủy Thủ Mặt Trăng (1991): dùng bộ part gốc 772 - 774 của Cải trang Thủy Thủ Mặt Trăng cũ (đầu giống icon 16761).
- CT Sư (1604): khôi phục, dùng part CT Mabư nhí 1482 - 1484 (cùng icon 13303).
- Gộp Cápsule Vỡ 2111 (trùng) về mã gốc 1634 (món có tác dụng): quà top sự kiện / hộp KOL đổi sang 1634, đồ người chơi đang giữ tự đổi khi đăng nhập, 2111 thành ô Vật phẩm đã gỡ.
- Bỏ vật phẩm tự thêm: Mảnh khỉ Oozaru 1/2 (đồ đang giữ đổi thành Mảnh Khỉ Oozaru), Phiếu thức ăn (thức ăn đổi ở Whis ra điểm sự kiện, quà Whis đổi bằng điểm; bỏ nút đổi phiếu ở Bill và đổi khi dùng thức ăn), Hào quang chân SPL10 (mốc 7 món chỉ còn Capsule kích hoạt; hào quang chỉ có khi mặc đồ đập lên 10 sao trong thời gian sự kiện).
- Bỏ Vé KOL VIP (mở KOL VIP chỉ bằng 450 ngọc) và Thú cưỡi Kỳ Lân (Nguyệt Thần không rơi nữa). Hào quang Sao Pha Lê 10 gắn vĩnh viễn trên đồ đập lên 10 sao trong sự kiện (chỉ mất khi gỡ sao).
- Bỏ Hộp thần linh (2103, tự thêm), thay bằng Hộp trang bị Thần (1863, data gốc, mở ra 1 món đồ Thần Linh đúng hành tinh): quà Whis 9999 điểm, đồ người chơi đang giữ tự đổi khi đăng nhập.
- CT đệ tử Dần theo ảnh: SĐ+24%, HP/KI+25%, Chống lạnh (option 279 mới, tác dụng như không bị lạnh), Biến 30% tấn công quái thành HP; mô tả 'Vật phẩm sự kiện (chỉ dành cho đệ tử)'.
- Mô tả CT đệ tử Sửu: 'Vật phẩm sự kiện (chỉ dành cho đệ tử)' giống Tí / Dần.
- Đua top 20/11 bị chốt sớm (trước 22/11 lịch 20/11 còn ngắn, sự kiện tự tắt và chốt top): mở lại toàn bộ top 20/11, trả điểm từ quà chờ nhận, bỏ quà top chưa nhận; top tính đến 2/12, sự kiện chạy đến 17/12.
- Bot ưu tiên mặc đủ bộ 1 set kích hoạt (set có nhiều món nhất; bằng nhau thì Cađíc > Kakarot > Nappa > Cađíc M), không mặc lẫn set; ô thiếu mới mặc món hạng cao nhất.
- Chi Chi Xem điểm: hiện dạng 'Top 1 Hộp quà 20-11 với 1000 điểm' (cả top đang chạy lẫn top đã chốt).
- CT Gohan SSJ: icon đổi sang ảnh đầu nhỏ 17807 (trước dùng ảnh avatar to 17838). Mua ở cửa hàng sự kiện (Chi Chi) không còn báo 'Bạn nhận được x50 ..., 50 điểm top'.
- Đeo lưng hiệu ứng (mã 201 - 254: Bút chì hồng, Con Cat hường, Cờ hồn Mabư...) trên APK làm mất nhân vật: không gửi ảnh tĩnh -1 cho client APK nữa (J2ME giữ như cũ).
- Cửa hàng sự kiện (Chi Chi...) và shop Santa: bấm mua bị 'Xin chờ' vài giây mới hiện ô nhập số lượng -> tắt hộp chờ của client ngay khi xử lý.
- Xem Top 100 sự kiện bị delay: người chơi offline không còn tải đầy đủ từng tài khoản, thay bằng 1 truy vấn gộp lấy tên / đầu / áo / quần / cải trang (SeasonEventService.showTop100).
- Top 100 sự kiện: người offline hiện đúng hình lúc lưu cuối, có cả hợp thể / biến hình (bảng player_look, ghi mỗi lần lưu người chơi).
- Bổ sung Hộp bút bay (mã 2109) theo data gốc: phương tiện bay, icon 16329, hình cưỡi part 66 (thêm khung mount_66_0 rỗng để server nhận).
- Mua ở shop (Chi Chi / Santa): hộp 'Xin chờ' giữa màn hình chỉ tắt khi client nhận tin tiền (msg 6), -99 không tắt được -> gửi tin tiền ngay khi bấm mua.
- Bot đứng top 1 - 10 đua top sự kiện / Hộp đen bí ẩn: khi bot vào game cũng báo chat thế giới 'TOP N ... vừa đăng nhập' như người chơi (xếp hàng 1 luồng).
- Mọi bảng xếp hạng (Top Whis, Bà Hạt Mít, máy đấm Trái Đất / Namếc / Xayda, Top 100 sự kiện) không còn tải đầy đủ từng người: dùng chung TopLook (1 truy vấn gộp + hình lúc lưu cuối). Top bang hội / Siêu hạng vốn đã đọc nhẹ.
- Trọng tài Siêu hạng: thêm lại nút 'Top 100 Cao Thủ' (đầu menu, như ảnh bản chính thức).
- Bảng Siêu hạng (Top 100 Cao Thủ / Giải siêu hạng): bỏ dòng thưởng '+200 hồng ngọc...' đè lên chữ Hạng; như bản chính thức hiện '...' hoặc 'Đang chờ để thi đấu' khi đang chờ / đang đấu.
- Top 100 sự kiện (Chi Chi) như bản chính thức: bên phải dòng hiện 'X giờ trước' (lần cuối được cộng điểm, cột updated_at mới), bỏ chữ 'Hạng: N' đè lên chữ của client; popup hiện Top N / thời gian / '...'.
- Chi Chi: lời chào chỉ còn 'Bạn muốn hỏi chi ?' (bỏ dòng 'Sự kiện ...').
- Hào quang theo sức mạnh: dưới 80 tỷ để client tự vẽ hào quang cấp (60 - 80 tỷ sét xanh); từ 80 tỷ server gửi theo bảng v10: 80 tỷ xanh dương (6), 110 tỷ xanh lá (82), 120 tỷ hồng (83), 180 tỷ đỏ (84). Thẻ rada / thưởng Quy Lão vẫn ưu tiên.
- Hào quang sức mạnh theo bộ hình hào quang cấp của client: dưới 90 tỷ client tự vẽ; 90 tỷ khói trắng (aura 5 = icon 7676, như ảnh bản chính thức), 120 tỷ trắng viền hồng (14 = 7677), 180 tỷ xanh nhạt (15 = 7678).
- Hào quang sức mạnh: bỏ mốc 120 / 180 tỷ (sức mạnh tối đa 90 tỷ); chỉ còn 90 tỷ khói trắng, dưới 90 tỷ client tự vẽ.
- Gỡ ảnh aura ghép (thẻ Rada + hào quang sức mạnh): client tự vẽ hào quang cấp chồng lên aura thẻ nên không cần ghép.
- Hào quang 90 tỷ: thêm mốc 90,01 tỷ vào bảng cấp gửi client (như bản chính thức 'KaioShin cấp 2+0.0%') nên client tự vẽ khói trắng (icon 7676) cho cả người chơi lẫn đệ tử, chồng được với aura thẻ; bỏ aura server gửi theo sức mạnh. Danh xưng ở 90,01 tỷ lên 1 cấp.
- Chỉ số theo ảnh bản chính thức: Cờ ngọc rồng 1 - 7 sao / Super, Bunma tóc xanh neon, Bó Hoa Vàng; Goku giỗ tổ KI +10k - 35k, Goku GT Kid HP +10k - 35k (HP 35%, né chí mạng 22%), Cánh hào khí KI +20k - 40k ngẫu nhiên khi nhận (đồ cũ giữ nguyên, không tung lại mỗi lần đăng nhập).
- Cánh hào khí: KI +5.000 - 40.000 ngẫu nhiên (trước 20k - 40k).
- Chỉ số theo ảnh: Pet Rabbit / Secret / Panda / Dino (Baby), Ván bay Rồng Thiêng VIP, Pet Capybara hồng, Pet Shimo, Goku bay; đồ cũ nhận chỉ số mới khi đăng nhập.
- Pháo hoa NRO (cờ): bỏ chí mạng / SĐ chí mạng (Dot92 không tự thêm lại mỗi lần khởi động), thay bằng Không giao dịch; món cũ (hành trang, rương, đang mặc) cũng bỏ 2 dòng đó khi đăng nhập.
- Cờ bông tuyết: cố định giảm 11% sát thương, 21% né đòn (trước ngẫu nhiên 10 - 15% / 20 - 25%); món cũ cũng đổi khi đăng nhập.
- Hợp thể đặc biệt Gogeta SSJ Blue: sư phụ và đệ tử đều mặc CT Goku SSJ Blue (1590) hoặc CT Cađíc SSJ Blue (1746) thì khi hợp thể hiện hình Cải trang Gogeta SSJ Blue (1865).
- Hợp thể Gogeta SSJ Blue: sư phụ và đệ tử phải mặc khác nhau (1 Goku SSJ Blue + 1 Cađíc SSJ Blue), cùng loại thì hợp thể thường.
- Hợp thể đặc biệt Gogeta SSJ4 (CT Goku SSJ4 + CT Cađíc SSJ4) và Gogeta SSJ Blue (CT Goku SSJ Blue + CT Cađíc SSJ Blue, sư phụ / đệ tử mặc khác nhau): +5% HP, +5% sức đánh.
- Client Unity DPNRO (báo phiên bản 2.3.7, đã đổi IP): đọc HP / KI / SĐ bằng long -> server bật giao thức số lớn cho client không phải J2ME báo 2.3.7.
- 271 cải trang / pet / ván bay đang dùng chung chỉ số tạm (CT 15/15/15, CT 12-18 + chí mạng, pet 10/10/10, ván 5/5/5): mỗi món một bộ chỉ số riêng không trùng (SĐ/HP/KI theo loại + 1 - 2 dòng phụ, cố định theo mã món); đồ cũ lấy chỉ số mới khi đăng nhập (bảng item_stat_varied).
- 271 cải trang / pet / ván bay chỉ số riêng: thêm dòng phụ đủ loại (chí mạng, SĐ chí mạng, né đòn, né chí mạng, giảm / phản sát thương, giáp, tấn công / HP / KI cộng thẳng, hồi HP / KI mỗi 30s, hút HP, sát thương chuẩn, đánh boss, tốc độ chạy, TN SM, may mắn, vàng rơi); CT 2 - 3 dòng, pet / ván 1 - 2 dòng (mức 60% / 40%), không trùng nhau.
- 140 đeo lưng đang trùng chỉ số tạm (8/8/8, 6 - 9, 8 - 12): mỗi món chỉ số riêng (SĐ/HP/KI 8 - 18% + 1 - 2 dòng phụ đủ loại, mức 60%), không trùng; đồ cũ lấy chỉ số mới khi đăng nhập.
- Chỉ số riêng 411 cải trang / pet / ván bay / đeo lưng: bỏ dòng Tấn công+# / HP+# / KI+#, mỗi món 2 - 4 dòng phụ; đồ cũ bỏ các dòng cộng thẳng của bản trước khi đăng nhập.
- Vòng quay Thượng Đế: quay được vàng thì cộng thẳng vào hành trang và báo 'Bạn nhận được 100.000 vàng' (trước bỏ vào rương phụ).
- Client DPNRO 2.3.7: trả về giao thức int (đăng nhập bằng long bị kẹt Xin chờ); log 'Client kết nối: loại, chuỗi phiên bản, số long/int' mỗi lần client kết nối để dò client lạ.
- Đổi quà / cửa hàng sự kiện (Quy Lão, Chi Chi...) ra cải trang / pet / đeo lưng / thú cưỡi vĩnh viễn: thông báo server 'Chúc mừng X đã may mắn đổi được Y hạn dùng vĩnh viễn'.
- Thông báo đồ vĩnh viễn (đổi quà sự kiện / mở hộp quà) theo mẫu: 'Chúc mừng X đã may mắn nhận được Y hạn dùng vĩnh viễn khi mở Z'.
- Đổi quà sự kiện: chỉ thông báo server khi trúng tỉ lệ vĩnh viễn (món có hạn dùng / món luôn vĩnh viễn không báo).
- Đổi quà / cửa hàng sự kiện (Quy Lão, Chi Chi...): mọi cải trang / pet / ván bay / đeo lưng thêm dòng 'Hạn sử dụng hoặc vĩnh viễn' (30 ngày, 10% vĩnh viễn) thay cho luôn vĩnh viễn hoặc 30 ngày cố định; trúng vĩnh viễn thì thông báo server.
- Đổi điểm Quy Lão: cải trang / pet / ván bay / đeo lưng hạn 7 - 15 - 30 - 45 ngày, 2% vĩnh viễn (các cửa hàng khác giữ 30 ngày / 10%).
- Cửa hàng / đổi quà sự kiện: dòng 'Hạn sử dụng hoặc vĩnh viễn' / 'Hạn sử dụng # ngày' nằm dưới dòng 'Không thể giao dịch' (cả món trong cửa hàng lẫn món nhận được).
- Bot chọn cải trang / pet / ván bay / đeo lưng / cờ theo độ ngon thật (SĐ, chí mạng, giảm ST, sát thương chuẩn nặng hơn may mắn / vàng rơi), hợp đồ đang mặc (dòng 'Đi cùng X' khi bot / đệ mặc X, CT hợp thể Gogeta SSJ4 / SSJ Blue khi đệ mặc món còn lại), ưu tiên vĩnh viễn; mua ở cửa hàng chọn món ngon nhất trong tầm tiền thay vì món đắt nhất.
- Bot có lối chơi riêng (theo mã bot: sức đánh / trâu HP / cân bằng): lối sức đánh ưu tiên dòng SĐ, chí mạng, SĐ chí mạng, sát thương chuẩn, Tấn công+# (vd Pháo hoa NRO); lối trâu ưu tiên HP, giảm ST, né, phản, HP+# (vd Cờ bông tuyết).
- Đổi điểm Quy Lão 7 - 15 - 30 - 45 ngày / 2% vĩnh viễn: lọc nhóm 'Đổi điểm' trong Java sau khi chuẩn hoá chữ (SQL LIKE không khớp dữ liệu VPS nên VPS vẫn 30 ngày); log số món đã đổi khi khởi động.
- Mọi nơi hiện món (hành trang, trang bị, rương, cửa hàng, ký gửi, giao dịch): dòng chỉ số trước, 'Không thể giao dịch' sau, dòng hạn sử dụng dưới cùng (trước đây 'Không thể giao dịch' có món nằm trên đầu).
- Đổi quà / cửa hàng sự kiện ra cải trang có hạn (vd Cải trang Gohan Beast) bị mất dòng hạn sử dụng: InventoryService.stripCostumeHsd tự bỏ hạn của cải trang mới nhận -> món đổi có hạn được đánh dấu giữ hạn (đeo lưng / pet / ván không bị ảnh hưởng nên vẫn có hạn).
- Boss không rơi cải trang / pet / đeo lưng / thú cưỡi vĩnh viễn: đồ boss nhặt lên chưa có hạn thì hạn 7 - 15 - 30 ngày, giữ dòng hạn (không bị stripCostumeHsd bỏ).
- Panel Hộp quà: thêm ô "Tỉ lệ ra (%)" nhập từ 0,1% (chấp nhận dấu phẩy); server quy đổi sang tỉ trọng thang 100000 và co giãn các dòng còn lại giữ nguyên tỉ lệ giữa chúng; bảng hiện tỉ lệ tới 0,001%.
- Hộp quà: "% ra vĩnh viễn" nhận số lẻ (từ 0,1%) - cột item_box_reward.perm_rate đổi sang decimal, panel nhập bước 0,1. CT Nappa Aura (2075) ở các hộp có hạn (Hộp bánh Trung Thu VIP, Capsule CT HSD, Hộp quà 20-11 VIP): 0,1% ra vĩnh viễn.
- Tối ưu bot chọn map luyện tập: 24 lượt rút map trùng nhau được gộp trước khi kiểm (mỗi map chỉ kiểm canGo / strongEnough 1 lần thay vì tới 24 lần, mỗi lần chép + sắp xếp danh sách quái).
- Tải / cập nhật chỉ lấy file server cần chạy: NroRepoDownloader 1.3 (có bản Windows .exe và Linux amd64/arm64) tự nhận máy Windows hay Linux, bỏ src, tools, client, lib, nbproject, docs, preview, cloudflare, .github, build.xml, Dockerfile, *.md và file chạy của hệ máy khác (Windows bỏ .sh, Linux bỏ .bat/.exe); file repo thuộc nhóm này đã tải từ bản cũ thì tự xoá (chỉ xoá đúng file có trong repo, không đụng cấu hình / log / dữ liệu). cap_nhat.bat làm tương tự trên Windows; Termux dùng sparse-checkout cho git.
- Kiểm tra mã độc source share: không có backdoor / botnet / gửi dữ liệu ra ngoài. Xoá đoạn khoá IP của người bán cũ (TaskService.loadTask: máy khác IP 36.50.135.149 thì tắt server, đã bị vô hiệu sẵn) và FileRunner không dùng.
- Hộp quà: bấm Sử dụng khi có từ 2 hộp hiện menu Mở 1 hộp / Tự động mở (N hộp); tự động mở 0,5 giây 1 hộp (vẫn hiệu ứng + thông báo), dừng khi hết hộp, đầy hành trang, thoát game hoặc bấm lại Sử dụng > Dừng tự động mở; xong báo số hộp đã mở.
- cap_nhat.bat: bước dọn file/thư mục thừa gặp lỗi quyền truy cập (Access is denied) làm hỏng cả lần cập nhật -> nay bỏ qua lỗi, chỉ dọn được bao nhiêu thì dọn.
- Trứng ve sầu (2045) mở ra Pet Xên bọ hung con / hoàn thiện / MAX (tỉ lệ ngang nhau), chỉ số ngẫu nhiên theo ảnh (Xên con KI 18-25%, KI 15k-35k, vàng rơi 5-15%, may mắn 5-20%; hoàn thiện SĐ 17-23%, SĐ 10k-25k, chí mạng 5-10%, SĐ chí mạng 5-15%, sát thương chuẩn 1-3%; MAX HP 17-25%, HP 20k-150k, giảm ST 5-10%, né 10-20%, giáp 5k-35k), hạn 7/15/30 ngày, 1% vĩnh viễn. Bảo hiểm vĩnh viễn mới (cột perm_pity, chỉnh trên panel): ra 119 con có hạn cùng loại thì con thứ 120 vĩnh viễn.
- Tự động mở hộp quà: bỏ bước hỏi số lượng, chọn Tự động mở là mở hết như trước.
- Bảo trì xong (mã thoát 3) trước khi bật lại tự kiểm tra bản cập nhật trên GitHub, có thì cài rồi bật lại server: Windows gọi cap_nhat.bat auto (không chờ bấm phím) trong run.bat / run_vps_yeu.bat; Linux / Termux (run_vps_yeu.sh) git pull giữ nguyên Config.properties, hoặc chạy NroRepoDownloader-linux nếu có.
- Thông báo con báo tin (sendThongBao) đến dồn dập (đổi quà / mở hộp liên tục) bị chồng 2 bong bóng lên nhau: nay cách nhau tối thiểu 2,5 giây, đến sớm hơn thì chỉ hiện cái mới nhất.
- Trứng Xên Vàng (2084): bấm Sử dụng hiện menu chọn 1 trong 3 Pet Xên bọ hung (con / hoàn thiện / MAX) chỉ số tối đa, vĩnh viễn, thay vì ra ngẫu nhiên.
- Mùa VIP Tori Bot mới chỉ trong 25/11/2026 (00:00 - 23:59:59). VIP 4 theo ảnh: X3 kinh nghiệm toàn mùa, 1 đệ tử, 99 thỏi vàng, 1000 rương mảnh thiên sứ, 10 mảnh khỉ Oozaru, ngẫu nhiên đá may mắn / đá nâng cấp x15, 50 đá bảo vệ (khoá), 50 sách cũ, capsule 1 món kích hoạt, CT Cađíc SSJ Blue / Balo + Pet Capybara hồng vĩnh viễn, 20 rađa ngọc rồng VIP, CT Goku SSJ Blue, 250 phiếu đổi capsule. VIP 1 - 3 tự đặt trên panel nhưng không được hơn VIP 4 (panel chặn khi lưu). VIP giờ X3 kinh nghiệm tới hết mùa (thay +30 ngày); quà dạng ngẫu nhiên 1 trong nhiều món; CT / balo / pet không ghi chỉ số tự lấy chỉ số gốc.
- Hết mùa VIP (ngoài thời gian mùa trên panel) thì ẩn NPC Tori Bot khỏi map; mùa mở lại thì hiện lại.
- Console Windows gọn: bỏ mã màu ANSI (cmd hiện thô ←[0;32m), chcp 65001 trong run.bat / run_vps_yeu.bat để chữ tiếng Việt hiện đúng, các dòng 'Successfully loaded' gộp thành 1 dòng 'Đã nạp dữ liệu: N mục', ẩn dòng lưu nhân vật lặp và cảnh báo HikariCP; cảnh báo OptionIdMap gộp 1 dòng. Linux / Termux giữ nguyên (menu Termux đọc log).
- OptionIdMap (client PC/APK chỉ đọc id option 0 - 254): option 275 - 277 có ô riêng; 268 / 278 / 279 gửi bằng option trùng nghĩa có sẵn (100 vàng từ quái / 108 né đòn / 106 không ảnh hưởng lạnh); bỏ ô 205 (Zenitsu) và 178 (Cải trang Gohan) vì đang có item dùng (trước hiện sai tên dòng), thêm ô 46 / 182 / 185 / 187 / 230 / 249 (không item, shop, đồ người chơi, ký gửi, code nào dùng); còn dư 2 ô. Khởi động tự cảnh báo nếu item dùng trùng ô trống. vsItem 46 để client tải lại bảng option.
- Chặn đăng nhập client đọc số int (PC / APK gốc, J2ME dưới 2.4.0): báo 'Phiên bản game này không còn được hỗ trợ', console ghi 'Chặn đăng nhập client số int'. Chỉ còn client số lớn (J2ME 2.4.x, bản 249, client có |long) nhận đủ option >= 255 và chỉ số lớn.
- Console Windows chuyên nghiệp hơn: khung tiêu đề khi khởi động, mỗi dòng có giờ [hh:mm:ss], nhãn [LỖI] / [!] theo nội dung (không theo màu tuỳ hứng của code cũ), dòng stack trace thụt vào, gộp vị trí hoa hồng thành 1 dòng, ẩn dòng lưu nhân vật khi tắt, khung 'SERVER ĐÃ SẴN SÀNG' tóm tắt cổng game / panel / web / bản jar / thời gian khởi động; cửa sổ có tiêu đề. Linux / Termux giữ nguyên.
- Console Windows ra ký tự rác (font Raster không hiện UTF-8): in tiếng Việt không dấu, khung vẽ bằng + - | (chỉ ASCII, hiện đúng mọi máy Windows); bỏ chcp 65001 khỏi run.bat / run_vps_yeu.bat, tiêu đề cửa sổ không dấu.
- Console: dòng chữ ký rút gọn 'Chữ ký số hợp lệ'; bỏ dòng 'Đợt 89 ...' in ra mỗi lần khởi động.
- Web: đăng ký tài khoản game ngay trên web (khi chưa đặt web.register.url): bấm 'Đăng ký tài khoản mới' chuyển form sang đăng ký (thêm ô nhập lại mật khẩu), tạo tài khoản như trong game rồi đăng nhập luôn. Tài khoản 4 - 20 ký tự (chữ không dấu, số, _), mật khẩu 4 - 30 ký tự, tối đa 3 tài khoản / IP / giờ (gõ sai không tính), dùng Turnstile nếu đã cấu hình.
- Web đăng ký: chống bot tự động không cần cấu hình (trình duyệt tự giải bài toán proof-of-work ~1 giây, người chơi không phải nhập gì, gọi thẳng API không giải bị từ chối); Turnstile vẫn dùng nếu admin đã điền web.turnstile.*.
- Panel > Cấu hình có 2 ô web.turnstile.sitekey / web.turnstile.secret (tự thêm vào Config.properties khi khởi động, mã bí mật hiện ******), lưu xong web dùng Turnstile ngay không cần khởi động lại.
- Web: form đăng nhập / đăng ký kiểu bản chính thức: ô có biểu tượng + chữ gợi ý (không nhãn), nút con mắt hiện / ẩn mật khẩu, ô vũ trụ có biểu tượng khiên, nút đỏ lớn.
- Console: bỏ lỗi giả 'Web người chơi: Connection reset by peer' (người xem đóng tab giữa chừng); HikariCP kiểm tra kết nối nghỉ mỗi 30 giây (keepaliveTime) để đỡ gặp kết nối MySQL đã bị cắt, cảnh báo 'Failed to validate connection' (tự mở kết nối mới) không hiện trên console Windows.
- Web: ảnh tròn ở đầu trang Diễn đàn / Sự kiện khi đã đăng nhập hiện avatar thật của nhân vật (đầu / cải trang đang mặc, đang online thì lấy đầu lúc này) thay ảnh Mabư mặc định.
- Web: avatar nhân vật lấp đầy vòng tròn đầu trang (mặt to sát viền kem) như ảnh mẫu, thay vì hình nhỏ nằm giữa.
- Mua VIP ở Tori Bot dùng chung điểm sự kiện với cửa hàng đổi điểm Quy Lão (trước trừ 'điểm mùa' = số dư nạp account.vnd); menu hiện 'điểm sự kiện [n]', panel ghi 'Giá VIP (điểm sự kiện, chung điểm Quy Lão)'.
- Giá VIP Tori Bot theo điểm sự kiện: VIP 1 = 500, VIP 2 = 800, VIP 3 = 2000, VIP 4 = 8000 điểm (migration vip_gia_diem_su_kien, chỉnh lại được trên panel).
- Console khởi động thêm dòng 'Server đang chạy phiên bản: <mã commit>' dưới dòng build (đọc file VERSION do cap_nhat ghi, máy cập nhật bằng git thì đọc .git).
- Sửa lỗi NullPointerException 'timeXinbatoBuff ... this.nPoint is null' (Player.update từ boss Siêu hạng): boss rời map đã dispose nhưng luồng quản lý boss còn gọi update -> Player.update / SuperRank.update bỏ qua khi nPoint đã null.
- Nạp qua web: 1 ngọc nhận được = 1 điểm sự kiện (điểm Quy Lão, dùng đổi quà Quy Lão và mua VIP Tori Bot); cộng cùng lúc với ngọc (online cộng ngay, offline cộng khi đăng nhập), thông báo kèm số điểm.
- Nạp web: bỏ đoạn 'cộng X điểm sự kiện' trong thông báo (điểm vẫn cộng).
- Bù điểm sự kiện cho lần nạp web cũ (trước khi có 1 ngọc = 1 điểm): cột web_topup.ep_given, mỗi lệnh đã duyệt được bù đúng số ngọc đã nhận (đọc trong ghi chú, không có thì tính theo bảng gốc) cho nhân vật khi đăng nhập, 1 lần, không thông báo; lệnh duyệt từ 25/11/2026 11:50 đã cộng điểm lúc duyệt nên không bù lại.
- Console Windows: cảnh báo HikariCP 'Thread starvation or clock leap detected (delta=…)' đổi thành dòng dễ hiểu '[!] Máy chủ vừa bị đứng / nhảy giờ khoảng N giây (VPS thiếu CPU, bị treo tạm thời hoặc Windows chỉnh đồng hồ)'.
- CT Cađíc SSJ Blue (1746) chưa có chỉ số (ra chỉ số tạm SĐ/HP 30%): nay giống hệt CT Goku SSJ Blue (SĐ/HP/KI +27%, 4 dòng ẩn); đồ đang có trong hành trang tự làm mới chỉ số.
- CT Cađíc (1741-1746), Diều rồng băng, Ván bay Cây Thông, vài pet bị bật gộp nên nhận 2 cái thành 1 ô x2: tắt gộp mọi đồ mặc được; ô đã bị gộp trong hành trang tự tách ra ô trống khi đăng nhập. Bảng quà VIP Tori Bot ghép 2 món ngắn / dòng cho khỏi tràn khung.
- Tori Bot mua VIP khi đã có đệ tử: hỏi 'Bạn đang có đệ tử, bạn có muốn đổi lấy đệ tử mới (sơ sinh) theo tộc mình không?' với Đồng ý / Không nhận đệ tử mới / Từ chối; sửa bấm 'Đóng' ở bảng quà VIP cũng mua luôn.
- Console: bỏ dòng [LOI] 'sendResponseHeaders: being invoked with a content length for a HEAD request' (Cloudflare / bot kiểm tra web gửi HEAD): web / panel trả HEAD không kèm thân.
- CT Goku SSJ Blue / SSJ God, CT Cađíc SSJ Blue / SSJ4: dòng 'Không ảnh hưởng bởi cái lạnh' chỉ 20% (trước 100%), cả quà VIP lẫn mua shop; món đang có giữ nguyên, không tung lại khi đăng nhập. Sửa CT Cađíc SSJ Blue đã mở dòng ẩn bị quay lại chỉ số mỗi lần đăng nhập (chỉ đổi món còn chỉ số tạm 30%).
- Shop: CT Goku / Cađíc SSJ Blue / God / SSJ4 không hiện dòng chống lạnh ở xem trước (hiện là chắc chắn ra); mua xong mới tung 20%.
- Theo ảnh: CT Cađíc SSJ4 luôn có Chống lạnh (bỏ khỏi nhóm 20%, shop hiện lại dòng); CT Goku SSJ4 có chỉ số mặc định SĐ 20%, HP 17%, KI 17%, +10% SĐ chí mạng, Chống lạnh (trước nhận từ quà / hộp ra trống).
- Chống lạnh 20% chỉ còn CT Goku SSJ Blue và CT Cađíc SSJ Blue; CT Goku SSJ God, CT Goku SSJ4, CT Cađíc SSJ4 luôn có (100%).
- Phiếu đổi Cápsule: 99 phiếu đổi Capsule 1 món kích hoạt (trước đổi nhầm Cápsule kích hoạt 1 món tự chọn).
- Capsule 1 món kích hoạt: ra ngẫu nhiên áo / quần / găng / giày / rada cấp 1-8 (Áo vải 3 lỗ ... Áo võ Goku, cấp càng cao càng hiếm: 25/20/16/13/10/8/5/3%) thay vì chỉ 2 món thấp nhất. Cápsule kích hoạt 1 món tự chọn: chọn loại, ra cấp 9-12 (Áo bạc Goku trở lên); sửa bảng đồ thiếu Găng vàng Goku, Áo sắt Tron, Quần da Xayda.
- Capsule 1 món kích hoạt: 8 cấp chia đều (mỗi cấp 12,5%).
- Console: bỏ [LOI] 'Lỗi tại player: null ... this.nPoint is null' khi boss Siêu hạng bị dispose (rời map) đúng lúc đang update ở luồng khác.
- CT Goku / Cađíc SSJ (mọi bản có dòng ẩn): dòng ẩn khi mặc chỉ ra trong option 5, 14, 80, 81, 94, 95, 96, 101, 104, 108, 199, 200, 201 (không trùng nhau); 5/80/81/101/104: 10-25%, còn lại 3-5%.
- CT Goku / Cađíc SSJ: mọi dòng ẩn 10-20%.
- Mọi món có dòng ẩn (CT Goku / Cađíc, Thùng rác, CT Fide nhí, Goku cận vô cực, đồ từ hộp có dòng ẩn...): dòng ẩn lấy trong option 5, 14, 80, 81, 94, 95, 96, 101, 104, 108, 199, 200, 201, 10-20%; Lồng đèn Hốc trưởng giữ nguyên.
- Lồng đèn Hốc trưởng: SĐ / HP / KI 11-20% hiện sẵn, thêm 1 dòng ẩn (mở khi đeo) 1 trong: Tấn công 3.000-15.000, HP 5.000-20.000, KI 5.000-20.000, Giáp 5.000-30.000, Chí mạng 3-10% (trước dòng này ra lộ ngay khi nhận).
- Thùng rác: dòng ẩn riêng (không trùng): Chí mạng 5-10%, SĐ chí mạng 10-20%, HP / KI / SĐ 10-20%, Né đòn 5-10%, Giảm sát thương 5-10%.
- Theo ảnh: Cờ Quả Cầu Pokemon (SĐ/HP/KI 17%, chí mạng 10%, giảm 8% ST, +100% tốc độ chạy), Pet Pikachu (SĐ/HP/KI 13%, tấn công +13% lên boss, HP+13%/30s), Pet Meowth (SĐ/HP 17%, KI 37%, +100% TN SM, +100% TN SM đệ tử), Mặt trời tí hon (SĐ 15%, HP/KI 13%, +10% TN SM), Búa Mjolnir (SĐ 11%, HP/KI 10%, chí mạng 10%); boss Meowth / Musashi / Kochiro / Mặt trời rơi đúng chỉ số; đồ cũ tự đổi.
- Nhiệm vụ 1-3 ghi thưởng sai (200tr/300tr/400tr vàng, SM/TN thiếu): ghi đúng số thật phát (NV1 2000 SM/TN + 200.000 vàng, NV2 2700 + 300.000, NV3 5000 + 400.000).
- Sự kiện 20/11: mục làm Túi trà khô / Hộp trà / Thiệp chúc chỉ còn ở Bà Hạt Mít Đảo Kamê (bỏ ở vách núi, Siêu thị, Võ đài Hạt Mít); bảng công thức có màu như ảnh (thiếu đỏ, đủ xanh), thiếu nguyên liệu / vàng / ngọc chỉ hiện nút Từ chối.
- Theo video bản chính thức: Lý Tiểu Nương Đảo Kamê menu Kéo Búa Bao / Chọn ai đây / Đóng; Kéo Búa Bao cược 1 / 5 / 10 Tr vàng, mỗi ván đếm 15 giây (Kéo / Búa / Bao / Đổi mức cược / Nghỉ chơi), hết giờ Lý Tiểu Nương ra tay, tự sang ván mới. Quy Lão: gộp Nhận quà KOL / KOL VIP vào nút Nhiệm vụ KOL; mùa 20/11 Quy Lão Đảo Kamê đọc thơ tặng thầy cô.
- Đảo Kamê: đặt NPC Lý Tiểu Nương bên phải Bà Hạt Mít (x 1300) theo ảnh.
- Lý Tiểu Nương Đảo Kamê dời sang x 1324 như bản chính thức; Kéo Búa Bao hiện kết quả ngay trong bảng ván mới ('Bạn ra cái <Búa> / Tôi ra cái <Búa> / Hòa nhau nhé haha').
- Kéo Búa Bao: bấm Kéo / Búa / Bao là báo kết quả ngay trong bảng (không chờ hết 15 giây), rồi sang ván mới đếm lại 15 giây.
- Săn danh hiệu theo ảnh: Nạp 3250 ngọc (Đại Gia Mới Nhú, đếm theo ngọc nạp web), Ước rồng 1 sao x10, Diệt boss bất kỳ 30 lần, Đập 3 đồ +7, 10 NV Bò Mộng, Đánh/Cho sói ăn 20 lần, 5 lần thắng Xinbato (Nước Anh Bao), Nhặt đồ 500, 30 Boss Trộm, 30 Boss Ở Dơ, Loa vũ trụ 10 lần (Tay Nhanh Hơn Não, mới). Sửa thưởng sai: Sói / Nước Anh Bao / Ở Dơ trước trỏ mã vật phẩm nên không nhận được danh hiệu; tiến độ cũ của người chơi tự theo điều kiện mới.
- Danh hiệu theo ảnh: Thánh ở dơ = Hôi, giảm 2% HP, HP+5%, KI+5%; Trùm Ước Rồng chỉ tính mỗi lần gọi rồng bằng đủ bộ 1-7 sao (trước tính cả lúc rồng hiện lại và rồng 2/3 sao).
- Chữ ký số mới 'noxbyte' (CN=noxbyte, RSA 3072, hạn đến 01/12/2036) thay chữ ký 'Việt': server chỉ chạy jar ký bằng noxbyte. Thêm tools/build_jar.sh (build + ký 20.jar từ src, thư viện trong lib/).
- Xinbatô (theo video chính thức): bà lão đi lang thang các map thường (2 bà), nói 'Đường ống nước quê tôi bị vỡ / Mau tìm 99 bình nước cho Xinbatô'; dùng 99 Bình nước khi cùng khu với Xinbatô nhận Sao pha lê (5% Cải trang Xên bọ hung 7 ngày), tính danh hiệu Nước Anh Bao (5 lần). Bình nước rơi từ quái 1% (sức mạnh từ 1,5 triệu). Bỏ đếm Nước Anh Bao ở ĐHVT lần 23.
- Console: sửa [LOI] NullPointerException ở Tự động mở hộp khi người chơi thoát game giữa chừng; sửa [LOI] ConcurrentModificationException ở quái tìm người để đánh (Mob.getPlayerCanAttack) khi người chơi vào / rời khu cùng lúc.
- Theo ảnh: CT Black Goku (HP+24%, KI+29%, giảm 12% sát thương, 20% né đòn; Hộp quà VIP ra đúng chỉ số này), Cải trang Super Píc (SĐ+24%, HP / KI +25%, giảm 50% tác dụng khống chế khi dùng khiên năng lượng); đồ cũ tự đổi.
- Mở lại Cải trang Dr Myuu (1415) theo ảnh: SĐ / HP / KI +20%, hấp thụ 100% sát thương chưởng thành KI, hồi 2% KI khi bị đánh, +15% SĐ chí mạng (icon 12098; chờ bổ sung hình đầu / thân / chân).
- Sự kiện Black Friday (theo bài diễn đàn + ảnh, 27/11 - hết 05/12): shop Chi Chi tab Black Friday 26 món đúng giá ngọc như ảnh (chỉ nhân vật trên 10 tỷ sức mạnh hoặc có danh hiệu Fan cứng mua được), mở rộng hành trang / rương -50%, kỹ năng shop Urôn -50%, đua top Hộp quà Black Friday (mua 1 hộp = 1 điểm) với quà TOP 1 - 100 theo bài.
- Black Friday: quà thêm TOP 1 đạt 41.250 điểm là Set Gohan cấp 12 (áo / quần / găng / giày / rađa cấp 12 đúng hành tinh người nhận, kèm Set Gohan) thay cho Hộp quà set kích hoạt 3 sao.
- Theo ảnh: shop Black Friday bán Cải trang Thỏ Bunma (584, SĐ+24%, HP+24%, Đẹp +15% SĐ cho mình và người xung quanh, +25% tốc độ chạy) thay mã 409 nhầm; Android 19 / 20 (524 / 525) thêm chỉ số mặc định như ảnh để mua ở shop sự kiện ra đúng dòng.
- Bảng item option chuyển sang đúng bảng chính thức (ItemOptionTemplates.json, mã 0 - 268, có cột loại dòng): tên / mã như bản chính thức (vd. 3 Hấp thụ #% sát thương chưởng KI (pvp), 30 Không giao dịch, 106 Chống lạnh, Set Beerus 268, Set Champa 254 - 257, Sát thương cuối 263, Kilis 253...); dòng riêng server dời sang 276 - 295 (Vĩnh viễn 295, Chống năng lượng xấu 287...). Lần khởi động đầu tự đổi mã trong toàn bộ dữ liệu (đồ người chơi, đệ tử, bóng chân, sưu tầm, ký gửi, danh hiệu, rađa, chỉ số mặc định, shop), sao lưu trước vào bak_opt0412_*, lỗi thì hoàn tác và dừng server. Các đợt cập nhật cũ (Dot48 - Dot133) không chạy lại sau khi đổi mã.
- 04/12: CT Dr Myuu (1415) mặc part NPC Dr. Myuu 258/259/260; icon 2653 - 2683 (râu phủ ngực) + 17844 lấy từ gói x4 anh gửi, sinh lại x1 - x3; vsRes 18 để client tải lại
- 04/12: Termux chạy ngầm không cần cửa sổ nổi: menu nro phím N / 'nro ngam' tự nối ADB qua Gỡ lỗi không dây của chính máy (Android 11+, không root), tắt đóng băng app nền + giới hạn tiến trình con (phantom process killer), bỏ tối ưu pin, cho Termux chạy nền; ghi nhớ đã bật ở .termux_ngam
- 04/12: Phong hỏa luân (1676) theo ảnh: SĐ 8%, HP 10%, KI 8%, chí mạng 9%, không giao dịch (trước 17/17/17); món cũ tự đổi khi đăng nhập (TITLE_REFRESH)
- 04/12: Termux: bỏ lỗi '.termux_ram: No such file' khi chưa đặt RAM (lệnh đọc in lỗi trước khi 2>/dev/null có tác dụng); tải dữ liệu GitHub (G > 3) hiện ngày của bản trên GitHub, giải mã sai mật khẩu thì cho nhập lại mật khẩu ngay (tối đa 3 lần, chỉ lưu khi giải mã được, không được thì giữ mật khẩu cũ)
- 04/12: Menu Termux (nro) làm lại cho gọn, chuyên nghiệp: bỏ logo lửa + ô phím nhiều màu, 1 màu nhấn cam; tiêu đề NRO SERVER + bản; khung Trạng thái (chạy / tắt, thời gian, RAM, MariaDB, chạy ngầm) + Kết nối; menu chia SERVER / DỮ LIỆU / HỆ THỐNG, nút không dùng được hiện mờ; màn hình con có tiêu đề; khung, thanh tiến trình tự co theo bề rộng màn hình (32 - 50 cột)
- 04/12: Chi Chi theo ảnh chính thức: nút đầu 'Black Friday Sale off' (khi Black Friday đang chạy) mở riêng shop Black Friday; 'Cửa hàng' chỉ còn đồ các sự kiện khác; nút top đang đua và vừa kết thúc xếp chung theo thứ tự chính thức (Giao 7 viên ngọc rồng, Hộp quà 20-11 VIP, Hộp quà 20-11, Giấy tốt nghiệp, Hộp quà Black Friday), rồi Cửa hàng, Hủy bỏ trang bị có hsd, Hủy bỏ bóng mờ, Đóng
- 04/12: Dòng chỉ số đồ bị lẫn màu xanh biển (vd Chí mạng trong Danh hiệu Đón Xuân): sau khi đổi bảng option chính thức server gửi cột type cho client, client tô dòng type 2 (Chí mạng, Phản đòn, Tốc độ...) màu xanh biển. Gửi type 0 cho mọi dòng như trước (cột type trong DB giữ để tra cứu); phiên bản item tự tăng nên client tải lại bảng option
- 04/12: Như bản chính thức, từ 04/12 đua top Hộp quà 20-11, Hộp quà 20-11 VIP, Giấy tốt nghiệp kết thúc (chưa chốt thì tự chốt, đã chốt thì giữ ngày chốt) và ẩn khỏi Chi Chi; Giao 7 viên ngọc rồng giữ nguyên. Quà chưa nhận lấy ở nút 'Nhận thưởng Sự kiện Đua Top' (nay hiện cả khi còn top khác đang đua)
- 05/12: Top Hộp quà 20-11 VIP không ẩn (bản chính thức vẫn hiện, đã kết thúc, còn hạn nhận giải); chỉ ẩn Hộp quà 20-11 và Giấy tốt nghiệp
- 05/12: Quà đua top chưa nhận chỉ bị xoá khi qua hạn chót nhận giải (7 ngày sau khi chốt), không xoá lúc hết sự kiện; top đã kết thúc vẫn hiện ở Chi Chi tới hạn chót kể cả khi sự kiện đã hết; quà tách ra giữ ngày chốt top (không kéo dài hạn). Top Hộp quà Black Friday kết thúc 05/12 như bản chính thức. Shop đổi điểm Quy Lão không chuyển sang Black Friday, vẫn là shop 20/11
- 05/12: Shop đổi điểm Quy Lão: khi hết (sự kiện cấp shop kết thúc / chuyển sang sự kiện khác) nút 'Đổi điểm sự kiện' ẩn và điểm sự kiện chưa dùng của mọi nhân vật về 0 (lưu sự kiện đang cấp shop trong season_event_kv, server tắt lúc hết sự kiện thì reset ở lần bật sau; admin tắt bật tay không reset). Black Friday không cấp shop Quy Lão
- 05/12: Hạn nhận giải top theo ảnh chính thức 05/12: ngày chốt Hộp quà Black Friday 04/12 (còn 6 ngày), Hộp quà 20-11 VIP 30/11 (còn 2 ngày), Giao 7 viên ngọc rồng 03/12 (còn 5 ngày); quà chưa nhận theo cùng hạn. Lời Chi Chi thêm 'Chi tiết xem tại diễn đàn, fanpage.'. Các mốc chốt / ẩn top theo ngày chỉ áp cho mùa 2026 (30 ngày từ mốc), sang năm không tự chốt / ẩn lại
- Nạp web (từ 10.000đ, có ngọc) tặng 1 Hộp quà đầu tháng [2011] (không giao dịch, HSD 30 ngày); mở ra 100-1000 hồng ngọc + Danh hiệu Fan cứng [1299] 30 ngày. Offline / đầy hành trang thì nhận khi vào game lại (cột web_topup.box_given, đơn cũ không tặng bù).
- Hộp quà đầu tháng: chỉ tặng khi đơn nạp web cộng từ 10 ngọc trở lên (WebServer.BOX_MIN_GEM).
- Giftcode: chỉ nhập được khi có Danh hiệu Fan cứng còn hạn (BadgesService.hasFanCung, dùng chung với shop Black Friday).
- Nạp web (từ 10 ngọc): Danh hiệu Fan cứng 30 ngày vào thẳng mục danh hiệu (như Đại Gia Mới Nhú, không cần hành trang trống); Hộp quà đầu tháng chỉ còn 100-1000 hồng ngọc. box_given: 0 chưa nhận, 2 đã nhận danh hiệu chờ hộp, 1 xong.
- Fan cứng từ nạp web cộng dồn ngày: mỗi lần nạp +30 ngày vào hạn còn lại (BadgesService.giveBadge(..., stack=true)).
- Shop Danh hiệu (tab 44): xếp theo ảnh (Kẻ thao túng sói ... Perfect, Mùa đông không lạnh cuối), bỏ dòng "Hoàn thành #%" (option 220).
- Ẩn Mùa đông không lạnh (1765) khỏi shop Danh hiệu; nhận quà đua top Giáng sinh thì vào thẳng mục danh hiệu (hiệu ứng 255, theo số ngày của hạng), không ra vật phẩm.
- Tab Sở hữu danh hiệu: danh hiệu vĩnh viễn (không hạn sử dụng) hiện dòng Hạn sử dụng 10000 ngày.
- Đổi danh hiệu: thông báo 'Đã đổi danh hiệu sang ...' gửi ngay (không qua hàng chờ NOTICE_GAP); sửa kiểm tra 'đang được sử dụng' (pl.badges.idBadges không được gán, giờ đọc isUse trong dataBadges); danh hiệu vĩnh viễn hiện HSD 10005 ngày.
- Shop Black Friday: bỏ điều kiện trên 10 tỷ sức mạnh / có Fan cứng, ai cũng mua được.
- Shop Black Friday: điều kiện trên 10 tỷ sức mạnh / có Fan cứng chỉ áp dụng cho 13 món giảm giá (549, Frost 1/2/3, Porata, Capsule đặc biệt, Môtô Bunma, Cột nhà, 584, 524, 525, Phiếu sao vàng, Cá Chà Bá); các món khác ai cũng mua.
- Thông báo info me (con báo tin): đến dồn dập thì xếp hàng tối đa 3 cái, hiện lần lượt cách 2,5 giây (trùng thì bỏ), thay cho chỉ giữ cái mới nhất làm mất thông báo trước (vd. nạp web: Fan cứng bị Hộp quà đè, lên hành tinh Cold mất dòng 'Bạn đã đến hành tinh Cold').
- Điểm sự kiện (điểm Quy Lão) chỉ có qua nạp web: bỏ cộng điểm khi hạ boss, đổi quà shop sự kiện, đổi thỏi vàng.
- Quà có hạn trong hộp (cải trang, đeo lưng, ván bay, pet...): tỉ lệ ra vĩnh viễn 1%; CT Berus (2082), CT Nappa Aura (2075): 0,1%.
- Capsule cải trang VIP (1947): thêm 159 cải trang đã có chỉ số chuẩn (vĩnh viễn, trọng số 10 như các món sẵn có, tổng 191 món); các hộp ra Capsule cải trang VIP giảm trọng số còn 1/3 (~3% -> ~1%).
- Mở Capsule cải trang VIP ra cải trang: thông báo server 'Chúc mừng <tên> đã may mắn mở Capsule cải trang VIP nhận được <cải trang> hạn dùng vĩnh viễn'.
- Hộp quà Black Friday (1747) theo ảnh: Hộp nâng cấp đồ thiên sứ, Rương sao pha lê VIP, CT Black Goku / Lưỡi hái / CT Android 21 Thân Thiện / Cánh thiên sứ hắc ám (15-30 ngày, 1% vĩnh viễn), Cuốn sách cũ, Đá bảo vệ, Mảnh Đội trưởng vàng, Rương mảnh thiên sứ x5, Capsule cải trang VIP, Hộp sao pha lê vàng (mới 2127: Sao pha lê vàng, vàng cấp 2, 9 loại lấp lánh). vsItem 47.
- Mở hộp quà ra món có thể có hạn nhưng trúng vĩnh viễn (1% / 0,1%...): luôn thông báo server 'Chúc mừng <tên> đã may mắn mở <hộp> nhận được <món> hạn dùng vĩnh viễn'. Hộp sao pha lê vàng dùng hình 17844 (bản chính thức). vsItem 48.
- Hộp quà Black Friday: Capsule cải trang VIP còn 1% (tỉ lệ các món khác giữ nguyên tương quan).
- Capsule cải trang VIP: luôn đặt mọi cải trang cùng trọng số (chia đều tỉ lệ, 191 món ~0,52%/món).
- Đua top đã kết thúc: hết hạn chót nhận giải thì ẩn khỏi Chi Chi cùng lúc với xoá quà chưa nhận (thống nhất tính theo ngày: datediff, trước đây ẩn / xoá theo giờ chốt nên còn hiện '(0 ngày nữa)').
- nro_termux.sh: xoá cả vùng cuộn (\e[3J) mỗi lần vẽ lại menu / màn hình con, hết cảnh kéo lên thấy hàng chục khung TRẠNG THÁI chồng nhau.
- Mua nhiều ở shop Santa / cửa hàng sự kiện (Chi Chi, Quy Lão), mở hòm hiệu ứng (Halloween...), tỉa hoa hồng: ngoài nhân vật nói còn hiện info me cùng nội dung.
- Mua nhiều ở shop / cửa hàng sự kiện, mở hòm hiệu ứng, tỉa hoa: bỏ nhân vật nói, chỉ hiện info me.
- Hộp sao pha lê vàng: chỉ ra sao pha lê vàng (thường 1-3, cấp 2, lấp lánh), bỏ các màu khác.
- Capsule cải trang VIP: thêm dòng Ký gửi ngọc + Không giao dịch (món mới nhận; ký gửi được, chỉ bán bằng ngọc).
- Capsule cải trang VIP cũ trong hành trang / rương: thêm Ký gửi ngọc + Không giao dịch khi đăng nhập (ItemService.refreshTitle).
- Cuốn sách cũ: Không giao dịch; Mảnh Đội trưởng Vàng / Rồng thần Namếc / Khỉ Oozaru: Ký gửi ngọc + Không giao dịch (như Capsule cải trang VIP). Thêm cho món mới (mọi nguồn, lúc vào hành trang) và món cũ (đăng nhập).
- Rương sao pha lê VIP: Ký gửi ngọc + Không giao dịch như Capsule cải trang VIP (món mới và món cũ).
- Capsule cải trang VIP / Rương SPL VIP / mảnh thẻ / Cuốn sách cũ: bỏ dòng trống giữ chỗ (option 73) khi thêm Ký gửi ngọc / Không giao dịch, hết dấu ',' đầu dòng trong hành trang.
- Capsule 1 món kích hoạt, Con dấu VIP: món mới có Không giao dịch + hạn sử dụng 30 ngày (dòng mặc định item_template_option).
- Capsule 1 món kích hoạt, Con dấu VIP cũ trong hành trang / rương: thêm Không giao dịch + hạn 30 ngày (tính từ lần đăng nhập đầu sau cập nhật); Cápsule kích hoạt 1 món tự chọn, Khoáng tái chế: Không giao dịch (món mới và cũ).
- Ký gửi: món đang treo (capsule CT VIP, rương SPL VIP, sách cũ, mảnh, capsule 1 món KH, con dấu VIP...) hiện đủ dòng Ký gửi ngọc/Không giao dịch/HSD như trong hành trang.
- Termux: phím W 'Web nạp' bật Cloudflare Tunnel (cloudflared) trỏ web nro-web về server trên điện thoại; lưu token tunnel + PROXY_KEY cục bộ, tự bật tunnel khi bật server; hiện dòng Web ở trạng thái.
- Web nro-web trỏ về server Termux: worker lưu link tunnel (KV BACKEND_KV) do Termux tự báo kèm khoá riêng; Termux bật cloudflared + báo link mỗi lần bật server.
- Web: sửa mô tả Black Friday đúng luật (điều kiện chỉ với 13 món giảm giá, thêm Hộp sao pha lê vàng); đăng bài ghim 'Cập nhật tháng 12' tổng hợp thay đổi (Dot141Migration).
- Web: thêm bài ghim 'SỰ KIỆN BLACK FRIDAY' đúng nội dung diễn đàn chính thức (tác giả như các bài sự kiện cũ).
- Web: viết lại bài 'Cập nhật tháng 12' theo phong cách bài diễn đàn chính thức (Chào các Cư Dân, 1/ ... **A.** ...).
- Web: bài 'Cập nhật tháng 12' không ghim (trang Tất cả giữ 2 bài ghim: Black Friday + 20/11).
- Web: thẻ sự kiện Black Friday ở trang chủ dùng banner; bài đăng tên Black Goku.
- Web: sửa bài Black Friday không được đăng trên máy đã chạy bản cũ (mốc riêng web_bai_black_friday), bỏ ghim bài cập nhật.
- Web diễn đàn: sắp bài theo ngày thật (trước đây sắp theo chữ 'dd/mm' nên 23/11 đứng trên 05/12, bài ghim mới bị đẩy xuống).
- Web diễn đàn: bài sắp theo ngày đăng, mới trên cũ dưới (bình luận không đẩy bài cũ lên).
- Web diễn đàn: mọi mục xếp thuần theo ngày đăng (mới trên, cũ dưới), bài ghim không còn bị đẩy lên trước bài mới hơn.
- Web diễn đàn: chỉ ghim bài admin mới nhất, admin đăng bài mới thì bài cũ tự bỏ ghim; bài admin cũ hiện chung danh sách theo ngày.
- Web diễn đàn: trang Diễn đàn chỉ hiện 2 bài admin mới nhất (bài ghim trên), bài admin cũ hơn ở mục Bài của Admin.
- Web: ghim bài Cập nhật tháng 12 (bỏ ghim bài khác).
- Web diễn đàn: ghim cả 2 bài admin mới nhất, xếp mới trên cũ dưới; admin đăng bài mới thì bài cũ nhất trong 2 bài tự bỏ ghim.
- Web: xoá bài thử 'Trss'; web.nap.auto=true (Termux tự bật) thì nạp thẻ / chuyển khoản trên web được duyệt ngay.
- Web nạp: tự duyệt chỉ cho tài khoản chọn trong web.nap.auto.users (Termux: W > 5), thay cho tự duyệt tất cả.
- Termux: phím O mở server cho người chơi ngoài qua bore.pub (giữ cổng cũ nếu được), danh sách máy chủ gửi bore.pub:cổng (server.public.port).
- Termux mở ra ngoài: bore.pub không vào được thì tự dùng serveo.net (ssh), chỉ nhận đúng dòng địa chỉ đã mở.
- Termux: serveo xin cổng cụ thể (cổng cũ / 14445 / ngẫu nhiên) vì không cấp cổng 0.
- Termux mở ra ngoài: thay bore.pub/serveo (không dùng được) bằng playit.gg: liên kết tài khoản bằng link, chạy playitd nền, nhập địa chỉ tunnel cho người chơi.
- Termux playit: liên kết bằng API (curl) thay playit-cli, chạy playitd qua proot (DNS /etc/resolv.conf), hiện lỗi thật.
- Termux playit: dùng gói playit của kho TUR (bản GitHub tĩnh bị Android chặn e_type 2).
- Panel sự kiện: xếp theo ngày diễn ra kỳ tới (đang/sắp diễn ra trước); xoá 3 sự kiện tự thêm Mưa vàng, Lễ hội Ngọc Rồng, Đá Ngũ Sắc (cả rơi đồ, đổi quà, top).
- Sự kiện: chỉ giữ Halloween, 20/11, Giáng sinh, Black Friday; xoá mọi sự kiện khác cùng rơi đồ / đổi quà / NPC / quái / đua top (theo tên, mốc chi_giu_4_su_kien).
- Đợt 141: đánh lại mã sự kiện theo ngày (1 Halloween, 2 Nhà giáo 20/11, 3 Black Friday, 4 Giáng sinh) kèm mọi bảng liên quan; hằng số sự kiện đã xoá về -1; danh sách sự kiện đang chạy (web, NPC) xếp theo ngày bắt đầu.
- Web diễn đàn làm theo bản chính thức: menu chữ in hoa không icon, bỏ nút Đăng xuất trên ảnh bìa (chuyển vào cuối menu), tab Diễn Đàn/Báo Lỗi/Tố Cáo/Góp Ý chữ, khung đăng bài có avatar + bút, dòng lọc chữ đỏ cam.
- Web: avatar trên ảnh bìa diễn đàn hiện trọn cái đầu (trước bị phóng to + cắt nửa).
- Web diễn đàn sát bản chính thức: avatar lấp kín vòng ảnh bìa (nền trong), logo to, menu cao hơn, tab chữ đậm, 'Góp ý', thẻ bài: avatar 48px, tên + nhãn ghim đỏ cam.
- Web: avatar ảnh bìa diễn đàn hiện trọn đầu + tóc (không cắt mặt); nhãn GHIM BỞI ADMIN nằm gọn góc thẻ.
- Web: avatar diễn đàn hiển thị như bản chính thức (icon avatar game = avatar/small{id}.png, phủ kín khung, cắt giữa, không phóng / dịch).
- Web: avatar diễn đàn dùng icon cỡ nhỏ x1 (/icon/s{id}) phóng to ra hạt pixel như avatar/small của bản chính thức.
- Web: avatar ảnh bìa diễn đàn hiện trọn đầu + mồm, to sát vòng (không cắt, không thu nhỏ).
- Web: avatar ảnh bìa kín khung như bản chính thức, neo phía dưới icon để giữ mặt + mồm, chỉ cắt đỉnh tóc.
- Sự kiện phụ (Dot141): Đua top tặng ngọc rồng Quy Lão + Nâng cấp Sao Pha Lê 10, không chạy theo lịch, chỉ chạy khi bật tay trên panel, đặt được ngày bắt đầu / kết thúc (lệnh sukien hen), nút Chốt top Quy Lão; code nhận theo tên thay mã 17/18.
- Bà Hạt Mít / Nhiệm vụ Sao pha lê 10: bấm Nhận thưởng đóng bảng để thông báo hiện ngay (trước mở lại bảng che mất).
- Quy Lão: nút 'Giao 7 viên ngọc rồng' thuộc sự kiện phụ tặng bộ ngọc rồng (chỉ hiện khi bật, cộng điểm đua top Quy Lão, có Xem top); bỏ đua top Giao 7 viên ngọc rồng khỏi 20/11.
- Panel Đua top sự kiện: nút Sửa quà cho mọi đua top (khối theo khung hạng, chọn vật phẩm, số lượng, hạn, vàng/ngọc/hồng ngọc, điểm tối thiểu); quà top Quy Lão chuyển vào season_event_top_reward (top 9017) để sửa trên panel, có Top 100 + Chốt top.
- Bật tặng ngọc rồng Quy Lão theo lịch 20/11 (19/11 → 17/12); sự kiện phụ hết ngày kết thúc tự tắt, Quy Lão tự chốt top phát quà (kể cả server tắt qua ngày).
- Quy Lão chỉ còn Giao 1 bộ / Giao tất cả; đua top Giao 7 viên ngọc rồng thành đua top chung (top 9017, xem top + nhận quà ở Chi Chi, điểm cũ chuyển sang), top 1-3 vẫn nhận hào quang; sự kiện phụ hết hạn tự chốt top của nó.
- nro_termux.sh: playit/cloudflared/server chạy bằng setsid (util-linux) — trước đây Ctrl+C thoát menu nro tắt luôn playitd (log 'Received Ctrl+C'), cổng ngoài đóng.
- nro_termux.sh: mở ra ngoài quay lại bore.pub (playit miễn phí không chuyển TCP của game, tunnel TCP phải trả phí); giữ cổng bore cố định trong .termux_public, lần đầu tự chọn, bị chiếm mới đổi.
- nro_termux.sh: bore.pub không vào được (timeout) thì tự thử serveo.net, giữ cùng cổng; chỉ đổi cổng khi bị chiếm.
- Nạp chuyển khoản trên web dùng payOS thay SePay: tạo link thanh toán payOS (QR + trang thanh toán), webhook /callback/payos kiểm chữ ký HMAC rồi tự duyệt theo paymentLinkId; panel có nút Đăng ký webhook; cấu hình web.payos.client_id/api_key/checksum_key thay web.bank.* và web.sepay.apikey.
- Web nạp: tài khoản admin thấy thêm gói chuyển khoản 2.000đ = 100.000 ngọc để thử payOS (server chỉ nhận 2.000đ và cộng 100.000 ngọc khi tài khoản là admin).
- Web nạp: bấm thanh toán chuyển khoản mở thẳng trang thanh toán payOS; quay lại #/nap?…status=PAID báo đã thanh toán (route bỏ phần ?query).
- nro_termux.sh: cập nhật (5) / nạp GitHub giữ lại cấu hình sửa trên panel (khoá payOS, cổng thẻ, web.public.url, link tải, tên server...) trong .termux_config rồi ghi lại sau khi git ghi đè Config.properties.
- Web nạp payOS: lỗi tạo link trả 400 kèm lý do của payOS (trước trả 502 nên Worker báo nhầm 'máy chủ chưa bật trang web'), ghi lỗi vào log server.
- Panel cấu hình: dán khoá bí mật nối sau dấu ****** trong ô thì tự bỏ phần ****** (tránh lưu sai checksum key payOS).
- Web nạp payOS: trang thanh toán QR toàn màn hình trên web (mã VietQR của payOS, chép STK/số tiền/nội dung), đếm ngược 10 phút; hết giờ hoặc bấm huỷ thì huỷ yêu cầu + huỷ link payOS (expiredAt 10 phút); tự hiện Thanh toán thành công khi tiền về; tiền về muộn sau khi huỷ vẫn được cộng.
- Web nạp: thay trang QR tự làm bằng trang thanh toán chính chủ payOS (iframe full màn), giữ đếm ngược 10 phút tự huỷ, nút huỷ, nhận báo PAID/CANCELLED từ payOS và kiểm tra trạng thái 3s/lần.
- Web nạp: bỏ khung iframe, bấm thanh toán chuyển thẳng sang trang payOS (trang payOS tự đếm 10 phút, hết hạn tự huỷ).
- Vé tặng ngọc (718) theo thông báo chính thức: dùng vé → nhập tên + số ngọc, mỗi 10 ngọc tốn 1 vé, người nhận được đủ (bỏ phí 10%); nạp web từ 10k nhận vé cùng Hộp quà đầu tháng (10 vé/10.000đ, cần ô trống).
- Vé tặng ngọc như bản gốc: bảng Tặng ngọc (Tên nhân vật / Số lượng) → bảng xác nhận (đang có / còn lại / mất K vé), không phí; mô tả gốc (nới cột description 255), vé nạp có Không thể giao dịch, vsItem 49.
- Vé tặng ngọc khi nạp: 1 vé / 10.000đ (10k=1 … 1tr=100), sự kiện x3 nạp thì x2 vé; chốt số vé lúc duyệt (cột web_topup.ve); đổi số dư cùng tỉ lệ; cột mô tả item về varchar(77) vừa câu gốc.
- Tự duyệt chuyển khoản không cần webhook (Termux): mỗi 15 giây server hỏi payOS các yêu cầu đang chờ trong 15 phút, đã trả thì duyệt (dùng chung chống trùng với webhook), payOS huỷ / hết hạn thì đánh dấu huỷ.
- Panel > Đập đồ: chỉnh tỉ lệ thật / tỉ lệ báo / vàng / ngọc / đá / rớt cấp cho pha lê hoá, nâng cấp, bông tai Porata 2-3 (bảng combine_rate, trống = số gốc trong code, lưu có hiệu lực ngay), biểu đồ tỉ lệ, đập thử Monte-Carlo, nút x2 / x0,5 / về số gốc.
- Panel > Đập đồ làm lại kiểu studio như ảnh mẫu: 3 bảng tỷ lệ (thanh tỷ lệ), sân khấu đập đồ (đồ mẫu, sao, đập 1 lần / lên đích, đếm lượt-vàng-ngọc-đá), biểu đồ cột + đường cong click chọn cấp, hệ số x1 / x2 / x0,5 + thanh trượt, Monte-Carlo, xuất code Java, Lưu tất cả; bông tai thêm tỷ lệ báo (fake).
- Panel > Đập đồ: bỏ icon trang trí ở tiêu đề / nút / thông báo (giữ sao chỉ cấp).
- Panel > Đập đồ: bỏ nút Monte-Carlo trùng (giữ Test Monte-Carlo).
- Panel > Đập đồ: nút Chọn đồ mẫu (tìm trong kho vật phẩm của server theo tên/mã, có icon, nhớ lựa chọn trong trình duyệt); nhãn đe không còn đè lên hình.
- Panel > Sửa boss: chỉnh tên, hệ, bản đồ, hồi sinh, trang phục (xem trước nhân vật + đội), HP/sức đánh, thoại, kỹ năng từng dạng biến hình; lưu vào bảng boss_override, áp dụng từ lần boss xuất hiện sau.
- Panel > Sửa boss: bảng kỹ năng kiểu bảng tính (bấm dòng để chọn, sửa thẳng trong ô), nút nhanh Chưởng / Khiên+Hồi / Tự Sát, nút + Skill / Xóa dòng đang chọn / Xóa hết.
- Panel > Sửa boss: bảng kỹ năng có icon kỹ năng (icon_id trong skill_template) cạnh tên.
- Panel > Sửa boss: danh sách chọn kỹ năng tự làm, có icon từng kỹ năng (Esc / bấm ra ngoài để đóng).
- Boss dùng chiêu đặc biệt mượt: QCKK / laze / tự phát nổ gồng đủ thời gian rồi mới tung (không đổi chiêu giữa chừng, bỏ Thread.sleep chặn luồng boss), super kamejoko / liên hoàn chưởng không còn lỗi msg null, không biến khỉ / bật khiên / tái tạo chồng, kaioken không tự trừ máu boss, tự phát nổ là đòn cuối khi ≤ 30% HP, ưu tiên chiêu đặc biệt 1/3 số lần khi đã hồi; panel điền sẵn thời gian hồi gốc của chiêu.
- Panel > Sửa boss: sân khấu trùm có hiệu ứng chiêu (nút Xem chiêu từng kỹ năng / Tự động): chưởng, super kamejoko, liên hoàn chưởng, QCKK, laze, tự phát nổ, khiên, biến khỉ (đổi hình khỉ thật), kaioken (hiệu ứng 1027 của server), tái tạo; ảnh chiêu lấy từ client (data/panel/skillfx).
- Panel > Vật phẩm: làm lại kiểu xưởng (danh sách có icon + lọc loại | thông tin, mặc thử lên nhân vật 3 hành tinh, chỉ số khi tạo, ai đang có | bảng chỉ số mặc định sửa trực tiếp, Lưu Database).
- Panel > Quái: làm lại kiểu xưởng (danh sách có hình quái | chỉ số + hình động từng khung đọc từ data/mob | bảng bản đồ xuất hiện với số con, HP, cấp).
- Panel > Cửa hàng: làm lại kiểu xưởng (shop / tab theo NPC có avatar | quầy hàng dạng ô icon + giá như trong game, nhãn mới / ẩn | sửa món đang chọn, đổi vật phẩm, thêm / xoá, Lưu Database nạp lại shop).
- Panel: trang Bản đồ & NPC làm lại kiểu xưởng (danh sách map trái, hình bản đồ thật từ ô đất + NPC + quái + cổng ở giữa, bấm hình lấy toạ độ; NPC/đặt NPC/quái/cổng bên phải). API map trả thêm ô đất, quái khu 0, cổng; route /tile/{tileId}/{v}.
- Thú cưỡi theo ảnh anh gửi (mount_66_77.zip): mount_66 Hộp bút bay (2109) lớp 0 = hộp bút 4 khung, lớp 1 rỗng (trước là con rồng); mount_77 lớp 1 = mây ngọc rồng 4 khung (trước là sư tử 5 khung, chưa món nào dùng). n_frame mount_77 = 4, vsRes 19. Không lấy aura_11 - 13 trong gói (là hình người Broly, không phải hào quang).
- Panel: ảnh (thú cưỡi, đeo lưng, aura, ô đất...) gửi no-cache + Last-Modified (304 khi không đổi) thay vì max-age 1 ngày: thay ảnh trong data là panel hiện ngay (trước Hộp bút bay vẫn hiện rồng cũ do trình duyệt giữ ảnh).
- Panel: trang Vật phẩm trả về bảng tìm kiếm cũ theo ý anh (bỏ giao diện kiểu xưởng).
- Panel: trang Hộp quà kiểu xưởng (danh sách hộp | quà trong hộp dạng ô + mở thử 10 / 1.000 lần theo tỉ trọng | sửa dòng quà bên phải). Dùng API box cũ.
- Panel: trang Thẻ radar kiểu xưởng (danh sách thẻ lọc theo hạng | sửa tên / mô tả + aura Lv.1-3 động trên nhân vật | bảng chỉ số theo cấp kiểu bảng tính, Lưu). Dùng API radar cũ.
- Panel: trang Đeo lưng & thú cưỡi kiểu xưởng (danh sách Đeo lưng / Thú cưỡi / Hiệu ứng | xem trên nhân vật: cờ sau lưng, thú cưỡi chân ở tâm khung, hiệu ứng theo Đứng / Chạy / Bay | sửa khung, gán, chọn hình bên phải). fxFrame dùng chung cho fxDraw.
- Panel: trang Hiệu ứng & aura kiểu xưởng (danh sách aura / hiệu ứng có hình nhỏ, lọc đang dùng | chạy trên nhân vật, hiệu ứng gắn chân / đầu, chọn hoạt ảnh | đang dùng cho gì, ảnh gốc, gán aura cho thẻ radar).
- Danh hiệu Mùa đông không lạnh (1765) theo ảnh anh gửi: Sức đánh+13%, HP+13%, Giảm 5% sát thương, Chống lạnh, +10% TN SM cho đệ tử khi sư phụ mặc (giữ hạn dùng 7 ngày ở shop); trước là 5% né đòn, HP+12%, KI+12%. Sửa data_badges + item_shop_option (migration mua_dong_khong_lanh_cs) và mẫu Dot48 cho database mới.
- Panel: trang Danh hiệu kiểu xưởng (danh sách | hiệu ứng chạy trên đầu nhân vật, đáy hình đặt ngay trên đỉnh đầu | bảng chỉ số, Lưu). Lưu danh hiệu giờ đồng bộ cả item_shop_option của món bán ở shop (giữ hạn dùng 93) và nạp lại shop, tránh lệch như Mùa đông không lạnh.
- Panel: trang Cửa hàng sự kiện kiểu xưởng (danh sách sự kiện | món đổi dạng ô theo nhóm | sửa dòng bên phải) và Thưởng boss kiểu xưởng (bậc / riêng boss | ô thưởng + hạ thử 1 / 100 lần + boss thuộc bậc | sửa dòng). Ô trong quầy tự ngắt chữ dài (giá 'cần ...' làm tràn ngang điện thoại); bỏ BRW_RATE không còn dùng.
- Panel Đeo lưng: hiệu ứng (cánh) neo ở chân nhân vật như DataEffect và vẽ sau lưng; cờ neo theo phần ảnh có màu nên sát lưng thay vì lơ lửng trên đầu.
- Panel Giftcode chuyển sang bố cục xưởng: danh sách mã | quà dạng ô + sửa quà | sửa mã/lượt/hạn, khung xem thông báo trong game, cảnh báo số ô hành trang và vật phẩm trùng (trong game chỉ dòng cuối được tính); thêm nút Nhân bản.
- Panel Tỉ lệ rơi chuyển sang bố cục xưởng: nơi rơi (quái theo khu / boss / số liệu thực tế) | món rơi dạng ô | sửa tỉ lệ có tính 1/N và trung bình mỗi 1000 lần, nút Về gốc.
- Panel Ngọc Rồng Sao Đen chuyển sang bố cục xưởng: danh sách giải (hôm nay / sắp diễn ra / đã qua) | phần thưởng dạng ô + sửa | sửa tên, ngày, top bang & người chơi; bỏ emoji trang trí ở ô số liệu; bảng kết quả trận giữ nguyên bên dưới.
- Panel Sự kiện theo mùa chuyển sang bố cục xưởng: danh sách sự kiện (chính / phụ) | thông tin, món đổi dạng ô, bảng đua top | bật / tắt / tự động / chốt top, hẹn ngày cho sự kiện phụ, nạp lại và giả lập ngày.
- Panel Đua top sự kiện chuyển sang bố cục xưởng: bảng đua top theo sự kiện | quà theo khung hạng dạng ô (sửa ngay, không mở hộp thoại) | top 100 + chốt top. Sửa lỗi cũ: trình sửa quà gộp khung theo hạng mà bỏ qua điểm tối thiểu, nên lưu là quà thưởng thêm (vd hạng 1 cần 65000 điểm) bị gộp vào khung thường và mất điều kiện điểm.
- Panel: gộp trang Tỉ lệ rơi vào Quái và Sửa boss. Quái có mục "Rơi chung mọi quái" (tỉ lệ theo khu + boss không có trong Sửa boss, sửa được, đặt lại số liệu đếm) và mỗi quái hiện rơi đồ thực tế; Sửa boss có khối Rơi đồ (sửa tỉ lệ từng món, số liệu thực tế, số dòng Thưởng boss). Bỏ mục Tỉ lệ rơi khỏi menu, link #drops cũ chuyển sang Quái.
- Panel Mùa VIP Tori Bot chuyển sang bố cục xưởng: gói VIP 1-4 | giá, tặng đệ tử, quà dạng ô + sửa quà | cấu hình mùa, lưu, danh sách người chơi có VIP.
- Panel Sửa boss: Rơi đồ chuyển sang tab riêng ở cột phải (Kỹ năng / Rơi đồ) cho trang đỡ dài.
- Panel Nhiệm vụ KOL chuyển sang bố cục xưởng: danh sách nhiệm vụ | loại, số lượng, mô tả, quà thường / VIP dạng ô + sửa, đổi thứ tự | đợt, ngọc mở VIP, Lưu tất cả; bảng tiến độ người chơi ở dưới.
- Panel trên điện thoại: các trang xưởng có thanh dính phía trên để nhảy giữa Danh sách / Chi tiết / Sửa, danh sách bên trái thành 1 hàng cuộn ngang, ô nhập xếp 2 cột; chọn mục trong danh sách tự cuộn tới phần chi tiết, bấm ô vật phẩm tự cuộn tới phần sửa.
- Panel Bang hội và Diễn đàn & hỗ trợ chuyển sang bố cục xưởng: danh sách | chi tiết (thành viên đổi chức vụ / đuổi; luồng bài + trả lời) | thao tác (sửa bang, giải tán; trả lời, trạng thái, ghim, xoá). Bỏ emoji trang trí ở tên mục diễn đàn.
- Panel Người chơi chuyển sang bố cục xưởng: danh sách nhân vật có lọc | hồ sơ + đồ đang mặc / hành trang / rương dạng ô (xoá từng món) | cộng tiền, gửi đồ, khoá, chỉ số, nhiệm vụ, đổi tên, xoá; các trang khác vẫn mở hồ sơ dạng hộp thoại.
- Panel Ký gửi chuyển sang bố cục xưởng: danh sách món có lọc trạng thái | vật phẩm, giá, tab, chỉ số (API trả thêm tab/itemOption/isUpTop) | người bán + các món khác của họ.
- Panel Vật phẩm, Đệ tử, Tài khoản chuyển sang bố cục xưởng: Vật phẩm sửa chỉ số mặc định ngay ở cột giữa + tra mã chỉ số bên phải; Đệ tử xem chỉ số, chiêu, đồ dạng ô + sư phụ; Tài khoản xem thông tin, nhân vật + sửa/xoá ở cột phải.
- Panel Bảng xếp hạng, Nạp qua web, Nạp thẻ, Nhật ký chat, Nhật ký thao tác chuyển sang bố cục xưởng (thêm hàm dùng chung beHead/beCards/blInit/blLocal cho danh sách trái có lọc + chuyển trang).
- Panel Bot, Boss, Thông báo chuyển sang bố cục xưởng: Bot chọn bên trái, thông tin + giao việc + quyền riêng ở giữa (không còn hộp thoại), tổng quan/quyền chung/tạo bot/lỗi bên phải; Boss xem HP + thao tác ở giữa, gọi boss bên phải; Thông báo chọn việc bên trái, soạn ở giữa, gần đây bên phải.
- Panel Kiểm tra dữ liệu, Database, SQL, Cấu hình, Lệnh admin, AI bot chuyển sang bố cục xưởng: Database chọn bảng | danh sách dòng | sửa/thêm/xoá dòng ngay cột phải (không còn hộp thoại); Kiểm tra dữ liệu sửa chỉ số vật phẩm ngay ở giữa; AI xem điểm theo từng bậc sức mạnh.
- Panel Tổng quan, Bảo trì, Nhật ký console, Dữ liệu GitHub chuyển sang bố cục xưởng: Tổng quan thao tác nhanh | biểu đồ + top + online | tài nguyên + sự kiện; Bảo trì chọn công cụ bên trái chạy ở giữa; console có lọc nhanh kèm số dòng; GitHub các bước | cài đặt | tình trạng + đẩy/tải.
- Panel Đệ tử sửa được như Sửa boss: chỉ số gốc (sức mạnh, tiềm năng, HP/KI/sức đánh/giáp/chí mạng gốc, thể lực) và kỹ năng 5 ô gốc; thêm chiêu kiểu boss (ô 6+) đệ tự dùng khi có tác dụng: khiên, biến khỉ, QCKK, laze, tự phát nổ, thôi miên, trói...; đệ online áp dụng ngay, offline lưu vào dữ liệu
- Đệ tử: ô gốc gắn chiêu bất kỳ từ panel (hiện trong bảng kỹ năng đệ ở game); chiêu đúng loại ô dùng như cũ, chiêu khác đệ dùng kiểu boss; ô đánh thường chứa chiêu không phải đánh thì đệ đấm bằng chiêu gốc; lên sức mạnh chỉ mở ô gốc còn trống kế tiếp, không đè chiêu admin đã gắn (trước đếm cả chiêu thêm nên có thể mở sai ô và đè)
- Panel Đệ tử bỏ phần chiêu thêm kiểu boss (ô 6+): chỉ còn 5 ô gốc, lưu quá 5 ô bị từ chối; đệ chỉ dùng chiêu trong 5 ô gốc
- Chặn người chơi động vào chiêu đặc biệt của đệ: sách nâng kỹ năng đệ và điều ước nâng skill 5 không nâng chiêu khác loại ô (không mất sách, báo không thể thực hiện); nâng skill ô 2 chỉ đặt hồi chiêu 1 giây cho Kamejoko/Masenko/Antomic (trước đặt cho mọi chiêu ở ô 2)
- Đệ dùng thật chiêu đặc biệt admin gắn ở ô gốc: trước KI đệ luôn cạn vì spam chưởng nên Khiên/QCKK/Thôi miên/Trói (cần 40-50% KI) gần như không bao giờ tung; nay chiêu đặc biệt không đòi KI, chỉ theo thời gian hồi chiêu (đã thử: Trói 15s, Thôi miên 30s, Khiên 75s, QCKK gồng 4s rồi hồi 6 phút)
- Bang hội kiểu Dũng Phạm, chỉnh trên Panel > Bang hội > Cài đặt bang hội: Giu-ma Khiêu chiến Boss hiện thông tin (thời gian, thưởng top 1-5 / 6-10 / 11+, người đánh cuối, ngày mở cửa) rồi Miễn phí gọi Gấu Tướng Cướp có giới hạn giờ (hết giờ bỏ đi không thưởng), lượt miễn phí mỗi ngày; điểm danh và capsule nâng cấp bang chỉnh được. Sửa: trước đánh chết Gấu Tướng Cướp không ai nhận capsule (máu đã về 0 nên bỏ qua đoạn thưởng); boss gọi ra trùng id quái sẵn có trong khu; bot trong khu làm lỗi khi gọi boss; sát thương của đệ giờ tính cho sư phụ
- Boss bang hội làm lại như bản chính thức: Giu-ma Đầu Bò > Khiêu chiến Boss gọi boss thật, mỗi lần một boss (Fide Đại Ca 30tr / Siêu bọ hung 60tr / Ma bư 250tr), 3 lần/ngày, giá 100/300/500 ngọc, chỉ bang chủ gọi, 30 phút hết giờ boss bỏ đi; góc màn hình hiện "Hạ Boss Bang Hội [lần thứ N] thời gian" + máu boss + top 5 sát thương; hạ boss: capsule bang theo hạng, +1000 điểm bang mỗi người đánh, rơi cải trang boss (Fide/Xên/Mabư nhí) và đồ đặc biệt; mọi số chỉnh ở Panel > Bang hội > Cài đặt bang hội. Gấu Tướng Cướp trên map giữ như cũ.
- Boss bang hội: 4 lần/ngày, lần 1 miễn phí rồi 100/300/500 ngọc; cải trang boss rơi có hạn sử dụng (mặc định 3 ngày, chỉnh ở panel); bỏ bảng máu boss + top sát thương (chỉ giữ dòng "Hạ Boss Bang Hội [lần thứ N] thời gian"); panel thêm/bớt được số lần boss.
- Lãnh địa Bang Hội như Dũng Phạm: bỏ Cửa hàng bang hội ở Giu-ma Đầu Bò; thêm Dr. Brief (đổi tên viết tắt, nâng cấp bang) và NPC Panchy: cửa hàng Biểu tượng (cờ / khăn / giỏ / ba lô... trả Capsule Bang của mình) + Bùa bang 1 giờ (Da Trâu cấp 1, Mạnh Mẽ cấp 2, Trí Tuệ cấp 3), Rương bang hội chung (cất / lấy đồ giao dịch được, bang chủ mở thêm ô 100 ngọc + 1000 Capsule Bang, chỉnh ở panel).
- Lãnh địa Bang Hội: NPC đặt đúng chỗ như Dũng Phạm (Giu-ma 437, Dr. Brief trên bục 913, Rương đồ 655 và Panchy 745 ở nền dưới), Panchy dùng hình gốc (part 787-789, avatar 7188); Quy Lão bỏ nút Quà Trung Thu hiện nhầm (mã sự kiện 6 sau khi đánh lại là Nâng cấp Sao Pha Lê 10).
- Lãnh địa Bang Hội (map 153) không tải được NPC / người chơi: mẫu NPC 112 Panchy mới thêm nhưng client vẫn dùng danh sách mẫu NPC cũ (thiếu 112). Tăng vsMap 17 để client tải lại mẫu NPC.
- Lãnh địa Bang Hội: Panchy theo bản gốc (Cửa hàng Biểu tượng bang / Cửa hàng Bùa bang / Mở rộng rương bang hội / OK). Rương bang chuyển sang NPC Rương đồ ở map 153 (Rương bang hội / Cất biểu tượng) và chỉ chứa biểu tượng bang.
- Rương đồ ở Lãnh địa Bang Hội mở giao diện rương đồ thường như bản gốc (Đã dùng x/y ô, cất / lấy từ hành trang hoặc đồ đang đeo), nội dung là rương bang hội chỉ chứa biểu tượng bang; bỏ giao diện rương phụ và menu lấy / cất.
- Rương đồ bang hội như bản gốc: không cất đồ vào được; mua biểu tượng ở Panchy thì biểu tượng vào thẳng rương, bấm trong rương là đeo lên (biểu tượng bang đang đeo đổi chỗ về rương, đồ đeo lưng khác về hành trang).
- Rương bang hội: số ô lúc đầu về 0 như bản gốc (vẫn +1 ô mỗi cấp bang từ cấp 3 theo Dr. Brief, cộng ô mua ở Panchy). Khoá panel đổi thành boxStart để bản lưu cũ 5 ô không còn tác dụng.
- Giu-ma Đầu Bò > Khiêu chiến Boss: lời thoại và nút như bản gốc (thời gian 30 phút, top 5 / top 10 / top 11 trở lên / đánh cuối, ngày mở cửa; nút Miễn phí / giá ngọc lần kế tiếp).
- Chọn biểu tượng bang (lập bang / đổi biểu tượng): bỏ các món sau Gậy phép (Gậy thần chết, Cánh dơi, Kiếm phát sáng, Búa Mjolnir, Búa Stormbreaker, Dao răng cưa, Cờ Hoa Đồng, Cờ Hoa sen); server chỉ nhận biểu tượng có trong bảng chọn.
- Sao pha lê ánh kim (ước Rồng thần siêu cấp số 8): thêm dòng Không giao dịch và Ký gửi ngọc như bản gốc (ký gửi được ở cửa hàng ký gửi, không giao dịch trực tiếp).
- Panel: gộp 47 trang thành 16 mục ở menu (Hệ thống, Nhật ký, Người chơi, Bot, Web & nạp, Vật phẩm, Cửa hàng, Ngoại hình, Bản đồ & quái, Sự kiện, Boss, Database...); vào mục có hàng thẻ trên cùng để chuyển giữa các trang trong mục. Đường dẫn cũ, ghim và tìm nhanh vẫn dùng được.
- Panel: giao diện riêng cho ứng dụng Android (mở từ APK NRO Panel hoặc thêm ?app vào địa chỉ): thanh ứng dụng có nút quay lại / tải lại / sáng tối, trang chủ là lưới các mục lớn kèm trạng thái máy chủ và ô tìm, thẻ con cuộn ngang, thanh dưới Trang chủ / Người chơi / Tìm / Sự kiện / Hệ thống, nút Đổi máy chủ. Trình duyệt thường không đổi.
- Thêm ứng dụng Android NRO Panel (tools/panel-app): WebView mở panel máy chủ với giao diện riêng, màn nhập địa chỉ máy chủ, nút quay lại, chọn tệp tải lên; build.sh đóng gói bằng Android SDK.
- Panel: ứng dụng Android có giao diện riêng (data/panel/app.html, mở ở /app): thanh dưới 5 mục, máy chủ, người chơi, boss, sự kiện, thông báo/quà, giftcode, nhật ký, bảo trì; bỏ chế độ app cũ trong panel web; APK bản 2 mở /app.
- Ứng dụng Android NRO Panel viết lại thành app gốc (Java, không WebView): gọi thẳng API panel, tìm máy chủ trong mạng Wi-Fi, đủ Máy chủ / Người chơi / Boss / Sự kiện / Thông báo / Giftcode / Nhật ký / Bảo trì; bỏ trang /app (app.html) trên máy chủ.
- Ứng dụng Android NRO Panel 4.0: giao diện kiểu app quản trị máy chủ (bảng màu mới, viền mảnh, Tổng quan có ô chỉ số và biểu đồ trực tiếp người online / RAM / CPU, chấm trạng thái, khung xương khi tải, thanh thông báo, nhật ký tô màu lỗi, màn đăng nhập mới).
- Ứng dụng Android NRO Panel 5.0: thêm nhóm Người chơi & bot giống panel web: tài khoản, trung tâm bot (giao việc, quyền chung / riêng, tạo, lỗi), AI huấn luyện bot, bảng xếp hạng, bang hội và cài đặt bang, đệ tử (chỉ số, kỹ năng), ai đang có vật phẩm; Người chơi có bộ lọc đầy đủ, sửa chỉ số, nhiệm vụ, đổi tên, xoá nhân vật, gửi đồ kèm chỉ số.
- Ứng dụng Android NRO Panel 6.0: thêm nhóm Hệ thống & dữ liệu và Web & nạp tiền giống panel web: nhật ký thao tác, cấu hình, kiểm tra dữ liệu, lệnh admin, sao lưu GitHub, database (sửa / thêm / xoá dòng, xuất SQL / CSV), truy vấn SQL, diễn đàn, duyệt nạp web, X3 / payOS, lịch sử nạp thẻ, tải file log.
- Ứng dụng Android NRO Panel 7.0: thêm nhóm Nội dung game giống panel web: vật phẩm và chỉ số, hộp quà, cửa hàng, ký gửi, đập đồ, danh hiệu, thẻ radar / aura, hiệu ứng, đeo lưng & thú cưỡi, có khung xem trước hoạt ảnh trên nhân vật.
- Ứng dụng Android NRO Panel 8.0: thêm nhóm Thế giới giống panel web: bản đồ & NPC (xem bản đồ thật, chọn toạ độ), quái & rơi đồ, sửa boss, thưởng boss, Ngọc Rồng Sao Đen, đua top sự kiện, cửa hàng sự kiện, mùa VIP Tori Bot, nhiệm vụ KOL.
- Ứng dụng Android NRO Panel 9.0: giao diện riêng màu cam (sân khấu xem trước kiểu cảnh game), Sân khấu boss (boss diễn từng chiêu lên mộc nhân, trang Sửa boss cũng diễn được), danh hiệu Nước anh bao / Thánh ở dơ: báo rõ máy chủ thiếu hiệu ứng 216 / 229 (không có ảnh và dữ liệu nên không hiện cả trong game), cập nhật ngay trong app (máy chủ phát bản mới ở /app/panel.apk).
- Ứng dụng Android NRO Panel 10.0: bỏ Sân khấu boss (cả phần diễn chiêu ở trang Sửa boss).
- Ứng dụng Android NRO Panel 11.0 + máy chủ: AI thầy, một model cài trên máy (Ollama / LM Studio) đọc kinh nghiệm bot tự học rồi dạy lại: chọn việc, chọn map, thứ tự chiêu đánh, lối lên đồ, chat thế giới bằng lời tự nhiên. Model tắt thì bot chơi như cũ.
- Termux: cập nhật (nro → 5 → 3) không còn lỗi "local changes ... data/update_data/part" (file server tự ghi lại mỗi lần bật, giờ bỏ trước khi tải bản mới).
- Ứng dụng Android NRO Panel 12.0 + máy chủ: chọn model AI thầy ngay trong app (xem RAM máy chủ, model đã cài, tải model mới có tiến độ); server tự bật Ollama; Termux có mục A cài AI chạy bằng RAM điện thoại.
- Ứng dụng Android NRO Panel 13.0 + máy chủ: AI thầy luôn tắt khi mới cài; bật phải qua cảnh báo (RAM, model, mức nặng), đồng ý mới tự cài Ollama + model hợp RAM; máy dưới 1,4 GB RAM trống không cho bật. Termux mục A cũng hỏi trước khi cài.
- Ứng dụng Android NRO Panel 14.0: AI thầy chọn model là lưu luôn, nút Thử lưu ô nhập trước khi thử (trước đó thử model cũ, báo "model not found"); máy chủ báo rõ khi chưa tải model.
- Ứng dụng Android NRO Panel 15.0 + máy chủ: lịch sử AI thầy (dạy bot, chat, lỗi, cài model, bật / tắt; lọc theo loại, giữ 30 ngày), thông báo về điện thoại có bật / tắt riêng, ô Bật AI / Chat AI có hiệu lực ngay.
- Máy chủ: AI thầy không còn lỗi "Huấn luyện: Read timed out" trên máy yếu: nhận trả lời từng phần (chờ tới 15 phút khi model còn viết), số liệu gửi model gọn hơn, giới hạn độ dài trả lời, đang dạy thì bot chat câu mẫu.
- Ứng dụng Android NRO Panel 15.1: sửa văng app trên Android 14 khi bật Thông báo AI thầy (thiếu quyền ACCESS_NETWORK_STATE cho việc chạy nền cần mạng); app văng thì lần mở sau hiện lỗi và chép sẵn để gửi.
- Máy chủ: AI thầy với model nhỏ (qwen 1.5b trên điện thoại): ép trả đúng khuôn JSON (schema), cứu JSON bị cắt giữa chừng (lỗi EOFException ... $.maps), model không khuyên gì thì giữ lời khuyên cũ; chat chờ tới 2 phút (lỗi "quá 0 phút").
- Máy chủ: AI thầy hỏi model theo từng bậc sức mạnh (model nhỏ trả lời gọn, không lẫn bậc), chấm điểm việc chủ yếu theo số liệu thật của bot (model chỉ chỉnh thêm), chỉ nhận map bot đã đi ở bậc đó (bỏ map model bịa), bỏ lời khuyên rỗng / chép lại đề. Đã thử với Ollama + qwen2.5:1.5b thật: cài, bật, Thử, dạy, chat đều chạy.
- Máy chủ: AI thầy trên điện thoại yếu không còn lỗi "model trả lời quá 15 phút": model chỉ viết ngắn (đủ cho 1 bậc), mỗi bậc chờ tối đa 8 phút; model chậm / lỗi thì bậc đó và các bậc sau dạy theo số liệu thật, bot vẫn học (lịch sử ghi rõ).
- Tạo lại khóa ký noxbyte (khóa cũ bị mất): chứng chỉ mới trong tools/codesign/noxbyte-codesign.cer, máy chủ kiểm tra theo vân tay mới; jar ký bằng khóa cũ không chạy với bản này nữa.
- Máy chủ: chat AI hết nói linh tinh: bot tự nói dùng câu mẫu đúng boss / map thật, AI chỉ viết khi trả lời người chơi thật (đề rõ hơn, có ví dụ, cấm bịa boss / map). Lời dạy bot ghi rõ từ số liệu ("ưu tiên Luyện tập, NRSD; tránh PK; nên đi ..."), model không phải viết câu giải thích nên dạy nhanh hơn.
- Máy chủ + Termux: nâng model AI thầy lên qwen3 4b instruct (máy còn trống từ 3,9 GB RAM) và qwen3 1.7b (từ 2,5 GB): thử với đề của game, chat đúng ý 5/5 (qwen2.5 1.5b sai 3/5), chấm việc đúng (bản cũ chấm PK +3 dù bot chết nhiều); tắt chế độ "nghĩ dài" của qwen3 cho nhanh. Đổi model: app → AI huấn luyện bot → Chọn model → bấm model mới để tải.
- Ứng dụng Android NRO Panel 15.2: ô "Lưu mật khẩu" khi đăng nhập (mã hoá bằng kho khoá Android, gắn với máy chủ + tài khoản; Android 6 trở lên), chữ gợi ý model đổi sang qwen3 4b. Ký bằng khóa noxbyte mới nên phải gỡ app cũ rồi cài lại.
- Máy chủ: bot biết dọn hành trang: túi còn dưới 5 ô thì vứt đồ linh tinh (đồ sự kiện đã hết trước, rồi món rẻ nhất), giữ ngọc rồng, đá nâng cấp, sao pha lê, thỏi vàng, hộp quà, đồ nhiệm vụ / chế tạo, nguyên liệu sự kiện đang chạy. Bot chơi sự kiện: đủ nguyên liệu nhặt được thì tự đổi quà như người chơi (chỉ công thức đổi bằng nguyên liệu + vàng, không tiêu ngọc / hồng ngọc).
- Máy chủ: bot hết kẹt nhiệm vụ "Sử dụng tiềm năng" (3.0): chỉ số ưu tiên chạm trần / không đủ tiềm năng thì cộng chỉ số khác, bot đã cộng chỉ số từ trước thì cho qua (trước đây bot sức mạnh cao kẹt mãi ở map tân thủ). Bot tới "Nhiệm vụ bang hội đầu tiên" mà không có bang để xin thì tự lập bang ngay (trước chờ 10 - 30 phút, khởi động lại máy chủ lại chờ từ đầu). Thử 9 bot: 25 phút từ nhiệm vụ 3 lên 14 - 17.
- Máy chủ: bot chấm điểm đúng việc thực làm (đi PK / NRSD không được thì tính là Luyện tập; bị bot khác rủ PK thì tính lượt PK), kẹt nhiệm vụ tính từ lần cuối có tiến triển (đang đánh dần thì không bị coi là kẹt), bước 3.1 nhặt em bé (78) trước các món khác.
- Máy chủ: bot đánh quái chọn chiêu như người chơi: chỉ chiêu đánh đã hồi và đủ KI; quái sắp chết thì dùng chiêu ít tốn KI đủ kết liễu, còn lại theo AI thầy hoặc chiêu mạnh nhất (trước đây chọn ngẫu nhiên cả chiêu không đánh được quái).
- Máy chủ: AI thầy gộp lời khuyên theo bậc và từng mục (dạy bậc mới không xoá bậc cũ, khởi động lại vẫn còn); xem cả map tốt và map kém; rủi ro tính theo lần chết mỗi giờ ("chưa đủ dữ liệu" khi ít lượt) và không trừ điểm chết 2 lần; map vừa nên đi vừa nên tránh thì bỏ; số liệu không đổi thì không hỏi lại model; tắt AI thầy thì bot chỉ theo số liệu game.
- Máy chủ: chat AI tra boss đang sống thật (tên, map, khu) trước khi đáp; nút "Thử" báo lỗi khi model trả lời rỗng.
- Máy chủ: bot săn đệ thành công (lượt bắt đầu khi chưa có đệ, kết thúc đã có đệ) được cộng điểm và đếm riêng theo bậc (bảng bot_brain_goal); AI thầy thấy "X/Y lượt săn được đệ".
- Máy chủ: ghi số liệu chiêu của bot theo hành tinh và loại mục tiêu (quái / boss): số lần dùng, sát thương thực theo % sức đánh, KI tốn, thời gian hạ 1 mục tiêu (bảng bot_skill_stat). AI thầy đọc số liệu chiêu đủ 20 lần; model không khuyên chiêu thì xếp chiêu theo sát thương đo được.
- Ứng dụng NRO Panel 15.3 + máy chủ: AI thầy có chế độ "Tạm dừng cập nhật" (không hỏi model, bot vẫn dùng lời khuyên cũ), tách với tắt AI thầy (bot chỉ theo số liệu game).
- Máy chủ: bot không còn bỏ mất lượt chết sớm: lượt dưới 1 phút có chết được cộng dồn tới đủ 1 phút rồi mới chấm (cả chọn map lẫn chọn việc); lượt ngắn không chết vẫn bỏ (đổi việc, bị dịch chuyển, thoát game). Ca thử: map 9 lần chết sớm nay -5,3 điểm, xếp dưới map an toàn 4,8 điểm (trước đây 8,3 và xếp trên).
- Máy chủ: AI thầy hỏi lại model khi đổi model / địa chỉ hoặc điểm, số lượt map thay đổi (trước đây dùng lại câu trả lời cũ); model lỗi thì giữ map nên đi / nên tránh cũ còn được số liệu ủng hộ, bỏ map đã đảo chiều và ghi lý do (trước đây lỗi model xoá hết); bậc không có lượt gần đây gửi "chưa đủ dữ liệu" kèm số phút quan sát thay vì "chết 0 lần".
- Máy chủ: bot đánh quái đang hồi chiêu / hết KI thì chờ thay vì bấm chiêu không đánh được; số liệu chiêu đếm riêng số lần chọn và số lần ra đòn; bước 3.1 nhặt em bé (78) trước cả đùi gà và đồ nhiệm vụ khác.
- Máy chủ: bot đi đúng khu: chọn trong mọi khu còn chỗ của map đích (trước đây rút ngẫu nhiên 1 khu, trúng khu đầy là sang map khác); việc cần đúng map (nhiệm vụ, đại hội võ thuật, đứng tại map) thì map đầy là chờ khu, không vào nhầm map; đi nhiệm vụ chỉ báo tới nơi khi đúng map.
- Máy chủ: bot sang khu / map mới thì bỏ quái mục tiêu ở khu cũ, tìm quái ngay tại khu đang đứng.
- Máy chủ: AI thầy xét mọi bậc đủ lượt (bậc chưa dạy trước, rồi bậc chờ lâu nhất), tối đa 4 lần hỏi model thật mỗi vòng, bậc dùng lại câu trả lời cũ không tính (trước đây chỉ xét 4 bậc nhiều lượt nhất, bậc ít lượt không bao giờ được dạy). Thứ tự chiêu dự phòng xếp theo sát thương mỗi lần chọn (lần không ra đòn tính 0), AI thấy cả sát thương mỗi lần chọn và mỗi lần ra đòn.
- Máy chủ: bot làm nhiệm vụ chờ khu đầy vẫn giữ tên việc "Làm nhiệm vụ" nên lượt sau tự thử lại khi khu có chỗ (trước đây đổi tên việc làm bot không bao giờ quay lại nhiệm vụ).
- Máy chủ: bot đánh boss chỉ chọn trong chiêu đánh đã hồi (cả 2 đồng hồ hồi chiêu) và đủ KI, AI thầy và nhánh ngẫu nhiên đều chọn trong danh sách này; không có chiêu dùng được thì bỏ lượt đánh. Ca thử AI ưu tiên chiêu 20 KI khi còn 10 KI: chọn sai 0/10.000 (trước đây khoảng 8.700).
- Máy chủ: bot bị điều đi săn đệ / bị rủ PK / dẫn đi nhiệm vụ thì chốt lượt việc cũ, mở lượt việc mới (trước đây vàng kiếm lúc săn đệ cộng cho luyện tập); săn đệ thành công được đếm cả khi lượt dưới 1 phút.
- Máy chủ: AI thầy chỉ cập nhật 1 danh sách map thì lời mới thắng, bỏ map trùng ở danh sách cũ (map vừa khuyên đi không còn bị -9, nạp lại vẫn +6); khoá bộ nhớ đệm gồm số liệu chiêu theo hành tinh / quái / boss (đánh boss kém đi thì hỏi lại model, số lần chọn tăng dần thì không).
- Máy chủ: Học lại xoá cả lượt ngắn đang cộng dồn, lượt mở trước lúc học lại không được ghi về sau.
- Máy chủ: bot cộng tiềm năng +1 khi không đủ cho +10 như người chơi (trước đây chỉ +10: bot 40 nghìn sức mạnh giữ 10 nghìn tiềm năng mà sức đánh gốc vẫn 15, đánh quái rất chậm). Thử 9 phút: gohan99 cộng hết tiềm năng và qua bước 6.0 đang kẹt; kinhdauvan2k6 tăng khoảng 60 nghìn sức mạnh (trước khoảng 6 nghìn).
- Máy chủ: bot dưới 50 nghìn ngọc vẫn làm nhiệm vụ chính trước khi nhiệm vụ đó còn làm được, nhiệm vụ hằng ngày làm lúc nhiệm vụ chính phải chờ (trước đây bot mới luôn thiếu ngọc nên kẹt ở nhiệm vụ hằng ngày).
- Bot ở bước 17.1 (đại hội võ thuật) luôn thử đăng ký đúng giờ, không còn lệch pha với nhịp nghỉ khi kẹt; đang mở đăng ký thì bỏ việc tự chọn để đi đăng ký.
- Bot bán hàng qua chat (BotShop): chat khu (gọi tên / "shop" / đang nói dở, chỉ người hỏi thấy), tin riêng và thế giới hiểu món, số lượng, trả giá, chốt, huỷ; nhớ từng cặp bot - người chơi 5 phút; báo giá theo kho thật, giá sàn bớt tối đa 3%; số trơn thì hỏi lại đơn vị; "chốt" giữ hàng 90 giây cho đúng khách (2 khách tranh món cuối chỉ 1 người giữ được), bot đứng yên khi đang giữ hàng; câu trả lời cũ bị bỏ khi khách nhắn câu mới.
- Cửa sổ giao dịch với tài khoản bot: có đơn đã chốt thì chỉ đặt đúng món, đúng số lượng khi khách đặt đúng tổng tiền (thiếu / dư thì báo và huỷ phiên, kho đổi thì huỷ đơn); khách đặt cả đồ lẫn vàng thì hỏi lại; đã hẹn thì không từ chối ngẫu nhiên; chỉ cảm ơn sau khi giao dịch thành công. Trước đây bot tự chọn 1 món khác cùng tổng tiền.
- Tin riêng gửi tài khoản bot không còn lỗi (bot không có phiên kết nối), bot trả lời được.
- Bot nói thật mình là bot khi bị hỏi; không rao bán món không có trong túi, kênh thế giới chỉ 1 bot đang có hàng đáp câu hỏi mua, không đáp "mình có nè" khi không có hàng.
- Giá bot theo trung vị tin ký gửi của người chơi (bỏ tin của bot) thay vì tin rẻ nhất; săn đồ ký gửi theo lãi dự kiến sau phí; không đem món chỉ ký gửi bằng ngọc lên chợ bằng thỏi; chỉ rao "vừa ký gửi" khi chợ đã nhận tin.
- Sổ buôn bán của tài khoản bot (BotShopLog, bảng bot_shop_stat): theo nhóm A / B và kênh khu / riêng / thế giới ghi hội thoại, báo giá, giữ hàng, đơn xong, huỷ theo lý do (khách huỷ, thiếu / dư tiền, hết hàng, hết hạn giữ, đặt sai món...), doanh thu, giá vốn bình quân từ hàng thu mua, lãi, phản hồi p95, tin công khai / đơn; ký gửi ghi phí đăng và thỏi thực nhận. Panel: API bot/shop, app 15.4 thêm tab Buôn bán.
- Thử nghiệm A/B: khi bật AI chat, bot id lẻ là nhóm B - luật không hiểu hoặc chỉ hỏi lại thì model đọc câu ra JSON ý định, Java dựng lại câu chuẩn rồi tự kiểm tra kho / giá; model viết lại lời đáp chỉ được dùng khi giữ đủ mọi con số, đơn vị, khu. Tắt AI thì mọi bot là nhóm A.
- Đang giữ hàng mà bot bị điều sang chỗ khác thì nhắn riêng khách 1 lần để hẹn lại; hết 90 giây giữ hàng thì ghi huỷ "hết hạn giữ".
- Lọc chửi bậy tin riêng (Functions.isSpam) chặn gần hết câu tiếng Việt có dấu: `c*c`, `đ*t`, `d*t`, `bu*i` bị hiểu là biểu thức chính quy (khớp chữ "c", "t" đứng riêng) và `\b` không coi chữ có dấu là chữ, nên "còn ngọc 7 sao không", "chốt" đều bị nuốt. Nay dấu `*` và dấu chấm tên miền được hiểu đúng ký tự, bật UNICODE_CHARACTER_CLASS; chửi bậy và tên miền vẫn bị chặn. Phát hiện khi thử tin riêng qua client nói đúng giao thức game.
- Shop bot: luật hiểu số viết bằng chữ khi có đơn vị đi sau ("ba cục sáu sao", "một viên"), "nr6s", "cặp" = 2 viên, đơn vị "cục" / "hột"; giá viết bằng chữ ("hai trăm mười củ") thì nhóm B cho model đọc. Câu model viết lại phải giữ đúng bộ số của câu gốc (không thêm số lạ như "222.3 triệu"), câu hỏi lại không có số thì giữ nguyên. Phát hiện qua A/B với model thật trên 100 hội thoại.
- Nhóm B: tách answerB - luật không hiểu hoặc chỉ hỏi lại thì model đọc câu, model không hiểu nữa thì đáp tán gẫu.
- Shop bot: "thôi để mai mua", "để sau", "để mai lấy" được hiểu là khách huỷ (A/B lần 2 với model thật: cả 2 nhóm chốt 85/85 đơn, 0 sai đơn; chỉ còn sót các câu huỷ kiểu này).
- Ký gửi Siêu thị: luật chợ và tiền dùng chung cho NPC và bot (ConsignShopService.eventMarket / moneyFor / consignable). King Furry: 7 mã bán bằng thỏi (901, 1365, 1369, 1370, 1373, 1374, 1376), 9 mã bằng ngọc (702-708, 1366, 1377); món có dòng 87 chỉ bán bằng ngọc; dòng 30 (không giao dịch) vẫn ký gửi được nếu bán bằng ngọc hoặc là món King Furry cho phép. Luật giao dịch tay giữ riêng (BotTrade.tradeable).
- Phân trang ký gửi: trước đây lấy cả hai đầu mút (21 tin / trang, lặp 1 tin ở ranh giới), đếm trang bỏ tin của người xem nhưng hiển thị lại gồm, chỉ số kiểu byte bị tràn từ trang 7. Nay đếm và hiển thị chung một danh sách (giữ cờ "của tôi"), 20 tin / trang, trang ngoài khoảng không gửi; áp dụng cả lúc mở cửa hàng và khi đổi trang.
- Phí hiển thị: bỏ hàm StartupItemToTop (2 thỏi) không ai gọi, phí đẩy tin thật là 5 ngọc xanh (menu UP_TOP_ITEM); lời hướng dẫn NPC ký gửi nói đúng: phí đăng 1 thỏi, nhận tiền trừ 10%, đẩy tin 5 ngọc.
- KiGui trả kết quả (record Posted: tin vừa mở hoặc lý do từ chối). Bot chỉ rao khi chợ trả về tin, lần bị từ chối ghi vào sổ kèm lý do.
- Bot ký gửi: tự chọn King Furry hay cửa hàng thường và loại tiền theo món; không đem phần hàng đang giữ cho khách qua chat; món bán bằng ngọc chỉ đăng khi người chơi đã treo cùng món (trung vị giá ngọc), không tự đoán; lô mua ở chợ ghi giá vốn theo thỏi, giá đăng không dưới mức hoà vốn sau 10% phí rút và 1 thỏi phí đăng; nhận tiền chỉ ghi khi tin đã thực sự rời chợ; sổ ghi riêng thỏi và ngọc, lãi sau phí theo lô rõ giá vốn.
- Bot tra tin đang treo qua chat: "Bí 7s ở đâu" -> chợ, tab, cả lô, loại tiền; hỏi lẻ -> tìm lô đúng số lượng hoặc nói rõ tin bán cả lô; "giữ hộ" -> tin công khai ai mua trước nhận trước; "tìm không thấy" -> tra lại, đã bán thì nói đã bán.
- Bot ký gửi như người chơi: chỉ đăng tin, mua và nhận tiền khi đứng ở Siêu thị (map 84; bot chưa vào được map này thì giữ cách cũ). Có tin đã bán chờ nhận tiền hoặc tới lượt đăng / mua thì lúc rảnh bot ra Siêu thị, đứng cạnh King Furry hoặc NPC ký gửi thường tuỳ hàng của mình.
- Hạn mức toàn server để chừa chỗ cho người chơi: mỗi món tối đa 3 tin của bot, tổng tối đa 30 tin của bot.
- Sổ chợ: giá vốn lô mua ở chợ, lúc đăng tin và các lô đã bán được lưu vào bot_shop_stat (qua khởi động lại; phần đã dùng hết được xoá khỏi bảng, xoá + ghi trong 1 giao dịch). Panel thêm: số lô bán trong 24 giờ, thời gian bán trung vị (tính tới lúc bot nhận tiền), số tin đã bán chờ nhận tiền, món khách hỏi lúc hết hàng (mỗi người đếm 1 lần); khi mua ở chợ bot ưu tiên món nhiều người hỏi.
- Sửa: lượt đăng / mua đầu tiên của bot được hẹn cả khi bot chưa ở Siêu thị (trước đó hẹn sau bước "chưa ở chợ thì bỏ qua" nên bot không bao giờ thấy có việc ở chợ để đi).
- Bot chỉ ra Siêu thị khi làm được việc: có tin đã bán chờ nhận tiền, hoặc tới lượt đăng và có thỏi phí đăng + món đăng được, hoặc tới lượt mua và đủ sức mạnh / thỏi / chỗ trống.
- Ký gửi đổi tiền: tin vàng người mua trả bằng vàng trong ví, người bán nhận vàng vào ví; tin ngọc người mua phải trả ngọc xanh, người bán nhận ngọc hồng. Phí đăng 1 ngọc mỗi tin (trừ ngọc hồng trước, hết thì ngọc xanh, không đủ thì không cho đăng). Khi nhận tiền chợ giữ 5%. Bỏ phí và giá theo thỏi vàng.
- Dot143Migration (chạy 1 lần, mốc 'ky_gui_vang_vi'): tin vàng cũ đang tính theo thỏi được đổi sang vàng theo 37 triệu / thỏi, tối đa 2 tỷ (tin trên 54 thỏi bị cắt về 2 tỷ).
- Bot chợ: giá, giá hoà vốn (tính cả 5%), ngân sách mua và sổ lãi lỗ đổi sang đơn vị vàng / ngọc hồng; bot cần 1 ngọc để đăng. Bước ghé Siêu thị được đặt trước nhánh làm nhiệm vụ (trước đó bot đang làm nhiệm vụ không bao giờ tới bước này).
