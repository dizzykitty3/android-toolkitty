package me.dizzykitty3.androidtoolkitty.ui.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.constrainHeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SearchHistory
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.datastore.UserSettings
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.Section
import me.dizzykitty3.androidtoolkitty.uicomponents.ShortcutRow
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnMarket
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openSearch
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openURL
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.searchOnVideoPlatform
import me.dizzykitty3.androidtoolkitty.utils.URLUtils

private const val EXTRA_HISTORY = "history"

@AndroidEntryPoint
class SearchHistoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val kind = SearchHistory.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_HISTORY) }
        if (kind == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            val vm: SettingsViewModel = hiltViewModel()
            val settings by vm.settingsState.collectAsStateWithLifecycle()
            BaseScreen(R.string.recent_search_history, settings.dynamicColor) {
                Section(kind.title()) {
                    val records = settings.searchHistory[kind].orEmpty()
                    if (records.isEmpty()) Text(stringResource(R.string.recent_search_empty))
                    records.forEach { record ->
                        ShortcutRow(historyLabel(kind, record)) {
                            openHistory(kind, record, settings, vm)
                        }
                    }
                }
            }
        }
    }
}

private fun SearchHistory.title(): Int = when (this) {
    SearchHistory.QUERY -> R.string.search
    SearchHistory.WEBPAGE -> R.string.webpage
    SearchHistory.PROFILE -> R.string.search_sites
    SearchHistory.APPS -> R.string.check_app_on_market
}

@Composable
private fun historyLabel(kind: SearchHistory, record: String): String = when (kind) {
    SearchHistory.QUERY -> record.substringAfter(':')
    SearchHistory.PROFILE -> {
        val platform = record.platform()
        val username = record.substringAfter(':')
        if (platform == null) username else "${stringResource(platform.platform)} · $username"
    }
    else -> record
}

private fun String.platform() =
    URLUtils.Platform.entries.firstOrNull { it.name == substringBefore(':') }

private fun Context.openHistory(kind: SearchHistory, record: String, settings: UserSettings, vm: SettingsViewModel) {
    vm.saveSearchHistory(kind, record)
    when (kind) {
        SearchHistory.QUERY -> {
            val query = record.substringAfter(':')
            when (val id = record.substringBefore(':')) {
                "video" -> searchOnVideoPlatform(query, settings.videoSearchEngine)
                "web" -> openSearch(query, settings.searchEngine)
                else -> {
                    val target = settings.targets.firstOrNull { it.id == id }
                    if (target != null) target.search(this, query)
                    else android.widget.Toast.makeText(this, R.string.engine_missing, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
        SearchHistory.WEBPAGE -> openURL(record)
        SearchHistory.PROFILE -> record.platform()?.let { openURL(toProfileFullURL(it, record.substringAfter(':'))) }
        SearchHistory.APPS -> checkOnMarket(record, settings.useGooglePlay)
    }
}

@Composable
internal fun SearchHistoryRow(kind: SearchHistory, settings: UserSettings, vm: SettingsViewModel) {
    val records = settings.searchHistory[kind].orEmpty()
    if (records.isEmpty()) return
    val context = LocalContext.current
    val moreDescription = stringResource(R.string.recent_search_more)
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val spacing = 8.dp.roundToPx()
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val visible = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var used = 0
        for ((index, record) in records.withIndex()) {
            val chip = subcompose(index) {
                HistoryPill(historyLabel(kind, record)) {
                    context.openHistory(kind, record, settings, vm)
                }
            }.single().measure(childConstraints)
            val gap = if (visible.isEmpty()) 0 else spacing
            if (chip.width + gap > constraints.maxWidth - used) break
            visible.add(chip)
            used += chip.width + gap
        }
        if (visible.size < records.size) {
            val more = subcompose("more") {
                HistoryPill("...", Modifier.semantics { contentDescription = moreDescription }) {
                    context.startActivity(Intent(context, SearchHistoryActivity::class.java).putExtra(EXTRA_HISTORY, kind.name))
                }
            }.single().measure(childConstraints)
            while (visible.isNotEmpty() && more.width + spacing > constraints.maxWidth - used) {
                used -= visible.removeAt(visible.lastIndex).width
                if (visible.isNotEmpty()) used -= spacing
            }
            visible.add(more)
        }
        val height = constraints.constrainHeight(visible.maxOf { it.height })
        layout(constraints.maxWidth, height) {
            var x = 0
            visible.forEach { chip ->
                chip.placeRelative(x, (height - chip.height) / 2)
                x += chip.width + spacing
            }
        }
    }
}

@Composable
private fun HistoryPill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    SuggestionChip(
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        shape = CircleShape,
    )
}
