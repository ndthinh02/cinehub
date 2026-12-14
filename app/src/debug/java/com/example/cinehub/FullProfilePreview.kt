package com.example.cinehub

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.Catalog
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.FullProfileScreen
import com.example.cinehub.stitch.SettingsPalette
import com.example.cinehub.stitch.ThemeMode

@Preview(name = "CINEHUB · Hồ sơ", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
private fun FullProfilePreview() {
    val appearance = Appearance(theme = ThemeMode.Dark, localDisplayName = "Thịnh 18cm")
    CineHubTheme(appearance) {
        SettingsPalette {
            FullProfileScreen(appearance, Catalog(), update = {}, back = {}, open = { _, _ -> })
        }
    }
}
