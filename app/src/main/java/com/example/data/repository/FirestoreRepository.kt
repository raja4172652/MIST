package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AlertConditionType
import com.example.data.model.AlertRule
import com.example.data.model.EducationProgress
import com.example.data.model.ExchangeCode
import com.example.data.model.JournalEntry
import com.example.data.model.NseBseInstrument
import com.example.data.model.PaperAccount
import com.example.data.model.PaperOrder
import com.example.data.model.PaperPosition
import com.example.data.model.RiskAppetite
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.wrapFirestoreCatch(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreCatch(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfileAndPaperAccount(
        displayName: String,
        email: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                val safeName = displayName.trim().ifBlank { "Artha Trader" }.take(80)
                val safeEmail = email.trim().ifBlank { "user@arthaai.local" }.take(120)
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "riskAppetite" to RiskAppetite.MODERATE.name,
                        "defaultCapitalInr" to 1_000_000.0,
                        "maxDailyLossPct" to 2.0,
                        "subscriptionTier" to "FREE",
                        "acceptedDisclosure" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val paperRef = userRef.collection("paper_account").document("summary")
            val existingPaper = paperRef.get().await()
            if (!existingPaper.exists()) {
                paperRef.set(
                    mapOf(
                        "userId" to uid,
                        "startingCapitalInr" to 1_000_000.0,
                        "cashBalanceInr" to 1_000_000.0,
                        "realizedPnlInr" to 0.0,
                        "totalTrades" to 0L,
                        "winningTrades" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserRiskProfile(
        riskAppetite: RiskAppetite,
        defaultCapitalInr: Double,
        maxDailyLossPct: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            require(defaultCapitalInr in 1_000.0..1_000_000_000.0) { "Capital must be between ₹1,000 and ₹100 Cr." }
            require(maxDailyLossPct in 0.1..25.0) { "Daily loss limit must be between 0.1% and 25%." }
            db.collection("users").document(uid).update(
                mapOf(
                    "riskAppetite" to riskAppetite.name,
                    "defaultCapitalInr" to defaultCapitalInr,
                    "maxDailyLossPct" to maxDailyLossPct,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    // --- Watchlist ---

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        val path = "users/$userId/watchlists"
        emitAll(
            db.collection("users").document(userId).collection("watchlists")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(WatchlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(userId, OperationType.LIST, path)
        )
    }

    suspend fun addToWatchlist(instrument: NseBseInstrument, notes: String = ""): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "${instrument.symbol}_${instrument.exchange.name}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$uid/watchlists/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("watchlists").document(docId)
            val snap = ref.get().await()
            val safeNotes = notes.trim().take(300)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "notes" to safeNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "symbol" to instrument.symbol.take(30),
                        "exchange" to instrument.exchange.name,
                        "companyName" to instrument.companyName.take(120),
                        "sector" to instrument.sector.take(60),
                        "notes" to safeNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun removeFromWatchlist(itemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/watchlists/$itemId"
        return try {
            require(itemId.isNotBlank())
            db.collection("users").document(uid).collection("watchlists").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Paper Trading ---

    fun observePaperAccount(userId: String): Flow<PaperAccount?> = flow {
        val path = "users/$userId/paper_account/summary"
        emitAll(
            db.collection("users").document(userId).collection("paper_account").document("summary")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PaperAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreCatch(userId, OperationType.GET, path)
        )
    }

    fun observePaperPositions(userId: String): Flow<List<PaperPosition>> = flow {
        val path = "users/$userId/paper_positions"
        emitAll(
            db.collection("users").document(userId).collection("paper_positions")
                .snapshots()
                .map { snap -> snap.toObjects(PaperPosition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(userId, OperationType.LIST, path)
        )
    }

    fun observePaperOrders(userId: String): Flow<List<PaperOrder>> = flow {
        val path = "users/$userId/paper_orders"
        emitAll(
            db.collection("users").document(userId).collection("paper_orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(PaperOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(userId, OperationType.LIST, path)
        )
    }

    suspend fun executeSimulatedOrder(
        symbol: String,
        exchange: ExchangeCode,
        side: String,
        orderType: String,
        quantity: Long,
        fillPrice: Double,
        stopLoss: Double,
        targetPrice: Double
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/paper_orders"
        return try {
            require(symbol.isNotBlank() && quantity in 1..1_000_000 && fillPrice > 0.0) {
                "Invalid order parameters."
            }
            val accountRef = db.collection("users").document(uid).collection("paper_account").document("summary")
            val posDocId = "${symbol}_${exchange.name}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val posRef = db.collection("users").document(uid).collection("paper_positions").document(posDocId)
            val orderRef = db.collection("users").document(uid).collection("paper_orders").document()

            val msg = db.runTransaction { tx ->
                val accSnap = tx.get(accountRef)
                val cash = accSnap.getDouble("cashBalanceInr") ?: 1_000_000.0
                val realized = accSnap.getDouble("realizedPnlInr") ?: 0.0
                val totalTrades = accSnap.getLong("totalTrades") ?: 0L
                val winningTrades = accSnap.getLong("winningTrades") ?: 0L
                val posSnap = tx.get(posRef)
                val notional = quantity * fillPrice

                var orderRealizedPnl = 0.0

                if (side == "BUY") {
                    if (notional > cash) {
                        throw IllegalStateException("Insufficient virtual cash balance for simulated BUY order.")
                    }
                    val newCash = cash - notional
                    if (posSnap.exists()) {
                        val oldQty = posSnap.getLong("quantity") ?: 0L
                        val oldAvg = posSnap.getDouble("avgEntryPrice") ?: fillPrice
                        val combinedQty = oldQty + quantity
                        val newAvg = ((oldQty * oldAvg) + (quantity * fillPrice)) / combinedQty
                        tx.update(
                            posRef,
                            mapOf(
                                "quantity" to combinedQty,
                                "avgEntryPrice" to newAvg,
                                "stopLoss" to stopLoss.coerceAtLeast(0.0),
                                "targetPrice" to targetPrice.coerceAtLeast(0.0),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(
                            posRef,
                            mapOf(
                                "userId" to uid,
                                "symbol" to symbol,
                                "exchange" to exchange.name,
                                "side" to "LONG",
                                "quantity" to quantity,
                                "avgEntryPrice" to fillPrice,
                                "stopLoss" to stopLoss.coerceAtLeast(0.0),
                                "targetPrice" to targetPrice.coerceAtLeast(0.0),
                                "simulated" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.update(
                        accountRef,
                        mapOf(
                            "cashBalanceInr" to newCash,
                            "totalTrades" to totalTrades + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    if (!posSnap.exists()) {
                        throw IllegalStateException("No open simulated position in $symbol to sell.")
                    }
                    val oldQty = posSnap.getLong("quantity") ?: 0L
                    val avgEntry = posSnap.getDouble("avgEntryPrice") ?: fillPrice
                    if (quantity > oldQty) {
                        throw IllegalStateException("Cannot sell $quantity shares; you hold $oldQty simulated shares.")
                    }
                    orderRealizedPnl = (fillPrice - avgEntry) * quantity
                    val newCash = cash + notional
                    val remainingQty = oldQty - quantity
                    if (remainingQty == 0L) {
                        tx.delete(posRef)
                    } else {
                        tx.update(
                            posRef,
                            mapOf(
                                "quantity" to remainingQty,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    val newWin = if (orderRealizedPnl > 0.0) winningTrades + 1L else winningTrades
                    tx.update(
                        accountRef,
                        mapOf(
                            "cashBalanceInr" to newCash,
                            "realizedPnlInr" to (realized + orderRealizedPnl),
                            "totalTrades" to totalTrades + 1L,
                            "winningTrades" to newWin,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to uid,
                        "symbol" to symbol,
                        "exchange" to exchange.name,
                        "side" to side,
                        "orderType" to orderType,
                        "quantity" to quantity,
                        "fillPrice" to fillPrice,
                        "realizedPnl" to orderRealizedPnl,
                        "status" to "FILLED_SIMULATED",
                        "simulated" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                "Simulated $side $quantity $symbol @ ₹${String.format("%.2f", fillPrice)} recorded."
            }.await()

            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetPaperAccount(startingCapital: Double = 1_000_000.0): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/paper_account/summary"
        return try {
            val positions = db.collection("users").document(uid).collection("paper_positions").get().await()
            val orders = db.collection("users").document(uid).collection("paper_orders").get().await()
            val batch = db.batch()
            positions.documents.forEach { batch.delete(it.reference) }
            orders.documents.forEach { batch.delete(it.reference) }
            val accRef = db.collection("users").document(uid).collection("paper_account").document("summary")
            batch.update(
                accRef,
                mapOf(
                    "startingCapitalInr" to startingCapital,
                    "cashBalanceInr" to startingCapital,
                    "realizedPnlInr" to 0.0,
                    "totalTrades" to 0L,
                    "winningTrades" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Trading Journal ---

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> = flow {
        val path = "users/$userId/journal_entries"
        emitAll(
            db.collection("users").document(userId).collection("journal_entries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(userId, OperationType.LIST, path)
        )
    }

    suspend fun addJournalEntry(
        symbol: String,
        exchange: ExchangeCode,
        direction: String,
        strategy: String,
        entryPrice: Double,
        exitPrice: Double,
        stopLoss: Double,
        quantity: Long,
        emotionTag: String,
        notes: String,
        mistakeTag: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/journal_entries"
        return try {
            require(symbol.isNotBlank() && strategy.isNotBlank() && entryPrice > 0.0 && quantity > 0L) {
                "Symbol, strategy, positive entry price, and quantity are required."
            }
            val isClosed = exitPrice > 0.0
            val pnl = if (isClosed) {
                if (direction == "LONG") (exitPrice - entryPrice) * quantity else (entryPrice - exitPrice) * quantity
            } else 0.0
            val riskPerShare = kotlin.math.abs(entryPrice - stopLoss)
            val rr = if (isClosed && riskPerShare > 0.0) {
                (kotlin.math.abs(exitPrice - entryPrice) / riskPerShare).coerceIn(0.0, 100.0)
            } else 0.0

            val docRef = db.collection("users").document(uid).collection("journal_entries").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "symbol" to symbol.trim().uppercase().take(30),
                    "exchange" to exchange.name,
                    "direction" to direction,
                    "strategy" to strategy.trim().take(60),
                    "entryPrice" to entryPrice,
                    "exitPrice" to exitPrice.coerceAtLeast(0.0),
                    "stopLoss" to stopLoss.coerceAtLeast(0.0),
                    "quantity" to quantity,
                    "pnlInr" to pnl,
                    "riskRewardRatio" to rr,
                    "emotionTag" to emotionTag.trim().ifBlank { "CALM" }.take(40),
                    "notes" to notes.trim().take(1000),
                    "mistakeTag" to mistakeTag.trim().take(100),
                    "status" to if (isClosed) "CLOSED" else "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJournalEntry(entryId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/journal_entries/$entryId"
        return try {
            require(entryId.isNotBlank())
            db.collection("users").document(uid).collection("journal_entries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Price & Technical Alerts ---

    fun observeAlerts(userId: String): Flow<List<AlertRule>> = flow {
        val path = "users/$userId/price_alerts"
        emitAll(
            db.collection("users").document(userId).collection("price_alerts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(AlertRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(userId, OperationType.LIST, path)
        )
    }

    suspend fun createAlert(
        symbol: String,
        exchange: ExchangeCode,
        conditionType: AlertConditionType,
        threshold: Double,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/price_alerts"
        return try {
            require(symbol.isNotBlank()) { "Symbol is required." }
            val docRef = db.collection("users").document(uid).collection("price_alerts").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "symbol" to symbol.trim().uppercase().take(30),
                    "exchange" to exchange.name,
                    "conditionType" to conditionType.name,
                    "threshold" to threshold,
                    "active" to true,
                    "triggered" to false,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAlertActive(alertId: String, active: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/price_alerts/$alertId"
        return try {
            require(alertId.isNotBlank())
            db.collection("users").document(uid).collection("price_alerts").document(alertId)
                .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/price_alerts/$alertId"
        return try {
            require(alertId.isNotBlank())
            db.collection("users").document(uid).collection("price_alerts").document(alertId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Education Progress ---

    fun observeEducationProgress(userId: String): Flow<List<EducationProgress>> = flow {
        val path = "users/$userId/education_progress"
        emitAll(
            db.collection("users").document(userId).collection("education_progress")
                .snapshots()
                .map { snap -> snap.toObjects(EducationProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveLessonProgress(lessonId: String, quizScore: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeLessonId = lessonId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)
        val path = "users/$uid/education_progress/$safeLessonId"
        return try {
            val docRef = db.collection("users").document(uid).collection("education_progress").document(safeLessonId)
            val snap = docRef.get().await()
            val clampedScore = quizScore.coerceIn(0, 100).toLong()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "completed" to true,
                        "quizScore" to clampedScore,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "lessonId" to safeLessonId,
                        "completed" to true,
                        "quizScore" to clampedScore,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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
}
