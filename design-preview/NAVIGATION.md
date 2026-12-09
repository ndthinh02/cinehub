# Điều hướng

```mermaid
flowchart TD
    Splash["Splash"] --> Home["Trang chủ"]
    Home <--> Bar["Thanh điều hướng nổi"]
    Bar <--> Explore["Khám phá"]
    Bar <--> Search["Tìm kiếm"]
    Bar <--> Library["Thư viện"]
    Home --> Notices["Thông báo"]
    Home --> Settings["Cài đặt"]
    Library --> Settings
    Settings --> Appearance["Giao diện"]
    Home --> Detail["Chi tiết phim"]
    Explore --> Detail
    Search --> Detail
    Notices --> Detail
    Library --> Detail
    Detail --> Player["Trình phát ngang"]
    Home --> Player
    Library --> Player
    Player <-->|Thu nhỏ / mở lại| Mini["Trình phát thu nhỏ"]
    Player --> Options["Tùy chọn phát"]
    Options --> Episodes["Tập"]
    Options --> Quality["Chất lượng"]
    Options --> Speed["Tốc độ"]
```

Quay lại từ chi tiết trả về đúng danh mục, từ khóa hoặc dải poster đã mở phim. Trình phát thu nhỏ giữ phiên phát khi người dùng chuyển thẻ. Thoát trình phát lưu tiến độ theo phim và tập. Khi khóa điều khiển, nút Back mở khóa trước.

