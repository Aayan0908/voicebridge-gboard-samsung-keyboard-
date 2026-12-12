package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceBoardPreferences
import com.example.data.VoiceEngineType
import com.example.voice.SystemSpeechHelper

/**
 * Validates that an endpoint URL begins with http:// or https:// and includes a host.
 */
fun isValidEndpointUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return false
    val lower = trimmed.lowercase()
    return (lower.startsWith("https://") || lower.startsWith("http://")) && trimmed.length > 10
}

/**
 * Material 3 ModalBottomSheet allowing quick configuration of third-party voice-to-text
 * engines, custom API keys, endpoint URLs (Whisper, Groq, Deepgram, Self-Hosted), and models.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEngineConfigBottomSheet(
    preferences: VoiceBoardPreferences,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeEngine by preferences.activeEngineFlow.collectAsStateWithLifecycle()

    var groqApiKey by remember(preferences) { mutableStateOf(preferences.getGroqApiKey()) }
    var groqEndpoint by remember(preferences) { mutableStateOf(preferences.getGroqEndpoint()) }
    var groqModel by remember(preferences) { mutableStateOf(preferences.getGroqModel()) }

    var openAiApiKey by remember(preferences) { mutableStateOf(preferences.getOpenAiApiKey()) }
    var openAiEndpoint by remember(preferences) { mutableStateOf(preferences.getOpenAiEndpoint()) }
    var openAiModel by remember(preferences) { mutableStateOf(preferences.getOpenAiModel()) }

    var customEndpoint by remember(preferences) { mutableStateOf(preferences.getCustomEndpoint()) }
    var customApiKey by remember(preferences) { mutableStateOf(preferences.getCustomApiKey()) }
    var customModel by remember(preferences) { mutableStateOf(preferences.getCustomModel()) }

    var deepgramApiKey by remember(preferences) { mutableStateOf(preferences.getDeepgramApiKey()) }
    var deepgramEndpoint by remember(preferences) { mutableStateOf(preferences.getDeepgramEndpoint()) }
    var deepgramModel by remember(preferences) { mutableStateOf(preferences.getDeepgramModel()) }

    var showPassword by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val installedEngines = remember { SystemSpeechHelper(context).getInstalledSpeechEngines() }

    fun saveSettings() {
        validationError = null
        when (activeEngine) {
            VoiceEngineType.GROQ_WHISPER -> {
                if (!isValidEndpointUrl(groqEndpoint)) {
                    validationError = "Enter a valid HTTP/HTTPS endpoint URL for Groq."
                    return
                }
                preferences.setGroqApiKey(groqApiKey)
                preferences.setGroqEndpoint(groqEndpoint)
                preferences.setGroqModel(groqModel)
            }
            VoiceEngineType.OPENAI_WHISPER -> {
                if (!isValidEndpointUrl(openAiEndpoint)) {
                    validationError = "Enter a valid HTTP/HTTPS endpoint URL for Whisper."
                    return
                }
                preferences.setOpenAiApiKey(openAiApiKey)
                preferences.setOpenAiEndpoint(openAiEndpoint)
                preferences.setOpenAiModel(openAiModel)
            }
            VoiceEngineType.CUSTOM_WHISPER -> {
                if (!isValidEndpointUrl(customEndpoint)) {
                    validationError = "Enter a valid HTTP/HTTPS server transcription URL."
                    return
                }
                preferences.setCustomEndpoint(customEndpoint)
                preferences.setCustomApiKey(customApiKey)
                preferences.setCustomModel(customModel)
            }
            VoiceEngineType.DEEPGRAM -> {
                if (!isValidEndpointUrl(deepgramEndpoint)) {
                    validationError = "Enter a valid HTTP/HTTPS endpoint URL for Deepgram."
                    return
                }
                preferences.setDeepgramApiKey(deepgramApiKey)
                preferences.setDeepgramEndpoint(deepgramEndpoint)
                preferences.setDeepgramModel(deepgramModel)
            }
            else -> {}
        }
        savedBanner = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag("voice_engine_config_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Engine & Endpoint Setup",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Switch providers and configure custom API keys or endpoint URLs",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Sheet"
                    )
                }
            }

            VoiceProviderSelector(
                selectedEngine = activeEngine,
                onEngineSelected = {
                    preferences.setActiveEngine(it)
                    savedBanner = false
                    validationError = null
                },
                style = VoiceProviderSelectorStyle.TABS,
                allowStyleToggle = true
            )

            VoiceEngineCredentialFields(
                engine = activeEngine,
                groqApiKey = groqApiKey,
                onGroqApiKeyChange = { groqApiKey = it; savedBanner = false },
                groqEndpoint = groqEndpoint,
                onGroqEndpointChange = { groqEndpoint = it; savedBanner = false },
                groqModel = groqModel,
                onGroqModelChange = { groqModel = it; savedBanner = false },
                openAiApiKey = openAiApiKey,
                onOpenAiApiKeyChange = { openAiApiKey = it; savedBanner = false },
                openAiEndpoint = openAiEndpoint,
                onOpenAiEndpointChange = { openAiEndpoint = it; savedBanner = false },
                openAiModel = openAiModel,
                onOpenAiModelChange = { openAiModel = it; savedBanner = false },
                customEndpoint = customEndpoint,
                onCustomEndpointChange = { customEndpoint = it; savedBanner = false },
                customApiKey = customApiKey,
                onCustomApiKeyChange = { customApiKey = it; savedBanner = false },
                customModel = customModel,
                onCustomModelChange = { customModel = it; savedBanner = false },
                deepgramApiKey = deepgramApiKey,
                onDeepgramApiKeyChange = { deepgramApiKey = it; savedBanner = false },
                deepgramEndpoint = deepgramEndpoint,
                onDeepgramEndpointChange = { deepgramEndpoint = it; savedBanner = false },
                deepgramModel = deepgramModel,
                onDeepgramModelChange = { deepgramModel = it; savedBanner = false },
                showPassword = showPassword,
                onToggleShowPassword = { showPassword = !showPassword },
                installedSystemEngines = installedEngines.map { "${it.label} (${it.packageName})" }
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            AnimatedVisibility(visible = savedBanner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF10B981).copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${activeEngine.shortBadge} API settings saved!",
                        color = Color(0xFF10B981),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done")
                }
                Button(
                    onClick = { saveSettings() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_save_engine_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save API Config")
                }
            }
        }
    }
}

/**
 * Shared credential & endpoint URL form fields used by both [VoiceEnginesScreen] and
 * [VoiceEngineConfigBottomSheet].
 */
@Composable
fun VoiceEngineCredentialFields(
    engine: VoiceEngineType,
    groqApiKey: String,
    onGroqApiKeyChange: (String) -> Unit,
    groqEndpoint: String,
    onGroqEndpointChange: (String) -> Unit,
    groqModel: String,
    onGroqModelChange: (String) -> Unit,
    openAiApiKey: String,
    onOpenAiApiKeyChange: (String) -> Unit,
    openAiEndpoint: String,
    onOpenAiEndpointChange: (String) -> Unit,
    openAiModel: String,
    onOpenAiModelChange: (String) -> Unit,
    customEndpoint: String,
    onCustomEndpointChange: (String) -> Unit,
    customApiKey: String,
    onCustomApiKeyChange: (String) -> Unit,
    customModel: String,
    onCustomModelChange: (String) -> Unit,
    deepgramApiKey: String,
    onDeepgramApiKeyChange: (String) -> Unit,
    deepgramEndpoint: String,
    onDeepgramEndpointChange: (String) -> Unit,
    deepgramModel: String,
    onDeepgramModelChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    installedSystemEngines: List<String>
) {
    when (engine) {
        VoiceEngineType.GROQ_WHISPER -> {
            OutlinedTextField(
                value = groqApiKey,
                onValueChange = onGroqApiKeyChange,
                label = { Text("Groq API Key (gsk_...)") },
                placeholder = { Text("Enter your Groq API key") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("groq_api_key_input"),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleShowPassword) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle key visibility"
                        )
                    }
                }
            )
            EndpointUrlField(
                value = groqEndpoint,
                onValueChange = onGroqEndpointChange,
                label = "Groq Endpoint URL",
                defaultEndpoint = VoiceEngineType.GROQ_WHISPER.defaultEndpoint,
                tag = "groq_endpoint_input"
            )
            OutlinedTextField(
                value = groqModel,
                onValueChange = onGroqModelChange,
                label = { Text("Model Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        VoiceEngineType.OPENAI_WHISPER -> {
            OutlinedTextField(
                value = openAiApiKey,
                onValueChange = onOpenAiApiKeyChange,
                label = { Text("OpenAI API Key (sk-...)") },
                placeholder = { Text("Enter your OpenAI API key") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("openai_api_key_input"),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleShowPassword) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle key visibility"
                        )
                    }
                }
            )
            EndpointUrlField(
                value = openAiEndpoint,
                onValueChange = onOpenAiEndpointChange,
                label = "Whisper Endpoint URL",
                defaultEndpoint = VoiceEngineType.OPENAI_WHISPER.defaultEndpoint,
                tag = "openai_endpoint_input"
            )
            OutlinedTextField(
                value = openAiModel,
                onValueChange = onOpenAiModelChange,
                label = { Text("Model Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        VoiceEngineType.CUSTOM_WHISPER -> {
            EndpointUrlField(
                value = customEndpoint,
                onValueChange = onCustomEndpointChange,
                label = "Custom Server Transcription URL",
                defaultEndpoint = VoiceEngineType.CUSTOM_WHISPER.defaultEndpoint,
                tag = "custom_endpoint_input"
            )
            OutlinedTextField(
                value = customApiKey,
                onValueChange = onCustomApiKeyChange,
                label = { Text("Custom Bearer Token / API Key (Optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_api_key_input"),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleShowPassword) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle key visibility"
                        )
                    }
                }
            )
            OutlinedTextField(
                value = customModel,
                onValueChange = onCustomModelChange,
                label = { Text("Model Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        VoiceEngineType.DEEPGRAM -> {
            OutlinedTextField(
                value = deepgramApiKey,
                onValueChange = onDeepgramApiKeyChange,
                label = { Text("Deepgram API Key") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deepgram_api_key_input"),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleShowPassword) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle key visibility"
                        )
                    }
                }
            )
            EndpointUrlField(
                value = deepgramEndpoint,
                onValueChange = onDeepgramEndpointChange,
                label = "Deepgram Endpoint URL",
                defaultEndpoint = VoiceEngineType.DEEPGRAM.defaultEndpoint,
                tag = "deepgram_endpoint_input"
            )
            OutlinedTextField(
                value = deepgramModel,
                onValueChange = onDeepgramModelChange,
                label = { Text("Model Name (nova-2)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        VoiceEngineType.SYSTEM_SPEECH -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Detected System Recognizer Engines:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (installedSystemEngines.isEmpty()) {
                    Text(
                        text = "Default Android System Speech Recognizer active.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    installedSystemEngines.forEach { summary ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = summary,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        VoiceEngineType.OFFLINE_SIMULATION -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Ready out-of-the-box. Uses microphone audio amplitude to animate soundwaves and simulates realistic real-time transcription.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EndpointUrlField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    defaultEndpoint: String,
    tag: String
) {
    val isModified = value.trim() != defaultEndpoint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(defaultEndpoint) },
        singleLine = true,
        isError = value.isNotBlank() && !isValidEndpointUrl(value),
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (isModified) {
                IconButton(onClick = { onValueChange(defaultEndpoint) }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset to default endpoint"
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}
