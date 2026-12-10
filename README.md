# My Pomodoro

Ứng dụng tập trung offline cho Android 14 trở lên. Chọn 10p, 30p hoặc 60p và xem lịch sử theo tháng.

## Download APK

**[Tải My-Pomodoro.apk](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest/download/My-Pomodoro.apk)** · [Xem Releases](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest)

Trên Android 14 trở lên, mở link, tải APK và mở tệp để cài. Nếu Android hỏi, cho phép trình duyệt hoặc trình quản lý tệp đang dùng cài ứng dụng từ nguồn này.

Tải v1.0.1 trở lên để dùng Ghim ứng dụng. Bản v1.0.0 dùng Trợ năng.

1. Bật **Ghim ứng dụng** trong Cài đặt Android.
2. Mở My Pomodoro, bấm **Bắt đầu khóa** và xác nhận hộp thoại ghim. Cho phép thông báo nếu muốn nhận báo hết giờ.
3. Để cập nhật, cài đè APK có cùng chữ ký. Nếu Android báo chữ ký khác, giữ ứng dụng đang cài để bảo toàn lịch sử.

Android giữ thao tác bỏ ghim. Bỏ ghim trước hạn sẽ hủy phiên. Cách cài APK kiểm thử bằng ADB có trong [RELEASE.md](RELEASE.md#kiểm-thử-bằng-adb).

## Build

Dùng JDK 17, Android SDK 35, Build Tools 35.0.0 và Gradle Wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

Xem [RELEASE.md](RELEASE.md) để phát hành APK, cấu hình Secrets và sao lưu khóa ký.
