package com.skypass.skytrack.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.ui.theme.SkyTheme

private val ShimmerBase = Color(0xFFE9E9E9)
private val ShimmerHighlight = Color(0xFFF7F7F7)

/**
 * A grey placeholder with a soft light sweeping across it while content loads.
 * The sweep is measured across the whole screen, so neighbouring blocks shimmer as one band.
 */
@Composable
fun SkyShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    base: Color = ShimmerBase,
    highlight: Color = ShimmerHighlight
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val sweep = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val screenWidth = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    var left by remember { mutableFloatStateOf(0f) }
    Box(
        modifier
            .onGloballyPositioned { left = it.positionInRoot().x }
            .clip(shape)
            .drawBehind {
                val band = screenWidth * 0.55f
                val x = -band + sweep.value * (screenWidth + band * 2) - left
                drawRect(base)
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(x, 0f),
                        end = Offset(x + band, size.height * 0.35f)
                    )
                )
            }
    )
}

/** A text-line placeholder */
@Composable
fun SkyShimmerLine(width: Dp, height: Dp = 12.dp, modifier: Modifier = Modifier) {
    SkyShimmerBox(modifier.width(width).height(height), RoundedCornerShape(6.dp))
}

/** Placeholder list of cards (leave requests, notifications, payslips) shown while the first page loads */
@Composable
fun SkyShimmerList(rows: Int = 4, modifier: Modifier = Modifier) {
    val c = SkyTheme.colors
    Column(
        modifier.semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(rows) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkyShimmerBox(Modifier.size(40.dp), CircleShape)
                Column(Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkyShimmerLine(160.dp, 14.dp)
                    SkyShimmerLine(110.dp, 10.dp)
                }
                SkyShimmerLine(48.dp, 20.dp)
            }
        }
    }
}
