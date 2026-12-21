package me.dizzykitty3.androidtoolkitty.ui.home

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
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
import android.os.Process
import androidx.annotation.RequiresApi
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.uicomponents.*
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnMarket
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.text.Collator
import java.text.DateFormat
import java.util.Date

private data class InstalledApp(
    val name: String,
    val info: ApplicationInfo,
    val version: String,
    val versionCode: Long,
    val installed: Long,
    val updated: Long,
    val sizeBytes: Long?,
) {
    val packageName: String get() = info.packageName
    val system: Boolean get() =
        info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
}

private enum class AppSort(val label: Int) {
    NAME(R.string.apps_sort_name),
    PACKAGE_NAME(R.string.apps_sort_package_name),
    NEWEST(R.string.apps_sort_newest),
    OLDEST(R.string.apps_sort_oldest),
    SIZE(R.string.apps_sort_size),
    TARGET_SDK_LOW(R.string.apps_sort_target_sdk_low);

    fun label(usesStorage: Boolean): Int =
        if (this == SIZE && usesStorage) R.string.apps_sort_storage_size else label
}

private fun ApplicationInfo.apkSize(): Long? = runCatching {
    val files = (listOfNotNull(sourceDir) + splitSourceDirs.orEmpty()).distinct().map(::File)
    if (files.isEmpty() || files.any { !it.isFile || !it.canRead() }) null
    else files.sumOf { it.length() }
}.getOrNull()

@Suppress("DEPRECATION")
private suspend fun Context.readInstalledApps(useStorage: Boolean): List<InstalledApp> {
    val packageManager = packageManager
    val coroutineContext = currentCoroutineContext()
    val packages = if (Build.VERSION.SDK_INT >= 33) {
        packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
    } else packageManager.getInstalledPackages(0)
    val collator = Collator.getInstance()
    return packages.mapNotNull { pkg ->
        coroutineContext.ensureActive()
        val info = pkg.applicationInfo ?: return@mapNotNull null
        InstalledApp(
            name = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(pkg.packageName),
            info = info,
            version = pkg.versionName.orEmpty(),
            versionCode = if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong(),
            installed = pkg.firstInstallTime,
            updated = pkg.lastUpdateTime,
            sizeBytes = if (useStorage && Build.VERSION.SDK_INT >= 26) {
                queryAppStorage(info)
            } else {
                info.apkSize()
            },
        )
    }.sortedWith { a, b ->
        val comparison = collator.compare(a.name, b.name)
        if (comparison == 0) a.packageName.compareTo(b.packageName) else comparison
    }
}

@RequiresApi(26)
private fun Context.queryAppStorage(info: ApplicationInfo): Long? = runCatching {
    val stats = getSystemService<StorageStatsManager>()?.queryStatsForPackage(
        info.storageUuid, info.packageName, Process.myUserHandle(),
    ) ?: return null
    stats.appBytes + stats.dataBytes
}.getOrNull()

@Suppress("DEPRECATION")
private fun Context.hasUsageAccess(): Boolean {
    val appOps = getSystemService<AppOpsManager>() ?: return false
    return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) ==
        AppOpsManager.MODE_ALLOWED
}

private data class AppInventory(val apps: List<InstalledApp>, val usesStorage: Boolean)

@AndroidEntryPoint
class AppsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SettingsViewModel = hiltViewModel()
            val settings by vm.settingsState.collectAsStateWithLifecycle()
            BaseScaffold(dynamicColor = settings.dynamicColor) { InstalledAppsScreen(vm) }
        }
    }
}

@Composable
private fun InstalledAppsScreen(vm: SettingsViewModel) {
    val savedSettings by vm.persistedSettings.collectAsStateWithLifecycle(initialValue = null)
    val preferences = savedSettings
    if (preferences == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { AppLoadingIndicator() }
        return
    }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var inventory by remember { mutableStateOf<AppInventory?>(null) }
    val apps = inventory?.apps
    val usesStorage = inventory?.usesStorage == true
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val filter = preferences.appsFilter
    val sort = AppSort.entries.firstOrNull { it.name == preferences.appsSort } ?: AppSort.NAME
    val filterLabels = listOf(R.string.apps_all, R.string.apps_user, R.string.apps_system)
    var filterMenuOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(sort, filter, query) { listState.scrollToItem(0) }
    var selectedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(lifecycle, reload) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val useStorage = withContext(Dispatchers.IO) {
                Build.VERSION.SDK_INT >= 26 && context.hasUsageAccess()
            }
            if (inventory?.usesStorage != useStorage || failed) {
                inventory = null
                failed = false
            }
            val result = withContext(Dispatchers.IO) {
                runCatching { AppInventory(context.readInstalledApps(useStorage), useStorage) }
                    .also { currentCoroutineContext().ensureActive() }
            }
            failed = result.isFailure
            result.onSuccess { inventory = it }
        }
    }
    val visible = remember(apps, query, filter, sort) {
        val filtered = apps.orEmpty().filter {
            (filter == 0 || it.system == (filter == 2)) &&
                (it.name.contains(query, true) || it.packageName.contains(query, true))
        }
        when (sort) {
            AppSort.NAME -> filtered
            AppSort.PACKAGE_NAME -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.packageName })
            AppSort.NEWEST -> filtered.sortedByDescending { it.installed }
            AppSort.OLDEST -> filtered.sortedBy { if (it.installed > 0) it.installed else Long.MAX_VALUE }
            AppSort.SIZE -> filtered.sortedByDescending { it.sizeBytes ?: -1L }
            AppSort.TARGET_SDK_LOW -> filtered.sortedBy { it.info.targetSdkVersion }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = dimensionResource(R.dimen.padding_screen))) {
        TopPadding()
        TopBar(stringResource(R.string.apps_title)) {
            Box {
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { filterMenuOpen = true }) {
                    Text(stringResource(filterLabels[filter]))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Icon(
                        Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                }
                DropdownMenu(expanded = filterMenuOpen, onDismissRequest = { filterMenuOpen = false }) {
                    filterLabels.forEachIndexed { index, label ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            trailingIcon = {
                                if (filter == index) Icon(Icons.Outlined.Check, contentDescription = null)
                            },
                            onClick = {
                                vm.setAppsFilter(index)
                                filterMenuOpen = false
                            },
                        )
                    }
                }
            }
            Box {
                IconButton(shapes = IconButtonDefaults.shapes(), onClick = { sortMenuOpen = true }) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = stringResource(R.string.apps_sort_by, stringResource(sort.label(usesStorage))),
                    )
                }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    AppSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.label(usesStorage))) },
                            trailingIcon = {
                                if (sort == option) Icon(Icons.Outlined.Check, contentDescription = null)
                            },
                            onClick = {
                                vm.setAppsSort(option.name)
                                sortMenuOpen = false
                            },
                        )
                    }
                }
            }
        }
        TextField(
            shape = TextFieldDefaults.roundedShape,
            colors = TextFieldDefaults.tonalColors(),
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.apps_search)) },
            singleLine = true,
            trailingIcon = { ClearInput(query) { query = "" } },
        )
        SpacerPadding()
        if (Build.VERSION.SDK_INT >= 26 && inventory != null && !usesStorage && !preferences.appsStorageTipDismissed) {
            UsageAccessTip(onDismiss = vm::dismissAppsStorageTip)
            SpacerPadding()
        }
        LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (failed) item {
                Text(stringResource(R.string.apps_load_failed))
                FilledTonalButton(onClick = { reload++ }) { Text(stringResource(R.string.apps_retry)) }
            }
            if (apps == null && !failed) item {
                Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    AppLoadingIndicator()
                }
            }
            if (apps != null && visible.isEmpty()) item { Text(stringResource(R.string.apps_empty)) }
            items(visible, key = { it.packageName }) { app ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceBright) {
                    Row(
                        Modifier.fillMaxWidth().clickable { selectedPackage = app.packageName }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIcon(app)
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    app.name,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    app.version.ifBlank { app.versionCode.toString() },
                                    modifier = Modifier.widthIn(max = 144.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                            appSortDetail(app, sort)?.let { detail ->
                                Text(detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            item { BottomPadding() }
        }
    }
    apps?.firstOrNull { it.packageName == selectedPackage }?.let { app ->
        AppDetails(app, usesStorage, useGooglePlay = preferences.useGooglePlay) { selectedPackage = null }
    }
}

@Composable
private fun UsageAccessTip(onDismiss: () -> Unit) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.apps_storage_tip))
                TextButton(onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.apps_usage_settings_unavailable, Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.apps_usage_settings)) }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.apps_dismiss_storage_tip))
            }
        }
    }
}

@Composable
private fun appSortDetail(app: InstalledApp, sort: AppSort): String? {
    val detail = when (sort) {
        AppSort.NAME, AppSort.PACKAGE_NAME -> return null
        AppSort.NEWEST, AppSort.OLDEST -> {
            if (app.installed > 0) {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(app.installed))
            } else null
        }
        AppSort.SIZE -> app.sizeBytes?.let { Formatter.formatFileSize(LocalContext.current, it) }
        AppSort.TARGET_SDK_LOW -> stringResource(R.string.apps_list_target_sdk, app.info.targetSdkVersion)
    }
    return detail ?: stringResource(R.string.apps_unavailable)
}

@Composable
private fun AppIcon(app: InstalledApp) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, app.packageName, app.updated) {
        value = withContext(Dispatchers.IO) {
            runCatching { app.info.loadIcon(context.packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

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
private fun AppDetails(app: InstalledApp, usesStorage: Boolean, useGooglePlay: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val unknown = stringResource(R.string.apps_unavailable)
    val compileSdk by produceState<Int?>(null, app.packageName, app.updated) {
        value = withContext(Dispatchers.IO) { context.readCompileSdk(app.info) }
    }
    val size = app.sizeBytes?.let { Formatter.formatFileSize(context, it) } ?: unknown
    fun date(time: Long): String =
        if (time > 0) DateFormat.getDateTimeInstance().format(Date(time)) else unknown

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(app)
                Text(
                    app.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SelectionContainer {
                        Text(
                            app.packageName,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyMedium,
                            softWrap = true,
                        )
                    }
                    TextButton(onClick = {
                        context.getSystemService<ClipboardManager>()?.setPrimaryClip(
                            ClipData.newPlainText("Package name", app.packageName)
                        )
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.apps_copy_package))
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 16.dp),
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
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
    )
}
