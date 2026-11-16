package ir.sarmaye.manager.ui.screens.pin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PinUiState(
    val isLoading: Boolean = true,
    val isSetupMode: Boolean = false,
    val isConfirmStep: Boolean = false,
    val enteredPin: String = "",
    val firstPin: String = "",
    val errorMessage: String? = null,
    val isUnlocked: Boolean = false
)

@HiltViewModel
class PinViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(PinUiState())
    val uiState: StateFlow<PinUiState> = _uiState.asStateFlow()

    init {
        refreshPinState()
    }

    fun refreshPinState() {
        viewModelScope.launch {
            val settings = settingsDataStore.getSettingsOnce()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isSetupMode = settings.pinHash == null,
                    enteredPin = "",
                    firstPin = "",
                    isConfirmStep = false,
                    errorMessage = null
                )
            }
        }
    }

    fun lock() {
        _uiState.update {
            it.copy(
                isUnlocked = false,
                enteredPin = "",
                errorMessage = null
            )
        }
    }

    fun onDigitClick(digit: String) {
        val current = _uiState.value
        if (current.enteredPin.length >= 5) return
        val nextPin = current.enteredPin + digit
        _uiState.update { it.copy(enteredPin = nextPin, errorMessage = null) }
        if (nextPin.length == 5) {
            submitPin(nextPin)
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.enteredPin.isNotEmpty()) {
                state.copy(enteredPin = state.enteredPin.dropLast(1), errorMessage = null)
            } else {
                state
            }
        }
    }

    private fun submitPin(pin: String) {
        val state = _uiState.value
        if (state.isSetupMode) {
            if (!state.isConfirmStep) {
                _uiState.update {
                    it.copy(
                        firstPin = pin,
                        enteredPin = "",
                        isConfirmStep = true,
                        errorMessage = null
                    )
                }
            } else {
                if (pin == state.firstPin) {
                    viewModelScope.launch {
                        settingsDataStore.setPin(pin)
                        _uiState.update {
                            it.copy(
                                isSetupMode = false,
                                isConfirmStep = false,
                                enteredPin = "",
                                firstPin = "",
                                isUnlocked = true
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            enteredPin = "",
                            firstPin = "",
                            isConfirmStep = false,
                            errorMessage = "رمزهای واردشده یکسان نیستند، دوباره تلاش کنید"
                        )
                    }
                }
            }
        } else {
            viewModelScope.launch {
                val ok = settingsDataStore.verifyPin(pin)
                if (ok) {
                    _uiState.update {
                        it.copy(
                            enteredPin = "",
                            errorMessage = null,
                            isUnlocked = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            enteredPin = "",
                            errorMessage = "رمز عبور اشتباه است"
                        )
                    }
                }
            }
        }
    }
}
