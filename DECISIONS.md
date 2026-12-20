# Quyết định kỹ thuật
## Tập trung và thiền

- Tập trung giữ mốc 10, 30, 60 phút và hỏi xác nhận trước khi ghim ứng dụng. Thiền không cần ghim, có các mốc 5, 10, 15, 30, 60 phút. Nhạc thiền phát lặp ngoại tuyến qua dịch vụ mediaPlayback.
- Nút Lưu phiên ghi một lần theo ID. Mỗi phút tập trung được 1 XP, mỗi phút thiền được 2 XP. Chuỗi dùng tổng phút thực của cả hai chế độ, đạt từ 60 phút mỗi ngày.
- Cấp bắt đầu từ 1 và tăng sau mỗi 100 XP. Có 20 danh hiệu. Mốc đầu gần nhau để người mới sớm lên hạng, mốc cuối giữ ở cấp 100.
  - Tân Thủ (1), Tập Sự (2), Môn Sinh (3), Đệ Tử (5).
  - Thiền Sinh (7), Hành Giả (10), Tu Sĩ (13), Tu Sĩ Tinh Anh (16).
  - Hộ Vệ (20), Hộ Pháp (24), Đại Hộ Pháp (29), Trưởng Lão (35).
  - Thiền Sư (42), Đại Thiền Sư (50), Tông Sư (58), Đại Tông Sư (66).
  - Chưởng Môn (74), Tổ Sư (82), Thiền Thánh (91), Huyền Thoại (100).
- Room v2 thêm cột meditation mặc định 0, tính lịch sử v1 như tập trung. DataStore đánh dấu thiền riêng để không nhầm phiên Trợ năng cũ với phiên thiền.


> Từ v1.0.1, Ghim ứng dụng thay dịch vụ Trợ năng. Phần mô tả Trợ năng dưới đây ghi lại hành vi của v1.0.0. Phiên Trợ năng đang chạy từ bản cũ bị hủy khi nâng cấp. Lịch sử và kết quả đã hoàn thành vẫn dùng được.


- Để bảo toàn Cài đặt, cuộc gọi và thao tác khẩn cấp, cho phép ứng dụng hệ thống và trình quay số mặc định. Một số app giải trí cài sẵn như YouTube có ngoại lệ. Gói ứng dụng không nhận diện được thì bỏ qua. Home và Recent Apps vẫn do Android quản lý.
- Trợ năng chỉ bật sự kiện typeWindowStateChanged và chỉ đọc packageName trong phiên. Không lấy cây giao diện, ảnh chụp, phím hoặc cử chỉ. Không lưu gói ứng dụng. Truy vấn launcher cung cấp khả năng nhận diện gói đủ dùng mà không yêu cầu QUERY_ALL_PACKAGES.
- Báo giờ không chính xác để tránh quyền báo thức đặc biệt. Doze hoặc MIUI/HyperOS có thể trì hoãn thông báo và giới hạn hoạt động nền.
- Thông báo hoàn thành dùng âm của kênh. Âm báo trong app chỉ dùng khi không thể gửi thông báo, tránh phát hai lần. Định danh thông báo dùng ID phiên hoặc ngày. Nếu tiến trình bị dừng đúng giữa ghi dữ liệu và gửi thông báo, ưu tiên giữ kết quả và tránh báo trùng.
- Ngày hoàn thành dùng múi giờ thiết bị lúc xử lý hết phiên. Phút lưu vào ngày hết hạn, kể cả khi xác nhận sau nửa đêm.
