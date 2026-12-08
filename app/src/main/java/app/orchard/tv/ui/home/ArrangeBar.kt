package app.orchard.tv.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.orchard.tv.R
import app.orchard.tv.touch.fingerTarget
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.components.liquidGlass
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Motion
import app.orchard.tv.ui.theme.Palette
import app.orchard.tv.ui.theme.Type

/**
 * The bar shown while Home is in arrange mode. Two large, finger-sized buttons are the only way
 * out: "Done" writes the new order in one go, "Cancel" (and Back) throws the whole edit away.
 * Nothing is written while a finger is dragging, so an interrupted gesture cannot leave a
 * half-rearranged Home behind.
 */
@Composable
fun ArrangeBar(visible: Boolean, onDone: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(220, easing = Motion.EaseOut)) { -it } + fadeIn(),
        exit = slideOutVertically(tween(160, easing = Motion.EaseOut)) { -it } + fadeOut(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, start = 40.dp, end = 40.dp)
                .liquidGlass(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                GlyphIcon(Glyph.Move, Palette.SecondaryLabel, 22.dp)
                Spacer(Modifier.width(12.dp))
                BasicText(stringResource(R.string.arrange_hint), style = Type.Body)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                ArrangeButton(stringResource(R.string.arrange_cancel), Glyph.ChevronLeft, false, onCancel)
                ArrangeButton(stringResource(R.string.arrange_done), Glyph.Check, true, onDone)
            }
        }
    }
}

@Composable
private fun ArrangeButton(label: String, glyph: Glyph, primary: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) { state ->
        val tint = if (primary) Palette.Green else Palette.SecondaryLabel
        Row(
            Modifier
                .fingerTarget()
                .liquidGlass(18.dp)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlyphIcon(glyph, if (state.focused) Palette.Label else tint, 18.dp)
            BasicText(label, style = Type.Headline.copy(color = Palette.Label))
        }
    }
}
