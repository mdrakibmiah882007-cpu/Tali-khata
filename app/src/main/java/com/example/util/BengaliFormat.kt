package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.Party
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object BengaliFormat {

    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val bnMonths = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )
    private val bnWeekdays = arrayOf(
        "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি"
    )

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseAmount(input: String): Double? {
        val normalized = normalizeDigits(input)
            .replace(",", "")
            .replace("৳", "")
            .trim()
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite()) value else null
    }

    /** Formats a number using South Asian grouping (e.g., 1,25,000) with optional decimals. */
    fun formatNumber(value: Double, useBengaliDigits: Boolean): String {
        val absValue = abs(value)
        val rounded = (absValue * 100.0).roundToLong() / 100.0
        val whole = rounded.toLong()
        val frac = ((rounded - whole) * 100.0).roundToLong()

        val grouped = formatSouthAsianInteger(whole)
        val raw = if (frac == 0L) {
            grouped
        } else {
            val fracStr = String.format(Locale.US, "%02d", frac).trimEnd('0')
            "$grouped.$fracStr"
        }
        return if (useBengaliDigits) toBengaliDigits(raw) else raw
    }

    fun formatTaka(value: Double, useBengaliDigits: Boolean, showSign: Boolean = false): String {
        val prefix = when {
            showSign && value > 0.0 -> "+৳"
            showSign && value < 0.0 -> "-৳"
            else -> "৳"
        }
        return "$prefix${formatNumber(value, useBengaliDigits)}"
    }

    fun formatCount(count: Int, useBengaliDigits: Boolean): String {
        val raw = count.toString()
        return if (useBengaliDigits) toBengaliDigits(raw) else raw
    }

    private fun formatSouthAsianInteger(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val lastThree = s.substring(s.length - 3)
        var rest = s.substring(0, s.length - 3)
        val groups = mutableListOf<String>()
        while (rest.length > 2) {
            groups.add(0, rest.substring(rest.length - 2))
            rest = rest.substring(0, rest.length - 2)
        }
        if (rest.isNotEmpty()) {
            groups.add(0, rest)
        }
        return "${groups.joinToString(",")},$lastThree"
    }

    fun formatDateLabel(epochMillis: Long, useBengaliDigits: Boolean): String {
        val target = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        return when {
            isSameDay(target, today) -> "আজ"
            isSameDay(target, yesterday) -> "গতকাল"
            else -> {
                val day = target.get(Calendar.DAY_OF_MONTH).toString()
                val month = bnMonths[target.get(Calendar.MONTH)]
                val year = target.get(Calendar.YEAR).toString()
                val raw = "$day $month $year"
                if (useBengaliDigits) toBengaliDigits(raw) else raw
            }
        }
    }

    fun formatDateTime(epochMillis: Long, useBengaliDigits: Boolean): String {
        val dateLabel = formatDateLabel(epochMillis, useBengaliDigits)
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..15 -> "দুপুর"
            in 16..18 -> "বিকাল"
            in 19..23 -> "রাত"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val timeRaw = String.format(Locale.US, "%d:%02d", hour12, minute)
        val timeFormatted = if (useBengaliDigits) toBengaliDigits(timeRaw) else timeRaw
        return "$dateLabel • $period $timeFormatted"
    }

    fun formatShortWeekday(epochMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val idx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        return bnWeekdays[idx]
    }

    fun isSameDay(calA: Calendar, calB: Calendar): Boolean {
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun isToday(epochMillis: Long): Boolean {
        val target = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return isSameDay(target, Calendar.getInstance())
    }

    fun startOfDaysAgo(daysAgo: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }.timeInMillis
    }

    fun initialsFor(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "?"
        val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            "${parts[0].first()}${parts[1].first()}"
        } else {
            parts[0].take(1)
        }
    }

    fun buildReminderMessage(
        party: Party,
        shopName: String,
        template: String,
        useBengaliDigits: Boolean,
    ): String {
        val activeTemplate = template.ifBlank {
            "আসসালামু আলাইকুম {name}, {shop} থেকে জানাচ্ছি যে আপনার বর্তমান বাকি {amount} টাকা। সুবিধামতো পরিশোধ করার অনুরোধ রইল। ধন্যবাদ!"
        }
        val formattedAmount = formatNumber(abs(party.balance), useBengaliDigits)
        return activeTemplate
            .replace("{name}", party.name)
            .replace("{shop}", shopName.ifBlank { "আমাদের দোকান" })
            .replace("{amount}", formattedAmount)
    }

    fun dialPhone(context: Context, phone: String) {
        val sanitized = normalizeDigits(phone).filter { it.isDigit() || it == '+' }
        if (sanitized.isBlank()) {
            Toast.makeText(context, "ফোন নম্বর যুক্ত নেই", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "কল করা সম্ভব হয়নি", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendSmsReminder(context: Context, phone: String, message: String) {
        val sanitized = normalizeDigits(phone).filter { it.isDigit() || it == '+' }
        try {
            if (sanitized.isNotBlank()) {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$sanitized")).apply {
                    putExtra("sms_body", message)
                }
                context.startActivity(intent)
            } else {
                shareText(context, message, "তাগাদা পাঠান")
            }
        } catch (_: Exception) {
            shareText(context, message, "তাগাদা পাঠান")
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String) {
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        } catch (_: Exception) {
            Toast.makeText(context, "শেয়ার করা সম্ভব হয়নি", Toast.LENGTH_SHORT).show()
        }
    }
}
