package com.shyam.autotypex1.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shyam.autotypex1.domain.model.ScriptQueue
import com.shyam.autotypex1.domain.model.ThemeMode
import com.shyam.autotypex1.domain.typing.TypingProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.settings.profile
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(SettingsUiEvent.OnDismissError)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ── Section 1: Typing Profile Presets ──
            SettingsCardSection(
                title = "Typing Profile Presets",
                icon = Icons.Default.Tune
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val presets = listOf(
                        "Slow" to TypingProfile.SLOW,
                        "Normal" to TypingProfile.NORMAL,
                        "Fast" to TypingProfile.FAST,
                        "Speed Demon" to TypingProfile.SPEED_DEMON
                    )

                    presets.forEach { (label, preset) ->
                        val isSelected = profile.name.equals(preset.name, ignoreCase = true)
                        ChoiceChipOption(
                            label = label,
                            isSelected = isSelected,
                            onClick = { viewModel.onEvent(SettingsUiEvent.OnPresetSelected(preset)) }
                        )
                    }
                }
            }

            // ── Section 2: Typing Speed (WPM Range) ──
            SettingsCardSection(
                title = "Typing Speed",
                icon = Icons.Default.Speed
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Target Speed Range",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    PillValueBadge("${profile.minWpm} - ${profile.maxWpm} WPM")
                }
                Spacer(Modifier.height(4.dp))
                RangeSlider(
                    value = profile.minWpm.toFloat()..profile.maxWpm.toFloat(),
                    onValueChange = { range ->
                        viewModel.onEvent(
                            SettingsUiEvent.OnWpmRangeChange(
                                range.start.toInt(),
                                range.endInclusive.toInt()
                            )
                        )
                    },
                    valueRange = 5f..350f
                )
            }

            // ── Section 3: Human Dynamics & Timing Jitter ──
            SettingsCardSection(
                title = "Human Dynamics & Variation",
                icon = Icons.Default.Build
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SliderSettingRow(
                        label = "Timing Jitter",
                        badgeValue = "${profile.jitterPercent}%",
                        value = profile.jitterPercent.toFloat(),
                        valueRange = 0f..50f,
                        onValueChange = { viewModel.onEvent(SettingsUiEvent.OnJitterChange(it.toInt())) }
                    )

                    SliderSettingRow(
                        label = "Typo & Correction Rate",
                        badgeValue = "${(profile.typoProbability * 100).toInt()}%",
                        value = profile.typoProbability.toFloat(),
                        valueRange = 0f..0.20f,
                        onValueChange = { viewModel.onEvent(SettingsUiEvent.OnTypoProbabilityChange(it.toDouble())) }
                    )

                    SliderSettingRow(
                        label = "Word Boundary Delay",
                        badgeValue = "${profile.wordDelayMs} ms",
                        value = profile.wordDelayMs.toFloat(),
                        valueRange = 0f..300f,
                        onValueChange = { viewModel.onEvent(SettingsUiEvent.OnWordDelayChange(it.toLong())) }
                    )

                    val formattedMult = (Math.round(profile.punctuationDelayMultiplier * 10.0) / 10.0).toString()
                    SliderSettingRow(
                        label = "Punctuation Delay Multiplier",
                        badgeValue = "${formattedMult}x",
                        value = profile.punctuationDelayMultiplier.toFloat(),
                        valueRange = 1.0f..4.0f,
                        onValueChange = { viewModel.onEvent(SettingsUiEvent.OnPunctuationMultiplierChange(it.toDouble())) }
                    )

                    SliderSettingRow(
                        label = "Thinking Pause Probability",
                        badgeValue = "${(profile.thinkingPauseProbability * 100).toInt()}%",
                        value = profile.thinkingPauseProbability.toFloat(),
                        valueRange = 0f..0.10f,
                        onValueChange = { viewModel.onEvent(SettingsUiEvent.OnThinkingPauseChange(it.toDouble())) }
                    )

                    SliderSettingRow(
                        label = "Burst Speed Variation",
                        badgeValue = "${(profile.burstVariation * 100).toInt()}%",
                        value = profile.burstVariation.toFloat(),
                        valueRange = 0f..0.40f,
                        onValueChange = { viewModel.onEvent(SettingsUiEvent.OnBurstVariationChange(it.toDouble())) }
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Correction Pause Range",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            PillValueBadge("${profile.correctionPauseRangeMs.first} - ${profile.correctionPauseRangeMs.last} ms")
                        }
                        Spacer(Modifier.height(4.dp))
                        RangeSlider(
                            value = profile.correctionPauseRangeMs.first.toFloat()..profile.correctionPauseRangeMs.last.toFloat(),
                            onValueChange = { range ->
                                viewModel.onEvent(
                                    SettingsUiEvent.OnCorrectionPauseRangeChange(
                                        range.start.toLong(),
                                        range.endInclusive.toLong()
                                    )
                                )
                            },
                            valueRange = 20f..500f
                        )
                    }
                }
            }

            // ── Section 4: Script Queue (NEW) ──
            SettingsCardSection(
                title = "Script Queue",
                icon = Icons.Default.PlaylistPlay
            ) {
                ScriptQueueSection(
                    queue = state.queue,
                    importCount = state.importCount,
                    isImporting = state.isImporting,
                    onEvent = viewModel::onEvent
                )
            }

            // ── Section 5: Appearance & System Options ──
            SettingsCardSection(
                title = "Appearance & System Options",
                icon = Icons.Default.Palette
            ) {
                Text(
                    "System Theme Mode",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "System" to ThemeMode.SYSTEM,
                        "Light" to ThemeMode.LIGHT,
                        "Dark" to ThemeMode.DARK
                    ).forEach { (label, mode) ->
                        val isSelected = state.settings.themeMode == mode
                        Box(modifier = Modifier.weight(1f)) {
                            ChoiceChipOption(
                                label = label,
                                isSelected = isSelected,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { viewModel.onEvent(SettingsUiEvent.OnThemeModeChange(mode)) }
                            )
                        }
                    }
                }
            }

            // ── Section 6: Reset ──
            OutlinedButton(
                onClick = { viewModel.onEvent(SettingsUiEvent.OnResetToDefaults) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Reset All Settings to Defaults",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ── NEW: Script Queue Section ──
@Composable
private fun ScriptQueueSection(
    queue: ScriptQueue,
    importCount: Int,
    isImporting: Boolean,
    onEvent: (SettingsUiEvent) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (queue.total > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Progress: ${queue.progress}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (queue.isRunning) {
                    Text(
                        if (queue.isPaused) "⏸ Paused" else "▶ Running",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (queue.isPaused) Color(0xFFFF9800) else Color(0xFF4CAF50)
                    )
                }
            }
            LinearProgressIndicator(
                progress = {
                    (queue.currentIndex.toFloat() / queue.total).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (importCount > 0) {
            Text(
                "Last import: $importCount scripts",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF4CAF50)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Auto Next Script",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Switch(
                checked = queue.isAutoMode,
                onCheckedChange = { onEvent(SettingsUiEvent.OnAutoNextToggle) }
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = !queue.isAutoMode,
                onClick = { onEvent(SettingsUiEvent.OnManualMode) },
                label = { Text("Manual") }
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = queue.isAutoMode,
                onClick = { onEvent(SettingsUiEvent.OnAutomatedMode) },
                label = { Text("Automated") }
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onEvent(SettingsUiEvent.OnPause) },
                enabled = queue.isRunning && !queue.isPaused,
                modifier = Modifier.weight(1f)
            ) { Text("⏸ Pause") }

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = { onEvent(SettingsUiEvent.OnResume) },
                enabled = queue.isPaused,
                modifier = Modifier.weight(1f)
            ) { Text("▶ Resume") }

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = { onEvent(SettingsUiEvent.OnStop) },
                enabled = queue.isRunning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF44336)
                ),
                modifier = Modifier.weight(1f)
            ) { Text("⏹ Stop") }
        }

        if (!queue.isAutoMode && queue.isRunning && !queue.isComplete) {
            Button(
                onClick = { onEvent(SettingsUiEvent.OnNextScript) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Next Script → ${queue.progress}")
            }
        }
    }
}

// ── Existing composables (same) ──

@Composable
private fun SettingsCardSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun ChoiceChipOption(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun PillValueBadge(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    badgeValue: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            PillValueBadge(badgeValue)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}   
