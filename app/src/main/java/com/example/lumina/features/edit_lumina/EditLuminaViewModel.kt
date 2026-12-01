package com.example.lumina.features.edit_lumina

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lumina.core.LuminaRepository
import com.example.lumina.core.database.LuminaInfo
import com.example.lumina.core.utils.IconUtils
import com.example.lumina.features.new_lumina.NewLuminaUiState
import com.example.lumina.features.new_lumina.validateLuminaForm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditLuminaViewModel @Inject constructor(
    private val repository: LuminaRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val luminaId: Long = savedStateHandle.get<Long>("luminaId")!!

    private val _uiState = MutableStateFlow(NewLuminaUiState())
    val uiState = _uiState.asStateFlow()

    private var originalLumina: LuminaInfo? = null

    init {
        viewModelScope.launch {
            repository.getLuminaById(luminaId).firstOrNull()?.let { info ->
                originalLumina = info
                _uiState.update {
                    it.copy(
                        name = info.name,
                        url = info.url,
                        selectedIcon = IconUtils.getIconVector(info.icon),
                        selectedColor = Color(info.color.toInt()),
                        isWebRtcDisabled = info.isWebRtcDisabled,
                        afpEnabled = info.afpEnabled,
                        randomizeUserAgent = info.randomizeUserAgent,
                        spoofLocale = info.spoofLocale,
                        spoofTimezone = info.spoofTimezone,
                        randomizeCanvas = info.randomizeCanvas,
                        disableAudioContext = info.disableAudioContext,
                        disableWebGl = info.disableWebGl,
                        randomizeScreen = info.randomizeScreen,
                        spoofHardware = info.spoofHardware,
                        disablePayment = info.disablePayment,
                        disableJavascript = info.disableJavascript
                    )
                }
            }
        }
    }

    fun onNameChange(newName: String) = _uiState.update { it.copy(name = newName, error = null) }
    fun onUrlChange(newUrl: String) = _uiState.update { it.copy(url = newUrl, error = null) }
    fun onIconSelected(newIcon: ImageVector) = _uiState.update { it.copy(selectedIcon = newIcon) }
    fun onColorSelected(newColor: Color) = _uiState.update { it.copy(selectedColor = newColor) }

    fun onSave(onSuccess: () -> Unit) {
        val state = _uiState.value
        val validationError = validateLuminaForm(state.name, state.url)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            val original = originalLumina ?: return@launch
            val updatedInfo = original.copy(
                name = state.name.trim(),
                url = state.url.trim(),
                icon = IconUtils.getIconName(state.selectedIcon),
                color = state.selectedColor.toArgb().toLong() and 0xFFFFFFFFL,
                isWebRtcDisabled = state.isWebRtcDisabled,
                afpEnabled = state.afpEnabled,
                randomizeUserAgent = state.randomizeUserAgent,
                spoofLocale = state.spoofLocale,
                spoofTimezone = state.spoofTimezone,
                randomizeCanvas = state.randomizeCanvas,
                disableAudioContext = state.disableAudioContext,
                disableWebGl = state.disableWebGl,
                randomizeScreen = state.randomizeScreen,
                spoofHardware = state.spoofHardware,
                disablePayment = state.disablePayment,
                disableJavascript = state.disableJavascript
            )
            repository.updateLumina(updatedInfo)
            onSuccess()
        }
    }

    // Advanced Options Toggles
    fun setWebRtcDisabled(disabled: Boolean) = _uiState.update { it.copy(isWebRtcDisabled = disabled) }
    fun setAfpEnabled(enabled: Boolean) = _uiState.update { it.copy(afpEnabled = enabled) }
    fun setRandomizeUserAgent(enabled: Boolean) = _uiState.update { it.copy(randomizeUserAgent = enabled) }
    fun setSpoofLocale(enabled: Boolean) = _uiState.update { it.copy(spoofLocale = enabled) }
    fun setSpoofTimezone(enabled: Boolean) = _uiState.update { it.copy(spoofTimezone = enabled) }
    fun setRandomizeCanvas(enabled: Boolean) = _uiState.update { it.copy(randomizeCanvas = enabled) }
    fun setDisableAudioContext(enabled: Boolean) = _uiState.update { it.copy(disableAudioContext = enabled) }
    fun setDisableWebGl(enabled: Boolean) = _uiState.update { it.copy(disableWebGl = enabled) }
    fun setRandomizeScreen(enabled: Boolean) = _uiState.update { it.copy(randomizeScreen = enabled) }
    fun setSpoofHardware(enabled: Boolean) = _uiState.update { it.copy(spoofHardware = enabled) }
    fun setDisablePayment(enabled: Boolean) = _uiState.update { it.copy(disablePayment = enabled) }
    fun setDisableJavascript(enabled: Boolean) = _uiState.update { it.copy(disableJavascript = enabled) }
}
