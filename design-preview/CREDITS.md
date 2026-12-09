# Nguồn tham khảo và quyền sử dụng

## Mochy Music

Đã đọc cây mã nguồn công khai tại [commit 1d42419](https://github.com/realidkroo/Mochy-Music/tree/1d42419ad781da376f6baec3fd805804ed4062e5) dưới [GPL-3.0](https://github.com/realidkroo/Mochy-Music/blob/1d42419ad781da376f6baec3fd805804ed4062e5/LICENSE). Mã và tài nguyên CineHub được triển khai riêng.

| Phần nghiên cứu | Áp dụng trong CineHub |
| --- | --- |
| `MainActivity`, `AppNavigation`, `ModuleNavBarMotion` | NavHost, chuyển thẻ có trạng thái, chỉ báo thanh nổi. |
| `SharedElementTransition`, `AppMotion`, `BottomSheet` | Khóa ảnh theo nguồn mở, spring tập trung, chuyển cảnh theo tốc độ. |
| `ArtworkPalette`, `LookTheme`, `BlurCapability` | Tông màu mẫu theo phim, preset sáng/tối, hiệu ứng làm mờ có thể tắt. |
| `FrostedGlass`, `GlassKit`, `ProgressiveBlur` | Bề mặt điều hướng đục nhẹ và blur giới hạn ở lớp màu nhỏ. |
| `BottomSheetPlayer`, các thành phần haptic và mini player | Tùy chọn lồng lớp, trình phát thu nhỏ, haptic ở nút chính và chuyển thẻ. |

Manifest của APK đính kèm xác nhận đây là Mochy cho ARM64, gói `com.mochy.mochymusic`. Phần nghiên cứu triển khai dùng repository công khai.

## Tài nguyên phim

Các tệp nguồn dưới đây được thu nhỏ và chuyển sang WebP để dùng ngoại tuyến. Poster được cắt theo khung nhìn trong giao diện.

| Tài nguyên | Tác giả hoặc nhà phát hành theo nguồn | Quyền theo nguồn |
| --- | --- | --- |
| [Metropolis – poster](https://commons.wikimedia.org/wiki/File:Boris_Bilinski_-_Filmplakat_f%C3%BCr_Metropolis.jpg) | Boris Bilinsky | Public domain |
| [Metropolis – ảnh bối cảnh](https://commons.wikimedia.org/wiki/File:Set_photograph_from_%22Metropolis%22_(1927).jpg) | Horst von Harbou | Public domain |
| [Nosferatu](https://commons.wikimedia.org/wiki/File:Nosferatu_Poster.jpg) | Xem hồ sơ gốc trên Commons | Public domain theo ghi chú Commons |
| [The General](https://commons.wikimedia.org/wiki/File:The_General_(1926)_-_Movie_Poster_2.png) | United Artists | Public domain tại Hoa Kỳ |
| [Das Cabinet des Dr. Caligari](https://commons.wikimedia.org/wiki/File:Das_Kabinett_des_Doktor_Caligari_1920_Poster.jpg) | Xem hồ sơ gốc trên Commons | Public domain theo ghi chú Commons |
| [The Phantom of the Opera](https://commons.wikimedia.org/wiki/File:Phantom_of_the_opera_1925_poster.jpg) | Universal Pictures | Public domain tại Hoa Kỳ |
| [Night of the Living Dead](https://commons.wikimedia.org/wiki/File:Night_Of_The_Living_Dead_(1968)_-_Poster.jpg) | Continental Distributing / Image Ten | Public domain tại Hoa Kỳ |
| [D.O.A.](https://commons.wikimedia.org/wiki/File:D.O.A._(1950_poster).jpg) | United Artists | Public domain tại Hoa Kỳ |
| [Sintel](https://commons.wikimedia.org/wiki/File:Sintel_poster.jpg) | © Blender Foundation / Durian Open Movie Project | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| [Big Buck Bunny](https://commons.wikimedia.org/wiki/File:Big_buck_bunny_poster_big.jpg) | © Blender Foundation / Blender Institute, www.bigbuckbunny.org | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| [Les Vampires](https://commons.wikimedia.org/wiki/File:Les_Vampires_-_Tamagno.jpg) | Francisco Tamagno | Public domain theo ghi chú Commons |
| [Namakura Gatana](https://commons.wikimedia.org/wiki/File:Namakura-gatana_(1917)_toy_movie_filmstrip%E2%80%94single_frame.png) | Jun’ichi Kōuchi | Khung hình gốc, public domain theo Commons |

