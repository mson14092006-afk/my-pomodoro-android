# My Pomodoro

Ứng dụng tập trung offline cho Android 14 trở lên. Chọn 10p, 30p hoặc 60p và xem lịch sử theo tháng.

## Download APK

**[Tải My-Pomodoro.apk](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest/download/My-Pomodoro.apk)** · [Xem Releases](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest)

Trên Android 14 trở lên, mở link, tải APK và mở tệp để cài. Nếu Android hỏi, cho phép trình duyệt hoặc trình quản lý tệp đang dùng cài ứng dụng từ nguồn này.

1. Bấm **Bắt đầu khóa** rồi bật **My Pomodoro** trong Cài đặt Trợ năng. Nếu Android hiện hạn chế cho APK cài ngoài, xem tùy chọn **Cho phép cài đặt bị hạn chế** trong Thông tin ứng dụng của My Pomodoro.
2. Quay lại app và cho phép thông báo nếu muốn nhận báo hết giờ. Bạn có thể đổi quyền trong **Thông tin ứng dụng → Thông báo**.
3. Để cập nhật, tải APK mới nhất và cài đè. Giữ ứng dụng đang cài nếu Android báo chữ ký khác để bảo toàn dữ liệu. Bản phân phối này dùng cùng chứng chỉ với APK debug trước đây của workspace.

Bạn có thể tắt My Pomodoro trong Cài đặt Trợ năng để thoát phiên. Cài đặt, cuộc gọi và các giao diện hệ thống vẫn có thể truy cập. Android hoặc phần mềm của hãng có thể hạn chế việc đưa đồng hồ lên trước hoặc trì hoãn thông báo khi máy ngủ.

## Build

Dùng JDK 17, Android SDK 35, Build Tools 35.0.0 và Gradle Wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

Xem [RELEASE.md](RELEASE.md) để phát hành APK, cấu hình Secrets và sao lưu khóa ký.
