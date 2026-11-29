package dev.roxie.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal object RoxieIcons {
    val Chats = lineIcon("Chats") {
        moveTo(5f, 5f)
        horizontalLineTo(19f)
        quadTo(21f, 5f, 21f, 7f)
        verticalLineTo(15f)
        quadTo(21f, 17f, 19f, 17f)
        horizontalLineTo(9f)
        lineTo(4f, 21f)
        verticalLineTo(17f)
        quadTo(3f, 17f, 3f, 15f)
        verticalLineTo(7f)
        quadTo(3f, 5f, 5f, 5f)
        close()
        moveTo(7f, 9f)
        horizontalLineTo(17f)
        moveTo(7f, 13f)
        horizontalLineTo(14f)
    }
    val Add = lineIcon("Add") {
        moveTo(12f, 5f)
        verticalLineTo(19f)
        moveTo(5f, 12f)
        horizontalLineTo(19f)
    }
    val Send = lineIcon("Send") {
        moveTo(12f, 20f)
        verticalLineTo(4f)
        moveTo(5f, 11f)
        lineTo(12f, 4f)
        lineTo(19f, 11f)
    }
    val Play = lineIcon("Play") {
        moveTo(7f, 4f)
        lineTo(20f, 12f)
        lineTo(7f, 20f)
        close()
    }
    val Back = lineIcon("Back") {
        moveTo(20f, 12f)
        horizontalLineTo(4f)
        moveTo(11f, 5f)
        lineTo(4f, 12f)
        lineTo(11f, 19f)
    }
    val Spark = lineIcon("Spark") {
        moveTo(12f, 3f)
        quadTo(13f, 11f, 21f, 12f)
        quadTo(13f, 13f, 12f, 21f)
        quadTo(11f, 13f, 3f, 12f)
        quadTo(11f, 11f, 12f, 3f)
        close()
    }
    val Approval = lineIcon("Approval") {
        moveTo(12f, 3f)
        lineTo(20f, 7f)
        verticalLineTo(16f)
        lineTo(12f, 21f)
        lineTo(4f, 16f)
        verticalLineTo(7f)
        close()
        moveTo(12f, 8.5f)
        verticalLineTo(12.5f)
        moveTo(12f, 15.5f)
        horizontalLineTo(12.1f)
    }
    val Undo = lineIcon("Undo") {
        moveTo(9f, 4f)
        lineTo(4f, 9f)
        lineTo(9f, 14f)
        moveTo(4f, 9f)
        horizontalLineTo(15f)
        quadTo(20f, 9f, 20f, 14f)
        quadTo(20f, 19f, 15f, 19f)
        horizontalLineTo(11f)
    }
    val More = lineIcon("More") {
        moveTo(5f, 12f)
        horizontalLineTo(5.4f)
        moveTo(11.8f, 12f)
        horizontalLineTo(12.2f)
        moveTo(18.6f, 12f)
        horizontalLineTo(19f)
    }
    val Delete = lineIcon("Delete") {
        moveTo(3f, 6f)
        horizontalLineTo(21f)
        moveTo(9f, 6f)
        verticalLineTo(3f)
        horizontalLineTo(15f)
        verticalLineTo(6f)
        moveTo(6f, 6f)
        lineTo(7f, 21f)
        horizontalLineTo(17f)
        lineTo(18f, 6f)
        moveTo(10f, 10f)
        verticalLineTo(17f)
        moveTo(14f, 10f)
        verticalLineTo(17f)
    }
    val Mic = lineIcon("Mic") {
        moveTo(9f, 6f)
        quadTo(9f, 3f, 12f, 3f)
        quadTo(15f, 3f, 15f, 6f)
        verticalLineTo(11f)
        quadTo(15f, 14f, 12f, 14f)
        quadTo(9f, 14f, 9f, 11f)
        close()
        moveTo(5.5f, 11f)
        quadTo(5.5f, 17.5f, 12f, 17.5f)
        quadTo(18.5f, 17.5f, 18.5f, 11f)
        moveTo(12f, 17.5f)
        verticalLineTo(21f)
        moveTo(9f, 21f)
        horizontalLineTo(15f)
    }
    val Keyboard = lineIcon("Keyboard") {
        moveTo(4f, 6f)
        horizontalLineTo(20f)
        quadTo(22f, 6f, 22f, 8f)
        verticalLineTo(16f)
        quadTo(22f, 18f, 20f, 18f)
        horizontalLineTo(4f)
        quadTo(2f, 18f, 2f, 16f)
        verticalLineTo(8f)
        quadTo(2f, 6f, 4f, 6f)
        close()
        moveTo(6f, 10f)
        horizontalLineTo(7f)
        moveTo(11.5f, 10f)
        horizontalLineTo(12.5f)
        moveTo(17f, 10f)
        horizontalLineTo(18f)
        moveTo(8f, 14f)
        horizontalLineTo(16f)
    }
}

private fun lineIcon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = draw,
        )
    }.build()
