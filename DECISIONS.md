# Quyết định kỹ thuật

> Từ v1.0.1, Ghim ứng dụng thay dịch vụ Trợ năng. Phần mô tả Trợ năng dưới đây ghi lại hành vi của v1.0.0. Phiên Trợ năng đang chạy từ bản cũ bị hủy khi nâng cấp. Lịch sử và kết quả đã hoàn thành vẫn dùng được.


- Để bảo toàn Cài đặt, cuộc gọi và thao tác khẩn cấp, cho phép ứng dụng hệ thống và trình quay số mặc định. Một số app giải trí cài sẵn như YouTube có ngoại lệ. Gói ứng dụng không nhận diện được thì bỏ qua. Home và Recent Apps vẫn do Android quản lý.
- Trợ năng chỉ bật sự kiện typeWindowStateChanged và chỉ đọc packageName trong phiên. Không lấy cây giao diện, ảnh chụp, phím hoặc cử chỉ. Không lưu gói ứng dụng. Truy vấn launcher cung cấp khả năng nhận diện gói đủ dùng mà không yêu cầu QUERY_ALL_PACKAGES.
- Báo giờ không chính xác để tránh quyền báo thức đặc biệt. Doze hoặc MIUI/HyperOS có thể trì hoãn thông báo và giới hạn hoạt động nền.
- Thông báo hoàn thành dùng âm của kênh. Âm báo trong app chỉ dùng khi không thể gửi thông báo, tránh phát hai lần. Định danh thông báo dùng ID phiên hoặc ngày. Nếu tiến trình bị dừng đúng giữa ghi dữ liệu và gửi thông báo, ưu tiên giữ kết quả và tránh báo trùng.
- Ngày hoàn thành dùng múi giờ thiết bị lúc xử lý hết phiên. Phút lưu vào ngày hết hạn, kể cả khi xác nhận sau nửa đêm.
