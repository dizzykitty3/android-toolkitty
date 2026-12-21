package me.dizzykitty3.androidtoolkitty.uicomponents

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.theme.AppTheme

@Composable
fun BaseScreen(
    @StringRes title: Int,
    dynamicColor: Boolean,
    actions: @Composable () -> Unit = {},
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    BaseScaffold(dynamicColor = dynamicColor) {
        Screen(screenTitle = stringResource(title), actions = actions, onBack = onBack, content = content)
    }
}

@Composable
fun BaseScaffold(
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    AppTheme(dynamicColor = dynamicColor) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) { innerPadding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                    )
            ) {
                content()
            }
        }
    }
}

@Composable
fun Screen(
    @StringRes screenTitle: Int, navController: NavHostController, content: @Composable () -> Unit
) = Screen(stringResource(screenTitle), navController, content)

@Composable
fun Screen(
    screenTitle: String = "", navController: NavHostController, content: @Composable () -> Unit
) {
    val screenPadding = dimensionResource(R.dimen.padding_screen)
    val maxWidth = dimensionResource(R.dimen.single_column_max_width)

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.padding(horizontal = screenPadding).widthIn(max = maxWidth).fillMaxWidth()
        ) {
            TopPadding()
            TopBar(screenTitle = screenTitle, navController = navController)
            LazyColumn {
                item { content() }
                item { BottomPadding() }
            }
        }
    }
}

@Composable
fun Screen(
    @StringRes screenTitle: Int, content: @Composable () -> Unit
) = Screen(screenTitle = stringResource(screenTitle), content = content)

@Composable
fun Screen(
    screenTitle: String = "",
    actions: @Composable () -> Unit = {},
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val screenPadding = dimensionResource(R.dimen.padding_screen)
    val maxWidth = dimensionResource(R.dimen.single_column_max_width)

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.padding(horizontal = screenPadding).widthIn(max = maxWidth).fillMaxWidth()) {
            TopPadding()
            TopBar(screenTitle, onBack = onBack, actions = actions)
            LazyColumn {
                item { content() }
                item { BottomPadding() }
            }
        }
    }
}

@Composable
fun TopBar(@StringRes screenTitle: Int, navController: NavHostController) =
    TopBar(stringResource(screenTitle), navController)

@Composable
fun TopBar(screenTitle: String = "", navController: NavHostController) {
    val haptic = LocalHapticFeedback.current

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledIconButton(
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5F),
            ),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                navController.popBackStack()
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.back),
            )
        }
        IconAndTextPadding()
        Column(
            Modifier.weight(1F), verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = screenTitle, style = MaterialTheme.typography.titleLargeEmphasized
            )
        }
    }
    SpacerPadding()
}

@Composable
fun TopBar(@StringRes screenTitle: Int) = TopBar(stringResource(screenTitle))

@Composable
fun TopBar(screenTitle: String = "", onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    val haptic = LocalHapticFeedback.current
    val activity = LocalActivity.current

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledIconButton(
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5F),
            ),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (onBack != null) onBack() else activity?.finish()
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.back),
            )
        }
        IconAndTextPadding()
        Column(
            Modifier.weight(1F), verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = screenTitle, style = MaterialTheme.typography.titleLargeEmphasized
            )
        }
        actions()
    }
    SpacerPadding()
}
