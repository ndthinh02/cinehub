# CINEHUB · Nội dung có giấy phép và Shader Lab

## Nguồn phim và ảnh

Big Buck Bunny (2008) là phim mở của Blender Foundation. Điều khoản CC BY 3.0 yêu cầu giữ danh đề cuối khi chiếu cả phim. CINEHUB dùng bản MP4 320 × 180 dài 9:56 từ kho kiểm thử ExoPlayer. Đã đọc metadata của tệp và đối chiếu danh đề cuối ở phút 9:34. Chi tiết phim ghi công và dẫn đến trang giấy phép. [Điều khoản Blender Foundation](https://peach.blender.org/about/) · [Bản MP4](https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4)

Poster lấy từ Blender. Ảnh nền lấy từ khung hình ở giây 52 của bản MP4 do W3C lưu trữ. Cả hai được thu nhỏ và chuyển sang WebP, tổng cộng 86.922 byte. Phim xuất hiện trong carousel và hàng Phim có giấy phép mở trên Trang chủ. Những mục KKPhim chưa có ảnh hoặc nguồn phát được xác minh tiếp tục dùng biểu tượng dự phòng và trạng thái chưa có nguồn phát. [Poster Blender](https://peach.blender.org/wp-content/uploads/poster_bunny_big.jpg) · [Nguồn backdrop](https://media.w3.org/2010/05/bunny/movie.mp4) · [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)

## Phát, thư viện và debug

- `approved-playback.json` đăng ký nguồn theo ID phim và slug tập. Định dạng phiên bản 1 yêu cầu HTTPS, ID nguồn, định dạng MP4 hoặc HLS, URL điều khoản và nội dung ghi công. Mỗi tập cần mục riêng. Có hỗ trợ track WebVTT HTTPS. Bộ đọc giữ tương thích cấu hình cũ đã được duyệt, tải một lần và không lấy link phát từ KKPhim.
- Nút phát trong chi tiết ưu tiên tập đang xem dở. Tiến độ chỉ được khôi phục khi khớp tập và ID nguồn. Chuyển tập tự động thay phiên phát hiện tại khi tập kế tiếp có nguồn. Xem riêng tư áp dụng cho phiên được mở với tùy chọn này.
- Cài đặt của bản debug có mục Kiểm thử → Shader Lab. API 33 trở lên dùng `RuntimeShader` với Compose Canvas. Compose Canvas vẽ gradient tĩnh khi AGSL không khả dụng. Lab dừng cập nhật khung hình khi rời màn hoặc khi giảm chuyển động.
- Đã chuyển dependency Preview sang debug, bỏ 7 màu XML mẫu không có tham chiếu và dọn Activity prototype không đăng ký. Các preview hiện có vẫn được biên dịch. Bộ kiểm thử ghim Espresso 3.7.0 để tương thích với Android API 37.

## Đo API

Lượt đo từ máy phát triển cho bốn yêu cầu GET tới KKPhim đều trả HTTP 200. Danh mục đầu 0,36 s, trang 2 0,49 s, tìm kiếm 0,37 s và chi tiết 0,33 s. Dung lượng JSON từ 5,6 đến 12,9 kB. Các số đo này không gồm thời gian tải ảnh và không đại diện cho các mạng di động khác.

## Kiểm thử

- 9/9 unit test và 18/18 bài kiểm thử Android đạt trên emulator API 37 ở cấu hình thử nghiệm. Các ca bao gồm chọn nguồn theo định danh, HLS 144p/240p, tua, cử chỉ âm lượng và độ sáng, khóa điều khiển, thoát fullscreen về dọc, tự động chuyển tập, Room, các lựa chọn phát và giao diện trong Cài đặt, cùng AppBar khi dừng và đảo chiều cuộn.
- Trên bản debug mặc định, đã phát Big Buck Bunny từ HTTPS, kiểm tra tiến độ trong Đang xem tiếp và phim trong Lịch sử. Mục đã yêu thích còn xuất hiện sau khi mở lại ứng dụng. Trình chọn tệp Android đã lưu một bản sao, mở lại, yêu cầu xác nhận và khôi phục được thư viện. Shader Lab hiển thị AGSL và đổi mẫu trên emulator. Dự phòng Canvas cho API dưới 33 chưa có lượt chạy trên thiết bị tương ứng.

[Trang chủ](01-trang-chu-poster-co-phep.png) · [Phát MP4](02-phat-mp4-blender.png) · [Đang xem tiếp](03-xem-tiep-bunny.png) · [Shader Lab](04-shader-lab-agsl.png) · [Sao lưu và khôi phục](05-sao-luu-va-khoi-phuc.png) · [Yêu thích sau khi mở lại](06-yeu-thich-sau-khi-mo-lai.png) · [Lịch sử](07-lich-su-xem.png)

## Hiệu năng trên emulator API 37

| Tình huống | RAM PSS | CPU từ `top` | Thời gian GPU p50 / p90 | Khung hình trễ |
| --- | ---: | ---: | ---: | ---: |
| Trang chủ đứng yên | 107.547 KiB | 0% | — | — |
| Lượt cuộn Trang chủ | 106.911 KiB | 0% sau khi cuộn | 15 / 20 ms | 64 / 101 |
| Phát MP4 | 119.331 KiB | 84% | — | — |
| Shader Lab đang chạy | 94.355 KiB | 81% | 18 / 23 ms | 39 / 384 |

CPU là mẫu tức thời theo quy ước 100% mỗi lõi. GPU và khung hình trễ từ `dumpsys gfxinfo`, với bộ đếm đặt lại trước lượt cuộn và trước lượt Shader Lab. Hai mẫu GPU dùng khối lượng công việc khác nhau. Emulator còn ghi nhận khung hình trễ khi cuộn. Chưa đo tốc độ khung hình trên điện thoại thật.

APK debug 21.265.745 byte. Mẫu đo sau lượt kiểm tra ghi 68 KiB trong thư mục cache, gồm 16 KiB thư mục ảnh, và 564 KiB dữ liệu Room gồm cả WAL/SHM. Giới hạn bộ đệm Coil trên đĩa là 40 MiB. Room giữ tối đa 48 mục cache danh mục.
