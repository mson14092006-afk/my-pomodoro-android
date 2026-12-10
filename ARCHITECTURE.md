# Kiến trúc

> Từ v1.0.1, Ghim ứng dụng thay dịch vụ Trợ năng. Phần mô tả Trợ năng dưới đây ghi lại hành vi của v1.0.0. Phiên Trợ năng đang chạy từ bản cũ bị hủy khi nâng cấp. Lịch sử và kết quả đã hoàn thành vẫn dùng được.


- Compose và ViewModel dùng dữ liệu từ Room và DataStore. Room tổng hợp phút theo ngày. Domain tính chuỗi, tổng tháng và thời gian còn lại.
- FocusTimer dùng mốc elapsedRealtime và BOOT_COUNT. DataStore lưu loại phiên, hạn và kết quả. Phiên đang ghim từ bản cũ được hủy khi khôi phục. Kết quả đã hoàn thành của bản cũ vẫn có thể xác nhận.
- Accessibility Service nhận sự kiện đổi trạng thái cửa sổ và chỉ xét package trong phiên còn hạn. Phiên phục hồi sau khi tiến trình được tạo lại nếu dịch vụ kết nối và cùng lần khởi động máy. Dịch vụ ngắt thì xóa hiệu lực chuyển hướng ngay.
- Activity hiển thị toàn màn hình trong phiên. Thanh hệ thống có thể hiện lại bằng thao tác vuốt. Dịch vụ chỉ đưa Activity lên trước, giới hạn tần suất và không tương tác với giao diện app khác.
- AlarmManager đánh thức theo lịch không chính xác. Mỗi sự kiện chuyển hướng đều kiểm hạn elapsedRealtime độc lập với alarm.
- NotificationManager gửi thông báo cục bộ qua hai kênh. Kết quả DataStore đã hoàn thành là dấu mốc chống phát lại thông báo hoàn thành. Room khóa trùng UUID, tổng vượt ngưỡng theo lần insert thành công quyết định thông báo mục tiêu.
