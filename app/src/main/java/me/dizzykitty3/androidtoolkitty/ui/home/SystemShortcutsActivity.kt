package me.dizzykitty3.androidtoolkitty.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.S_ABOUT_PHONE
import me.dizzykitty3.androidtoolkitty.datastore.SettingsViewModel
import me.dizzykitty3.androidtoolkitty.home.SystemShortcut
import me.dizzykitty3.androidtoolkitty.home.SystemShortcutCategory
import me.dizzykitty3.androidtoolkitty.home.availableSystemShortcuts
import me.dizzykitty3.androidtoolkitty.uicomponents.SpacerPadding
import me.dizzykitty3.androidtoolkitty.uicomponents.SettingsActionButton
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseScreen
import me.dizzykitty3.androidtoolkitty.uicomponents.SectionSpacePadding
import me.dizzykitty3.androidtoolkitty.uicomponents.Section
import me.dizzykitty3.androidtoolkitty.uicomponents.SystemShortcutButton
import me.dizzykitty3.androidtoolkitty.uicomponents.SystemShortcutButtons
import me.dizzykitty3.androidtoolkitty.utils.DateUtils
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openScreen
import me.dizzykitty3.androidtoolkitty.utils.StringUtils

@AndroidEntryPoint
class SystemShortcutsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.settingsState.collectAsStateWithLifecycle()

            BaseScreen(
                title = R.string.system_shortcuts,
                dynamicColor = state.dynamicColor,
                actions = {
                    SettingsActionButton {
                        openScreen(SystemShortcutsCustomizeActivity::class.java)
                    }
                },
            ) {
                SystemShortcutsComposable()
            }
        }
    }
}

@Composable
private fun SystemShortcutsComposable() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val shortcuts = availableSystemShortcuts().filterNot { it.shortcutType == S_ABOUT_PHONE }

    Section(R.string.device_info) {
        DeviceInfoRow(R.string.manufacturer, StringUtils.manufacturer)
        DeviceInfoRow(R.string.model, StringUtils.model)
        DeviceInfoRow(R.string.device, StringUtils.device)
        DeviceInfoRow(R.string.os_version, StringUtils.osVersion) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            context.openScreen(AndroidVersionsActivity::class.java)
        }
        DeviceInfoRow(R.string.locale, StringUtils.sysLocale)
        DeviceInfoRow(R.string.time_zone, DateUtils.sysTimeZone)
        SpacerPadding()
        Box(Modifier.padding(horizontal = 12.dp)) {
            SystemShortcutButton(S_ABOUT_PHONE, R.string.about_phone)
        }
    }
    SystemShortcutCategory.entries.forEach { category ->
        val group = shortcuts.filter { it.category == category }
        if (group.isNotEmpty()) {
            SectionSpacePadding()
            SystemShortcutsGroup(category.title, group)
        }
    }
}

@Composable
private fun SystemShortcutsGroup(
    @StringRes title: Int,
    shortcuts: List<SystemShortcut>,
) {
    Section(title) {
        SystemShortcutButtons(shortcuts)
    }
}

@Composable
private fun DeviceInfoRow(@StringRes label: Int, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 12.dp, vertical = with(LocalDensity.current) { 6.sp.toDp() }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.padding(start = 12.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
