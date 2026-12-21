package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.home.availableSystemShortcuts
import me.dizzykitty3.androidtoolkitty.home.systemShortcutDefinitions
import me.dizzykitty3.androidtoolkitty.ui.settings.SettingsSection
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.CustomHideCardSettingSwitch
import me.dizzykitty3.androidtoolkitty.uicomponents.SpacerPadding

@AndroidEntryPoint
class SystemShortcutsCustomizeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalSettingsViewModel provides viewModel) {
                BaseScreen(
                    title = R.string.customize_system_shortcuts,
                    dynamicColor = state.dynamicColor
                ) {
                    SystemShortcutsPinOptionsComposable()
                }
            }
        }
    }
}

@Composable
private fun SystemShortcutsPinOptionsComposable() {
    val vm = LocalSettingsViewModel.current
    val state by vm.settingsState.collectAsStateWithLifecycle()

    Column {
        val haptic = LocalHapticFeedback.current

        availableSystemShortcuts().groupBy { it.category }.forEach { (category, shortcuts) ->
            SpacerPadding()
            SettingsSection(category.title) {
                shortcuts.forEach { shortcut ->
                    CustomHideCardSettingSwitch(
                        text = shortcut.title,
                        isChecked = state.isShown(shortcut.shortcutType)
                    ) { newState ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.saveShownState(shortcut.shortcutType, newState)
                    }
                }
            }
        }
        SpacerPadding()

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    systemShortcutDefinitions.forEach { shortcut ->
                        vm.saveShownState(shortcut.shortcutType, true)
                    }
                }) {
                Text(stringResource(R.string.show_all_shortcuts))
            }
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    systemShortcutDefinitions.forEach { shortcut ->
                        vm.saveShownState(shortcut.shortcutType, false)
                    }
                }) {
                Text(stringResource(R.string.hide_all_shortcuts))
            }
        }
    }
}
