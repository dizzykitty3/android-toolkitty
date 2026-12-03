package me.dizzykitty3.androidtoolkitty.uicomponents

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
fun ExpressiveChoiceGroup(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    descriptions: List<String> = labels,
) {
    ButtonGroup(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        labels.forEachIndexed { index, label ->
            customItem(
                buttonGroupContent = {
                    val interaction = remember { MutableInteractionSource() }
                    ToggleButton(
                        checked = selectedIndex == index,
                        onCheckedChange = { onSelect(index) },
                        modifier = Modifier.weight(1f).animateWidth(interaction).semantics {
                            role = Role.RadioButton
                            selected = selectedIndex == index
                            contentDescription = descriptions[index]
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        interactionSource = interaction,
                    ) { Text(label) }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        modifier = Modifier.semantics {
                            role = Role.RadioButton
                            selected = selectedIndex == index
                            contentDescription = descriptions[index]
                        },
                        onClick = {
                            onSelect(index)
                            menuState.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLoadingIndicator() {
    val resolver = LocalContext.current.contentResolver
    var animationsEnabled by remember(resolver) {
        mutableStateOf(Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f)
    }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                animationsEnabled = Settings.Global.getFloat(
                    resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
                ) != 0f
            }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    if (animationsEnabled) {
        LoadingIndicator()
    } else {
        LoadingIndicator(
            progress = { 0f },
            modifier = Modifier.clearAndSetSemantics {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        )
    }
}
