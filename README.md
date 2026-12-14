# Săn Mã Pro

## Trạng thái tích hợp hiện tại
- Giữ nguyên giao diện ứng dụng và bảng nổi hiện có.
- Accessibility Service chỉ đọc nội dung hiển thị trong ứng dụng Shopee.
- Các dòng có dấu hiệu là voucher được lưu vào `SharedPreferences` (`observed_vouchers`).
- Tab **Voucher đã lưu** hiển thị cả lựa chọn thủ công và nội dung voucher nhận diện được.
- Có lưu thời điểm quét gần nhất và trạng thái phát hiện popup voucher.

## Giới hạn an toàn của bản này
Đây là bước nhận diện quan sát. Ứng dụng chưa tự nhấn lưu voucher, chưa tự áp mã, chưa gạt xu và chưa đặt hàng. Những thao tác làm phát sinh đơn hàng hoặc thanh toán cần có xác nhận rõ ràng của người dùng.

## Xây dựng
Mở thư mục dự án bằng Android Studio và build module `app`. Cần Android SDK phù hợp với `compileSdk 35`.
