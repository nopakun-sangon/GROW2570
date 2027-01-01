package com.personal.grow2570.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.grow2570.data.local.BillingCycle
import com.personal.grow2570.data.local.ExpenseCategory
import com.personal.grow2570.data.local.RecurringBillEntity
import com.personal.grow2570.data.local.TransactionEntity
import com.personal.grow2570.data.local.TransactionType
import com.personal.grow2570.domain.model.BudgetSettings
import com.personal.grow2570.ui.components.GrowCard
import com.personal.grow2570.ui.components.SectionHeader
import com.personal.grow2570.ui.components.TagPill
import com.personal.grow2570.ui.theme.GrowBg
import com.personal.grow2570.ui.theme.GrowBorder
import com.personal.grow2570.ui.theme.GrowSurface
import com.personal.grow2570.ui.theme.GrowTextMuted
import com.personal.grow2570.ui.theme.GrowTextPrimary
import com.personal.grow2570.ui.theme.GrowTextSecondary
import com.personal.grow2570.ui.theme.TagCommunicationColor
import com.personal.grow2570.ui.theme.TagEnglishColor
import com.personal.grow2570.ui.theme.TagMoneyColor
import com.personal.grow2570.ui.theme.TagWorkoutColor
import com.personal.grow2570.ui.theme.accentColor
import com.personal.grow2570.ui.theme.formatMoneyBaht
import com.personal.grow2570.ui.theme.formatThaiShortDate
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseScreen(
    todayDate: LocalDate,
    budgetSettings: BudgetSettings,
    todayTransactions: List<TransactionEntity>,
    monthTransactions: List<TransactionEntity>,
    recurringBills: List<RecurringBillEntity>,
    onAddTransaction: (type: TransactionType, amount: Double, category: ExpenseCategory, note: String) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onAddRecurringBill: (title: String, amount: Double, category: ExpenseCategory, cycle: BillingCycle, dueDay: Int) -> Unit,
    onPayRecurringBill: (RecurringBillEntity) -> Unit,
    onDeleteRecurringBill: (RecurringBillEntity) -> Unit,
    onExportCsv: () -> Unit
) {
    var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var showAddBillDialog by remember { mutableStateOf(false) }

    val dailyVarSpent = todayTransactions
        .filter { it.type == TransactionType.EXPENSE && it.category.isDailyVariable }
        .sumOf { it.amount }

    val monthlyTotalExpense = monthTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }

    val monthlyTotalIncome = monthTransactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }

    val currentYmKey = YearMonth.from(todayDate).toString()
    val currentYearKey = todayDate.year.toString()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GrowBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Export CSV
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "การเงิน & งบประมาณ",
                        color = GrowTextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "แยกงบกิน-เดินทางรายวัน กับบิลคงที่รายเดือนชัดเจน",
                        color = GrowTextSecondary,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(onClick = onExportCsv) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV", fontSize = 12.sp)
                }
            }
        }

        // Dual Budget Progress Card
        item {
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                val dailyProgress = (dailyVarSpent / budgetSettings.dailyVariableBudgetBaht.coerceAtLeast(1.0))
                    .toFloat()
                    .coerceIn(0f, 1f)
                val monthlyProgress = (monthlyTotalExpense / budgetSettings.monthlyTotalBudgetBaht.coerceAtLeast(1.0))
                    .toFloat()
                    .coerceIn(0f, 1f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("งบผันแปรวันนี้ (#Food + #Transport)", color = GrowTextSecondary, fontSize = 12.sp)
                    Text(
                        "฿${formatMoneyBaht(dailyVarSpent)} / ฿${formatMoneyBaht(budgetSettings.dailyVariableBudgetBaht)}",
                        color = if (dailyVarSpent > budgetSettings.dailyVariableBudgetBaht) TagMoneyColor else GrowTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { dailyProgress },
                    color = if (dailyVarSpent > budgetSettings.dailyVariableBudgetBaht) TagMoneyColor else TagWorkoutColor,
                    trackColor = GrowBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("รายจ่ายรวมเดือนนี้ทั้งหมด (รวมบิล)", color = GrowTextSecondary, fontSize = 12.sp)
                    Text(
                        "฿${formatMoneyBaht(monthlyTotalExpense)} / ฿${formatMoneyBaht(budgetSettings.monthlyTotalBudgetBaht)}",
                        color = if (monthlyTotalExpense > budgetSettings.monthlyTotalBudgetBaht) TagMoneyColor else TagEnglishColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { monthlyProgress },
                    color = if (monthlyTotalExpense > budgetSettings.monthlyTotalBudgetBaht) TagMoneyColor else TagEnglishColor,
                    trackColor = GrowBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                if (monthlyTotalIncome > 0.0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "รายรับเดือนนี้: +฿${formatMoneyBaht(monthlyTotalIncome)} • คงเหลือสุทธิ ฿${formatMoneyBaht(monthlyTotalIncome - monthlyTotalExpense)}",
                        color = TagWorkoutColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Quick Add Income / Expense Card
        item {
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "จดรายการด่วน (Quick Add)",
                    color = GrowTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = txType == TransactionType.EXPENSE,
                        onClick = {
                            txType = TransactionType.EXPENSE
                            if (selectedCat == ExpenseCategory.INCOME) selectedCat = ExpenseCategory.FOOD
                        },
                        label = { Text("รายจ่าย") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TagMoneyColor.copy(alpha = 0.22f),
                            selectedLabelColor = TagMoneyColor
                        )
                    )
                    FilterChip(
                        selected = txType == TransactionType.INCOME,
                        onClick = {
                            txType = TransactionType.INCOME
                            selectedCat = ExpenseCategory.INCOME
                        },
                        label = { Text("รายรับ") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TagWorkoutColor.copy(alpha = 0.22f),
                            selectedLabelColor = TagWorkoutColor
                        )
                    )
                }

                if (txType == TransactionType.EXPENSE) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            ExpenseCategory.FOOD,
                            ExpenseCategory.TRANSPORT,
                            ExpenseCategory.CAR,
                            ExpenseCategory.UTILITIES,
                            ExpenseCategory.LEARNING
                        ).forEach { cat ->
                            val c = cat.accentColor()
                            FilterChip(
                                selected = selectedCat == cat,
                                onClick = { selectedCat = cat },
                                label = { Text(cat.tagLabel, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c.copy(alpha = 0.22f),
                                    selectedLabelColor = c
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("จำนวนเงิน (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.42f)
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("รายละเอียด (เช่น ข้าวกลางวัน)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.58f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onAddTransaction(txType, amt, selectedCat, noteText)
                            amountText = ""
                            noteText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (txType == TransactionType.EXPENSE) TagMoneyColor else TagWorkoutColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "บันทึก${txType.thaiLabel}",
                        color = if (txType == TransactionType.EXPENSE) Color.White else Color(0xFF04130E),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Recurring Bills Section
        item {
            SectionHeader(
                icon = Icons.Default.AccountBalanceWallet,
                title = "บิลรายจ่ายประจำ (Recurring Bills)",
                iconTint = TagCommunicationColor,
                trailing = {
                    TextButton(onClick = { showAddBillDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("เพิ่มบิล", fontSize = 12.sp)
                    }
                }
            )
        }

        items(recurringBills, key = { "rb_${it.id}" }) { bill ->
            val isPaidThisCycle = if (bill.cycle == BillingCycle.MONTHLY) {
                bill.lastPaidPeriod == currentYmKey
            } else {
                bill.lastPaidPeriod == currentYearKey
            }

            GrowCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagPill(text = bill.category.tagLabel, color = bill.category.accentColor())
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${bill.cycle.thaiLabel} • ทุกวันที่ ${bill.dueDayOfMonth}",
                                color = GrowTextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(bill.title, color = GrowTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(
                            "฿${formatMoneyBaht(bill.amount)}",
                            color = TagMoneyColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isPaidThisCycle) {
                            TagPill(text = "จ่ายแล้วรอบนี้ ✓", color = TagWorkoutColor)
                        } else {
                            OutlinedButton(onClick = { onPayRecurringBill(bill) }) {
                                Text("บันทึกจ่าย", fontSize = 12.sp, color = TagWorkoutColor)
                            }
                        }
                        IconButton(onClick = { onDeleteRecurringBill(bill) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "ลบบิล",
                                tint = GrowTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Monthly Transaction History
        item {
            SectionHeader(
                icon = Icons.Default.CreditCard,
                title = "รายการเดือนนี้ (${monthTransactions.size})"
            )
        }

        items(monthTransactions.take(40), key = { "tx_${it.id}" }) { tx ->
            GrowCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagPill(text = tx.category.tagLabel, color = tx.category.accentColor())
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(formatThaiShortDate(tx.dateIso), color = GrowTextMuted, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(tx.note, color = GrowTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val sign = if (tx.type == TransactionType.INCOME) "+" else "-"
                        val color = if (tx.type == TransactionType.INCOME) TagWorkoutColor else TagMoneyColor
                        Text(
                            text = "${sign}฿${formatMoneyBaht(tx.amount)}",
                            color = color,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { onDeleteTransaction(tx) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "ลบรายการ",
                                tint = GrowTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddBillDialog) {
        var title by remember { mutableStateOf("") }
        var amtText by remember { mutableStateOf("") }
        var dueDayText by remember { mutableStateOf("15") }
        var billCat by remember { mutableStateOf(ExpenseCategory.UTILITIES) }
        var billCycle by remember { mutableStateOf(BillingCycle.MONTHLY) }

        AlertDialog(
            onDismissRequest = { showAddBillDialog = false },
            containerColor = GrowSurface,
            title = { Text("เพิ่มบิลรายจ่ายประจำ", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("ชื่อบิล (เช่น ค่าไฟ / ค่าเน็ต / ประกันรถ)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it },
                        label = { Text("จำนวนเงิน (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it },
                        label = { Text("ครบกำหนดทุกวันที่ (1-31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = billCycle == BillingCycle.MONTHLY,
                            onClick = { billCycle = BillingCycle.MONTHLY },
                            label = { Text("รายเดือน") }
                        )
                        FilterChip(
                            selected = billCycle == BillingCycle.YEARLY,
                            onClick = { billCycle = BillingCycle.YEARLY },
                            label = { Text("รายปี") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ExpenseCategory.UTILITIES,
                            ExpenseCategory.CAR,
                            ExpenseCategory.LEARNING
                        ).forEach { cat ->
                            FilterChip(
                                selected = billCat == cat,
                                onClick = { billCat = cat },
                                label = { Text(cat.tagLabel, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtText.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0.0) {
                            onAddRecurringBill(
                                title,
                                amt,
                                billCat,
                                billCycle,
                                dueDayText.toIntOrNull() ?: 1
                            )
                            showAddBillDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึกบิล", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBillDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }
}

