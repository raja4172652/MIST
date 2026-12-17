package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.education.EducationCatalog
import com.example.data.model.AlertConditionType
import com.example.data.model.AlertRule
import com.example.data.model.EducationProgress
import com.example.data.model.ExchangeCode
import com.example.data.model.JournalEntry
import com.example.data.model.MarketNewsItem
import com.example.data.model.NewsFeedState
import com.example.data.model.NseBseInstrument
import com.example.data.model.PaperAccount
import com.example.data.model.PaperOrder
import com.example.data.model.PaperPosition
import com.example.data.model.RiskAppetite
import com.example.data.model.SimulatedBrokerProfile
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.example.data.remote.MarketDataRepository
import com.example.data.repository.AiAnalysisRepository
import com.example.data.repository.FirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataStreamState<out T> {
    data object Loading : DataStreamState<Nothing>
    data class Success<T>(val data: T) : DataStreamState<T>
    data class Error(val message: String) : DataStreamState<Nothing>
}

class TradingWorkspaceViewModel(
    private val firestoreRepository: FirestoreRepository,
    private val currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    private val marketRepository: MarketDataRepository = MarketDataRepository(),
    private val aiRepository: AiAnalysisRepository = AiAnalysisRepository()
) : ViewModel() {

    companion object {
        private const val TAG = "WorkspaceVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<DataStreamState<T>> =
        map<T, DataStreamState<T>> { DataStreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(DataStreamState.Error(rootError.localizedMessage ?: "Failed to observe $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataStreamState.Loading
            )

    val userProfile: StateFlow<DataStreamState<UserProfile?>> =
        firestoreRepository.observeUserProfile(currentUserId).toUiState("userProfile")

    val watchlist: StateFlow<DataStreamState<List<WatchlistItem>>> =
        firestoreRepository.observeWatchlist(currentUserId).toUiState("watchlist")

    val paperAccount: StateFlow<DataStreamState<PaperAccount?>> =
        firestoreRepository.observePaperAccount(currentUserId).toUiState("paperAccount")

    val paperPositions: StateFlow<DataStreamState<List<PaperPosition>>> =
        firestoreRepository.observePaperPositions(currentUserId).toUiState("paperPositions")

    val paperOrders: StateFlow<DataStreamState<List<PaperOrder>>> =
        firestoreRepository.observePaperOrders(currentUserId).toUiState("paperOrders")

    val journalEntries: StateFlow<DataStreamState<List<JournalEntry>>> =
        firestoreRepository.observeJournalEntries(currentUserId).toUiState("journalEntries")

    val priceAlerts: StateFlow<DataStreamState<List<AlertRule>>> =
        firestoreRepository.observeAlerts(currentUserId).toUiState("priceAlerts")

    val educationProgress: StateFlow<DataStreamState<List<EducationProgress>>> =
        firestoreRepository.observeEducationProgress(currentUserId).toUiState("educationProgress")

    private val _newsState = MutableStateFlow<NewsFeedState>(NewsFeedState.Loading)
    val newsState: StateFlow<NewsFeedState> = _newsState.asStateFlow()

    private val _newsAiSummary = MutableStateFlow<String?>(null)
    val newsAiSummary: StateFlow<String?> = _newsAiSummary.asStateFlow()

    private val _isSummarizingNews = MutableStateFlow(false)
    val isSummarizingNews: StateFlow<Boolean> = _isSummarizingNews.asStateFlow()

    private val _journalAiAudit = MutableStateFlow<String?>(null)
    val journalAiAudit: StateFlow<String?> = _journalAiAudit.asStateFlow()

    private val _isAuditingJournal = MutableStateFlow(false)
    val isAuditingJournal: StateFlow<Boolean> = _isAuditingJournal.asStateFlow()

    private val _brokerProfiles = MutableStateFlow(EducationCatalog.simulatedBrokers)
    val brokerProfiles: StateFlow<List<SimulatedBrokerProfile>> = _brokerProfiles.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            val res = firestoreRepository.ensureUserProfileAndPaperAccount(userDisplayName, userEmail)
            if (res.isFailure) {
                _actionFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to initialize profile."
            }
        }
        refreshNews()
    }

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    fun addToWatchlist(instrument: NseBseInstrument, notes: String = "") {
        viewModelScope.launch {
            val res = firestoreRepository.addToWatchlist(instrument, notes)
            _actionFeedback.value = res.fold(
                onSuccess = { "${instrument.symbol} (${instrument.exchange.name}) added to watchlist." },
                onFailure = { it.localizedMessage ?: "Failed to update watchlist." }
            )
        }
    }

    fun removeFromWatchlist(itemId: String) {
        viewModelScope.launch {
            val res = firestoreRepository.removeFromWatchlist(itemId)
            if (res.isFailure) {
                _actionFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to remove item."
            }
        }
    }

    fun placeSimulatedOrder(
        symbol: String,
        exchange: ExchangeCode,
        side: String,
        orderType: String,
        quantity: Long,
        fillPrice: Double,
        stopLoss: Double,
        targetPrice: Double
    ) {
        viewModelScope.launch {
            val res = firestoreRepository.executeSimulatedOrder(
                symbol, exchange, side, orderType, quantity, fillPrice, stopLoss, targetPrice
            )
            _actionFeedback.value = res.fold(
                onSuccess = { it },
                onFailure = { it.localizedMessage ?: "Simulated order failed." }
            )
        }
    }

    fun resetPaperAccount() {
        viewModelScope.launch {
            val res = firestoreRepository.resetPaperAccount()
            _actionFeedback.value = res.fold(
                onSuccess = { "Virtual paper trading account reset to ₹10,00,000." },
                onFailure = { it.localizedMessage ?: "Reset failed." }
            )
        }
    }

    fun addJournalEntry(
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
    ) {
        viewModelScope.launch {
            val res = firestoreRepository.addJournalEntry(
                symbol, exchange, direction, strategy, entryPrice, exitPrice, stopLoss, quantity, emotionTag, notes, mistakeTag
            )
            _actionFeedback.value = res.fold(
                onSuccess = { "Journal entry saved to cloud." },
                onFailure = { it.localizedMessage ?: "Failed to save journal entry." }
            )
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            val res = firestoreRepository.deleteJournalEntry(entryId)
            if (res.isFailure) {
                _actionFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed."
            }
        }
    }

    fun runJournalAiAudit(entries: List<JournalEntry>) {
        viewModelScope.launch {
            _isAuditingJournal.value = true
            val res = aiRepository.analyzeJournalMistakes(entries)
            _isAuditingJournal.value = false
            res.fold(
                onSuccess = { _journalAiAudit.value = it },
                onFailure = { _actionFeedback.value = it.localizedMessage ?: "Journal audit failed." }
            )
        }
    }

    fun createAlert(
        symbol: String,
        exchange: ExchangeCode,
        conditionType: AlertConditionType,
        threshold: Double,
        note: String
    ) {
        viewModelScope.launch {
            val res = firestoreRepository.createAlert(symbol, exchange, conditionType, threshold, note)
            _actionFeedback.value = res.fold(
                onSuccess = { "Alert created for $symbol." },
                onFailure = { it.localizedMessage ?: "Failed to create alert." }
            )
        }
    }

    fun toggleAlert(alertId: String, active: Boolean) {
        viewModelScope.launch {
            firestoreRepository.toggleAlertActive(alertId, active)
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteAlert(alertId)
        }
    }

    fun completeLesson(lessonId: String, score: Int) {
        viewModelScope.launch {
            val res = firestoreRepository.saveLessonProgress(lessonId, score)
            _actionFeedback.value = res.fold(
                onSuccess = { "Lesson progress saved ($score%)." },
                onFailure = { it.localizedMessage ?: "Failed to save progress." }
            )
        }
    }

    fun updateRiskSettings(
        riskAppetite: RiskAppetite,
        defaultCapitalInr: Double,
        maxDailyLossPct: Double
    ) {
        viewModelScope.launch {
            val res = firestoreRepository.updateUserRiskProfile(riskAppetite, defaultCapitalInr, maxDailyLossPct)
            _actionFeedback.value = res.fold(
                onSuccess = { "Risk settings updated." },
                onFailure = { it.localizedMessage ?: "Failed to update settings." }
            )
        }
    }

    fun refreshNews() {
        viewModelScope.launch {
            _newsState.value = NewsFeedState.Loading
            _newsState.value = marketRepository.fetchIndianMarketNews()
        }
    }

    fun summarizeNews(articles: List<MarketNewsItem>) {
        viewModelScope.launch {
            _isSummarizingNews.value = true
            val res = aiRepository.summarizeNewsImpact(articles)
            _isSummarizingNews.value = false
            res.fold(
                onSuccess = { _newsAiSummary.value = it },
                onFailure = { _actionFeedback.value = it.localizedMessage ?: "Failed to summarize news." }
            )
        }
    }

    fun toggleSimulatedBrokerConnection(brokerId: String) {
        _brokerProfiles.value = _brokerProfiles.value.map { profile ->
            if (profile.id == brokerId) profile.copy(isConnected = !profile.isConnected) else profile
        }
    }

    fun importSimulatedBrokerToJournal() {
        viewModelScope.launch {
            val holdings = EducationCatalog.sampleSimulatedHoldings
            var count = 0
            for (h in holdings) {
                val res = firestoreRepository.addJournalEntry(
                    symbol = h.symbol,
                    exchange = h.exchange,
                    direction = "LONG",
                    strategy = "Simulated Broker Import (${h.productType})",
                    entryPrice = h.averagePrice,
                    exitPrice = 0.0,
                    stopLoss = h.averagePrice * 0.96,
                    quantity = h.quantity.toLong(),
                    emotionTag = "DISCIPLINED",
                    notes = "Imported from Read-Only Simulated Broker preview.",
                    mistakeTag = ""
                )
                if (res.isSuccess) count++
            }
            _actionFeedback.value = "Imported $count simulated holdings into Trading Journal."
        }
    }
}
