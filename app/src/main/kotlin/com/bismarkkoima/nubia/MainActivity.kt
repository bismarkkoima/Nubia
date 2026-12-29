package com.bismarkkoima.nubia

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.IntentCompat

private val colors = lightColorScheme(
    primary = Nile, onPrimary = Color.White, background = Sand, onBackground = Ink, surface = Sand, onSurface = Ink,
    onSurfaceVariant = Color(0xFF4A443B), surfaceVariant = Color(0xFFBDB5A5), outline = Color(0xFF6F685B),
)

private val type = Typography().run {
    fun serif(t: TextStyle, size: Int, weight: FontWeight = FontWeight.Normal) =
        t.copy(fontFamily = Serif, fontWeight = weight, fontSize = size.sp, letterSpacing = 0.sp)
    copy(
        titleMedium = serif(titleMedium, 18, FontWeight.SemiBold), labelLarge = serif(labelLarge, 15), labelMedium = serif(labelMedium, 13),
        bodyLarge = serif(bodyLarge, 16), bodyMedium = serif(bodyMedium, 15), bodySmall = serif(bodySmall, 13),
    )
}

class MainActivity : ComponentActivity() {
    private val model: EditorModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        setContent { NubiaApp(model) }
        if (savedInstanceState == null) receive(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(i: Intent) {
        val uri = when (i.action) {
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)
            Intent.ACTION_EDIT -> i.data
            else -> null
        }
        if (uri != null) model.open(uri)
    }
}

@Composable
fun NubiaApp(model: EditorModel) {
    MaterialTheme(colors, typography = type) {
        Surface(Modifier.fillMaxSize(), color = Desk, contentColor = Ink) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                when (model.screen) {
                    Screen.HOME -> HomeScreen(model)
                    Screen.EDITOR -> EditorScreen(model)
                    Screen.COLLAGE -> CollageScreen(model)
                }
                val snack = remember { SnackbarHostState() }
                LaunchedEffect(model.message) {
                    val m = model.message ?: return@LaunchedEffect
                    snack.showSnackbar(m)
                    if (model.message == m) model.message = null
                }
                SnackbarHost(snack, Modifier.align(Alignment.TopCenter)) { d ->
                    Text(d.visuals.message, Modifier.padding(12.dp).fillMaxWidth().bevel(face = Color(0xFFFFF6CF)).padding(14.dp), Ink)
                }
            }
            model.busy?.let { label ->
                Dialog({}) {
                    Window95("Please wait") {
                        Column(Modifier.fillMaxWidth().padding(20.dp), Arrangement.spacedBy(14.dp)) {
                            Text(label)
                            LinearProgressIndicator(Modifier.fillMaxWidth().height(16.dp).bevel(false).padding(3.dp), color = Nile, trackColor = Color.Transparent)
                        }
                    }
                }
            }
        }
    }
}
