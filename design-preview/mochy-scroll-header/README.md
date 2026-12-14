# CINEHUB · Header theo vị trí cuộn

## Video tham chiếu

`1000049599.mp4` dài 8,38 giây, khung hình 1.080 × 2.316. Từ khoảng 0,5 giây, hàng danh sách đi lên trong khi chi tiết của ảnh nền dịch chậm hơn mép banner. Khoảng 1,05–1,45 giây, ảnh đã mờ và tối rõ dù logo vẫn còn thấy. Khoảng 1,75 giây, tiêu đề Home đã thay logo và danh sách cuộn dưới thanh trên. Lượt cuộn ngược từ khoảng 2,45 đến 3,15 giây khôi phục ảnh rõ và logo. Lượt nhanh từ 4,2 giây đi qua cùng các trạng thái, rồi trở về đầu khoảng 6,6 giây.

## Triển khai

- Trang chủ đặt AppBar cố định phía trên `LazyColumn`. Banner vẫn là mục đầu tiên. Nó rời khỏi khung nhìn theo đúng vị trí cuộn và danh sách dùng lại ngay phần diện tích đó. Thanh điều hướng giữ vị trí.
- Dấu trang banner nằm dưới hàng AppBar để tránh chồng lên biểu tượng thông báo. Khung bo góc, tỷ lệ hero, ảnh, bảng màu và các nhóm nội dung hiện có vẫn được dùng.
- Tiến độ 0–1 lấy từ `LazyListState` và chiều cao banner đã đo. Ảnh nền bù 42% phần dịch chuyển theo hướng ngược lại. Lớp tối tăng dần và nội dung giảm alpha. Logo nhường chỗ cho **Trang chủ** ở đoạn cuối. Tiêu đề dịch 8 dp lên vị trí nghỉ khi xuất hiện. Nền AppBar tăng alpha bằng màu nền semantic của theme.
- Gaussian blur 0–18 dp đặt trên một lớp artwork của Hero. Compose dùng `RenderEffect` trên Android 12 trở lên khi cửa sổ hỗ trợ tăng tốc phần cứng. Hiệu ứng được dùng lại theo bước bán kính 0,5 dp. Trên cấu hình khác, lớp phủ tối mạnh hơn để giữ độ tương phản. [Android Developers · RenderEffect trong GraphicsLayerScope](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/GraphicsLayerScope#renderEffect())
- Khám phá, Tìm kiếm, Thư viện và Cài đặt có thanh ghim với tiêu đề thu nhẹ, nền và đường phân cách theo delta cuộn đã tiêu thụ. Chi tiết phim và phim bộ dùng cùng hàm tiến độ với thanh ghim riêng cho vùng ảnh. Tùy chọn giảm chuyển động bỏ dịch ảnh, blur và nội suy tiêu đề ở Trang chủ.

| Tệp | Thay đổi |
| --- | --- |
| `CineScrollHeader.kt` | Tiến độ từ LazyListState, nền header dùng chung, logo–tiêu đề và blur artwork |
| `BrowseScreens.kt` | Cấu trúc lớp Hero và AppBar ghim Trang chủ |
| `CineChrome.kt`, `CineComponents.kt`, `CineHubApp.kt` | Header dùng chung phản hồi delta cuộn và tích hợp các màn hình |
| `DetailScreens.kt` | Tiến độ và nền header cho Chi tiết |
| `GlobalMotionTest.kt` | Giữ tay giữa thao tác, đảo chiều, lưu vị trí khi đổi tab và giảm chuyển động |

## Kiểm tra thực tế

[Video đối chiếu Mochy và CINEHUB](doi-chieu-mochy-cinehub.mp4) đặt hai ứng dụng cạnh nhau. Cột Mochy được cắt theo các lượt cuộn và giữ khung cuối giữa các lượt để đối chiếu từng bước. Cột CINEHUB chạy theo thời gian thật. [Video quay CINEHUB nguyên bản](cinehub-cuon-header.mp4)

| Mốc trong video CINEHUB | Hành vi |
| --- | --- |
| 0,7 giây | Cuộn chậm, banner đi theo danh sách và ảnh nền bắt đầu mờ |
| 3,0 giây | Dừng ở giữa, ảnh còn mờ và logo vẫn hiện |
| 4,7 giây | Cuộn tiếp để hiện tiêu đề Trang chủ và nền đặc |
| 7,6 giây | Đổi chiều, khôi phục độ nét và logo |
| 11,3 giây | Vuốt nhanh và đổi chiều liên tục |

[Đầu trang](01-dau-trang.png) · [Dừng ở giữa](02-giu-o-giua.png) · [Qua Hero](03-qua-hero.png) · [Về đầu trang](04-ve-dau-trang.png) · [Light Luxury ở đầu trang](05-dau-trang-light.png) · [Header ghim trong Light Luxury](06-header-light.png)

- Gradle build debug thành công. **9/9 unit test** và **8/8 Android test** đạt trên emulator API 37, gồm kiểm tra ảnh header giữ nguyên khi ngón tay đứng yên giữa lượt kéo, đảo chiều, vị trí cuộn sau đổi tab và hồi quy Player.
- Video gốc 720 × 1.280 dài 13,67 giây, trung bình 5,85 khung hình/giây. `dumpsys gfxinfo` khi quay ghi nhận 146/223 khung hình trễ, thời gian khung hình trung vị 65 ms. Mục tiêu 60–120 Hz và đường dự phòng trên Android cũ cần đo riêng trên thiết bị tương ứng.
