# Yêu cầu My Pomodoro 1.1

> Từ v1.0.1, Ghim ứng dụng thay dịch vụ Trợ năng. Phần mô tả Trợ năng dưới đây ghi lại hành vi của v1.0.0. Phiên Trợ năng đang chạy từ bản cũ bị hủy khi nâng cấp. Lịch sử và kết quả đã hoàn thành vẫn dùng được.


- Android 14 trở lên, Kotlin, Compose Material 3, Room và DataStore. Hoạt động offline.
- Ba mốc 10p, 30p, 60p. Mặc định 30p. Trang chính và chi tiết ô lịch chỉ hiện số phút. Thanh tiến độ vẫn theo mục tiêu 60 phút.
- Phiên tập trung dùng toàn màn hình và Trợ năng để đưa người dùng trở về đồng hồ khi phát hiện ứng dụng gây xao nhãng. Bắt đầu phiên sau khi dịch vụ đã kết nối. Tự dừng tại hạn, khi mất dịch vụ hoặc khi phát hiện khởi động lại. Người dùng luôn có thể vào Cài đặt để thu hồi quyền.
- Dùng elapsedRealtime và mốc hết hạn. Tiếp tục tính thời gian khi màn hình tắt. Giữ kết quả chưa xác nhận. Chỉ cộng khi bấm **+** và chỉ cộng một lần mỗi phiên.
- Báo hoàn thành bằng thông báo cục bộ và âm báo. Thông báo mục tiêu và chuỗi được gộp tại lần đạt ngưỡng 60 phút của ngày. Từ chối thông báo vẫn dùng được đồng hồ.
- Giữ applicationId, Room schema và lịch sử bản cũ. Dùng biểu tượng adaptive xanh sage, có resource monochrome.
