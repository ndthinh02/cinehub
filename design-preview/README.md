# CineHub · Design Preview

Ảnh và video được ghi từ bản debug chạy trên Android Emulator. Ảnh dọc dùng 1080 × 1920, trình phát ngang dùng 1920 × 1080.

| Màn hình | Ảnh |
| --- | --- |
| Splash | [01-splash.png](01-splash.png) |
| Trang chủ | [02-home.png](02-home.png) |
| Khám phá | [03-explore.png](03-explore.png) |
| Chi tiết phim | [04-detail.png](04-detail.png) |
| Tìm kiếm | [05-search.png](05-search.png) |
| Trình phát mô phỏng | [06-player.png](06-player.png) |
| Thư viện | [07-library.png](07-library.png) |
| Thông báo | [08-notifications.png](08-notifications.png) |
| Cài đặt | [09-settings.png](09-settings.png) |
| Tùy chỉnh giao diện | [10-appearance.png](10-appearance.png) |

- [Ảnh tổng hợp](overview.png)
- [Video chuyển cảnh](demo-motion.mp4)
- [Tùy chọn trình phát](06b-player-options.png), [giao diện sáng](10b-appearance-light.png) và [mini player](11-mini-player.png)
- [Bảng màu PNG](palette.png), [Design System](DESIGN.md), [sơ đồ điều hướng](NAVIGATION.md), [Motion System](MOTION.md) và [ghi công](CREDITS.md)

## Kiểm thử

- `assembleDebug` và `testDebugUnitTest` đã chạy thành công.
- Android Emulator API 37 đã chạy qua tìm kiếm và bộ lọc, chi tiết và thư viện, chọn tập, khóa điều khiển, mini player, thông báo và đổi giao diện sáng/tối.
- Kiểm tra thêm Trang chủ, Khám phá và Chi tiết ở chiều rộng 360 dp. Thao tác Back đã được kiểm tra bằng nút. Chuyển động theo tiến độ kéo của Predictive Back chưa được xác minh.
- Dung lượng release và hiệu năng trên thiết bị vật lý chưa được đo trong giai đoạn prototype.

