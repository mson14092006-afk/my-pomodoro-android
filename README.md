# My Pomodoro

Ứng dụng Android 14 trở lên với hai chế độ tập trung và thiền. Mỗi phút tập trung được 1 XP, mỗi phút thiền được 2 XP. Lưu đủ 60 phút trong ngày để giữ chuỗi.

## Xem giao diện

[Chọn màn hình trên Chrome](https://mson14092006-afk.github.io/my-pomodoro-android/) hoặc mở trực tiếp [Danh hiệu](docs/danh-hieu.png) và [Chuỗi](docs/chuoi.png).

| Tập trung | Thiền | Danh hiệu | Chuỗi |
| --- | --- | --- | --- |
| ![Tập trung](docs/tap-trung.png) | ![Thiền](docs/thien.png) | ![Danh hiệu](docs/danh-hieu.png) | ![Chuỗi](docs/chuoi.png) |

## Download APK

**[Tải My-Pomodoro.apk](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest/download/My-Pomodoro.apk)** [Xem Releases](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest)

Trên Android 14 trở lên, mở link, tải APK và mở tệp để cài. Nếu Android hỏi, cho phép trình duyệt hoặc trình quản lý tệp đang dùng cài ứng dụng từ nguồn này.

Từ v1.1.1, chọn **Thiền** để nghe nhạc nhẹ mà không cần ghim ứng dụng. Với chế độ **Tập trung**, làm theo các bước dưới đây.

1. Bật **Ghim ứng dụng** trong Cài đặt Android.
2. Mở My Pomodoro, bấm **Bắt đầu** và xác nhận hộp thoại ghim. Cho phép thông báo nếu muốn nhận báo hết giờ.
3. Để cập nhật, cài đè APK có cùng chữ ký. Nếu Android báo chữ ký khác, giữ ứng dụng đang cài để bảo toàn lịch sử.

Android giữ thao tác bỏ ghim. Bỏ ghim trước hạn sẽ hủy phiên. Cách cài APK kiểm thử bằng ADB có trong [RELEASE.md](RELEASE.md#kiểm-thử-bằng-adb).

## Build

Dùng JDK 17, Android SDK 35, Build Tools 35.0.0 và Gradle Wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

Xem [RELEASE.md](RELEASE.md) để phát hành APK, cấu hình Secrets và sao lưu khóa ký.
