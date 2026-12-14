package com.example.cinehub.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val profile = BaselineProfileRule()

    @Test
    fun startup() = profile.collect(packageName = APP, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        device.finishOnboarding()
    }

    @Test
    fun switchTabsAndExpandProfile() = profile.collect(packageName = APP) {
        pressHome()
        startActivityAndWait()
        device.finishOnboarding()
        device.tapLabel("Tìm kiếm", "Search")
        device.tapLabel("Thư viện", "Library")
        device.tapLabel("Cài đặt", "Settings")
        device.tapLabel("Hồ sơ và thống kê", "Profile and statistics")
        device.tapLabel("Chỉnh sửa hồ sơ", "Edit profile")
        device.waitForIdle()
        device.pressBack()
        device.waitForIdle()
    }

    private fun UiDevice.finishOnboarding() {
        val skip = label("Bỏ qua", "Skip")
        val settings = label("Cài đặt", "Settings")
        check(wait(Until.hasObject(By.text(Pattern.compile("${skip.pattern()}|${settings.pattern()}"))), TIMEOUT)) {
            "CINEHUB did not reach onboarding or the navigation bar."
        }
        findObject(By.text(skip))?.click()
        check(wait(Until.hasObject(By.text(settings)), TIMEOUT)) { "The navigation bar did not appear." }
    }

    private fun UiDevice.tapLabel(vietnamese: String, english: String) {
        val pattern = label(vietnamese, english)
        val view = wait(Until.findObject(By.text(pattern)), TIMEOUT)
            ?: wait(Until.findObject(By.desc(pattern)), TIMEOUT)
        checkNotNull(view) { "Could not find $vietnamese / $english." }.click()
        waitForIdle()
    }

    private fun label(first: String, second: String): Pattern =
        Pattern.compile("(?:${Pattern.quote(first)}|${Pattern.quote(second)})")

    private companion object {
        const val APP = "com.example.cinehub"
        const val TIMEOUT = 12_000L
    }
}
