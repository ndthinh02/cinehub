# CINEHUB · Báo cáo phạm vi KKPhim

## Endpoint và phản hồi

Bảng bao gồm các endpoint và biến thể trong tài liệu, cùng truy vấn thực tế cho các hàng Home. Số liệu 40 truy vấn danh mục/đối chiếu dưới đây là mẫu kiểm tra của đợt audit trước, giữ lại để có điểm tham chiếu. Các mẫu hợp đồng và phép thử lọc mới được ghi riêng ở phần sau. [Tài liệu chính thức](https://kkphim.com/api-document)

| Endpoint mẫu | HTTP | Số bản ghi trang / tổng | Tích hợp và màn hình |
| --- | --- | --- | --- |
| `/danh-sach/phim-moi-cap-nhat` | 200 | 24 / 30698 | Trang chủ · Phim mới cập nhật và Khám phá · Poster mẫu HEAD 200 WebP |
| `/v1/api/home` | 200 | 24 / 30698 | Trang chủ · Phim nổi bật và Xem tất cả |
| `/v1/api/danh-sach?page=1` | 200 | 24 / 30698 | Chỉ đối chiếu hợp đồng API · Phiên bản danh sách tổng quát hoặc dự phòng theo loại |
| `/danh-sach/phim-bo` | 200 | 24 / 9372 | Chỉ đối chiếu hợp đồng API · Phiên bản danh sách tổng quát hoặc dự phòng theo loại |
| `/v1/api/danh-sach/phim-le?country=han-quoc&year=2024` | 200 | 24 / 63 | Trang chủ và Khám phá qua truy vấn dùng chung |
| `/phim/duoc-su-tu-su-phan-3` | 200 | — | Chi tiết, danh sách tập · 1 phim; 1 nhóm tập |
| `/phim/id/f1866ba310e552c4ce66dabd2a92617b` | 200 | — | Chỉ đối chiếu hợp đồng API · Tra cứu theo định danh trong Tìm kiếm; điều hướng tiếp theo dùng slug |
| `/tmdb/movie/299534` | 200 (thử lại) | — | Chỉ đối chiếu hợp đồng API · Tra cứu theo định danh trong Tìm kiếm; điều hướng tiếp theo dùng slug |
| `/imdb/title/tt36596650` | 200 | — | Chỉ đối chiếu hợp đồng API · Tra cứu theo định danh trong Tìm kiếm; điều hướng tiếp theo dùng slug |
| `/v1/api/phim/duoc-su-tu-su-phan-3` | 200 | — | Chỉ đối chiếu hợp đồng API · Dự phòng Chi tiết khi route chuẩn không tương thích; đọc data.item.episodes |
| `/v1/api/phim/duoc-su-tu-su-phan-3/images` | 200 | — | Đường bổ sung ảnh nếu ảnh KKPhim được duyệt và bản chi tiết thiếu poster/backdrop · 30 mục hình ảnh |
| `/v1/api/phim/duoc-su-tu-su-phan-3/peoples` | 200 | — | Chỉ đối chiếu hợp đồng API · Bổ sung khi bản Chi tiết thiếu diễn viên hoặc đạo diễn; đọc data.peoples |
| `/v1/api/phim/duoc-su-tu-su-phan-3/keywords` | 200 | — | Chỉ đối chiếu hợp đồng API · Bổ sung từ khóa trên Chi tiết khi bản ghi thiếu thể loại; đọc data.keywords |
| `/the-loai` | 200 | 26 | Danh sách giá trị cho bộ lọc Khám phá · Số giá trị bộ lọc, không phải số phim |
| `/v1/api/the-loai/hanh-dong?page=1` | 200 | 24 / 7751 | Chỉ đối chiếu hợp đồng API · Route dành riêng cho facet được dùng khi nhóm và bộ lọc phù hợp |
| `/quoc-gia` | 200 | 36 | Danh sách giá trị cho bộ lọc Khám phá · Số giá trị bộ lọc, không phải số phim |
| `/v1/api/quoc-gia/han-quoc?year=2024` | 200 | 24 / 207 | Chỉ đối chiếu hợp đồng API · Route dành riêng cho facet được dùng khi nhóm và bộ lọc phù hợp |
| `/nam-phat-hanh` | 200 | 116 | Danh sách giá trị cho bộ lọc Khám phá · Số giá trị bộ lọc, không phải số phim |
| `/v1/api/nam/2024?category=hoat-hinh` | 200 | 5 / 5 | Chỉ đối chiếu hợp đồng API · Route dành riêng cho facet được dùng khi nhóm và bộ lọc phù hợp |
| `/v1/api/tim-kiem?keyword=avengers&limit=10` | 200 | 10 / 14 | Tìm kiếm |
| `/danh-sach/phim-moi-cap-nhat-v2` | 200 | 10 / 30698 | Dự phòng tương thích cho Phim mới cập nhật. Thứ tự gọi bản gốc → v3 → v2. |
| `/danh-sach/phim-moi-cap-nhat-v3` | 200 | 24 / 30698 | Dự phòng tương thích cho Phim mới cập nhật. Thứ tự gọi bản gốc → v3 → v2. |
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

## Hợp đồng kiểm tra lại

Các request chi tiết slug, V1, Home, mới cập nhật v2/v3, Images, Peoples, Keywords và Search có lọc kết hợp đều trả **200 `application/json`** trong lượt mới. Home trả 24 phim, v2 trả 10 và v3 trả 24. Bản V1 dùng `data.item.episodes`, bản gốc dùng `movie` và `episodes`. Mẫu phim kiểm tra có 1 nhóm tập. Images trả 30 mục, Peoples trả 7 và Keywords trả 16. Search kết hợp từ khóa, thể loại, quốc gia, dải năm, thứ tự, ngôn ngữ, trang 2 và `limit=2` trả 2 phim. `/tmdb/tv/220542` trả HTTP 200 JSON và một bản ghi `duoc-su-tu-su-phan-3`. [Mẫu JSON đã loại trường phát, trailer và tóm tắt](app/src/androidTest/assets/kkphim-contract)

| Lượt thử bổ sung | HTTP và kiểu phản hồi | Kết quả |
| --- | --- | --- |
| `sort_field=year&sort_type=asc` | 200 application/json | 24 phim, trang 1 |
| `sort_field=year&sort_type=desc` | 200 application/json | 24 phim, trang 1 |
| `sort_field=_id&sort_type=asc` | 200 application/json | 24 phim, trang 1 |
| `sort_field=_id&sort_type=desc` | 200 application/json | 24 phim, trang 1 |
| `sort_field=modified.time&sort_type=asc` | 200 application/json | 24 phim, trang 1 |
| `sort_field=modified.time&sort_type=desc` | 200 application/json | 24 phim, trang 1 |
| `sort_lang=vietsub` | 200 application/json | 24 phim, trang 1 |
| `sort_lang=thuyet-minh` | 200 application/json | 24 phim, trang 1 |
| `sort_lang=long-tieng` | 200 application/json | 24 phim, trang 1 |
| `limit=10&page=2` | 200 application/json | 10 phim, trang 2 |
| `limit=24&page=2` | 200 application/json | 24 phim, trang 2 |
| `limit=48&page=2` | 200 application/json | 48 phim, trang 2 |
| `limit=64&page=2` | 200 application/json | 64 phim, trang 2 |
| `country=han-quoc&category=hanh-dong&year=2020,2025&page=2&sort_field=year&sort_type=desc&sort_lang=vietsub` | 200 application/json | 24 phim, trang 2 |

## Tích hợp trong ứng dụng

- Home có state và cache theo endpoint và query. Hàng mới cập nhật loại các tựa đang có trong carousel. Các nhóm quốc gia và thể loại dùng route riêng. Home tải trước 4 nhóm đầu và tải những hàng phía dưới khi xuất hiện. OkHttp áp dụng hàng đợi request theo host. Khám phá và Tìm kiếm dùng các tham số đã thử ở trên; Tìm kiếm có debounce và coroutine hủy request cũ. Có thể tìm theo `tt…`, `id:…`, `tmdb:movie:…` hoặc `tmdb:tv:…`.
- Bộ đọc dùng chung xử lý `status=true`, `status="success"`, `success=true`, `items` tại gốc hoặc `data.items` và hai vị trí phân trang. Bản gốc và phiên bản dự phòng có key riêng. Chỉ dùng đường dự phòng cho lỗi tương thích hợp đồng hoặc 404, không gọi đồng thời nhiều phiên bản cho một mục. Dữ liệu bổ sung được truy vấn khi thiếu trường hiện dùng. Biến thể danh sách thể loại/quốc gia V1 vẫn dùng bản gốc tương đương để tránh gọi hai lần.
- Ảnh chấp nhận URL tuyệt đối hoặc tương đối với `pathImage` hay `APP_DOMAIN_CDN_IMAGE`. Bộ cấp quyền ảnh riêng nhận `approved-artwork.json` trong assets, dạng `{version:1,titles:{slug:{poster,backdrop,attribution,license}}}`. Có thể cấp poster và backdrop độc lập. Thư viện tra lại điều kiện ảnh khi khôi phục snapshot cũ. Cờ ảnh KKPhim mặc định tắt. HEAD mẫu WebP từng trả 200, và JSON Images liệt kê các đường dẫn TMDB; hai dữ kiện này xác minh hạ tầng, không xác nhận giấy phép phân phối ảnh.
- Mỗi tập giữ slug, nhãn, tên server, filename và dấu hiệu có HLS hoặc trang nhúng. Link thô của KKPhim không ghi vào Room. Media3 lấy MP4/HLS từ `approved-playback.json`. Mỗi tập có thể có một object nguồn hoặc mảng nguồn đã duyệt. Khi có nhiều nguồn, menu **Nguồn phát** liệt kê chúng. Trình phát giữ mốc thời gian khi chuyển nguồn cùng tập và từ chối phản hồi `text/html`.
- Room giữ schema hiện tại. Snapshot JSON thêm trường tùy chọn cho TMDB/IMDb, tập và server. Danh sách xem, lịch sử và tiến độ cũ được giữ. Cache không dùng để giả lập quyền ảnh hoặc quyền phát. Big Buck Bunny chỉ được mở từ khu vực kiểm thử.

## Phạm vi quyền sử dụng

Tuyên bố của KKPhim ghi dữ liệu và video được tổng hợp ngoài quyền sở hữu hoặc kiểm soát của họ. Chưa có xác nhận cấp quyền cho poster/backdrop, synopsis nguyên văn, trailer hoặc nguồn video của kho KKPhim. Bản debug hiển thị dữ kiện và danh sách tập thật, cùng trạng thái ảnh hoặc phát khi chưa có nguồn được duyệt. Big Buck Bunny dùng bản được cấp phép từ Blender Foundation. [Tài liệu KKPhim](https://kkphim.com/api-document) · [Giấy phép Blender Foundation](https://peach.blender.org/about/)

## Kết quả kiểm thử

- 9/9 unit test và 20/20 kiểm thử Android ở cấu hình kiểm thử đạt. Nhóm Android bao gồm đọc mẫu chi tiết V1 thật sau lỗi 404 ở route slug, giải URL CDN, kiểm tra danh mục nguồn, cache offline/403, Room, HLS, tự chuyển tập, gesture, fullscreen, AppBar và cài đặt.
- Trên bản debug mặc định, emulator hiển thị đủ 18 mục Home, mở đúng danh sách Cổ trang từ Xem tất cả, lọc Tìm kiếm theo Bí Ẩn và Nhật Bản, mở Chi tiết và chọn tập. Phim KKPhim đã chọn hiển thị trạng thái chưa có nguồn được cấp phép.
- Đã mở được Home từ cache khi emulator ở chế độ máy bay và mở lại sau khi khôi phục mạng. Lượt thử MP4 đầu tiên còn tải khi hết thời gian chờ của kịch bản ngắn. Lượt xác minh trên APK bàn giao hiển thị video Big Buck Bunny đang phát qua HTTPS và xác nhận bản ghi Lịch sử sau khi mở lại ứng dụng.
- Bảy bài kiểm thử hợp đồng KKPhim chạy lại trên APK debug bàn giao đều đạt, gồm cả đường dẫn CDN có hoặc thiếu dấu `/` ở cuối.
- Chưa xác nhận live luồng đổi giữa nhiều máy chủ của cùng một tập vì danh mục đã cấp quyền hiện có một nguồn MP4 cho Big Buck Bunny. Bài kiểm thử xác nhận parser giữ hai lựa chọn HTTPS hợp lệ và loại URL HTML.

[Video Home và Khám phá](design-preview/complete-kkphim/complete-kk-home.mp4) · [Bộ lọc Tìm kiếm](design-preview/complete-kkphim/03-bo-loc-tim-kiem.png) · [Chi tiết](design-preview/complete-kkphim/04-chi-tiet.png) · [Danh sách tập](design-preview/complete-kkphim/05-danh-sach-tap.png) · [Trạng thái nguồn phát](design-preview/complete-kkphim/06-trang-thai-nguon-phat.png)

[Video Tìm kiếm, Chi tiết và offline](design-preview/complete-kkphim/complete-kk-flows.mp4) · [Video phát MP4 và Lịch sử trên APK bàn giao](design-preview/complete-kkphim/complete-kk-mp4.mp4)
