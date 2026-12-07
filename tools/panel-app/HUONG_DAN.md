# NRO Panel cho Android

Ứng dụng mở panel quản trị của máy chủ trong WebView. Panel nhận ra ứng dụng qua user agent
`NROPanelApp` và dùng giao diện riêng cho điện thoại.

Giao diện có:
- thanh ứng dụng với nút quay lại;
- trang chủ dạng lưới mục lớn;
- thẻ con cuộn ngang;
- thanh dưới: Trang chủ, Người chơi, Tìm, Sự kiện, Hệ thống.

Xem thử trên trình duyệt: thêm `?app` vào địa chỉ panel.

Lần đầu mở ứng dụng, nhập địa chỉ panel, ví dụ `160.191.243.165:8088`. Muốn đổi máy chủ:
Trang chủ > Đổi máy chủ. Nếu không kết nối được, ứng dụng tự quay về màn nhập địa chỉ.

## Đóng gói

```
bash build.sh <khoá.p12> <mật khẩu> [thư mục ra]
```

Cần JDK và Android SDK (build-tools, platforms/android-34), không cần Gradle. Bản d8 trong build-tools 34 bị lỗi khi chạy với JDK 21: dùng d8 mới hơn (build-tools 35 trở lên, hoặc r8 mới) đặt trong PATH / build-tools. Không đưa khoá và file APK lên repo.
Bản sau phải ký cùng khoá thì mới cài đè lên bản cũ được.
