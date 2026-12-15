package me.dizzykitty3.androidtoolkitty.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.dizzykitty3.androidtoolkitty.HTTPS
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.*
import me.dizzykitty3.androidtoolkitty.datastore.SearchHistory.*
import me.dizzykitty3.androidtoolkitty.ui.home.*
import me.dizzykitty3.androidtoolkitty.ui.settings.SearchSettingsActivity
import me.dizzykitty3.androidtoolkitty.uicomponents.*
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnMarket
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openScreen
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openURL
import me.dizzykitty3.androidtoolkitty.utils.SnackbarUtils.showSnackbar
import me.dizzykitty3.androidtoolkitty.utils.URLUtils.Platform

internal class SearchDrafts : ViewModel() {
    val inputs = mutableStateMapOf<SearchHistory, String>()
    var scheme by mutableStateOf(HTTPS)
    var explicitAddress by mutableStateOf(false)
        private set

    fun update(category: SearchHistory, value: String) {
        if (category != WEBPAGE) {
            inputs[category] = value
            return
        }
        val protocol = listOf(HTTPS, HTTP).firstOrNull { value.startsWith(it, true) }
        if (protocol != null) {
            scheme = protocol
            explicitAddress = true
            inputs[WEBPAGE] = value.drop(protocol.length)
        } else {
            if (value.isEmpty()) explicitAddress = false
            inputs[WEBPAGE] = if (value.any { it in "/?#" }) value else normalizeUrlInput(value)
        }
    }
}

@Composable
fun Search() {
    val context = LocalContext.current
    val vm = LocalSettingsViewModel.current
    val state by vm.settingsState.collectAsStateWithLifecycle()
    val drafts = viewModel<SearchDrafts>()
    val category = state.searchCategory
    val focus = LocalFocusManager.current

    BaseCard(
        title = R.string.search_and_visit,
        icon = Icons.Outlined.Search,
        headerAction = {
            SettingsActionButton { context.openScreen(SearchSettingsActivity::class.java) }
        }
    ) {
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            ExpressiveChoiceGroup(
                labels = listOf(R.string.search, R.string.search_web, R.string.search_sites, R.string.apps_title)
                    .map { stringResource(it) },
                selectedIndex = category.ordinal,
                onSelect = {
                    focus.clearFocus()
                    vm.setSearchCategory(SearchHistory.entries[it])
                }
            )
            Spacer(Modifier.height(8.dp))
            key(category) {
                SearchForm(state, vm, drafts)
                SearchHistoryRow(category, state, vm)
            }
        }
    }
}

@Composable
private fun SearchForm(state: UserSettings, vm: SettingsViewModel, drafts: SearchDrafts) {
    val category = state.searchCategory
    val input = drafts.inputs[category].orEmpty()
    val site = selectedSite(state.lastSelectedPlatformIndex)
    val focus = LocalFocusManager.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val submit: () -> Unit = {
        focus.clearFocus()
        if (input.isNotBlank()) {
            with(view.context) {
                when (category) {
                    QUERY -> {
                        val target = state.defaultEngine
                        vm.saveSearchHistory(QUERY, "${target.id}:$input")
                        target.search(view.context, input)
                    }
                    WEBPAGE -> {
                        val url = if (drafts.explicitAddress) drafts.scheme + input
                            else completeWebpageUrl(input, drafts.scheme)
                        vm.saveSearchHistory(WEBPAGE, url)
                        openURL(url)
                    }
                    PROFILE -> if (isValid(site, input)) {
                        vm.saveSearchHistory(PROFILE, "${site.name}:$input")
                        openURL(toProfileFullURL(site, input))
                    } else view.showSnackbar(R.string.invalid_username_tip)
                    APPS -> {
                        vm.saveSearchHistory(APPS, input)
                        checkOnMarket(input, state.useGooglePlay)
                    }
                }
            }
        }
    }

    if (category == QUERY || category == PROFILE) {
        if (category == QUERY) {
            EngineMenu(state, vm)
        } else {
            CustomDropdownMenu(
                items = sitePlatforms.map { stringResource(it.platform) },
                selectedPlatformIndex = sitePlatforms.indexOf(site),
                label = { Text(stringResource(R.string.platform)) },
                onItemSelected = { vm.updateLastSelectedPlatformIndex(sitePlatforms[it].ordinal) }
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    val label = when (category) {
        QUERY -> R.string.query
        WEBPAGE -> R.string.url
        PROFILE -> when {
            numbersOnlyPlatform(site) || site == Platform.BILIBILI_BV -> R.string.site_id
            site == Platform.STEAM_SEARCH_STORE -> R.string.query
            else -> R.string.username
        }
        APPS -> R.string.package_name_or_search
    }
    val keyboard = when {
        category == WEBPAGE -> KeyboardType.Uri
        category == PROFILE && numbersOnlyPlatform(site) -> KeyboardType.Number
        else -> KeyboardType.Text
    }
    TextField(
        shape = TextFieldDefaults.roundedShape,
        colors = TextFieldDefaults.tonalColors(),
        modifier = Modifier.fillMaxWidth(),
        value = input,
        onValueChange = { drafts.update(category, it) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = category == PROFILE && !isValid(site, input),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        trailingIcon = {
            ClearInput(input) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                drafts.update(category, "")
            }
        },
        leadingIcon = if (category == WEBPAGE) ({
            SchemeMenu(drafts.scheme) { drafts.scheme = it }
        }) else null,
        suffix = if (category == WEBPAGE && !drafts.explicitAddress) ({
            Text(displayedUrlSuffix(input))
        }) else null,
        supportingText = when (category) {
            WEBPAGE -> ({ UrlHint() })
            PROFILE -> ({
                Text(toProfileFullURL(site, input), overflow = TextOverflow.Ellipsis, maxLines = 1)
            })
            else -> null
        }
    )
    if (category == PROFILE) SiteHint(site, input)
    Spacer(Modifier.height(8.dp))
    val action = when (category) {
        QUERY -> R.string.search
        WEBPAGE, PROFILE -> R.string.visit
        APPS -> if (state.useGooglePlay) R.string.open_on_google_play else R.string.open_on_other_markets
    }
    SearchActionButton(stringResource(action)) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        submit()
    }
}

@Composable
private fun EngineMenu(state: UserSettings, vm: SettingsViewModel) {
    val context = LocalContext.current
    val targets = state.targets
    CustomDropdownMenu(
        items = targets.map { it.label(context) },
        label = { Text(stringResource(R.string.search_engine)) },
        selectedPlatformIndex = targets.indexOf(state.defaultEngine),
        onItemSelected = { vm.selectSearchTarget(targets[it]) }
    )
}

@Composable
private fun SchemeMenu(scheme: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Text("$scheme ▾", Modifier.clickable { expanded = true }.padding(12.dp))
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(HTTPS, HTTP).forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = {
                    expanded = false
                    onSelect(it)
                })
            }
        }
    }
}

@Composable
private fun UrlHint() {
    Text(androidx.compose.ui.text.buildAnnotatedString {
        append(stringResource(R.string.url_input_hint_1))
        ItalicText(" www. ")
        append(stringResource(R.string.url_input_hint_2))
        ItalicText(" .com ")
        append(stringResource(R.string.url_input_hint_3))
        ItalicText(" .net ")
        append(stringResource(R.string.url_input_hint_4))
    })
}

@Composable
private fun SiteHint(site: Platform, input: String) {
    val error = when {
        isInvalidCommonRule(site, input) -> R.string.invalid_username_common_rule
        isInvalidNotNumbersOnly(site, input) -> R.string.invalid_username_numbers_only
        else -> null
    }
    if (error != null) {
        SpacerPadding()
        ErrorTip(stringResource(error, stringResource(site.platform)))
    } else if (isCaseSensitive(site)) {
        SpacerPadding()
        Tip(R.string.tip_case_sensitive)
    }
}
