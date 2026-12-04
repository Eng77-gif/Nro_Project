# Chữ ký số "noxbyte" (Code Signing)

`20.jar` được ký bằng chữ ký số riêng **noxbyte** (thay chữ ký "Việt" cũ từ 04/12/2026).
- Chứng chỉ: CN=noxbyte, O=noxbyte, C=VN, RSA 3072, SHA-256, hạn 10 năm (đến 01/12/2036).
- File công khai: `noxbyte-codesign.cer` (ai cũng xem được, dùng để kiểm tra chữ ký).
- Vân tay SHA-256: `C6:A6:CA:59:8C:2B:AB:9F:75:59:B1:7C:00:E7:8D:FF:AB:55:E6:60:76:30:69:8D:FB:79:3C:69:52:CC:BC:6A`

## Kiểm tra jar có đúng chữ ký noxbyte không
```
jarsigner -verify -verbose -certs 20.jar
```
Thấy dòng `jar verified.` và `CN=noxbyte` là đúng. Nếu ai sửa file trong jar thì kiểm tra sẽ báo lỗi và server không chạy.

## Tự ký lại sau khi build
Cần file khóa riêng `noxbyte-codesign.p12` và mật khẩu (**không có trong git**):
- Windows: `tools\codesign\sign_jar.bat 20.jar noxbyte-codesign.p12`
- Linux / VPS: `sh tools/codesign/sign_jar.sh 20.jar noxbyte-codesign.p12`

Giữ kín `noxbyte-codesign.p12` và mật khẩu: ai có 2 thứ này là ký được dưới tên noxbyte. Đừng đưa lên git, nhóm chat hay VPS người khác.

## Chữ ký viết bằng Bill Cipher
Bảng mã Bill Cipher (Gravity Falls) và chữ ký NOXBYTE vẽ lại: `bill_cipher_noxbyte.svg` / `.png` (N O X B Y T E).
