package io.github.fossile.clock.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import io.github.fossile.clock.ui.theme.tabReadout

@Composable
internal fun TimeReadout(text: String) {
    val style = MaterialTheme.typography.tabReadout
    val autoSize = remember(style.fontSize) {
        TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = style.fontSize, stepSize = 1.sp)
    }
    BasicText(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = style.copy(color = LocalContentColor.current, textAlign = TextAlign.Center),
        maxLines = 1,
        autoSize = autoSize,
    )
}
