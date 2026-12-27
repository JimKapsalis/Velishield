package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-bloat Material-style 24dp vector icon set for VeilShield.
 * Eliminates the ~14 MB `material-icons-extended` dependency while keeping crisp vector graphics.
 */
object VeilIcons {

    private val fill = SolidColor(Color.Black)

    private inline fun icon(
        name: String,
        autoMirror: Boolean = false,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply {
        path(
            fill = fill,
            pathFillType = PathFillType.NonZero,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()

    private inline fun strokedIcon(
        name: String,
        strokeWidth: Float = 2f,
        autoMirror: Boolean = false,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply {
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()

    val Shield: ImageVector by lazy {
        icon("Shield") {
            moveTo(12f, 2f)
            lineTo(4f, 5f)
            verticalLineTo(11.09f)
            curveTo(4f, 16.14f, 7.41f, 20.85f, 12f, 22f)
            curveTo(16.59f, 20.85f, 20f, 16.14f, 20f, 11.09f)
            verticalLineTo(5f)
            lineTo(12f, 2f)
            close()
        }
    }

    val ShieldOutlined: ImageVector by lazy {
        strokedIcon("ShieldOutlined") {
            moveTo(12f, 2.5f)
            lineTo(4.5f, 5.5f)
            verticalLineTo(11.1f)
            curveTo(4.5f, 15.8f, 7.7f, 20.2f, 12f, 21.4f)
            curveTo(16.3f, 20.2f, 19.5f, 15.8f, 19.5f, 11.1f)
            verticalLineTo(5.5f)
            close()
        }
    }

    val GppGood: ImageVector by lazy {
        ImageVector.Builder("GppGood", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = null, stroke = fill, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.5f)
                lineTo(4.5f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4.5f, 15.8f, 7.7f, 20.2f, 12f, 21.4f)
                curveTo(16.3f, 20.2f, 19.5f, 15.8f, 19.5f, 11.1f)
                verticalLineTo(5.5f)
                close()
                moveTo(8.8f, 12.2f)
                lineTo(11.1f, 14.5f)
                lineTo(15.6f, 9.8f)
            }
        }.build()
    }

    val VerifiedUser: ImageVector get() = GppGood

    val Security: ImageVector by lazy {
        ImageVector.Builder("Security", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = null, stroke = fill, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.5f)
                lineTo(4.5f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4.5f, 15.8f, 7.7f, 20.2f, 12f, 21.4f)
                curveTo(16.3f, 20.2f, 19.5f, 15.8f, 19.5f, 11.1f)
                verticalLineTo(5.5f)
                close()
                moveTo(12f, 2.5f)
                verticalLineTo(21.4f)
                moveTo(12f, 12f)
                horizontalLineTo(19.4f)
            }
        }.build()
    }

    val Block: ImageVector by lazy {
        strokedIcon("Block", strokeWidth = 2.2f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            moveTo(5.6f, 5.6f)
            lineTo(18.4f, 18.4f)
        }
    }

    val BlockOutlined: ImageVector by lazy {
        strokedIcon("BlockOutlined", strokeWidth = 1.8f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            moveTo(5.8f, 5.8f)
            lineTo(18.2f, 18.2f)
        }
    }

    val Policy: ImageVector by lazy {
        ImageVector.Builder("Policy", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = null, stroke = fill, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.5f)
                lineTo(4.5f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4.5f, 15.8f, 7.7f, 20.2f, 12f, 21.4f)
                curveTo(16.3f, 20.2f, 19.5f, 15.8f, 19.5f, 11.1f)
                verticalLineTo(5.5f)
                close()
                moveTo(11.5f, 9f)
                arcTo(2.5f, 2.5f, 0f, true, true, 11.49f, 9f)
                moveTo(13.4f, 13.4f)
                lineTo(16f, 16f)
            }
        }.build()
    }

    val PolicyOutlined: ImageVector get() = Policy

    val Dns: ImageVector by lazy {
        strokedIcon("Dns", strokeWidth = 2f) {
            moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(4f); close()
            moveTo(4f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(8f, 7f); horizontalLineTo(8.1f)
            moveTo(8f, 17f); horizontalLineTo(8.1f)
        }
    }

    val DnsOutlined: ImageVector by lazy {
        strokedIcon("DnsOutlined", strokeWidth = 1.7f) {
            moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(4f); close()
            moveTo(4f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(8f, 7f); horizontalLineTo(8.1f)
            moveTo(8f, 17f); horizontalLineTo(8.1f)
        }
    }

    val PowerSettingsNew: ImageVector by lazy {
        strokedIcon("PowerSettingsNew", strokeWidth = 2.2f) {
            moveTo(12f, 3f)
            verticalLineTo(11f)
            moveTo(7.05f, 6.05f)
            arcTo(7.5f, 7.5f, 0f, true, false, 16.95f, 6.05f)
        }
    }

    val Sync: ImageVector by lazy {
        strokedIcon("Sync", strokeWidth = 2.1f) {
            moveTo(19f, 12f)
            arcTo(7f, 7f, 0f, false, false, 7.1f, 7.1f)
            moveTo(7f, 4f); verticalLineTo(7.5f); horizontalLineTo(10.5f)
            moveTo(5f, 12f)
            arcTo(7f, 7f, 0f, false, false, 16.9f, 16.9f)
            moveTo(17f, 20f); verticalLineTo(16.5f); horizontalLineTo(13.5f)
        }
    }

    val DeleteSweep: ImageVector by lazy {
        strokedIcon("DeleteSweep", strokeWidth = 2f) {
            moveTo(4f, 7f); horizontalLineTo(14f)
            moveTo(6f, 7f); verticalLineTo(18f); horizontalLineTo(12f); verticalLineTo(7f)
            moveTo(7f, 4f); horizontalLineTo(11f)
            moveTo(15f, 11f); horizontalLineTo(21f)
            moveTo(15f, 15f); horizontalLineTo(19f)
            moveTo(15f, 19f); horizontalLineTo(17.5f)
        }
    }

    val DeleteForever: ImageVector by lazy {
        strokedIcon("DeleteForever", strokeWidth = 2f) {
            moveTo(5f, 7f); horizontalLineTo(19f)
            moveTo(7f, 7f); verticalLineTo(19f); horizontalLineTo(17f); verticalLineTo(7f)
            moveTo(9f, 4f); horizontalLineTo(15f)
            moveTo(10f, 11f); lineTo(14f, 15f)
            moveTo(14f, 11f); lineTo(10f, 15f)
        }
    }

    val Public: ImageVector by lazy {
        strokedIcon("Public", strokeWidth = 1.9f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            moveTo(3f, 12f); horizontalLineTo(21f)
            moveTo(12f, 3f)
            curveTo(14.5f, 6f, 14.5f, 18f, 12f, 21f)
            curveTo(9.5f, 18f, 9.5f, 6f, 12f, 3f)
        }
    }

    val Radar: ImageVector by lazy {
        strokedIcon("Radar", strokeWidth = 1.9f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            moveTo(12f, 7f)
            arcTo(5f, 5f, 0f, true, true, 11.99f, 7f)
            moveTo(12f, 12f); lineTo(18.5f, 5.5f)
        }
    }

    val Visibility: ImageVector by lazy {
        strokedIcon("Visibility", strokeWidth = 1.9f) {
            moveTo(2.5f, 12f)
            curveTo(4.5f, 7.5f, 8f, 5.5f, 12f, 5.5f)
            curveTo(16f, 5.5f, 19.5f, 7.5f, 21.5f, 12f)
            curveTo(19.5f, 16.5f, 16f, 18.5f, 12f, 18.5f)
            curveTo(8f, 18.5f, 4.5f, 16.5f, 2.5f, 12f)
            close()
            moveTo(12f, 9.2f)
            arcTo(2.8f, 2.8f, 0f, true, true, 11.99f, 9.2f)
        }
    }

    val VisibilityOff: ImageVector by lazy {
        strokedIcon("VisibilityOff", strokeWidth = 1.9f) {
            moveTo(3f, 3f); lineTo(21f, 21f)
            moveTo(9.9f, 5.8f)
            curveTo(10.6f, 5.6f, 11.3f, 5.5f, 12f, 5.5f)
            curveTo(16f, 5.5f, 19.5f, 7.5f, 21.5f, 12f)
            curveTo(20.6f, 14f, 19.3f, 15.6f, 17.7f, 16.7f)
            moveTo(6.3f, 7.3f)
            curveTo(4.7f, 8.4f, 3.4f, 10f, 2.5f, 12f)
            curveTo(4.5f, 16.5f, 8f, 18.5f, 12f, 18.5f)
            curveTo(13.2f, 18.5f, 14.3f, 18.3f, 15.3f, 17.9f)
        }
    }

    val TrackChanges: ImageVector by lazy {
        strokedIcon("TrackChanges", strokeWidth = 1.9f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 5.6f, 5.6f)
            moveTo(12f, 7f)
            arcTo(5f, 5f, 0f, true, true, 8.5f, 8.5f)
            moveTo(12f, 12f); lineTo(5.6f, 5.6f)
        }
    }

    val Analytics: ImageVector by lazy {
        strokedIcon("Analytics", strokeWidth = 2f) {
            moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(8f, 16f); verticalLineTo(12f)
            moveTo(12f, 16f); verticalLineTo(8f)
            moveTo(16f, 16f); verticalLineTo(10.5f)
        }
    }

    val BugReport: ImageVector by lazy {
        strokedIcon("BugReport", strokeWidth = 1.9f) {
            moveTo(8f, 9f); verticalLineTo(15f)
            curveTo(8f, 17.5f, 9.8f, 19.5f, 12f, 19.5f)
            curveTo(14.2f, 19.5f, 16f, 17.5f, 16f, 15f)
            verticalLineTo(9f)
            curveTo(16f, 6.8f, 14.2f, 5.5f, 12f, 5.5f)
            curveTo(9.8f, 5.5f, 8f, 6.8f, 8f, 9f)
            close()
            moveTo(5f, 10f); horizontalLineTo(8f)
            moveTo(5f, 14f); horizontalLineTo(8f)
            moveTo(16f, 10f); horizontalLineTo(19f)
            moveTo(16f, 14f); horizontalLineTo(19f)
            moveTo(10f, 11f); horizontalLineTo(14f)
            moveTo(10f, 15f); horizontalLineTo(14f)
        }
    }

    val Science: ImageVector by lazy {
        strokedIcon("Science", strokeWidth = 1.9f) {
            moveTo(9f, 4f); horizontalLineTo(15f)
            moveTo(10f, 4f); verticalLineTo(10f); lineTo(5.5f, 18.5f)
            curveTo(5f, 19.3f, 5.6f, 20f, 6.5f, 20f)
            horizontalLineTo(17.5f)
            curveTo(18.4f, 20f, 19f, 19.3f, 18.5f, 18.5f)
            lineTo(14f, 10f); verticalLineTo(4f)
            moveTo(8f, 15f); horizontalLineTo(16f)
        }
    }

    val BookmarkAdd: ImageVector by lazy {
        strokedIcon("BookmarkAdd", strokeWidth = 1.9f) {
            moveTo(6f, 4f); horizontalLineTo(13f)
            moveTo(6f, 4f); verticalLineTo(20f); lineTo(12f, 16.5f); lineTo(18f, 20f); verticalLineTo(11f)
            moveTo(17f, 4f); verticalLineTo(9f)
            moveTo(14.5f, 6.5f); horizontalLineTo(19.5f)
        }
    }

    val Key: ImageVector by lazy {
        strokedIcon("Key", strokeWidth = 2f) {
            moveTo(7.5f, 8.5f)
            arcTo(3.5f, 3.5f, 0f, true, true, 7.49f, 8.5f)
            moveTo(11f, 12f); horizontalLineTo(21f)
            moveTo(17f, 12f); verticalLineTo(15.5f)
            moveTo(20f, 12f); verticalLineTo(14.5f)
        }
    }

    val VpnKey: ImageVector get() = Key

    val ExpandLess: ImageVector by lazy {
        strokedIcon("ExpandLess", strokeWidth = 2.2f) {
            moveTo(7f, 14.5f); lineTo(12f, 9.5f); lineTo(17f, 14.5f)
        }
    }

    val ExpandMore: ImageVector by lazy {
        strokedIcon("ExpandMore", strokeWidth = 2.2f) {
            moveTo(7f, 9.5f); lineTo(12f, 14.5f); lineTo(17f, 9.5f)
        }
    }

    val Speed: ImageVector by lazy {
        strokedIcon("Speed", strokeWidth = 2f) {
            moveTo(4.5f, 17f)
            arcTo(8.5f, 8.5f, 0f, true, true, 19.5f, 17f)
            moveTo(12f, 15f); lineTo(16.5f, 10.5f)
        }
    }

    val OpenInNew: ImageVector by lazy {
        strokedIcon("OpenInNew", strokeWidth = 2f, autoMirror = true) {
            moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f)
            moveTo(11f, 13f); lineTo(20f, 4f)
            moveTo(18f, 14f); verticalLineTo(19f); horizontalLineTo(5f); verticalLineTo(6f); horizontalLineTo(10f)
        }
    }

    val Router: ImageVector by lazy {
        strokedIcon("Router", strokeWidth = 1.9f) {
            moveTo(4f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(16f, 14f); verticalLineTo(8f)
            moveTo(13f, 6.5f); curveTo(14.7f, 5f, 17.3f, 5f, 19f, 6.5f)
            moveTo(8f, 17f); horizontalLineTo(8.1f)
            moveTo(11.5f, 17f); horizontalLineTo(11.6f)
        }
    }

    val DarkMode: ImageVector by lazy {
        strokedIcon("DarkMode", strokeWidth = 2f) {
            moveTo(19f, 14.5f)
            arcTo(7.5f, 7.5f, 0f, true, true, 9.5f, 5f)
            arcTo(6f, 6f, 0f, false, false, 19f, 14.5f)
            close()
        }
    }

    val Splitscreen: ImageVector by lazy {
        strokedIcon("Splitscreen", strokeWidth = 2f) {
            moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(10.5f); horizontalLineTo(4f); close()
            moveTo(4f, 13.5f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
        }
    }

    val Add: ImageVector by lazy {
        strokedIcon("Add", strokeWidth = 2.2f) {
            moveTo(12f, 5f); verticalLineTo(19f)
            moveTo(5f, 12f); horizontalLineTo(19f)
        }
    }

    val Close: ImageVector by lazy {
        strokedIcon("Close", strokeWidth = 2.2f) {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        strokedIcon("CheckCircle", strokeWidth = 2f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(16f, 9.5f)
        }
    }

    val Email: ImageVector by lazy {
        strokedIcon("Email", strokeWidth = 1.9f) {
            moveTo(3.5f, 6f); horizontalLineTo(20.5f); verticalLineTo(18f); horizontalLineTo(3.5f); close()
            moveTo(3.5f, 6.5f); lineTo(12f, 12.8f); lineTo(20.5f, 6.5f)
        }
    }

    val Info: ImageVector by lazy {
        strokedIcon("Info", strokeWidth = 2f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            moveTo(12f, 11f); verticalLineTo(16f)
            moveTo(12f, 8f); horizontalLineTo(12.1f)
        }
    }

    val Lock: ImageVector by lazy {
        strokedIcon("Lock", strokeWidth = 2f) {
            moveTo(5f, 11f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(5f); close()
            moveTo(8f, 11f); verticalLineTo(7.5f)
            arcTo(4f, 4f, 0f, false, true, 16f, 7.5f)
            verticalLineTo(11f)
            moveTo(12f, 14.5f); verticalLineTo(16.5f)
        }
    }

    val LockOutlined: ImageVector by lazy {
        strokedIcon("LockOutlined", strokeWidth = 1.7f) {
            moveTo(5f, 11f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(5f); close()
            moveTo(8f, 11f); verticalLineTo(7.5f)
            arcTo(4f, 4f, 0f, false, true, 16f, 7.5f)
            verticalLineTo(11f)
            moveTo(12f, 14.5f); verticalLineTo(16.5f)
        }
    }

    val Refresh: ImageVector by lazy {
        strokedIcon("Refresh", strokeWidth = 2.1f) {
            moveTo(19.5f, 12f)
            arcTo(7.5f, 7.5f, 0f, true, true, 17.3f, 6.7f)
            moveTo(19.5f, 4.5f); verticalLineTo(8.5f); horizontalLineTo(15.5f)
        }
    }

    val Search: ImageVector by lazy {
        strokedIcon("Search", strokeWidth = 2.1f) {
            moveTo(10.5f, 4f)
            arcTo(6.5f, 6.5f, 0f, true, true, 10.49f, 4f)
            moveTo(15.4f, 15.4f); lineTo(20f, 20f)
        }
    }

    val Warning: ImageVector by lazy {
        strokedIcon("Warning", strokeWidth = 2f) {
            moveTo(12f, 3.5f); lineTo(21f, 19.5f); horizontalLineTo(3f); close()
            moveTo(12f, 9.5f); verticalLineTo(13.5f)
            moveTo(12f, 16.5f); horizontalLineTo(12.1f)
        }
    }
}
