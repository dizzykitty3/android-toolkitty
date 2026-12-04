package me.dizzykitty3.androidtoolkitty.home

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import me.dizzykitty3.androidtoolkitty.uicomponents.SearchActionButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SearchHistory
import me.dizzykitty3.androidtoolkitty.ui.home.SearchHistoryRow
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.ui.home.SearchActivity
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseCard
import me.dizzykitty3.androidtoolkitty.uicomponents.ClearInput
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openScreen
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openSearch
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.searchOnVideoPlatform
import me.dizzykitty3.androidtoolkitty.utils.SearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VideoSearchEngine
import timber.log.Timber

@Composable
fun Search() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    BaseCard(
        title = R.string.search_and_visit, icon = Icons.Outlined.Search, hasShowMore = true, onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            context.openScreen(SearchActivity::class.java)
        }) { SearchComposable() }
}

@Composable
internal fun SearchComposable() {
    val vm = LocalSettingsViewModel.current
    val state by vm.settingsState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    val performSearch = {
        focus.clearFocus()
        if (searchQuery.isNotBlank()) vm.saveSearchHistory(SearchHistory.QUERY, "web:$searchQuery")
        view.context.openSearchIfQueryNotBlank(searchQuery, state.searchEngine)
    }
    val performVideoSearch = {
        focus.clearFocus()
        if (searchQuery.isNotBlank()) vm.saveSearchHistory(SearchHistory.QUERY, "video:$searchQuery")
        view.context.openVideoSearchIfQueryNotBlank(searchQuery, state.videoSearchEngine)
    }


    TextField(
        shape = TextFieldDefaults.roundedShape,
        colors = TextFieldDefaults.tonalColors(),
        value = searchQuery,
        onValueChange = {
            searchQuery = it
        },
        label = { Text(stringResource(R.string.query)) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions.Default.copy(
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { performSearch() }),
        trailingIcon = {
            ClearInput(searchQuery) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                searchQuery = ""
            }
        },
    )

    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchActionButton(label = stringResource(R.string.search)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            performSearch()
        }
        SearchActionButton(
            label = stringResource(videoSearchButtonLabel(state.videoSearchEngine)),
            primary = false,
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            performVideoSearch()
        }
    }
    SearchHistoryRow(SearchHistory.QUERY, state, vm)
}

@StringRes
private fun videoSearchButtonLabel(videoSearchEngine: VideoSearchEngine): Int =
    when (videoSearchEngine) {
        VideoSearchEngine.YOUTUBE -> R.string.search_on_youtube
        VideoSearchEngine.BILIBILI -> R.string.search_on_bilibili
    }

private fun Context.openSearchIfQueryNotBlank(
    searchQuery: String,
    searchEngine: SearchEngine,
) {
    if (searchQuery.isBlank()) return
    Timber.d("openSearchIfQueryNotBlank $searchEngine")
    this.openSearch(searchQuery, searchEngine)
}

private fun Context.openVideoSearchIfQueryNotBlank(
    searchQuery: String,
    videoSearchEngine: VideoSearchEngine,
) {
    if (searchQuery.isBlank()) return
    Timber.d("openVideoSearchIfQueryNotBlank $videoSearchEngine")
    this.searchOnVideoPlatform(searchQuery, videoSearchEngine)
}
