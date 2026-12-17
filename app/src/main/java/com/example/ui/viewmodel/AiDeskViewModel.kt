package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiTradeSetup
import com.example.data.model.ChatMessage
import com.example.data.model.LiveQuote
import com.example.data.model.MarketDataState
import com.example.data.model.TechnicalSnapshot
import com.example.data.model.Timeframe
import com.example.data.repository.AiAnalysisRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface SetupUiState {
    data object Idle : SetupUiState
    data object Loading : SetupUiState
    data class BlockedMissingData(val reason: String) : SetupUiState
    data class Ready(val setup: AiTradeSetup) : SetupUiState
    data class Error(val message: String) : SetupUiState
}

sealed interface ExplanationUiState {
    data object Idle : ExplanationUiState
    data object Loading : ExplanationUiState
    data class Ready(val text: String) : ExplanationUiState
    data class Error(val message: String) : ExplanationUiState
}

class AiDeskViewModel(
    private val aiRepository: AiAnalysisRepository = AiAnalysisRepository()
) : ViewModel() {

    private val _setupState = MutableStateFlow<SetupUiState>(SetupUiState.Idle)
    val setupState: StateFlow<SetupUiState> = _setupState.asStateFlow()

    private val _explanationState = MutableStateFlow<ExplanationUiState>(ExplanationUiState.Idle)
    val explanationState: StateFlow<ExplanationUiState> = _explanationState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_1",
                isFromUser = false,
                text = "Welcome to ArthaAI Desk. Ask any question about NSE/BSE trading, technical indicators, risk sizing, or attach a chart screenshot for multimodal educational analysis. I will always separate verified numbers from AI interpretation."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _pendingChartBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingChartBitmap: StateFlow<Bitmap?> = _pendingChartBitmap.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun generateSetup(marketState: MarketDataState, timeframe: Timeframe) {
        if (marketState !is MarketDataState.VerifiedLive) {
            val reason = when (marketState) {
                is MarketDataState.MissingApiKey -> marketState.reason
                is MarketDataState.StaleWarning -> marketState.reason
                is MarketDataState.Error -> marketState.message
                MarketDataState.Loading -> "Wait for verified market data to finish loading."
            }
            _setupState.value = SetupUiState.BlockedMissingData(
                "Signal blocked: $reason. ArthaAI never fabricates prices or indicators."
            )
            return
        }

        viewModelScope.launch {
            _setupState.value = SetupUiState.Loading
            val res = aiRepository.generateStructuredSetup(
                quote = marketState.quote,
                timeframe = timeframe,
                technicals = marketState.technicals
            )
            _setupState.value = res.fold(
                onSuccess = { SetupUiState.Ready(it) },
                onFailure = { SetupUiState.Error(it.localizedMessage ?: "Failed to generate AI setup.") }
            )
        }
    }

    fun generateMarketExplanation(quote: LiveQuote, timeframe: Timeframe, technicals: TechnicalSnapshot) {
        viewModelScope.launch {
            _explanationState.value = ExplanationUiState.Loading
            try {
                aiRepository.streamMarketExplanation(quote, timeframe, technicals).collect { text ->
                    _explanationState.value = ExplanationUiState.Ready(text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _explanationState.value = ExplanationUiState.Error(e.localizedMessage ?: "Explanation failed.")
            }
        }
    }

    fun attachChartImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                        val maxDim = 1280
                        val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
                        if (ratio < 1f) {
                            Bitmap.createScaledBitmap(
                                raw,
                                (raw.width * ratio).toInt().coerceAtLeast(1),
                                (raw.height * ratio).toInt().coerceAtLeast(1),
                                true
                            )
                        } else raw
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                _pendingChartBitmap.value = bitmap
            } else {
                _chatError.value = "Unable to decode selected chart image."
            }
        }
    }

    fun clearPendingImage() {
        _pendingChartBitmap.value = null
    }

    fun dismissChatError() {
        _chatError.value = null
    }

    fun sendChatMessage(
        userText: String,
        marketState: MarketDataState,
        timeframe: Timeframe
    ) {
        val trimmed = userText.trim()
        val attachedBitmap = _pendingChartBitmap.value
        if (trimmed.isBlank() && attachedBitmap == null) return
        val promptText = trimmed.ifBlank { "Please analyze this uploaded chart screenshot for trend, key levels, and risks." }

        val userMsgId = UUID.randomUUID().toString()
        val botMsgId = UUID.randomUUID().toString()

        val historySnapshot = _chatMessages.value.drop(1).map { it.isFromUser to it.text }
        _chatMessages.value = _chatMessages.value +
            ChatMessage(userMsgId, isFromUser = true, text = promptText, attachedImage = attachedBitmap) +
            ChatMessage(botMsgId, isFromUser = false, text = "", isStreaming = true)

        _pendingChartBitmap.value = null
        _chatError.value = null
        _isChatSending.value = true

        val verifiedContext = if (marketState is MarketDataState.VerifiedLive) {
            aiRepository.buildVerifiedContextPrompt(marketState.quote, timeframe, marketState.technicals)
        } else null

        viewModelScope.launch {
            val res = aiRepository.streamChatTurn(
                historyPairs = historySnapshot,
                userMessage = promptText,
                chartBitmap = attachedBitmap,
                verifiedContext = verifiedContext,
                onChunk = { partial ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botMsgId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }
            )
            _isChatSending.value = false
            res.fold(
                onSuccess = { finalReply ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botMsgId) msg.copy(text = finalReply, isStreaming = false) else msg
                    }
                },
                onFailure = { err ->
                    _chatError.value = err.localizedMessage ?: "AI chat failed."
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == botMsgId }
                }
            )
        }
    }
}
