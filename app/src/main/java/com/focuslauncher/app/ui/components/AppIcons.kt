package com.focuslauncher.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight built-in vector icon set (zero external icon library dependency, keeps APK small).
 * Includes crisp stroke-outlined icons for the Home Focus button and App Action Sheet.
 */
object AppIcons {

    private fun icon(name: String, pathData: String): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                parsePath(pathData)
            }
        }.build()
    }

    private fun outlinedIcon(name: String, vararg paths: String, strokeWidth: Float = 1.9f): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            for (d in paths) {
                path(
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                    pathFillType = PathFillType.NonZero
                ) {
                    parsePath(d)
                }
            }
        }.build()
    }

    private fun PathBuilder.parsePath(d: String) {
        val nodes = PathParser().parsePathString(d).toNodes()
        nodes.forEach { node ->
            when (node) {
                is PathNode.MoveTo -> moveTo(node.x, node.y)
                is PathNode.RelativeMoveTo -> moveToRelative(node.dx, node.dy)
                is PathNode.LineTo -> lineTo(node.x, node.y)
                is PathNode.RelativeLineTo -> lineToRelative(node.dx, node.dy)
                is PathNode.HorizontalTo -> horizontalLineTo(node.x)
                is PathNode.RelativeHorizontalTo -> horizontalLineToRelative(node.dx)
                is PathNode.VerticalTo -> verticalLineTo(node.y)
                is PathNode.RelativeVerticalTo -> verticalLineToRelative(node.dy)
                is PathNode.CurveTo -> curveTo(node.x1, node.y1, node.x2, node.y2, node.x3, node.y3)
                is PathNode.RelativeCurveTo -> curveToRelative(node.dx1, node.dy1, node.dx2, node.dy2, node.dx3, node.dy3)
                is PathNode.ReflectiveCurveTo -> reflectiveCurveTo(node.x1, node.y1, node.x2, node.y2)
                is PathNode.RelativeReflectiveCurveTo -> reflectiveCurveToRelative(node.dx1, node.dy1, node.dx2, node.dy2)
                is PathNode.QuadTo -> quadTo(node.x1, node.y1, node.x2, node.y2)
                is PathNode.RelativeQuadTo -> quadToRelative(node.dx1, node.dy1, node.dx2, node.dy2)
                is PathNode.ReflectiveQuadTo -> reflectiveQuadTo(node.x, node.y)
                is PathNode.RelativeReflectiveQuadTo -> reflectiveQuadToRelative(node.dx, node.dy)
                is PathNode.ArcTo -> arcTo(node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta, node.isMoreThanHalf, node.isPositiveArc, node.arcStartX, node.arcStartY)
                is PathNode.RelativeArcTo -> arcToRelative(node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta, node.isMoreThanHalf, node.isPositiveArc, node.arcStartDx, node.arcStartDy)
                PathNode.Close -> close()
            }
        }
    }

    val Apps by lazy { icon("Apps", "M4,8h4V4H4V8zM10,20h4v-4h-4V20zM4,20h4v-4H4V20zM4,14h4v-4H4V14zM10,14h4v-4h-4V14zM16,4v4h4V4H16zM10,8h4V4h-4V8zM16,14h4v-4h-4V14zM16,20h4v-4h-4V20z") }
    val AppsGrid by lazy { icon("AppsGrid", "M3,3h8v8H3V3zM5,5v4h4V5H5zM13,3h8v8h-8V3zM15,5v4h4V5H15zM3,13h8v8H3V13zM5,15v4h4v-4H5zM13,13h8v8h-8V13zM15,15v4h4v-4H15z") }
    val Timer by lazy { icon("Timer", "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8s8,3.58 8,8S16.42,20 12,20zM12.5,7H11v6l5.25,3.15l0.75,-1.23l-4.5,-2.67V7z") }
    val CheckCircle by lazy { icon("CheckCircle", "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2zM10,17l-5,-5l1.41,-1.41L10,14.17l7.59,-7.59L19,8L10,17z") }
    val Check by lazy { icon("Check", "M9,16.17L4.83,12l-1.42,1.41L9,19L21,7l-1.41,-1.41L9,16.17z") }
    val RadioUnchecked by lazy { icon("RadioUnchecked", "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8s8,3.58 8,8S16.42,20 12,20z") }
    val Chart by lazy { icon("Chart", "M5,9.2h3V19H5V9.2zM10.6,5h2.8v14h-2.8V5zM16.2,13h2.8v6h-2.8V13z") }
    val Settings by lazy { icon("Settings", "M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94c0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6s3.6,1.62 3.6,3.6S13.98,15.6 12,15.6z") }
    val Tune by lazy { icon("Tune", "M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6H13zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2H21zM15,9h2V7h4V5h-4V3h-2V9z") }
    val Palette by lazy { icon("Palette", "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9c0.83,0 1.5,-0.67 1.5,-1.5c0,-0.39 -0.15,-0.74 -0.39,-1.01c-0.23,-0.26 -0.38,-0.61 -0.38,-0.99c0,-0.83 0.67,-1.5 1.5,-1.5H16c2.76,0 5,-2.24 5,-5C21,6.58 16.97,3 12,3zM6.5,12C5.67,12 5,11.33 5,10.5S5.67,9 6.5,9S8,9.67 8,10.5S7.33,12 6.5,12zM9.5,8C8.67,8 8,7.33 8,6.5S8.67,5 9.5,5S11,5.67 11,6.5S10.33,8 9.5,8zM14.5,8C13.67,8 13,7.33 13,6.5S13.67,5 14.5,5S16,5.67 16,6.5S15.33,8 14.5,8zM17.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5S16.67,9 17.5,9S19,9.67 19,10.5S18.33,12 17.5,12z") }
    val Search by lazy { icon("Search", "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5C16,5.91 13.09,3 9.5,3S3,5.91 3,9.5S5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19L15.5,14zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5S14,7.01 14,9.5S11.99,14 9.5,14z") }
    val Lock by lazy { icon("Lock", "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10C20,8.9 19.1,8 18,8zM12,17c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2s2,0.9 2,2S13.1,17 12,17zM15.1,8H8.9V6c0,-1.71 1.39,-3.1 3.1,-3.1s3.1,1.39 3.1,3.1V8z") }
    val Shield by lazy { icon("Shield", "M12,1L3,5v6c0,5.55 3.84,10.74 9,12c5.16,-1.26 9,-6.45 9,-12V5L12,1zM12,11.99h7c-0.53,4.12 -3.28,7.79 -7,8.94V12H5V6.3l7,-3.11V11.99z") }
    val Star by lazy { icon("Star", "M12,17.27L18.18,21l-1.64,-7.03L22,9.24l-7.19,-0.61L12,2L9.19,8.63L2,9.24l5.46,4.73L5.82,21L12,17.27z") }
    val StarOutline by lazy { icon("StarOutline", "M22,9.24l-7.19,-0.62L12,2L9.19,8.63L2,9.24l5.46,4.73L5.82,21L12,17.27L18.18,21l-1.63,-7.03L22,9.24zM12,15.4l-3.76,2.27l1,-4.28l-3.32,-2.88l4.38,-0.38L12,6.1l1.71,4.04l4.38,0.38l-3.32,2.88l1,4.28L12,15.4z") }
    val Back by lazy { icon("Back", "M20,11H7.83l5.59,-5.59L12,4l-8,8l8,8l1.41,-1.41L7.83,13H20V11z") }
    val Add by lazy { icon("Add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6V13z") }
    val Delete by lazy { icon("Delete", "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6V19zM19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z") }
    val Warning by lazy { icon("Warning", "M1,21h22L12,2L1,21zM13,18h-2v-2h2V18zM13,14h-2v-4h2V14z") }
    val Play by lazy { icon("Play", "M8,5v14l11,-7L8,5z") }
    val Pause by lazy { icon("Pause", "M6,19h4V5H6V19zM14,5v14h4V5H14z") }
    val Stop by lazy { icon("Stop", "M6,6h12v12H6V6z") }
    val Close by lazy { icon("Close", "M19,6.41L17.59,5L12,10.59L6.41,5L5,6.41L10.59,12L5,17.59L6.41,19L12,13.41L17.59,19L19,17.59L13.41,12L19,6.41z") }
    val ChevronUp by lazy { icon("ChevronUp", "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6l-6,6L7.41,15.41z") }
    val ChevronDown by lazy { icon("ChevronDown", "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6l-6,-6L7.41,8.59z") }
    val Tasks by lazy { icon("Tasks", "M14,10H2v2h12V10zM14,6H2v2h12V6zM2,16h8v-2H2V16zM21.5,11.5L23,13l-6.99,7l-4.51,-4.5L13,14l3.01,3L21.5,11.5z") }
    val Info by lazy { icon("Info", "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2zM13,17h-2v-6h2V17zM13,9h-2V7h2V9z") }
    val Bolt by lazy { icon("Bolt", "M11,21h-1l1,-7H7.5c-0.88,0 -0.33,-0.75 -0.31,-0.78C8.48,10.94 10.42,7.54 13.01,3h1l-1,7h3.51c0.4,0 0.62,0.19 0.4,0.66C12.97,17.55 11,21 11,21z") }

    // Outlined icons for Home Focus button and App Long-Press Menu
    val PlayOutlined by lazy {
        outlinedIcon("PlayOutlined", "M8,5.5 L19,12 L8,18.5 Z", strokeWidth = 2.1f)
    }
    val StopOutlined by lazy {
        outlinedIcon("StopOutlined", "M7,7 H17 V17 H7 Z", strokeWidth = 2.1f)
    }
    val StarOutlined by lazy {
        outlinedIcon(
            "StarOutlined",
            "M12,3 L14.7,8.5 L20.8,9.4 L16.4,13.7 L17.4,19.8 L12,16.9 L6.6,19.8 L7.6,13.7 L3.2,9.4 L9.3,8.5 Z"
        )
    }
    val LockOutlined by lazy {
        outlinedIcon(
            "LockOutlined",
            "M6,11 H18 V20 H6 Z",
            "M8.5,11 V7.5 A3.5,3.5 0 0 1 15.5,7.5 V11",
            "M12,14.5 V16.5"
        )
    }
    val ShieldOutlined by lazy {
        outlinedIcon(
            "ShieldOutlined",
            "M12,3 L5,6 V11.5 C5,16 8,19.5 12,21 C16,19.5 19,16 19,11.5 V6 Z"
        )
    }
    val TimerOutlined by lazy {
        outlinedIcon(
            "TimerOutlined",
            "M12,4 A8,8 0 1 1 11.99,4 Z",
            "M12,8 V12 L15,14"
        )
    }
    val EyeOffOutlined by lazy {
        outlinedIcon(
            "EyeOffOutlined",
            "M3,3 L21,21",
            "M10.6,10.6 A2,2 0 0 0 13.4,13.4",
            "M9.4,5.3 A9.7,9.7 0 0 1 12,5 C16.5,5 20.1,8.1 21,12 C20.6,13.6 19.7,15.1 18.5,16.2",
            "M6.5,6.5 C4.7,7.8 3.5,9.7 3,12 C3.9,15.9 7.5,19 12,19 C13.5,19 14.9,18.6 16.2,17.9"
        )
    }
    val InfoOutlined by lazy {
        outlinedIcon(
            "InfoOutlined",
            "M12,3 A9,9 0 1 1 11.99,3 Z",
            "M12,11 V16",
            "M12,8 V8.1"
        )
    }
    val DeleteOutlined by lazy {
        outlinedIcon(
            "DeleteOutlined",
            "M4,7 H20",
            "M9,4 H15 V7 H9 Z",
            "M6.5,7 L7.5,19.5 C7.6,20.3 8.2,21 9,21 H15 C15.8,21 16.4,20.3 16.5,19.5 L17.5,7",
            "M10,11 V17",
            "M14,11 V17"
        )
    }
}
