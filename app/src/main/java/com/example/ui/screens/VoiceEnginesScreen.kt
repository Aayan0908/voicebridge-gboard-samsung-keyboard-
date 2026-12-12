package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceBoardPreferences
import com.example.data.VoiceEngineType
import com.example.ui.components.VoiceEngineCredentialFields
import com.example.ui.components.VoiceProviderSelector
import com.example.ui.components.VoiceProviderSelectorStyle
import com.example.ui.components.isValidEndpointUrl
import com.example.voice.SystemSpeechHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEnginesScreen(
    preferences: VoiceBoardPreferences,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val activeEngine by preferences.activeEngineFlow.collectAsStateWithLifecycle()
    val topLanguages by preferences.topLanguagesFlow.collectAsStateWithLifecycle()
    val autoPunctuate by preferences.autoPunctuationFlow.collectAsStateWithLifecycle()
    val autoCopy by preferences.autoCopyToClipboardFlow.collectAsStateWithLifecycle()
    val autoDetectLang by preferences.autoDetectLanguageFlow.collectAsStateWithLifecycle()
    val aiNoiseSuppression by preferences.aiNoiseSuppressionFlow.collectAsStateWithLifecycle()
    val localFallback by preferences.localFallbackFlow.collectAsStateWithLifecycle()

    // Local form states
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

    var selectedLanguage by remember(preferences) { mutableStateOf(preferences.getLanguage()) }
    var systemPrompt by remember(preferences) { mutableStateOf(preferences.getSystemPrompt()) }
    var languageDropdownExpanded by remember { mutableStateOf(false) }

    var showPassword by remember { mutableStateOf(false) }
    var saveSuccessMessage by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val systemSpeechHelper = remember { SystemSpeechHelper(context) }
    val installedEngines = remember { systemSpeechHelper.getInstalledSpeechEngines() }

    fun saveCurrentEngineSettings() {
        validationError = null
        when (activeEngine) {
            VoiceEngineType.GROQ_WHISPER -> {
                if (!isValidEndpointUrl(groqEndpoint)) {
                    validationError = "Please enter a valid HTTP or HTTPS endpoint URL for Groq."
                    return
                }
                preferences.setGroqApiKey(groqApiKey)
                preferences.setGroqEndpoint(groqEndpoint)
                preferences.setGroqModel(groqModel)
            }
            VoiceEngineType.OPENAI_WHISPER -> {
                if (!isValidEndpointUrl(openAiEndpoint)) {
                    validationError = "Please enter a valid HTTP or HTTPS endpoint URL for Whisper."
                    return
                }
                preferences.setOpenAiApiKey(openAiApiKey)
                preferences.setOpenAiEndpoint(openAiEndpoint)
                preferences.setOpenAiModel(openAiModel)
            }
            VoiceEngineType.CUSTOM_WHISPER -> {
                if (!isValidEndpointUrl(customEndpoint)) {
                    validationError = "Please enter a valid HTTP or HTTPS server endpoint URL."
                    return
                }
                preferences.setCustomEndpoint(customEndpoint)
                preferences.setCustomApiKey(customApiKey)
                preferences.setCustomModel(customModel)
            }
            VoiceEngineType.DEEPGRAM -> {
                if (!isValidEndpointUrl(deepgramEndpoint)) {
                    validationError = "Please enter a valid HTTP or HTTPS endpoint URL for Deepgram."
                    return
                }
                preferences.setDeepgramApiKey(deepgramApiKey)
                preferences.setDeepgramEndpoint(deepgramEndpoint)
                preferences.setDeepgramModel(deepgramModel)
            }
            else -> {}
        }
        preferences.setLanguage(selectedLanguage)
        preferences.setSystemPrompt(systemPrompt)
        saveSuccessMessage = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header
        Column {
            Text(
                text = "Third-Party Voice Engines",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Switch speech recognition engines via tabs, dropdown, or cards and configure API keys & custom endpoint URLs.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Voice Engine Selection (Material 3 Tabs, Dropdown, or Cards Selector)
        VoiceProviderSelector(
            selectedEngine = activeEngine,
            style = VoiceProviderSelectorStyle.TABS,
            onEngineSelected = { engine ->
                preferences.setActiveEngine(engine)
                saveSuccessMessage = false
                validationError = null
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Active Engine Configuration Panel
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${activeEngine.displayName} Configuration",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                VoiceEngineCredentialFields(
                    engine = activeEngine,
                    groqApiKey = groqApiKey,
                    onGroqApiKeyChange = { groqApiKey = it; saveSuccessMessage = false },
                    groqEndpoint = groqEndpoint,
                    onGroqEndpointChange = { groqEndpoint = it; saveSuccessMessage = false },
                    groqModel = groqModel,
                    onGroqModelChange = { groqModel = it; saveSuccessMessage = false },
                    openAiApiKey = openAiApiKey,
                    onOpenAiApiKeyChange = { openAiApiKey = it; saveSuccessMessage = false },
                    openAiEndpoint = openAiEndpoint,
                    onOpenAiEndpointChange = { openAiEndpoint = it; saveSuccessMessage = false },
                    openAiModel = openAiModel,
                    onOpenAiModelChange = { openAiModel = it; saveSuccessMessage = false },
                    customEndpoint = customEndpoint,
                    onCustomEndpointChange = { customEndpoint = it; saveSuccessMessage = false },
                    customApiKey = customApiKey,
                    onCustomApiKeyChange = { customApiKey = it; saveSuccessMessage = false },
                    customModel = customModel,
                    onCustomModelChange = { customModel = it; saveSuccessMessage = false },
                    deepgramApiKey = deepgramApiKey,
                    onDeepgramApiKeyChange = { deepgramApiKey = it; saveSuccessMessage = false },
                    deepgramEndpoint = deepgramEndpoint,
                    onDeepgramEndpointChange = { deepgramEndpoint = it; saveSuccessMessage = false },
                    deepgramModel = deepgramModel,
                    onDeepgramModelChange = { deepgramModel = it; saveSuccessMessage = false },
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

                // Language Selection Dropdown (Full Locale Codes)
                val languages = listOf(
                    "en-US" to "English US (en-US)",
                    "es-ES" to "Spanish ES (es-ES)",
                    "fr-FR" to "French FR (fr-FR)",
                    "de-DE" to "German DE (de-DE)",
                    "it-IT" to "Italian IT (it-IT)",
                    "pt-BR" to "Portuguese BR (pt-BR)",
                    "ja-JP" to "Japanese JP (ja-JP)",
                    "zh-CN" to "Chinese CN (zh-CN)",
                    "ko-KR" to "Korean KR (ko-KR)",
                    "hi-IN" to "Hindi IN (hi-IN)",
                    "ar-SA" to "Arabic SA (ar-SA)",
                    "auto" to "Auto-Detect (Whisper)"
                )

                ExposedDropdownMenuBox(
                    expanded = languageDropdownExpanded,
                    onExpandedChange = { languageDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = languages.find { it.first == selectedLanguage }?.second ?: selectedLanguage,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Speech Language Code") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true),
                        leadingIcon = {
                            Icon(Icons.Default.Language, contentDescription = "Language")
                        }
                    )

                    ExposedDropdownMenu(
                        expanded = languageDropdownExpanded,
                        onDismissRequest = { languageDropdownExpanded = false }
                    ) {
                        languages.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedLanguage = code
                                    languageDropdownExpanded = false
                                    saveSuccessMessage = false
                                }
                            )
                        }
                    }
                }

                // Top 3 Most-Used Quick-Switch Languages indicator
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Top 3 Quick-Switch Languages (Toolbar Cycle):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("top_three_languages_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topLanguages.forEachIndexed { idx, code ->
                            val isSelected = selectedLanguage == code
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        selectedLanguage = code
                                        preferences.setLanguage(code, recordUsage = true)
                                        saveSuccessMessage = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1} $code",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // System Prompt for Whisper / Groq
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it; saveSuccessMessage = false },
                    label = { Text("System Prompt / Context Hint (Optional)") },
                    placeholder = { Text("e.g. Technical terms: Kotlin, Jetpack Compose, Groq") },
                    leadingIcon = {
                        Icon(Icons.Default.Psychology, contentDescription = "System Prompt")
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("system_prompt_input")
                )

                // Save Button
                Button(
                    onClick = { saveCurrentEngineSettings() },
                    modifier = Modifier.fillMaxWidth().testTag("save_engine_config_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save Settings",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Save Configuration")
                }

                AnimatedVisibility(visible = saveSuccessMessage) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Saved",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Configuration saved successfully! Ready to dictate.",
                            color = Color(0xFF10B981),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Audio & Transcription Pipeline Toggles Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Audio & Transcription Options",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // AI Noise Suppression
                EngineToggleRow(
                    icon = Icons.Default.NoiseAware,
                    title = "AI Noise Suppression",
                    subtitle = "Applies high-pass filter & amplitude gate before upload",
                    checked = aiNoiseSuppression,
                    tag = "toggle_noise_suppression",
                    onCheckedChange = { preferences.setAiNoiseSuppressionEnabled(it) }
                )

                // Auto-Detect Language (first ~3s)
                EngineToggleRow(
                    icon = Icons.Default.Translate,
                    title = "Auto-Detect Spoken Language",
                    subtitle = "Analyzes first 3 seconds via Whisper before full transcription",
                    checked = autoDetectLang,
                    tag = "toggle_auto_detect_lang",
                    onCheckedChange = { preferences.setAutoDetectLanguage(it) }
                )

                // Auto-Punctuate
                EngineToggleRow(
                    icon = Icons.Default.AutoFixHigh,
                    title = "Auto-Punctuate & Casing",
                    subtitle = "Appends punctuation prompt & applies regex cleanup pass",
                    checked = autoPunctuate,
                    tag = "toggle_auto_punctuate",
                    onCheckedChange = { preferences.setAutoPunctuationEnabled(it) }
                )

                // Local SpeechRecognizer Fallback
                EngineToggleRow(
                    icon = Icons.Default.PhoneAndroid,
                    title = "Local Speech Fallback",
                    subtitle = "Automatically uses Android SpeechRecognizer if offline or cloud API fails",
                    checked = localFallback,
                    tag = "toggle_local_fallback",
                    onCheckedChange = { preferences.setLocalFallbackEnabled(it) }
                )

                // Auto-Copy to Clipboard
                EngineToggleRow(
                    icon = Icons.Default.ContentCopy,
                    title = "Auto-Copy to Clipboard",
                    subtitle = "Automatically copies completed transcriptions to clipboard",
                    checked = autoCopy,
                    tag = "toggle_auto_copy",
                    onCheckedChange = { preferences.setAutoCopyToClipboard(it) }
                )
            }
        }
    }
}

@Composable
private fun EngineToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
