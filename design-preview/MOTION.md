# Motion System

Các thông số nằm trong `ui/design/CineTheme.kt` và áp dụng xuyên suốt màn hình. `Motion.ms` chia thời lượng cơ sở cho tốc độ người dùng chọn. Chế độ Giảm chuyển động đưa các tween và spring của CineHub về trạng thái cuối. CineHub cũng đọc thiết lập chuyển động hệ thống.

| Tương tác | Cài đặt |
| --- | --- |
| Splash | Wordmark dùng spring từ 91% đến 100%. Màn hình chuyển tiếp sau 560 ms ở tốc độ mặc định. |
| Điều hướng | Fade vào 220 ms, fade ra 170 ms. Chiều quay lại dùng 200/190 ms. |
| Poster → chi tiết | `SharedTransitionLayout` và `sharedBounds` khớp khóa theo thẻ được nhấn, bo mép trong overlay. Dùng spring cho kích thước và fade giữa poster với ảnh nền. |
| Nút và thanh nổi | Nút thu đến 97% và đổi độ sáng nền khi nhấn. Vạch ở mục điều hướng đang mở chuyển độ đậm trong 190 ms. |
| Ô tìm kiếm | Viền màu chuyển 180 ms theo trạng thái focus. |
| Màu theo phim | Màu điểm nhấn chuyển trong 380 ms. Mỗi phim có tông định sẵn theo ảnh dùng trong mock. |
| Tùy chọn trình phát | CineSheet mở thêm một lớp khi chọn nhóm. Quay lại từ lớp con đưa người dùng về tùy chọn chính. |
| Nội dung dải poster | Ba phim đầu mới cập nhật vào lệch 38 ms, dịch nhẹ và tăng độ đậm trong 230 ms. |
| Skeleton | Khám phá có khung chờ ngắn khi mở lần đầu. Điều khiển bỏ qua thời gian chờ khi giảm chuyển động. |
| Mini player | Shared bounds theo ID phim và phần hiện/ẩn 240 ms. Mở lại giữ vị trí, tập và trạng thái phát. |
| Predictive Back | Manifest bật callback Android và giao back stack cho Navigation Compose. Hiệu ứng phụ thuộc phiên bản Android và chế độ điều hướng. |

Blur áp dụng cho vùng lấy mẫu của thanh điều hướng và lớp màu cao 52 dp trên ảnh chủ đạo. CineHub dùng hỗ trợ gốc của Compose trên phiên bản Android thích hợp. Hiệu ứng có thể chỉnh về 0 và màu theo poster có thể tắt.

