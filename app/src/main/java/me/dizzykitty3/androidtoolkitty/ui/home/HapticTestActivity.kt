package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.Section

@AndroidEntryPoint
class HapticTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            BaseScreen(
                title = R.string.haptic_test,
                dynamicColor = state.dynamicColor
            ) {
                HapticTestComposable()
            }
        }
    }
}

private val hapticTests = listOf(
    "Confirm" to HapticFeedbackType.Confirm,
    "ContextClick" to HapticFeedbackType.ContextClick,
    "GestureEnd" to HapticFeedbackType.GestureEnd,
    "GestureThresholdActivate" to HapticFeedbackType.GestureThresholdActivate,
    "LongPress" to HapticFeedbackType.LongPress,
    "Reject" to HapticFeedbackType.Reject,
    "SegmentFrequentTick" to HapticFeedbackType.SegmentFrequentTick,
    "SegmentTick" to HapticFeedbackType.SegmentTick,
    "TextHandleMove" to HapticFeedbackType.TextHandleMove,
    "ToggleOff" to HapticFeedbackType.ToggleOff,
    "ToggleOn" to HapticFeedbackType.ToggleOn,
    "VirtualKey" to HapticFeedbackType.VirtualKey,
)

@Composable
private fun HapticTestComposable() {
    Section {
        val haptic = LocalHapticFeedback.current
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hapticTests.forEach { (label, type) ->
                TextButton(onClick = { haptic.performHapticFeedback(type) }) {
                    Text(label)
                }
            }
        }
    }
}
