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
    val providerId: String = "openrouter",
    val baseUrl: String = "https://openrouter.ai/api/v1",
    val apiKey: String = "",
    val model: String = "deepseek/deepseek-chat-v3-0324:free",
    val webSearchEnabled: Boolean = true
)

data class AiProvider(
    val id: String,
    val name: String,
    val baseUrl: String,
    val defaultModel: String,
    val note: String
)

object AiProviders {
    val all: List<AiProvider> = listOf(
        AiProvider(
            id = "openrouter",
            name = "OpenRouter (бесплатные модели)",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "deepseek/deepseek-chat-v3-0324:free",
            note = "Работает из России без VPN. Модели с суффиксом :free бесплатны (лимит ~50–1000 запросов в сутки). Регистрация по e-mail без карты."
        ),
        AiProvider(
            id = "deepseek",
            name = "DeepSeek (официальный API)",
            baseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            note = "Китайский провайдер, доступен из России без VPN. При регистрации дарит бесплатные токены, дальше очень дёшево. Модели: deepseek-chat, deepseek-reasoner."
        ),
        AiProvider(
            id = "groq",
            name = "Groq (бесплатный тариф)",
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            note = "Бесплатный лимит запросов в сутки, очень быстрые open-source модели (Llama, Qwen). Ключ на console.groq.com."
        ),
        AiProvider(
            id = "mistral",
            name = "Mistral AI (бесплатный тариф)",
            baseUrl = "https://api.mistral.ai/v1",
            defaultModel = "mistral-small-latest",
            note = "Французский провайдер, есть бесплатный экспериментальный тариф. Ключ на console.mistral.ai."
        ),
        AiProvider(
            id = "vsegpt",
            name = "VseGPT (Россия, рубли)",
            baseUrl = "https://api.vsegpt.ru/v1",
            defaultModel = "openai/gpt-4o-mini",
            note = "Российский агрегатор: доступ к GPT, Claude, DeepSeek, оплата рублями. Есть пробные токены при регистрации."
        ),
        AiProvider(
            id = "proxyapi",
            name = "ProxyAPI (Россия, рубли)",
            baseUrl = "https://api.proxyapi.ru/openai/v1",
            defaultModel = "gpt-4o-mini",
            note = "Российский агрегатор OpenAI/Anthropic, оплата рублями по счёту или карте РФ."
        ),
        AiProvider(
            id = "custom",
            name = "Свой сервер (OpenAI-совместимый)",
            baseUrl = "",
            defaultModel = "",
            note = "Любой сервер с эндпоинтом /chat/completions: локальный llama.cpp/Ollama, свой прокси и т.п."
        )
    )

    fun byId(id: String): AiProvider = all.firstOrNull { it.id == id } ?: all.first()
}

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
        providerId = prefs.getString(KEY_PROVIDER, null) ?: AiSettings().providerId,
        baseUrl = prefs.getString(KEY_BASE_URL, null) ?: AiSettings().baseUrl,
        apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        model = prefs.getString(KEY_MODEL, null) ?: AiSettings().model,
        webSearchEnabled = prefs.getBoolean(KEY_WEB_SEARCH, true)
    )

    fun selectProvider(provider: AiProvider) {
        val updated = _uiState.value.settings.copy(
            providerId = provider.id,
            baseUrl = provider.baseUrl,
            model = provider.defaultModel
        )
        persist(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    fun updateSettings(transform: (AiSettings) -> AiSettings) {
        val updated = transform(_uiState.value.settings)
        persist(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    private fun persist(settings: AiSettings) {
        prefs.edit()
            .putString(KEY_PROVIDER, settings.providerId)
            .putString(KEY_BASE_URL, settings.baseUrl)
            .putString(KEY_API_KEY, settings.apiKey)
            .putString(KEY_MODEL, settings.model)
            .putBoolean(KEY_WEB_SEARCH, settings.webSearchEnabled)
            .apply()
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
        const val KEY_PROVIDER = "provider"
        const val KEY_BASE_URL = "base_url"
        const val KEY_API_KEY = "api_key"
        const val KEY_MODEL = "model"
        const val KEY_WEB_SEARCH = "web_search"
    }
}
