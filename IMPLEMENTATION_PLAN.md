# CINEHUB · Kế hoạch giai đoạn 0–1

## Kiểm kê giai đoạn 0

- Nguồn là thư mục bàn giao CINEHUB trong Downloads. Đã đọc bảy tài liệu được yêu cầu, README và hai DESIGN.md. Hai bản `DESIGN_SYSTEM.md` và `cinehub_multi_theme/DESIGN.md` trùng SHA-256. Đã xem 70 PNG và lập chỉ mục tiêu đề, nhóm bố cục, token và nguồn hình của 71 HTML. `cinehub_streaming_app` chỉ có HTML.
- Repo đang có một module Kotlin/Compose và hai bản thử nghiệm chưa được Git theo dõi trong `app/src/debug` cùng tài liệu tương ứng. Tái sử dụng Gradle, Navigation Compose, icon vector, chuẩn tìm kiếm tiếng Việt và artwork có nguồn. Chuyển prototype cũ phụ thuộc fixture sang debug để giữ các màn thử nghiệm này.
- SDK 37, minSdk 24 hiện tại, AGP 9.4.1, Gradle 9.6.0, JBR 25.0.3 tại Android Studio, Kotlin/Compose plugin 2.2.10, Compose BOM 2026.02.01. Compile debug nền qua cache offline. ADB nhìn thấy emulator-5554. Giữ minSdk hiện hành.
- Kiểm kê nhóm UI/UX gồm design-system, impeccable, ui-ux-pro-max, minimalist-ui, frontend-design, design-taste-frontend, ui-styling, web-design-guidelines và imagegen-frontend-mobile. Các skill animation cài đặt tập trung vào dựng video (Remotion, HyperFrames và các style Reel). Không thấy skill độc lập cho Android Native. Áp dụng phần Android của impeccable và kiến trúc token của design-system. Trình chạy impeccable thiếu engine, dùng hướng dẫn trong skill trực tiếp. TypeUI MCP kết nối thành công. Áp dụng fundamentals để rà soát khoảng cách, typography và khả năng truy cập, với Stitch là nguồn thiết kế.

## Quyết định về thiết kế

PNG cho thứ tự và vị trí thị giác, HTML cho kích thước theo từng màn, multi-theme DESIGN cho semantic token. HTML cũ dùng `#131315` và vàng `#e6c484`; ứng dụng dùng bảng Dark Luxury `#0B0B0D` và `#C9A96B`. Home compact dùng hero 4:5 cho Dark Luxury và AMOLED Black, 16:10 cho Light Luxury và Midnight Blue theo các export tương ứng. Chi tiết phim Light Luxury dùng backdrop bo góc và poster chồng góc. Giữ thanh năm thẻ, viền mảnh, poster 2:3 và scrim ảnh để đọc chữ.

| Luồng | Mẫu chính | Compose |
| --- | --- | --- |
| Giới thiệu lần đầu | `onboarding_screen_1` | Artwork toàn chiều ngang, ba trang giới thiệu, bỏ qua hoặc vào Trang chủ ở chế độ khách |
| Trang chủ | `home_screen_2`, ba mẫu Home đa theme | Hero, chip, rail xem tiếp, poster rail |
| Khám phá | `discover_screen_1`, `filter_bottom_sheet_2` | Chip, lưới hai cột compact, sheet lọc |
| Tìm kiếm | `search_screen_2`, `search_results_screen_2`, mẫu không kết quả | Trường tìm kiếm, đề xuất, kết quả dạng hàng |
| Chi tiết phim và phim bộ | `movie_detail_screen_1`, `series_detail_screen_1`, `episode_list_screen_2` | Backdrop, metadata, CTA, tập, nội dung liên quan |
| Thư viện | `favorites_watchlist_screen_1`, `continue_watching_screen_2`, `watch_history_screen_1` và trạng thái trống | Ba thẻ phạm vi, poster grid, watch card và hàng lịch sử |
| Cài đặt và Giao diện | `c_i_t_ch_nh`, `giao_di_n`, `ch_n_ch`, `ch_n_m_u_nh_n` | Nhóm hàng cài đặt, preview, danh sách chủ đề và màu nhấn |
| Trình phát | `video_player_screen_1`, `tr_nh_ph_t_ngang_to_n_m_n_h_nh` | Khung đen, ảnh minh họa, điều khiển xem trước dọc và ngang |

- Mẫu tiếng Anh và bản cạnh tranh giữ làm tài liệu, dùng cùng route cho các biến thể. Cài đặt lấy mẫu có nhóm giao diện và chế độ khách. Trình phát ngang trong Stitch được xuất dưới dạng ảnh dọc. Giữ header, nhóm điều khiển giữa và thanh thấp, chuyển kích thước khung theo landscape Android. Ô thời gian và nút phát được biểu diễn ở trạng thái vô hiệu hóa khi thiếu nguồn; thao tác back, chuyển hướng và hiện/ẩn điều khiển có hiệu lực.
- Cài đặt phát, phụ đề, mạng, đồng bộ, thông báo và quyền riêng tư thực hiện khi có hành vi tương ứng ở giai đoạn sau. Các hàng trong mẫu chính thể hiện rõ trạng thái chưa khả dụng. Splash theo Android. Màn Giới thiệu tùy chọn xuất hiện trước Trang chủ cho đến khi người dùng chọn Bỏ qua hoặc Bắt đầu xem.
- Ảnh Stitch tham chiếu qua Googleusercontent có quyền sử dụng chưa xác nhận. Dùng artwork cục bộ có nguồn từ `design-preview/CREDITS.md` làm fixture debug. Nội dung mẫu được gắn nhãn, dữ liệu tìm kiếm, danh sách xem và tiến độ dựng giao diện chỉ thuộc phiên demo.
- Light Gold gốc dưới 4,5:1 cho chữ nhỏ trên nền sáng; Cinema Red ở một số bề mặt đậm cũng cần kiểm tra. Giữ hue bảng màu gốc cho swatch, điều chỉnh foreground hoặc fill theo vai trò khi cần đạt tương phản.

## Phụ thuộc và nghiệm thu

- Compose Foundation/UI, AndroidX Activity và Navigation Compose hiện có. Thêm Preferences DataStore để lưu chủ đề, accent và các tùy chọn giao diện có hiệu lực. Font Plus Jakarta Sans và Inter đóng gói cục bộ theo OFL. Không cần quyền internet, Media3, Room hoặc thư viện tải ảnh ở giai đoạn này.
- Build debug và chạy kiểm tra đơn vị. Chạy quy trình trên emulator qua luồng điều hướng thường, kiểm tra tìm tiếng Việt, lọc, back, cuộn, vào player dọc/ngang, lựa chọn giao diện sau khi khởi động lại, Follow System, 7 màu nhấn và font scale.
- Chụp màn hình Android thật theo từng route, đối chiếu cạnh nhau với PNG gốc và ghi rõ lệch do fixture, viewport, font hoặc token. Bàn giao số đo có dữ liệu thực tế. Chờ duyệt giao diện trước khi chuyển giai đoạn.
- Còn mở cho giai đoạn sau gồm nguồn metadata, nguồn phát hợp pháp, quyền dùng artwork Stitch, danh sách thiết bị tối thiểu và các quyết định về những tùy chọn phát và quyền riêng tư.

[Kết quả kiểm tra và đối chiếu giai đoạn 1](design-preview/stitch-phase-1/README.md)
