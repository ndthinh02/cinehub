# Sử dụng skill · CineHub Mochy Rebuild

Các hướng dẫn được đọc ở thư mục skill cục bộ, sau đó đối chiếu với video và mã nguồn Mochy. Các nguyên tắc web được áp dụng ở cấp phân cấp, bố cục và chuyển động. Màn hình và thao tác được kiểm tra trên Android Emulator.

| Đường dẫn đã đọc | Nguyên tắc được áp dụng | Quyết định trong bản dựng |
| --- | --- | --- |
| `C:/Users/DUC THINH/.agents/skills/design-taste-frontend/SKILL.md` | Nội dung dẫn dắt bố cục. Đặt các vùng theo nhiệm vụ của màn hình, loại bỏ khối trang trí dư. | Home dùng dãy phim và mục Đang xem ngay sau phần nổi bật. Search hiển thị nội dung khám phá ngay dưới ô nhập. |
| `C:/Users/DUC THINH/.agents/skills/brand/SKILL.md` | Nhận diện xuyên suốt và nội dung phù hợp với sản phẩm. | Profile dùng thẻ thành viên điện ảnh CineHub, tên tiếng Việt và biểu tượng phim. Settings dùng nhãn của trình phát video và dữ liệu cục bộ. |
| `C:/Users/DUC THINH/.agents/skills/frontend-design/SKILL.md` | Quan sát nguồn tham chiếu, tạo cấu trúc có chủ ý và rà bản render. | Search lấy mẫu ô tìm kiếm và thẻ hai cột từ video. Home lấy mật độ từ mã nguồn. Profile đặt thẻ kim loại sáng trên nền trung tính, dùng dấu hiệu riêng của CineHub. |
| `C:/Users/DUC THINH/.agents/skills/ui-ux-pro-max/SKILL.md` | Ô nhập dễ tìm, trạng thái rõ và icon có nhãn cho công nghệ hỗ trợ. | Library có tìm kiếm và bộ lọc nằm cùng cụm, Settings có mô tả ngắn từng nhóm và mọi biểu tượng điều hướng có nhãn tiếng Việt. |
| `C:/Users/DUC THINH/.agents/skills/design-system/SKILL.md` | Dùng token ngữ nghĩa và chia sẻ primitive giữa các màn. | Chung nền, bề mặt, màu chữ, màu nhấn thích ứng và cấp chữ Be Vietnam Pro. Search và Library dùng cùng ô tìm kiếm. Profile và Settings dùng cùng dòng hành động. |
| `C:/Users/DUC THINH/.agents/skills/impeccable/SKILL.md` · `reference/animate.md` | Chuyển động diễn đạt quan hệ giữa thành phần, dùng spring theo thao tác và có chế độ giảm chuyển động. | Poster Home và kết quả Search đi tới ảnh trong bảng phim. Tab điều hướng dùng spring. Cài đặt có hai lớp bảng, một tùy chọn giảm chuyển động và tùy chọn haptic. |
| `C:/Users/DUC THINH/.agents/skills/remotion-markup/SKILL.md` | Kiểm tra hình động theo khung hình, giữ đúng tỷ lệ của nguồn video. | FFmpeg dùng ngoài ứng dụng để trích khung hình tham chiếu và kiểm tra video đã quay. Demo được ghi trực tiếp trên emulator bằng ADB. |
