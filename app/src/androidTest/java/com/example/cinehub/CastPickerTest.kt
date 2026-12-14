package com.example.cinehub

import android.Manifest
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.CastConnectionState
import com.example.cinehub.stitch.CastDeviceRepository
import com.example.cinehub.stitch.CastPickerContent
import com.example.cinehub.stitch.CastPickerMedia
import com.example.cinehub.stitch.CastPickerSheet
import com.example.cinehub.stitch.CastRoute
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.DiscoveryState
import com.example.cinehub.stitch.InterfaceLanguage
import com.example.cinehub.stitch.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CastPickerTest {
    @get:Rule val compose = createComposeRule()
    private val media = CastPickerMedia("Sintel", "Tập 1", R.drawable.open_sintel_poster)

    @Test fun opensTheModalWithLiveDiscoveryAndClosesOnSelectingPhone() {
        if (Build.VERSION.SDK_INT >= 37) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.grantRuntimePermission(instrumentation.targetContext.packageName,
                Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
        compose.setContent {
            CineHubTheme(Appearance(theme = ThemeMode.Light)) {
                var open by remember { mutableStateOf(true) }
                val context = LocalContext.current.applicationContext
                val scope = rememberCoroutineScope()
                val repository = remember(context, scope) { CastDeviceRepository(context, scope) }
                val snackbar = remember { SnackbarHostState() }
                if (open) CastPickerSheet(media, repository, true, false, null, snackbar,
                    onDismiss = { open = false }, onPhone = { open = false }, onSelect = {},
                    onRouteConnected = {}, onRouteLost = {})
            }
        }
        compose.onNodeWithText("Phát lên tivi").assertIsDisplayed()
        compose.onNodeWithText("Điện thoại này").performClick()
        compose.onNodeWithText("Phát lên tivi").assertDoesNotExist()
    }

    @Test fun showsEmptyStateAndRetriesDiscoveryInVietnamese() {
        var retries = 0
        compose.setContent {
            CineHubTheme(Appearance(theme = ThemeMode.Dark)) {
                CastPickerContent(media, emptyList(), DiscoveryState.Empty, true, false, null,
                    onPhone = {}, onSelect = {}, onSearchAgain = { retries++ }, onPermission = {})
            }
        }
        compose.onNodeWithText("Phát lên tivi").assertIsDisplayed()
        compose.onNodeWithText("Điện thoại này").assertIsDisplayed()
        compose.onNodeWithText("Kết nối điện thoại và TV vào cùng mạng Wi-Fi.").assertIsDisplayed()
        compose.onNodeWithText("Tìm lại").performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test fun selectsByRouteIdAndDisconnectsInEnglish() {
        var selected: String? = null
        var disconnected = false
        val routes = listOf(
            CastRoute("one", "Living room TV", null, true, CastConnectionState.Connected),
            CastRoute("two", "Bedroom TV", null, false, CastConnectionState.Disconnected),
        )
        compose.setContent {
            CineHubTheme(Appearance(theme = ThemeMode.Light, language = InterfaceLanguage.English)) {
                CastPickerContent(media, routes, DiscoveryState.Devices, true, true, null,
                    onPhone = { disconnected = true }, onSelect = { selected = it }, onSearchAgain = {}, onPermission = {})
            }
        }
        compose.onNodeWithText("Cast to TV").assertIsDisplayed()
        compose.onNodeWithText("Casting", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Bedroom TV").performClick()
        compose.onNodeWithText("Disconnect").performClick()
        compose.runOnIdle {
            assertEquals("two", selected)
            assertEquals(true, disconnected)
        }
    }
}
