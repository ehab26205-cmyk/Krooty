package com.krooty.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krooty.app.sms.SupportedBanks
import com.krooty.app.ui.SettingsUiState
import com.krooty.app.util.Formatters

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsUiState,
    onToggleReminderDay: (Int) -> Unit,
    onSelectReminderTime: (hour: Int, minute: Int) -> Unit,
    onToggleFollowUp: (Boolean) -> Unit,
    onToggleAutoPaid: (Boolean) -> Unit,
    onToggleNotifyNewSms: (Boolean) -> Unit,
    onToggleScanFromMonthStart: (Boolean) -> Unit,
    onScanLast60Days: () -> Unit,
    onAddCustomAlias: (alias: String, bankId: String) -> Unit,
    onRemoveCustomAlias: (alias: String) -> Unit,
    onSendTestNotification: () -> Unit,
    onRunCheckNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var aliasInput by remember { mutableStateOf("") }
    var selectedBankId by remember { mutableStateOf("abk") }
    var bankMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("إعدادات التنبيهات", style = MaterialTheme.typography.headlineSmall)
        }

        // Reminder Schedule
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("مواعيد التذكير قبل الاستحقاق", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "اختار الأيام اللي تحب ننبّهك فيها تتأكد إنك سددت:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            7 to "قبل 7 أيام",
                            5 to "قبل 5 أيام",
                            3 to "قبل 3 أيام",
                            1 to "قبل يوم",
                            0 to "يوم الاستحقاق"
                        ).forEach { (day, label) ->
                            FilterChip(
                                selected = settings.reminderDays.contains(day),
                                onClick = { onToggleReminderDay(day) },
                                label = { Text(label) }
                            )
                        }
                    }

                    HorizontalDivider()

                    Text("وقت التنبيه اليومي", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8, 9, 10, 12, 18, 20).forEach { hour ->
                            FilterChip(
                                selected = settings.reminderHour == hour,
                                onClick = { onSelectReminderTime(hour, 0) },
                                label = { Text(Formatters.formatHourMinute(hour, 0)) }
                            )
                        }
                    }
                }
            }
        }

        // Behavior Switches
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwitchRow(
                        title = "رصد الرسايل من يوم 1 في الشهر",
                        subtitle = "يبحث افتراضياً بدايةً من أول يوم في الشهر الحالي عشان ما يجمعش كشوف قديمة",
                        checked = settings.scanFromMonthStart,
                        onCheckedChange = onToggleScanFromMonthStart
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "تنبيه متابعة لو لسه ما سددتش",
                        subtitle = "يبعتلك تذكير يومي لو تاريخ الاستحقاق عدى وانت ما أكدتش السداد",
                        checked = settings.followUpIfUnpaid,
                        onCheckedChange = onToggleFollowUp
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "تعليم مدفوع تلقائي من رسالة السداد",
                        subtitle = "أول ما توصلك رسالة تأكيد سداد من البنك بنقفل التنبيهات",
                        checked = settings.autoMarkPaidFromSms,
                        onCheckedChange = onToggleAutoPaid
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "إشعار فوري عند كشف حساب جديد",
                        subtitle = "يعرفك أول ما رسالة كشف حساب توصل موبايلك",
                        checked = settings.notifyOnNewSms,
                        onCheckedChange = onToggleNotifyNewSms
                    )
                    HorizontalDivider()
                    OutlinedButton(onClick = onScanLast60Days, modifier = Modifier.fillMaxWidth()) {
                        Text("فحص آخر 60 يوم (للكشوف القديمة عند الحاجة)")
                    }
                }
            }
        }

        // Test Notifications
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("اختبار التنبيهات", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSendTestNotification, modifier = Modifier.weight(1f)) {
                            Text("إشعار تجريبي")
                        }
                        OutlinedButton(onClick = onRunCheckNow, modifier = Modifier.weight(1f)) {
                            Text("فحص المستحقات الآن")
                        }
                    }
                }
            }
        }

        // Custom SMS Sender Aliases
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ربط اسم مرسل SMS مخصص ببنك", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "لو بنكك بيبعت رسايله باسم مرسل مختلف، اربطه هنا عشان التطبيق يلقطه تلقائي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = aliasInput,
                        onValueChange = { aliasInput = it },
                        label = { Text("اسم المرسل في الرسايل (مثال: HDB-CARDS)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val selectedBank = SupportedBanks.findById(selectedBankId) ?: SupportedBanks.all.first()
                    ExposedDropdownMenuBox(
                        expanded = bankMenuExpanded,
                        onExpandedChange = { bankMenuExpanded = !bankMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedBank.nameAr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تابع لبنك") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bankMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = bankMenuExpanded,
                            onDismissRequest = { bankMenuExpanded = false }
                        ) {
                            SupportedBanks.all.forEach { bank ->
                                DropdownMenuItem(
                                    text = { Text(bank.nameAr) },
                                    onClick = {
                                        selectedBankId = bank.id
                                        bankMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onAddCustomAlias(aliasInput, selectedBankId)
                            aliasInput = ""
                        },
                        enabled = aliasInput.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ الربط")
                    }

                    if (settings.customAliases.isNotEmpty()) {
                        HorizontalDivider()
                        settings.customAliases.forEach { (alias, bankId) ->
                            val bankName = SupportedBanks.findById(bankId)?.nameAr ?: bankId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$alias ← $bankName", style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { onRemoveCustomAlias(alias) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Privacy Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "خصوصيتك 100% مضمونة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "التطبيق لا يطلب إذن إنترنت أصلاً! كل رسايلك ومواعيد كروتك بتتعالج وتتحفظ محلياً على موبايلك فقط.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
