package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.Party
import com.example.data.PartyFilter
import com.example.data.PartySort
import com.example.data.UiState
import com.example.ui.components.EmptyKhataIllustrationView
import com.example.ui.components.PartyAvatar
import com.example.ui.theme.TaliKhataThemeTokens
import com.example.ui.viewmodel.KhataSummary
import com.example.util.BengaliFormat
import kotlin.math.abs

@Composable
fun KhataHomeScreen(
    profile: BusinessProfile,
    summary: KhataSummary,
    partiesState: UiState<List<Party>>,
    filteredParties: List<Party>,
    searchQuery: String,
    activeFilter: PartyFilter,
    activeSort: PartySort,
    onSearchChange: (String) -> Unit,
    onFilterChange: (PartyFilter) -> Unit,
    onSortChange: (PartySort) -> Unit,
    onPartyClick: (Party) -> Unit,
    onAddPartyClick: () -> Unit,
) {
    val ledger = TaliKhataThemeTokens.ledger
    val useBn = profile.useBengaliDigits
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Hero Header + Overlapping Summary Card
            item(key = "header") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // Crimson top backdrop
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ledger.headerStart, ledger.headerEnd)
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
                        Spacer(modifier = Modifier.height(6.dp))
                        // Top bar row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.businessName.ifBlank { stringResource(R.string.app_name) },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${stringResource(R.string.cloud_synced)} • ${BengaliFormat.formatCount(summary.customerCount + summary.supplierCount, useBn)}টি খাতা",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        showSearchBar = !showSearchBar
                                        if (!showSearchBar) onSearchChange("")
                                    },
                                    modifier = Modifier.testTag("toggle_search_button"),
                                ) {
                                    Icon(
                                        imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.cd_search),
                                        tint = Color.White,
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showSortMenu = true },
                                        modifier = Modifier.testTag("sort_menu_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = stringResource(R.string.cd_sort),
                                            tint = Color.White,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                    ) {
                                        PartySort.entries.forEach { sort ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = sort.labelBn,
                                                        fontWeight = if (sort == activeSort) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (sort == activeSort) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                },
                                                onClick = {
                                                    onSortChange(sort)
                                                    showSortMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Elevated Receivable / Payable Summary Card
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 6.dp,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Total Receivable (পাবো)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onFilterChange(PartyFilter.DUE) }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(ledger.receivableContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ArrowDownward,
                                                    contentDescription = null,
                                                    tint = ledger.receivable,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "মোট পাবো",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = BengaliFormat.formatTaka(summary.totalReceivable, useBn),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = ledger.receivable,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(48.dp)
                                            .background(ledger.subtleDivider)
                                    )

                                    Spacer(modifier = Modifier.width(14.dp))

                                    // Total Payable (দেবো)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onFilterChange(PartyFilter.DUE) }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(ledger.payableContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ArrowUpward,
                                                    contentDescription = null,
                                                    tint = ledger.payable,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "মোট দেবো",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = BengaliFormat.formatTaka(summary.totalPayable, useBn),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = ledger.payable,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = ledger.subtleDivider)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Today's snapshot strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "আজ দিলাম: ${BengaliFormat.formatTaka(summary.todayGiven, useBn)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ledger.payable,
                                    )
                                    Text(
                                        text = "আজ পেলাম: ${BengaliFormat.formatTaka(summary.todayReceived, useBn)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ledger.receivable,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Search Bar
            item(key = "search_bar") {
                AnimatedVisibility(visible = showSearchBar || searchQuery.isNotBlank()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                            .testTag("party_search_input"),
                    )
                }
            }

            // Filter Chips
            item(key = "filters") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(top = 14.dp, bottom = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(PartyFilter.entries) { filter ->
                        val count = when (filter) {
                            PartyFilter.ALL -> summary.customerCount + summary.supplierCount
                            PartyFilter.CUSTOMER -> summary.customerCount
                            PartyFilter.SUPPLIER -> summary.supplierCount
                            PartyFilter.DUE -> summary.duePartyCount
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = {
                                Text(
                                    text = "${filter.labelBn} (${BengaliFormat.formatCount(count, useBn)})",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            // Body Content
            when (partiesState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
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
                                text = partiesState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredParties.isEmpty()) {
                        item(key = "empty") {
                            EmptyKhataIllustrationView(
                                title = if (searchQuery.isNotBlank() || activeFilter != PartyFilter.ALL) {
                                    "কোনো খাতা পাওয়া যায়নি"
                                } else {
                                    stringResource(R.string.empty_khata_title)
                                },
                                subtitle = if (searchQuery.isNotBlank() || activeFilter != PartyFilter.ALL) {
                                    "অন্য নাম দিয়ে খুঁজুন অথবা ফিল্টার পরিবর্তন করুন।"
                                } else {
                                    stringResource(R.string.empty_khata_subtitle)
                                },
                                actionLabel = if (searchQuery.isBlank() && activeFilter == PartyFilter.ALL) {
                                    stringResource(R.string.add_party)
                                } else null,
                                onAction = if (searchQuery.isBlank() && activeFilter == PartyFilter.ALL) onAddPartyClick else null,
                                modifier = Modifier.widthIn(max = 600.dp),
                            )
                        }
                    } else {
                        items(filteredParties, key = { it.id }) { party ->
                            PartyLedgerRow(
                                party = party,
                                useBengaliDigits = useBn,
                                onClick = { onPartyClick(party) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // Primary Add Party FAB
        ExtendedFloatingActionButton(
            onClick = onAddPartyClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = {
                Text(
                    text = stringResource(R.string.add_party),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_party_fab"),
        )
    }
}

@Composable
private fun PartyLedgerRow(
    party: Party,
    useBengaliDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ledger = TaliKhataThemeTokens.ledger
    val isReceivable = party.balance > 0.009
    val isPayable = party.balance < -0.009
    val amountColor = when {
        isReceivable -> ledger.receivable
        isPayable -> ledger.payable
        else -> ledger.settledText
    }
    val statusLabel = when {
        isReceivable -> stringResource(R.string.receivable_label)
        isPayable -> stringResource(R.string.payable_label)
        else -> stringResource(R.string.settled_label)
    }
    val lastMillis = (party.lastTransactionAt ?: party.updatedAt ?: party.createdAt)?.toDate()?.time

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("party_row_${party.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PartyAvatar(name = party.name, size = 46.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = party.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = party.parsedType.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (party.phone.isNotBlank()) {
                        Icon(
                            Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (useBengaliDigits) BengaliFormat.toBengaliDigits(party.phone) else party.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    } else if (lastMillis != null) {
                        Text(
                            text = BengaliFormat.formatDateLabel(lastMillis, useBengaliDigits),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "লেনদেন শুরু করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BengaliFormat.formatTaka(abs(party.balance), useBengaliDigits),
                    style = MaterialTheme.typography.titleMedium,
                    color = amountColor,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        isReceivable -> ledger.receivableContainer
                        isPayable -> ledger.payableContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = amountColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
