package com.focuslauncher.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Provides Material 3 Expressive polygon shapes (internally remembered by MaterialShapes.toShape())
 * and cached segmented list / asymmetric card shapes so paths are never rebuilt per frame.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ExpressiveShapes {

    @Composable
    fun cookie9SidedShape(): Shape = MaterialShapes.Cookie9Sided.toShape()

    @Composable
    fun clover4LeafShape(): Shape = MaterialShapes.Clover4Leaf.toShape()

    @Composable
    fun circleShape(): Shape = MaterialShapes.Circle.toShape()

    @Composable
    fun sunnyShape(): Shape = MaterialShapes.Sunny.toShape()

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

    // Expressive varied-corner hero cards
    val FocusHeroCardShape = RoundedCornerShape(
        topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 14.dp
    )
    val ColorPreviewCardShape = RoundedCornerShape(
        topStart = 36.dp, topEnd = 14.dp, bottomStart = 36.dp, bottomEnd = 36.dp
    )
    val LongPressSheetShape = RoundedCornerShape(36.dp)
    val DrawerSheetShape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)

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
 * Deterministic per-app MaterialShapes badge so every app keeps the exact same shape everywhere.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberPackageShape(packageName: String): Shape {
    val idx = remember(packageName) { (packageName.hashCode() and 0x7FFFFFFF) % 4 }
    return when (idx) {
        0 -> MaterialShapes.Cookie9Sided.toShape()
        1 -> MaterialShapes.Clover4Leaf.toShape()
        2 -> MaterialShapes.Circle.toShape()
        else -> MaterialShapes.Sunny.toShape()
    }
}
