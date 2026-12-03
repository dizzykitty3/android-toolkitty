package me.dizzykitty3.androidtoolkitty.uicomponents

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun SearchActionButton(label: String, primary: Boolean = true, onClick: () -> Unit) {
    val content: @Composable RowScope.() -> Unit = {
        Text(label)
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Icon(
            imageVector = Icons.Outlined.ArrowOutward,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
    }
    if (primary) {
        Button(onClick = onClick, shapes = ButtonDefaults.shapes(), content = content)
    } else {
        FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes(), content = content)
    }
}
