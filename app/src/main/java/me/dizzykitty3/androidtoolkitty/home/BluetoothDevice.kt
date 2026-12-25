package me.dizzykitty3.androidtoolkitty.home

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import me.dizzykitty3.androidtoolkitty.BT
import me.dizzykitty3.androidtoolkitty.BT_ADMIN
import me.dizzykitty3.androidtoolkitty.BT_CONNECT
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.S_ENABLE_BLUETOOTH
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseCard
import me.dizzykitty3.androidtoolkitty.uicomponents.CustomIconPopup
import me.dizzykitty3.androidtoolkitty.uicomponents.RowDivider
import me.dizzykitty3.androidtoolkitty.uicomponents.ScrollableText
import me.dizzykitty3.androidtoolkitty.uicomponents.SpacerPadding
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openAppDetailSettings
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openSystemShortcut
import me.dizzykitty3.androidtoolkitty.utils.SnackbarUtils.showSnackbar
import me.dizzykitty3.androidtoolkitty.utils.bluetoothAdapter

private const val MANUAL_PERMISSION_HINT_THRESHOLD = 2

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun BluetoothDevice() {
    BaseCard(title = R.string.bluetooth_devices, icon = Icons.Outlined.Bluetooth) {
        val view = LocalView.current
        val haptic = LocalHapticFeedback.current
        var showResult by remember { mutableStateOf(false) }
        var bluetoothAdapter by remember { mutableStateOf<BluetoothAdapter?>(null) }
        var pairedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
        val btPermissionState = rememberPermissionState(BT_CONNECT)
        val legacyBTPermissionState = rememberMultiplePermissionsState(listOf(BT, BT_ADMIN))
        var clickCount by remember { mutableIntStateOf(0) }

        if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && btPermissionState.status.isGranted) || (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && legacyBTPermissionState.allPermissionsGranted)) {
            FilledTonalButton(onClick = {
                // Get system service
                val adapter = view.context.bluetoothAdapter()
                if (adapter == null) {
                    view.showSnackbar(R.string.no_bluetooth_adapter_available)
                    return@FilledTonalButton
                }
                bluetoothAdapter = adapter

                // Show current device name, paired devices' name and MAC address
                if (adapter.isEnabled) {
                    pairedDevices = adapter.bondedDevices.sortedBy { it.name }
                    showResult = true
                    return@FilledTonalButton
                }

                // When Bluetooth is OFF
                view.context.openSystemShortcut(S_ENABLE_BLUETOOTH)
            }) {
                Icon(
                    imageVector = Icons.Outlined.BluetoothConnected,
                    contentDescription = stringResource(R.string.show_paired_devices),
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                SpacerPadding()
                Text(stringResource(if (showResult) R.string.refresh else R.string.show_paired_devices))
            }
        } else {
            Column {
                Text(stringResource(R.string.bluetooth_connect))
                SpacerPadding()
                Button(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    clickCount++
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        btPermissionState.launchPermissionRequest()
                    } else {
                        legacyBTPermissionState.launchMultiplePermissionRequest()
                    }
                }) {
                    Text(stringResource(R.string.request_permission))
                }

                if (clickCount >= MANUAL_PERMISSION_HINT_THRESHOLD) {
                    RowDivider()
                    ManuallyGrant()
                }
            }
        }

        if (showResult) {
            Text(stringResource(R.string.current_device))
            ScrollableText("${bluetoothAdapter?.name}\n")

            if (pairedDevices.isEmpty()) {
                Text(stringResource(R.string.no_paired_devices))
            } else {
                Text(stringResource(R.string.paired_devices))

                pairedDevices.forEach { device ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScrollableText(device.name ?: stringResource(R.string.unknown_device))
                        SpacerPadding()
                        CustomIconPopup(device.type.toTypeName(), device.address)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManuallyGrant() {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    Text(stringResource(R.string.missed_sys_popup))
    SpacerPadding()
    TextButton({
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        view.context.openAppDetailSettings()
    }) {
        Text(
            stringResource(R.string.go_to_settings),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * @see android.bluetooth.BluetoothDevice.DEVICE_TYPE_CLASSIC
 */
internal fun Int.toTypeName(): String = when (this) {
    BluetoothDevice.DEVICE_TYPE_CLASSIC -> "BT"
    BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
    BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual"
    else -> "Unknown"
}
