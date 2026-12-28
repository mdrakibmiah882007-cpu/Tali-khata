package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessProfile
import com.example.data.CashEntry
import com.example.data.CashType
import com.example.data.ReportPeriod
import com.example.data.UiState
import com.example.ui.components.CashEntryEditorSheet
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyKhataIllustrationView
import com.example.ui.theme.TaliKhataThemeTokens
import com.example.ui.viewmodel.CashboxSummary
import com.example.util.BengaliFormat

@Composable
fun CashboxScreen(
    profile: BusinessProfile,
    summary: CashboxSummary,
    cashState: UiState<List<CashEntry>>,
    selectedPeriod: ReportPeriod,
    onPeriodChange: (ReportPeriod) -> Unit,
    onAddCashEntry: (CashType, Double, String, String, Long) -> Unit,
    onUpdateCashEntry: (String, CashType, Double, String, String, Long) -> Unit,
    onDeleteCashEntry: (String) -> Unit,
) {
    val ledger = TaliKhataThemeTokens.ledger
    val useBn = profile.useBengaliDigits

    var addSheetType by remember { mutableStateOf<CashType?>(null) }
    var editingEntry by remember { mutableStateOf<CashEntry?>(null) }
    var deleteConfirm by remember { mutableStateOf<CashEntry?>(null) }

    val filteredEntries = remember(cashState, selectedPeriod) {
        val list = (cashState as? UiState.Success)?.data ?: emptyList()
        val days = selectedPeriod.days ?: return@remember list
        val cutoff = BengaliFormat.startOfDaysAgo(days)
        list.filter { it.entryDateMillis >= cutoff }
    }

    val periodIn = remember(filteredEntries) {
        filteredEntries.filter { it.parsedCashType == CashType.CASH_IN }.sumOf { it.amount }
    }
    val periodOut = remember(filteredEntries) {
        filteredEntries.filter { it.parsedCashType == CashType.CASH_OUT }.sumOf { it.amount }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "cash_hero") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ledger.receivable, Color(0xFF065F46))
                                ),
                                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp),
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "দৈনিক ক্যাশবক্স",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = stringResource(R.string.cash_in_hand),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = BengaliFormat.formatTaka(summary.cashInHand, useBn),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = if (summary.cashInHand >= 0) ledger.receivable else ledger.payable,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (profile.openingCash > 0.0) {
                                    Text(
                                        text = "প্রারম্ভিক ক্যাশ: ${BengaliFormat.formatTaka(profile.openingCash, useBn)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ledger.receivableContainer,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "${selectedPeriod.labelBn} ক্যাশ ইন",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ledger.receivable,
                                            )
                                            Text(
                                                text = BengaliFormat.formatTaka(periodIn, useBn),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ledger.receivable,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ledger.payableContainer,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "${selectedPeriod.labelBn} ক্যাশ আউট",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ledger.payable,
                                            )
                                            Text(
                                                text = BengaliFormat.formatTaka(periodOut, useBn),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ledger.payable,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "period_chips") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(top = 14.dp, bottom = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ReportPeriod.entries) { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { onPeriodChange(period) },
                            label = { Text(period.labelBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ledger.receivableContainer,
                                selectedLabelColor = ledger.receivable,
                            ),
                        )
                    }
                }
            }

            when (cashState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = cashState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredEntries.isEmpty()) {
                        item(key = "empty") {
                            EmptyKhataIllustrationView(
                                title = stringResource(R.string.empty_cashbox_title),
                                subtitle = stringResource(R.string.empty_cashbox_subtitle),
                                modifier = Modifier.widthIn(max = 600.dp),
                            )
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            val isIn = entry.parsedCashType == CashType.CASH_IN
                            val tint = if (isIn) ledger.receivable else ledger.payable
                            val bg = if (isIn) ledger.receivableContainer else ledger.payableContainer
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .padding(horizontal = 16.dp, vertical = 5.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { editingEntry = entry }
                                    .testTag("cash_row_${entry.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(bg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isIn) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.category.ifBlank { entry.parsedCashType.labelBn },
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (entry.note.isNotBlank()) {
                                            Text(
                                                text = entry.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = BengaliFormat.formatDateTime(entry.entryDateMillis, useBn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = (if (isIn) "+" else "-") + BengaliFormat.formatTaka(entry.amount, useBn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tint,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Cash In / Cash Out Action Row
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { addSheetType = CashType.CASH_IN },
                    colors = ButtonDefaults.buttonColors(containerColor = ledger.receivable, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cash_in_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ক্যাশ ইন", style = MaterialTheme.typography.titleSmall)
                }
                Button(
                    onClick = { addSheetType = CashType.CASH_OUT },
                    colors = ButtonDefaults.buttonColors(containerColor = ledger.payable, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cash_out_button"),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ক্যাশ আউট", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

    if (addSheetType != null) {
        CashEntryEditorSheet(
            initialType = addSheetType!!,
            useBengaliDigits = useBn,
            onDismiss = { addSheetType = null },
            onSave = { type, amount, category, note, millis ->
                onAddCashEntry(type, amount, category, note, millis)
                addSheetType = null
            },
        )
    }

    if (editingEntry != null) {
        val entry = editingEntry!!
        CashEntryEditorSheet(
            initialType = entry.parsedCashType,
            existingEntry = entry,
            useBengaliDigits = useBn,
            onDismiss = { editingEntry = null },
            onSave = { type, amount, category, note, millis ->
                onUpdateCashEntry(entry.id, type, amount, category, note, millis)
                editingEntry = null
            },
            onDelete = {
                deleteConfirm = entry
                editingEntry = null
            },
        )
    }

    if (deleteConfirm != null) {
        val entry = deleteConfirm!!
        ConfirmDeleteDialog(
            title = "ক্যাশ এন্ট্রি মুছে ফেলবেন?",
            message = "${BengaliFormat.formatTaka(entry.amount, useBn)}-এর এই এন্ট্রিটি মুছে যাবে।",
            onDismiss = { deleteConfirm = null },
            onConfirm = {
                onDeleteCashEntry(entry.id)
                deleteConfirm = null
            },
        )
    }
}
