package com.example.techspecvoice

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.techspecvoice.network.AiClient
import com.example.techspecvoice.network.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AiSettings(
    val baseUrl: String = "https://api.vsegpt.ru/v1",
    val apiKey: String = "",
    val model: String = "openai/gpt-4o-mini",
    val webSearchEnabled: Boolean = true
)

data class AiUiMessage(
    val role: String,
    val content: String,
    val sources: List<String> = emptyList()
)

data class AiUiState(
    val settings: AiSettings = AiSettings(),
    val messages: List<AiUiMessage> = emptyList(),
    val input: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val showSettings: Boolean = false
)

class AiViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("ai_settings", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(AiUiState(settings = loadSettings()))
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private fun loadSettings(): AiSettings = AiSettings(
        baseUrl = prefs.getString(KEY_BASE_URL, null) ?: AiSettings().baseUrl,
        apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        model = prefs.getString(KEY_MODEL, null) ?: AiSettings().model,
        webSearchEnabled = prefs.getBoolean(KEY_WEB_SEARCH, true)
    )

    fun updateSettings(transform: (AiSettings) -> AiSettings) {
        val updated = transform(_uiState.value.settings)
        prefs.edit()
            .putString(KEY_BASE_URL, updated.baseUrl)
            .putString(KEY_API_KEY, updated.apiKey)
            .putString(KEY_MODEL, updated.model)
            .putBoolean(KEY_WEB_SEARCH, updated.webSearchEnabled)
            .apply()
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    fun toggleSettings(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSettings = show)
    }

    fun updateInput(value: String) {
        _uiState.value = _uiState.value.copy(input = value)
    }

    fun clearConversation() {
        _uiState.value = _uiState.value.copy(messages = emptyList(), error = null)
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun send() {
        val state = _uiState.value
        val text = state.input.trim()
        if (text.isEmpty() || state.loading) return
        if (state.settings.apiKey.isBlank()) {
            _uiState.value = state.copy(showSettings = true)
            return
        }

        _uiState.value = state.copy(
            input = "",
            loading = true,
            error = null,
            messages = state.messages + AiUiMessage(role = "user", content = text)
        )

        viewModelScope.launch {
            try {
                val settings = _uiState.value.settings
                val sources = mutableListOf<String>()
                val contextText = StringBuilder()

                if (settings.webSearchEnabled) {
                    try {
                        val results = withContext(Dispatchers.IO) { AiClient.searchWeb(text) }
                        results.forEach { result ->
                            sources.add("${result.title} — ${result.url}")
                        }
                        if (results.isNotEmpty()) {
                            contextText.append("Результаты веб-поиска:\n")
                            results.forEachIndexed { index, result ->
                                contextText.append("${index + 1}. ${result.title}: ${result.snippet}\n")
                            }
                            contextText.append("\n")
                        }
                    } catch (ignored: Exception) {
                    }
                }

                val systemPrompt = "Ты — встроенный ИИ-помощник Android-приложения GHOST FOX ТехСпек Про. " +
                    "Помогай пользователю формулировать технические задания, выбирать стек, " +
                    "проектировать модули и оценивать риски. Отвечай по-русски, структурированно и по делу."

                val chat = buildList {
                    add(ChatMessage(role = "system", content = systemPrompt))
                    if (contextText.isNotEmpty()) {
                        add(ChatMessage(role = "system", content = contextText.toString()))
                    }
                    _uiState.value.messages.takeLast(12).forEach { message ->
                        add(ChatMessage(role = message.role, content = message.content))
                    }
                }

                val answer = withContext(Dispatchers.IO) {
                    AiClient.chatCompletion(settings.baseUrl, settings.apiKey, settings.model, chat)
                }

                _uiState.value = _uiState.value.copy(
                    loading = false,
                    messages = _uiState.value.messages + AiUiMessage(
                        role = "assistant",
                        content = answer,
                        sources = sources
                    )
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = "Ошибка запроса: ${e.message ?: e.javaClass.simpleName}. " +
                        "Проверьте адрес сервера, ключ и модель в настройках ИИ."
                )
            }
        }
    }

    private companion object {
        const val KEY_BASE_URL = "base_url"
        const val KEY_API_KEY = "api_key"
        const val KEY_MODEL = "model"
        const val KEY_WEB_SEARCH = "web_search"
    }
}
