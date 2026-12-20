# My Pomodoro

Ứng dụng Android 14 trở lên với hai chế độ tập trung và thiền. Mỗi phút tập trung được 1 XP, mỗi phút thiền được 2 XP. Lưu đủ 60 phút trong ngày để giữ chuỗi.

## Danh hiệu

Mỗi 100 XP tăng một cấp. Danh hiệu thứ n mở ở cấp n². Thanh tiến độ đo quãng đường từ danh hiệu hiện tại đến danh hiệu tiếp theo. Từ v1.2.1, hạng hiển thị có thể thấp hơn khi cập nhật. XP, cấp và lịch sử vẫn được giữ nguyên.

[Xem đủ 20 mốc XP](docs/ranks.svg)

## Âm thanh thiền

Vào **Thiền → Âm thanh**. Chạm vào một ô để nghe thử hoặc chạm trái tim để thêm vào **Yêu thích**. Nhấn **Lưu** trước khi bắt đầu.

- **Ngẫu nhiên** chọn lại khi bắt đầu mỗi phiên, tránh trùng bài vừa phát.
- **Phối âm** cho phép kết hợp nhiều âm thanh. Kéo một thanh về 0% để tắt riêng âm đó. App nhớ một bản phối trên thiết bị.
- **Im lặng** tắt cả nhạc và chuông. Với các chế độ có nhạc, có thể tắt riêng chuông kết thúc.
- Mỗi bản dài 48 giây và phát lặp ngoại tuyến. “Sóng vỗ” sử dụng một đoạn từ [Waves.ogg của Dsw4](https://commons.wikimedia.org/wiki/File:Waves.ogg), thu tại hồ Ontario và được tác giả đưa vào phạm vi công cộng. Đoạn này được chuyển thành mono, cân chỉnh âm lượng và làm mượt điểm lặp. Các bản còn lại và chuông kết thúc được tổng hợp cho ứng dụng.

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
