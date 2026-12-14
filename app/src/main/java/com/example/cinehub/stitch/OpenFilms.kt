package com.example.cinehub.stitch

import com.example.cinehub.R

internal object OpenFilms {
    const val BunnyId = "open-blender-big-buck-bunny-2008"
    const val BunnyCredit = "© 2008 Blender Foundation / www.bigbuckbunny.org"
    const val BunnyLicense = "https://peach.blender.org/about/"
    private const val SintelId = "open-blender-sintel-2010"
    private const val ElephantsId = "open-blender-elephants-dream-2006"

    data class Credit(val attribution: String, val label: String, val source: String)

    val titles = listOf(Title(
        id = BunnyId, name = "Big Buck Bunny", original = "Big Buck Bunny", year = 2008,
        genre = "Hoạt hình", country = "Hà Lan", synopsis = "", minutes = 10, cast = emptyList(),
        poster = R.drawable.open_bunny_poster, backdrop = R.drawable.open_bunny_backdrop,
        kind = "single", directors = listOf("Sacha Goedegebure"),
    ))

    val licensedCatalog = listOf(
        Title(
            id = SintelId, name = "Sintel", original = "Sintel", year = 2010,
            genre = "Hoạt hình", country = "Hà Lan",
            synopsis = "Sintel kết bạn với một chú rồng con và lên đường tìm lại nó sau khi cả hai bị chia cắt.",
            minutes = 15, cast = listOf("Halina Reijn", "Thom Hoffman"),
            poster = R.drawable.open_sintel_poster, backdrop = R.drawable.open_sintel_backdrop,
            kind = "hoathinh", directors = listOf("Colin Levy"),
        ),
        Title(
            id = ElephantsId, name = "Elephants Dream", original = "Elephants Dream", year = 2006,
            genre = "Hoạt hình", country = "Hà Lan",
            synopsis = "Proog dẫn Emo qua một cỗ máy bí ẩn. Cả hai bất đồng về những gì đang diễn ra quanh mình.",
            minutes = 11, cast = listOf("Tygo Gernandt", "Cas Jansen"),
            poster = R.drawable.open_elephants_poster, backdrop = R.drawable.open_elephants_backdrop,
            kind = "hoathinh", directors = listOf("Bassam Kurdali"),
        ),
    )

    private val credits = mapOf(
        BunnyId to listOf(Credit(BunnyCredit, "Giấy phép CC BY 3.0", BunnyLicense)),
        SintelId to listOf(
            Credit("Phim và khung hình © Blender Foundation / durian.blender.org",
                "Phim và khung hình · CC BY 3.0", "https://durian.blender.org/sharing/"),
            Credit("Poster © Blender Foundation / durian.blender.org",
                "Poster · CC BY 3.0", "https://commons.wikimedia.org/wiki/File:Sintel_poster.jpg"),
        ),
        ElephantsId to listOf(
            Credit("Phim và khung hình © Blender Foundation / Netherlands Media Art Institute",
                "Phim và khung hình · CC BY 2.5", "https://orange.blender.org/page/2/"),
            Credit("Poster © Bassam Kurdali, Andy Goralczyk và Blender Foundation",
                "Poster · CC BY 4.0", "https://commons.wikimedia.org/wiki/File:ElephantsDreamPoster.jpg"),
        ),
    )

    fun creditsFor(id: String): List<Credit> = credits[id].orEmpty()
}
