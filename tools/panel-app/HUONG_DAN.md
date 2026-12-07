# NRO Panel cho Android

Ứng dụng quản trị máy chủ NRO viết riêng cho Android (Java, giao diện tự vẽ, không dùng WebView).
Ứng dụng gọi thẳng API JSON của panel trên máy chủ game (`/api/...`, mặc định cổng 8088).

Kết nối:
- Điện thoại và máy chủ cùng mạng Wi-Fi: bấm **Tìm trong mạng Wi-Fi**. App dò cổng 8088 trong dải mạng /24 của điện thoại.
- Hoặc nhập địa chỉ, ví dụ `192.168.1.10` (tự thêm cổng 8088) hoặc `160.191.243.165:8088`.
- Đăng nhập bằng tài khoản panel (panel.user / panel.pass trong Config.properties). Phiên được nhớ 12 giờ.

Các mục:
- Máy chủ: tình trạng, thao tác nhanh, tài nguyên, top, người online.
- Người chơi: tìm, lọc (trạng thái, người / bot, hành tinh, sắp xếp), chi tiết, cộng tiền, gửi đồ (kèm chỉ số thêm), dịch chuyển, kick, khoá, admin, xoá đồ, sửa chỉ số gốc, nhiệm vụ, đổi tên, xoá nhân vật.
- Boss: đang có mặt / nghỉ, cho rời bản đồ, hồi sinh, xoá, gọi boss.
- Sự kiện: bật / tắt / tự động, hẹn ngày, chốt top.
- Thêm / Người chơi & bot: tài khoản, trung tâm bot (danh sách, giao việc, quyền chung / riêng, tạo, lỗi), AI huấn luyện bot, bảng xếp hạng, bang hội (thành viên, chức vụ, cài đặt bang), đệ tử (chỉ số, kỹ năng), ai đang có vật phẩm.
- Thêm / Hệ thống & dữ liệu: nhật ký thao tác panel, cấu hình (Config.properties), kiểm tra dữ liệu, lệnh admin, sao lưu GitHub, database (xem / sửa / thêm / xoá dòng, xuất SQL / CSV), truy vấn SQL chỉ đọc.
- Thêm / Web & nạp tiền: diễn đàn & hỗ trợ, duyệt nạp qua web, khuyến mãi X3 và payOS, lịch sử nạp thẻ.
- Thêm / Nội dung game: vật phẩm (sửa chỉ số), hộp quà (sửa, thử mở 1000 lần), cửa hàng, ký gửi, đập đồ (tỉ lệ, mô phỏng), danh hiệu, thẻ radar và aura, hiệu ứng (xem hoạt ảnh), đeo lưng & thú cưỡi (xem trước trên nhân vật).
- Thêm / Thế giới: bản đồ (xem bản đồ thật, bấm chọn toạ độ, đặt / gỡ NPC), quái (hoạt ảnh, nơi xuất hiện) và tỉ lệ rơi đồ, sửa boss (chỉ số, kỹ năng, trang phục, gọi thử), thưởng boss (mô phỏng), Ngọc Rồng Sao Đen, đua top sự kiện, cửa hàng sự kiện, mùa VIP Tori Bot, nhiệm vụ KOL.
- Thêm / Vận hành: thông báo và quà, giftcode, nhật ký console (tải file log), nhật ký chat, bảo trì, đổi máy chủ.

Các mục còn lại dùng trên panel web. Giao diện theo sáng / tối của điện thoại.

Cập nhật: mỗi lần mở, app hỏi máy chủ đang kết nối có bản mới không (`/app/panel.json`, file trong `data/panel/app/`). Có thì hiện hộp **Cập nhật**: app tải `panel.apk` và cài đè, giữ nguyên dữ liệu. Lần đầu điện thoại hỏi cho phép NRO Panel cài ứng dụng: bật lên rồi bấm Cập nhật lại. Kiểm tra tay ở Thêm / Ứng dụng / Cập nhật ứng dụng. Muốn đưa bản mới cho mọi máy: cập nhật máy chủ (`nro` → 5 → 3) là xong.

AI thầy (Thêm / Người chơi & bot / AI huấn luyện bot): dùng một model ngôn ngữ cài trên chính máy chủ (không gửi dữ liệu ra ngoài). Cứ vài phút (mặc định 15), máy chủ gửi cho model các số liệu bot đã tự học: điểm từng việc theo bậc sức mạnh, số lần chết, map tốt nhất, danh sách chiêu đánh. Model trả về lời khuyên cho từng bậc: việc nên làm nhiều hay ít, map nên đi / nên tránh, thứ tự chiêu đánh, tỉ lệ lối lên đồ (sức đánh / trâu / cân bằng). Bot cộng lời khuyên vào phần tự học, không bỏ phần tự học. Nếu bật **Bot chat bằng AI**, model viết lại câu chat thế giới và câu đáp người chơi (tối đa 90 ký tự, bỏ link). Model tắt hoặc lỗi thì bot chơi và chat bằng câu mẫu như cũ.

AI thầy luôn tắt khi mới cài (VPS, máy tính hay Termux). Tích **Bật AI thầy** sẽ hiện cảnh báo: RAM máy chủ, model sẽ dùng (chọn theo RAM trống: qwen2.5 0.5b / 1.5b / 3b) và mức tốn RAM, CPU. Bấm **Đồng ý, cài** thì máy chủ mới tự cài Ollama nếu chưa có (Termux: `pkg install ollama`; Linux / VPS: bộ cài ollama.com, cần root, log ở `ollama_install.log`), tải model rồi bật. Máy còn dưới 1,4 GB RAM trống thì không cho bật.

Ô **Bật AI thầy** (tắt có hiệu lực ngay) và **Bot chat bằng AI** đổi là lưu luôn. **Lịch sử AI thầy** ghi mọi việc AI làm: mỗi lần dạy bot (dạy mấy bậc, lời khuyên), câu chat AI viết, lỗi, cài / tải model, bật / tắt; bấm Xem tất cả để lọc theo loại, máy chủ giữ 30 ngày. Tích **Thông báo về điện thoại** thì app tự hỏi máy chủ mỗi 15 phút (kể cả khi đóng app) và báo khi AI dạy bot, lỗi, cài model, bật / tắt (chat không báo vì quá nhiều). Phiên đăng nhập hết hạn (12 giờ) thì thông báo dừng tới khi mở app đăng nhập lại.

Model chạy bằng RAM của máy chủ, riêng với RAM của server game (Đổi RAM không ảnh hưởng):
- Điện thoại chạy Termux: gõ `nro`, chọn **A** (AI cho bot). Script cài Ollama (`pkg install ollama`), bật lên và cho tải model hợp RAM (0.5b: ~1 GB trống, 1.5b: máy 6 GB, 3b: máy 8 GB).
- Máy tính / VPS: cài Ollama từ ollama.com.
- Trong app: bật AI thầy, bấm **Chọn model**. Bảng hiện RAM máy chủ, các model đã cài (bấm để chọn) và model gợi ý kèm nhãn Vừa máy / Nặng (bấm để tải, tải xong tự dùng). Bấm **Lưu**, **Thử**, rồi **Dạy ngay**.
- Địa chỉ là máy này mà Ollama chưa chạy thì server tự bật `ollama serve` (log ở `ollama.log`).
- LM Studio hoặc llama.cpp: dùng địa chỉ kết thúc bằng `/v1`, ví dụ `http://127.0.0.1:1234/v1` (không tải model qua app được).

Trang Tổng quan đo số người online, % RAM và tải CPU mỗi 5 giây khi đang mở, vẽ biểu đồ 10 phút gần nhất (máy chủ không lưu lịch sử, đóng app là mất).

## Đóng gói

```
bash build.sh <khoá.p12> <mật khẩu> [thư mục ra]
```

Cần JDK và Android SDK (build-tools, platforms/android-34), không cần Gradle. Bản d8 trong build-tools 34 bị lỗi khi chạy với JDK 21: dùng d8 mới hơn (build-tools 35 trở lên, hoặc r8 mới) đặt trong PATH / build-tools. Không đưa khoá lên repo. Bản phát hành: chép APK thành `data/panel/app/panel.apk` và sửa `versionCode` / `versionName` trong `data/panel/app/panel.json` cho khớp AndroidManifest.xml.
Bản sau phải ký cùng khoá thì mới cài đè lên bản cũ được.
