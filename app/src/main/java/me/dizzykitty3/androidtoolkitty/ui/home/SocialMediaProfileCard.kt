package me.dizzykitty3.androidtoolkitty.ui.home

import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import me.dizzykitty3.androidtoolkitty.uicomponents.AppLoadingIndicator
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SearchHistory
import me.dizzykitty3.androidtoolkitty.ui.home.SearchHistoryRow
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.ClearInput
import me.dizzykitty3.androidtoolkitty.uicomponents.CustomDropdownMenu
import me.dizzykitty3.androidtoolkitty.uicomponents.ErrorTip
import me.dizzykitty3.androidtoolkitty.uicomponents.SpacerPadding
import me.dizzykitty3.androidtoolkitty.uicomponents.Tip
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openURL
import me.dizzykitty3.androidtoolkitty.utils.SnackbarUtils.showSnackbar
import me.dizzykitty3.androidtoolkitty.utils.URLUtils
import timber.log.Timber

@Composable
internal fun SocialMediaProfile() {
    val vm = LocalSettingsViewModel.current
    val state by vm.settingsState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var username by remember { mutableStateOf("") }
    var lastSelectedPlatformIndex by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }


    LaunchedEffect(state.lastSelectedPlatformIndex) {
        val platformIndex = normalizedPlatformIndex(state.lastSelectedPlatformIndex)
        if (lastSelectedPlatformIndex != platformIndex) {
            Timber.d("state.lastSelectedPlatformIndex = ${state.lastSelectedPlatformIndex}")
            lastSelectedPlatformIndex = platformIndex
            if (platformIndex != state.lastSelectedPlatformIndex) {
                vm.updateLastSelectedPlatformIndex(platformIndex)
            }
            Timber.d("platform = ${view.context.getString(URLUtils.Platform.entries[lastSelectedPlatformIndex].platform)}")
        }
        isLoading = false
    }

    if (isLoading) {
        AppLoadingIndicator()
        return
    }

    CustomDropdownMenu(
        items = URLUtils.Platform.entries.map { stringResource(it.platform) },
        onItemSelected = { lastSelectedPlatformIndex = it },
        label = { Text(stringResource(R.string.platform)) },
        selectedPlatformIndex = lastSelectedPlatformIndex
    )

    Spacer(Modifier.height(8.dp))

    val selectedPlatform = URLUtils.Platform.entries[lastSelectedPlatformIndex]
    val visitProfile = {
        focus.clearFocus()
        view.visitProfileOrShowError(username, selectedPlatform, vm)
    }
    TextField(
        shape = TextFieldDefaults.roundedShape,
        colors = TextFieldDefaults.tonalColors(),
        value = username,
        onValueChange = {
            username = it
        },
        label = { Text(stringResource(R.string.username)) },
        isError = !isValid(selectedPlatform, username),
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
            onDone = { visitProfile() }
        ),
        trailingIcon = {
            ClearInput(username) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                username = ""
            }
        },
        supportingText = {
            Text(
                toProfileFullURL(selectedPlatform, username),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
        }
    )

    if (isCaseSensitive(selectedPlatform)) {
        SpacerPadding()
        Tip(R.string.tip_case_sensitive)
    } else if (isInvalidCommonRule(selectedPlatform, username)) {
        SpacerPadding()
        ErrorTip(
            stringResource(
                R.string.invalid_username_common_rule,
                stringResource(selectedPlatform.platform)
            )
        )
    } else if (isInvalidNotNumbersOnly(selectedPlatform, username)) {
        SpacerPadding()
        ErrorTip(
            stringResource(
                R.string.invalid_username_numbers_only,
                stringResource(selectedPlatform.platform)
            )
        )
    }

    Spacer(Modifier.height(8.dp))
    SearchActionButton(label = stringResource(R.string.visit)) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        visitProfile()
    }
    SearchHistoryRow(SearchHistory.PROFILE, state, vm)
}

internal fun normalizedPlatformIndex(index: Int): Int =
    index.coerceIn(0, URLUtils.Platform.entries.lastIndex)

private fun View.visitProfileOrShowError(
    username: String,
    platform: URLUtils.Platform,
    viewModel: SettingsViewModel,
) {
    if (username.isBlank()) return
    if (isValid(platform, username)) {
        this.context.openURL(toProfileFullURL(platform, username))
        viewModel.updateLastSelectedPlatformIndex(platform.ordinal)
        viewModel.saveSearchHistory(SearchHistory.PROFILE, "${platform.name}:$username")
    } else {
        showSnackbar(R.string.invalid_username_tip)
    }
}
