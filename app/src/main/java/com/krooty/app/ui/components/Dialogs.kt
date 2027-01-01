package com.krooty.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krooty.app.data.db.CardEntity
import com.krooty.app.data.db.StatementWithCard
import com.krooty.app.sms.SupportedBanks
import com.krooty.app.util.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCardDialog(
    initialCard: CardEntity? = null,
    onDismiss: () -> Unit,
    onSave: (id: Long, bankId: String, last4: String, nickname: String, defaultDueDay: Int?, customReminderDaysCsv: String?) -> Unit
) {
    val banks = SupportedBanks.all
    var selectedBankId by remember { mutableStateOf(initialCard?.bankId ?: "abk") }
    var bankMenuExpanded by remember { mutableStateOf(false) }
    var last4 by remember { mutableStateOf(initialCard?.cardLast4.orEmpty()) }
    var nickname by remember { mutableStateOf(initialCard?.nickname.orEmpty()) }
    var defaultDueDayText by remember { mutableStateOf(initialCard?.defaultDueDay?.toString().orEmpty()) }
    var customDays by remember { mutableStateOf(initialCard?.customReminderDaysCsv.orEmpty()) }

    val selectedBank = banks.firstOrNull { it.id == selectedBankId } ?: banks.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCard == null) "إضافة كارت جديد" else "تعديل الكارت",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = bankMenuExpanded,
                    onExpandedChange = { bankMenuExpanded = !bankMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedBank.nameAr,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("البنك") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bankMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = bankMenuExpanded,
                        onDismissRequest = { bankMenuExpanded = false }
                    ) {
                        banks.forEach { bank ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(bank.colorHex))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(bank.nameAr)
                                    }
                                },
                                onClick = {
                                    selectedBankId = bank.id
                                    bankMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = last4,
                    onValueChange = { if (it.length <= 4) last4 = it.filter(Char::isDigit) },
                    label = { Text("آخر 4 أرقام من الكارت (اختياري)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("اسم مميز للكارت (مثال: كارت السفر)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = defaultDueDayText,
                    onValueChange = { if (it.length <= 2) defaultDueDayText = it.filter(Char::isDigit) },
                    label = { Text("يوم الاستحقاق الشهري المعتاد (1-31)") },
                    placeholder = { Text("مثال: 25") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customDays,
                    onValueChange = { customDays = it },
                    label = { Text("أيام تنبيه مخصصة للكارت (اختياري)") },
                    placeholder = { Text("مثال: 7,3,0") },
                    supportingText = { Text("سيبه فاضي لاستخدام الإعداد العام (5، 3، يوم الاستحقاق)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dueDay = defaultDueDayText.toIntOrNull()?.takeIf { it in 1..31 }
                    onSave(initialCard?.id ?: 0L, selectedBankId, last4, nickname, dueDay, customDays)
                    onDismiss()
                }
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStatementDialog(
    cards: List<CardEntity>,
    onDismiss: () -> Unit,
    onAddCardFirst: () -> Unit,
    onSave: (cardId: Long, amountDue: Double, minimumDue: Double?, currency: String, dueDate: LocalDate, note: String?) -> Unit
) {
    if (cards.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("ضيف كارت الأول") },
            text = { Text("قبل ما تسجّل استحقاق يدوي، اختار البنك وأضف كارتك.") },
            confirmButton = {
                Button(onClick = {
                    onDismiss()
                    onAddCardFirst()
                }) { Text("إضافة كارت") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("إلغاء") }
            }
        )
        return
    }

    var selectedCard by remember { mutableStateOf(cards.first()) }
    var cardDropdownExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var minAmountText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("EGP") }
    var dueDate by remember { mutableStateOf(LocalDate.now().plusDays(10)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { millis ->
                            dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة استحقاق يدوي", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = cardDropdownExpanded,
                    onExpandedChange = { cardDropdownExpanded = !cardDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = Formatters.cardDisplayName(selectedCard.nickname, selectedCard.bankNameAr, selectedCard.cardLast4),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الكارت") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cardDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = cardDropdownExpanded,
                        onDismissRequest = { cardDropdownExpanded = false }
                    ) {
                        cards.forEach { card ->
                            DropdownMenuItem(
                                text = {
                                    Text(Formatters.cardDisplayName(card.nickname, card.bankNameAr, card.cardLast4))
                                },
                                onClick = {
                                    selectedCard = card
                                    cardDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("إجمالي المبلغ المستحق") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minAmountText,
                    onValueChange = { minAmountText = it },
                    label = { Text("الحد الأدنى للسداد (اختياري)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EGP" to "ج.م", "USD" to "دولار", "EUR" to "يورو", "SAR" to "ريال").forEach { (code, label) ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(label) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تاريخ الاستحقاق", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            Formatters.formatArabicDate(dueDate),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.replace(",", "").toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        errorText = "اكتب مبلغ صحيح"
                        return@Button
                    }
                    val minAmt = minAmountText.replace(",", "").toDoubleOrNull()
                    onSave(selectedCard.id, amount, minAmt, currency, dueDate, note.ifBlank { null })
                    onDismiss()
                }
            ) { Text("إضافة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun StatementDetailDialog(
    statement: StatementWithCard,
    onDismiss: () -> Unit,
    onTogglePaid: () -> Unit,
    onDelete: () -> Unit
) {
    val dueDate = LocalDate.ofEpochDay(statement.dueDateEpochDay)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(statement.brandColorHex))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    Formatters.cardDisplayName(statement.nickname, statement.bankNameAr, statement.cardLast4),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailRow("المبلغ المستحق", Formatters.formatAmount(statement.amountDue, statement.currency), bold = true)
                statement.minimumDue?.let {
                    DetailRow("الحد الأدنى للسداد", Formatters.formatAmount(it, statement.currency))
                }
                DetailRow("تاريخ الاستحقاق", Formatters.formatArabicDate(dueDate))
                DetailRow("الحالة", if (statement.isPaid) "مدفوع ✓" else "لسه مستحق")
                statement.paidAt?.let {
                    DetailRow("وقت التأكيد", Formatters.formatDateTimeMillis(it))
                }
                statement.paidNote?.let {
                    DetailRow("ملاحظة", it)
                }

                if (!statement.rawSmsBody.isNullOrBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Sms,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "نص رسالة البنك (${statement.rawSmsSender.orEmpty()})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statement.rawSmsBody,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حذف الاستحقاق")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onTogglePaid()
                    onDismiss()
                }
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (statement.isPaid) "إلغاء السداد" else "تم السداد ✓")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
