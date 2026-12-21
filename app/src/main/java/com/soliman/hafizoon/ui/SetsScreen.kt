package com.soliman.hafizoon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.data.AyahSet
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran

@Composable
fun SetsScreen(
    hafiz: Hafiz,
    quran: Quran,
    onBack: () -> Unit,
    onOpenSet: (AyahSet) -> Unit
) {
    val pal = LocalPal.current
    var showAdd by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AyahSet?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        HeaderBar(
            title = "آياتي",
            subtitle = "آيات تحفظها بنفسك بعيدًا عن خطتك",
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(pal.accent)
                        .clickable { showAdd = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Ico.Add, contentDescription = "إضافة", tint = pal.primary)
                }
            }
        )

        if (hafiz.sets.isEmpty()) {
            EmptyBox(
                title = "لا توجد آيات محددة",
                text = "اختر سورة ونطاق آيات لحفظها بشكل مستقل عن خطة الحفظ الأساسية.",
                actionLabel = "أضف آيات",
                onAction = { showAdd = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(Modifier.height(12.dp)) }
                items(hafiz.sets) { set ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, pal.line, RoundedCornerShape(16.dp))
                            .clickable { onOpenSet(set) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (set.memorized) pal.accent.copy(alpha = 0.22f) else pal.surfaceAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("۞", color = pal.primary, fontSize = 18.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    quran.rangeText(set.surah, set.from, set.to),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = pal.ink
                                )
                                Text(
                                    if (set.memorized) "محفوظة • تُراجع تلقائيًا" else "${set.count} آية • لم تُحفظ بعد",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = pal.muted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { deleting = set },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Ico.Delete,
                                    contentDescription = "حذف",
                                    tint = Color(0xFFB9C3BC),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Icon(Ico.ChevronLeft, contentDescription = null, tint = pal.muted)
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showAdd) {
        AddSetDialog(
            quran = quran,
            onDismiss = { showAdd = false },
            onAdd = { surah, from, to ->
                hafiz.addSet(quran.rangeText(surah, from, to), surah, from, to)
                showAdd = false
            }
        )
    }

    val del = deleting
    if (del != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف المجموعة؟", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    quran.rangeText(del.surah, del.from, del.to),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    hafiz.deleteSet(del.id)
                    deleting = null
                }) { Text("حذف", color = pal.rose) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("إلغاء", color = pal.muted) }
            },
            containerColor = pal.bg
        )
    }
}

@Composable
private fun AddSetDialog(
    quran: Quran,
    onDismiss: () -> Unit,
    onAdd: (Int, Int, Int) -> Unit
) {
    val pal = LocalPal.current
    var surah by remember { mutableStateOf(1) }
    var from by remember { mutableStateOf(1) }
    var to by remember { mutableStateOf(5) }
    var showPicker by remember { mutableStateOf(false) }
    val count = quran.surah(surah).ayahs.size

    if (showPicker) {
        SurahPickerDialog(
            quran = quran,
            onDismiss = { showPicker = false },
            onPick = { n ->
                surah = n
                from = 1
                to = minOf(5, quran.surah(n).ayahs.size)
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.bg,
        title = { Text("آيات محددة", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, pal.line, RoundedCornerShape(14.dp))
                        .clickable { showPicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            quran.surah(surah).name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = pal.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text("تغيير", style = MaterialTheme.typography.labelMedium, color = pal.muted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("من", style = MaterialTheme.typography.bodyMedium, color = pal.ink)
                    Spacer(Modifier.weight(1f))
                    Stepper(from, 1, to) { from = it }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("إلى", style = MaterialTheme.typography.bodyMedium, color = pal.ink)
                    Spacer(Modifier.weight(1f))
                    Stepper(to, from, count) { to = it }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${to - from + 1} آية",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.muted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(surah, from, to) }) {
                Text("إضافة", color = pal.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = pal.muted) }
        }
    )
}
