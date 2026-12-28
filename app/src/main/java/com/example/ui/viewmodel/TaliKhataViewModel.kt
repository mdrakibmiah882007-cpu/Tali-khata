package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessProfile
import com.example.data.CashEntry
import com.example.data.CashType
import com.example.data.LedgerTransaction
import com.example.data.Party
import com.example.data.PartyFilter
import com.example.data.PartySort
import com.example.data.PartyType
import com.example.data.ReportPeriod
import com.example.data.TaliKhataRepository
import com.example.data.TxDirection
import com.example.data.UiState
import com.example.data.friendlyFirestoreMessage
import com.example.util.BengaliFormat
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KhataSummary(
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val customerCount: Int = 0,
    val supplierCount: Int = 0,
    val duePartyCount: Int = 0,
    val todayGiven: Double = 0.0,
    val todayReceived: Double = 0.0,
)

data class CashboxSummary(
    val cashInHand: Double = 0.0,
    val totalCashIn: Double = 0.0,
    val totalCashOut: Double = 0.0,
    val todayCashIn: Double = 0.0,
    val todayCashOut: Double = 0.0,
)

data class DayFlowBucket(
    val dayLabel: String,
    val cashIn: Double,
    val cashOut: Double,
)

class TaliKhataViewModel(
    private val repository: TaliKhataRepository,
    val currentUserId: String,
    private val userDisplayName: String?,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _partyFilter = MutableStateFlow(PartyFilter.ALL)
    val partyFilter: StateFlow<PartyFilter> = _partyFilter.asStateFlow()

    private val _partySort = MutableStateFlow(PartySort.RECENT)
    val partySort: StateFlow<PartySort> = _partySort.asStateFlow()

    private val _cashPeriod = MutableStateFlow(ReportPeriod.TODAY)
    val cashPeriod: StateFlow<ReportPeriod> = _cashPeriod.asStateFlow()

    private val _reportPeriod = MutableStateFlow(ReportPeriod.WEEK)
    val reportPeriod: StateFlow<ReportPeriod> = _reportPeriod.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile(currentUserId, userDisplayName)
        }
    }

    val profileState: StateFlow<BusinessProfile> = repository.observeProfile(currentUserId)
        .map { it ?: BusinessProfile(userId = currentUserId, ownerName = userDisplayName.orEmpty()) }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Profile observe error", rootCause(error))
            emit(BusinessProfile(userId = currentUserId, ownerName = userDisplayName.orEmpty()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = BusinessProfile(userId = currentUserId, ownerName = userDisplayName.orEmpty()),
        )

    val partiesState: StateFlow<UiState<List<Party>>> = repository.observeParties(currentUserId)
        .map<List<Party>, UiState<List<Party>>> { UiState.Success(it) }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            val root = rootCause(error)
            Log.w(TAG, "Parties observe error", root)
            emit(UiState.Error(friendlyFirestoreMessage(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
            .catch { error ->
                if (isPureCancellation(error)) throw error
                val root = rootCause(error)
                Log.w(TAG, "Transactions observe error", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val cashEntriesState: StateFlow<UiState<List<CashEntry>>> =
        repository.observeCashEntries(currentUserId)
            .map<List<CashEntry>, UiState<List<CashEntry>>> { UiState.Success(it) }
            .catch { error ->
                if (isPureCancellation(error)) throw error
                val root = rootCause(error)
                Log.w(TAG, "Cash entries observe error", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val filteredParties: StateFlow<List<Party>> = combine(
        partiesState,
        _searchQuery,
        _partyFilter,
        _partySort,
    ) { state, query, filter, sort ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val normalizedQuery = BengaliFormat.normalizeDigits(query).trim().lowercase()
        val filtered = list.filter { party ->
            val matchesFilter = when (filter) {
                PartyFilter.ALL -> true
                PartyFilter.CUSTOMER -> party.parsedType == PartyType.CUSTOMER
                PartyFilter.SUPPLIER -> party.parsedType == PartyType.SUPPLIER
                PartyFilter.DUE -> party.balance > 0.009 || party.balance < -0.009
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                party.name.lowercase().contains(query.trim().lowercase()) ||
                BengaliFormat.normalizeDigits(party.phone).lowercase().contains(normalizedQuery) ||
                party.address.lowercase().contains(query.trim().lowercase())
            matchesFilter && matchesQuery
        }
        when (sort) {
            PartySort.RECENT -> filtered.sortedByDescending {
                (it.lastTransactionAt ?: it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L
            }
            PartySort.HIGHEST_DUE -> filtered.sortedByDescending { kotlin.math.abs(it.balance) }
            PartySort.NAME -> filtered.sortedBy { it.name.lowercase() }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val khataSummary: StateFlow<KhataSummary> = combine(partiesState, transactionsState) { pState, tState ->
        val parties = (pState as? UiState.Success)?.data ?: emptyList()
        val txs = (tState as? UiState.Success)?.data ?: emptyList()
        val totalReceivable = parties.filter { it.balance > 0.0 }.sumOf { it.balance }
        val totalPayable = parties.filter { it.balance < 0.0 }.sumOf { kotlin.math.abs(it.balance) }
        val todayTxs = txs.filter { BengaliFormat.isToday(it.entryDateMillis) }
        KhataSummary(
            totalReceivable = totalReceivable,
            totalPayable = totalPayable,
            customerCount = parties.count { it.parsedType == PartyType.CUSTOMER },
            supplierCount = parties.count { it.parsedType == PartyType.SUPPLIER },
            duePartyCount = parties.count { kotlin.math.abs(it.balance) > 0.009 },
            todayGiven = todayTxs.filter { it.parsedDirection == TxDirection.GIVEN }.sumOf { it.amount },
            todayReceived = todayTxs.filter { it.parsedDirection == TxDirection.RECEIVED }.sumOf { it.amount },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = KhataSummary(),
    )

    val cashboxSummary: StateFlow<CashboxSummary> = combine(profileState, cashEntriesState) { profile, cState ->
        val entries = (cState as? UiState.Success)?.data ?: emptyList()
        val totalIn = entries.filter { it.parsedCashType == CashType.CASH_IN }.sumOf { it.amount }
        val totalOut = entries.filter { it.parsedCashType == CashType.CASH_OUT }.sumOf { it.amount }
        val todayEntries = entries.filter { BengaliFormat.isToday(it.entryDateMillis) }
        CashboxSummary(
            cashInHand = profile.openingCash + totalIn - totalOut,
            totalCashIn = totalIn,
            totalCashOut = totalOut,
            todayCashIn = todayEntries.filter { it.parsedCashType == CashType.CASH_IN }.sumOf { it.amount },
            todayCashOut = todayEntries.filter { it.parsedCashType == CashType.CASH_OUT }.sumOf { it.amount },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CashboxSummary(),
    )

    val last7DaysCashFlow: StateFlow<List<DayFlowBucket>> = cashEntriesState.map { cState ->
        val entries = (cState as? UiState.Success)?.data ?: emptyList()
        (6 downTo 0).map { daysAgo ->
            val start = BengaliFormat.startOfDaysAgo(daysAgo)
            val end = start + 86_400_000L
            val dayEntries = entries.filter { it.entryDateMillis in start until end }
            DayFlowBucket(
                dayLabel = if (daysAgo == 0) "আজ" else BengaliFormat.formatShortWeekday(start),
                cashIn = dayEntries.filter { it.parsedCashType == CashType.CASH_IN }.sumOf { it.amount },
                cashOut = dayEntries.filter { it.parsedCashType == CashType.CASH_OUT }.sumOf { it.amount },
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    // --- UI FILTER ACTIONS ---
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setPartyFilter(filter: PartyFilter) {
        _partyFilter.value = filter
    }

    fun setPartySort(sort: PartySort) {
        _partySort.value = sort
    }

    fun setCashPeriod(period: ReportPeriod) {
        _cashPeriod.value = period
    }

    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    // --- MUTATION ACTIONS ---

    fun addParty(
        name: String,
        phone: String,
        address: String,
        partyType: PartyType,
        note: String,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addParty(currentUserId, name, phone, address, partyType, note)
            _isBusy.value = false
            result.onSuccess { newId ->
                _messages.tryEmit("নতুন খাতা যোগ করা হয়েছে")
                onCreated(newId)
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun updateParty(
        partyId: String,
        name: String,
        phone: String,
        address: String,
        partyType: PartyType,
        note: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateParty(currentUserId, partyId, name, phone, address, partyType, note)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("খাতার তথ্য আপডেট হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteParty(partyId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deletePartyWithTransactions(currentUserId, partyId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("খাতা মুছে ফেলা হয়েছে")
                onDeleted()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun addTransaction(
        party: Party,
        direction: TxDirection,
        amount: Double,
        note: String,
        entryDateMillis: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addTransaction(
                userId = currentUserId,
                party = party,
                direction = direction,
                amount = amount,
                note = note,
                entryDateMillis = entryDateMillis,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("${direction.labelBn} হিসাব সংরক্ষিত হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun updateTransaction(
        original: LedgerTransaction,
        newDirection: TxDirection,
        newAmount: Double,
        newNote: String,
        newEntryDateMillis: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateTransaction(
                userId = currentUserId,
                original = original,
                newDirection = newDirection,
                newAmount = newAmount,
                newNote = newNote,
                newEntryDateMillis = newEntryDateMillis,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("লেনদেন সংশোধন করা হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteTransaction(tx: LedgerTransaction, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTransaction(currentUserId, tx)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("লেনদেন মুছে ফেলা হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun addCashEntry(
        cashType: CashType,
        amount: Double,
        category: String,
        note: String,
        entryDateMillis: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addCashEntry(
                userId = currentUserId,
                cashType = cashType,
                amount = amount,
                category = category,
                note = note,
                entryDateMillis = entryDateMillis,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("${cashType.labelBn} সংরক্ষিত হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun updateCashEntry(
        entryId: String,
        cashType: CashType,
        amount: Double,
        category: String,
        note: String,
        entryDateMillis: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateCashEntry(
                userId = currentUserId,
                entryId = entryId,
                cashType = cashType,
                amount = amount,
                category = category,
                note = note,
                entryDateMillis = entryDateMillis,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("ক্যাশ এন্ট্রি আপডেট হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteCashEntry(entryId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCashEntry(currentUserId, entryId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("ক্যাশ এন্ট্রি মুছে ফেলা হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun saveProfile(
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        openingCash: Double,
        reminderTemplate: String,
        useBengaliDigits: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveProfile(
                userId = currentUserId,
                businessName = businessName,
                ownerName = ownerName,
                phone = phone,
                address = address,
                openingCash = openingCash,
                reminderTemplate = reminderTemplate,
                useBengaliDigits = useBengaliDigits,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("দোকানের তথ্য সংরক্ষিত হয়েছে")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun toggleBengaliDigits(useBengaliDigits: Boolean) {
        viewModelScope.launch {
            repository.updateBengaliDigitsPreference(currentUserId, useBengaliDigits)
        }
    }

    private fun rootCause(error: Throwable): Throwable =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull() ?: error

    private fun isPureCancellation(error: Throwable): Boolean =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull() == null && error is CancellationException

    private companion object {
        const val TAG = "TaliKhataVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
