package xyz.nikabyn.navigate

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt


enum class SheetValue {
    Top,
    Middle,
    Bottom,
    Hidden,
}

@Composable
fun BottomSheet(
    modifier: Modifier = Modifier,
    topInset: Dp,
    onStateChanged: (Pair<SheetValue, Dp>) -> Unit = {},
    dragHandleContent: @Composable (BoxScope.() -> Unit) = {},
    content: @Composable (ColumnScope.() -> Unit) = {}
) {
    val density = LocalDensity.current
    var rootHeightPx by remember { mutableIntStateOf(0) }
    val topInsetPx = with(density) { (if (topInset == 0.dp) 0.dp else topInset + 8.dp).toPx() }
    val dragHandleHeight = 64.dp
    val dragHandleHeightPx = with(density) { dragHandleHeight.toPx() }

    val sheetState = remember { AnchoredDraggableState(SheetValue.Bottom) }
    fun onSizeChanged(size: IntSize) {
        rootHeightPx = size.height

        sheetState.updateAnchors(
            DraggableAnchors {
                SheetValue.Top at topInsetPx
                SheetValue.Middle at size.height * 0.4f
                SheetValue.Bottom at size.height - dragHandleHeightPx
            }
        )
    }

    val flingBehaviour = AnchoredDraggableDefaults.flingBehavior(
        state = sheetState,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    LaunchedEffect(sheetState, density) {
        snapshotFlow {
            val heightPx = rootHeightPx - sheetState.offset
            val height = with(density) { heightPx.toDp() }
            Pair(sheetState.currentValue, height)
        }
            .distinctUntilChanged()
            .collect(onStateChanged)
    }

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged(::onSizeChanged)
            .drawBehind {
                drawRect(
                    Color.Black,
                    alpha = 0.2f * sheetState.progress(SheetValue.Middle, SheetValue.Top),
                )
            }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(
                        x = 0,
                        y = sheetState.let {
                            val y = if (it.offset.isNaN()) {
                                rootHeightPx - dragHandleHeightPx
                            } else {
                                sheetState.requireOffset()
                            }
                            y.roundToInt()
                        },
                    )
                }
                .fillMaxSize()
                .background(
                    MaterialTheme.colorScheme.surface,
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp
                    )
                )
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(dragHandleHeight)
                    .anchoredDraggable(
                        state = sheetState,
                        orientation = Orientation.Vertical,
                        flingBehavior = flingBehaviour,
                    )
                    .padding(top = 8.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
            ) {
                Box(
                    Modifier
                        .width(100.dp)
                        .height(4.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(
                                2.dp
                            )
                        )
                        .align(Alignment.TopCenter)
                )

                Box(Modifier.fillMaxSize()) {
                    dragHandleContent()
                }
            }

            content()
        }
    }
}