package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaliKhataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("লেনদেন করতে Google দিয়ে লগ ইন করুন।")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("ব্যবহারকারীর অ্যাকাউন্ট পরিবর্তিত হয়েছে।")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun partiesCol(uid: String) = userDoc(uid).collection("parties")
    private fun txCol(uid: String) = userDoc(uid).collection("transactions")
    private fun cashCol(uid: String) = userDoc(uid).collection("cash_entries")

    // --- REALTIME OBSERVERS ---

    fun observeProfile(userId: String): Flow<BusinessProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BusinessProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsError = findFirestoreException(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeParties(userId: String): Flow<List<Party>> = flow {
        val path = "users/$userId/parties"
        emitAll(
            partiesCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Party::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = findFirestoreException(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            txCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.entryDateMillis }
                }
                .catch { error ->
                    val fsError = findFirestoreException(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCashEntries(userId: String): Flow<List<CashEntry>> = flow {
        val path = "users/$userId/cash_entries"
        emitAll(
            cashCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CashEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.entryDateMillis }
                }
                .catch { error ->
                    val fsError = findFirestoreException(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- BUSINESS PROFILE MUTATIONS ---

    suspend fun ensureDefaultProfile(userId: String, ownerName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeOwner = ownerName?.trim()?.take(60).orEmpty()
                val payload = mapOf(
                    "userId" to uid,
                    "businessName" to "আমার দোকান",
                    "ownerName" to safeOwner,
                    "phone" to "",
                    "address" to "",
                    "openingCash" to 0.0,
                    "reminderTemplate" to "",
                    "useBengaliDigits" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(
        userId: String,
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        openingCash: Double,
        reminderTemplate: String,
        useBengaliDigits: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = businessName.trim().take(60)
            require(cleanName.isNotEmpty()) { "দোকানের নাম লিখুন।" }
            require(openingCash in 0.0..1_000_000_000.0) { "সঠিক প্রারম্ভিক ক্যাশ লিখুন।" }
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "businessName" to cleanName,
                        "ownerName" to ownerName.trim().take(60),
                        "phone" to phone.trim().take(20),
                        "address" to address.trim().take(150),
                        "openingCash" to openingCash,
                        "reminderTemplate" to reminderTemplate.trim().take(300),
                        "useBengaliDigits" to useBengaliDigits,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "businessName" to cleanName,
                        "ownerName" to ownerName.trim().take(60),
                        "phone" to phone.trim().take(20),
                        "address" to address.trim().take(150),
                        "openingCash" to openingCash,
                        "reminderTemplate" to reminderTemplate.trim().take(300),
                        "useBengaliDigits" to useBengaliDigits,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBengaliDigitsPreference(userId: String, useBengaliDigits: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "useBengaliDigits" to useBengaliDigits,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PARTY MUTATIONS ---

    suspend fun addParty(
        userId: String,
        name: String,
        phone: String,
        address: String,
        partyType: PartyType,
        note: String,
    ): Result<String> {
        var path = "users/$userId/parties"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "নাম অবশ্যই লিখতে হবে।" }
            val docRef = partiesCol(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "phone" to phone.trim().take(20),
                "address" to address.trim().take(150),
                "partyType" to partyType.name,
                "note" to note.trim().take(200),
                "balance" to 0.0,
                "transactionCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateParty(
        userId: String,
        partyId: String,
        name: String,
        phone: String,
        address: String,
        partyType: PartyType,
        note: String,
    ): Result<Unit> {
        val path = "users/$userId/parties/$partyId"
        return try {
            val uid = requireUserId(userId)
            require(partyId.isNotBlank()) { "খাতার আইডি সঠিক নয়।" }
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "নাম অবশ্যই লিখতে হবে।" }
            partiesCol(uid).document(partyId).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to phone.trim().take(20),
                    "address" to address.trim().take(150),
                    "partyType" to partyType.name,
                    "note" to note.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePartyWithTransactions(userId: String, partyId: String): Result<Unit> {
        val path = "users/$userId/parties/$partyId"
        return try {
            val uid = requireUserId(userId)
            require(partyId.isNotBlank())
            val relatedTx = txCol(uid).whereEqualTo("partyId", partyId).get().await()
            // Commit in safe chunks (max 450 operations per batch)
            val refs = relatedTx.documents.map { it.reference } + partiesCol(uid).document(partyId)
            refs.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- LEDGER TRANSACTION MUTATIONS (ATOMIC WITH PARTY BALANCE) ---

    suspend fun addTransaction(
        userId: String,
        party: Party,
        direction: TxDirection,
        amount: Double,
        note: String,
        entryDateMillis: Long,
    ): Result<Unit> {
        val partyId = party.id
        val txRef = txCol(userId).document()
        val path = txRef.path
        return try {
            val uid = requireUserId(userId)
            require(partyId.isNotBlank()) { "সঠিক কাস্টমার বা সাপ্লায়ার নির্বাচন করুন।" }
            require(amount > 0.0 && amount <= 100_000_000.0) { "সঠিক টাকার পরিমাণ লিখুন।" }
            val safeMillis = entryDateMillis.coerceIn(0L, 4_102_444_800_000L)
            val delta = if (direction == TxDirection.GIVEN) amount else -amount
            val partyRef = partiesCol(uid).document(partyId)

            db.runTransaction { txn ->
                val partySnap = txn.get(partyRef)
                if (!partySnap.exists()) {
                    throw IllegalStateException("খাতাটি খুঁজে পাওয়া যায়নি।")
                }
                val currentBalance = (partySnap.getDouble("balance")
                    ?: (partySnap.get("balance") as? Number)?.toDouble()
                    ?: 0.0)
                val currentCount = (partySnap.getLong("transactionCount")
                    ?: (partySnap.get("transactionCount") as? Number)?.toLong()
                    ?: 0L)
                val newBalance = (currentBalance + delta).coerceIn(-1_000_000_000.0, 1_000_000_000.0)

                val txPayload = mapOf(
                    "userId" to uid,
                    "partyId" to partyId,
                    "partyName" to party.name.trim().take(80),
                    "partyType" to party.parsedType.name,
                    "direction" to direction.name,
                    "amount" to amount,
                    "note" to note.trim().take(200),
                    "entryDateMillis" to safeMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                txn.set(txRef, txPayload)
                txn.update(
                    partyRef,
                    mapOf(
                        "balance" to newBalance,
                        "transactionCount" to (currentCount + 1L),
                        "lastTransactionAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        original: LedgerTransaction,
        newDirection: TxDirection,
        newAmount: Double,
        newNote: String,
        newEntryDateMillis: Long,
    ): Result<Unit> {
        val path = "users/$userId/transactions/${original.id}"
        return try {
            val uid = requireUserId(userId)
            require(original.id.isNotBlank() && original.partyId.isNotBlank())
            require(newAmount > 0.0 && newAmount <= 100_000_000.0) { "সঠিক টাকার পরিমাণ লিখুন।" }
            val safeMillis = newEntryDateMillis.coerceIn(0L, 4_102_444_800_000L)

            val oldDelta = if (original.parsedDirection == TxDirection.GIVEN) original.amount else -original.amount
            val newDelta = if (newDirection == TxDirection.GIVEN) newAmount else -newAmount
            val balanceAdjustment = newDelta - oldDelta

            val txRef = txCol(uid).document(original.id)
            val partyRef = partiesCol(uid).document(original.partyId)

            db.runTransaction { txn ->
                val partySnap = txn.get(partyRef)
                if (!partySnap.exists()) {
                    throw IllegalStateException("খাতাটি খুঁজে পাওয়া যায়নি।")
                }
                val currentBalance = (partySnap.getDouble("balance")
                    ?: (partySnap.get("balance") as? Number)?.toDouble()
                    ?: 0.0)
                val currentCount = (partySnap.getLong("transactionCount")
                    ?: (partySnap.get("transactionCount") as? Number)?.toLong()
                    ?: 0L)
                val updatedBalance = (currentBalance + balanceAdjustment)
                    .coerceIn(-1_000_000_000.0, 1_000_000_000.0)

                txn.update(
                    txRef,
                    mapOf(
                        "direction" to newDirection.name,
                        "amount" to newAmount,
                        "note" to newNote.trim().take(200),
                        "entryDateMillis" to safeMillis,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                txn.update(
                    partyRef,
                    mapOf(
                        "balance" to updatedBalance,
                        "transactionCount" to currentCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(
        userId: String,
        tx: LedgerTransaction,
    ): Result<Unit> {
        val path = "users/$userId/transactions/${tx.id}"
        return try {
            val uid = requireUserId(userId)
            require(tx.id.isNotBlank() && tx.partyId.isNotBlank())
            val reverseDelta = if (tx.parsedDirection == TxDirection.GIVEN) -tx.amount else tx.amount
            val txRef = txCol(uid).document(tx.id)
            val partyRef = partiesCol(uid).document(tx.partyId)

            db.runTransaction { txn ->
                val partySnap = txn.get(partyRef)
                if (partySnap.exists()) {
                    val currentBalance = (partySnap.getDouble("balance")
                        ?: (partySnap.get("balance") as? Number)?.toDouble()
                        ?: 0.0)
                    val currentCount = (partySnap.getLong("transactionCount")
                        ?: (partySnap.get("transactionCount") as? Number)?.toLong()
                        ?: 0L)
                    val updatedBalance = (currentBalance + reverseDelta)
                        .coerceIn(-1_000_000_000.0, 1_000_000_000.0)
                    txn.update(
                        partyRef,
                        mapOf(
                            "balance" to updatedBalance,
                            "transactionCount" to (currentCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                txn.delete(txRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CASHBOX MUTATIONS ---

    suspend fun addCashEntry(
        userId: String,
        cashType: CashType,
        amount: Double,
        category: String,
        note: String,
        entryDateMillis: Long,
    ): Result<Unit> {
        var path = "users/$userId/cash_entries"
        return try {
            val uid = requireUserId(userId)
            require(amount > 0.0 && amount <= 100_000_000.0) { "সঠিক টাকার পরিমাণ লিখুন।" }
            val cleanCategory = category.trim().take(40).ifEmpty { cashType.labelBn }
            val safeMillis = entryDateMillis.coerceIn(0L, 4_102_444_800_000L)
            val docRef = cashCol(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "cashType" to cashType.name,
                "amount" to amount,
                "category" to cleanCategory,
                "note" to note.trim().take(200),
                "entryDateMillis" to safeMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCashEntry(
        userId: String,
        entryId: String,
        cashType: CashType,
        amount: Double,
        category: String,
        note: String,
        entryDateMillis: Long,
    ): Result<Unit> {
        val path = "users/$userId/cash_entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank())
            require(amount > 0.0 && amount <= 100_000_000.0) { "সঠিক টাকার পরিমাণ লিখুন।" }
            val cleanCategory = category.trim().take(40).ifEmpty { cashType.labelBn }
            val safeMillis = entryDateMillis.coerceIn(0L, 4_102_444_800_000L)
            cashCol(uid).document(entryId).update(
                mapOf(
                    "cashType" to cashType.name,
                    "amount" to amount,
                    "category" to cleanCategory,
                    "note" to note.trim().take(200),
                    "entryDateMillis" to safeMillis,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCashEntry(userId: String, entryId: String): Result<Unit> {
        val path = "users/$userId/cash_entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank())
            cashCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun findFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
