package me.dizzykitty3.androidtoolkitty.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.*
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnMarket
import me.dizzykitty3.androidtoolkitty.utils.SnackbarUtils.showSnackbar
import org.xmlpull.v1.XmlPullParser
import java.text.DateFormat
import java.util.Date

@AndroidEntryPoint
class AppDetailsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME) ?: return finish()
        enableEdgeToEdge()
        setContent {
            val vm: SettingsViewModel = hiltViewModel()
            val settings by vm.settingsState.collectAsStateWithLifecycle()
            val details by produceState<AppDetailsState?>(null, target) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    value = withContext(Dispatchers.IO) { loadDetails(target) }
                }
            }
            BaseScreen(title = R.string.apps_details_title, dynamicColor = settings.dynamicColor) {
                val state = details
                when {
                    state == null -> AppLoadingIndicator()
                    state.app == null -> Section { Text(stringResource(R.string.apps_details_unavailable)) }
                    else -> AppDetails(state.app, state.usesStorage, settings.useGooglePlay, state.launchIntent)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadDetails(target: String): AppDetailsState {
        val usesStorage = Build.VERSION.SDK_INT >= 26 && hasUsageAccess()
        return try {
            val app = installedApp(packageManager.getPackageInfo(target, 0), usesStorage)
            AppDetailsState(app, usesStorage, packageManager.getLaunchIntentForPackage(target))
        } catch (_: PackageManager.NameNotFoundException) {
            AppDetailsState(null, usesStorage, null)
        }
    }
}

private data class AppDetailsState(val app: InstalledApp?, val usesStorage: Boolean, val launchIntent: Intent?)

private fun Context.readCompileSdk(info: ApplicationInfo): Int? {
    if (Build.VERSION.SDK_INT >= 31) {
        info.compileSdkVersion.takeIf { it > 0 }?.let { return it }
    }
    return runCatching {
        packageManager.getResourcesForApplication(info).assets
            .openXmlResourceParser("AndroidManifest.xml").use { manifest ->
                while (manifest.next() != XmlPullParser.END_DOCUMENT) {
                    if (manifest.eventType == XmlPullParser.START_TAG && manifest.name == "manifest") {
                        val sdk = manifest.getAttributeIntValue(
                            "http://schemas.android.com/apk/res/android", "compileSdkVersion", 0,
                        )
                        return@runCatching sdk.takeIf { it > 0 }
                            ?: manifest.getAttributeIntValue(null, "platformBuildVersionCode", 0)
                                .takeIf { it > 0 }
                    }
                }
                null
            }
    }.getOrNull()
}

@Composable
private fun AppDetails(app: InstalledApp, usesStorage: Boolean, useGooglePlay: Boolean, launchIntent: Intent?) {
    val context = LocalContext.current
    val view = LocalView.current
    val unknown = stringResource(R.string.apps_unavailable)
    val compileSdk by produceState<Int?>(null, app.packageName, app.updated) {
        value = withContext(Dispatchers.IO) { context.readCompileSdk(app.info) }
    }
    val size = app.sizeBytes?.let { Formatter.formatFileSize(context, it) } ?: unknown
    fun date(time: Long): String =
        if (time > 0) DateFormat.getDateTimeInstance().format(Date(time)) else unknown

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(app)
                Text(
                    app.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
            }
            SelectionContainer {
                Text(
                    app.packageName,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    softWrap = true,
                )
            }
            SpacerPadding()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(shapes = ButtonDefaults.shapes(), onClick = {
                    context.getSystemService<ClipboardManager>()?.let { clipboard ->
                        clipboard.setPrimaryClip(ClipData.newPlainText("Package name", app.packageName))
                        view.showSnackbar(R.string.apps_package_copied)
                    }
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.apps_copy_package))
                }
                FilledTonalButton(
                    shapes = ButtonDefaults.shapes(),
                    enabled = launchIntent != null,
                    onClick = {
                        try {
                            launchIntent?.let { context.startActivity(it) }
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, R.string.apps_launch_unavailable, Toast.LENGTH_SHORT).show()
                        } catch (_: SecurityException) {
                            Toast.makeText(context, R.string.apps_launch_unavailable, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(stringResource(R.string.apps_launch))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Icon(Icons.Outlined.ArrowOutward, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                }
            }
        }
        Section {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.apps_version, app.version.ifBlank { unknown }, app.versionCode))
                    Text(stringResource(R.string.apps_target_sdk, app.info.targetSdkVersion))
                    Text(stringResource(R.string.apps_compile_sdk, compileSdk?.toString() ?: unknown))
                }
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.apps_installed, date(app.installed)))
                    Text(stringResource(R.string.apps_updated, date(app.updated)))
                }
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(if (usesStorage) R.string.apps_storage_size else R.string.apps_apk_size, size))
                    Text(
                        stringResource(if (usesStorage) R.string.apps_storage_size_note else R.string.apps_size_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", app.packageName, null)))
                    } catch (_: android.content.ActivityNotFoundException) {
                        Toast.makeText(context, R.string.apps_details_unavailable, Toast.LENGTH_SHORT).show()
                    }
                },
            ) {
                Text(stringResource(R.string.apps_system_details))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Icon(Icons.Outlined.ArrowOutward, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            }
            FilledTonalButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {
                    context.checkOnMarket(app.packageName, isGooglePlay = useGooglePlay)
                },
            ) {
                Text(stringResource(
                    if (useGooglePlay) R.string.open_on_google_play else R.string.open_on_other_markets
                ))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Icon(Icons.Outlined.ArrowOutward, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            }
        }
    }
}
