# Săn Mã Pro (Android)

Ứng dụng Android độc lập, giao diện tối cam theo mẫu tham khảo, không có đăng nhập, Device ID hay License.

## Chức năng trong bản 1.0
- Tab Săn mã: chọn các loại voucher cần theo dõi, bật/tắt lọc theo % giảm.
- Tab Deal giá: nhập giá mục tiêu và biên độ chênh lệch.
- Hẹn giờ bắt đầu và đồng hồ đếm ngược; có nút Bắt đầu/Dừng.
- Không yêu cầu ID kích hoạt.

## Giới hạn cần biết
Đây là bản nền giao diện + bộ hẹn giờ. Chưa kết nối API chính thức của Shopee nên không tự lấy voucher, không đọc giá trực tiếp, không tự áp mã và không tự đặt hàng. Người dùng mở Shopee để kiểm tra thủ công. Muốn thêm đồng bộ dữ liệu cần API/ủy quyền phù hợp của Shopee.

## Build APK
1. Mở thư mục `SanMaPro` bằng Android Studio (Hedgehog trở lên).
2. Chờ Gradle Sync hoàn tất và cài Android SDK 35 nếu được yêu cầu.
3. Chọn Build > Build Bundle(s) / APK(s) > Build APK(s).
4. APK debug thường nằm tại `app/build/outputs/apk/debug/app-debug.apk`.

Package: `vn.sanmapro.app`
Min SDK: Android 6.0 (API 23), tương thích Android 11 trên Redmi K20 Pro.


## Tạo APK tự động bằng GitHub (không cần máy tính)
1. Tạo một repository GitHub mới và tải toàn bộ nội dung thư mục dự án này lên (giữ nguyên thư mục `.github/workflows`).
2. Mở tab **Actions** của repository.
3. Chọn workflow **Build SanMaPro APK** rồi bấm **Run workflow** (hoặc đợi lần push đầu tiên chạy).
4. Khi workflow hoàn tất, mở lần chạy đó, kéo xuống **Artifacts** và tải `SanMaPro-debug-apk`.
5. Giải nén tệp tải về trên điện thoại; bên trong có `app-debug.apk`. Mở APK để cài đặt.

Workflow dùng Gradle 8.7, Java 17 và Android SDK 35. Đây là APK debug để cài thử, chưa phải bản phát hành đã ký để đưa lên cửa hàng.
