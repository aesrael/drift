package com.drift.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import com.drift.app.ui.Drift
import kotlin.math.roundToInt

/**
 * Pull-to-refresh built on nested scroll (the material3 PullToRefreshBox artifact does not
 * resolve for this KMP setup). Pull down from the top of any scrolling child past the
 * threshold and release to refresh; a bar shows while refreshing.
 */
@Composable
fun PullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val refreshState by rememberUpdatedState(isRefreshing)
    val onRefreshState by rememberUpdatedState(onRefresh)
    val connection = remember(thresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pull > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val used = maxOf(available.y, -pull)
                    pull += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!refreshState && available.y > 0f && source == NestedScrollSource.UserInput) {
                    pull = (pull + available.y * 0.5f).coerceAtMost(thresholdPx * 1.6f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                val fire = pull >= thresholdPx && !refreshState
                val had = pull > 0f
                pull = 0f
                if (fire) onRefreshState()
                return if (had) available else Velocity.Zero
            }
        }
    }
    Box(modifier.nestedScroll(connection)) {
        content()
        if (isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Drift.colors.primary)
        else if (pull > 0f) CircularProgressIndicator(
            progress = { (pull / thresholdPx).coerceIn(0f, 1f) },
            modifier = Modifier.align(Alignment.TopCenter).offset { IntOffset(0, (pull * 0.6f).roundToInt()) }.size(28.dp).alpha((pull / thresholdPx).coerceIn(0.2f, 1f)),
            color = Drift.colors.primary, strokeWidth = 3.dp
        )
    }
}
