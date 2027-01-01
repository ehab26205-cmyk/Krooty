package com.krooty.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krooty.app.data.db.StatementWithCard
import com.krooty.app.reminder.NotificationHelper
import com.krooty.app.ui.theme.EmeraldDark
import com.krooty.app.ui.theme.EmeraldPrimary
import com.krooty.app.ui.theme.GoldAccent
import com.krooty.app.ui.theme.StatusOverdueBg
import com.krooty.app.ui.theme.StatusOverdueFg
import com.krooty.app.ui.theme.StatusPaidBg
import com.krooty.app.ui.theme.StatusPaidFg
import com.krooty.app.ui.theme.StatusSoonBg
import com.krooty.app.ui.theme.StatusSoonFg
import com.krooty.app.ui.theme.StatusUrgentBg
import com.krooty.app.ui.theme.StatusUrgentFg
import com.krooty.app.util.Formatters
import java.time.LocalDate

private enum class HomeFilter(val label: String) {
    UNPAID("المستحقة"),
    ALL("الكل"),
    PAID("المدفوعة")
}

@Composable
fun HomeScreen(
    statements: List<StatementWithCard>,
    hasSmsPermission: Boolean,
    hasNotificationPermission: Boolean,
    isScanning: Boolean,
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onScanNow: () -> Unit,
    onTogglePaid: (StatementWithCard) -> Unit,
    onStatementClick: (StatementWithCard) -> Unit,
    onAddManualClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(HomeFilter.UNPAID) }
    val today = remember { LocalDate.now() }

    val unpaidList = statements.filter { !it.isPaid }
    val egpTotalDue = unpaidList.filter { it.currency == "EGP" }.sumOf { it.amountDue }
    val otherCurrencies = unpaidList
        .filter { it.currency != "EGP" }
        .groupBy { it.currency }
        .mapValues { (_, list) -> list.sumOf { it.amountDue } }
    val nearestUnpaid = unpaidList.minByOrNull { it.dueDateEpochDay }
    val overdueCount = unpaidList.count { NotificationHelper.computeDaysRemaining(it.dueDateEpochDay, today) < 0 }

    val filtered = when (filter) {
        HomeFilter.UNPAID -> unpaidList
        HomeFilter.ALL -> statements
        HomeFilter.PAID -> statements.filter { it.isPaid }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Greeting & App Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "كروتي",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = Formatters.formatArabicDate(today),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (hasSmsPermission) onScanNow() else onRequestSmsPermission()
                    },
                    enabled = !isScanning,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (isScanning) "جاري الفحص..." else "فحص الرسايل")
                }
            }
        }

        // Hero Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldDark, EmeraldPrimary)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "إجمالي المستحق حالياً",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatAmount(egpTotalDue, "EGP"),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                                if (otherCurrencies.isNotEmpty()) {
                                    Text(
                                        text = otherCurrencies.entries.joinToString(" • ") {
                                            Formatters.formatAmount(it.value, it.key)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFFFE082)
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (unpaidList.isEmpty()) "مفيش مستحق ✓"
                                    else "${unpaidList.size} كروت مستحقة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (nearestUnpaid != null) {
                            val daysLeft = NotificationHelper.computeDaysRemaining(nearestUnpaid.dueDateEpochDay, today)
                            Surface(
                                color = if (overdueCount > 0) Color(0xFF991B1B).copy(alpha = 0.55f)
                                else Color.White.copy(alpha = 0.13f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (daysLeft < 0) Icons.Rounded.Warning else Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = if (daysLeft < 0) Color(0xFFFCA5A5) else Color(0xFFFFD54F),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "أقرب موعد: ${Formatters.bankShortLabel(nearestUnpaid.bankId)} — ${Formatters.formatShortArabicDate(LocalDate.ofEpochDay(nearestUnpaid.dueDateEpochDay))}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = Formatters.relativeDaysLabel(daysLeft, false),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (daysLeft < 0) Color(0xFFFECACA) else Color(0xFFFFE082)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Permission Banners (SMS & Notifications)
        item {
            AnimatedVisibility(visible = !hasSmsPermission) {
                PermissionCard(
                    icon = Icons.Outlined.Sms,
                    title = "فعّل إذن قراءة رسائل البنك",
                    description = "عشان نرصد تلقائي المبلغ المستحق وتاريخ الاستحقاق من يوم 1 في الشهر لرسايل ABK وHDB وBDC وكريدي أجريكول وبنك نكست وADCB (8159). كل البيانات بتتحلل على موبايلك فقط بدون إنترنت.",
                    buttonLabel = "السماح بقراءة الرسايل",
                    accentColor = EmeraldPrimary,
                    onClick = onRequestSmsPermission
                )
            }
        }

        item {
            AnimatedVisibility(visible = hasSmsPermission && !hasNotificationPermission) {
                PermissionCard(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "فعّل إذن الإشعارات للتنبيهات",
                    description = "عشان توصلك تنبيهات قبل موعد الاستحقاق بـ 5 أيام و3 أيام ويوم السداد وتتأكد إنك سددت.",
                    buttonLabel = "تفعيل التنبيهات",
                    accentColor = GoldAccent,
                    onClick = onRequestNotificationPermission
                )
            }
        }

        // Filter Chips + Add Manual
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeFilter.entries.forEach { itemFilter ->
                        val count = when (itemFilter) {
                            HomeFilter.UNPAID -> unpaidList.size
                            HomeFilter.ALL -> statements.size
                            HomeFilter.PAID -> statements.size - unpaidList.size
                        }
                        FilterChip(
                            selected = filter == itemFilter,
                            onClick = { filter = itemFilter },
                            label = { Text("${itemFilter.label} ($count)") }
                        )
                    }
                }
                TextButton(onClick = onAddManualClick) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("إضافة")
                }
            }
        }

        // Statements List or Empty State
        if (filtered.isEmpty()) {
            item {
                EmptyHomeState(
                    hasAnyStatements = statements.isNotEmpty(),
                    hasSmsPermission = hasSmsPermission,
                    onScanNow = onScanNow,
                    onRequestSmsPermission = onRequestSmsPermission,
                    onAddManualClick = onAddManualClick,
                    onLoadSampleClick = onLoadSampleClick
                )
            }
        } else {
            items(filtered, key = { it.statementId }) { statement ->
                StatementCard(
                    statement = statement,
                    today = today,
                    onTogglePaid = { onTogglePaid(statement) },
                    onClick = { onStatementClick(statement) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    buttonLabel: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun StatementCard(
    statement: StatementWithCard,
    today: LocalDate,
    onTogglePaid: () -> Unit,
    onClick: () -> Unit
) {
    val dueDate = LocalDate.ofEpochDay(statement.dueDateEpochDay)
    val daysRemaining = NotificationHelper.computeDaysRemaining(statement.dueDateEpochDay, today)

    val (badgeBg, badgeFg) = when {
        statement.isPaid -> StatusPaidBg to StatusPaidFg
        daysRemaining < 0 -> StatusOverdueBg to StatusOverdueFg
        daysRemaining <= 3 -> StatusUrgentBg to StatusUrgentFg
        else -> StatusSoonBg to StatusSoonFg
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (!statement.isPaid && daysRemaining < 0) 1.5.dp else 1.dp,
            color = if (!statement.isPaid && daysRemaining < 0) StatusOverdueFg.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(statement.brandColorHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Formatters.bankShortLabel(statement.bankId),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = Formatters.cardDisplayName(
                                statement.nickname,
                                statement.bankNameAr,
                                statement.cardLast4
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "آخر موعد: ${Formatters.formatArabicDate(dueDate)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = Formatters.relativeDaysLabel(daysRemaining, statement.isPaid),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Formatters.formatAmount(statement.amountDue, statement.currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (statement.isPaid) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                    statement.minimumDue?.let { minDue ->
                        Text(
                            text = "الحد الأدنى: ${Formatters.formatAmount(minDue, statement.currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (statement.isPaid) {
                    OutlinedButton(
                        onClick = onTogglePaid,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = StatusPaidFg, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسدد", color = StatusPaidFg)
                    }
                } else {
                    Button(
                        onClick = onTogglePaid,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تم السداد")
                    }
                }
            }

            if (!statement.paidNote.isNullOrBlank()) {
                Text(
                    text = statement.paidNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun EmptyHomeState(
    hasAnyStatements: Boolean,
    hasSmsPermission: Boolean,
    onScanNow: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onAddManualClick: () -> Unit,
    onLoadSampleClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Outlined.CreditCard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (hasAnyStatements) "مفيش استحقاقات في القسم ده" else "لسه مفيش كشوف حساب مسجلة",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (hasAnyStatements) "كل كروتك في الحالة دي تمام."
                else "اضغط فحص الرسايل لقراءة كشوف البنوك تلقائي، أو جرّب البيانات التجريبية لكروتك الخمسة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasAnyStatements) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (hasSmsPermission) onScanNow() else onRequestSmsPermission() }
                    ) {
                        Text(if (hasSmsPermission) "فحص الرسايل" else "السماح بالرسايل")
                    }
                    OutlinedButton(onClick = onAddManualClick) {
                        Text("إضافة يدوي")
                    }
                }
                TextButton(onClick = onLoadSampleClick) {
                    Text("تحميل أمثلة لكروت ABK وHDB وBDC وCAE وNXT وADCB")
                }
            }
        }
    }
}
