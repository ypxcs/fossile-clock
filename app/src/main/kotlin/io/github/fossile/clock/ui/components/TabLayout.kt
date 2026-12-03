package io.github.fossile.clock.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fossile.clock.R

internal object TabSpacing {
    val Margin = 16.dp
    val Gap = 8.dp
    val Section = 24.dp
}

private val TabMaxWidth = 600.dp
private val ActionMinHeight = 56.dp

/** The tab bar and system insets are handled by the app scaffold. */
@Composable
internal fun TabLayout(
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).widthIn(max = TabMaxWidth).fillMaxWidth()) {
            content()
        }
        if (actions != null) {
            Box(
                Modifier.widthIn(max = TabMaxWidth).fillMaxWidth()
                    .padding(horizontal = TabSpacing.Margin, vertical = TabSpacing.Gap),
            ) {
                actions()
            }
        }
    }
}

@Composable
internal fun TabAddAction(label: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
            text = { Text(label) },
        )
    }
}

internal data class TabAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

@Composable
internal fun TabActions(primary: TabAction, secondary: TabAction? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TabSpacing.Gap)) {
        if (secondary != null) {
            FilledTonalButton(
                onClick = secondary.onClick,
                enabled = secondary.enabled,
                modifier = Modifier.weight(1f).heightIn(min = ActionMinHeight),
            ) {
                Text(secondary.label, textAlign = TextAlign.Center)
            }
        }
        Button(
            onClick = primary.onClick,
            enabled = primary.enabled,
            modifier = Modifier.weight(1f).heightIn(min = ActionMinHeight),
        ) {
            Text(primary.label, textAlign = TextAlign.Center)
        }
    }
}
