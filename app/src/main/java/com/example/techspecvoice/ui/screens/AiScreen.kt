package com.example.techspecvoice.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.techspecvoice.AiProvider
import com.example.techspecvoice.AiProviders
import com.example.techspecvoice.AiViewModel
import com.example.techspecvoice.ui.MatrixRain
import com.example.techspecvoice.ui.theme.NeonGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(viewModel: AiViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeError()
        }
    }

    LaunchedEffect(state.messages.size, state.loading) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("GHOST FOX AI", color = NeonGreen) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.clearConversation() }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Очистить диалог")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSettings(true) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Настройки ИИ")
                    }
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(8.dp)
                    .imePadding()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.input,
                        onValueChange = viewModel::updateInput,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Спросите помощника…") },
                        maxLines = 4
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (state.loading) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    } else {
                        IconButton(onClick = viewModel::send) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Отправить",
                                tint = NeonGreen
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MatrixRain(modifier = Modifier.fillMaxSize(), alpha = 0.25f)

            if (state.messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "> GHOST FOX AI ONLINE_",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NeonGreen,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Спросите что угодно про стек, архитектуру и риски.\n" +
                            "Если включён поиск по сети — помощник сначала найдёт факты.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (state.settings.apiKey.isBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.toggleSettings(true) }) {
                            Text("Подключить ИИ (вставить API-ключ)")
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.messages) { message ->
                        ChatBubble(message.role, message.content, message.sources)
                    }
                    if (state.loading) {
                        item {
                            Text(
                                "> печатает…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeonGreen
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showSettings) {
        AiSettingsDialog(viewModel)
    }
}

@Composable
private fun ChatBubble(role: String, content: String, sources: List<String>) {
    val isUser = role == "user"
    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .then(
                    if (isUser) {
                        Modifier.align(Alignment.CenterEnd)
                    } else {
                        Modifier.align(Alignment.CenterStart)
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) MaterialTheme.colorScheme.outline else NeonGreen,
                    shape = RoundedCornerShape(12.dp)
                ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (isUser) "> ВЫ" else "> GHOST FOX AI",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isUser) MaterialTheme.colorScheme.onSurfaceVariant else NeonGreen
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (sources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Источники:\n" + sources.joinToString("\n") { "• $it" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiSettingsDialog(viewModel: AiViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedProvider = AiProviders.byId(state.settings.providerId)
    var baseUrl by remember(state.showSettings, state.settings.providerId) {
        mutableStateOf(state.settings.baseUrl)
    }
    var apiKey by remember(state.showSettings) { mutableStateOf(state.settings.apiKey) }
    var model by remember(state.showSettings, state.settings.providerId) {
        mutableStateOf(state.settings.model)
    }
    var webSearch by remember(state.showSettings) { mutableStateOf(state.settings.webSearchEnabled) }
    var providerMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { viewModel.toggleSettings(false) },
        title = { Text("Настройки ИИ", color = NeonGreen) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Выберите провайдера и вставьте его API-ключ. " +
                        "Все провайдеры из списка доступны из России без VPN. " +
                        "Ключ хранится только на устройстве.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(
                    expanded = providerMenuOpen,
                    onExpandedChange = { providerMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = selectedProvider.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Провайдер") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerMenuOpen)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = providerMenuOpen,
                        onDismissRequest = { providerMenuOpen = false }
                    ) {
                        AiProviders.all.forEach { provider ->
                            DropdownMenuItem(
                                text = { Text(provider.name) },
                                onClick = {
                                    providerMenuOpen = false
                                    viewModel.selectProvider(provider)
                                }
                            )
                        }
                    }
                }
                Text(
                    text = selectedProvider.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonGreen
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Базовый URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API-ключ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Модель") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = webSearch, onCheckedChange = { webSearch = it })
                    Text("Поиск по сети перед ответом")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.updateSettings { settings ->
                    settings.copy(
                        baseUrl = baseUrl.trim(),
                        apiKey = apiKey.trim(),
                        model = model.trim(),
                        webSearchEnabled = webSearch
                    )
                }
                viewModel.toggleSettings(false)
            }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.toggleSettings(false) }) { Text("Отмена") }
        }
    )
}
