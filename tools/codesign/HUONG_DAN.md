# Chữ ký số "noxbyte" (Code Signing)

`20.jar` được ký bằng chữ ký số riêng **noxbyte** (thay chữ ký "Việt" cũ từ 04/12/2026).
- Chứng chỉ: CN=noxbyte, O=noxbyte, C=VN, RSA 3072, SHA-256, hạn 10 năm (đến 05/12/2036).
- File công khai: `noxbyte-codesign.cer` (ai cũng xem được, dùng để kiểm tra chữ ký).
- Vân tay SHA-256: `E5:A1:5F:37:F3:08:89:5C:CE:57:84:B4:AA:62:35:2B:5B:1E:95:5F:09:A3:32:E8:A9:32:2E:DD:73:16:8D:41`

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
