package com.example.cinehub.stitch

import androidx.compose.runtime.Immutable

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appearanceDataStore by preferencesDataStore(name = "cinehub_appearance")

internal enum class ThemeMode(val title: String, val subtitle: String) {
    Dark("Dark Luxury", "Tối sang trọng"),
    Light("Light Luxury", "Sáng thanh lịch"),
    Amoled("AMOLED Black", "Đen tuyệt đối"),
    Midnight("Midnight Blue", "Xanh đêm sâu"),
    System("Theo hệ thống", "Tự động theo cài đặt Android"),
}

internal enum class AccentTone(val title: String, val dark: Long, val light: Long) {
    Gold("Vàng sang trọng", 0xFFC9A96B, 0xFF98743C),
    Red("Đỏ điện ảnh", 0xFFE5484D, 0xFFC62828),
    Purple("Tím hoàng gia", 0xFFA78BFA, 0xFF6D28D9),
    Blue("Xanh đại dương", 0xFF60A5FA, 0xFF1D4ED8),
    Emerald("Xanh ngọc lục bảo", 0xFF34D399, 0xFF047857),
    Silver("Trắng bạc", 0xFFE0E0E0, 0xFF333333),
    Pink("Hồng hoa hồng", 0xFFF472B6, 0xFFBE185D);

    companion object {
        val Default = Silver
    }
}

internal enum class TextSize(val title: String, val factor: Float) {
    Small("Nhỏ", .9f), Normal("Vừa", 1f), Large("Lớn", 1.15f),
}

internal enum class InterfaceFont(val title: String) {
    Roboto("Roboto"), InterCustom("Inter"),
}

internal enum class PosterCorners(val title: String, val radius: Int) {
    Subtle("Nhẹ", 6), Standard("Vừa", 12), Soft("Mềm", 18);
}

internal enum class MotionSpeed(val title: String, val factor: Float) {
    Quarter("0.25×", .25f), Half("0.5×", .5f), Calm("0,75×", .75f),
    Standard("1×", 1f), Quick("1,25×", 1.25f), Fast("1,5×", 1.5f);
}

internal enum class InterfaceLanguage(val title: String) {
    Vietnamese("Tiếng Việt"), English("English"),
}

internal enum class BlurStrength(val title: String, val factor: Float) {
    Low("Nhẹ", .55f), Standard("Vừa", 1f), High("Mạnh", 1.25f);
}

internal enum class LibraryStyle(val title: String) {
    Grid("Lưới"), Compact("Danh sách"), Cinematic("Điện ảnh");
}

internal enum class PlayerStyle(val title: String) {
    Cinematic("Điện ảnh"), Minimal("Tối giản"), Classic("Cổ điển");
}

internal enum class PosterDensity(val title: String, val compactColumns: Int, val railWidth: Int) {
    Large("Lớn", 2, 158), Standard("Tiêu chuẩn", 2, 126), Compact("Thu gọn", 3, 104),
}

internal enum class HomeLayout(val title: String, val heroFraction: Float) {
    Cinematic("Điện ảnh", .75f), Varied("Đa dạng", .71f),
    Compact("Gọn gàng", .65f), Traditional("Tối giản", .69f),
}

internal enum class MotionPreset(val label: String) {
    Full("Đầy đủ"), Balanced("Cân bằng"), Minimal("Tối giản");

    fun options() = when (this) {
        Full -> MotionOptions(this)
        Balanced -> MotionOptions(this)
        Minimal -> MotionOptions(this, reveal = false, favorite = false, contextMenu = false, glass = false)
    }
}

internal data class MotionOptions(
    val preset: MotionPreset = MotionPreset.Balanced,
    val listEntrance: Boolean = true,
    val reveal: Boolean = true,
    val favorite: Boolean = true,
    val contextMenu: Boolean = true,
    val glass: Boolean = true,
    val haptic: Boolean = true,
    val reduced: Boolean = false,
) {
    fun flags() = listOf(listEntrance, reveal, favorite, contextMenu, glass, haptic, reduced)
        .mapIndexed { index, value -> if (value) 1 shl index else 0 }.sum()
}

@Immutable
internal data class Appearance(
    val theme: ThemeMode = ThemeMode.Dark,
    val accent: AccentTone = AccentTone.Default,
    val textSize: TextSize = TextSize.Normal,
    val density: PosterDensity = PosterDensity.Standard,
    val motion: Boolean = true,
    val autoBanner: Boolean = false,
    val homeLayout: HomeLayout = HomeLayout.Varied,
    val motionOptions: MotionOptions = MotionOptions(),
    val episodeLayout: EpisodeLayout = EpisodeLayout.Grid,
    val interfaceFont: InterfaceFont = InterfaceFont.Roboto,
    val posterCorners: PosterCorners = PosterCorners.Standard,
    val motionSpeed: MotionSpeed = MotionSpeed.Calm,
    val blurStrength: BlurStrength = BlurStrength.Standard,
    val heroBlur: Boolean = true,
    val denseNavigationTint: Boolean = false,
    val localDisplayName: String = "",
    val localAvatarUri: String? = null,
    val language: InterfaceLanguage = InterfaceLanguage.Vietnamese,
    val libraryStyle: LibraryStyle = LibraryStyle.Grid,
)

internal data class AppPreferences(
    val appearance: Appearance,
    val onboardingComplete: Boolean,
    val player: PlayerSettings,
)

@Immutable
internal data class PlayerSettings(
    val brightness: Boolean = true,
    val volume: Boolean = true,
    val swipeSeek: Boolean = true,
    val doubleTap: Boolean = true,
    val pinch: Boolean = true,
    val seekSeconds: Int = 10,
    val autoHide: Boolean = true,
    val reduceMotion: Boolean = false,
    val haptic: Boolean = true,
    val privatePlayback: Boolean = false,
    val defaultSpeed: Float = 1f,
    val maxHeight: Int = 0,
    val autoNext: Boolean = false,
    val captions: Boolean = true,
    val style: PlayerStyle = PlayerStyle.Cinematic,
) {
    companion object {
        val jumpOptions = listOf(5, 10, 15, 30)
        val speeds = listOf(.75f, 1f, 1.25f, 1.5f, 2f)
        val videoHeights = listOf(0, 480, 720, 1080)
    }
}

internal class AppearanceStore(context: Context) {
    private val store = context.applicationContext.appearanceDataStore
    private val appContext = context.applicationContext
    private val legacyAppearance by lazy {
        val legacy = appContext.getSharedPreferences("cinehub_prototype", Context.MODE_PRIVATE)
        Appearance(
            theme = legacy.getString("mode", null).asEnum(ThemeMode.Dark),
            accent = when (legacy.getString("accent", null)) {
                "Mint" -> AccentTone.Emerald
                "Lilac" -> AccentTone.Purple
                "Copper" -> AccentTone.Gold
                else -> AccentTone.Default
            },
            motion = !legacy.getBoolean("reduced", false),
        )
    }

    val preferences = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { values ->
        AppPreferences(decode(values), values[onboardingComplete] ?: false, decodePlayer(values))
    }.flowOn(Dispatchers.IO)

    suspend fun completeOnboarding() {
        store.edit { values -> values[onboardingComplete] = true }
    }

    suspend fun updatePlayer(change: (PlayerSettings) -> PlayerSettings) {
        store.edit { values ->
            val next = change(decodePlayer(values))
            values[brightness] = next.brightness
            values[volume] = next.volume
            values[swipeSeek] = next.swipeSeek
            values[doubleTap] = next.doubleTap
            values[pinch] = next.pinch
            values[jumpSeconds] = next.seekSeconds
            values[autoHide] = next.autoHide
            values[reducePlayerMotion] = next.reduceMotion
            values[haptic] = next.haptic
            values[privatePlayback] = next.privatePlayback
            values[defaultSpeed] = (next.defaultSpeed * 100).toInt()
            values[maxHeight] = next.maxHeight
            values[autoNext] = next.autoNext
            values[captions] = next.captions
            values[playerStyle] = next.style.name
        }
    }

    private fun decodePlayer(values: Preferences) = PlayerSettings(
        brightness = values[brightness] ?: true,
        volume = values[volume] ?: true,
        swipeSeek = values[swipeSeek] ?: true,
        doubleTap = values[doubleTap] ?: true,
        pinch = values[pinch] ?: true,
        seekSeconds = values[jumpSeconds]?.takeIf { it in PlayerSettings.jumpOptions } ?: 10,
        autoHide = values[autoHide] ?: true,
        reduceMotion = values[reducePlayerMotion] ?: false,
        haptic = values[haptic] ?: true,
        privatePlayback = values[privatePlayback] ?: false,
        defaultSpeed = values[defaultSpeed]?.div(100f)?.takeIf { it in PlayerSettings.speeds } ?: 1f,
        maxHeight = values[maxHeight]?.takeIf { it in PlayerSettings.videoHeights } ?: 0,
        autoNext = values[autoNext] ?: false,
        captions = values[captions] ?: true,
        style = values[playerStyle].asEnum(PlayerStyle.Cinematic),
    )

    // Changes are applied to the persisted value in a transaction, even for rapid taps.
    suspend fun update(change: (Appearance) -> Appearance) {
        store.edit { values ->
            val next = change(decode(values))
            values[theme] = next.theme.name
            values[accent] = next.accent.name
            values[textSize] = next.textSize.name
            values[density] = next.density.name
            values[motion] = next.motion
            values[autoBanner] = next.autoBanner
            values[homeLayout] = next.homeLayout.name
            values[motionPreset] = next.motionOptions.preset.name
            values[motionFlags] = next.motionOptions.flags()
            values[episodeLayout] = next.episodeLayout.name
            values[interfaceFont] = next.interfaceFont.name
            values[posterCorners] = next.posterCorners.name
            values[motionSpeed] = next.motionSpeed.name
            values[blurStrength] = next.blurStrength.name
            values[heroBlur] = next.heroBlur
            values[denseNavigationTint] = next.denseNavigationTint
            values[localDisplayName] = next.localDisplayName.trim().take(48)
            next.localAvatarUri?.let { values[localAvatarUri] = it } ?: values.remove(localAvatarUri)
            values[language] = next.language.name
            values[libraryStyle] = next.libraryStyle.name
        }
    }

    private fun decode(values: Preferences) = Appearance(
        theme = values[theme].asEnum(legacyAppearance.theme),
        accent = values[accent].asEnum(legacyAppearance.accent),
        textSize = values[textSize].asEnum(TextSize.Normal),
        density = values[density].asEnum(PosterDensity.Standard),
        motion = values[motion] ?: legacyAppearance.motion,
        autoBanner = values[autoBanner] ?: false,
        homeLayout = values[homeLayout].asEnum(HomeLayout.Varied),
        motionOptions = decodeMotion(values),
        episodeLayout = values[episodeLayout].asEnum(EpisodeLayout.Grid),
        interfaceFont = values[interfaceFont].asEnum(InterfaceFont.Roboto),
        posterCorners = values[posterCorners].asEnum(PosterCorners.Standard),
        motionSpeed = values[motionSpeed].asEnum(MotionSpeed.Calm),
        blurStrength = values[blurStrength].asEnum(BlurStrength.Standard),
        heroBlur = values[heroBlur] ?: true,
        denseNavigationTint = values[denseNavigationTint] ?: false,
        localDisplayName = values[localDisplayName].orEmpty(),
        localAvatarUri = values[localAvatarUri],
        language = values[language].asEnum(InterfaceLanguage.Vietnamese),
        libraryStyle = values[libraryStyle].asEnum(LibraryStyle.Grid),
    )

    private fun decodeMotion(values: Preferences): MotionOptions {
        val preset = values[motionPreset].asEnum(MotionPreset.Balanced)
        val flags = values[motionFlags] ?: return preset.options()
        fun enabled(index: Int) = flags and (1 shl index) != 0
        return MotionOptions(preset, enabled(0), enabled(1), enabled(2), enabled(3), enabled(4), enabled(5), enabled(6))
    }

    private companion object {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val textSize = stringPreferencesKey("text_size")
        val density = stringPreferencesKey("poster_density")
        val motion = booleanPreferencesKey("motion")
        val autoBanner = booleanPreferencesKey("auto_banner")
        val homeLayout = stringPreferencesKey("home_layout")
        val motionPreset = stringPreferencesKey("motion_preset")
        val motionFlags = intPreferencesKey("motion_flags")
        val episodeLayout = stringPreferencesKey("episode_layout")
        val interfaceFont = stringPreferencesKey("interface_font")
        val posterCorners = stringPreferencesKey("poster_corners")
        val motionSpeed = stringPreferencesKey("motion_speed")
        val blurStrength = stringPreferencesKey("blur_strength")
        val heroBlur = booleanPreferencesKey("hero_blur")
        val denseNavigationTint = booleanPreferencesKey("dense_navigation_tint")
        val localDisplayName = stringPreferencesKey("local_display_name")
        val localAvatarUri = stringPreferencesKey("local_avatar_uri")
        val language = stringPreferencesKey("interface_language")
        val libraryStyle = stringPreferencesKey("library_style")
        val playerStyle = stringPreferencesKey("player_style")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val brightness = booleanPreferencesKey("player_brightness")
        val volume = booleanPreferencesKey("player_volume")
        val swipeSeek = booleanPreferencesKey("player_swipe_seek")
        val doubleTap = booleanPreferencesKey("player_double_tap")
        val pinch = booleanPreferencesKey("player_pinch")
        val jumpSeconds = intPreferencesKey("player_jump_seconds")
        val autoHide = booleanPreferencesKey("player_auto_hide")
        val reducePlayerMotion = booleanPreferencesKey("player_reduce_motion")
        val haptic = booleanPreferencesKey("player_haptic")
        val privatePlayback = booleanPreferencesKey("private_playback")
        val defaultSpeed = intPreferencesKey("player_default_speed")
        val maxHeight = intPreferencesKey("player_max_height")
        val autoNext = booleanPreferencesKey("player_auto_next")
        val captions = booleanPreferencesKey("player_captions")
    }
}

private inline fun <reified T : Enum<T>> String?.asEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default
