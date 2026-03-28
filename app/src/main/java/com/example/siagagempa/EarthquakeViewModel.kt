package com.example.siagagempa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class IndonesiaTimezone(val displayName: String, val id: String) {
    WIB("WIB (GMT+7)", "GMT+7"),
    WITA("WITA (GMT+8)", "GMT+8"),
    WIT("WIT (GMT+9)", "GMT+9")
}

enum class SortOrder(val displayName: String) {
    LATEST("Latest"),
    OLDEST("Oldest"),
    HIGHEST_MAGNITUDE("Highest Mag"),
    LOWEST_MAGNITUDE("Lowest Mag"),
    SHALLOWEST("Shallowest (km)"),
    DEEPEST("Deepest (km)")
}

enum class AppTheme(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    BLACK_WHITE("Black & White")
}

data class SeismicPressure(
    val region: String,
    val pressureLevel: Double, // 0.0 to 1.0
    val trend: String, // "Increasing", "Stable", "Decreasing"
    val faultLine: String
)

data class DepthImpact(
    val category: String,
    val depthRange: String,
    val impactFactor: Float, // 0.0 to 1.0
    val color: String
)

class EarthquakeViewModel(private val repository: EarthquakeRepository = EarthquakeRepository()) : ViewModel() {

    private val _rawEarthquakes = MutableStateFlow<List<Gempa>>(emptyList())
    private val _sortOrder = MutableStateFlow(SortOrder.LATEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder

    private val _uiState = MutableStateFlow<Resource<List<Gempa>>>(Resource.Loading)
    val uiState: StateFlow<Resource<List<Gempa>>> = _uiState

    private val _historyState = MutableStateFlow<Resource<List<Gempa>>>(Resource.Success(emptyList()))
    val historyState: StateFlow<Resource<List<Gempa>>> = _historyState

    private val _currentTimezone = MutableStateFlow(IndonesiaTimezone.WIB)
    val currentTimezone: StateFlow<IndonesiaTimezone> = _currentTimezone

    private val _seismicTrends = MutableStateFlow<List<SeismicPressure>>(emptyList())
    val seismicTrends: StateFlow<List<SeismicPressure>> = _seismicTrends
    
    private val _isMonitorRunning = MutableStateFlow(true)
    val isMonitorRunning: StateFlow<Boolean> = _isMonitorRunning

    private val _depthImpacts = MutableStateFlow<List<DepthImpact>>(emptyList())
    val depthImpacts: StateFlow<List<DepthImpact>> = _depthImpacts

    private val _appTheme = MutableStateFlow(AppTheme.SYSTEM)
    val appTheme: StateFlow<AppTheme> = _appTheme

    private val _selectedDate = MutableStateFlow<Long?>(null)
    val selectedDate: StateFlow<Long?> = _selectedDate

    init {
        refreshData()
        generateSeismicTrends()
        generateDepthImpacts()
        
        viewModelScope.launch {
            combine(_rawEarthquakes, _sortOrder, _selectedDate) { list, order, date ->
                val filteredByDate = if (date != null) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val filterDateStr = sdf.format(Date(date))
                    list.filter { it.DateTime.startsWith(filterDateStr) }
                } else {
                    list
                }
                sortEarthquakes(filteredByDate, order)
            }.collect { sortedList ->
                if (sortedList.isNotEmpty() || _uiState.value !is Resource.Loading) {
                    _uiState.value = Resource.Success(sortedList)
                }
            }
        }
    }

    private fun sortEarthquakes(list: List<Gempa>, order: SortOrder): List<Gempa> {
        return when (order) {
            SortOrder.LATEST -> list.sortedByDescending { it.DateTime }
            SortOrder.OLDEST -> list.sortedBy { it.DateTime }
            SortOrder.HIGHEST_MAGNITUDE -> list.sortedByDescending { it.Magnitude.toDoubleOrNull() ?: 0.0 }
            SortOrder.LOWEST_MAGNITUDE -> list.sortedBy { it.Magnitude.toDoubleOrNull() ?: 0.0 }
            SortOrder.SHALLOWEST -> list.sortedBy { it.Kedalaman.replace(" km", "").toDoubleOrNull() ?: 0.0 }
            SortOrder.DEEPEST -> list.sortedByDescending { it.Kedalaman.replace(" km", "").toDoubleOrNull() ?: 0.0 }
        }
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun setTheme(theme: AppTheme) {
        _appTheme.value = theme
    }

    fun setSelectedDate(date: Long?) {
        _selectedDate.value = date
    }

    private fun generateSeismicTrends() {
        _seismicTrends.value = listOf(
            SeismicPressure("South Java Coast", 0.85, "Increasing", "Indo-Australian Plate Megathrust"),
            SeismicPressure("Sumatra Fault Zone", 0.72, "Increasing", "Semangko Fault"),
            SeismicPressure("North Sulawesi", 0.60, "Stable", "Molucca Sea Plate"),
            SeismicPressure("Palu-Koro Fault", 0.45, "Decreasing", "Palu-Koro Transform"),
            SeismicPressure("Papua Highlands", 0.30, "Stable", "New Guinea Trench")
        )
    }

    private fun generateDepthImpacts() {
        _depthImpacts.value = listOf(
            DepthImpact("Shallow", "0-70 km", 0.95f, "#F43F5E"), // NeonRed
            DepthImpact("Intermediate", "70-300 km", 0.45f, "#FACC15"), // NeonYellow
            DepthImpact("Deep", ">300 km", 0.15f, "#22D3EE") // NeonCyan
        )
    }

    fun setTimezone(timezone: IndonesiaTimezone) {
        _currentTimezone.value = timezone
    }

    fun toggleMonitor(running: Boolean) {
        _isMonitorRunning.value = running
    }

    fun formatToLocalTime(dateTimeStr: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
            val date = inputFormat.parse(dateTimeStr) ?: return dateTimeStr

            val outputFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            outputFormat.timeZone = TimeZone.getTimeZone(_currentTimezone.value.id)
            
            outputFormat.format(date) + " " + _currentTimezone.value.name
        } catch (e: Exception) {
            dateTimeStr.split("T").lastOrNull()?.take(5) ?: dateTimeStr
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            _uiState.value = Resource.Loading
            val result = repository.getRecentEarthquakes()
            if (result is Resource.Success) {
                _rawEarthquakes.value = result.data
            } else if (result is Resource.Error) {
                _uiState.value = result
            }
        }
    }

    fun downloadHistoricalData() {
        viewModelScope.launch {
            _historyState.value = Resource.Loading
            kotlinx.coroutines.delay(2000)
            _historyState.value = Resource.Success(
                listOf(
                    Gempa("26 Des 2004", "07:58:53", "2004-12-26T07:58:53+07:00", "9.1", "10 km", "Aceh (Tsunami)", "Tsunami", "3.316,95.854"),
                    Gempa("28 Mar 2005", "23:09:36", "2005-03-28T23:09:36+07:00", "8.6", "30 km", "Nias", "Potensi Tsunami", "2.074,97.013")
                )
            )
        }
    }
}
