package com.focuslauncher.app.ui.components

import android.content.pm.ApplicationInfo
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
 * 66 original, single-style geometric line-art vector glyphs (24x24, 1.9dp rounded strokes).
 * Zero brand logo copies. Matched in strict priority order:
 * 1. Known package name
 * 2. Keywords in app name
 * 3. Android ApplicationInfo.category
 * 4. Closest-meaning utility symbol (returns null for single-letter fallback ONLY as last resort)
 */
object VectorAppIcons {

    private fun strokeIcon(name: String, vararg paths: String): ImageVector {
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
                    strokeLineWidth = 1.9f,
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

    // --- 66 Original Geometric Line-Style Glyphs ---

    // 1. Phone / Dialer
    val Phone by lazy { strokeIcon("Phone", "M6.5,4h3l1.5,4l-2,1.5c1.1,2.4 3.1,4.4 5.5,5.5L16,13l4,1.5v3c0,1.1 -0.9,2 -2,2C10.3,19.5 4.5,13.7 4.5,6C4.5,4.9 5.4,4 6.5,4z") }
    // 2. Messages / Chat Bubble
    val Message by lazy { strokeIcon("Message", "M4,6c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v9c0,1.1 -0.9,2 -2,2H9l-5,3V6z", "M8,9h8", "M8,13h5") }
    // 3. Chat Bubble with Spark (ChatGPT / AI Chat)
    val ChatSpark by lazy { strokeIcon("ChatSpark", "M4,6c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v9c0,1.1 -0.9,2 -2,2H9l-5,3V6z", "M12,7.5v5", "M9.5,10h5") }
    // 4. Spark (Claude / AI)
    val Spark by lazy { strokeIcon("Spark", "M12,3l2.2,6.8L21,12l-6.8,2.2L12,21l-2.2,-6.8L3,12l6.8,-2.2L12,3z") }
    // 5. Camera
    val Camera by lazy { strokeIcon("Camera", "M4,8c0,-1.1 0.9,-2 2,-2h2l1.5,-2h5L16,6h2c1.1,0 2,0.9 2,2v9c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V8z", "M12,15.5a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z") }
    // 6. Notes / Document
    val Notes by lazy { strokeIcon("Notes", "M6,3h9l4,4v14H6V3z", "M15,3v4h4", "M9,11h6", "M9,15h6", "M9,18h4") }
    // 7. Browser / Globe
    val Globe by lazy { strokeIcon("Globe", "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z", "M3,12h18", "M12,3c2.5,2.7 3.8,5.7 3.8,9s-1.3,6.3 -3.8,9c-2.5,-2.7 -3.8,-5.7 -3.8,-9s1.3,-6.3 3.8,-9z") }
    // 8. Shield (Brave / Security / Antivirus)
    val Shield by lazy { strokeIcon("Shield", "M12,3l7,3v5.5c0,4.8 -3,8.5 -7,9.5c-4,-1 -7,-4.7 -7,-9.5V6l7,-3z") }
    // 9. Shopping Bag (Amazon / E-commerce)
    val ShoppingBag by lazy { strokeIcon("ShoppingBag", "M6,8h12l-1,12H7L6,8z", "M9,8V6a3,3 0 0,1 6,0v2") }
    // 10. Signal Tower (BSNL / Telecom / Carrier)
    val SignalTower by lazy { strokeIcon("SignalTower", "M12,10v10", "M8,20l4,-10l4,10", "M9.5,16h5", "M8.5,7.5a5,5 0 0,1 7,0", "M6,5a8.5,8.5 0 0,1 12,0") }
    // 11. Folder with Lock (DigiLocker / Vault)
    val FolderLock by lazy { strokeIcon("FolderLock", "M3,6c0,-1.1 0.9,-2 2,-2h4l2,2h8c1.1,0 2,0.9 2,2v10c0,1.1 -0.9,2 -2,2H5c-1.1,0 -2,-0.9 -2,-2V6z", "M9.5,13h5v4h-5z", "M10.5,13v-1.5a1.5,1.5 0 0,1 3,0V13") }
    // 12. Phone with Moon (Black Screen / Sleep / Night)
    val PhoneMoon by lazy { strokeIcon("PhoneMoon", "M7,3h10c1.1,0 2,0.9 2,2v14c0,1.1 -0.9,2 -2,2H7c-1.1,0 -2,-0.9 -2,-2V5c0,-1.1 0.9,-2 2,-2z", "M13.5,8.5a3.5,3.5 0 1,0 2,6.2a2.8,2.8 0 0,1 -2,-6.2z") }
    // 13. Calculator
    val Calculator by lazy { strokeIcon("Calculator", "M6,3h12c1.1,0 2,0.9 2,2v14c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V5c0,-1.1 0.9,-2 2,-2z", "M8,7h8", "M8,12h2", "M14,12h2", "M8,16h2", "M14,16h2") }
    // 14. Calendar
    val Calendar by lazy { strokeIcon("Calendar", "M4,6c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v13c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V6z", "M8,2v4", "M16,2v4", "M4,10h16") }
    // 15. Clock
    val Clock by lazy { strokeIcon("Clock", "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z", "M12,7v5l3,2") }
    // 16. Contacts / Person
    val Person by lazy { strokeIcon("Person", "M12,11a4,4 0 1,0 0,-8a4,4 0 1,0 0,8z", "M5,20c0,-3.5 3.1,-6 7,-6s7,2.5 7,6") }
    // 17. Folder / Files
    val Folder by lazy { strokeIcon("Folder", "M3,6c0,-1.1 0.9,-2 2,-2h4l2,2h8c1.1,0 2,0.9 2,2v10c0,1.1 -0.9,2 -2,2H5c-1.1,0 -2,-0.9 -2,-2V6z") }
    // 18. Gallery / Image
    val Gallery by lazy { strokeIcon("Gallery", "M4,5c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v14c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V5z", "M4,16l5,-5l4,4l3,-3l4,4", "M9,9a1,1 0 1,0 0,-2a1,1 0 1,0 0,2z") }
    // 19. Mail / Envelope
    val Mail by lazy { strokeIcon("Mail", "M4,6c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v12c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V6z", "M4,7l8,6l8,-6") }
    // 20. Play / Video
    val VideoPlay by lazy { strokeIcon("VideoPlay", "M4,6c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v12c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V6z", "M10,9l6,3l-6,3V9z") }
    // 21. Film / Streaming
    val Film by lazy { strokeIcon("Film", "M4,5h16v14H4V5z", "M8,5v14", "M16,5v14", "M4,9h4", "M4,15h4", "M16,9h4", "M16,15h4") }
    // 22. Music Note
    val Music by lazy { strokeIcon("Music", "M9,18a2.5,2.5 0 1,0 0,-5a2.5,2.5 0 1,0 0,5z", "M18,16a2.5,2.5 0 1,0 0,-5a2.5,2.5 0 1,0 0,5z", "M11.5,15.5V6l9,-2v9.5") }
    // 23. Headphones / Audio
    val Headphones by lazy { strokeIcon("Headphones", "M4,14v-2a8,8 0 0,1 16,0v2", "M4,14h2a2,2 0 0,1 2,2v2a2,2 0 0,1 -2,2H4v-6z", "M20,14h-2a2,2 0 0,0 -2,2v2a2,2 0 0,0 2,2h2v-6z") }
    // 24. Map Pin / Maps
    val MapPin by lazy { strokeIcon("MapPin", "M12,21s-6,-5.6 -6,-10.5a6,6 0 0,1 12,0C18,15.4 12,21 12,21z", "M12,12.5a2,2 0 1,0 0,-4a2,2 0 1,0 0,4z") }
    // 25. Compass / Navigation
    val Compass by lazy { strokeIcon("Compass", "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z", "M15.5,8.5l-2,5l-5,2l2,-5l5,-2z") }
    // 26. Wallet / UPI / Payments
    val Wallet by lazy { strokeIcon("Wallet", "M4,7c0,-1.1 0.9,-2 2,-2h12c1.1,0 2,0.9 2,2v10c0,1.1 -0.9,2 -2,2H6c-1.1,0 -2,-0.9 -2,-2V7z", "M15,12h5", "M4,9h16") }
    // 27. Bank / Building
    val Bank by lazy { strokeIcon("Bank", "M3,10l9,-6l9,6H3z", "M5,10v8", "M10,10v8", "M14,10v8", "M19,10v8", "M3,18h18") }
    // 28. Credit Card
    val CreditCard by lazy { strokeIcon("CreditCard", "M3,6h18v12H3V6z", "M3,10h18", "M7,14h4") }
    // 29. Shopping Cart
    val Cart by lazy { strokeIcon("Cart", "M3,4h2l2.5,10h10l2,-7H6.5", "M9,19a1.5,1.5 0 1,0 0,-3a1.5,1.5 0 1,0 0,3z", "M16,19a1.5,1.5 0 1,0 0,-3a1.5,1.5 0 1,0 0,3z") }
    // 30. Storefront / Play Store
    val Store by lazy { strokeIcon("Store", "M4,9l1.5,-5h13L20,9", "M4,9h16v11H4V9z", "M9,20v-6h6v6") }
    // 31. Gamepad
    val Gamepad by lazy { strokeIcon("Gamepad", "M6,9h12c2,0 3,1.5 3,3.5S19.5,17 18,17l-2,-2H8l-2,2c-1.5,0 -3,-2.5 -3,-4.5S4,9 6,9z", "M8,12h2", "M9,11v2", "M15.5,11.5h0.1", "M17,13h0.1") }
    // 32. Book / Reading / Kindle
    val Book by lazy { strokeIcon("Book", "M4,5c2,-1 5,-1 8,1c3,-2 6,-2 8,-1v13c-2,-1 -5,-1 -8,1c-3,-2 -6,-2 -8,-1V5z", "M12,6v13") }
    // 33. Graduation Cap / Study / Education
    val Study by lazy { strokeIcon("Study", "M2,9l10,-5l10,5l-10,5L2,9z", "M6,11v5c0,2 3,3 6,3s6,-1 6,-3v-5", "M20,10v5") }
    // 34. Newspaper / News
    val News by lazy { strokeIcon("News", "M4,5h13v14H4V5z", "M17,9h3v10h-3", "M7,9h7", "M7,13h7", "M7,16h4") }
    // 35. Food / Utensils (Zomato / Swiggy)
    val Food by lazy { strokeIcon("Food", "M6,4v7a2.5,2.5 0 0,0 5,0V4", "M8.5,4v16", "M16,4v16", "M16,4c2,1 2.5,4 2.5,7h-2.5") }
    // 36. Car / Ride (Uber / Ola)
    val Car by lazy { strokeIcon("Car", "M5,11l2,-5h10l2,5", "M4,11h16v6H4v-6z", "M7,17v2", "M17,17v2", "M7,14h2", "M15,14h2") }
    // 37. Plane / Travel
    val Plane by lazy { strokeIcon("Plane", "M12,3l2,7l7,2l-7,2l-1,6l-2,-2l-2,2l-1,-6l-7,-2l7,-2l2,-7z") }
    // 38. Train / Transit
    val Train by lazy { strokeIcon("Train", "M6,4h12v12H6V4z", "M6,11h12", "M8,16l-2,4", "M16,16l2,4", "M9,14h0.1", "M15,14h0.1") }
    // 39. Cloud / Drive
    val Cloud by lazy { strokeIcon("Cloud", "M6.5,18h11a4,4 0 0,0 0.5,-7.9A5.5,5.5 0 0,0 7.2,8.5A4.2,4.2 0 0,0 6.5,18z") }
    // 40. Code / Terminal / Dev
    val Code by lazy { strokeIcon("Code", "M8,8l-4,4l4,4", "M16,8l4,4l-4,4", "M13.5,6l-3,12") }
    // 41. Terminal
    val Terminal by lazy { strokeIcon("Terminal", "M4,5h16v14H4V5z", "M8,10l3,2l-3,2", "M13,15h4") }
    // 42. Key / VPN / Authenticator
    val Key by lazy { strokeIcon("Key", "M8,15a4,4 0 1,0 0,-8a4,4 0 1,0 0,8z", "M12,11h8v3", "M17,11v2") }
    // 43. Lock / Privacy
    val Lock by lazy { strokeIcon("Lock", "M6,11h12v9H6V11z", "M8,11V8a4,4 0 0,1 8,0v3") }
    // 44. Gear / Settings
    val Gear by lazy { strokeIcon("Gear", "M12,15a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z", "M12,3v2", "M12,19v2", "M3,12h2", "M19,12h2", "M5.6,5.6l1.4,1.4", "M17,17l1.4,1.4", "M18.4,5.6L17,7", "M7,17l-1.4,1.4") }
    // 45. Sliders / Tools / System Utility
    val Sliders by lazy { strokeIcon("Sliders", "M4,7h16", "M4,12h16", "M4,17h16", "M9,5v4", "M15,10v4", "M11,15v4") }
    // 46. Heart / Health / Fitness
    val Heart by lazy { strokeIcon("Heart", "M12,20s-7.5,-4.6 -7.5,-10a4.3,4.3 0 0,1 7.5,-2.8A4.3,4.3 0 0,1 19.5,10C19.5,15.4 12,20 12,20z") }
    // 47. Activity / Pulse / Fitness
    val Pulse by lazy { strokeIcon("Pulse", "M3,12h4l2.5,-6l4,12l2.5,-6h5") }
    // 48. Weather / Sun & Cloud
    val Weather by lazy { strokeIcon("Weather", "M12,14a3.5,3.5 0 1,0 0,-7a3.5,3.5 0 1,0 0,7z", "M12,3v1.5", "M12,16.5V18", "M5,10.5H3.5", "M20.5,10.5H19", "M6,19h12") }
    // 49. Microphone / Voice Recorder
    val Mic by lazy { strokeIcon("Mic", "M9,6a3,3 0 0,1 6,0v5a3,3 0 0,1 -6,0V6z", "M6,11a6,6 0 0,0 12,0", "M12,17v4", "M9,21h6") }
    // 50. Radio / FM
    val Radio by lazy { strokeIcon("Radio", "M4,9h16v10H4V9z", "M7,9l9,-5", "M9,14a2,2 0 1,0 0,-4a2,2 0 1,0 0,4z", "M14,13h3", "M14,16h3") }
    // 51. Video Call / Meet / Zoom
    val VideoCall by lazy { strokeIcon("VideoCall", "M3,7h12v10H3V7z", "M15,10l6,-3v10l-6,-3V10z") }
    // 52. Social / People Group
    val Group by lazy { strokeIcon("Group", "M9,11a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z", "M16,12a2.5,2.5 0 1,0 0,-5a2.5,2.5 0 1,0 0,5z", "M3,19c0,-3 2.5,-5 6,-5s6,2 6,5", "M15,14.5c2.5,0 5,1.5 5,4.5") }
    // 53. Paper Plane / Telegram / Share
    val PaperPlane by lazy { strokeIcon("PaperPlane", "M3,11l18,-7l-5,17l-4,-6l-9,-4z", "M12,15l9,-11") }
    // 54. Briefcase / Work / LinkedIn
    val Briefcase by lazy { strokeIcon("Briefcase", "M4,8h16v11H4V8z", "M9,8V5h6v3", "M4,13h16") }
    // 55. Checklist / Productivity / Tasks
    val Checklist by lazy { strokeIcon("Checklist", "M4,7l2,2l3,-3", "M12,7h8", "M4,13l2,2l3,-3", "M12,13h8", "M4,19h16") }
    // 56. Spreadsheet / Grid
    val Grid by lazy { strokeIcon("Grid", "M4,5h16v14H4V5z", "M4,10h16", "M4,15h16", "M10,5v14") }
    // 57. Translate / Languages
    val Translate by lazy { strokeIcon("Translate", "M4,6h9", "M8.5,4v2", "M5,6c0,4 3,7 7,8", "M11,6c-1,4 -4,7 -7,8", "M14,19l3,-8l3,8", "M15,16.5h4") }
    // 58. QR / Scanner
    val Scanner by lazy { strokeIcon("Scanner", "M4,8V5h3", "M17,5h3v3", "M4,16v3h3", "M17,19h3v-3", "M5,12h14") }
    // 59. Flashlight / Torch
    val Flashlight by lazy { strokeIcon("Flashlight", "M8,4h8l-1,5v11H9V9L8,4z", "M9,9h6", "M12,13v2") }
    // 60. WiFi / Network
    val Wifi by lazy { strokeIcon("Wifi", "M4,9a11,11 0 0,1 16,0", "M7,12.5a7,7 0 0,1 10,0", "M10,16a3,3 0 0,1 4,0", "M12,19h0.1") }
    // 61. Battery / Power
    val Battery by lazy { strokeIcon("Battery", "M4,8h15v8H4V8z", "M19,10.5h2v3h-2", "M8,12h6") }
    // 62. Paint / Design / Photo Editor
    val Brush by lazy { strokeIcon("Brush", "M18,4l2,2l-9,9l-2,-2l9,-9z", "M9,13c-2,0 -4,1.5 -4,4c0,1.5 1,2.5 2.5,2.5c2,0 3.5,-1.5 3.5,-3.5L9,13z") }
    // 63. Chart / Stocks / Finance
    val Chart by lazy { strokeIcon("Chart", "M4,19h16", "M6,15l4,-5l4,3l4,-7") }
    // 64. Download / Package
    val Download by lazy { strokeIcon("Download", "M12,4v11", "M8,11l4,4l4,-4", "M4,19h16") }
    // 65. Search / Magnifier
    val Search by lazy { strokeIcon("Search", "M11,17a6,6 0 1,0 0,-12a6,6 0 1,0 0,12z", "M15.5,15.5L20,20") }
    // 66. Bell / Alerts
    val Bell by lazy { strokeIcon("Bell", "M6,16h12l-1.5,-2.5V10a4.5,4.5 0 0,0 -9,0v3.5L6,16z", "M10,19a2,2 0 0,0 4,0") }

    // --- Tier 1: Exact / Prefix Known Package Matching ---
    private val PACKAGE_MAP: Map<String, ImageVector> by lazy {
        mapOf(
            // Required user examples
            "in.amazon.mShop.android.shopping" to ShoppingBag,
            "com.amazon.mShop.android.shopping" to ShoppingBag,
            "com.brave.browser" to Shield,
            "com.bsnl.selfcare" to SignalTower,
            "in.bsnl.selfcare" to SignalTower,
            "com.openai.chatgpt" to ChatSpark,
            "com.anthropic.claude" to Spark,
            "com.digilocker.android" to FolderLock,
            "in.gov.digilocker" to FolderLock,
            "io.japp.blackscreen" to PhoneMoon,
            "com.blackscreen" to PhoneMoon,

            // Core phone & MIUI / Google apps
            "com.google.android.dialer" to Phone,
            "com.android.dialer" to Phone,
            "com.android.contacts" to Person,
            "com.google.android.contacts" to Person,
            "com.google.android.apps.messaging" to Message,
            "com.android.mms" to Message,
            "com.android.camera" to Camera,
            "com.android.camera2" to Camera,
            "com.google.android.GoogleCamera" to Camera,
            "com.miui.notes" to Notes,
            "com.google.android.keep" to Notes,
            "com.android.chrome" to Globe,
            "org.mozilla.firefox" to Globe,
            "com.microsoft.emmx" to Globe,
            "com.opera.browser" to Globe,
            "com.mi.globalbrowser" to Globe,
            "com.google.android.gm" to Mail,
            "com.microsoft.office.outlook" to Mail,
            "com.google.android.apps.maps" to MapPin,
            "com.google.android.apps.photos" to Gallery,
            "com.miui.gallery" to Gallery,
            "com.google.android.deskclock" to Clock,
            "com.android.deskclock" to Clock,
            "com.google.android.calculator" to Calculator,
            "com.miui.calculator" to Calculator,
            "com.google.android.calendar" to Calendar,
            "com.xiaomi.calendar" to Calendar,
            "com.google.android.apps.nbu.files" to Folder,
            "com.mi.android.globalFileexplorer" to Folder,
            "com.android.documentsui" to Folder,
            "com.android.settings" to Gear,
            "com.android.vending" to Store,
            "com.xiaomi.mipicks" to Store,
            "com.google.android.googlequicksearchbox" to Search,
            "com.google.android.apps.docs" to Cloud,
            "com.google.android.apps.docs.editors.docs" to Notes,
            "com.google.android.apps.docs.editors.sheets" to Grid,
            "com.google.android.apps.tachyon" to VideoCall,
            "us.zoom.videomeetings" to VideoCall,
            "com.google.android.apps.translate" to Translate,

            // Messaging & Social
            "com.whatsapp" to Message,
            "com.whatsapp.w4b" to Message,
            "org.telegram.messenger" to PaperPlane,
            "org.thoughtcrime.securesms" to Message,
            "com.instagram.android" to Camera,
            "com.facebook.katana" to Group,
            "com.facebook.orca" to Message,
            "com.snapchat.android" to Camera,
            "com.reddit.frontpage" to Group,
            "com.twitter.android" to Message,
            "com.discord" to Headphones,
            "com.linkedin.android" to Briefcase,

            // Media & Entertainment
            "com.google.android.youtube" to VideoPlay,
            "com.google.android.apps.youtube.music" to Music,
            "com.spotify.music" to Music,
            "com.miui.player" to Music,
            "com.netflix.mediaclient" to Film,
            "com.amazon.avod.thirdpartyclient" to Film,
            "in.startv.hotstar" to Film,
            "org.videolan.vlc" to VideoPlay,
            "com.miui.videoplayer" to VideoPlay,

            // India Finance, Shopping, Food, Travel
            "com.phonepe.app" to Wallet,
            "com.google.android.apps.nbu.paisa.user" to Wallet,
            "net.one97.paytm" to Wallet,
            "in.org.npci.upiapp" to Wallet,
            "com.flipkart.android" to ShoppingBag,
            "com.myntra.android" to ShoppingBag,
            "com.application.zomato" to Food,
            "in.swiggy.android" to Food,
            "com.ubercab" to Car,
            "com.olacabs.customer" to Car,
            "cris.org.in.prs.ima" to Train,
            "com.makemytrip" to Plane,

            // Productivity, Study, Dev
            "com.github.android" to Code,
            "com.termux" to Terminal,
            "notion.id" to Notes,
            "md.obsidian" to Notes,
            "com.duolingo" to Study,
            "com.amazon.kindle" to Book,
            "com.adobe.reader" to Book,
            "com.miui.weather2" to Weather,
            "com.android.soundrecorder" to Mic,
            "com.miui.compass" to Compass,
            "com.miui.fm" to Radio,
            "com.miui.securitycenter" to Shield,
            "com.miui.cleanmaster" to Sliders,
            "com.google.android.apps.authenticator2" to Key
        )
    }

    /**
     * Resolves an original vector icon for any installed app following the strict 4-tier order.
     * Returns null ONLY as a last resort when no package, keyword, category, or utility match exists.
     */
    fun resolve(packageName: String, label: String, category: Int = ApplicationInfo.CATEGORY_UNDEFINED): ImageVector? {
        // 1. Known package name (exact or prefix match)
        PACKAGE_MAP[packageName]?.let { return it }
        val pkgLower = packageName.lowercase()
        when {
            pkgLower.contains("amazon") && pkgLower.contains("shop") -> return ShoppingBag
            pkgLower.contains("brave") -> return Shield
            pkgLower.contains("bsnl") || pkgLower.contains("airtel") || pkgLower.contains("jio") && pkgLower.contains("myjio") -> return SignalTower
            pkgLower.contains("chatgpt") || pkgLower.contains("openai") -> return ChatSpark
            pkgLower.contains("claude") || pkgLower.contains("anthropic") -> return Spark
            pkgLower.contains("digilocker") -> return FolderLock
            pkgLower.contains("blackscreen") || pkgLower.contains("black_screen") -> return PhoneMoon
            pkgLower.contains("dialer") -> return Phone
            pkgLower.contains("messaging") || pkgLower.contains(".mms") -> return Message
            pkgLower.contains("camera") -> return Camera
            pkgLower.contains("gallery") || pkgLower.contains("photos") -> return Gallery
            pkgLower.contains("calculator") -> return Calculator
            pkgLower.contains("calendar") -> return Calendar
            pkgLower.contains("deskclock") || pkgLower.contains("clock") -> return Clock
            pkgLower.contains("contacts") -> return Person
            pkgLower.contains("filemanager") || pkgLower.contains("fileexplorer") || pkgLower.contains("documentsui") -> return Folder
            pkgLower.contains("notes") || pkgLower.contains("notepad") -> return Notes
            pkgLower.contains("weather") -> return Weather
            pkgLower.contains("compass") -> return Compass
            pkgLower.contains("soundrecorder") || pkgLower.contains("recorder") -> return Mic
            pkgLower.contains("fmradio") || pkgLower.contains(".fm") -> return Radio
        }

        // 2. Keywords in app name
        val name = label.lowercase()
        return when {
            name.contains("amazon") -> ShoppingBag
            name.contains("brave") -> Shield
            name.contains("bsnl") || name.contains("airtel") || name.contains("jio") || name.contains("vi ") || name.contains("telecom") -> SignalTower
            name.contains("chatgpt") || name.contains("gpt") -> ChatSpark
            name.contains("claude") || name.contains("gemini") || name.contains("copilot") || name.contains("perplexity") -> Spark
            name.contains("digilocker") || name.contains("locker") || name.contains("vault") -> FolderLock
            name.contains("black screen") || name.contains("always on") || name.contains("night") || name.contains("sleep") -> PhoneMoon
            name.contains("phone") || name.contains("dial") || name.contains("call") -> Phone
            name.contains("message") || name.contains("sms") || name.contains("whatsapp") || name.contains("chat") -> Message
            name.contains("telegram") -> PaperPlane
            name.contains("camera") || name.contains("cam") -> Camera
            name.contains("photo") || name.contains("gallery") || name.contains("album") -> Gallery
            name.contains("note") || name.contains("memo") || name.contains("keep") || name.contains("journal") -> Notes
            name.contains("task") || name.contains("todo") || name.contains("to-do") || name.contains("habit") -> Checklist
            name.contains("browser") || name.contains("chrome") || name.contains("firefox") || name.contains("edge") || name.contains("opera") || name.contains("web") -> Globe
            name.contains("mail") || name.contains("gmail") || name.contains("outlook") || name.contains("inbox") -> Mail
            name.contains("calc") -> Calculator
            name.contains("calendar") -> Calendar
            name.contains("clock") || name.contains("alarm") || name.contains("timer") -> Clock
            name.contains("contact") -> Person
            name.contains("file") || name.contains("folder") || name.contains("explorer") || name.contains("zip") -> Folder
            name.contains("setting") -> Gear
            name.contains("store") || name.contains("market") -> Store
            name.contains("shop") || name.contains("flipkart") || name.contains("myntra") || name.contains("meesho") || name.contains("ajio") -> ShoppingBag
            name.contains("cart") || name.contains("mart") || name.contains("blinkit") || name.contains("zepto") || name.contains("instamart") -> Cart
            name.contains("pay") || name.contains("upi") || name.contains("wallet") || name.contains("paisa") || name.contains("cred") -> Wallet
            name.contains("bank") || name.contains("sbi") || name.contains("hdfc") || name.contains("icici") || name.contains("axis") -> Bank
            name.contains("card") -> CreditCard
            name.contains("stock") || name.contains("groww") || name.contains("zerodha") || name.contains("kite") || name.contains("invest") || name.contains("finance") -> Chart
            name.contains("youtube") || name.contains("video") || name.contains("vlc") || name.contains("player") -> VideoPlay
            name.contains("netflix") || name.contains("prime") || name.contains("hotstar") || name.contains("cinema") || name.contains("movie") || name.contains("tv") -> Film
            name.contains("music") || name.contains("spotify") || name.contains("song") || name.contains("gaana") || name.contains("saavn") -> Music
            name.contains("podcast") || name.contains("audio") || name.contains("sound") || name.contains("discord") -> Headphones
            name.contains("radio") || name.contains("fm") -> Radio
            name.contains("map") || name.contains("gps") || name.contains("nav") -> MapPin
            name.contains("compass") -> Compass
            name.contains("uber") || name.contains("ola") || name.contains("rapido") || name.contains("cab") || name.contains("ride") -> Car
            name.contains("irctc") || name.contains("train") || name.contains("rail") || name.contains("metro") -> Train
            name.contains("flight") || name.contains("trip") || name.contains("travel") || name.contains("hotel") -> Plane
            name.contains("zomato") || name.contains("swiggy") || name.contains("food") || name.contains("eat") -> Food
            name.contains("meet") || name.contains("zoom") || name.contains("teams") -> VideoCall
            name.contains("drive") || name.contains("cloud") || name.contains("dropbox") || name.contains("onedrive") -> Cloud
            name.contains("sheet") || name.contains("excel") -> Grid
            name.contains("book") || name.contains("kindle") || name.contains("pdf") || name.contains("read") -> Book
            name.contains("study") || name.contains("learn") || name.contains("exam") || name.contains("testbook") || name.contains("unacademy") || name.contains("duolingo") || name.contains("school") || name.contains("class") -> Study
            name.contains("news") || name.contains("times") || name.contains("hindu") || name.contains("inshorts") -> News
            name.contains("git") || name.contains("code") || name.contains("studio") -> Code
            name.contains("term") || name.contains("shell") || name.contains("ssh") -> Terminal
            name.contains("vpn") || name.contains("auth") || name.contains("pass") -> Key
            name.contains("security") || name.contains("guard") || name.contains("protect") -> Shield
            name.contains("lock") -> Lock
            name.contains("health") || name.contains("heart") || name.contains("med") -> Heart
            name.contains("fit") || name.contains("workout") || name.contains("step") || name.contains("run") -> Pulse
            name.contains("weather") -> Weather
            name.contains("record") || name.contains("voice") || name.contains("mic") -> Mic
            name.contains("translate") || name.contains("dict") -> Translate
            name.contains("scan") || name.contains("qr") -> Scanner
            name.contains("torch") || name.contains("flash") -> Flashlight
            name.contains("wifi") || name.contains("hotspot") || name.contains("speed") -> Wifi
            name.contains("battery") || name.contains("charge") -> Battery
            name.contains("edit") || name.contains("draw") || name.contains("paint") || name.contains("canva") || name.contains("design") -> Brush
            name.contains("download") -> Download
            name.contains("search") || name.contains("google") -> Search
            name.contains("work") || name.contains("job") || name.contains("linkedin") || name.contains("office") -> Briefcase
            name.contains("game") || name.contains("play") || name.contains("chess") || name.contains("ludo") -> Gamepad
            name.contains("remind") || name.contains("alert") || name.contains("notif") -> Bell
            name.contains("social") || name.contains("community") || name.contains("reddit") || name.contains("facebook") -> Group
            name.contains("clean") || name.contains("boost") || name.contains("tool") || name.contains("util") || name.contains("control") -> Sliders

            // 3. Android ApplicationInfo.category
            category == ApplicationInfo.CATEGORY_GAME -> Gamepad
            category == ApplicationInfo.CATEGORY_AUDIO -> Headphones
            category == ApplicationInfo.CATEGORY_VIDEO -> VideoPlay
            category == ApplicationInfo.CATEGORY_IMAGE -> Gallery
            category == ApplicationInfo.CATEGORY_SOCIAL -> Group
            category == ApplicationInfo.CATEGORY_NEWS -> News
            category == ApplicationInfo.CATEGORY_MAPS -> MapPin
            category == ApplicationInfo.CATEGORY_PRODUCTIVITY -> Checklist
            category == ApplicationInfo.CATEGORY_ACCESSIBILITY -> Spark

            // 4. Closest-meaning fallback for system/utility packages; null -> monogram as last resort
            pkgLower.startsWith("com.android.") || pkgLower.startsWith("com.miui.") || pkgLower.startsWith("com.xiaomi.") -> Sliders
            else -> null
        }
    }
}
