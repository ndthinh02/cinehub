# CINEHUB · UI, chuyển động và cá nhân hóa

Video đính kèm dài 2 phút 10 giây. Khoảng 0:00–0:35 cho thấy hero, thanh điều hướng và điều khiển đang phát. Khoảng 0:40–1:15 chuyển giữa tìm kiếm, thư viện và hồ sơ. Khoảng 1:15–2:10 đi qua cài đặt, bo góc, blur và tốc độ chuyển động. CINEHUB áp dụng cách đặt phần xem thử cạnh điều khiển, bề mặt tối phân lớp và trạng thái được chọn rõ ràng bằng các component Compose riêng.

## Mã tham chiếu

- `CustomisationCards.kt` và `CustomisationLivePreviews.kt` cho cách ghép bộ điều khiển với phần xem thử. [Source](https://github.com/realidkroo/Mochy-Music/tree/aeda25a089012898f557cb96e4de8412e58dde86/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/gesture)
- `AppMotion.kt` cho quan hệ giữa tốc độ tùy chỉnh và cài đặt giảm chuyển động của Android. [Source](https://github.com/realidkroo/Mochy-Music/blob/aeda25a089012898f557cb96e4de8412e58dde86/app/src/main/kotlin/com/mochyy/mochymusic/ui/utils/AppMotion.kt)
- `RevealOnAppear.kt`, `ProgressiveBlur.kt` và `BlurEffectCache.kt` cho quy tắc phát chuyển động khi xuất hiện và giới hạn chi phí làm mờ. [Source](https://github.com/realidkroo/Mochy-Music/tree/aeda25a089012898f557cb96e4de8412e58dde86/app/src/main/kotlin/com/mochyy/mochymusic/ui/component)
- `MochySettingsScreen.kt` và `UserProfilePage.kt` cho tìm kiếm cài đặt, tên cục bộ và phân cấp thống kê. [Settings](https://github.com/realidkroo/Mochy-Music/blob/aeda25a089012898f557cb96e4de8412e58dde86/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/settings/MochySettingsScreen.kt) · [Profile](https://github.com/realidkroo/Mochy-Music/blob/aeda25a089012898f557cb96e4de8412e58dde86/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/profile/UserProfilePage.kt)

Giấy phép repo tham chiếu là GPL-3.0. Phần triển khai CINEHUB dùng code viết riêng và bộ icon hiện có. [Giấy phép Mochy](https://github.com/realidkroo/Mochy-Music/blob/aeda25a089012898f557cb96e4de8412e58dde86/LICENSE)

## Phạm vi triển khai

- Cài đặt có tìm kiếm và lối vào Hồ sơ. Font, độ bo poster, tốc độ chuyển động, blur ảnh lớn, cường độ blur, độ trong thanh điều hướng, kiểu Thư viện và kiểu điều khiển trình phát được lưu trong DataStore.
- Trang chủ lấy tông gradient từ artwork đã tải, gợi ý theo thể loại trong lịch sử và chọn ngẫu nhiên từ danh mục hiện có. Tìm kiếm giữ phần xem trước bốn thể loại, có trang đầy đủ và thêm lối mở phim ngẫu nhiên.
- Thư viện thêm kiểu thẻ ngang Điện ảnh, nhóm Lịch sử theo ngày và đề xuất tập chưa xem kế tiếp khi danh sách tập khả dụng. Hiệu ứng xuất hiện chạy nhẹ khi đổi tab và giữ vị trí cuộn.
- Chi tiết phim mở rộng hoặc thu gọn mô tả dài. Trình phát áp dụng ba kiểu điều khiển trên cùng phiên Media3.
- Hồ sơ ghi thời gian phát thực tế từ lúc cập nhật. Room 2 → 3 chỉ thêm cột thời gian xem. Sao lưu cũ được đọc với giá trị mặc định 0. Hồ sơ dùng thể loại từ các phim có thời gian xem đã ghi.

## Phần còn lại

- Thống kê theo tuần/tháng cần lịch sử phiên phát theo ngày. Dữ liệu hiện tại chỉ lưu tổng thời gian cho từng phim. Avatar và danh mục từ khóa phổ biến chưa có nguồn phù hợp.
- Cần đo jank, pin và RAM trên điện thoại thật. Cần kiểm tra thêm predictive back bằng cử chỉ và độ tương phản trên mọi theme với artwork thực.

## Kiểm tra

- Bản debug tiêu chuẩn biên dịch thành công. 20/20 unit test đạt.
- Bộ 25 Android test chạy trên giả lập API 37. Bản debug dùng catalog demo có 23 test đạt trong lượt chạy chung, gồm luồng xem tiếp, danh sách tập, HLS, cử chỉ, xoay màn hình và cuộn hero. Hai test còn lại đều đạt khi chạy riêng, gồm kiểm tra indicator với điểm lấy mẫu nằm trong thân chỉ báo và vòng lưu/khôi phục Cài đặt. Đã mở mục Lưu trữ trực tiếp trên giả lập. Bản dùng API không phù hợp cho các test đang tìm tên phim cố định từ catalog demo. Bản debug dùng API đã được cài lại lên giả lập sau khi kiểm thử.
- 16 ảnh native dùng catalog demo có nhãn kiểm thử trong [thư mục preview](design-preview/comprehensive-upgrade/README.md). Chỉ tạo bản debug phục vụ kiểm thử.
- Lượt đo ngắn trên giả lập API 37 báo 16/16 khung hình bị trễ ở Trang chủ và 30/30 ở Tìm kiếm. Mẫu chưa đủ để kết luận về tốc độ trên điện thoại thật. Bản debug tăng từ 21,02 MB lên 22,20 MB so với gói đã có trong workspace. Không thêm thư viện hoặc tài nguyên ảnh/font vào app trong lượt này.
