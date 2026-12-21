package me.dizzykitty3.androidtoolkitty.ui.settings

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.Section

@AndroidEntryPoint
class AddSearchEngineActivity : ComponentActivity() {
    companion object {
        const val NAME = "name"
        const val URL = "url"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()
            var name by rememberSaveable { mutableStateOf("") }
            var url by rememberSaveable { mutableStateOf("") }
            var discarding by rememberSaveable { mutableStateOf(false) }
            val cancel: () -> Unit = {
                if (name.isEmpty() && url.isEmpty()) finish() else discarding = true
            }
            BackHandler(onBack = cancel)
            BaseScreen(title = R.string.add_engine, dynamicColor = state.dynamicColor, onBack = cancel) {
                Section {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = TextFieldDefaults.roundedShape,
                            colors = TextFieldDefaults.tonalColors(),
                            label = { Text(stringResource(R.string.engine_name)) },
                            singleLine = true,
                        )
                        TextField(
                            value = url,
                            onValueChange = { url = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = TextFieldDefaults.roundedShape,
                            colors = TextFieldDefaults.tonalColors(),
                            label = { Text(stringResource(R.string.engine_url)) },
                            supportingText = { Text(stringResource(R.string.engine_hint)) },
                            singleLine = true,
                        )
                        Button(
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = name.isNotBlank() && url.isNotBlank(),
                            onClick = {
                                setResult(RESULT_OK, Intent().putExtra(NAME, name).putExtra(URL, url))
                                finish()
                            },
                        ) { Text(stringResource(R.string.save)) }
                    }
                }
                if (discarding) {
                    ConfirmEngineAction(
                        title = stringResource(R.string.discard_engine),
                        action = stringResource(R.string.discard_engine_action),
                        onCancel = { discarding = false },
                        onConfirm = { finish() },
                    )
                }
            }
        }
    }
}
