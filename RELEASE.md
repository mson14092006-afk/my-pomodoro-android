# Phát hành My Pomodoro

## Tải bằng điện thoại

1. Mở [Release mới nhất](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest) trên Android 14 trở lên.
2. Mở **Assets** rồi chọn **My-Pomodoro.apk**, hoặc dùng [link tải trực tiếp](https://github.com/mson14092006-afk/my-pomodoro-android/releases/latest/download/My-Pomodoro.apk).
3. Mở tệp. Khi Android hỏi, cho phép trình duyệt hoặc trình quản lý tệp bạn đang dùng cài APK.
4. Với v1.0.1 trở lên, bật **Ghim ứng dụng** trong Cài đặt Android, rồi bấm **Bắt đầu khóa** và xác nhận ghim. v1.0.0 là bản cũ có Trợ năng.
5. Cho phép **Thông báo** khi app hỏi nếu bạn muốn nhận báo hết giờ. Quyền cũng có thể đổi trong **Thông tin ứng dụng → Thông báo**.

Cài đè APK mới để giữ dữ liệu Room, DataStore và chuỗi. Kiểm tra chữ ký nếu Android từ chối cập nhật. Không gỡ bản đang cài để xử lý lỗi khác chữ ký vì thao tác đó xóa dữ liệu app. Repo hiện công khai. Nếu chủ repo đổi sang Private sau này, đăng nhập GitHub bằng tài khoản có quyền rồi tải từ **Releases → Assets**.

## Kiểm thử bằng ADB

Tải Android SDK Platform-Tools. Trên điện thoại, bật **Tùy chọn nhà phát triển → Gỡ lỗi USB**. Kết nối cáp dữ liệu và xác nhận hộp thoại cho phép gỡ lỗi trên điện thoại.

Từ thư mục dự án, chạy với APK v1.0.1 đã ký cục bộ:

```sh
adb devices
adb install -r release-output/My-Pomodoro.apk
```

Chỉ cài khi thiết bị hiện trạng thái `device`. Trên Windows PowerShell, nếu ADB chưa có trong PATH, mở thư mục Platform-Tools và dùng `.\adb.exe` với đường dẫn đầy đủ đến APK. Giữ Google Play Protect bật. Nếu Android vẫn chặn bản sửa, ghi lại thông báo chính xác để phân biệt lý do.

## Phát hành phiên bản tiếp theo

1. Thêm changelog tiếng Việt vào `release-notes/vX.Y.Z.md` và đẩy commit lên `main`.
2. Tạo và đẩy tag, ví dụ:

```sh
git tag v1.0.1
git push origin v1.0.1
```

Có thể thay bước 2 bằng **Actions → Phát hành APK Android → Run workflow**, chọn nhánh hoặc commit chứa changelog và nhập tag. Workflow tạo tag từ commit được chọn nếu tag chưa có.

Tag xác định `versionName` và `versionCode = major × 1000000 + minor × 1000 + patch`. Dùng phiên bản cao hơn Release hiện tại. Android nhận bản v1.0.0 có versionCode 1000000, cao hơn APK debug cũ có versionCode 2.

Workflow dùng runner Linux tiêu chuẩn, chạy unit test, ký APK, kiểm tra chứng chỉ, applicationId và quyền Internet, sau đó đưa APK vào **Assets** và công bố Release. Nếu một lần chạy dừng sau khi đã đính kèm APK vào bản nháp, kiểm tra chữ ký và changelog của asset trước khi công bố bản nháp. Chỉ người có quyền ghi repo mới tạo được tag hoặc chạy workflow thủ công.

## Khóa ký và GitHub Actions Secrets

Khóa phân phối giữ nguyên chứng chỉ của APK debug đã cài trước đây. Khóa được đóng gói lại dưới dạng PKCS#12 với alias `my-pomodoro` và mật khẩu mới. Chứng chỉ công khai được ghi trong `scripts/release-cert.sha256` để phát hiện nhầm khóa. Hai Secrets đã được thiết lập trong repo này.

Khi cần phục hồi trên máy khác hoặc cấu hình lại GitHub, vào **Settings → Secrets and variables → Actions → New repository secret**. Dùng hai tên sau:

- `ANDROID_KEYSTORE_BASE64` chứa nội dung PKCS#12 đã mã hóa Base64, một dòng.
- `ANDROID_KEYSTORE_PASSWORD` chứa mật khẩu của PKCS#12.

Nếu đã đăng nhập GitHub CLI và đặt hai tệp về thư mục `.signing`, có thể gửi qua đầu vào chuẩn để tránh in giá trị ra terminal:

```sh
base64 -w0 .signing/release.p12 | gh secret set ANDROID_KEYSTORE_BASE64 --repo mson14092006-afk/my-pomodoro-android
gh secret set ANDROID_KEYSTORE_PASSWORD --repo mson14092006-afk/my-pomodoro-android < .signing/release-password
```

Sao lưu `.signing/release.p12` vào kho lưu trữ mã hóa có bản dự phòng. Lưu mật khẩu trong trình quản lý mật khẩu và kiểm tra bản sao mở được. Base64 chỉ là cách mã hóa để truyền tệp. Keystore và mật khẩu đều là dữ liệu riêng tư và phải nằm ngoài Git. Nếu mất khóa gốc, các APK mới dùng khóa khác sẽ không cài đè bản đã phân phối.

## Build và ký thử cục bộ

Với Android SDK và JDK đã thiết lập, dùng các lệnh dưới đây trong Bash. APK cuối nằm ở `release-output/My-Pomodoro.apk`.

```sh
./gradlew :app:testReleaseUnitTest :app:assembleRelease \
  -PreleaseVersionName=1.0.0 -PreleaseVersionCode=1000000
ANDROID_KEYSTORE_FILE="$PWD/.signing/release.p12" \
ANDROID_KEYSTORE_PASSWORD="$(cat .signing/release-password)" \
  bash scripts/sign-release-apk.sh app/build/outputs/apk/release/app-release-unsigned.apk \
  release-output/My-Pomodoro.apk 1000000 1.0.0
```
