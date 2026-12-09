package com.thivyanstudios.hark.presentation.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thivyanstudios.hark.R

/** The adaptive launcher icon under three launcher masks, plus the themed (monochrome) layer. */
@Preview(name = "Launcher icon", showBackground = true, backgroundColor = 0xFFF5F7F9, widthDp = 420, heightDp = 130)
@Composable
private fun LauncherIconPreview() {
    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Masked(CircleShape, Night, 96.dp)
        Masked(RoundedCornerShape(28.dp), Night, 96.dp)
        Masked(RoundedCornerShape(12.dp), Night, 48.dp)
        Masked(CircleShape, Color(0xFFDCE8E4), 96.dp, mono = true)
    }
}

@Composable
private fun Masked(shape: Shape, bg: Color, size: Dp, mono: Boolean = false) {
    // The visible icon is the middle 72 of the 108-unit canvas, so draw the layer at size * 108/72.
    Box(Modifier.size(size).clip(shape).background(bg), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Image(
            painter = painterResource(if (mono) R.drawable.ic_monochrome_foreground else R.drawable.ic_normal_foreground),
            contentDescription = null,
            colorFilter = if (mono) ColorFilter.tint(Color(0xFF0F3B35)) else null,
            modifier = Modifier.requiredSize(size * 1.5f),
        )
    }
}
