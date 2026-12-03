package me.dizzykitty3.androidtoolkitty.ui.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import me.dizzykitty3.androidtoolkitty.uicomponents.SearchActionButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.ClearInput
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnMarket

@Composable
internal fun CheckAppOnMarket() {
    val vm = LocalSettingsViewModel.current
    val state by vm.settingsState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var packageName by remember { mutableStateOf("") }
    val checkMarket = {
        focus.clearFocus()
        view.context.checkOnMarket(packageName, state.useGooglePlay)
    }

    LaunchedEffect(state.typingContents) {
        if (packageName != state.typingContents) {
            packageName = state.typingContents
        }
    }

    TextField(
        shape = TextFieldDefaults.roundedShape,
        colors = TextFieldDefaults.tonalColors(),
        value = packageName,
        onValueChange = {
            packageName = it
            vm.updateTypingContents(it)
        },
        label = { Text(stringResource(R.string.package_name_or_search)) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
            onDone = { checkMarket() }
        ),
        trailingIcon = {
            ClearInput(packageName) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                packageName = ""
                vm.updateTypingContents("")
            }
        }
    )

    Spacer(Modifier.height(8.dp))
    SearchActionButton(
        label = stringResource(
            if (state.useGooglePlay) R.string.open_on_google_play else R.string.open_on_other_markets
        ),
    ) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        checkMarket()
    }
}
