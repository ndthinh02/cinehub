package com.example.cinehub

import android.content.Context
import android.content.Intent
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import com.example.cinehub.stitch.*

internal fun shaderLabAction(context: Context): (() -> Unit)? = { context.startActivity(Intent(context, ShaderLabActivity::class.java)) }

class ShaderLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = AppearanceStore(this).preferences
        setContent {
            val values by preferences.collectAsState(initial = AppPreferences(Appearance(), true, PlayerSettings()))
            CineHubTheme(values.appearance) {
                val palette = LocalCinePalette.current
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = palette.light
                        isAppearanceLightNavigationBars = palette.light
                    }
                }
                Column(Modifier.fillMaxSize().background(palette.surfaces.background).safeDrawingPadding()) {
                    TopBar("Shader Lab", ::finish)
                    ShaderLab()
                }
            }
        }
    }
}

@Composable
private fun ShaderLab() {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current.enabled
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var running by remember { mutableStateOf(false) }
    var alternate by remember { mutableStateOf(false) }
    val phase = remember { mutableFloatStateOf(0f) }
    val agsl = if (Build.VERSION.SDK_INT >= 33) remember { createShader() } else null
    val brush = remember(agsl) { agsl?.let(::ShaderBrush) }
    LaunchedEffect(running, motion, agsl, lifecycle) {
        if (!running || !motion || agsl == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastFrame = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                phase.floatValue = (phase.floatValue + (now - lastFrame) / 1_000_000_000f) % 60f
                lastFrame = now
            }
        }
    }
    Column(Modifier.padding(CineSpace.margin), verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        Text(if (brush == null) "Compose Canvas · chế độ tương thích" else "Compose Canvas · AGSL", CineType.label)
        Canvas(Modifier.fillMaxWidth().height(260.dp).testTag("shader-canvas")) {
            if (Build.VERSION.SDK_INT >= 33 && agsl != null && brush != null) {
                agsl.setFloatUniform("resolution", size.width, size.height)
                agsl.setFloatUniform("phase", phase.floatValue)
                agsl.setFloatUniform("pattern", if (alternate) 1f else 0f)
                drawRect(brush)
            } else {
                drawRect(Brush.radialGradient(listOf(palette.accent, palette.surfaces.background),
                    center = Offset(size.width * if (alternate) .72f else .28f, size.height * .42f)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Button(if (running) "Tạm dừng" else "Chạy hiệu ứng", { running = !running }, enabled = motion && agsl != null)
            Button("Đổi mẫu", { alternate = !alternate }, filled = false)
        }
        if (!motion) Text("Đang dùng chế độ giảm chuyển động.", CineType.labelSmall)
    }
}

@RequiresApi(33)
private fun createShader(): RuntimeShader? = runCatching {
    RuntimeShader("""
        uniform float2 resolution;
        uniform float phase;
        uniform float pattern;
        half4 main(float2 xy) {
            float2 p = (xy - resolution * 0.5) / max(1.0, resolution.y);
            float x = p.x + 0.09 * sin(phase * 1.4 + p.y * 7.0);
            float band = exp(-9.0 * abs(x + p.y * 0.65));
            float rings = pow(0.5 + 0.5 * cos(length(p) * 36.0 - phase * 3.0), 7.0);
            float shade = mix(band, rings * exp(-2.4 * length(p)), pattern);
            return half4(half3(0.035, 0.038, 0.052) + half(shade) * half3(0.78, 0.54, 0.24), 1.0);
        }
    """.trimIndent())
}.getOrNull()
