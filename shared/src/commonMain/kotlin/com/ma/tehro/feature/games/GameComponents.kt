package com.ma.tehro.feature.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.toFarsiNumber
import com.ma.tehro.common.ui.BilingualText
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val GameGreen = Color(0xFF30C48D)
val GameRed = Color(0xFFE5484D)
val GameGold = Color(0xFFFFC83D)

val ConfettiPalette = listOf(
    Color(0xFFFF5E7E), Color(0xFF4EABCD), Color(0xFFF0A634),
    Color(0xFF49977C), Color(0xFF994CA1), Color(0xFFFFC83D)
)

fun contrastOn(color: Color): Color =
    if (color.luminance() > 0.55f) Color.Black.copy(alpha = 0.78f) else Color.White

@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btnScale"
    )
    val container =
        if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val content =
        if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(28.dp),
        color = container,
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = content,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.W600
            )
        }
    }
}

@Composable
fun GameTopBar(best: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BestChip(best)
    }
}

@Composable
fun BestChip(best: Int) {
    Surface(
        shape = CircleShape,
        color = GameGold.copy(alpha = 0.16f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = GameGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "رکورد ${best.toFarsiNumber()}",
                style = MaterialTheme.typography.labelMedium,
                color = GameGold
            )
        }
    }
}

@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onBackground,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun StarRow(stars: Int, modifier: Modifier = Modifier, total: Int = 5, size: Dp = 30.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) { i ->
            val scale = remember { Animatable(0f) }
            LaunchedEffect(stars) {
                scale.snapTo(0f)
                delay(110L * i)
                scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (i < stars) GameGold else Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
        }
    }
}

@Composable
fun CountdownRing(
    progress: Float,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = color.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label,
            color = color,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GlowOrbs(modifier: Modifier = Modifier, colors: List<Color>) {
    val transition = rememberInfiniteTransition(label = "orbs")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing)),
        label = "orbPhase"
    )
    Canvas(modifier) {
        val r = size.minDimension * 0.6f
        colors.forEachIndexed { i, c ->
            val a = phase + i * 2.1f
            val center = Offset(
                size.width * (0.5f + 0.34f * cos(a)),
                size.height * (0.5f + 0.28f * sin(a + i))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c.copy(alpha = 0.40f), Color.Transparent),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
    }
}

@Composable
fun BouncingRow(colors: List<Color>, size: Dp, labels: List<String>? = null) {
    val transition = rememberInfiniteTransition(label = "bounce")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEachIndexed { i, c ->
            val lift by transition.animateFloat(
                initialValue = 0f,
                targetValue = -14f,
                animationSpec = infiniteRepeatable(
                    animation = tween(650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(i * 90)
                ),
                label = "b$i"
            )
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer { translationY = lift * density }
                    .clip(CircleShape)
                    .background(c),
                contentAlignment = Alignment.Center
            ) {
                labels?.getOrNull(i)?.let {
                    Text(it, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val isRect: Boolean,
)

@Composable
fun ConfettiBurst(modifier: Modifier = Modifier, trigger: Int, colors: List<Color> = ConfettiPalette) {
    val progress = remember { Animatable(1f) }
    val particles = remember(trigger) {
        List(52) {
            Particle(
                angle = Random.nextFloat() * 2f * PI.toFloat(),
                speed = 0.25f + Random.nextFloat() * 0.75f,
                size = 4f + Random.nextFloat() * 6f,
                color = colors.random(),
                isRect = Random.nextBoolean()
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1500, easing = LinearOutSlowInEasing))
        }
    }
    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height * 0.38f
        particles.forEach { p ->
            val dist = p.speed * size.minDimension * 0.7f * t
            val x = cx + cos(p.angle) * dist
            val y = cy + sin(p.angle) * dist + 0.55f * size.minDimension * t * t
            val c = p.color.copy(alpha = (1f - t).coerceIn(0f, 1f))
            val px = p.size.dp.toPx()
            if (p.isRect) {
                drawRect(c, topLeft = Offset(x, y), size = Size(px, px * 0.6f))
            } else {
                drawCircle(c, radius = px / 2f, center = Offset(x, y))
            }
        }
    }
}

@Composable
fun FloatingDelta(id: Int, text: String, color: Color, modifier: Modifier = Modifier) {
    val t = remember { Animatable(1f) }
    LaunchedEffect(id) {
        if (id > 0) {
            t.snapTo(0f)
            t.animateTo(1f, tween(900))
        }
    }
    if (t.value < 1f) {
        Text(
            text = text,
            color = color.copy(alpha = 1f - t.value),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = modifier.graphicsLayer { translationY = -70f * t.value }
        )
    }
}
