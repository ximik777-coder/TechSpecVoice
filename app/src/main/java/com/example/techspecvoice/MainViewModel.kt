package com.example.techspecvoice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.techspecvoice.data.AppDatabase
import com.example.techspecvoice.data.SpecEntity
import com.example.techspecvoice.engine.GeneratedSpec
import com.example.techspecvoice.engine.TechSpecEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Main : Screen
    data object History : Screen
    data object Assistant : Screen
}

data class MainUiState(
    val recognizedText: String = "",
    val specText: String = "",
    val specTitle: String = "",
    val isListening: Boolean = false,
    val speechError: String? = null,
    val savedMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.get(application).specDao()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _screen = MutableStateFlow<Screen>(Screen.Main)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    val history: StateFlow<List<SpecEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setListening(listening: Boolean) {
        _uiState.value = _uiState.value.copy(isListening = listening)
    }

    fun onSpeechResults(text: String) {
        val spec = TechSpecEngine.generate(text)
        _uiState.value = MainUiState(
            recognizedText = spec.recognizedInput,
            specText = spec.text,
            specTitle = spec.title
        )
    }

    fun onSpeechError(message: String) {
        _uiState.value = _uiState.value.copy(
            isListening = false,
            speechError = message
        )
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(speechError = null)
    }

    fun consumeSavedMessage() {
        _uiState.value = _uiState.value.copy(savedMessage = null)
    }

    fun saveCurrentSpec() {
        val state = _uiState.value
        if (state.specText.isBlank()) return
        viewModelScope.launch {
            dao.insert(
                SpecEntity(
                    title = state.specTitle.ifBlank { "Техническое задание" },
                    categoryId = "",
                    categoryName = "",
                    recognizedInput = state.recognizedText,
                    specText = state.specText,
                    createdAt = System.currentTimeMillis()
                )
            )
            _uiState.value = _uiState.value.copy(savedMessage = "Сохранено в историю")
        }
    }

    fun openFromHistory(entity: SpecEntity) {
        _uiState.value = MainUiState(
            recognizedText = entity.recognizedInput,
            specText = entity.specText,
            specTitle = entity.title
        )
        _screen.value = Screen.Main
    }

    fun deleteFromHistory(entity: SpecEntity) {
        viewModelScope.launch {
            dao.delete(entity)
        }
    }

    fun navigateTo(screen: Screen) {
        _screen.value = screen
    }
}
