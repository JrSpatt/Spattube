package com.deniscerri.ytdl.ui.spattube

import android.widget.ImageView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.viewinterop.AndroidView
import com.squareup.picasso.Picasso
import kotlin.math.abs
import kotlin.math.roundToInt

/** Thumbnail loaded with Picasso, which the app already uses. An empty address shows a plain block. */
@Composable
fun Thumb(url: String, modifier: Modifier = Modifier) {
    if (url.isBlank()) {
        Box(modifier.background(MaterialTheme.colorScheme.outlineVariant))
        return
    }
    AndroidView(
        modifier = modifier,
        factory = { context -> ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
        update = { view -> Picasso.get().load(url).into(view) }
    )
}

/** A rounded filter chip without a ripple. */
@Composable
fun SpChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surfaceVariant
    ) {
        Text(
            text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
        )
    }
}

/** A small round icon button without a ripple. */
@Composable
fun SpIconButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, Modifier.size(20.dp), tint = tint) }
}

/**
 * The floating tab bar. The pill under the icons follows the pager position, so it moves with the finger
 * while swiping and slides to the tapped tab. There is no press animation.
 */
@Composable
fun FloatingTabBar(
    pagerState: PagerState,
    icons: List<ImageVector>,
    descriptions: List<String>,
    badges: List<Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(32.dp),
        color = colors.surface,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
            val itemWidth = maxWidth / icons.size
            val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
            Box(
                Modifier
                    .offset { IntOffset((position * itemWidth.toPx()).roundToInt(), 0) }
                    .width(itemWidth).fillMaxHeight()
                    .clip(CircleShape).background(colors.primaryContainer)
            )
            Row(Modifier.fillMaxSize()) {
                icons.forEachIndexed { index, icon ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        val near = abs(position - index) < 0.5f
                        Icon(
                            icon, descriptions[index], Modifier.size(26.dp),
                            tint = if (near) colors.onPrimaryContainer else colors.onSurfaceVariant
                        )
                        val badge = badges.getOrElse(index) { 0 }
                        if (badge > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 18.dp)
                                    .size(18.dp).clip(CircleShape).background(colors.primary),
                                contentAlignment = Alignment.Center
                            ) { Text(if (badge > 9) "9+" else badge.toString(), color = colors.onPrimary, fontSize = 10.sp) }
                        }
                    }
                }
            }
        }
    }
}
