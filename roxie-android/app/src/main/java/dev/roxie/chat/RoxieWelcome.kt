package dev.roxie.chat

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun RoxieWelcome(draftIsEmpty: Boolean, onPrompt: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OrbitPortrait()
        Text("YOUR CHAT SPACE", style = MaterialTheme.typography.labelSmall, color = colors.primary)
        Text(
            buildAnnotatedString {
                append("What’s on\nyour ")
                withStyle(SpanStyle(color = colors.primary)) { append("mind?") }
            },
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
        )
        Text(
            "Start a conversation, or try a prompt to explore what Roxie can do.",
            modifier = Modifier.widthIn(max = 280.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PromptChip("Say hello", RoxieIcons.Spark, draftIsEmpty) { onPrompt("Hello Roxie") }
            PromptChip("Try an approval", RoxieIcons.Approval, draftIsEmpty) {
                onPrompt("Remember that I drink tea")
            }
        }
    }
}

@Composable
private fun PromptChip(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = colors.surfaceContainer.copy(alpha = 0.72f),
        contentColor = if (enabled) colors.onSurface else colors.onSurfaceVariant,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.secondary)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun OrbitPortrait() {
    val colors = MaterialTheme.colorScheme
    val orbit by rememberInfiniteTransition(label = "Roxie portrait").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 36_000, easing = LinearEasing)),
        label = "Orbit",
    )
    Box(Modifier.size(212.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                Brush.radialGradient(
                    listOf(colors.primary.copy(alpha = 0.31f), colors.secondary.copy(alpha = 0.15f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
            )
            drawCircle(colors.outlineVariant, radius * 0.91f, style = Stroke(1.dp.toPx()))
            drawCircle(colors.primary.copy(alpha = 0.24f), radius * 0.72f, style = Stroke(1.dp.toPx()))
            for (step in 0 until 36) {
                val theta = step * PI / 18
                val direction = Offset(cos(theta).toFloat(), sin(theta).toFloat())
                val major = step % 9 == 0
                drawLine(
                    color = colors.primary.copy(alpha = if (major) 0.66f else 0.23f),
                    start = center + direction * radius * (if (major) 0.96f else 0.94f),
                    end = center + direction * radius,
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = orbit }) {
            val radius = size.minDimension * 0.455f
            val topLeft = center - Offset(radius, radius)
            val arcSize = Size(radius * 2, radius * 2)
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            drawArc(colors.primary, 222f, 58f, useCenter = false, topLeft, arcSize, style = stroke)
            drawArc(colors.secondary, 37f, 30f, useCenter = false, topLeft, arcSize, style = stroke)
        }
        RoxieAvatar(114.dp)
    }
}

@Composable
internal fun RoxieAvatar(size: Dp) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.secondaryContainer)))
            .border(1.dp, colors.primary.copy(alpha = 0.48f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.roxie_avatar),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
