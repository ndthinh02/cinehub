# CINEHUB · Chuyển động và trình phát

Mẫu Google Stitch đã duyệt tiếp tục là chuẩn cho màu, chữ và bố cục ở trạng thái ổn định. Chuyển động tập trung vào việc nối poster với ảnh đầu trang Chi tiết, giữ vị trí danh sách khi điều hướng và phản hồi ở chỗ người dùng vừa thao tác.

## Video tham chiếu và motion token

Đã phân tích [bản ghi prototype tham chiếu Mochy](../mochy-rebuild/demo.mp4) ở 30 fps. Khi chuyển tab khoảng 18 giây, nội dung chuyển nhanh giữa các thẻ. Bảng Trình phát khoảng 40 giây giữ màn Cài đặt ở nền tối, còn bảng Chuyển động khoảng 52 giây giữ điểm nhìn ở phần dưới. Khoảng 72 giây, bảng phát thu lại và danh sách phía sau vẫn giữ ngữ cảnh. Bản Stitch sử dụng nhịp vào–ra và phản hồi tương tự, giữ thanh điều hướng năm thẻ và bảng màu hiện có.

| Vai trò | Mốc |
| --- | ---: |
| Phản hồi tức thời khi nhấn | 80 ms |
| Phản hồi nhanh, đổi chọn, ẩn điều khiển | 140 ms |
| Điều hướng, kết quả tìm kiếm | 240 ms |
| Chuyển bảng màu, logo, hero tự chuyển | 360 ms |
| Poster và ảnh đầu trang Chi tiết | 380 ms |

Đường cong giảm tốc dùng cho chuyển cảnh. Spring có độ tắt dần cao dùng ở bảng tùy chọn, phản hồi nhấn và snackbar. Các điều khiển giữ kích thước vùng chạm. Parallax chỉ tác động ảnh hero khi pager dịch chuyển. Shimmer chạy trong lúc Media3 đang tải dữ liệu. Chuyển động theo tùy chọn trong ứng dụng và thiết lập Android. Phản hồi xúc giác dùng API Android với công tắc trong Cài đặt trình phát.

- Logo khởi động, đổi tab có giữ vị trí cuộn, điều hướng tới và quay lại từ chi tiết với vùng ảnh dùng chung.
- Thu nhẹ ảnh khi nhấn poster, chuyển hero, phản hồi chọn bộ lọc, mở rộng tìm kiếm và hiện kết quả.
- Hiệu ứng trên bảng tùy chọn, hộp thoại, nút lưu và yêu thích, snackbar, đổi chủ đề và màu nhấn.

## Hướng màn hình và Media3

Bản trước để route trình phát gọi `requestedOrientation` trong `DisposableEffect` và trả về giá trị đã lưu lúc vào. Khi giá trị đó là `UNSPECIFIED`, Android có thể giữ hướng ngang theo cảm biến sau khi rời Player. Sau thay đổi, `PlaybackWindow` thuộc Activity áp dụng portrait cho toàn bộ luồng chính. Chỉ phiên phát đang mở ở chế độ toàn màn hình mới yêu cầu landscape. Back trong fullscreen trả về chế độ dọc. Rời route hoặc lỗi phát kết thúc chế độ immersive và khôi phục thanh hệ thống cùng độ sáng đã ghi nhận. Inset lấy trực tiếp từ Android.

`PlayerModel` giữ một phiên Media3 cho route phát. Việc xoay thay đổi cửa sổ và bề mặt hiển thị trong cùng phiên. Khi ứng dụng vào nền, phiên tạm dừng và nhớ trạng thái phát để khôi phục khi quay lại. Rời route hoặc hủy model sẽ giải phóng Media3. Chọn tốc độ, phụ đề và âm thanh dùng track thực tế do Media3 cung cấp. [Tài liệu AndroidX Media3](https://developer.android.com/jetpack/androidx/releases/media3)

| Cử chỉ | Hành vi |
| --- | --- |
| Vuốt dọc bên trái | Điều chỉnh độ sáng cửa sổ. Thanh dọc và phần trăm hiện ở cạnh trái. |
| Vuốt dọc bên phải | Điều chỉnh `STREAM_MUSIC` qua Android AudioManager. HUD cạnh phải cho biết mức hoặc tình trạng tắt tiếng. |
| Vuốt ngang | Hiện thời gian đích, độ lệch và ảnh xem trước khi nguồn hỗ trợ. Áp dụng thao tác tua khi nhấc tay. |
| Chạm hai lần | Lùi hoặc tiến theo khoảng 5, 10, 15 hoặc 30 giây trong DataStore. |
| Chạm một lần | Đổi trạng thái điều khiển. Tự ẩn chỉ khi đang phát, màn hình đang hoạt động và các bảng tùy chọn, thanh tua đang rảnh. |
| Chụm hoặc mở hai ngón | Chọn Vừa khung hoặc Lấp đầy theo tỷ lệ ảnh. |
| Khóa | Chặn cử chỉ và giữ nút mở khóa. Hệ thống vẫn xử lý Back. |

Phân hướng lấy điểm bắt đầu và xét touch slop. Vuốt cạnh chừa vùng cử chỉ hệ thống. Thanh tua và các nút nhận đầu vào ở lớp riêng. Tua ngang và chạm hai lần được bật khi nguồn có thời lượng và hỗ trợ seek.

## Tệp triển khai

| Phần | Tệp |
| --- | --- |
| Token, theme, phản hồi và UI | `CineMotion.kt`, `CineHubTheme.kt`, `CineComponents.kt`, `BrowseScreens.kt`, `DetailScreens.kt`, `LibraryScreen.kt` |
| Route, launcher và hướng màn hình | `CineHubApp.kt`, `MainActivity.kt`, `PlaybackWindow.kt`, `AndroidManifest.xml` |
| Phiên Media3, cử chỉ, HUD và thanh tua | `PlaybackSession.kt`, `PlayerPreview.kt`, `PlayerGestures.kt`, `ic_brightness.xml`, `ic_volume.xml`, `ic_volume_off.xml`, `ic_seek_back.xml`, `ic_seek_forward.xml` |
| Cấu hình và nguồn xem thử | `AppearanceStore.kt`, `SettingsScreens.kt`, `Catalog.kt`, `StitchCatalog.kt`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/debug/assets/cinehub-player-test*`, `app/src/debug/assets/cinehub-player-preview/` |
| Kiểm tra | `PlayerGestureMathTest.kt`, `PlayerInteractionTest.kt` |

Clip kiểm thử do dự án tạo bằng khung hình đồng hồ, hai rãnh âm thanh tổng hợp và hai phụ đề WebVTT tự soạn. Clip H.264 Baseline 512 × 288, 24 fps, dài 70 giây, dung lượng 776.509 byte. Nó được gắn nhãn **Video thử nghiệm** và nằm trong bộ nguồn debug. Các phim trong danh mục vẫn dùng metadata mẫu. Bản debug ưu tiên decoder phần mềm cho clip này trên emulator ranchu hoặc goldfish vì decoder H.264 của emulator đã báo lỗi ở lần chạy đầu. Ảnh xem trước lấy từ clip mỗi 5 giây, kích thước 160 × 90, tổng cộng 17.595 byte. HUD nạp theo mốc tua và giữ tối đa bốn ảnh trong bộ nhớ đệm.

## Kiểm thử trên emulator Android API 37

Gradle tạo và cài đặt thành công bản debug cùng gói Android test. `testDebugUnitTest` đạt **9/9**. AndroidJUnitRunner đạt **6/6**, gồm hai bài về launcher, hai bài về giới thiệu lần đầu và hai bài về Media3.

| Kịch bản | Kết quả |
| --- | --- |
| Toàn màn hình, nút thoát, Back, rời trình phát | Ảnh chụp xác nhận 1.080 × 1.920 ở chế độ dọc và 1.920 × 1.080 khi phát toàn màn hình. Trang chủ, Thư viện và Cài đặt trở lại hướng dọc. Kiểm thử so sánh trạng thái hai thanh hệ thống với trước khi mở Player. |
| Xoay liên tiếp, chạy nền rồi mở lại | Qua ba chu kỳ toàn màn hình. Giữ cùng đối tượng ExoPlayer và media item, vị trí, trạng thái tạm dừng, tốc độ, rãnh âm thanh và phụ đề. Ứng dụng tạm dừng phiên phát khi vào nền và tiếp tục khi quay lại. |
| Tăng giảm độ sáng và âm lượng | Vuốt ở hai bên đúng trục. Kiểm thử kiểm tra giá trị trong cửa sổ và `STREAM_MUSIC`, đồng thời xác nhận độ sáng cửa sổ được khôi phục. |
| Tua hai chiều, nhiều lần chạm hai lần, thanh tua | Kiểm thử vị trí thực tế từ Media3. Kéo thanh tua xử lý độc lập với vùng cử chỉ. |
| Chụm hai ngón, khóa và mở khóa, tự ẩn | Kiểm thử đổi sang Lấp đầy và chặn cử chỉ ở trạng thái khóa. Điều khiển tự ẩn lúc phát rồi hiện lại khi chạm. |
| Lưu khoảng tua và khôi phục mặc định | Chọn 15 giây, khởi động lại và xác nhận nút tua dùng giá trị đã lưu. Chạy lại với cấu hình mặc định. |
| Chuyển động, đổi chủ đề và cuộn nhanh | Mở bảng lọc, vào chi tiết từ poster và Back, đổi trạng thái lưu. Đổi Dark Luxury sang Light Luxury, tắt chuyển động trong ứng dụng và điều hướng khi Android đặt `animator_duration_scale` bằng `0`. Khám phá phản hồi sau sáu lượt vuốt nhanh. |

### Video và ảnh chụp trực tiếp

[Video demo 33 giây quay trên emulator](demo-motion-player.mp4) ghi lại chuyển tab, mở chi tiết, trở về lưới poster, mở bộ lọc và thao tác trong trình phát. Tốc độ khung hình trung bình của tệp ghi là 6,1 fps.

- [Trình phát dọc](01-trinh-phat-doc.png), [toàn màn hình](02-trinh-phat-ngang.png), [HUD độ sáng](03-hud-do-sang.png), [HUD tua](04-hud-tua-phim.png), [điều khiển khóa](05-khoa-dieu-khien.png).
- [Về chế độ dọc](06-tro-ve-doc.png), [Thư viện sau khi thoát Player](07-thu-vien-sau-trinh-phat.png), [Cài đặt sau khi thoát Player](08-cai-dat-sau-trinh-phat.png), [cài đặt trình phát](09-cai-dat-player.png).
- [Bảng lọc](10-bang-loc.png), [chi tiết](11-chi-tiet.png), [snackbar](12-snackbar.png), [Light Luxury](13-doi-chu-de.png), [tắt chuyển động](14-tat-chuyen-dong.png).

Ảnh đối chiếu dùng bản Stitch đã triển khai ở giai đoạn 1 làm mốc ở hàng trên, bản debug mới ở hàng dưới. Phần nội dung của Bộ lọc, Chi tiết và Thư viện trùng khớp ở trạng thái ổn định. Hàng Trình phát video trong Cài đặt nay mở được, có nhãn phụ mô tả tùy chọn. [Ảnh đối chiếu](doi-chieu-stitch.jpg)

## Dung lượng APK debug

| Mục | Byte |
| --- | ---: |
| APK debug trước nâng cấp | 14.517.652 |
| APK debug sau nâng cấp | 20.298.845 |
| Phần tăng | 5.781.193 |
| Video thử nghiệm, phụ đề và ảnh xem trước trong APK | 794.372 |

Phần tăng chủ yếu đến từ tích hợp Media3. Chuyển động sử dụng API Compose. Các tài nguyên kiểm thử thuộc `src/debug`. Số liệu lượt đo lấy từ APK debug cục bộ. Bản release nằm ngoài phạm vi lần bàn giao này.

## Phần cần kiểm chứng thêm

- `dumpsys gfxinfo` ghi nhận 16/18 khung hình trễ khi cuộn nhanh trên emulator API 37 ở 1.080 × 1.920. Trung vị thời gian khung hình là 77 ms trong lượt đo này. Mục tiêu cuộn 60/120 Hz và cảm giác rung cần kiểm chứng trên thiết bị thật.
- Các kiểm thử dùng clip cục bộ. Cần kiểm chứng với nguồn phim thật sau khi có nguồn được duyệt.
