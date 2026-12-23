package com.soliman.hafizoon.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Portion
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.SrsStore

sealed class Dest {
    data object Home : Dest()
    data object Plan : Dest()
    data object Review : Dest()
    data object Sets : Dest()
    data object Stats : Dest()
    data object Settings : Dest()
    data object Wird : Dest()
    data object Errors : Dest()
    data object Extra : Dest()
    data class Memorize(
        val surah: Int,
        val from: Int,
        val to: Int,
        val portionId: String?,
        val setId: String?
    ) : Dest()

    data class ReviewFlow(val itemId: String) : Dest()
}

@Composable
fun AppRoot(hafiz: Hafiz, quran: Quran, srs: SrsStore, initial: String? = null, initialMode: String? = null, forceAyah: String? = null) {
    val stack = remember { mutableStateListOf<Dest>() }
    var ready by remember { mutableStateOf(false) }
    if (!ready) {
        ready = true
        val start = when (initial) {
            "plan" -> Dest.Plan
            "review" -> Dest.Review
            "sets" -> Dest.Sets
            "stats" -> Dest.Stats
            "wird" -> Dest.Wird
            "errors" -> Dest.Errors
            "extra" -> Dest.Extra
            "settings" -> Dest.Settings
            "memorize" -> {
                val p = hafiz.plan?.portions?.firstOrNull { !it.done } ?: hafiz.plan?.portions?.firstOrNull()
                if (p != null) Dest.Memorize(p.surah, p.from, p.to, p.id, null) else Dest.Home
            }
            "reviewflow" -> {
                val item = hafiz.dueReviews().firstOrNull()
                if (item != null) Dest.ReviewFlow(item.id) else Dest.Review
            }
            else -> Dest.Home
        }
        if (start != Dest.Home) stack.add(Dest.Home)
        stack.add(start)
    }

    val current = stack.lastOrNull() ?: Dest.Home
    val tabbed = current is Dest.Home || current is Dest.Plan || current is Dest.Review ||
        current is Dest.Sets || current is Dest.Stats

    BackHandler(enabled = stack.size > 1) {
        stack.removeAt(stack.size - 1)
    }

    val dir = LocalDirection.current
    val glassy = dir.look == Look.Glass
    Box(Modifier.fillMaxSize()) {
    if (glassy) LiquidBackdrop(dir)
    Scaffold(
        containerColor = if (glassy) Color.Transparent else dir.bg,
        bottomBar = {
            if (tabbed) {
                if (dir.look == Look.Glass) {
                    GlassNavBar(current = current, onPick = { dest ->
                        stack.clear()
                        stack.add(dest)
                    })
                } else BottomBar(
                    current = current,
                    onPick = { dest ->
                        stack.clear()
                        stack.add(dest)
                    }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            when (val d = current) {
                is Dest.Home -> if (dir.look == Look.Glass) HomeGlass(
                    hafiz = hafiz,
                    quran = quran,
                    onStartMemorize = { p: Portion ->
                        stack.add(Dest.Memorize(p.surah, p.from, p.to, p.id, null))
                    },
                    onOpenPlan = { stack.add(Dest.Plan) },
                    onOpenReview = { stack.add(Dest.Review) },
                    onOpenSets = { stack.add(Dest.Sets) },
                    onOpenStats = { stack.add(Dest.Stats) },
                    onOpenSettings = { stack.add(Dest.Settings) },
                    srs = srs,
                    onOpenWird = { stack.add(Dest.Wird) },
                    onOpenErrors = { stack.add(Dest.Errors) }
                ) else HomeV2(
                    hafiz = hafiz,
                    quran = quran,
                    onStartMemorize = { p: Portion ->
                        stack.add(Dest.Memorize(p.surah, p.from, p.to, p.id, null))
                    },
                    onOpenPlan = { stack.add(Dest.Plan) },
                    onOpenReview = { stack.add(Dest.Review) },
                    onOpenSets = { stack.add(Dest.Sets) },
                    onOpenStats = { stack.add(Dest.Stats) },
                    onOpenSettings = { stack.add(Dest.Settings) }
                )

                is Dest.Plan -> PlanScreen(
                    hafiz = hafiz,
                    quran = quran,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                    onStartMemorize = { p ->
                        stack.add(Dest.Memorize(p.surah, p.from, p.to, p.id, null))
                    }
                )

                is Dest.Review -> ReviewScreen(
                    hafiz = hafiz,
                    quran = quran,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                    onOpenItem = { item -> stack.add(Dest.ReviewFlow(item.id)) }
                )

                is Dest.Sets -> SetsScreen(
                    hafiz = hafiz,
                    quran = quran,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                    onOpenSet = { s ->
                        stack.add(Dest.Memorize(s.surah, s.from, s.to, null, s.id))
                    }
                )

                is Dest.Stats -> StatsScreen(
                    hafiz = hafiz,
                    quran = quran,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) }
                )

                is Dest.Wird -> WirdScreen(
                    hafiz = hafiz,
                    quran = quran,
                    srs = srs,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                    initialMode = when (initialMode) {
                        "first" -> HideMode.FirstLetter
                        "words" -> HideMode.Words
                        else -> HideMode.Whole
                    },
                    forceAyah = forceAyah,
                    onOpenErrors = { stack.add(Dest.Errors) },
                    onOpenExtra = { stack.add(Dest.Extra) }
                )

                is Dest.Extra -> ExtraMemorizeScreen(
                    hafiz = hafiz,
                    quran = quran,
                    srs = srs,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                    onOpenWird = {
                        stack.clear()
                        stack.add(Dest.Home)
                        stack.add(Dest.Wird)
                    }
                )

                is Dest.Errors -> ErrorLogScreen(
                    hafiz = hafiz,
                    quran = quran,
                    srs = srs,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) }
                )

                is Dest.Settings -> SettingsScreen(
                    hafiz = hafiz,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) }
                )

                is Dest.Memorize -> MemorizeV2(
                    hafiz = hafiz,
                    quran = quran,
                    surah = d.surah,
                    from = d.from,
                    to = d.to,
                    portionId = d.portionId,
                    setId = d.setId,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                    onFinished = {
                        stack.clear()
                        stack.add(Dest.Home)
                    }
                )

                is Dest.ReviewFlow -> {
                    val item = hafiz.reviews.firstOrNull { it.id == d.itemId }
                    if (item == null) {
                        stack.removeAt(stack.size - 1)
                    } else {
                        ReviewFlowScreen(
                            hafiz = hafiz,
                            quran = quran,
                            item = item,
                            onBack = { if (stack.size > 1) stack.removeAt(stack.size - 1) },
                            onGraded = { if (stack.size > 1) stack.removeAt(stack.size - 1) }
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun BottomBar(current: Dest, onPick: (Dest) -> Unit) {
    val d = LocalDirection.current
    Surface(color = d.surface, shadowElevation = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NavItem("اليوم", Ico.Home, current is Dest.Home) { onPick(Dest.Home) }
            NavItem("الخطة", Ico.Book, current is Dest.Plan) { onPick(Dest.Plan) }
            NavItem("المراجعة", Ico.Refresh, current is Dest.Review) { onPick(Dest.Review) }
            NavItem("آياتي", Ico.Bookmark, current is Dest.Sets) { onPick(Dest.Sets) }
            NavItem("تقدمي", Ico.Chart, current is Dest.Stats) { onPick(Dest.Stats) }
        }
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val d = LocalDirection.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) d.accent.copy(alpha = 0.18f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) d.primary else d.muted,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = if (selected) d.primary else d.muted
        )
    }
}
