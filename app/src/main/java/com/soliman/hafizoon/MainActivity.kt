package com.soliman.hafizoon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Demo
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.SrsStore
import com.soliman.hafizoon.data.WirdSeed
import com.soliman.hafizoon.ui.AppRoot
import com.soliman.hafizoon.ui.HafizoonTheme
import com.soliman.hafizoon.ui.LiquidGlassTheme
import com.soliman.hafizoon.ui.LocalDirection
import com.soliman.hafizoon.ui.directionById

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val quran = Quran(applicationContext)
        val hafiz = Hafiz(applicationContext)
        val srs = SrsStore(applicationContext)

        val demo = intent?.getStringExtra("demo") == "1"
        if (demo) Demo.seed(hafiz, quran, Dates.today())
        WirdSeed.run(srs, hafiz.plan, hafiz.sets, hafiz.reviews)
        if (demo) Demo.seedErrors(srs, Dates.today())

        val screen = intent?.getStringExtra("screen")
        val mode = intent?.getStringExtra("mode")
        val forceAyah = intent?.getStringExtra("ayah")
        val forced = intent?.getStringExtra("theme")

        setContent {
            val settings = hafiz.settings
            val direction = if (forced != null) directionById(forced)
            else if (settings.darkMode) com.soliman.hafizoon.ui.DirGlassDark
            else com.soliman.hafizoon.ui.DirGlassLight
            androidx.compose.runtime.SideEffect {
                window.statusBarColor = direction.bg.value.toInt()
                window.navigationBarColor = direction.bg.value.toInt()
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !direction.dark
                    isAppearanceLightNavigationBars = !direction.dark
                }
            }
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDirection provides direction
            ) {
                LiquidGlassTheme(
                    direction = direction,
                    highContrast = settings.highContrast,
                    reducedMotion = settings.reducedMotion
                ) {
                    AppRoot(hafiz = hafiz, quran = quran, srs = srs, initial = screen, initialMode = mode, forceAyah = forceAyah)
                }
            }
        }
    }
}
