package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CashCategories
import com.example.data.CashEntry
import com.example.data.CashType
import com.example.data.LedgerTransaction
import com.example.data.Party
import com.example.data.PartyType
import com.example.data.TxDirection
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.TaliKhataThemeTokens
import com.example.util.BengaliFormat
import kotlin.math.abs

@Composable
fun PartyAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val bgColor = remember(name) {
        val hash = abs(name.hashCode())
        AvatarColors[hash % AvatarColors.size]
    }
    val initials = remember(name) { BengaliFormat.initialsFor(name) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = bgColor,
            style = if (size >= 48.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun EmptyKhataIllustrationView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_khata)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(4f / 3f),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_khata,
                contentDescription = stringResource(R.string.cd_empty_illustration),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.clip(RoundedCornerShape(24.dp)),
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_action_button"),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyEditorSheet(
    existingParty: Party? = null,
    defaultType: PartyType = PartyType.CUSTOMER,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, address: String, type: PartyType, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existingParty?.name.orEmpty()) }
    var phone by remember { mutableStateOf(existingParty?.phone.orEmpty()) }
    var address by remember { mutableStateOf(existingParty?.address.orEmpty()) }
    var note by remember { mutableStateOf(existingParty?.note.orEmpty()) }
    var selectedType by remember { mutableStateOf(existingParty?.parsedType ?: defaultType) }
    var nameError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Text(
                text = if (existingParty == null) "নতুন খাতা যোগ করুন" else "খাতার তথ্য সম্পাদনা",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Type segmented toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PartyType.entries.forEach { type ->
                    val selected = selectedType == type
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { selectedType = type }
                            .testTag("party_type_${type.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = type.labelBn,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(80)
                    nameError = null
                },
                label = { Text("নাম *") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_name_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(20) },
                label = { Text("মোবাইল নম্বর") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_phone_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(150) },
                label = { Text("ঠিকানা (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("মন্তব্য (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Rounded.NoteAlt, contentDescription = null) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        if (name.trim().isEmpty()) {
                            nameError = "অনুগ্রহ করে নাম লিখুন"
                            return@Button
                        }
                        onSave(name.trim(), phone.trim(), address.trim(), selectedType, note.trim())
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_party_button"),
                ) {
                    Text(stringResource(R.string.save))
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    partyName: String,
    initialDirection: TxDirection,
    existingTx: LedgerTransaction? = null,
    useBengaliDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (direction: TxDirection, amount: Double, note: String, dateMillis: Long) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledger = TaliKhataThemeTokens.ledger

    var direction by remember { mutableStateOf(existingTx?.parsedDirection ?: initialDirection) }
    var amountText by remember {
        mutableStateOf(
            existingTx?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            }.orEmpty()
        )
    }
    var note by remember { mutableStateOf(existingTx?.note.orEmpty()) }
    var dateMillis by remember { mutableLongStateOf(existingTx?.entryDateMillis ?: System.currentTimeMillis()) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val accentColor = if (direction == TxDirection.GIVEN) ledger.payable else ledger.receivable
    val accentBg = if (direction == TxDirection.GIVEN) ledger.payableContainer else ledger.receivableContainer
    val quickAmounts = listOf(100, 500, 1000, 2000, 5000)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingTx == null) "নতুন লেনদেন" else "লেনদেন সম্পাদনা",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = partyName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (existingTx != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.delete))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(TxDirection.GIVEN to "দিলাম (বাকি)", TxDirection.RECEIVED to "পেলাম (জমা)").forEach { (dir, label) ->
                    val selected = direction == dir
                    val tint = if (dir == TxDirection.GIVEN) ledger.payable else ledger.receivable
                    val bg = if (dir == TxDirection.GIVEN) ledger.payableContainer else ledger.receivableContainer
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) bg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.5.dp, tint) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { direction = dir }
                            .testTag("tx_dir_${dir.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.take(12)
                    amountError = null
                },
                label = { Text("টাকার পরিমাণ (৳) *") },
                prefix = {
                    Text(
                        text = "৳ ",
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickAmounts.forEach { preset ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            amountText = preset.toString()
                            amountError = null
                        },
                        label = {
                            Text("+৳${BengaliFormat.formatNumber(preset.toDouble(), useBengaliDigits)}")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = accentBg.copy(alpha = 0.65f),
                            labelColor = accentColor,
                        ),
                        border = null,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("বিবরণ / পণ্যের নাম (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Rounded.NoteAlt, contentDescription = null) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable { showDatePicker = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "তারিখ: ${BengaliFormat.formatDateLabel(dateMillis, useBengaliDigits)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = "পরিবর্তন",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val parsed = BengaliFormat.parseAmount(amountText)
                    if (parsed == null || parsed <= 0.0 || parsed > 100_000_000.0) {
                        amountError = "সঠিক টাকার পরিমাণ লিখুন"
                        return@Button
                    }
                    onSave(direction, parsed, note.trim(), dateMillis)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_tx_button"),
            ) {
                Text(
                    text = "${direction.labelBn} হিসাব সংরক্ষণ করুন",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CashEntryEditorSheet(
    initialType: CashType,
    existingEntry: CashEntry? = null,
    useBengaliDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (type: CashType, amount: Double, category: String, note: String, dateMillis: Long) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledger = TaliKhataThemeTokens.ledger

    var cashType by remember { mutableStateOf(existingEntry?.parsedCashType ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existingEntry?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            }.orEmpty()
        )
    }
    var category by remember {
        mutableStateOf(
            existingEntry?.category ?: if (initialType == CashType.CASH_IN) CashCategories.cashIn.first() else CashCategories.cashOut.first()
        )
    }
    var note by remember { mutableStateOf(existingEntry?.note.orEmpty()) }
    var dateMillis by remember { mutableLongStateOf(existingEntry?.entryDateMillis ?: System.currentTimeMillis()) }
    var amountError by remember { mutableStateOf<String?>(null) }

    val accentColor = if (cashType == CashType.CASH_IN) ledger.receivable else ledger.payable
    val accentBg = if (cashType == CashType.CASH_IN) ledger.receivableContainer else ledger.payableContainer
    val categories = if (cashType == CashType.CASH_IN) CashCategories.cashIn else CashCategories.cashOut

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existingEntry == null) "ক্যাশবক্সে এন্ট্রি যোগ" else "ক্যাশ এন্ট্রি সম্পাদনা",
                    style = MaterialTheme.typography.titleLarge,
                )
                if (existingEntry != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.delete))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(CashType.CASH_IN to "ক্যাশ ইন (আয়)", CashType.CASH_OUT to "ক্যাশ আউট (খরচ)").forEach { (type, label) ->
                    val selected = cashType == type
                    val tint = if (type == CashType.CASH_IN) ledger.receivable else ledger.payable
                    val bg = if (type == CashType.CASH_IN) ledger.receivableContainer else ledger.payableContainer
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) bg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.5.dp, tint) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                cashType = type
                                val options = if (type == CashType.CASH_IN) CashCategories.cashIn else CashCategories.cashOut
                                if (category !in options) category = options.first()
                            }
                            .testTag("cash_type_${type.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.take(12)
                    amountError = null
                },
                label = { Text("টাকার পরিমাণ (৳) *") },
                prefix = {
                    Text("৳ ", color = accentColor, fontWeight = FontWeight.Bold)
                },
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cash_amount_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "খাত নির্বাচন করুন",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    val selected = category == cat
                    FilterChip(
                        selected = selected,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentBg,
                            selectedLabelColor = accentColor,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("বিবরণ (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Rounded.NoteAlt, contentDescription = null) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val parsed = BengaliFormat.parseAmount(amountText)
                    if (parsed == null || parsed <= 0.0 || parsed > 100_000_000.0) {
                        amountError = "সঠিক টাকার পরিমাণ লিখুন"
                        return@Button
                    }
                    onSave(cashType, parsed, category.ifBlank { cashType.labelBn }, note.trim(), dateMillis)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_cash_button"),
            ) {
                Text("${cashType.labelBn} সংরক্ষণ করুন", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "মুছে ফেলুন",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_delete_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
