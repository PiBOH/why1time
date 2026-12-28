# Why1Time — Hướng dẫn người dùng

Ghi màn hình và âm thanh được bảo vệ trên Android 12+ bằng Magisk.

## Bắt đầu nhanh

1. Tải `Why1Time-installer-v*.zip` từ Releases và giải nén trên PC.
2. Trên điện thoại bật Developer options và USB debugging, rồi nối điện thoại với PC.
3. Magisk 31.1 trở lên: mở Magisk, tab Superuser, nhấn + và bật Shell. Magisk cũ: chấp nhận yêu cầu root.
4. Chạy `install-why1time.cmd` (Windows) hoặc `install-why1time.sh` (Linux/macOS).
5. Sau khi khởi động lại, mở Why1Time và kiểm tra helper đã kết nối.

## Ứng dụng hoạt động thế nào

| Phần | Làm gì | Quyền |
|---|---|---|
| Ứng dụng Why1Time | Bảng điều khiển, cài đặt, lưu tệp | Ứng dụng thường, không root |
| Helper | Ghi màn hình và âm thanh | Người dùng hệ thống (UID 1000) |
| Mô-đun Magisk | Chạy helper khi khởi động | root vài giây |

Luồng:

1. Helper chờ cử chỉ hoặc lệnh từ ứng dụng.
2. Ứng dụng mở bảng kính.
3. Chọn Screenshot, Video hoặc Audio.
4. Helper tạo màn hình ảo an toàn và/hoặc ghi âm.
5. Ứng dụng lưu tệp vào MediaStore.

Stop, tắt màn hình hoặc đóng ứng dụng: helper dừng ghi và giải phóng mọi thứ. Ứng dụng không có internet, không quảng cáo và không bao giờ gọi `su`. Nó nói chuyện với helper qua socket cục bộ, và helper chỉ chấp nhận ứng dụng đã cài.

## Root hoạt động thế nào

1. Bạn mở khóa bootloader: việc này xóa toàn bộ dữ liệu điện thoại.
2. Bạn cài Magisk bằng cách vá boot image.
3. Bạn cài mô-đun Why1Time (qua trình cài hoặc ứng dụng Magisk).
4. Mỗi lần khởi động, `service.sh` chạy dưới quyền root, khởi động helper bằng `su 1000 -c ...` rồi kết thúc.
5. Helper kiểm tra nó là UID 1000 và từ chối mọi UID khác.

Không tiến trình root nào ở lại. Magisk là systemless: phân vùng hệ thống không đổi và chính sách SELinux không bị chạm vào.

## Chức năng

### Ghi

| Chức năng | Làm gì | Tệp |
|---|---|---|
| Screenshot | PNG độ phân giải đầy đủ, cả cửa sổ `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 30 fps, chất lượng Native/75 %/50 %, kèm âm thanh nếu có | `Movies/Why1Time` |
| Audio | M4A (AAC), chỉ âm thanh | `Music/Why1Time` |

### Nguồn âm thanh

| Nguồn | Ghi gì |
|---|---|
| Tự động (mặc định) | Tự chọn giữa hệ thống, cuộc gọi/VoIP và micro |
| Hệ thống (media) | Video, tin nhắn thoại, nhạc |
| Cuộc gọi và VoIP | Cuộc gọi điện thoại và WhatsApp/VoIP |
| Micro | Micro của điện thoại |

Âm thanh hệ thống và cuộc gọi vẫn ghi được khi âm lượng media 0; âm lượng không đổi.

### Mở bảng điều khiển

| Cách | Dùng |
|---|---|
| Nhấn giữ Recents | Giữ nút vuông 0,4 giây. Chạm ngắn mở Recents. Chỉ điều hướng 3 nút. |
| Bong bóng nổi | Bật trong cài đặt rồi chạm. Kéo đi đâu cũng được. Cho điều hướng cử chỉ. |
| Ô Quick Settings | Thêm ô Why1Time. Mở bảng, hoặc ứng dụng nếu dịch vụ tắt. |
| Hiện lớp phủ | Nút trong ứng dụng. Cần bật dịch vụ Accessibility. |

### Bảng và ứng dụng

| Mục | Làm gì |
|---|---|
| Bảng kính | Screenshot, Video, Audio, Dừng tất cả, Đóng; trạng thái hiện khi đang ghi |
| Ứng dụng — trạng thái | Helper kết nối và phiên bản, Accessibility bật/tắt, nút Accessibility và Hiện lớp phủ |
| Ghi nhanh | Cùng các nút Screenshot, Video và Audio |
| Cài đặt | Nguồn âm thanh, chất lượng video, bong bóng nổi |
| Bản ghi gần đây và Info | Danh sách tệp gần đây; phiên bản ứng dụng/helper, giấy phép Unlicense, không theo dõi |

Tên tệp `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Nhật ký helper ở `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Ưu điểm

- Ghi cửa sổ `FLAG_SECURE`, ví dụ ảnh và video view-once của WhatsApp.
- Ghi âm hệ thống và cuộc gọi/VoIP kể cả khi âm lượng 0.
- Không quyền internet, không quảng cáo, không telemetry.
- Ứng dụng không có root; root chỉ dùng khi khởi động để chạy helper.
- Gỡ Magisk dễ: không thay đổi phân vùng hệ thống.

## Nhược điểm và giới hạn

- Cần Android 12+, bootloader đã mở khóa và Magisk.
- Mở khóa bootloader xóa dữ liệu và có thể làm hỏng Play Integrity (ngân hàng, thanh toán).
- Nội dung DRM (Netflix và tương tự) vẫn đen.
- Màn hình tĩnh = một khung video; không hỗ trợ xoay khi đang ghi.
- Một số kiểm tra trên điện thoại Magisk thật vẫn đang mở: khởi động mô-đun, WhatsApp view-once, cuộc gọi thật, âm thanh VoIP, loa khi gọi.

## Rủi ro

- root cho toàn quyền điều khiển điện thoại: mô-đun hoặc ứng dụng độc hại có thể đọc và sửa mọi thứ.
- Bootloader mở = điện thoại kém an toàn khi mất hoặc cho mượn.
- Cấp Shell cho ADB cho mọi PC được phép USB debugging quyền root.
- Bản ghi không được mã hóa và có thể chứa dữ liệu nhạy cảm.
- Bootloader mở có thể khiến ứng dụng ngân hàng và cập nhật OTA từ chối hoạt động.

## Hoàn tác

1. Chạy `uninstall-why1time.cmd` (Windows) hoặc `uninstall-why1time.sh` (Linux/macOS) khi điện thoại kết nối.
2. Hoặc: xóa mô-đun Why1Time trong Magisk, tắt "Why1Time overlay" trong Accessibility và gỡ ứng dụng.
3. Khởi động lại điện thoại: helper dừng và mô-đun biến mất.
4. Gỡ Magisk: khôi phục boot image gốc (bản sao lưu Magisk hoặc firmware) rồi khởi động lại.
5. Bootloader vẫn mở; khóa lại sẽ xóa dữ liệu lần nữa.

Tệp ghi còn ở `Pictures/Why1Time`, `Movies/Why1Time` và `Music/Why1Time`. Mô-đun chỉ nằm ở `/data/adb/modules/why1time` (và `modules_update` trước khi khởi động lại).

## Nếu có lỗi

- `Magisk was not found` → cài Magisk trên điện thoại đã mở khóa bootloader.
- `Root access was denied` → cho phép Shell trong Magisk (Superuser, +).
- `Helper chưa kết nối` → kiểm tra mô-đun Why1Time bật trong Magisk rồi khởi động lại.
- Video hoặc ảnh chụp màn hình đen → nội dung DRM.
- Cài đặt thất bại → đọc `[ERROR]` và `[SOLUTION]` rồi làm theo các bước.

## Bước tiếp theo

Mở ứng dụng Why1Time và kiểm tra phía trên có dòng "Helper đã kết nối".
