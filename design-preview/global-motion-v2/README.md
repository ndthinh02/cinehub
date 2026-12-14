# CINEHUB · Global Motion V2

## Nguyên nhân và hướng xử lý

Ở bản V1, thanh trên là một `Row` cao tối thiểu 56 dp và đứng ngoài vùng cuộn. Thanh dưới đổi màu nền riêng từng ô, nên nền chọn biến mất ở ô cũ rồi hiện ở ô mới. `NavHost` chỉ dịch theo trục dọc khoảng 1/45 chiều cao. Hero chỉ parallax theo vuốt ngang. Bản quay V1 cũng dành phần lớn thời lượng cho thao tác phát, nên các thay đổi còn lại khó quan sát.

Đối chiếu bản quay Mochy ở khoảng 18–33 giây cho thấy một chỉ báo dùng chung di chuyển theo tab. Ở khoảng 39–44 giây, bảng tùy chọn lên từ đáy và giữ ngữ cảnh của màn cha. Bộ token V2 lấy nhịp chọn, nhịp hãm và giữ ngữ cảnh làm tham chiếu. Hướng cuộn và hành vi trên thanh trên là yêu cầu của CINEHUB. [Video tham chiếu Mochy](../mochy-rebuild/demo.mp4)

Đã đọc bộ Stitch bàn giao và xem lại các ảnh nghiệm thu. Dùng hướng dẫn Android của impeccable, kiến trúc token của design-system và nguyên tắc TypeUI về thứ bậc, phản hồi và vùng chạm. Bộ skill taste đã cài tập trung vào web. Motion V2 dùng API Compose của dự án. Trình nạp ngữ cảnh impeccable thiếu engine; phần hướng dẫn được đọc từ tệp cài đặt.

## Chuyển động theo luồng

| Luồng | Hành vi |
| --- | --- |
| Thanh trên | Trang chủ, Khám phá, Thư viện và Cài đặt thu gọn theo delta cuộn và hiện lại khi đảo chiều. `NestedScrollConnection` hãm phần chuyển tiếp ở điểm dừng. Tìm kiếm và các màn Cài đặt con giữ thanh trên, đổi kích cỡ tiêu đề, nền và đường phân cách theo cuộn. Chi tiết phim/phim bộ có thanh điều khiển từ ảnh nền sang nền đặc. |
| Thanh điều hướng | Một vùng chọn trượt theo spring qua năm tab. Trạng thái nằm ở scaffold và spring bắt đầu theo khung hình sau khi chuyển route. Icon và nhãn đổi màu, icon có nhịp thu–mở. Nhấn lại tab cuộn màn đang mở về đầu. Chuyển qua tab khác rồi quay lại giữ vị trí từng màn. Thanh dưới giữ cố định để các tab luôn có thể truy cập. |
| Trang chủ | Hai lớp artwork chuyển chéo theo vị trí pager. Hero có parallax dọc khi cuộn, vệt chỉ báo ở góc trên và ảnh tải ngoài luồng giao diện. Các khu vực vào lần đầu theo nhóm. Ảnh poster nhấn thu nhẹ, nút lưu đổi icon và thanh xem tiếp chạy theo nhịp vào trang. Kéo từ đầu danh sách đọc lại danh mục cục bộ. |
| Khám phá và Tìm kiếm | Chỉ báo số bộ lọc, số kết quả và trạng thái tải, nội dung, rỗng, lỗi dùng chuyển động của Compose. Tác vụ lọc chạy ngoài luồng UI và có thử lại nếu thất bại. Lưới giữ khóa phim khi sắp xếp. Bảng lọc lên theo spring. Ô tìm kiếm mở rộng khi focus. |
| Thư viện và Cài đặt | Chỉ báo mục Thư viện trượt cùng màu chữ. Danh sách xem, xem tiếp và lịch sử có nội dung chuyển chéo, lưu vị trí riêng. Công tắc trượt nút, lựa chọn radio đổi màu và dấu chọn. Điều hướng cha/con trượt chung trục. |
| Điều hướng | Tab dùng fade-through. Điều hướng tiến/lùi đổi hướng trượt. Compose SharedTransitionLayout liên kết poster và ảnh Chi tiết; NavHost dùng đường Back hệ thống. Player giữ chuyển động route ngắn và vòng đời Media3 hiện có. [Predictive Back với Navigation Compose](https://developer.android.com/develop/ui/compose/animation/shared-elements/navigation) |

Token thời gian là 105 ms cho phản hồi nhấn, 170 ms cho icon và trạng thái, 230 ms cho tab, 280 ms cho route, 320 ms cho đóng bảng, 380 ms cho vùng ảnh dùng chung và 34 ms giữa các nhóm Trang chủ. Phần AppBar đi theo delta cuộn. Tùy chọn chuyển động trong ứng dụng và animation scale Android vẫn được áp dụng.

## Tệp thay đổi

| Tệp | Phần triển khai |
| --- | --- |
| `CineChrome.kt` | Scaffold dùng chung, kết nối nested scroll, cập nhật khi nhấn lại tab và kéo làm mới |
| `CineMotion.kt`, `CineHubApp.kt` | Motion tokens, transition của NavHost, vùng ảnh dùng chung, tích hợp các route |
| `CineComponents.kt` | AppBar, thanh điều hướng, phản hồi icon và bảng tùy chọn |
| `BrowseScreens.kt` | Hero, Trang chủ, Khám phá, Tìm kiếm và chuyển động danh sách |
| `DetailScreens.kt`, `LibraryScreen.kt`, `SettingsScreens.kt` | Thanh điều khiển ở Chi tiết, chỉ báo thẻ Thư viện, công tắc và dấu chọn |
| `MainActivity.kt` | Đọc lại danh mục hiện tại khi kéo làm mới |
| `GlobalMotionTest.kt` | Kiểm thử AppBar trong lúc kéo, lưu vị trí khi đổi tab, cuộn về đầu, tắt chuyển động và lấy mẫu điểm ảnh của chỉ báo giữa hai tab |

## Video quay trực tiếp

[Video Global Motion V2](demo-global-motion-v2.mp4) dài 3 phút 21 giây, ghép từ các lượt quay emulator và giữ nhịp của khung hình gốc. Chương chỉ báo tab quay ở animation scale Android 1×. Chương này có trung bình 11,6 khung hình mỗi giây trong tệp nguồn và ghi được các vị trí trung gian. Khi đi từ Thư viện sang Cài đặt, tâm chỉ báo lần lượt đi qua x = 541, 614, 628 và 639 px trên khung hình rộng 720 px.

| Mốc | Thao tác |
| --- | --- |
| 00:00 | Mở Trang chủ, cuộn chậm để thu gọn rồi hiện lại AppBar, vuốt banner và poster, kéo tải lại |
| 00:51 | Chỉ báo trượt qua cả năm tab ở tốc độ Android mặc định |
| 01:00 | Khám phá, mở Chi tiết và Back, bộ lọc, Tìm kiếm, Thư viện, Cài đặt, đổi theme và màu nhấn |
| 02:42 | Mở clip thử Media3 và chuyển toàn màn hình |
| 03:00 | Vuốt độ sáng, tua và Back về Player dọc |

## Kiểm thử trên emulator Android API 37

| Kiểm tra | Kết quả |
| --- | --- |
| Gradle `assembleDebug`, `testDebugUnitTest`, `assembleDebugAndroidTest` | Build debug thành công. 9/9 unit test và 8/8 Android test đạt. |
| AppBar Trang chủ và trạng thái tab | Đo vị trí tiêu đề trong lúc ngón tay đang kéo. Xác nhận thanh thu gọn, hiện lại khi đảo chiều, giữ trạng thái khi qua Khám phá rồi trở về, và trở lại đầu trang khi nhấn lại tab. Tắt chuyển động giữ thanh trên ở vị trí mở khi cuộn. Đọc điểm ảnh của chỉ báo ở vị trí giữa hai tab. |
| Hero, poster và Chi tiết | Vuốt đổi phim nổi bật và vuốt hàng poster. Kéo đầu Trang chủ và thấy thông báo đã tải lại. Vào từ một poster ở Khám phá, cuộn để xem thanh Chi tiết rồi dùng Back. Kiểm tra tọa độ poster sau khi trở lại với dung sai 6 px. |
| Năm tab, bộ lọc và Cài đặt | Mở và đóng bộ lọc, tìm cả truy vấn rỗng kết quả và truy vấn có kết quả, đổi ba mục Thư viện, mở Cài đặt trình phát, đổi Light Luxury và Đỏ điện ảnh. Hoàn nguyên chủ đề và màu nhấn sau lượt quay. |
| Media3 | Quay Player ngang 1.280 × 720 với HUD độ sáng và tua. Back về 720 × 1.280. Bộ Android test chạy cả các cử chỉ, khóa, thanh tua và bảo toàn phiên qua ba chu kỳ xoay. |

[AppBar thu gọn](02-home-appbar-thu-gon.png) · [AppBar hiện lại](03-home-appbar-hien-lai.png) · [Thanh Chi tiết khi cuộn](06-appbar-chi-tiet.png) · [Tìm kiếm](08-tim-kiem.png) · [Chủ đề sáng](10-light-luxury.png) · [Màu Đỏ điện ảnh](11-cinema-red.png) · [HUD tua](13-player-hud.png)

## Số đo và phần cần kiểm chứng thêm

- APK debug cục bộ đo được **19.403.514 byte**, so với **20.298.845 byte** ở lần bàn giao Motion V1. V2 dùng các phụ thuộc đang có. Lần bàn giao dùng biến thể debug.
- Lượt đo ở 720 × 1.280 trong lúc cuộn Trang chủ và quay bằng `screenrecord` ghi nhận **52/59 khung hình trễ**, trung vị **85 ms**. Kết quả này phản ánh emulator đang ghi hình. Mục tiêu 60–120 Hz cần đo trên thiết bị thật.
- Back hệ thống trở lại đúng vị trí. Cử chỉ Back từ mép không được emulator nhận trong lần phát lại thao tác ADB, nên chưa xác nhận tiến độ Predictive Back theo ngón tay. Hỗ trợ được nối qua Navigation Compose. Luồng lỗi danh mục có hiển thị và thử lại, chưa được ép lỗi trong danh mục cục bộ.
