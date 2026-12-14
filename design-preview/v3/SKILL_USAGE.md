# CineHub V3 · Nghiên cứu và áp dụng skill

## Bản chạy thử

Mốc sao lưu Git trước thiết kế lại là `backup/pre-v3-complete` (`3d6518d`). Source set `app/src/debug` có launcher **CineHub V3**. Mở launcher trên emulator và dùng biểu tượng **Đổi concept** ở thanh trên. Có thể chọn trực tiếp bằng lệnh sau. Đổi `b` thành `a` hoặc `c` khi cần.

```powershell
.\gradlew.bat :app:installDebug
adb shell am start -S -n com.example.cinehub/.v3.V3Activity --es concept b
```

V3 dùng danh mục mẫu, các hàm lưu phim, theo dõi, tiến độ và trình phát mô phỏng hiện có. Mỗi concept mới gồm Trang chủ, Chi tiết phim và Khám phá. Chức năng phát dẫn đến trình phát mô phỏng hiện có. Khi thu nhỏ, V3 hiện một dải phim với thumbnail theo khung ngang, nhãn phim và tiến độ. Dữ liệu chạy cục bộ.

## Skill thực tế và quyết định triển khai

Đã rà `~/.agents/skills`, `~/.codex/skills`, `~/.codex/skills/.system` và danh mục skill plugin được cấu hình. Các tên cài đặt phù hợp cho Taste và UI/UX Design lần lượt là `design-taste-frontend` và `ui-ux-pro-max`. Hướng dẫn chuyển động đến từ Impeccable và các tham chiếu timing, crop của Remotion Markup. Công cụ đánh giá giao diện dùng Android Emulator vì sản phẩm chạy native.

| Skill trên máy | Nguyên tắc áp dụng | Quyết định trong CineHub |
| --- | --- | --- |
| `C:/Users/DUC THINH/.agents/skills/design-taste-frontend/SKILL.md` | Dùng tư liệu thật, tập trung một điểm nhìn mỗi khung, đồng đều lề | A nhường phần lớn viewport cho ảnh phim thật. B tách một poster đang xem khỏi dải phim phụ. C để khoảng trống và tư liệu nhỏ giữ vai trò nhận diện. |
| `C:/Users/DUC THINH/.agents/skills/brand/SKILL.md` | Nhận diện và giọng điệu thống nhất giữa các màn | Vẽ dấu khung chiếu và chùm sáng mới. Giữ dấu này, Be Vietnam Pro và các nhãn hành động ngắn trên ba concept. |
| `C:/Users/DUC THINH/.agents/skills/frontend-design/SKILL.md` | Dành điểm táo bạo cho một nơi, để typography và cấu trúc phục vụ nội dung | A dùng ảnh sát mép, B dùng trung tâm với poster liền nhau, C dùng hướng đọc từ chữ xuống danh mục. Ba thang tiêu đề dùng cùng font ở 32, 27 và 30 sp với trọng lượng và nhịp khác nhau. |
| `C:/Users/DUC THINH/.agents/skills/ui-ux-pro-max/SKILL.md` | Biểu tượng có nhãn, thứ tự điều hướng rõ, vùng chạm hợp lý và chừa thanh hệ thống | Vùng chạm ưu tiên 48 dp. Cả ba có hành động mở chi tiết bằng nút. Khám phá dùng nhập liệu native hỗ trợ tiếng Việt, bộ lọc, trạng thái rỗng và kết quả có số lượng. Điều hướng xử lý đúng Back. |
| `C:/Users/DUC THINH/.agents/skills/design-system/SKILL.md` và `references/token-architecture.md` | Tách giá trị nền, vai trò và cách dùng theo component | `V3Design.kt` định nghĩa nền trung tính, màu chữ và điểm nhấn theo phim. Poster, nút, thanh điều hướng và khung đọc dùng lại các vai trò đó giữa ba bố cục riêng. |
| `C:/Users/DUC THINH/.agents/skills/impeccable/SKILL.md`, `reference/craft-floor.md` và `reference/animate.md` | Mỗi chuyển động phải làm rõ quan hệ giữa thao tác với màn hình mới. Kiểm tra trên bản render thật. | Chuyển từ ảnh hoặc poster của phim sang đúng ảnh trong Chi tiết. Dùng spring khi nhấn và khi chỉ báo nổi đổi vị trí. Đã xem ảnh emulator để thay ảnh The General rõ hơn và sửa tư liệu nhầm phiên bản của Nosferatu. |
| `C:/Users/DUC THINH/.agents/skills/remotion-markup/SKILL.md` | Chú ý thời điểm cắt, tỷ lệ khung và kiểm tra khung thực khi giao motion | Cắt các đoạn quay emulator theo thao tác thực và giữ tỷ lệ khung điện thoại. MP4 chỉ là video bàn giao, ngoài tài nguyên ứng dụng. |

## Bố cục trên từng màn hình

| Concept | Trang chủ | Chi tiết phim | Khám phá |
| --- | --- | --- | --- |
| **A · Cinematic Immersive** | Taste và Frontend Design đặt ảnh *The General* sát mép, tóm tắt và nút dưới ảnh. Thanh dưới toàn chiều ngang, thấp và phẳng. | Impeccable giữ ảnh đầu trang làm đích chuyển cảnh từ Trang chủ. Tiêu đề và thumbnail dưới ảnh để thông tin phim tách khỏi khung hình. | UI/UX Pro Max dùng lưới poster ba cột, thể loại nhanh có gạch chân và bộ lọc mở theo nhu cầu. |
| **B · Mochy Inspired Adaptive Glass** | Nghiên cứu Mochy áp dụng poster vuốt theo trang, màu theo poster đang chọn và thanh hai mục nổi. Vùng blur được cắt theo kích thước của thanh. | Poster thu về cột trái, thông tin sang cột phải. Nhóm phát và lưu phim ở một lớp kính giới hạn, cho phép mắt theo dõi poster từ màn trước. | Một phim dẫn chiếm toàn hàng phía trên lưới hai cột. Bộ lọc mở CineSheet cha, chọn nhóm sẽ mở lớp con để bối cảnh tìm phim vẫn được giữ. |
| **C · Minimal Premium** | Brand và Frontend Design dùng điều hướng chữ ở đầu, tiêu đề nét nhẹ, một poster ở lề phải và các hàng phim chia bằng đường mảnh. | Typography đọc trước, poster cạnh tiêu đề. Đoạn nội dung nằm giữa hai đường chia, hành động ở phía dưới. | Tham khảo Letterboxd và dùng chỉ mục một cột. Poster 42 × 60 dp, thể loại dưới tựa, năm đứng bên phải và tìm kiếm ở ngay trên danh sách. |

## Nguồn tham khảo

- **Mochy Music.** Đọc trực tiếp các tệp `AppNavigation.kt`, `FrostedGlass.kt`, `SharedElementTransition.kt`, `BottomSheet.kt`, `AppMotion.kt`, `ArtworkPalette.kt` và `ModuleMiniPlayer.kt` từ commit `1d42419`. Cách lấy mẫu vùng kính nhỏ, khóa chia sẻ phần tử theo mục, phân lớp trạng thái và đổi màu theo artwork được triển khai bằng các primitive Compose của CineHub. Không lấy mã hay tài nguyên GPL của Mochy vào dự án. [Mã nguồn và giấy phép](https://github.com/realidkroo/Mochy-Music/tree/1d42419ad781da376f6baec3fd805804ed4062e5)
- **Apple TV.** Tham khảo phân cấp phim nổi bật và nhóm nội dung theo chiều ngang cho A. [Hướng dẫn Home của Apple TV](https://support.apple.com/guide/iphone/personalize-the-home-tab-iphbf1137ac0/ios)
- **Behance.** So sánh khung poster đang xem của Action với cụm dữ liệu phim trong Click. B cho poster trung tâm chiếm chiều cao lớn và đặt thao tác dưới ảnh. A tách dữ liệu phim thành cụm ngắn dưới khung hình. [Action · Online cinema](https://www.behance.net/gallery/210911201/Action-Online-cinema-Mobile-app) · [Click · Online cinema](https://www.behance.net/gallery/186253157/Click-Online-cinema-application)
- **Dribbble.** Tham khảo cách tách hình ảnh nổi bật khỏi công cụ điều hướng trong giao diện streaming tối. B dùng vùng kính nhỏ theo poster, A dùng nền ảnh phim thật sát mép. [Immersive Cinematic Streaming Experience](https://dribbble.com/shots/26771918-Immersive-Cinematic-Streaming-Experience)
- **Letterboxd.** Tham khảo các điểm vào khám phá theo thể loại, năm và sắp xếp tên. C chuyển các điểm vào thành tìm kiếm đầu trang và chỉ mục tuyến tính. [Films trên Letterboxd](https://letterboxd.com/films/) · [Carousel trên ứng dụng](https://support.letterboxd.com/hc/en-us/articles/15269067521935-When-I-first-opened-the-app-it-showed-me-a-full-screen-poster-view-How-can-I-get-back-to-that)

## Ảnh phim

- Tài nguyên có sẵn dùng lại theo [ghi công danh mục hiện có](../CREDITS.md). Các poster Sintel và Big Buck Bunny ghi công Blender Foundation / Blender Institute.
- Khung ngang *The General* được thu nhỏ và chuyển WebP. Nguồn là ảnh quảng bá Buster Keaton trên xe đường ray, 1925 hoặc 1926, public domain theo Commons. [Nguồn ảnh và quyền sử dụng](https://commons.wikimedia.org/wiki/File:Buster_Keaton_drives_a_two-man%2C_railroad_handcar_in_The_General.jpg)
- Nosferatu trong V3 dùng khung ảnh đúng bản 1922, thay cho teaser 2024 gắn nhầm trong danh mục cũ. Ảnh màu xám được cắt theo khung hiển thị và chuyển WebP. [Nguồn ảnh và quyền sử dụng](https://commons.wikimedia.org/wiki/File:Nosferatu.jpg)
- Khung ảnh ngang dùng ảnh tĩnh có nguồn. Với các phim thiếu ảnh ngang, giao diện giữ poster đúng tỷ lệ trên nền trung tính.

## Kiểm tra

Ảnh chụp trên Android Emulator API 37 ở 1080 × 1920. Status bar là của hệ thống Android. Motion chạy trực tiếp bằng Jetpack Compose, gồm shared bounds, poster morph, spring khi nhấn, chuyển màu theo poster, chỉ báo thanh nổi và hai lớp CineSheet. Video ghi lại ứng dụng đang chạy bằng ADB.

Các màn này nằm trong source set debug. Đã chạy `assembleDebug --offline` và đo APK debug ở 13,26 MB. Tài nguyên mới dùng riêng cho debug. Dung lượng APK release và tốc độ khung hình trên thiết bị thật chưa được đo.

