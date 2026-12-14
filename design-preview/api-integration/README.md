# CINEHUB · Kết nối dữ liệu và thư viện cục bộ

## Nguồn phim

Trang nhà cung cấp mời nhà phát triển tích hợp API công khai và công bố API miễn phí. Chân trang ghi rằng họ tổng hợp video và dữ liệu từ Internet ngoài quyền sở hữu hoặc kiểm soát của mình. Bản debug bật phạm vi dữ kiện danh mục, gồm tên, năm, thể loại, quốc gia, tên người tham gia và nhãn tập. Tóm tắt nguyên văn, ảnh và nguồn phát bên thứ ba chờ xác nhận quyền sử dụng. [Trang nhà cung cấp](https://www.kkphim.com/) · [Tài liệu và tuyên bố của KKPhim](https://kkphim2.com/api-document)

| Endpoint đã đọc phản hồi HTTP thật | Kết quả xác minh |
| --- | --- |
| `GET /danh-sach/phim-moi-cap-nhat?page=1` | `items` và `pagination` ở cấp gốc |
| `GET /v1/api/danh-sach/{type}` | `phim-le`, `phim-bo`, `hoat-hinh`, `tv-shows`, `phim-chieu-rap` và `phim-moi`. Kết quả ở `data.items`, phân trang ở `data.params.pagination`. Đã thử lọc thể loại, quốc gia, năm và ưu tiên bản ngôn ngữ. |
| `GET /v1/api/tim-kiem?keyword=…&page=2&limit=5` | Có trang 2, `currentPage` và `totalPages` trong `params.pagination` |
| `GET /the-loai`, `GET /quoc-gia` | Cả hai trả `data.items` gồm tên và slug |
| `GET /phim/duoc-su-tu-su-phan-3` | Chi tiết trong `movie`, tập trong mảng `episodes` và `server_data`. Lượt audit chỉ đọc trường dữ liệu. |

Lượt đo bốn yêu cầu GET từ máy phát triển nhận HTTP 200. Tổng thời gian của Trang chủ, trang 2, Tìm kiếm và Chi tiết lần lượt là 0,85 s, 0,17 s, 0,59 s và 0,15 s. Dung lượng phản hồi từ 5,6 đến 12,8 kB. Đây là một mẫu đo JSON, tách biệt với thời gian nạp ảnh và thời gian hiển thị UI.

## Kiến trúc

- `MovieProvider.kt` tách endpoint HTTPS, giải mã JSON, chuẩn hóa domain và bộ nhớ đệm. API không được tự thử lại khi nhận 403, 404 hoặc 429. Yêu cầu có thời gian chờ và tối đa một lượt thử lại cho lỗi kết nối hoặc 500–503. Cache dùng gần đây khi mất kết nối và bỏ link phát trước khi ghi chi tiết vào Room.
- `MovieDatabase.kt` lưu danh sách xem, lịch sử, tiến độ, lịch sử tìm kiếm và cache có giới hạn. `CatalogModel.kt` hợp nhất dữ liệu và điều phối tải từng nhóm. `BrowseScreens.kt` nối phân trang Khám phá và Tìm kiếm, debounce 400 ms và giữ cơ chế animation hiện có. Banner Trang chủ phủ vùng nội dung phía trên thanh điều hướng, với danh mục cuộn bên dưới.
- `PlaybackSession.kt`, `PlayerPreview.kt` và `MainActivity.kt` làm việc với một phiên Media3. Thay đổi gồm HLS, MP4, cài đặt tốc độ và giới hạn chất lượng, track thực tế, tiếp tục xem và cửa sổ nổi trên thiết bị hỗ trợ. Lưu tiến độ theo chu kỳ và khi pause hoặc giải phóng phiên. Chế độ riêng tư tắt ghi tiến độ trên phiên xem.
- `CineComponents.kt` và `MainActivity.kt` dùng Coil với giới hạn cache trên đĩa 40 MiB, bộ nhớ theo thiết bị, ảnh nạp theo kích thước hiển thị và chuyển hướng mạng bị tắt cho ảnh được cấp phép. `LocalDataScreen.kt` dùng trình chọn tệp Android và kiểm tra phiên bản trước khi khôi phục thư viện.
- `CineHubApp.kt`, `LibraryScreen.kt`, `DetailScreens.kt`, `AppearanceStore.kt` và `SettingsScreens.kt` nối các chức năng cục bộ với giao diện hiện có. Room, KSP, Coil và Media3 HLS được ghim trong `libs.versions.toml` và `app/build.gradle.kts`.

## Chạy và cấp quyền theo từng phần

- Chạy `./gradlew.bat --offline :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest` khi đã có đủ dependency trong cache. Bản debug mặc định dùng KKPhim. Thêm `-Pcinehub.kkphim.metadataApproved=false` để kiểm thử riêng danh mục và video mẫu.
- `cinehub.kkphim.metadataApproved` có thể ghi đè chế độ metadata và mặc định tắt cho cấu hình release. Khi có tài liệu cấp quyền hình ảnh phù hợp, `-Pcinehub.kkphim.imagesApproved=true` cho phép tải ảnh HTTPS ở các máy chủ đã đối chiếu. [Coil · Image loaders](https://coil-kt.github.io/coil/image_loaders/)
- Danh mục nguồn phát được cấp phép dùng `approved-playback.json` trong bộ nguồn phù hợp. Khóa cấp một là slug phim, cấp hai là slug tập hoặc `movie`, với `id`, `format` (`mp4` hoặc `hls`) và `url` HTTPS. Chỉ đưa nguồn đã được cấp quyền vào tệp này. Không có tệp cấp phép hoặc link phát bên thứ ba trong bản bàn giao.

## Kiểm tra bản debug KKPhim

[Trang chủ](kkphim-debug/01-trang-chu-kkphim.png) · [Bộ lọc](kkphim-debug/02-bo-loc-kkphim.png) · [Tìm kiếm](kkphim-debug/03-tim-kiem-kkphim.png) · [Chi tiết](kkphim-debug/04-chi-tiet-kkphim.png) · [Danh sách tập](kkphim-debug/05-tap-phim-kkphim.png) · [Cache khi mất mạng](kkphim-debug/06-cache-ngoai-tuyen.png) · [Phân trang](kkphim-debug/07-phan-trang-kham-pha.png) · [Trạng thái nguồn phát](kkphim-debug/08-nguon-phat-chua-cap-quyen.png)

- Trên emulator API 37, đã mở Home và Khám phá, cuộn đến các tựa đối chiếu được với trang 2 của API, áp dụng đồng thời bộ lọc Hành Động và Hàn Quốc, tìm phim, mở chi tiết và xác nhận các tập thật. Sau khi bật chế độ máy bay, ứng dụng vẫn mở được Trang chủ từ Room. Đã khôi phục kết nối sau lượt thử. Khi bấm Phát trên phim KKPhim, trình phát báo chưa có nguồn phát. [Kết quả áp dụng bộ lọc](kkphim-debug/09-ket-qua-loc-kkphim.png)
- Kiểm thử repository xác nhận lấy trang 2, ưu tiên cache còn hạn, dùng cache khi mất kết nối và bỏ cache khi server từ chối bằng HTTP 403. Các ca ảnh xác nhận dựng đúng đường dẫn CDN tương đối và không lưu URL ảnh trong chế độ chỉ dùng dữ kiện. Tốc độ tải ảnh KKPhim chưa được đo vì cấu hình ảnh đang tắt.
- Kiểm thử Coil trên emulator với ảnh PNG tự tạo ghi nhận 303 ms ở lượt đầu và 15 ms khi đọc từ cache đĩa. Ảnh được giải mã theo kích thước yêu cầu 100 × 150 và chỉ phát sinh một lượt gọi bộ nạp. Đây là kết quả của nguồn kiểm thử cục bộ.
- Media3 mở và tua được playlist HLS cục bộ với hai biến thể 144p và 240p. Các đoạn HLS trong `app/src/androidTest/assets/cinehub-hls` được chuyển từ clip thử nghiệm do dự án tạo. Bài kiểm thử chọn lần lượt hai track và kiểm tra track hiện hành của Media3.
- Đạt 9/9 unit test và 15/15 kiểm thử Android ở cấu hình danh mục thử nghiệm. Bản debug mặc định dùng API thật được kiểm tra riêng trên emulator.

## Lượt kiểm tra trước khi bật dữ kiện KKPhim

[Video thao tác thực tế](demo-cinehub.mp4) · [Home phủ vùng hiển thị](01-home-poster-phu-man.png) · [Hiệu ứng khi cuộn](02-scroll-home.png) · [Thư viện xem tiếp](03-thu-vien-xem-tiep.png) · [Dữ liệu cục bộ](04-du-lieu-cuc-bo.png)

- Video 1 phút 33 giây quay trên Android API 37. Đã mở Home, cuộn, lưu phim, phát clip MP4 thử nghiệm do dự án tạo, mở mục Xem tiếp, đóng và mở lại ứng dụng, xác nhận phim còn lưu và xóa cache trong Cài đặt.
- Kiểm tra khung Hero ở 720 × 1.280 xác nhận banner sát mép vùng nội dung, nút Phát nhìn thấy đầy đủ và kích thước giữ nguyên qua Dark Luxury, Light Luxury và Midnight Blue. Thao tác cuộn giữ header ghim và hiệu ứng blur đã có.
- **9/9 unit test và 11/11 Android test đạt trên bản debug cuối.** Các ca Android bao gồm điều hướng và Hero, URL tìm kiếm tiếng Việt, mở lại Room, lưu và khôi phục bản chụp Room, tua phim, xoay màn hình và khôi phục phiên phát.
- `app-debug.apk` đo được 20.844.227 byte. Một mẫu `dumpsys meminfo` sau lượt quay tại màn Dữ liệu cục bộ ghi nhận PSS 92.256 kB và RSS 216.892 kB. Đây là số đo của bản debug trên emulator khi đứng ở Cài đặt. Bản release chưa được tạo.

## Phần còn mở

- Ảnh, tóm tắt nguyên văn và các nguồn phát KKPhim cần xác nhận quyền sử dụng từ bên có quyền cấp phép. Các vị trí ảnh hiện dùng biểu tượng dự phòng.
- Chuyển tập và thích ứng chất lượng theo băng thông vẫn cần kiểm tra với nguồn HTTPS được cấp quyền. Thử nghiệm bấm nút cửa sổ nổi trên emulator chưa xác nhận được Android đưa trình phát vào chế độ Picture-in-Picture. Luồng chọn tệp sao lưu bằng SAF chưa được kiểm thử thủ công. Kiểm thử đã bao phủ ghi, mở lại và khôi phục bản chụp dữ liệu Room.
- Bộ lọc quốc gia và thể loại nằm ở Khám phá. Hàng riêng theo quốc gia/thể loại trên Home, đề xuất cá nhân, trailer, tùy chỉnh hình thức phụ đề và các ngôn ngữ khác chưa được triển khai.
