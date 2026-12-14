# CINEHUB · Rà soát API KKPhim

Đối chiếu các mục API, bảng tham số và ví dụ JSON trong tài liệu nhà cung cấp với request thật. Tất cả là GET trên `https://phimapi.com`. Số liệu là một mẫu tại thời điểm kiểm tra. [Tài liệu KKPhim](https://kkphim2.com/api-document)

| Endpoint mẫu | HTTP | Số bản ghi trang / tổng | Tích hợp và màn hình |
| --- | --- | --- | --- |
| `/danh-sach/phim-moi-cap-nhat` | 200 | 24 / 30698 | Trang chủ · Phim mới cập nhật và Khám phá · Poster mẫu HEAD 200 WebP |
| `/v1/api/home` | 200 | 24 / 30698 | Trang chủ · Phim nổi bật và Xem tất cả |
| `/v1/api/danh-sach?page=1` | 200 | 24 / 30698 | Chỉ đối chiếu hợp đồng API · Đường dẫn thay thế; UI dùng nhóm phim theo slug |
| `/danh-sach/phim-bo` | 200 | 24 / 9372 | Chỉ đối chiếu hợp đồng API · Đường dẫn thay thế; UI dùng nhóm phim theo slug |
| `/v1/api/danh-sach/phim-le?country=han-quoc&year=2024` | 200 | 24 / 63 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/phim/duoc-su-tu-su-phan-3` | 200 | — | Chi tiết, danh sách tập · 1 phim; 1 nhóm tập |
| `/phim/id/f1866ba310e552c4ce66dabd2a92617b` | 200 | — | Chỉ đối chiếu hợp đồng API · Tra cứu thay thế trả đối tượng phim; điều hướng dùng slug |
| `/tmdb/movie/299534` | 200 (thử lại) | — | Chỉ đối chiếu hợp đồng API · Tra cứu thay thế trả đối tượng phim; điều hướng dùng slug |
| `/imdb/title/tt36596650` | 200 | — | Chỉ đối chiếu hợp đồng API · Tra cứu thay thế trả đối tượng phim; điều hướng dùng slug |
| `/v1/api/phim/duoc-su-tu-su-phan-3` | 200 | — | Chỉ đối chiếu hợp đồng API · Trả data.item; app dùng API slug có movie và episodes |
| `/v1/api/phim/duoc-su-tu-su-phan-3/images` | 200 | — | Đọc cấu trúc để rà soát. Ảnh chưa được cấp quyền hiển thị. · 30 mục hình ảnh |
| `/v1/api/phim/duoc-su-tu-su-phan-3/peoples` | 200 | — | Chỉ đối chiếu hợp đồng API · API riêng có data.peoples; chi tiết lấy diễn viên/đạo diễn từ record phim |
| `/v1/api/phim/duoc-su-tu-su-phan-3/keywords` | 200 | — | Chỉ đối chiếu hợp đồng API · API riêng có data.keywords; giao diện hiện tại chưa dùng từ khóa |
| `/the-loai` | 200 | 26 | Danh sách giá trị cho bộ lọc Khám phá · Số giá trị bộ lọc, không phải số phim |
| `/v1/api/the-loai/hanh-dong?page=1` | 200 | 24 / 7751 | Chỉ đối chiếu hợp đồng API · Bộ lọc dùng /v1/api/danh-sach/{slug} với tham số tương ứng |
| `/quoc-gia` | 200 | 36 | Danh sách giá trị cho bộ lọc Khám phá · Số giá trị bộ lọc, không phải số phim |
| `/v1/api/quoc-gia/han-quoc?year=2024` | 200 | 24 / 207 | Chỉ đối chiếu hợp đồng API · Bộ lọc dùng /v1/api/danh-sach/{slug} với tham số tương ứng |
| `/nam-phat-hanh` | 200 | 116 | Danh sách giá trị cho bộ lọc Khám phá · Số giá trị bộ lọc, không phải số phim |
| `/v1/api/nam/2024?category=hoat-hinh` | 200 | 5 / 5 | Chỉ đối chiếu hợp đồng API · Bộ lọc dùng /v1/api/danh-sach/{slug} với tham số tương ứng |
| `/v1/api/tim-kiem?keyword=avengers&limit=10` | 200 | 10 / 14 | Tìm kiếm |
| `/danh-sach/phim-moi-cap-nhat-v2` | 200 | 10 / 30698 | Chỉ đối chiếu biến thể v2/v3. App dùng bản gốc cho Mới cập nhật. |
| `/danh-sach/phim-moi-cap-nhat-v3` | 200 | 24 / 30698 | Chỉ đối chiếu biến thể v2/v3. App dùng bản gốc cho Mới cập nhật. |
| `/v1/api/the-loai` | 200 | 26 | Chỉ đối chiếu hợp đồng API · Biến thể v1 của endpoint facet hiện dùng |
| `/v1/api/quoc-gia` | 200 | 36 | Chỉ đối chiếu hợp đồng API · Biến thể v1 của endpoint facet hiện dùng |
| `/v1/api/danh-sach/phim-le?limit=12` | 200 (thử lại) | 12 / 17301 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-bo?limit=12` | 200 | 12 / 9372 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-chieu-rap?limit=12` | 200 | 12 / 905 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/hoat-hinh?limit=12` | 200 | 12 / 3641 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/tv-shows?limit=12` | 200 | 12 / 384 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?limit=12` | 200 | 24 / 30698 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?country=han-quoc&limit=12` | 200 | 24 / 2135 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?country=trung-quoc&limit=12` | 200 | 24 / 5700 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?country=au-my&limit=12` | 200 | 24 / 12219 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?country=nhat-ban&limit=12` | 200 | 24 / 2715 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?country=thai-lan&limit=12` | 200 | 24 / 882 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?category=hanh-dong&limit=12` | 200 | 24 / 7751 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?category=tinh-cam&limit=12` | 200 | 24 / 6434 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?category=kinh-di&limit=12` | 200 | 24 / 2722 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?category=vien-tuong&limit=12` | 200 | 24 / 4483 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/v1/api/danh-sach/phim-moi?category=co-trang&limit=12` | 200 | 24 / 1159 | Trang chủ và Khám phá qua truy vấn dùng chung |

## Tham số và dữ liệu

- Tham số dùng chung trong tài liệu gồm `page`, `limit`, `category`, `country`, `year`, `sort_field`, `sort_type` và `sort_lang`. Tìm kiếm thêm `keyword`. Bộ lọc UI dùng thể loại, quốc gia, một năm do API trả và ưu tiên Vietsub/thuyết minh/lồng tiếng. Có thứ tự tăng/giảm theo năm, thời gian cập nhật và `_id`. Dải năm chưa có điều khiển riêng.
- Dạng cổ điển đặt `items` và `pagination` tại gốc. Dạng v1 đặt danh sách trong `data.items` và phân trang tại `data.params.pagination`; app tính số trang khi chỉ có tổng và kích thước trang. API chi tiết chuẩn dùng `movie` và `episodes[].server_data`; app chỉ sử dụng định danh và nhãn tập.
- Trang chủ tải trước 4 nhóm đầu. Các nhóm còn lại yêu cầu trang đầu khi hàng xuất hiện, mỗi nhóm xử lý tải, lỗi và thử lại riêng. Mỗi hàng giữ tối đa 12 phim ở bộ nhớ giao diện. Xem tất cả chuyển bộ lọc tương ứng vào Khám phá, thư viện cung cấp Đang xem tiếp.
- `poster_url` và `thumb_url` có thể là URL đầy đủ hoặc đường dẫn tương đối. Mapper nhận gốc `pathImage` hoặc `APP_DOMAIN_CDN_IMAGE`. HEAD của một poster mẫu trả 200 WebP, còn endpoint hình ảnh trả 30 mục cho slug đã thử. Kết quả này chỉ xác minh khả năng phục vụ HTTP. Cờ ảnh KKPhim đang tắt do chưa đủ quyền tái sử dụng. Coil có fallback cho lỗi tải và cache đĩa tối đa 40 MiB. Không có poster chung thay cho từng phim.
- Chi tiết giữ dữ kiện API, kèm định danh TMDB/IMDb nếu có. Tóm tắt nguyên văn chưa được hiển thị vì chưa xác minh quyền dùng phần văn bản đó. Link phát KKPhim được loại bỏ khi ghi cache. Media3 dùng danh mục nguồn đã cấp phép với trạng thái riêng khi thiếu quyền phát. Big Buck Bunny nằm trong Cài đặt → Kiểm thử.
- Hiệu ứng Trang chủ vẫn theo vị trí cuộn. Lớp ảnh có blur dùng nửa chiều rộng và nửa chiều cao trước khi phóng ra toàn khung, giảm vùng xử lý offscreen xuống khoảng một phần tư. Lớp dự phòng không chạy blur. Các hàng đang tải dùng khung tĩnh, và cấu hình chỉ có dữ kiện bỏ lượt đo bố cục riêng cho chuyển cảnh poster. Logo, tiêu đề và lớp phủ dùng tiến trình cuộn hiện có.

## Kiểm thử Android

- Emulator hiển thị đủ 18 mục Trang chủ. Nút **Xem tất cả** của hàng Cổ trang mở Khám phá với thể loại Cổ trang đang chọn; ứng dụng hiển thị 24 kết quả của trang đầu.
- 9 unit test đạt. 8 bài kiểm thử Android ở cấu hình danh mục thử nghiệm đạt, gồm giữ kích thước banner, AppBar theo động tác kéo và đảo chiều, URL KKPhim, cache và Room.

[Video kiểm thử các danh mục](cuon-va-danh-muc.mp4) · [Khám phá mở từ hàng Cổ trang](02-danh-sach-tu-trang-chu.png)

## Đo cuộn Trang chủ

Hai lượt đo trên emulator dùng bốn lần vuốt lên và bốn lần vuốt xuống, đặt lại bộ đếm `gfxinfo` trước mỗi lượt. Bản debug cuối ghi 74/109 khung hình trễ (67,9%) ở lượt đầu và 82/135 (60,7%) ở lượt sau. GPU p50 lần lượt là 16 ms và 15 ms. Mốc cũ là 64/101 (63,4%), với nội dung banner và danh mục khác. Hai kết quả mới nằm hai phía của mốc cũ, vì vậy chưa thể kết luận mức giảm khung hình trễ ổn định trên emulator. Chưa đo trên điện thoại thật.

[Video cuộn trên APK debug cuối](cuon-ban-debug-cuoi.mp4)
