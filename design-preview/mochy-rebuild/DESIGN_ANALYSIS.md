# CineHub · Mochy Design Rebuild

## Tư liệu đối chiếu

- **Video `1000049591.mp4`.** Bản quay Android 1080 × 2316 dài 70,44 giây. Tách khung cách nhau khoảng ba giây bằng FFmpeg, sau đó xem bảng khung theo trình tự. Onboarding chiếm phần lớn video. Khoảng 45–51 giây cho thấy Search hai cột, Library xuất hiện khoảng 51–57 giây, Profile khoảng 57–63 giây và Settings khoảng 63–70 giây. Video không cho thấy đủ nội dung Home để làm mẫu, nên Home dựa trên mã nguồn công khai.
- **APK tham chiếu.** Android SDK `aapt dump badging` xác định gói `com.mochy.mochymusic`, bản `10.1.0 build#1319`, mã phiên bản 79 và ABI `arm64-v8a`. Phần nghiên cứu giao diện sử dụng video và mã công khai. Số phiên bản 8.5.2 hiển thị trong trang hồ sơ của video khác metadata APK, vì vậy không giả định hai tư liệu cùng bản.
- **Mã nguồn Mochy.** Đọc `Theme.kt`, `Type.kt`, `AppFonts.kt`, `LookTheme.kt`, `ArtworkPalette.kt`, `AppNavigation.kt`, `FrostedGlass.kt`, `AppMotion.kt`, `SharedElementTransition.kt` và `BottomSheet.kt`, cùng các màn liệt kê bên dưới tại commit `1d42419`. Nguồn dùng GPL‑3.0. Bản dựng CineHub dùng primitive Compose và mã hiện có của CineHub, không chép mã, artwork, logo hay thư viện từ Mochy. [Repository tại commit đối chiếu](https://github.com/realidkroo/Mochy-Music/tree/1d42419ad781da376f6baec3fd805804ed4062e5) · [Giấy phép](https://github.com/realidkroo/Mochy-Music/blob/1d42419ad781da376f6baec3fd805804ed4062e5/LICENSE)

## Ánh xạ vào năm màn hình

| Màn | Quan sát ở Mochy | Áp dụng trong CineHub |
| --- | --- | --- |
| **Home** | `HomeScreen.kt` dùng header gọn, ngăn ngang và lưới nội dung có trạng thái cuộn riêng. | Đưa phim nổi bật vào hàng poster cao 144 dp, ngay sau là mục Đang xem với tiến độ thật từ dữ liệu mẫu. Mới cập nhật, Tuyển tập và Gợi ý nối tiếp trong cùng trang. |
| **Search** | Video cho thấy ô tìm kiếm xám, nhóm Moods & moments và các tile chữ nhật hai cột với ảnh nghiêng về bên phải. `SearchScreen.kt` gom mỗi nhóm thành từng hàng theo số cột và giữ trạng thái khám phá riêng với tìm kiếm. | Tâm trạng, thể loại và quốc gia có hai cột, poster phim thật cắt ở mép phải. Chạm tile mở kết quả. Có tìm kiếm tiếng Việt không dấu và lịch sử cục bộ. |
| **Library** | Video cho thấy ô tìm kiếm ngay sau tiêu đề rồi đến hàng bộ lọc nhỏ. `LibraryHomeScreen.kt` chia lịch sử, tiến độ và các mục lưu theo thẻ. | Tìm phim đã lưu theo Yêu thích, Đang xem, Theo dõi và Lịch sử. Có một bộ sưu tập cá nhân lưu cục bộ và bảng quản lý hai lịch sử. |
| **Profile** | Video dùng thẻ thành viên trên cụm thời gian và thông tin ứng dụng. `ProfileScreen.kt` tổ chức thẻ định danh và thống kê thành các khối riêng. | Thẻ thành viên CineHub hiển thị tên có thể sửa và avatar chữ cái, sau đó là thời lượng, phim hoàn thành và thể loại. Thống kê lấy từ lịch sử tiến độ của dữ liệu mẫu. |
| **Settings** | Video giữ ô tìm kiếm ở trên, các dòng xám có biểu tượng đơn sắc đặt trong vòng tròn. `MochySettingsScreen.kt` điều hướng theo từng nhóm tùy chọn. | Bảy nhóm nhỏ mở bảng tùy chọn. Chất lượng video mặc định và xác nhận xóa lịch sử mở lớp con trên bảng cha. Tìm kiếm khớp tiêu đề và mô tả nhóm. |

Mochy tách font tiêu đề, tiêu đề phụ và nội dung qua ppTypography; kiểu cơ sở dùng Inter. CineHub dùng Be Vietnam Pro có sẵn cho cả ba cấp và tạo phân cấp bằng kích thước, độ đậm và giãn chữ.

## Chuyển động và triển khai

- **Điều hướng.** Viên nổi bốn biểu tượng, chỉ báo chạy bằng spring và haptic khi chạm. Đọc `AppNavigation.kt` và `FrostedGlass.kt` để xác định giới hạn vùng lấy mẫu. Blur thật chỉ áp dụng trong phạm vi viên trên Android hỗ trợ. Thiết lập độ mờ 0 dùng nền đặc.
- **Poster.** Mã định danh theo nguồn mở nối khung poster và ảnh trong bảng phim bằng Compose shared bounds. Ứng dụng giữ chỗ poster trong danh sách khi ảnh chuyển lên bảng. Màu chuyển theo metadata artwork của phim đang chọn, sử dụng giá trị tĩnh theo poster để tránh giải mã ảnh chạy nền khi điều hướng.
- **Bảng.** Bảng trượt bằng spring, có vùng kéo ở tay nắm, đóng bằng nút, Android Back hoặc kéo xuống. Lớp cha thu nhẹ khi lớp con xuất hiện. Giảm chuyển động tắt morph, thu phóng và chuyển màu có thời lượng, đồng thời dùng animation scale hệ thống. Thiết lập rung có thể tắt.
- **Giới hạn bản thử.** Năm màn là phạm vi duyệt. Chi tiết phim, tập và trình phát xuất hiện trong bảng bổ trợ. Trình phát và thông báo là luồng mô phỏng trên dữ liệu cục bộ. Thống kê phản ánh tiến độ lưu gần nhất theo phim. Bản thử mở từ launcher **CineHub Rebuild** trong bản debug, dùng chung dữ liệu cục bộ có sẵn của CineHub. APK debug đo được 13.261.848 byte. Chưa đo kích thước bản release.
- **Tài nguyên.** Tái sử dụng ảnh phim đã ghi công của CineHub, gồm poster Blender và ảnh public domain theo nguồn. Bản dựng dùng khung tư liệu đúng của Nosferatu 1922. [Ghi công danh mục](../CREDITS.md) · [Ghi công hai khung phim bổ sung](../v3/SKILL_USAGE.md#ảnh-phim)

## Xác minh trên emulator

- Năm ảnh PNG ở 1080 × 1920, lần lượt từ `01-home.png` đến `05-settings.png`.
- [Video quay trực tiếp](demo.mp4) dài 75,6 giây. Phần đầu mở poster và đổi màu theo phim, đi qua Search, Library, Profile và Settings. Từ khoảng 53 giây là trình phát mô phỏng, kéo xuống thành mini-player và chuyển sang Thư viện khi mini-player vẫn mở.
- Đã kiểm tra mở poster, lọc theo tâm trạng, mở và đóng từng lớp bảng chất lượng, kéo thu nhỏ trình phát và mở lại mini-player. APK debug biên dịch thành công bằng `assembleDebug --offline`. Năm PNG và video H.264 đã kiểm tra khả năng giải mã.
