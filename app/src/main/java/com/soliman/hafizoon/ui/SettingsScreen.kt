package com.soliman.hafizoon.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.soliman.hafizoon.audio.RECITERS
import com.soliman.hafizoon.data.AppSettings
import com.soliman.hafizoon.data.Hafiz

@Composable
fun SettingsScreen(hafiz: Hafiz, onBack: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val s = hafiz.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        HeaderBar(title = "الإعدادات", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            SectionTitle("القارئ")
            SoftCard {
                Column {
                    RECITERS.forEach { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { hafiz.updateSettings(s.copy(reciter = r.id)) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (s.reciter == r.id) Green else CreamDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                if (s.reciter == r.id) {
                                    Icon(
                                        Ico.Check,
                                        contentDescription = null,
                                        tint = Cream,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                r.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SectionTitle("التلاوة")
            SoftCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تكرار الآية", style = MaterialTheme.typography.titleSmall, color = Ink)
                            Text(
                                "عدد مرات تشغيل الورد",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        Stepper(s.repeat, 1, 5) { hafiz.updateSettings(s.copy(repeat = it)) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("إخفاء الآيات تلقائيًا", style = MaterialTheme.typography.titleSmall, color = Ink)
                            Text(
                                "تبدأ شاشة الحفظ والآيات مخفية للتسميع",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        Switch(
                            checked = s.hideDefault,
                            onCheckedChange = { hafiz.updateSettings(s.copy(hideDefault = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Cream,
                                checkedTrackColor = Green,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = CreamDeep
                            )
                        )
                    }
                }
            }

            SectionTitle("عن التطبيق")
            SoftCard {
                Column {
                    Text("حافظون", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تطبيق لحفظ القرآن الكريم للفرد: خطة يومية، تلاوة، مراجعة قريبة وبعيدة، وتسجيل لتسميعك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "يعمل بدون إنترنت: النص والتقدم محفوظان على جهازك، والتلاوة تُحمّل مرة واحدة وتُحفظ للاستماع دون اتصال.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "نص المصحف: مشروع تنزيل (Tanzil.net) برخصة المشاع الإبداعي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "الإصدار 1.0.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }

            SectionTitle("البيانات")
            SoftCard {
                Column {
                    Text(
                        "حذف كل البيانات",
                        style = MaterialTheme.typography.titleSmall,
                        color = Rose,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmClear = true }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "الخطة والتقدم والتسجيلات على هذا الجهاز فقط، والحذف لا يمكن التراجع عنه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Cream,
            title = { Text("حذف كل البيانات؟", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "سيتم حذف الخطة والتقدم والتسجيلات نهائيًا.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    hafiz.clearAll()
                }) { Text("حذف", color = Rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("إلغاء", color = Muted) }
            }
        )
    }
}
