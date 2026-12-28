package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PartyType(val labelBn: String) {
    CUSTOMER("কাস্টমার"),
    SUPPLIER("সাপ্লায়ার");

    companion object {
        fun fromRaw(raw: String?): PartyType =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class TxDirection(val labelBn: String) {
    GIVEN("দিলাম"),
    RECEIVED("পেলাম");

    companion object {
        fun fromRaw(raw: String?): TxDirection =
            entries.firstOrNull { it.name == raw } ?: GIVEN
    }
}

enum class CashType(val labelBn: String) {
    CASH_IN("ক্যাশ ইন"),
    CASH_OUT("ক্যাশ আউট");

    companion object {
        fun fromRaw(raw: String?): CashType =
            entries.firstOrNull { it.name == raw } ?: CASH_IN
    }
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
    val userId: String = "",
    val businessName: String = "আমার দোকান",
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val openingCash: Double = 0.0,
    val reminderTemplate: String = "",
    val useBengaliDigits: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Party(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val partyType: String = PartyType.CUSTOMER.name,
    val note: String = "",
    val balance: Double = 0.0,
    val transactionCount: Long = 0L,
    val lastTransactionAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: PartyType get() = PartyType.fromRaw(partyType)
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val partyType: String = PartyType.CUSTOMER.name,
    val direction: String = TxDirection.GIVEN.name,
    val amount: Double = 0.0,
    val note: String = "",
    val entryDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedDirection: TxDirection get() = TxDirection.fromRaw(direction)
    val parsedPartyType: PartyType get() = PartyType.fromRaw(partyType)
}

@Keep
@IgnoreExtraProperties
data class CashEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cashType: String = CashType.CASH_IN.name,
    val amount: Double = 0.0,
    val category: String = "",
    val note: String = "",
    val entryDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCashType: CashType get() = CashType.fromRaw(cashType)
}

object CashCategories {
    val cashIn = listOf("নগদ বিক্রি", "বাকি আদায়", "অন্যান্য আয়", "মালিক জমা")
    val cashOut = listOf("মাল ক্রয়", "দোকান ভাড়া", "বিদ্যুৎ বিল", "বেতন", "যাতায়াত", "অন্যান্য খরচ")
}

enum class PartyFilter(val labelBn: String) {
    ALL("সবাই"),
    CUSTOMER("কাস্টমার"),
    SUPPLIER("সাপ্লায়ার"),
    DUE("বাকি আছে"),
}

enum class PartySort(val labelBn: String) {
    RECENT("সর্বশেষ লেনদেন"),
    HIGHEST_DUE("বেশি বাকি"),
    NAME("নাম অনুযায়ী"),
}

enum class ReportPeriod(val labelBn: String, val days: Int?) {
    TODAY("আজ", 0),
    WEEK("৭ দিন", 6),
    MONTH("৩০ দিন", 29),
    ALL("সব", null),
}
