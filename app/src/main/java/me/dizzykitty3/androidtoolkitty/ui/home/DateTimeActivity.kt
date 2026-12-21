package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import java.time.ZoneId
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.Section
import me.dizzykitty3.androidtoolkitty.uicomponents.SectionSpacePadding
import me.dizzykitty3.androidtoolkitty.uicomponents.YearProgressIndicator
import me.dizzykitty3.androidtoolkitty.utils.DateUtils
import me.dizzykitty3.androidtoolkitty.utils.DateUtils.toProgress
import me.dizzykitty3.androidtoolkitty.utils.TimeField
import me.dizzykitty3.androidtoolkitty.utils.TimestampConverter

@AndroidEntryPoint
class DateTimeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()
            BaseScreen(title = R.string.date_time_tools, dynamicColor = state.dynamicColor) {
                Section(R.string.year_progress) {
                    val progress = DateUtils.yearProgress
                    YearProgressIndicator(progress)
                    Text(progress.toProgress(stringResource(R.string.happy_new_year)))
                }
                SectionSpacePadding()
                Section(R.string.unix_timestamp) {
                    TimestampFields()
                }
            }
        }
    }
}

@Composable
private fun TimestampFields() {
    val zone = ZoneId.systemDefault()
    var source by rememberSaveable { mutableStateOf(TimeField.UNIX) }
    var input by rememberSaveable { mutableStateOf(DateUtils.unixTimestampInSeconds) }
    val values = remember(source, input, zone) { TimestampConverter.convert(source, input, zone) }

    val examples = remember(zone) {
        requireNotNull(TimestampConverter.convert(TimeField.UNIX, "1704067200", zone))
    }
    TimeField.entries.forEach { field ->
        val label = when (field) {
            TimeField.UNIX -> stringResource(R.string.unix_seconds)
            TimeField.UTC -> stringResource(R.string.utc_time)
            TimeField.ZONED -> stringResource(R.string.zoned_time, zone.id)
        }
        val hint = examples.getValue(field)
        val invalid = source == field && values == null && input.isNotEmpty()
        TextField(
            value = if (source == field) input else values?.get(field).orEmpty(),
            onValueChange = {
                source = field
                input = it
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            shape = TextFieldDefaults.roundedShape,
            colors = TextFieldDefaults.tonalColors(),
            label = { Text(label) },
            placeholder = { Text(hint) },
            isError = invalid,
            supportingText = if (invalid) {
                { Text(stringResource(R.string.invalid_time_example, hint)) }
            } else null,
            singleLine = true,
        )
    }
    FilledTonalButton(
        modifier = Modifier.padding(top = 8.dp),
        shapes = ButtonDefaults.shapes(),
        onClick = {
            source = TimeField.UNIX
            input = DateUtils.unixTimestampInSeconds
        },
    ) { Text(stringResource(R.string.use_current_time)) }
}
