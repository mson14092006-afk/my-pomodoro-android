# My Pomodoro 1.1

## Đã triển khai

- Mốc 10p, 30p, 60p. Mốc 15p hoặc 45p đã lưu chuyển về 30p trên màn hình chính. Lịch sử phiên cũ được giữ.
- Trang chính chỉ hiện số phút trên thanh tiến độ. Khi chạm ô lịch, chỉ hiện số phút của ô.
- Trợ năng và toàn màn hình thay Screen Pinning. Có thông báo cục bộ và adaptive icon. Room schema giữ nguyên.

## Kiểm thử cần chạy trên Android

| Trường hợp | Kết quả kỳ vọng |
| --- | --- |
| Bắt đầu 30p khi chưa bật Trợ năng | Có hướng dẫn bật dịch vụ |
| Bấm Home, Recent rồi mở Facebook, TikTok hoặc YouTube | Hệ thống cho điều hướng. App gây xao nhãng đã nhận diện sẽ đưa đồng hồ lên lại trong giới hạn Android |
| Tắt màn hình rồi mở lại | Đồng hồ trừ đúng thời gian theo elapsedRealtime |
| Hết giờ khi màn hình tắt | Ngừng chuyển hướng ngay tại hạn. Thông báo có thể được giao trễ |
| Cuộc gọi hoặc chức năng khẩn cấp | Có thể thao tác qua giao diện hệ thống |
| Thu hồi Trợ năng, dịch vụ bị dừng hoặc khởi động lại | Phiên đang chạy bị hủy khi đối chiếu và không cộng phút |
| Từ chối quyền thông báo | Đồng hồ chạy bình thường |
| Nhấn + nhiều lần, qua nửa đêm hoặc đổi múi giờ | Chỉ ghi một phiên theo ngày hoàn thành của thiết bị |
| Đạt 60 phút hoặc tăng chuỗi | Chỉ một thông báo mục tiêu cho lần vượt ngưỡng |
| Cài đè APK | Lịch sử Room giữ lại khi chữ ký trùng |

Đã kiểm thử tự động các quy tắc thời gian, chuỗi, tổng tháng và tương thích lựa chọn cũ. APK instrumentation được biên dịch. Hiện ADB chưa thấy thiết bị và WSL không cấp quyền KVM, nên các tình huống trên chưa chạy trên Android thật hoặc máy ảo.

## Kết quả build

- Build thành công APK debug và APK instrumentation. 6 unit test đạt.
- APK debug đã xác minh chữ ký. applicationId: `com.mypomodoro`. versionCode: 2.
- Merged Manifest và APK chỉ yêu cầu POST_NOTIFICATIONS và quyền nội bộ loại signature do thư viện AndroidX khai báo. Dịch vụ yêu cầu Android giữ quyền BIND_ACCESSIBILITY_SERVICE để bind. Không có INTERNET.
- Kiểm tra cập nhật trên điện thoại vẫn đang chờ xác minh.
