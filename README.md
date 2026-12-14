# CINEHUB · Android

CINEHUB dùng Kotlin, Jetpack Compose Foundation, Navigation Compose và Media3. Bản debug mặc định lấy dữ kiện phim từ API công khai KKPhim. Ảnh và nguồn phát có cấu hình độc lập. Ứng dụng mở ở chế độ khách.

## Chạy bản debug

Mở dự án trong Android Studio với Android SDK 37 và JDK 25. Chọn cấu hình `app` và thiết bị API 24 trở lên. Với `Launch: Default Activity`, nút Run mở bản Stitch qua `MainActivity`.

```powershell
.\gradlew.bat --offline :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat --offline :app:installDebug
```

- **Giới thiệu** xuất hiện ở lần mở đầu tiên. **Bỏ qua** và **Bắt đầu xem** đều đưa vào Trang chủ ở chế độ khách. Ứng dụng ghi nhớ lựa chọn trên thiết bị.
- **Trang chủ**, **Tìm kiếm** và các trang danh mục dùng phim và ảnh từ KKPhim trong bản debug mặc định. Mở danh mục qua **Xem tất cả** ở Trang chủ hoặc chọn thể loại, quốc gia, năm và loại phim trong Tìm kiếm. **Phát** mở Media3 với link HLS HTTPS của đúng phim hoặc tập do KKPhim trả về. Tập có nhiều link HLS hiện nút **Nguồn phát**.
- **Cài đặt → Giao diện → Bố cục Trang chủ** có bốn lựa chọn. **Đa dạng** thay đổi bố cục theo danh mục và xáo trộn các danh mục phụ theo phiên.
- **Tìm kiếm** tìm được Sintel và Elephants Dream theo tên. Mỗi phim có poster, backdrop, ghi công và nguồn MP4 theo đúng mã phim.
- **Cài đặt → Kiểm thử → Phim kiểm thử có giấy phép** mở Big Buck Bunny với ảnh và MP4 được cấp phép. Trang Chi tiết của phim dẫn đến giấy phép.
- **Thư viện** lưu danh sách xem, tiến độ và lịch sử trong Room. Tìm kiếm lưu lịch sử trên thiết bị.
- **Cài đặt → Giao diện** lưu chủ đề, màu nhấn, cỡ chữ, mật độ poster và chuyển động bằng AndroidX Preferences DataStore.
- Thêm `'-Pcinehub.kkphim.imagesApproved=false'` hoặc `'-Pcinehub.kkphim.playbackEnabled=false'` khi build để tắt riêng ảnh hoặc HLS KKPhim. Thêm `'-Pcinehub.kkphim.metadataApproved=false'` để chạy danh mục và clip thử nghiệm cục bộ.
- **Cài đặt → Trình phát video** lưu thiết lập cử chỉ, khoảng tua, phản hồi và thời gian ẩn điều khiển.
- **Cài đặt → Lưu trữ** mở công cụ xóa bộ nhớ đệm, xem riêng tư, sao lưu và khôi phục thư viện.
- **Cài đặt → Kiểm thử → Shader Lab** mở bàn thử Compose Canvas và AGSL trong bản debug.

## Bàn giao

- [Kế hoạch và đối chiếu nguồn thiết kế](IMPLEMENTATION_PLAN.md)
- [Ảnh chụp và kết quả kiểm tra giai đoạn 1](design-preview/stitch-phase-1/README.md)
- [Nâng cấp chuyển động và trình phát](design-preview/motion-player/README.md)
- [Global Motion V2 và video kiểm thử](design-preview/global-motion-v2/README.md)
- [Header theo vị trí cuộn và video đối chiếu Mochy](design-preview/mochy-scroll-header/README.md)
- [Tích hợp dữ liệu, quyền nguồn và kiểm thử](design-preview/api-integration/README.md)
- [Bảng đối chiếu toàn bộ API KKPhim](design-preview/full-api-audit/README.md)
- [Báo cáo triển khai KKPhim, mẫu phản hồi và kiểm thử](API_COVERAGE_REPORT.md)
- [Nội dung được cấp phép, Shader Lab và đo hiệu năng](design-preview/licensed-media-debug/README.md)
- [Nguồn và ghi công artwork của danh mục mẫu](design-preview/CREDITS.md)
- [Nguồn, giấy phép và xử lý ảnh của danh mục phim mở](design-preview/licensed-catalog/README.md)

Màn hình chính dùng `MainActivity.kt` và package `stitch`. `CineHubTheme.kt` định nghĩa token và palette, `AppearanceStore.kt` lưu cấu hình. Các prototype trước đây nằm trong `app/src/debug`. Nguồn thiết kế được duyệt nằm trong thư mục bàn giao Stitch.
