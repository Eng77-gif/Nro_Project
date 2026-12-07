# Chạy server trên điện thoại (Termux)

Server là Java 21 thuần, không cần root, chạy được Android 7 đến 14. Điện thoại nên có từ 4 GB RAM và còn khoảng 3 GB bộ nhớ trống (server tải về khoảng 1 GB).

## Cài (một dòng)
1. Cài **Termux** từ F-Droid hoặc GitHub (bản trên Google Play đã cũ, không cài được gói).
2. Mở Termux, dán:
```
curl -sL https://raw.githubusercontent.com/Eng77-gif/Nro_Project/main/termux_install.sh | bash
```
Script tự: cài git, Java 21, MariaDB → tải server từ GitHub về `~/nro_server` → tạo database, nạp dữ liệu, tạo user database `nro` / `nro123`, sửa `Config.properties` → tạo lệnh `nro` → bật server và in IP để kết nối.

## Dùng hằng ngày: gõ `nro`
Menu bấm 1 phím (không cần Enter), trạng thái tự làm mới mỗi 15 giây. Trên cùng là khung **Trạng thái** (đang chạy / đã tắt, thời gian chạy, RAM, MariaDB, chạy ngầm) và **Kết nối** (IP game, wifi, panel, mật khẩu panel); khung tự co theo bề rộng màn hình.
```
SERVER     1 Bật server      2 Tắt server
           3 Khởi động lại   4 Xem log
DỮ LIỆU    5 Cập nhật        6 Sao lưu
           7 Khôi phục       G GitHub
HỆ THỐNG   8 Đổi RAM         9 Mật khẩu panel
           L Hết lag         N Chạy ngầm
           0 Thoát (server vẫn chạy nền)
```
Nút không dùng được lúc đó (vd Bật khi server đang chạy) hiện mờ.
Mật khẩu panel (tài khoản `admin`) tạo sẵn và hiện ngay trên menu. Gõ thẳng cũng được: `nro start`, `nro stop`, `nro restart`, `nro log`, `nro update`, `nro backup`, `nro restore`, `nro ram`, `nro pass`, `nro ip`.

## Dữ liệu qua GitHub (phím G)
Database mã hoá bằng mật khẩu chung (`backup.key`), lưu ở `sql/team2026.sql.enc` trên GitHub; server tự đẩy sau mỗi lần bảo trì.
- **1** đặt mật khẩu (mọi máy dùng cùng mật khẩu), **2** đẩy ngay, **3** tải từ GitHub và nạp đè máy này, **4** lưu token GitHub để máy này đẩy được.
- Máy mới: cài như trên, bấm **G** → 1 nhập mật khẩu → 3.

## Chạy ngầm không cần cửa sổ nổi (phím N, làm 1 lần)
Android 11+ (không cần root, không cần máy tính): menu `nro` bấm **N** (hoặc `nro ngam`).
1. Cài đặt > Tuỳ chọn nhà phát triển > **Gỡ lỗi không dây**: Bật (phải đang nối wifi).
2. Bấm **Ghép nối thiết bị bằng mã ghép nối**, nhập cổng + mã 6 số vào Termux (chỉ lúc này cần chia đôi màn hình, vì bảng mã tự đóng khi rời Cài đặt).
3. Termux tự nối ADB vào chính máy rồi: tắt đóng băng app nền, tắt giới hạn tiến trình con (Android 12+ hay giết server), bỏ tối ưu pin, cho Termux chạy nền.
4. Khởi động lại điện thoại 1 lần, rồi tắt Gỡ lỗi không dây. Cài đặt vẫn giữ, từ đó ẩn Termux / mở game server vẫn chạy.

Android 10 trở xuống không cần bước này (chỉ cần wakelock + Pin: Không hạn chế).

## AI cho bot (phím A)
Mặc định AI luôn tắt. Menu `nro` bấm **A** (hoặc `nro ai`): script xem RAM trống, chọn model hợp (qwen2.5 0.5b / 1.5b / 3b), hiện cảnh báo máy có thể lag, nóng, tốn pin; bấm **y** mới cài Ollama (`pkg install ollama`) và tải model. Dưới 1,4 GB RAM trống thì không cho cài. Model chạy bằng RAM của điện thoại, riêng với RAM server (phím 8). Sau đó vào app NRO Panel: AI huấn luyện bot → AI thầy → Chọn model → Lưu. Server tự bật Ollama khi cần. Máy ít RAM: Android có thể tắt Ollama khi thiếu bộ nhớ, bot vẫn chơi bình thường bằng phần tự học.

## Tự chạy khi bật máy
Cài thêm app **Termux:Boot** (F-Droid), mở nó 1 lần. Script đã tự đăng ký, bật máy là server tự chạy.

## Lưu ý
- **Chơi trên chính điện thoại chạy server bị lag, không qua map được:** Android tạm dừng Termux khi mở game (menu `nro` báo "Android đang tạm dừng server"). Bấm **L** trong menu xem cách sửa: bật wakelock, pin Termux "Không hạn chế", Tuỳ chọn nhà phát triển tắt "Tạm ngưng thực thi ứng dụng trong bộ nhớ đệm", hoặc chia đôi màn hình Termux + game.
- Trong cài đặt Android, tắt **tối ưu pin** cho Termux, nếu không máy có thể tự tắt server khi để lâu.
- Chơi ngay trên điện thoại chạy server: dùng client bản `127.0.0.1:14445` (APK sửa IP bằng `tools/client-db249/mod_apk.py ... 127.0.0.1 14445 ...`). Termux tự đặt `server.ip=127.0.0.1`.
- Cùng wifi: client vào IP điện thoại (`nro ip`), cổng 14445; panel `http://IP:8088`.
- Ngoài mạng: điện thoại thường không có IP công khai, cần mở cổng trên router hoặc dùng Cloudflare Tunnel.
- Không có mạng / muốn chép tay: chép thư mục `nro_server` vào Download rồi chạy `bash /sdcard/Download/nro_server/run_termux.sh` (cần `termux-setup-storage` trước).
