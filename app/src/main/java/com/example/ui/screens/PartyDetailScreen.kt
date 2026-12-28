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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessProfile
import com.example.data.LedgerTransaction
import com.example.data.Party
import com.example.data.TxDirection
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyKhataIllustrationView
import com.example.ui.components.PartyAvatar
import com.example.ui.components.PartyEditorSheet
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.theme.TaliKhataThemeTokens
import com.example.util.BengaliFormat
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyDetailScreen(
    party: Party,
    transactions: List<LedgerTransaction>,
    profile: BusinessProfile,
    onBack: () -> Unit,
    onAddTransaction: (TxDirection, Double, String, Long) -> Unit,
    onUpdateTransaction: (LedgerTransaction, TxDirection, Double, String, Long) -> Unit,
    onDeleteTransaction: (LedgerTransaction) -> Unit,
    onUpdateParty: (String, String, String, com.example.data.PartyType, String) -> Unit,
    onDeleteParty: () -> Unit,
) {
    val context = LocalContext.current
    val ledger = TaliKhataThemeTokens.ledger
    val useBn = profile.useBengaliDigits

    var txSheetDirection by remember { mutableStateOf<TxDirection?>(null) }
    var editingTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var showEditParty by remember { mutableStateOf(false) }
    var showDeletePartyConfirm by remember { mutableStateOf(false) }
    var deleteTxConfirm by remember { mutableStateOf<LedgerTransaction?>(null) }

    val isReceivable = party.balance > 0.009
    val isPayable = party.balance < -0.009
    val balanceColor = when {
        isReceivable -> ledger.receivable
        isPayable -> ledger.payable
        else -> ledger.settledText
    }
    val balanceBg = when {
        isReceivable -> ledger.receivableContainer
        isPayable -> ledger.payableContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val balanceTitle = when {
        isReceivable -> "মোট পাবো (বাকি আছে)"
        isPayable -> "মোট দেবো"
        else -> "হিসাব পরিশোধ"
    }

    val totalGiven = remember(transactions) {
        transactions.filter { it.parsedDirection == TxDirection.GIVEN }.sumOf { it.amount }
    }
    val totalReceived = remember(transactions) {
        transactions.filter { it.parsedDirection == TxDirection.RECEIVED }.sumOf { it.amount }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("party_detail_back")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PartyAvatar(name = party.name, size = 36.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = party.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = party.parsedType.labelBn + if (party.phone.isNotBlank()) " • ${if (useBn) BengaliFormat.toBengaliDigits(party.phone) else party.phone}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditParty = true },
                        modifier = Modifier.testTag("edit_party_button"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit))
                    }
                    IconButton(
                        onClick = { showDeletePartyConfirm = true },
                        modifier = Modifier.testTag("delete_party_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { txSheetDirection = TxDirection.GIVEN },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ledger.payable,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("party_given_button"),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("দিলাম (বাকি)", style = MaterialTheme.typography.titleSmall)
                    }
                    Button(
                        onClick = { txSheetDirection = TxDirection.RECEIVED },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ledger.receivable,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("party_received_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("পেলাম (জমা)", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Balance Hero Card
            item(key = "balance_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = balanceBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = balanceTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = balanceColor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = BengaliFormat.formatTaka(abs(party.balance), useBn),
                            style = MaterialTheme.typography.displayLarge,
                            color = balanceColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Text(
                                text = "মোট দিলাম: ${BengaliFormat.formatTaka(totalGiven, useBn)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ledger.payable,
                            )
                            Text(
                                text = "মোট পেলাম: ${BengaliFormat.formatTaka(totalReceived, useBn)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ledger.receivable,
                            )
                        }
                    }
                }
            }

            // Quick Actions (Call / Reminder)
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionButton(
                        icon = Icons.Rounded.Call,
                        label = "কল করুন",
                        enabled = party.phone.isNotBlank(),
                        onClick = { BengaliFormat.dialPhone(context, party.phone) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("party_call_button"),
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.Message,
                        label = "তাগাদা পাঠান",
                        enabled = true,
                        onClick = {
                            val msg = if (abs(party.balance) > 0.009) {
                                BengaliFormat.buildReminderMessage(
                                    party = party,
                                    shopName = profile.businessName,
                                    template = profile.reminderTemplate,
                                    useBengaliDigits = useBn,
                                )
                            } else {
                                "আসসালামু আলাইকুম ${party.name}, ${profile.businessName} থেকে জানাচ্ছি যে আপনার বর্তমান হিসাব সম্পূর্ণ পরিশোধ। ধন্যবাদ!"
                            }
                            BengaliFormat.sendSmsReminder(context, party.phone, msg)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("party_reminder_button"),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Statement Header Columns
            if (transactions.isNotEmpty()) {
                item(key = "table_header") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "বিবরণ ও তারিখ",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1.7f),
                            )
                            Text(
                                text = "দিলাম",
                                style = MaterialTheme.typography.labelLarge,
                                color = ledger.payable,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                            Text(
                                text = "পেলাম",
                                style = MaterialTheme.typography.labelLarge,
                                color = ledger.receivable,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                    }
                }

                items(transactions, key = { it.id }) { tx ->
                    val isGiven = tx.parsedDirection == TxDirection.GIVEN
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { editingTx = tx }
                            .testTag("tx_row_${tx.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1.7f)) {
                                Text(
                                    text = tx.note.ifBlank { tx.parsedDirection.labelBn },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = BengaliFormat.formatDateTime(tx.entryDateMillis, useBn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = if (isGiven) BengaliFormat.formatTaka(tx.amount, useBn) else "—",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Normal,
                                color = if (isGiven) ledger.payable else MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                            Text(
                                text = if (!isGiven) BengaliFormat.formatTaka(tx.amount, useBn) else "—",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (!isGiven) FontWeight.Bold else FontWeight.Normal,
                                color = if (!isGiven) ledger.receivable else MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                        HorizontalDivider(color = ledger.subtleDivider)
                    }
                }
            } else {
                item(key = "empty_tx") {
                    EmptyKhataIllustrationView(
                        title = stringResource(R.string.empty_transactions_title),
                        subtitle = stringResource(R.string.empty_transactions_subtitle),
                        modifier = Modifier.widthIn(max = 600.dp),
                    )
                }
            }
        }
    }

    if (txSheetDirection != null) {
        val dir = txSheetDirection!!
        TransactionEditorSheet(
            partyName = party.name,
            initialDirection = dir,
            useBengaliDigits = useBn,
            onDismiss = { txSheetDirection = null },
            onSave = { direction, amount, note, millis ->
                onAddTransaction(direction, amount, note, millis)
                txSheetDirection = null
            },
        )
    }

    if (editingTx != null) {
        val tx = editingTx!!
        TransactionEditorSheet(
            partyName = party.name,
            initialDirection = tx.parsedDirection,
            existingTx = tx,
            useBengaliDigits = useBn,
            onDismiss = { editingTx = null },
            onSave = { direction, amount, note, millis ->
                onUpdateTransaction(tx, direction, amount, note, millis)
                editingTx = null
            },
            onDelete = {
                deleteTxConfirm = tx
                editingTx = null
            },
        )
    }

    if (showEditParty) {
        PartyEditorSheet(
            existingParty = party,
            onDismiss = { showEditParty = false },
            onSave = { name, phone, address, type, note ->
                onUpdateParty(name, phone, address, type, note)
                showEditParty = false
            },
        )
    }

    if (showDeletePartyConfirm) {
        ConfirmDeleteDialog(
            title = "খাতাটি মুছে ফেলবেন?",
            message = "${party.name}-এর খাতা ও সব লেনদেন স্থায়ীভাবে মুছে যাবে।",
            onDismiss = { showDeletePartyConfirm = false },
            onConfirm = {
                showDeletePartyConfirm = false
                onDeleteParty()
            },
        )
    }

    if (deleteTxConfirm != null) {
        val tx = deleteTxConfirm!!
        ConfirmDeleteDialog(
            title = "লেনদেনটি মুছে ফেলবেন?",
            message = "${BengaliFormat.formatTaka(tx.amount, useBn)}-এর এই লেনদেনটি মুছলে মোট ব্যালেন্স স্বয়ংক্রিয়ভাবে হালনাগাদ হবে।",
            onDismiss = { deleteTxConfirm = null },
            onConfirm = {
                onDeleteTransaction(tx)
                deleteTxConfirm = null
            },
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            )
        }
    }
}
