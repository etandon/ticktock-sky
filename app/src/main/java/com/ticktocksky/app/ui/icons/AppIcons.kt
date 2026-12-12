package com.ticktocksky.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-bloat owned vector icons replacing material-icons-extended (~15 MB APK savings).
 */
object AppIcons {

    private val fill = SolidColor(Color.Black)

    val Explore: ImageVector by lazy {
        ImageVector.Builder("Explore", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, false, 22f, 12f)
                arcTo(10f, 10f, 0f, false, false, 12f, 2f)
                close()
                moveTo(14.19f, 14.19f)
                lineTo(6f, 18f)
                lineTo(9.81f, 9.81f)
                lineTo(18f, 6f)
                close()
                moveTo(12f, 10.9f)
                arcTo(1.1f, 1.1f, 0f, true, false, 13.1f, 12f)
                arcTo(1.1f, 1.1f, 0f, false, false, 12f, 10.9f)
                close()
            }
        }.build()
    }

    val Sparkle: ImageVector by lazy {
        ImageVector.Builder("Sparkle", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(19f, 9f)
                lineTo(20.25f, 6.25f)
                lineTo(23f, 5f)
                lineTo(20.25f, 3.75f)
                lineTo(19f, 1f)
                lineTo(17.75f, 3.75f)
                lineTo(15f, 5f)
                lineTo(17.75f, 6.25f)
                close()
                moveTo(11.5f, 9.5f)
                lineTo(9f, 4f)
                lineTo(6.5f, 9.5f)
                lineTo(1f, 12f)
                lineTo(6.5f, 14.5f)
                lineTo(9f, 20f)
                lineTo(11.5f, 14.5f)
                lineTo(17f, 12f)
                close()
                moveTo(19f, 15f)
                lineTo(17.75f, 17.75f)
                lineTo(15f, 19f)
                lineTo(17.75f, 20.25f)
                lineTo(19f, 23f)
                lineTo(20.25f, 20.25f)
                lineTo(23f, 19f)
                lineTo(20.25f, 17.75f)
                close()
            }
        }.build()
    }

    val Star: ImageVector by lazy {
        ImageVector.Builder("Star", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.6f)
                lineTo(21.6f, 9.4f)
                lineTo(16.6f, 14.0f)
                lineTo(17.9f, 20.7f)
                lineTo(12f, 17.3f)
                lineTo(6.1f, 20.7f)
                lineTo(7.4f, 14.0f)
                lineTo(2.4f, 9.4f)
                lineTo(9.1f, 8.6f)
                close()
            }
        }.build()
    }

    val Toybox: ImageVector by lazy {
        ImageVector.Builder("Toybox", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                // Hanger / wardrobe hat box icon
                moveTo(12f, 4f)
                arcTo(2.5f, 2.5f, 0f, false, false, 9.5f, 6.5f)
                horizontalLineTo(11.3f)
                arcTo(0.8f, 0.8f, 0f, true, true, 12.6f, 7.1f)
                lineTo(11.4f, 8.1f)
                curveTo(11.1f, 8.35f, 11f, 8.7f, 11f, 9.1f)
                verticalLineTo(9.8f)
                lineTo(3.2f, 15.2f)
                curveTo(2.3f, 15.85f, 2.75f, 17.2f, 3.85f, 17.2f)
                horizontalLineTo(20.15f)
                curveTo(21.25f, 17.2f, 21.7f, 15.85f, 20.8f, 15.2f)
                lineTo(13f, 9.8f)
                verticalLineTo(9.4f)
                lineTo(13.8f, 8.7f)
                arcTo(2.5f, 2.5f, 0f, false, false, 12f, 4f)
                close()
                moveTo(6.5f, 15.2f)
                lineTo(12f, 11.4f)
                lineTo(17.5f, 15.2f)
                close()
            }
        }.build()
    }

    val VolumeUp: ImageVector by lazy {
        ImageVector.Builder("VolumeUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(4f)
                lineTo(7f, 9f)
                close()
                moveTo(16.5f, 12f)
                curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
                verticalLineTo(16.02f)
                curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f)
                close()
                moveTo(14f, 3.23f)
                verticalLineTo(5.29f)
                curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
                curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f)
                verticalLineTo(20.77f)
                curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f)
                curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f)
                close()
            }
        }.build()
    }

    val VolumeOff: ImageVector by lazy {
        ImageVector.Builder("VolumeOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(16.5f, 12f)
                curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
                verticalLineTo(10.18f)
                lineTo(16.45f, 12.63f)
                curveTo(16.48f, 12.43f, 16.5f, 12.22f, 16.5f, 12f)
                close()
                moveTo(19f, 12f)
                curveTo(19f, 12.94f, 18.8f, 13.82f, 18.46f, 14.64f)
                lineTo(19.97f, 16.15f)
                curveTo(20.63f, 14.91f, 21f, 13.5f, 21f, 12f)
                curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f)
                verticalLineTo(5.29f)
                curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
                close()
                moveTo(4.27f, 3f)
                lineTo(3f, 4.27f)
                lineTo(7.73f, 9f)
                horizontalLineTo(3f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(13.27f)
                lineTo(16.25f, 17.52f)
                curveTo(15.58f, 18.04f, 14.83f, 18.45f, 14f, 18.7f)
                verticalLineTo(20.76f)
                curveTo(15.38f, 20.45f, 16.63f, 19.81f, 17.69f, 18.95f)
                lineTo(19.73f, 21f)
                lineTo(21f, 19.73f)
                lineTo(12f, 10.73f)
                close()
                moveTo(12f, 4f)
                lineTo(9.91f, 6.09f)
                lineTo(12f, 8.18f)
                close()
            }
        }.build()
    }

    val Lock: ImageVector by lazy {
        ImageVector.Builder("Lock", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(18f, 9f)
                horizontalLineTo(17f)
                verticalLineTo(7f)
                arcTo(5f, 5f, 0f, false, false, 7f, 7f)
                verticalLineTo(9f)
                horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 4f, 11f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 6f, 22f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f)
                verticalLineTo(11f)
                arcTo(2f, 2f, 0f, false, false, 18f, 9f)
                close()
                moveTo(9f, 7f)
                arcTo(3f, 3f, 0f, false, true, 15f, 7f)
                verticalLineTo(9f)
                horizontalLineTo(9f)
                close()
                moveTo(12f, 17f)
                arcTo(2f, 2f, 0f, true, true, 14f, 15f)
                arcTo(2f, 2f, 0f, false, true, 12f, 17f)
                close()
            }
        }.build()
    }

    val Visibility: ImageVector by lazy {
        ImageVector.Builder("Visibility", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 4.5f)
                curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
                curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
                curveTo(17f, 19.5f, 21.27f, 16.39f, 23f, 12f)
                curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
                close()
                moveTo(12f, 17f)
                arcTo(5f, 5f, 0f, true, true, 17f, 12f)
                arcTo(5f, 5f, 0f, false, true, 12f, 17f)
                close()
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, true, false, 15f, 12f)
                arcTo(3f, 3f, 0f, false, false, 12f, 9f)
                close()
            }
        }.build()
    }

    val VisibilityOff: ImageVector by lazy {
        ImageVector.Builder("VisibilityOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 7f)
                curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
                curveTo(17f, 12.65f, 16.87f, 13.26f, 16.64f, 13.83f)
                lineTo(19.56f, 16.75f)
                curveTo(21.07f, 15.49f, 22.26f, 13.86f, 23f, 12f)
                curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
                curveTo(10.6f, 4.5f, 9.26f, 4.75f, 8.04f, 5.2f)
                lineTo(10.17f, 7.33f)
                curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f)
                close()
                moveTo(2f, 4.27f)
                lineTo(4.28f, 6.55f)
                lineTo(4.74f, 7.01f)
                curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
                curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
                curveTo(13.55f, 19.5f, 15.03f, 19.2f, 16.38f, 18.66f)
                lineTo(16.8f, 19.08f)
                lineTo(19.73f, 22f)
                lineTo(21f, 20.73f)
                lineTo(3.27f, 3f)
                close()
            }
        }.build()
    }

    val PlayArrow: ImageVector by lazy {
        ImageVector.Builder("PlayArrow", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(8f, 5.5f)
                verticalLineTo(18.5f)
                curveTo(8f, 19.3f, 8.9f, 19.8f, 9.6f, 19.35f)
                lineTo(19.6f, 12.85f)
                curveTo(20.2f, 12.45f, 20.2f, 11.55f, 19.6f, 11.15f)
                lineTo(9.6f, 4.65f)
                curveTo(8.9f, 4.2f, 8f, 4.7f, 8f, 5.5f)
                close()
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder("Check", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = fill,
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17.3f)
                lineTo(19f, 7.2f)
            }
        }.build()
    }

    val Add: ImageVector by lazy {
        ImageVector.Builder("Add", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = fill,
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }.build()
    }

    val Remove: ImageVector by lazy {
        ImageVector.Builder("Remove", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = fill,
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }.build()
    }

    val CheckCircle: ImageVector by lazy {
        ImageVector.Builder("CheckCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, false, 22f, 12f)
                arcTo(10f, 10f, 0f, false, false, 12f, 2f)
                close()
                moveTo(10.2f, 16.6f)
                lineTo(6.3f, 12.7f)
                lineTo(7.7f, 11.3f)
                lineTo(10.2f, 13.8f)
                lineTo(16.4f, 7.6f)
                lineTo(17.8f, 9.0f)
                close()
            }
        }.build()
    }

    val MusicNote: ImageVector by lazy {
        ImageVector.Builder("MusicNote", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 3f)
                verticalLineTo(13.55f)
                arcTo(4f, 4f, 0f, true, false, 14f, 17f)
                verticalLineTo(7f)
                horizontalLineTo(18f)
                verticalLineTo(3f)
                close()
            }
        }.build()
    }

    val Schedule: ImageVector by lazy {
        ImageVector.Builder("Schedule", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, false, 22f, 12f)
                arcTo(10f, 10f, 0f, false, false, 12f, 2f)
                close()
                moveTo(12f, 20f)
                arcTo(8f, 8f, 0f, true, true, 20f, 12f)
                arcTo(8f, 8f, 0f, false, true, 12f, 20f)
                close()
                moveTo(12.5f, 7f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                lineTo(16.2f, 16.1f)
                lineTo(17f, 14.9f)
                lineTo(12.5f, 12.2f)
                close()
            }
        }.build()
    }

    val Person: ImageVector by lazy {
        ImageVector.Builder("Person", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(12f, 12f)
                arcTo(4f, 4f, 0f, true, false, 8f, 8f)
                arcTo(4f, 4f, 0f, false, false, 12f, 12f)
                close()
                moveTo(12f, 14f)
                curveTo(7.58f, 14f, 4f, 16.24f, 4f, 19f)
                verticalLineTo(21f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                curveTo(20f, 16.24f, 16.42f, 14f, 12f, 14f)
                close()
            }
        }.build()
    }

    val Delete: ImageVector by lazy {
        ImageVector.Builder("Delete", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = fill) {
                moveTo(6f, 19f)
                arcTo(2f, 2f, 0f, false, false, 8f, 21f)
                horizontalLineTo(16f)
                arcTo(2f, 2f, 0f, false, false, 18f, 19f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                close()
                moveTo(19f, 4f)
                horizontalLineTo(15.5f)
                lineTo(14.5f, 3f)
                horizontalLineTo(9.5f)
                lineTo(8.5f, 4f)
                horizontalLineTo(5f)
                verticalLineTo(6f)
                horizontalLineTo(19f)
                close()
            }
        }.build()
    }
}
