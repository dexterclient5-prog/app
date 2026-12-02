package com.catfish.touchbooster.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catfish.touchbooster.model.PresetProfiles
import com.catfish.touchbooster.system.TouchTuningManager
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(tuningManager: TouchTuningManager) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var systemState by remember { mutableStateOf(tuningManager.readSystemState()) }
    var selectedProfile by remember { mutableStateOf(PresetProfiles.defaultProfiles.first()) }

    var generalSens by remember(selectedProfile) { mutableIntStateOf(selectedProfile.general) }
    var redDotSens by remember(selectedProfile) { mutableIntStateOf(selectedProfile.redDot) }
    var scope2xSens by remember(selectedProfile) { mutableIntStateOf(selectedProfile.scope2x) }
    var scope4xSens by remember(selectedProfile) { mutableIntStateOf(selectedProfile.scope4x) }
    var sniperSens by remember(selectedProfile) { mutableIntStateOf(selectedProfile.sniperScope) }
    var freeLookSens by remember(selectedProfile) { mutableIntStateOf(selectedProfile.freeLook) }

    var pointerSpeed by remember(selectedProfile) { mutableIntStateOf(selectedProfile.pointerSpeed) }
    var longPressMs by remember(selectedProfile) { mutableIntStateOf(selectedProfile.longPressTimeoutMs) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemState = tuningManager.readSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Touch Sensitivity Booster (Android 15+)") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Game Profiles (iOS Snap Presets)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PresetProfiles.defaultProfiles) { profile ->
                        FilterChip(
                            selected = profile.id == selectedProfile.id,
                            onClick = { selectedProfile = profile },
                            label = { Text(profile.gameName) }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = selectedProfile.gameName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedProfile.notes,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Display: ${systemState.displayRefreshRateHz.roundToInt()} Hz • Touch Slop: ${systemState.scaledTouchSlopPx} px • Suggested DPI: ${selectedProfile.recommendedDpi} dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Safe System Touch Tuning",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text("Pointer Speed: $pointerSpeed (System: ${systemState.currentPointerSpeed})")
                        Slider(
                            value = pointerSpeed.toFloat(),
                            onValueChange = { pointerSpeed = it.roundToInt() },
                            valueRange = TouchTuningManager.MIN_POINTER_SPEED.toFloat()..TouchTuningManager.MAX_POINTER_SPEED.toFloat(),
                            steps = 13
                        )

                        Text("Tap / Long-Press Delay: ${longPressMs}ms (System: ${systemState.currentLongPressTimeoutMs}ms)")
                        Slider(
                            value = longPressMs.toFloat(),
                            onValueChange = { longPressMs = it.roundToInt() },
                            valueRange = TouchTuningManager.MIN_LONG_PRESS_MS.toFloat()..600f,
                            steps = 8
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val ptrRes = tuningManager.applyPointerSpeed(pointerSpeed)
                                    val lpRes = tuningManager.applyLongPressTimeout(longPressMs)
                                    systemState = tuningManager.readSystemState()
                                    val summary = buildString {
                                        append(if (ptrRes.isSuccess) "Pointer speed set to $pointerSpeed." else ptrRes.exceptionOrNull()?.message)
                                        append(" ")
                                        append(if (lpRes.isSuccess) "Tap delay set to ${longPressMs}ms." else "ADB permission needed for tap delay.")
                                    }
                                    showMessage(summary)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Apply Safe Boost")
                            }

                            OutlinedButton(
                                onClick = {
                                    val msg = tuningManager.restoreDefaults()
                                    systemState = tuningManager.readSystemState()
                                    showMessage(msg)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Restore Defaults")
                            }
                        }

                        if (!systemState.canWriteSystemSettings) {
                            OutlinedButton(
                                onClick = { tuningManager.openWriteSettingsPermission() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Grant 'Modify System Settings' (Required for Pointer Speed)")
                            }
                        }

                        if (!systemState.canWriteSecureSettings) {
                            OutlinedButton(
                                onClick = {
                                    tuningManager.copyAdbCommandToClipboard()
                                    showMessage("Copied ADB grant command to clipboard.")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Copy Optional ADB Command for Tap Delay Tuning")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "In-Game Sensitivity Reference (0–200 Scale)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        SensitivitySlider("General", generalSens) { generalSens = it }
                        SensitivitySlider("Red Dot", redDotSens) { redDotSens = it }
                        SensitivitySlider("2x Scope", scope2xSens) { scope2xSens = it }
                        SensitivitySlider("4x Scope", scope4xSens) { scope4xSens = it }
                        SensitivitySlider("Sniper Scope", sniperSens) { sniperSens = it }
                        SensitivitySlider("Free Look", freeLookSens) { freeLookSens = it }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Android 15 Hardware & Game Shortcuts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { tuningManager.openDisplaySettings() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Touch / Display")
                            }
                            OutlinedButton(
                                onClick = { tuningManager.openAccessibilitySettings() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Accessibility")
                            }
                            OutlinedButton(
                                onClick = { tuningManager.openDeveloperSettings() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("DPI (Dev)")
                            }
                        }

                        if (selectedProfile.packageNames.isNotEmpty()) {
                            Button(
                                onClick = {
                                    val launched = tuningManager.launchGame(selectedProfile.packageNames)
                                    if (!launched) {
                                        showMessage("${selectedProfile.gameName} is not installed on this device.")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Launch ${selectedProfile.gameName}")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Live Touch Sampling & Drag Tester",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        TouchTestCanvas()
                    }
                }
            }
        }
    }
}

@Composable
private fun SensitivitySlider(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    Column {
        Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..200f
        )
    }
}
