package com.rork.scribblescan.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.rork.scribblescan.ui.theme.Amber
import com.rork.scribblescan.ui.theme.AmberBright
import com.rork.scribblescan.ui.theme.InkBlack
import com.rork.scribblescan.ui.theme.InkSurface

/** Atmospheric background: deep ink with a faint warm glow rising from the bottom. */
@Composable
fun InkBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF14120C),
                        InkBlack,
                        Color(0xFF0B0A07),
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x22E8A33D), Color.Transparent),
                        center = Offset(0.5f * 1000f, 1600f),
                        radius = 900f,
                    )
                )
        )
        content()
    }
}

/** Animated scanning line that sweeps left-to-right while the model reads the page. */
@Composable
fun ScanShimmer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "offset",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(InkSurface)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Amber, AmberBright, Amber, Color.Transparent),
                    startX = offset * 240f,
                    endX = offset * 240f + 240f,
                )
            )
    )
}
