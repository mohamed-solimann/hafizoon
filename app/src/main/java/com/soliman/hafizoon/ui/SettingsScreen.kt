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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.soliman.hafizoon.audio.RECITERS
import com.soliman.hafizoon.data.AppSettings
import com.soliman.hafizoon.data.Hafiz

@Composable
fun SettingsScreen(hafiz: Hafiz, onBack: () -> Unit) {
    val pal = LocalPal.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val s = hafiz.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
    val pal = LocalPal.current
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
                                    .background(if (s.reciter == r.id) pal.primary else pal.surfaceAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                if (s.reciter == r.id) {
                                    Icon(
                                        Ico.Check,
                                        contentDescription = null,
                                        tint = pal.bg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                r.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = pal.ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SectionTitle("المظهر")
            SoftCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("الوضع الليلي", style = MaterialTheme.typography.titleSmall, color = pal.ink)
                            Text(
                                "خلفية داكنة بزجاج وذهبي دافئ",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Switch(
                            checked = s.darkMode,
                            onCheckedChange = { hafiz.updateSettings(s.copy(darkMode = it)) },
                            modifier = Modifier.scale(0.85f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = pal.onPrimary,
                                checkedTrackColor = pal.primary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = pal.surfaceAlt
                            )
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تباين عالي", style = MaterialTheme.typography.titleSmall, color = pal.ink)
                            Text(
                                "زجاج أكثف ونصوص أوضح",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Switch(
                            checked = s.highContrast,
                            onCheckedChange = { hafiz.updateSettings(s.copy(highContrast = it)) },
                            modifier = Modifier.scale(0.85f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = pal.onPrimary,
                                checkedTrackColor = pal.primary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = pal.surfaceAlt
                            )
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("التسميع بالنت", style = MaterialTheme.typography.titleSmall, color = pal.ink)
                            Text(
                                "لو الموبايل مش فيه حزمة العربية، التعرّف بيشتغل عبر النت",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Switch(
                            checked = s.speechOnline,
                            onCheckedChange = {
                                hafiz.updateSettings(s.copy(speechOnline = it))
                                com.soliman.hafizoon.audio.SpeechConsent.set(context, it)
                            },
                            modifier = Modifier.scale(0.85f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = pal.onPrimary,
                                checkedTrackColor = pal.primary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = pal.surfaceAlt
                            )
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تقليل الحركة", style = MaterialTheme.typography.titleSmall, color = pal.ink)
                            Text(
                                "إيقاف الحركات المرنة والانتقالات",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Switch(
                            checked = s.reducedMotion,
                            onCheckedChange = { hafiz.updateSettings(s.copy(reducedMotion = it)) },
                            modifier = Modifier.scale(0.85f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = pal.onPrimary,
                                checkedTrackColor = pal.primary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = pal.surfaceAlt
                            )
                        )
                    }
                }
            }

            SectionTitle("التلاوة")
            SoftCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تكرار الآية", style = MaterialTheme.typography.titleSmall, color = pal.ink)
                            Text(
                                "عدد مرات تشغيل الورد",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Stepper(s.repeat, 1, 5) { hafiz.updateSettings(s.copy(repeat = it)) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("إخفاء الآيات تلقائيًا", style = MaterialTheme.typography.titleSmall, color = pal.ink)
                            Text(
                                "تبدأ شاشة الحفظ والآيات مخفية للتسميع",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Switch(
                            checked = s.hideDefault,
                            onCheckedChange = { hafiz.updateSettings(s.copy(hideDefault = it)) },
                            modifier = Modifier.scale(0.85f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = pal.bg,
                                checkedTrackColor = pal.primary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = pal.surfaceAlt
                            )
                        )
                    }
                }
            }

            SectionTitle("عن التطبيق")
            SoftCard {
                Column {
                    Text("حافظون", style = MaterialTheme.typography.titleMedium, color = pal.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تطبيق لحفظ القرآن الكريم للفرد: خطة يومية، تلاوة، مراجعة قريبة وبعيدة، وتسجيل لتسميعك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "يعمل بدون إنترنت: النص والتقدم محفوظان على جهازك، والتلاوة تُحمّل مرة واحدة وتُحفظ للاستماع دون اتصال.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "نص المصحف: مشروع تنزيل (Tanzil.net) برخصة المشاع الإبداعي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "الإصدار 1.0.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                }
            }

            SectionTitle("البيانات")
            SoftCard {
                Column {
                    Text(
                        "حذف كل البيانات",
                        style = MaterialTheme.typography.titleSmall,
                        color = pal.rose,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmClear = true }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "الخطة والتقدم والتسجيلات على هذا الجهاز فقط، والحذف لا يمكن التراجع عنه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = pal.bg,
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
                }) { Text("حذف", color = pal.rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("إلغاء", color = pal.muted) }
            }
        )
    }
}
