package com.example.cinehub

import com.example.cinehub.stitch.Catalog
import com.example.cinehub.stitch.Episode
import com.example.cinehub.stitch.PlaybackSource
import com.example.cinehub.stitch.SeekPreviewSource
import com.example.cinehub.stitch.SubtitleSource
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.WatchSample

internal fun loadStitchCatalog(): Catalog {
    val episodes = listOf(
        Episode(1, "Cái đầu bị mất", "33 phút", "Một nhà báo bắt đầu điều tra dấu vết của băng tội phạm."),
        Episode(2, "Chiếc nhẫn đầu độc", "15 phút", "Một chiếc nhẫn bí ẩn khiến cuộc điều tra rẽ hướng."),
        Episode(3, "Mật mã đỏ", "42 phút", "Những dòng mật mã dẫn tới một căn phòng kín."),
        Episode(4, "Bóng ma", "30 phút", "Những người theo dõi bí mật tìm cách đánh lạc hướng cuộc điều tra."),
    )
    val titles = MockCatalog.films.map { film ->
        val backdrop = when (film.id) {
            "nosferatu" -> R.drawable.v3_nosferatu_frame
            "general" -> R.drawable.v3_general_frame
            else -> film.backdrop
        }
        Title(film.id, film.title, film.original, film.year, film.genre, film.country,
            film.synopsis, film.minutes, film.cast, film.poster, backdrop,
            if (film.id == "vampires") episodes else emptyList())
    }
    fun title(id: String) = titles.first { it.id == id }

    return Catalog(
        titles = titles,
        resume = listOf(
            WatchSample(title("metropolis"), .48f, "Còn 77 phút"),
            WatchSample(title("nosferatu"), .71f, "Còn 27 phút"),
            WatchSample(title("vampires"), .38f, "Tập 3 · Còn 26 phút", 3),
        ),
        initialSaved = listOf("metropolis", "vampires", "nosferatu", "general", "sintel", "doa"),
        sample = true,
        previewMedia = PlaybackSource(
            uri = "asset:///cinehub-player-test.mp4",
            subtitles = listOf(
                SubtitleSource("asset:///cinehub-player-test-vi.vtt", "vi", "Tiếng Việt"),
                SubtitleSource("asset:///cinehub-player-test-en.vtt", "en", "Tiếng Anh"),
            ),
            testMedia = true,
            seekPreview = SeekPreviewSource("cinehub-player-preview", intervalSeconds = 5),
        ),
    )
}
