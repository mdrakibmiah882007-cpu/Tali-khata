package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessProfile
import com.example.data.LedgerTransaction
import com.example.data.Party
import com.example.data.ReportPeriod
import com.example.data.TxDirection
import com.example.ui.components.PartyAvatar
import com.example.ui.theme.TaliKhataThemeTokens
import com.example.ui.viewmodel.CashboxSummary
import com.example.ui.viewmodel.DayFlowBucket
import com.example.ui.viewmodel.KhataSummary
import com.example.util.BengaliFormat

@Composable
fun ReportsScreen(
    profile: BusinessProfile,
    khataSummary: KhataSummary,
    cashboxSummary: CashboxSummary,
    parties: List<Party>,
    transactions: List<LedgerTransaction>,
    last7DaysFlow: List<DayFlowBucket>,
    selectedPeriod: ReportPeriod,
    onPeriodChange: (ReportPeriod) -> Unit,
    onPartyClick: (Party) -> Unit,
) {
    val context = LocalContext.current
    val ledger = TaliKhataThemeTokens.ledger
    val useBn = profile.useBengaliDigits

    val periodTxs = remember(transactions, selectedPeriod) {
        val days = selectedPeriod.days ?: return@remember transactions
        val cutoff = BengaliFormat.startOfDaysAgo(days)
        transactions.filter { it.entryDateMillis >= cutoff }
    }
    val periodGiven = remember(periodTxs) {
        periodTxs.filter { it.parsedDirection == TxDirection.GIVEN }.sumOf { it.amount }
    }
    val periodReceived = remember(periodTxs) {
        periodTxs.filter { it.parsedDirection == TxDirection.RECEIVED }.sumOf { it.amount }
    }
    val topDebtors = remember(parties) {
        parties.filter { it.balance > 0.009 }
            .sortedByDescending { it.balance }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Assessment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ব্যবসার রিপোর্ট",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = profile.businessName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val reportText = buildString {
                                appendLine("📊 ${profile.businessName} — হিসাব সারসংক্ষেপ")
                                appendLine("সময়কাল: ${selectedPeriod.labelBn}")
                                appendLine("━━━━━━━━━━━━━━")
                                appendLine("মোট পাবো (বাকি): ${BengaliFormat.formatTaka(khataSummary.totalReceivable, useBn)}")
                                appendLine("মোট দেবো: ${BengaliFormat.formatTaka(khataSummary.totalPayable, useBn)}")
                                appendLine("${selectedPeriod.labelBn} দিলাম: ${BengaliFormat.formatTaka(periodGiven, useBn)}")
                                appendLine("${selectedPeriod.labelBn} পেলাম: ${BengaliFormat.formatTaka(periodReceived, useBn)}")
                                appendLine("হাতে নগদ (ক্যাশবক্স): ${BengaliFormat.formatTaka(cashboxSummary.cashInHand, useBn)}")
                                appendLine("আজকের ক্যাশ ইন: ${BengaliFormat.formatTaka(cashboxSummary.todayCashIn, useBn)}")
                                appendLine("আজকের ক্যাশ আউট: ${BengaliFormat.formatTaka(cashboxSummary.todayCashOut, useBn)}")
                            }
                            BengaliFormat.shareText(context, reportText, "রিপোর্ট শেয়ার করুন")
                        },
                        modifier = Modifier.testTag("share_report_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        item(key = "period") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(top = 12.dp, bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ReportPeriod.entries) { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { onPeriodChange(period) },
                        label = { Text(period.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }

        // KPI Grid
        item(key = "kpi_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiCard(
                        title = "${selectedPeriod.labelBn} দিলাম",
                        value = BengaliFormat.formatTaka(periodGiven, useBn),
                        accent = ledger.payable,
                        bg = ledger.payableContainer,
                        modifier = Modifier.weight(1f),
                    )
                    ReportKpiCard(
                        title = "${selectedPeriod.labelBn} পেলাম",
                        value = BengaliFormat.formatTaka(periodReceived, useBn),
                        accent = ledger.receivable,
                        bg = ledger.receivableContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiCard(
                        title = "নেট খাতা স্থিতি",
                        value = BengaliFormat.formatTaka(
                            khataSummary.totalReceivable - khataSummary.totalPayable,
                            useBn,
                            showSign = true,
                        ),
                        accent = MaterialTheme.colorScheme.onSurface,
                        bg = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    ReportKpiCard(
                        title = "হাতে নগদ",
                        value = BengaliFormat.formatTaka(cashboxSummary.cashInHand, useBn),
                        accent = ledger.amber,
                        bg = ledger.amberContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 7-Day Cash Flow Bar Chart (Canvas)
        item(key = "cashflow_chart") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "গত ৭ দিনের ক্যাশ প্রবাহ",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LegendDot(color = ledger.receivable, label = "ইন")
                            LegendDot(color = ledger.payable, label = "আউট")
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    val maxVal = last7DaysFlow.maxOfOrNull { maxOf(it.cashIn, it.cashOut) } ?: 0.0
                    val safeMax = if (maxVal <= 0.0) 1.0 else maxVal
                    val inColor = ledger.receivable
                    val outColor = ledger.payable
                    val baselineColor = ledger.subtleDivider

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val buckets = last7DaysFlow.ifEmpty {
                            List(7) { DayFlowBucket("", 0.0, 0.0) }
                        }
                        val groupWidth = size.width / buckets.size
                        val barWidth = (groupWidth * 0.28f).coerceAtMost(28f)
                        val maxBarHeight = size.height - 10f

                        // Baseline
                        drawLine(
                            color = baselineColor,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 2f,
                        )

                        buckets.forEachIndexed { index, bucket ->
                            val centerX = groupWidth * index + groupWidth / 2f
                            val inHeight = ((bucket.cashIn / safeMax).toFloat() * maxBarHeight)
                                .coerceAtLeast(if (bucket.cashIn > 0) 6f else 2f)
                            val outHeight = ((bucket.cashOut / safeMax).toFloat() * maxBarHeight)
                                .coerceAtLeast(if (bucket.cashOut > 0) 6f else 2f)

                            drawRoundRect(
                                color = if (bucket.cashIn > 0) inColor else baselineColor,
                                topLeft = Offset(centerX - barWidth - 3f, size.height - inHeight),
                                size = Size(barWidth, inHeight),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                            drawRoundRect(
                                color = if (bucket.cashOut > 0) outColor else baselineColor,
                                topLeft = Offset(centerX + 3f, size.height - outHeight),
                                size = Size(barWidth, outHeight),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        last7DaysFlow.forEach { bucket ->
                            Text(
                                text = bucket.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Top Debtors List
        item(key = "top_debtors_title") {
            Text(
                text = "সর্বোচ্চ বাকি তালিকা",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            )
        }

        if (topDebtors.isEmpty()) {
            item(key = "no_debtors") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = "বর্তমানে কোনো কাস্টমারের কাছে বাকি নেই।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            item(key = "debtors_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Column {
                        topDebtors.forEachIndexed { idx, party ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPartyClick(party) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PartyAvatar(name = party.name, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = party.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = party.parsedType.labelBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = BengaliFormat.formatTaka(party.balance, useBn),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ledger.receivable,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (idx < topDebtors.lastIndex) {
                                HorizontalDivider(color = ledger.subtleDivider)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportKpiCard(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
