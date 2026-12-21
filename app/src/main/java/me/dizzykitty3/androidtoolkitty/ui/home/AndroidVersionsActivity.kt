package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.SectionSpacePadding
import me.dizzykitty3.androidtoolkitty.uicomponents.Section

@AndroidEntryPoint
class AndroidVersionsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            BaseScreen(
                title = R.string.android_versions,
                dynamicColor = state.dynamicColor
            ) {
                Section(title = R.string.latest_version) {
                    LatestVersion()
                }
                SectionSpacePadding()
                Section(title = R.string.older_releases) {
                    OlderReleases()
                }
            }
        }
    }
}

@Composable
private fun LatestVersion() {
    VersionRow(androidVersions.first())
}

@Composable
private fun OlderReleases() {
    androidVersions.drop(1).forEach { version -> VersionRow(version) }
    Text(
        text = "...",
        modifier = Modifier.padding(horizontal = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun VersionRow(version: AndroidVersion) {
    val current = Build.VERSION.SDK_INT == version.api
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (current) colors.primaryContainer else colors.surfaceBright,
        contentColor = if (current) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = with(LocalDensity.current) { 6.sp.toDp() }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Android ${version.name}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "API ${version.api} · ${version.codename}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (current) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }
            if (current) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

internal data class AndroidVersion(
    val api: Int,
    val name: String,
    val codename: String,
)

internal val androidVersions = listOf(
    AndroidVersion(37, "17", "CinnamonBun"),
    AndroidVersion(36, "16", "Baklava"),
    AndroidVersion(35, "15", "VanillaIceCream"),
    AndroidVersion(34, "14", "UpsideDownCake"),
    AndroidVersion(33, "13", "Tiramisu"),
    AndroidVersion(32, "12L", "Sv2"),
    AndroidVersion(31, "12", "S"),
    AndroidVersion(30, "11", "R"),
    AndroidVersion(29, "10", "Q"),
    AndroidVersion(28, "9", "Pie"),
    AndroidVersion(27, "8.1", "Oreo"),
    AndroidVersion(26, "8", "Oreo"),
    AndroidVersion(25, "7.1.1", "Nougat"),
    AndroidVersion(24, "7", "Nougat"),
    AndroidVersion(23, "6", "Marshmallow"),
    AndroidVersion(22, "5.1", "Lollipop"),
    AndroidVersion(21, "5", "Lollipop"),
    AndroidVersion(20, "4.4W", "KitKat Wear"),
    AndroidVersion(19, "4.4", "KitKat"),
    AndroidVersion(18, "4.3", "Jelly Bean"),
    AndroidVersion(17, "4.2", "Jelly Bean"),
    AndroidVersion(16, "4.1", "Jelly Bean"),
    AndroidVersion(15, "4.0.3", "IceCreamSandwich"),
    AndroidVersion(14, "4.0", "IceCreamSandwich"),
    AndroidVersion(13, "3.2", "Honeycomb"),
    AndroidVersion(12, "3.1", "Honeycomb"),
    AndroidVersion(11, "3.0", "Honeycomb"),
    AndroidVersion(10, "2.3.3", "Gingerbread"),
    AndroidVersion(9, "2.3", "Gingerbread"),
    AndroidVersion(8, "2.2", "Froyo"),
    AndroidVersion(7, "2.1", "Eclair"),
)
