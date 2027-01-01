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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krooty.app.data.db.SmsLogEntity
import com.krooty.app.sms.ParsedSmsResult
import com.krooty.app.sms.ParsedSmsType
import com.krooty.app.ui.theme.StatusOverdueBg
import com.krooty.app.ui.theme.StatusOverdueFg
import com.krooty.app.ui.theme.StatusPaidBg
import com.krooty.app.ui.theme.StatusPaidFg
import com.krooty.app.ui.theme.StatusSoonBg
import com.krooty.app.ui.theme.StatusSoonFg
import com.krooty.app.util.Formatters

private enum class LogFilter(val label: String, val type: String?) {
    IMPORTANT("كشوف وسداد", null),
    STATEMENT("كشوف حساب", "STATEMENT"),
    PAYMENT("سداد", "PAYMENT"),
    ALL("الكل", "ALL")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsInboxScreen(
    logs: List<SmsLogEntity>,
    testResult: ParsedSmsResult?,
    onPreviewSms: (sender: String, body: String) -> Unit,
    onIngestSms: (sender: String, body: String) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var senderInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var logFilter by remember { mutableStateOf(LogFilter.IMPORTANT) }

    val filteredLogs = when (logFilter) {
        LogFilter.IMPORTANT -> logs.filter { it.parsedType == "STATEMENT" || it.parsedType == "PAYMENT" }
        LogFilter.STATEMENT -> logs.filter { it.parsedType == "STATEMENT" }
        LogFilter.PAYMENT -> logs.filter { it.parsedType == "PAYMENT" }
        LogFilter.ALL -> logs
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("الرسايل واختبار القراءة", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "الصق أي رسالة من بنكك عشان تتأكد إن التطبيق قراها صح أو تحفظها فوراً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Paste & Test Bank SMS Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("اختبار / إضافة رسالة بنك", style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedTextField(
                        value = senderInput,
                        onValueChange = { senderInput = it },
                        label = { Text("اسم المرسل (مثال: 8159, ABK, HDB, BDC, CAE, BankNXT)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        label = { Text("نص رسالة كشف الحساب أو السداد") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onPreviewSms(senderInput, bodyInput) },
                            enabled = bodyInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("معاينة القراءة")
                        }
                        Button(
                            onClick = {
                                onIngestSms(senderInput, bodyInput)
                            },
                            enabled = bodyInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("قراءة وحفظ")
                        }
                    }

                    testResult?.let { result ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "نتيجة التحليل (${result.type.toArabicLabel()} • ثقة ${result.confidence}%)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("البنك: ${result.bank?.nameAr ?: "غير معروف"}", style = MaterialTheme.typography.bodyMedium)
                                result.cardLast4?.let { Text("آخر 4 أرقام: $it", style = MaterialTheme.typography.bodyMedium) }
                                result.amountDue?.let {
                                    Text("المبلغ المستحق: ${Formatters.formatAmount(it, result.currency)}", style = MaterialTheme.typography.bodyMedium)
                                }
                                result.minimumDue?.let {
                                    Text("الحد الأدنى: ${Formatters.formatAmount(it, result.currency)}", style = MaterialTheme.typography.bodyMedium)
                                }
                                result.paymentAmount?.let {
                                    Text("مبلغ السداد: ${Formatters.formatAmount(it, result.currency)}", style = MaterialTheme.typography.bodyMedium)
                                }
                                result.dueDate?.let {
                                    Text("تاريخ الاستحقاق: ${Formatters.formatArabicDate(it)}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Log Header + Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("سجل الرسايل المفحوصة (${filteredLogs.size})", style = MaterialTheme.typography.titleMedium)
                if (logs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح السجل")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LogFilter.entries.forEach { f ->
                    FilterChip(
                        selected = logFilter == f,
                        onClick = { logFilter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "مفيش رسايل في التصنيف ده لسه.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                SmsLogRow(log)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SmsLogRow(log: SmsLogEntity) {
    val (bg, fg, label) = when (log.parsedType) {
        "STATEMENT" -> Triple(StatusSoonBg, StatusSoonFg, "كشف حساب")
        "PAYMENT" -> Triple(StatusPaidBg, StatusPaidFg, "سداد")
        "UNMATCHED" -> Triple(StatusOverdueBg, StatusOverdueFg, "غير مصنف")
        else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "متجاهل")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = log.sender.ifBlank { "بدون مرسل" },
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                    Text(
                        text = label,
                        color = fg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = log.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4
            )
            Text(
                text = "${Formatters.formatDateTimeMillis(log.receivedAt)} • ثقة ${log.confidence}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun ParsedSmsType.toArabicLabel(): String = when (this) {
    ParsedSmsType.STATEMENT -> "كشف حساب"
    ParsedSmsType.PAYMENT -> "رسالة سداد"
    ParsedSmsType.IGNORED -> "رسالة عادية/إعلانية"
    ParsedSmsType.UNMATCHED -> "غير متطابقة"
}
