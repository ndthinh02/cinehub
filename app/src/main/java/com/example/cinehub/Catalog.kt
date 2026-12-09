package com.example.cinehub

import androidx.annotation.DrawableRes
import java.text.Normalizer
import java.util.Locale

internal data class Film(
    val id: String,
    val title: String,
    val original: String,
    val year: Int,
    val country: String,
    val genre: String,
    val language: String,
    val minutes: Int,
    val synopsis: String,
    val cast: List<String>,
    val tint: Long,
    @param:DrawableRes val poster: Int,
    @param:DrawableRes val backdrop: Int = poster,
    val category: String = "Phim lẻ",
    val episodes: Int = 1,
)

internal object MockCatalog {
    val films = listOf(
        Film("metropolis", "Thành phố tương lai", "Metropolis", 1927, "Đức", "Viễn tưởng", "Phim câm", 149,
            "Bên dưới những tòa tháp rực sáng là một thành phố khác do những người thợ vận hành. Freder, con trai nhà cai trị, đi xuống lòng đất và gặp Maria, người đang tìm cách kết nối hai thế giới.",
            listOf("Brigitte Helm", "Gustav Fröhlich", "Alfred Abel"), 0xFFF0B583,
            R.drawable.art_metropolis, R.drawable.art_metropolis_backdrop),
        Film("nosferatu", "Bóng ma Nosferatu", "Nosferatu", 1922, "Đức", "Kinh dị", "Phim câm", 94,
            "Một nhân viên môi giới đến lâu đài của Bá tước Orlok. Khi con tàu của bá tước cập bến, bóng tối dần bao trùm thị trấn.",
            listOf("Max Schreck", "Greta Schröder", "Gustav von Wangenheim"), 0xFFCDD0A3, R.drawable.art_nosferatu),
        Film("general", "Chuyến tàu Tướng quân", "The General", 1926, "Hoa Kỳ", "Hài", "Phim câm", 78,
            "Khi đầu máy và người yêu bị cuốn vào một vụ cướp tàu, chàng lái tàu Johnnie một mình lao theo đường ray.",
            listOf("Buster Keaton", "Marion Mack"), 0xFFE6A78C, R.drawable.art_general),
        Film("caligari", "Nội các bác sĩ Caligari", "Das Cabinet des Dr. Caligari", 1920, "Đức", "Kinh dị", "Phim câm", 77,
            "Một hội chợ mang đến thị trấn vị bác sĩ bí ẩn và người mộng du có thể nhìn thấy tương lai.",
            listOf("Werner Krauss", "Conrad Veidt", "Lil Dagover"), 0xFFE7AA92, R.drawable.art_caligari),
        Film("phantom", "Bóng ma nhà hát", "The Phantom of the Opera", 1925, "Hoa Kỳ", "Kinh dị", "Phim câm", 93,
            "Dưới nhà hát Paris, một nhân vật đeo mặt nạ âm thầm dẫn dắt sự nghiệp của nữ ca sĩ Christine.",
            listOf("Lon Chaney", "Mary Philbin", "Norman Kerry"), 0xFFE6B994, R.drawable.art_phantom),
        Film("night", "Đêm của những xác sống", "Night of the Living Dead", 1968, "Hoa Kỳ", "Kinh dị", "Tiếng Anh", 96,
            "Một nhóm người cố thủ trong căn nhà nông trại khi những người chết bắt đầu sống dậy.",
            listOf("Duane Jones", "Judith O’Dea", "Karl Hardman"), 0xFFCDB8F5, R.drawable.art_night),
        Film("doa", "Hồ sơ D.O.A.", "D.O.A.", 1950, "Hoa Kỳ", "Trinh thám", "Tiếng Anh", 83,
            "Frank Bigelow bước vào đồn cảnh sát để trình báo một vụ giết người. Nạn nhân chính là anh.",
            listOf("Edmond O’Brien", "Pamela Britton"), 0xFFE5CB90, R.drawable.art_doa),
        Film("sintel", "Sintel và rồng nhỏ", "Sintel", 2010, "Hà Lan", "Hoạt hình", "Tiếng Anh", 15,
            "Một cô gái trẻ vượt qua những miền đất lạnh giá để tìm lại chú rồng nhỏ từng đồng hành với mình.",
            listOf("Halina Reijn", "Thom Hoffman"), 0xFFA6DBC6, R.drawable.art_sintel, category = "Anime & hoạt hình"),
        Film("bunny", "Thỏ Buck", "Big Buck Bunny", 2008, "Hà Lan", "Hoạt hình", "Không lời", 10,
            "Một chú thỏ hiền lành quyết định đáp trả nhóm thú nhỏ chuyên quấy rối khu rừng.",
            emptyList(), 0xFFCFDBA4, R.drawable.art_bunny, category = "Anime & hoạt hình"),
        Film("namakura", "Thanh kiếm cùn", "Namakura Gatana", 1917, "Nhật Bản", "Hoạt hình", "Phim câm", 4,
            "Một võ sĩ mua một thanh kiếm mới và sớm nhận ra món đồ mình vừa chọn không như mong đợi.",
            emptyList(), 0xFFE8C796, R.drawable.art_namakura, category = "Anime & hoạt hình"),
        Film("vampires", "Băng đảng bóng đêm", "Les Vampires", 1915, "Pháp", "Trinh thám", "Phim câm", 35,
            "Một phóng viên lần theo dấu vết của băng tội phạm bí ẩn đang thao túng thế giới ngầm Paris.",
            listOf("Musidora", "Édouard Mathé", "Marcel Lévesque"), 0xFFBFC8F2, R.drawable.art_vampires, category = "Phim bộ", episodes = 10),
    )
    val spotlight get() = films.first()
    val recent get() = films.sortedByDescending { it.year }
    fun byId(id: String) = films.firstOrNull { it.id == id }
}

internal fun searchKey(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace('đ', 'd').trim()

internal fun Film.matches(query: String): Boolean {
    val key = searchKey(query)
    return listOf(title, original, genre, country, year.toString()).any { searchKey(it).contains(key) }
}

