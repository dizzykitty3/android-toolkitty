package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.SectionSpacePadding
import me.dizzykitty3.androidtoolkitty.uicomponents.Section
import me.dizzykitty3.androidtoolkitty.utils.StringUtils

@AndroidEntryPoint
class FontWeightTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            BaseScreen(
                title = R.string.font_test,
                dynamicColor = state.dynamicColor
            ) {
                Section(R.string.font_weight_test) { FontWeightTest() }
                SectionSpacePadding()
                Section(R.string.font_family_test) { FontFamilyTest() }
            }
        }
    }
}

private val weightLabels = listOf(
    R.string.w1, R.string.w2, R.string.w3,
    R.string.w4, R.string.w5, R.string.w6,
    R.string.w7, R.string.w8, R.string.w9,
)

@Composable
private fun FontWeightTest() {
    val labels = weightLabels.map { stringResource(it) }
    val labelStyle = MaterialTheme.typography.labelMedium
    val sampleStyle = MaterialTheme.typography.headlineSmall
    val measurer = rememberTextMeasurer(cacheSize = labels.size)
    val widthPx = labels.maxOf { measurer.measure(it, style = labelStyle).size.width }
    val columnWidth = with(LocalDensity.current) { widthPx.toDp() }
    val showCJK = StringUtils.sysLangCJK

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val weight = FontWeight((index + 1) * 100)
            Column(
                modifier = Modifier.width(columnWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(weight.weight.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = weight)
                Text(label, style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.a), style = sampleStyle, fontWeight = weight)
                if (showCJK) {
                    Text(stringResource(R.string.c_que), style = sampleStyle, fontWeight = weight)
                    Text(stringResource(R.string.j_ki), style = sampleStyle, fontWeight = weight)
                }
            }
        }
    }
}

@Composable
private fun FontFamilyTest() {
    val showCJK = StringUtils.sysLangCJK
    Column(Modifier.fillMaxWidth()) {
        Text(
            "SansSerif SansSerif SansSerif SansSerif SansSerif SansSerif SansSerif SansSerif",
            fontFamily = FontFamily.SansSerif,
            overflow = TextOverflow.Clip,
            maxLines = 1
        )
        Text(
            "Serif Serif Serif Serif Serif Serif Serif Serif Serif Serif Serif Serif Serif",
            fontFamily = FontFamily.Serif,
            overflow = TextOverflow.Clip,
            maxLines = 1
        )
        Text(
            "Cursive Cursive Cursive Cursive Cursive Cursive Cursive Cursive Cursive Cursive",
            fontFamily = FontFamily.Cursive,
            overflow = TextOverflow.Clip,
            maxLines = 1
        )
        Text(
            "Monospace Monospace Monospace Monospace Monospace Monospace Monospace Monospace",
            fontFamily = FontFamily.Monospace,
            overflow = TextOverflow.Clip,
            maxLines = 1
        )
    }
    if (showCJK) {
        Column(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Row {
                Text(
                    stringResource(R.string.j_sentence),
                    fontFamily = FontFamily.SansSerif
                )
                Text(" (SansSerif)")
            }
            Row {
                Text(
                    stringResource(R.string.j_sentence),
                    fontFamily = FontFamily.Serif
                )
                Text(" (Serif)")
            }
        }
    }
}
