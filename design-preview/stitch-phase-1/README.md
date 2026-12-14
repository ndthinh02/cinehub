# CINEHUB · Duyệt giao diện giai đoạn 1

28 ảnh trong `screens/` được chụp từ CINEHUB chạy trên Android Emulator API 37. Màn hình dọc dùng 1080 × 1920 px ở 420 dpi, tương đương khoảng 411 × 731 dp. Trong ảnh đối chiếu, Stitch ở bên trái và Android ở bên phải. Ảnh dọc được đưa về cùng chiều rộng và giới hạn theo chiều cao khung nhìn Android. Các đoạn cuộn có ảnh riêng.

## Đối chiếu với Google Stitch

| Luồng | Ảnh Android | Ảnh so sánh và nhận xét |
| --- | --- | --- |
| Giới thiệu lần đầu | [Điện ảnh, Tinh tế](onboarding/01-dien-anh-tinh-te.png) · [Tuyển chọn](onboarding/02-tuyen-chon.png) · [Giao diện](onboarding/03-giao-dien.png) | Giữ ba trang, ảnh nền điện ảnh, chỉ báo trang và nút chính theo mẫu. Ảnh dùng tài nguyên thử nghiệm. Nội dung mô tả tính năng hiện có. Bỏ qua và Bắt đầu xem đều vào Trang chủ ở chế độ khách. [So sánh](onboarding/doi-chieu-stitch.jpg) |
| Trang chủ | [Đầu trang](screens/01-trang-chu.png) · [Các rail sau khi cuộn](screens/01b-trang-chu-cuon.png) | Hero 4:5, hai CTA cùng hàng, chip và rail ngang. Khung Android có thanh trạng thái thật. [So sánh](comparison/01-trang-chu-kham-pha.jpg) |
| Khám phá | [Lưới](screens/02-kham-pha.png) · [Bộ lọc](screens/03-bo-loc.png) | Ba hàng chip, lưới hai cột và sheet ở đáy. Tiêu chí lọc lấy từ trường dữ liệu mẫu đang có. [So sánh](comparison/01-trang-chu-kham-pha.jpg) |
| Tìm kiếm | [Gợi ý](screens/04-tim-kiem.png) · [Kết quả](screens/05-ket-qua-tim-kiem.png) · [Không có kết quả](screens/06-khong-co-ket-qua.png) | Giữ trường tìm kiếm, nhóm từ khóa, hàng kết quả và trạng thái trống. Số kết quả phụ thuộc từ khóa thử nghiệm. [So sánh](comparison/02-tim-kiem.jpg) |
| Chi tiết | [Phim lẻ](screens/07-chi-tiet-phim.png) · [Phần dưới](screens/07b-chi-tiet-phim-cuon.png) · [Phim bộ](screens/08-chi-tiet-phim-bo.png) · [Danh sách tập](screens/09-danh-sach-tap.png) · [Phim lẻ Light Luxury](screens/19b-chi-tiet-light-luxury.png) | Bố cục backdrop và CTA theo từng mẫu. Light Luxury có poster chồng góc. Danh mục địa phương dùng tên, ảnh và thời lượng mẫu, chân dung diễn viên dùng chữ cái. [So sánh](comparison/03-chi-tiet.jpg) |
| Thư viện | [Danh sách xem](screens/10-thu-vien.png) · [Đang xem tiếp](screens/11-dang-xem-tiep.png) · [Lịch sử](screens/12-lich-su.png) · [Lịch sử trống](screens/12b-lich-su-trong.png) | Đang xem tiếp và Lịch sử dùng nội dung mẫu tương ứng, điều hướng bằng ba thẻ trong Thư viện. [So sánh](comparison/04-thu-vien.jpg) |
| Cài đặt | [Cài đặt](screens/13-cai-dat.png) · [Giao diện](screens/14-giao-dien.png) · [Chủ đề](screens/15-chon-chu-de.png) · [Màu nhấn](screens/16-chon-mau-nhan.png) | Giữ các nhóm và khung xem trước. Các hàng cần chức năng ở giai đoạn sau được ghi Chưa khả dụng. [So sánh](comparison/05-cai-dat.jpg) |
| Trình phát | [Dọc](screens/17-trinh-phat-doc.png) · [Ngang](screens/18-trinh-phat-ngang.png) | Khung nền đen, nhóm điều khiển giữa và thanh tùy chọn phía dưới. Bản Stitch ngang được xuất trong khung dọc. Android dùng cửa sổ ngang thật và hiển thị Chưa có nguồn phát. [So sánh](comparison/07-trinh-phat.jpg) |
| Biến thể giao diện | [Dark](screens/01-trang-chu.png) · [Light](screens/19-light-luxury.png) · [AMOLED](screens/20-amoled-black.png) · [Midnight](screens/21-midnight-blue.png) · [Theo hệ thống](screens/22-theo-he-thong.png) · [Midnight và tím](screens/23-midnight-tim-hoang-gia.png) · [Cỡ chữ 130%](screens/24-co-chu-130.png) | Hero 4:5 ở Dark và AMOLED, 16:10 ở Light và Midnight. Màu nền và lớp bề mặt dùng bảng multi-theme. [So sánh](comparison/06-bang-mau.jpg) |

Sai khác lớn nhất là artwork. Stitch dùng ảnh điện ảnh trong bản duyệt. Android dùng tài nguyên thử nghiệm có ghi nguồn trong repo, nên màu, điểm cắt và nội dung ảnh khác. Các ô điểm sao, chất lượng video và dữ liệu phát chỉ dành cho khi có nguồn được xác nhận. Tên phim trong ảnh chụp đều thuộc danh mục mẫu.

## Mã nguồn

- `app/src/main/java/com/example/cinehub/stitch/` chứa token, DataStore, navigation, component và màn hình Compose.
- `app/src/debug/` chứa fixture, artwork mẫu và các prototype từ trước. `app/src/release/` cung cấp danh mục rỗng để loại fixture khỏi biến thể release.
- `app/src/test/` kiểm tra tìm kiếm tiếng Việt, chọn chế độ hệ thống và tỷ lệ tương phản. `IMPLEMENTATION_PLAN.md` ghi nguồn Stitch, phiên bản công cụ và lựa chọn triển khai.

## Kiểm tra biên dịch và Android

| Kiểm tra | Kết quả |
| --- | --- |
| `gradlew.bat --offline :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest` | Build debug thành công. 6 unit test qua. So sánh màu chữ và màu nút trên bốn bảng nền với cả bảy màu nhấn đạt ít nhất 4,5:1 trong bộ test. |
| `adb shell am instrument -w com.example.cinehub.test/androidx.test.runner.AndroidJUnitRunner` | 4 kiểm tra Android qua trên emulator API 37, gồm launcher duy nhất, chuyển trang Giới thiệu và cả hai nút vào ứng dụng. |
| Giới thiệu lần đầu | Đã mở cả ba trang trên emulator, chọn Bỏ qua vào Trang chủ, đóng hẳn ứng dụng và xác nhận lựa chọn vẫn được lưu. |
| Luồng điều hướng trên emulator bằng ADB và UI Automator | Cuộn Trang chủ, đổi thứ tự Khám phá, tìm từ khóa tiếng Việt không dấu, kết quả trống, back khôi phục truy vấn, xem danh sách tập, đổi tập xem trước và xóa lịch sử thử nghiệm đều qua. |
| Trình phát | 1080 × 1920 px dọc, 1920 × 1080 px ngang. Back lần một rời toàn màn hình, lần hai về route trước đó. |
| Giao diện | Đã thao tác đủ bảy màu nhấn và kiểm tra bốn bảng màu. Theo hệ thống chuyển giữa Light Luxury và Dark Luxury khi đổi Android Night Mode. Midnight Blue và Tím hoàng gia vẫn được chọn sau `am force-stop`. |
| Văn bản | Đã kiểm tra glyph tiếng Việt trong tệp font và chụp Android với cỡ chữ hệ thống 130%. Có thể cuộn đến phần cài đặt mật độ lưới tại cỡ chữ đó. |
| APK debug | 14.517.652 byte tại lượt kiểm tra Giới thiệu. Manifest debug chỉ có quyền nội bộ dành cho broadcast receiver, không yêu cầu quyền Internet. |

Lần đo cuối bằng `dumpsys meminfo` ghi 90.069 KB PSS khi quay về Trang chủ và 0 WebView. Hai lần khởi động lạnh ở lượt kiểm tra cuối lần lượt báo `TotalTime` 3.581 ms và 3.811 ms từ `am start -W`. Đây là số đo tham chiếu của bản debug trên emulator. Chưa đo pin, tốc độ khung hình, TalkBack thủ công hoặc bộ nhớ trên thiết bị vật lý.

Giai đoạn này có danh mục thử nghiệm và giao diện xem trước trình phát. Nguồn phim, quyền sử dụng artwork gốc và các chức năng phát cần xác nhận ở giai đoạn tiếp theo. Bản dựng dùng để duyệt là APK debug.

Khi chạy từ Android Studio, hai Activity prototype từng xuất hiện cùng bản Stitch trong danh sách launcher debug. Sau khi sửa, cả điện thoại và emulator chỉ nhận `MainActivity` làm launcher. Đã kiểm tra mở bản Stitch từ launcher đã xác định trên cả hai thiết bị.

## Tài nguyên đã dùng

| Tệp debug | Kích thước | Byte |
| --- | ---: | ---: |
| `art_metropolis.webp` | 420 × 564 | 61.934 |
| `art_metropolis_backdrop.webp` | 681 × 910 | 82.178 |
| `v3_nosferatu_frame.webp` | 355 × 240 | 17.560 |
| `art_general.webp` | 420 × 615 | 29.516 |
| `v3_general_frame.webp` | 954 × 760 | 87.120 |
| `art_caligari.webp` | 420 × 557 | 51.020 |
| `art_phantom.webp` | 404 × 640 | 70.426 |
| `art_night.webp` | 420 × 604 | 66.944 |
| `art_doa.webp` | 420 × 636 | 38.464 |
| `art_sintel.webp` | 420 × 594 | 45.554 |
| `art_bunny.webp` | 420 × 594 | 27.616 |
| `art_namakura.webp` | 192 × 109 | 3.438 |
| `art_vampires.webp` | 420 × 585 | 25.658 |
| Tổng artwork | 13 WebP | 607.428 |

Nguồn và quyền theo từng tệp được ghi tại [CREDITS.md](../CREDITS.md). Ảnh ngang The General dùng [ảnh quảng bá Buster Keaton trên Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Buster_Keaton_drives_a_two-man%2C_railroad_handcar_in_The_General.jpg). Nosferatu dùng [khung hình bản 1922](https://commons.wikimedia.org/wiki/File:Nosferatu.jpg).

4 font cục bộ giữ ký tự Latin và tiếng Việt, tổng 337.532 byte. Dùng Plus Jakarta Sans 500/600 cho tiêu đề và Inter 400/500 cho thân bài. Giấy phép OFL đi kèm trong `app/src/main/assets/licenses/`. Bộ icon gồm các Android vector lấy từ kho mã hiện có cùng hai vector mới cho nút chia sẻ và thêm danh sách.
