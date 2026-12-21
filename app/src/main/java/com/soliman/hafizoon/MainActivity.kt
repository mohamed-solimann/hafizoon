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
import com.soliman.hafizoon.ui.AppRoot
import com.soliman.hafizoon.ui.HafizoonTheme
import com.soliman.hafizoon.ui.LocalDirection
import com.soliman.hafizoon.ui.directionById

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val quran = Quran(applicationContext)
        val hafiz = Hafiz(applicationContext)

        val demo = intent?.getStringExtra("demo") == "1"
        if (demo) Demo.seed(hafiz, quran, Dates.today())

        val screen = intent?.getStringExtra("screen")
        val direction = directionById(intent?.getStringExtra("theme"))
        window.statusBarColor = direction.bg.value.toInt()
        window.navigationBarColor = direction.surface.value.toInt()
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !direction.dark
            isAppearanceLightNavigationBars = !direction.dark
        }

        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDirection provides direction
            ) {
                HafizoonTheme(direction) {
                    AppRoot(hafiz = hafiz, quran = quran, initial = screen)
                }
            }
        }
    }
}
