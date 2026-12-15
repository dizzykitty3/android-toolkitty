package me.dizzykitty3.androidtoolkitty.uicomponents

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.utils.SnackbarUtils.showSnackbar

@Composable
fun BaseCard(
    @StringRes title: Int,
    icon: ImageVector? = null,
    hasShowMore: Boolean = false,
    onClick: (() -> Unit)? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    BaseCard(
        title = stringResource(title),
        icon = icon,
        hasShowMore = hasShowMore,
        onClick = onClick,
        headerAction = headerAction,
        content = content
    )
}

@Composable
fun BaseCard(
    title: String,
    icon: ImageVector? = null,
    hasShowMore: Boolean = false,
    onClick: (() -> Unit)? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimensionResource(R.dimen.rounded_corner_shape)),
        colors = CardDefaults.cardColors().copy(
            containerColor = MaterialTheme.colorScheme.surfaceBright,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(
                    top = dimensionResource(R.dimen.padding_card_content_top_and_bottom),
                    bottom = dimensionResource(R.dimen.padding_card_content_top_and_bottom),
                    start = dimensionResource(R.dimen.padding_card_content),
                    end = dimensionResource(R.dimen.padding_card_content)
                )
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier.weight(1f),
                )
                if (headerAction != null) {
                    headerAction()
                } else if (hasShowMore) {
                    FilledTonalIconButton(
                        shapes = IconButtonDefaults.shapes(),
                        onClick = {
                            if (onClick != null) {
                                onClick()
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                view.showSnackbar(R.string.not_set_up)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = title,
                        )
                    }
                }
            }
            if (content != null) {
                Spacer(Modifier.height(dimensionResource(R.dimen.padding_card_header_gap)))
                content()
            }
        }
    }
}
