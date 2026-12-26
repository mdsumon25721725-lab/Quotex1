package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChartAiAnalyzer
import com.example.data.local.ChartPulseDatabase
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.ScanHistoryMapper
import com.example.engine.LiveChartEngine
import com.example.model.AppLanguage
import com.example.model.AppTab
import com.example.model.Candle
import com.example.model.ChartAnalysisResult
import com.example.model.ChartOverlaySettings
import com.example.model.MarketScenario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

sealed interface AiScanUiState {
    data object Idle : AiScanUiState
    data object Scanning : AiScanUiState
    data class Success(val result: ChartAnalysisResult) : AiScanUiState
    data class Error(val message: String) : AiScanUiState
}

data class LiveChartState(
    val scenario: MarketScenario = MarketScenario.EURUSD_OTC,
    val timeframe: String = "1m",
    val candles: List<Candle> = LiveChartEngine.generateInitialCandles(MarketScenario.EURUSD_OTC),
    val analysis: ChartAnalysisResult = LiveChartEngine.analyzeChart(
        LiveChartEngine.generateInitialCandles(MarketScenario.EURUSD_OTC),
        MarketScenario.EURUSD_OTC,
        "1m"
    ),
    val isRunning: Boolean = false,
    val scanProgress: Float = 0f,
    val revealStage: Int = 3 // 0=raw, 1=zones, 2=patterns, 3=prediction
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val aiAnalyzer = ChartAiAnalyzer()
    private val historyDao = ChartPulseDatabase.getInstance(application).scanHistoryDao()

    private val _selectedTab = MutableStateFlow(AppTab.LIVE)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.BN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _overlaySettings = MutableStateFlow(ChartOverlaySettings())
    val overlaySettings: StateFlow<ChartOverlaySettings> = _overlaySettings.asStateFlow()

    private val _liveState = MutableStateFlow(LiveChartState())
    val liveState: StateFlow<LiveChartState> = _liveState.asStateFlow()

    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri: StateFlow<Uri?> = _selectedImageUri.asStateFlow()

    private val _aiScanState = MutableStateFlow<AiScanUiState>(AiScanUiState.Idle)
    val aiScanState: StateFlow<AiScanUiState> = _aiScanState.asStateFlow()

    private val _aiAssetInput = MutableStateFlow("EUR/USD OTC")
    val aiAssetInput: StateFlow<String> = _aiAssetInput.asStateFlow()

    private val _aiTimeframe = MutableStateFlow("1m")
    val aiTimeframe: StateFlow<String> = _aiTimeframe.asStateFlow()

    private val _selectedHistoryDetail = MutableStateFlow<ChartAnalysisResult?>(null)
    val selectedHistoryDetail: StateFlow<ChartAnalysisResult?> = _selectedHistoryDetail.asStateFlow()

    val historyItems: StateFlow<List<ScanHistoryEntity>> = historyDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private var liveLoopJob: Job? = null
    private var scanAnimJob: Job? = null

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun toggleLanguage() {
        _language.update { if (it == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN }
    }

    fun updateOverlaySettings(transform: (ChartOverlaySettings) -> ChartOverlaySettings) {
        _overlaySettings.update(transform)
    }

    fun toggleStealthHud() {
        _overlaySettings.update { it.copy(stealthHudEnabled = !it.stealthHudEnabled) }
    }

    fun selectScenario(scenario: MarketScenario) {
        val candles = LiveChartEngine.generateInitialCandles(scenario)
        val analysis = LiveChartEngine.analyzeChart(candles, scenario, _liveState.value.timeframe)
        _liveState.update {
            it.copy(
                scenario = scenario,
                candles = candles,
                analysis = analysis,
                revealStage = if (it.isRunning) 1 else 3
            )
        }
        if (_liveState.value.isRunning) {
            triggerScanAnimation()
        }
    }

    fun selectTimeframe(timeframe: String) {
        _liveState.update { state ->
            state.copy(
                timeframe = timeframe,
                analysis = LiveChartEngine.analyzeChart(state.candles, state.scenario, timeframe)
            )
        }
    }

    fun toggleLiveEngine() {
        if (_liveState.value.isRunning) {
            stopLiveEngine()
        } else {
            startLiveEngine()
        }
    }

    fun startLiveEngine() {
        if (_liveState.value.isRunning) {
            triggerScanAnimation()
            return
        }
        _liveState.update { it.copy(isRunning = true, revealStage = 0, scanProgress = 0f) }
        triggerScanAnimation()

        liveLoopJob?.cancel()
        liveLoopJob = viewModelScope.launch {
            while (true) {
                delay(2_200L)
                _liveState.update { state ->
                    val newCandle = LiveChartEngine.nextCandle(state.scenario, state.candles)
                    val updated = (state.candles + newCandle).takeLast(38)
                    val analysis = LiveChartEngine.analyzeChart(updated, state.scenario, state.timeframe)
                    state.copy(candles = updated, analysis = analysis)
                }
            }
        }
    }

    fun stopLiveEngine() {
        liveLoopJob?.cancel()
        scanAnimJob?.cancel()
        _liveState.update { it.copy(isRunning = false, scanProgress = 0f) }
    }

    fun triggerScanAnimation() {
        scanAnimJob?.cancel()
        scanAnimJob = viewModelScope.launch {
            _liveState.update { it.copy(revealStage = 0, scanProgress = 0.02f) }
            val steps = 32
            for (i in 1..steps) {
                val p = i.toFloat() / steps.toFloat()
                val stage = when {
                    p < 0.35f -> 1 // Zones reveal
                    p < 0.72f -> 2 // Candle patterns reveal
                    else -> 3      // Prediction arrow & probability reveal
                }
                _liveState.update { it.copy(scanProgress = p, revealStage = stage) }
                delay(38L)
            }
            _liveState.update { it.copy(scanProgress = 0f, revealStage = 3) }
        }
    }

    fun setAiAssetInput(value: String) {
        _aiAssetInput.value = value
    }

    fun setAiTimeframe(timeframe: String) {
        _aiTimeframe.value = timeframe
    }

    fun onImagePicked(uri: Uri?) {
        _selectedImageUri.value = uri
        _aiScanState.value = AiScanUiState.Idle
    }

    fun clearPickedImage() {
        _selectedImageUri.value = null
        _aiScanState.value = AiScanUiState.Idle
    }

    fun analyzeSelectedScreenshot() {
        val uri = _selectedImageUri.value ?: return
        viewModelScope.launch {
            _aiScanState.value = AiScanUiState.Scanning
            try {
                val result = aiAnalyzer.analyzeScreenshot(
                    context = getApplication(),
                    imageUri = uri,
                    assetLabel = _aiAssetInput.value.trim(),
                    timeframe = _aiTimeframe.value
                )
                _aiScanState.value = AiScanUiState.Success(result)
                historyDao.insert(ScanHistoryMapper.toEntity(result))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chart analysis timed out", e)
                val msg = if (_language.value == AppLanguage.BN) {
                    "বিশ্লেষণে সময় বেশি লাগছে। ইন্টারনেট যাচাই করে আবার চেষ্টা করুন।"
                } else {
                    "Analysis timed out. Please check your connection and try again."
                }
                _aiScanState.value = AiScanUiState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chart analysis failed", e)
                _aiScanState.value = AiScanUiState.Error(
                    e.localizedMessage ?: if (_language.value == AppLanguage.BN) {
                        "চার্ট বিশ্লেষণ করতে ব্যর্থ হয়েছে।"
                    } else {
                        "Failed to analyze chart screenshot."
                    }
                )
            }
        }
    }

    fun openHistoryDetail(entity: ScanHistoryEntity) {
        _selectedHistoryDetail.value = ScanHistoryMapper.toDomain(entity)
    }

    fun dismissHistoryDetail() {
        _selectedHistoryDetail.value = null
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyDao.deleteById(id)
        }
    }

    override fun onCleared() {
        liveLoopJob?.cancel()
        scanAnimJob?.cancel()
        super.onCleared()
    }
}
