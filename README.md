# CineHub · Prototype Android

CineHub là bản thử nghiệm UI/UX điện ảnh bằng Kotlin, Jetpack Compose và Navigation Compose, với design system riêng. Tuyển tập mẫu chạy ngoại tuyến. Trailer, phát phim và thông báo được mô phỏng. Tìm kiếm, bộ lọc, thư viện và tùy chỉnh giao diện hoạt động với dữ liệu cục bộ.

## Chạy thử

1. Mở thư mục gốc bằng Android Studio. Cài Android SDK 37.0, dùng JDK 25 cho Gradle và chọn thiết bị API 24 trở lên.
2. Chọn cấu hình `app` và chạy bản debug. Trên Windows có thể dùng `.\gradlew.bat :app:installDebug`.
3. Chọn một poster từ Trang chủ hoặc Khám phá. Trong Chi tiết, thử lưu phim, mở trình phát mô phỏng và thu nhỏ nó về thanh điều khiển dưới màn hình.
4. Mở **Cài đặt → Giao diện** để thử tông sáng/tối, màu chủ đạo, giảm chuyển động và hiệu ứng làm mờ.

Biên dịch và chạy kiểm tra đơn vị với `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`. Dự án cấu hình R8 và Resource Shrinking cho release. Mốc 10–15 MB và trần 25 MB là mục tiêu cho lần đo release sau.

## Cấu trúc

- `Catalog.kt` chứa dữ liệu mẫu bất biến, ID và metadata. `PrototypeState.kt` quản lý phiên phát và lưu tùy chọn, lịch sử, thư viện bằng SharedPreferences.
- `ui/design` chứa màu sắc, typography, kích thước, hình khối, component và chuyển động dùng chung.
- `MainActivity.kt` quản lý graph điều hướng, edge-to-edge, thanh nổi và màn hình ngang của trình phát.
- `BrowseScreens.kt`, `FilmScreens.kt` và `PersonalScreens.kt` chứa các nhóm màn hình. `ScreenPreviews.kt` có Compose Preview cho cả 10 màn hình.

## Dependencies

| Thư viện | Lý do |
| --- | --- |
| Compose BOM, UI, UI Graphics | Đồng bộ phiên bản Compose. Cung cấp bố cục, lớp đồ họa, gradient và API chuyển cảnh. |
| Compose Foundation | Bố cục, nhập liệu, cử chỉ và các primitive cho component CineHub. |
| Activity Compose, Core KTX | Entry point Android, cấu hình edge-to-edge, điều khiển thanh hệ thống và Back. |
| Navigation Compose | Back stack, lưu trạng thái thẻ và điều hướng Android. |
| Lifecycle Runtime KTX | Tích hợp vòng đời AndroidX có sẵn trong dự án nền. |
| Tooling Preview và Tooling | Khai báo và hiển thị preview trong Android Studio. Thư viện hiển thị chỉ dùng ở bản debug. |
| JUnit, AndroidX Test, Espresso, Compose UI Test | Phụ thuộc dành cho kiểm thử, tách khỏi runtime release. |

## Bàn giao

- [Ảnh chụp giao diện hiện tại](design-preview/cine-design)
- [Design Preview giai đoạn 1](design-preview/README.md)
- [Design System](design-preview/DESIGN.md)
- [Điều hướng](design-preview/NAVIGATION.md)
- [Motion System](design-preview/MOTION.md)
- [Nguồn tham khảo và quyền sử dụng poster](design-preview/CREDITS.md)

