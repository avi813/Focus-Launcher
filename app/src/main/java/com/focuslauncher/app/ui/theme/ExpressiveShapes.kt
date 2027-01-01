package com.focuslauncher.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom polar curve shape:
 *   r(t) = R * (1 - a + a * cos(n * t)), with t clockwise from the top (12 o'clock).
 *
 * Unit coordinates are pre-computed ONCE on creation, and the scaled Android Path is
 * cached by (width, height) so zero trigonometry or path allocation happens during scrolling
 * or animation.
 */
class PolarPetalShape(
    val n: Int,
    val a: Float,
    samples: Int = 180
) : Shape {

    private val unitX = FloatArray(samples)
    private val unitY = FloatArray(samples)

    @Volatile
    private var cachedWidth: Float = -1f
    @Volatile
    private var cachedHeight: Float = -1f
    @Volatile
    private var cachedOutline: Outline.Generic? = null

    init {
        val twoPi = 2.0 * PI
        for (i in 0 until samples) {
            val t = twoPi * i / samples
            val r = (1.0 - a + a * cos(n * t)).toFloat()
            // t clockwise from top: x = r * sin(t), y = -r * cos(t)
            unitX[i] = r * sin(t).toFloat()
            unitY[i] = -r * cos(t).toFloat()
        }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val existing = cachedOutline
        if (existing != null && cachedWidth == size.width && cachedHeight == size.height) {
            return existing
        }
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val radius = min(size.width, size.height) * 0.5f
        val path = Path().apply {
            if (unitX.isNotEmpty()) {
                moveTo(cx + radius * unitX[0], cy + radius * unitY[0])
                for (i in 1 until unitX.size) {
                    lineTo(cx + radius * unitX[i], cy + radius * unitY[i])
                }
                close()
            }
        }
        val outline = Outline.Generic(path)
        cachedWidth = size.width
        cachedHeight = size.height
        cachedOutline = outline
        return outline
    }
}

/**
 * Pre-cached custom polar shapes, segmented list shapes, and asymmetric card shapes
 * so paths are never rebuilt per frame during scrolling or animation.
 */
object ExpressiveShapes {

    // Exact Home & Favourite custom polar shapes: r(t) = R * (1 - a + a * cos(n * t))
    val DateBadgeShape: Shape = PolarPetalShape(n = 9, a = 0.055f)
    val FavShape1: Shape = PolarPetalShape(n = 9, a = 0.05f)
    val FavShape2: Shape = PolarPetalShape(n = 4, a = 0.11f)
    val FavShape3: Shape = CircleShape
    val FavShape4: Shape = PolarPetalShape(n = 8, a = 0.08f)

    @Composable
    fun cookie9SidedShape(): Shape = FavShape1

    @Composable
    fun clover4LeafShape(): Shape = FavShape2

    @Composable
    fun circleShape(): Shape = FavShape3

    @Composable
    fun sunnyShape(): Shape = FavShape4

    fun badgeToneIndexForPackage(packageName: String): Int {
        return ((packageName.hashCode() ushr 3) and 0x7FFFFFFF) % 3
    }

    // Segmented list corners: 26dp outer, 7dp inner
    private val SegmentedSingle = RoundedCornerShape(26.dp)
    private val SegmentedTop = RoundedCornerShape(
        topStart = 26.dp, topEnd = 26.dp, bottomStart = 7.dp, bottomEnd = 7.dp
    )
    private val SegmentedMiddle = RoundedCornerShape(7.dp)
    private val SegmentedBottom = RoundedCornerShape(
        topStart = 7.dp, topEnd = 7.dp, bottomStart = 26.dp, bottomEnd = 26.dp
    )

    fun segmentedItemShape(index: Int, count: Int): Shape {
        return when {
            count <= 1 -> SegmentedSingle
            index == 0 -> SegmentedTop
            index == count - 1 -> SegmentedBottom
            else -> SegmentedMiddle
        }
    }

    // Exact Focus card corners: top-left 40, top-right 40, bottom-right 40, BOTTOM-LEFT 14
    val FocusHeroCardShape = RoundedCornerShape(
        topStart = 40.dp, topEnd = 40.dp, bottomEnd = 40.dp, bottomStart = 14.dp
    )
    val ColorPreviewCardShape = RoundedCornerShape(
        topStart = 36.dp, topEnd = 14.dp, bottomStart = 36.dp, bottomEnd = 36.dp
    )
    val LongPressSheetShape = RoundedCornerShape(36.dp)
    val DrawerSheetShape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    val BottomSheetTopShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    val TileTopLeftShape = RoundedCornerShape(
        topStart = 28.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 10.dp
    )
    val TileTopRightShape = RoundedCornerShape(
        topStart = 24.dp, topEnd = 28.dp, bottomStart = 10.dp, bottomEnd = 24.dp
    )
    val TileBottomLeftShape = RoundedCornerShape(
        topStart = 24.dp, topEnd = 10.dp, bottomStart = 28.dp, bottomEnd = 24.dp
    )
    val TileBottomRightShape = RoundedCornerShape(
        topStart = 10.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 28.dp
    )
}

/**
 * Deterministic pre-cached shape per package so every app keeps the exact same shape everywhere
 * with zero per-frame path construction.
 */
@Composable
fun rememberPackageShape(packageName: String): Shape {
    val idx = remember(packageName) { (packageName.hashCode() and 0x7FFFFFFF) % 4 }
    return when (idx) {
        0 -> ExpressiveShapes.FavShape1
        1 -> ExpressiveShapes.FavShape2
        2 -> ExpressiveShapes.FavShape3
        else -> ExpressiveShapes.FavShape4
    }
}
