package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.HTTPS
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SearchHistory
import me.dizzykitty3.androidtoolkitty.ui.home.SearchHistoryRow
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.home.SearchComposable
import me.dizzykitty3.androidtoolkitty.uicomponents.SettingsActionButton
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.SectionSpacePadding
import me.dizzykitty3.androidtoolkitty.uicomponents.ClearInput
import me.dizzykitty3.androidtoolkitty.uicomponents.ItalicText
import me.dizzykitty3.androidtoolkitty.uicomponents.Section
import me.dizzykitty3.androidtoolkitty.ui.settings.SearchSettingsActivity
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openScreen
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openURL
import me.dizzykitty3.androidtoolkitty.utils.StringUtils.removeTrailingPeriod
import me.dizzykitty3.androidtoolkitty.utils.URLUtils.addSuffix
import me.dizzykitty3.androidtoolkitty.utils.URLUtils.getSuffix

private const val FULL_WIDTH_PERIOD = "。"
private const val HALF_WIDTH_PERIOD = "."
private const val FULL_WIDTH_SPACE = "　"
private const val HALF_WIDTH_SPACE = " "

@AndroidEntryPoint
class SearchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalSettingsViewModel provides viewModel) {
                BaseScreen(
                    title = R.string.search_and_visit,
                    dynamicColor = state.dynamicColor,
                    actions = {
                        SettingsActionButton {
                            openScreen(SearchSettingsActivity::class.java)
                        }
                    },
                ) {
                    Section(R.string.search) { SearchComposable() }
                    SectionSpacePadding()
                    Section(R.string.webpage) { Webpage() }
                    SectionSpacePadding()
                    Section(R.string.social_finder) { SocialMediaProfile() }
                    SectionSpacePadding()
                    Section(R.string.check_app_on_market) { CheckAppOnMarket() }
                }
            }
        }
    }
}

@Composable
private fun Webpage() {
    val vm = LocalSettingsViewModel.current
    val state by vm.settingsState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var url by remember { mutableStateOf("") }
    val visitUrl = {
        focus.clearFocus()
        if (url.isNotBlank()) {
            val fullUrl = completeWebpageUrl(url)
            vm.saveSearchHistory(SearchHistory.WEBPAGE, fullUrl)
            view.context.openURL(fullUrl)
        }
    }


    TextField(
        shape = TextFieldDefaults.roundedShape,
        colors = TextFieldDefaults.tonalColors(),
        value = url,
        onValueChange = {
            url = if (it.any { char -> char in "/?#" }) it else normalizeUrlInput(it)
        },
        label = { Text(stringResource(R.string.url)) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions.Default.copy(
            imeAction = ImeAction.Done, keyboardType = KeyboardType.Ascii
        ),
        keyboardActions = KeyboardActions(
            onDone = { visitUrl() }),
        trailingIcon = {
            ClearInput(url) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                url = ""
            }
        },
        supportingText = {
            Text(buildAnnotatedString {
                append(stringResource(R.string.url_input_hint_1))
                ItalicText(" www. ")
                append(stringResource(R.string.url_input_hint_2))
                ItalicText(" .com ")
                append(stringResource(R.string.url_input_hint_3))
                ItalicText(" .net ")
                append(stringResource(R.string.url_input_hint_4))
            })
        },
        prefix = {
            if (!url.contains("://")) {
                Text(HTTPS)
            }
        },
        suffix = {
            Text(
                displayedUrlSuffix(url)
            )
        })

    Spacer(Modifier.height(8.dp))
    SearchActionButton(label = stringResource(R.string.visit)) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        visitUrl()
    }
    SearchHistoryRow(SearchHistory.WEBPAGE, state, vm)
}

internal fun normalizeUrlInput(input: String): String =
    input.replace(FULL_WIDTH_PERIOD, HALF_WIDTH_PERIOD)
        .replace(HALF_WIDTH_SPACE, HALF_WIDTH_PERIOD)
        .replace(FULL_WIDTH_SPACE, HALF_WIDTH_PERIOD)

private fun completeWebpageUrl(url: String): String {
    if (url.contains("://")) return url
    val host = url.takeWhile { it !in "/?#" }
    val remainder = url.drop(host.length)
    return host.removeTrailingPeriod().addSuffix() + remainder
}

internal fun displayedUrlSuffix(url: String): String = when {
    url.any { it in "/?#" } -> ""
    url.isEmpty() -> ""
    url.endsWith(".") -> url.removeTrailingPeriod().getSuffix().removePrefix(".")
    else -> url.removeTrailingPeriod().getSuffix()
}
