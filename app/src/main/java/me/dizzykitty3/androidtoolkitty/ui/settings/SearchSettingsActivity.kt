package me.dizzykitty3.androidtoolkitty.ui.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.SectionSpacePadding
import me.dizzykitty3.androidtoolkitty.uicomponents.SpacerPadding
import me.dizzykitty3.androidtoolkitty.uicomponents.CustomSwitchRow
import me.dizzykitty3.androidtoolkitty.uicomponents.SettingsRow
import me.dizzykitty3.androidtoolkitty.utils.SearchTarget

@AndroidEntryPoint
class SearchSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalSettingsViewModel provides viewModel) {
                BaseScreen(
                    title = R.string.search_settings,
                    dynamicColor = state.dynamicColor,
                ) {
                    SearchSettings()
                }
            }
        }
    }
}

@Composable
private fun SearchSettings() {
    val viewModel = LocalSettingsViewModel.current
    val haptic = LocalHapticFeedback.current
    val state by viewModel.settingsState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val addEngine = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult
            viewModel.addSearchEngine(
                data.getStringExtra(AddSearchEngineActivity.NAME).orEmpty(),
                data.getStringExtra(AddSearchEngineActivity.URL).orEmpty(),
            )
        }
    }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = state.defaultEngine
    SettingsSection(R.string.default_search_engine, selectable = true) {
        state.targets.forEach { target ->
            SettingsRadioRow(
                title = target.label(context),
                isSelected = selected == target,
                onClick = { viewModel.selectSearchTarget(target) },
                onRemove = if (target is SearchTarget.Custom) ({ removing = target.id }) else null,
            )
        }
    }
    SpacerPadding()
    FilledTonalButton(
        shapes = ButtonDefaults.shapes(),
        onClick = { addEngine.launch(Intent(context, AddSearchEngineActivity::class.java)) },
    ) {
        Text(stringResource(R.string.add_engine))
    }
    state.customEngines.firstOrNull { it.id == removing }?.let { engine ->
        ConfirmEngineAction(
            title = stringResource(R.string.remove_engine, engine.name),
            action = stringResource(R.string.remove),
            onCancel = { removing = null },
            onConfirm = {
                viewModel.removeSearchEngine(engine.id)
                removing = null
            }
        )
    }

    SectionSpacePadding()
    SettingsSection(R.string.app_store, selectable = true) {
        SettingsRadioRow(
            title = stringResource(R.string.open_on_google_play),
            isSelected = state.useGooglePlay,
            onClick = { viewModel.setUseGooglePlay(true) },
        )
        SettingsRadioRow(
            title = stringResource(R.string.open_on_other_markets),
            isSelected = !state.useGooglePlay,
            onClick = { viewModel.setUseGooglePlay(false) },
        )
    }

    SectionSpacePadding()
    SettingsSection(R.string.search_preferences) {
        CustomSwitchRow(
            title = R.string.remember_search_history,
            checked = !state.doNotRememberLastSearch,
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.setDoNotRememberLastSearch(!it)
        }
    }
}

@Composable
private fun SettingsRadioRow(
    title: String,
    onRemove: (() -> Unit)? = null,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    SettingsRow(
        interaction = Modifier.selectable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = MaterialTheme.colorScheme.onSurfaceVariant),
            selected = isSelected,
            role = Role.RadioButton,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        ),
    ) {
        Text(title, modifier = Modifier.weight(1f))
        if (onRemove != null) {
            TextButton(shapes = ButtonDefaults.shapes(), onClick = onRemove) { Text(stringResource(R.string.remove)) }
        }
        Spacer(Modifier.width(16.dp))
        RadioButton(selected = isSelected, onClick = null)
    }
}

@Composable
internal fun ConfirmEngineAction(title: String, action: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        confirmButton = { TextButton(shapes = ButtonDefaults.shapes(), onClick = onConfirm) { Text(action) } },
        dismissButton = { TextButton(shapes = ButtonDefaults.shapes(), onClick = onCancel) { Text(stringResource(android.R.string.cancel)) } },
    )
}
