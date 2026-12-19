package com.ma.tehro.feature.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.toFarsiNumber
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

const val COLOR_ROUNDS = 5
private const val MEMORIZE_MS = 3000L

enum class ColorPhase { Intro, Memorize, Recreate, Reveal, Summary }

data class Hsv(val h: Float, val s: Float, val v: Float) {
    fun toColor(): Color =
        Color.hsv(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
}

data class RoundResult(val target: Hsv, val guess: Hsv, val score: Int)

private fun colorScore(a: Hsv, b: Hsv): Int {
    val ca = a.toColor()
    val cb = b.toColor()
    val dr = ca.red - cb.red
    val dg = ca.green - cb.green
    val db = ca.blue - cb.blue
    val dist = sqrt(dr * dr + dg * dg + db * db)
    val acc = (1f - dist / sqrt(3f) * 3.2f).coerceIn(0f, 1f)
    return (acc.pow(1.3f) * 100f).roundToInt()
}

private fun hueDiff(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

private fun accuracies(t: Hsv, g: Hsv): Triple<Float, Float, Float> = Triple(
    (1f - hueDiff(t.h, g.h) / 50f).coerceIn(0f, 1f),
    (1f - abs(t.s - g.s) / 0.5f).coerceIn(0f, 1f),
    (1f - abs(t.v - g.v) / 0.5f).coerceIn(0f, 1f),
)

private fun starsFor(score: Int) = when {
    score >= 95 -> 5
    score >= 85 -> 4
    score >= 70 -> 3
    score >= 50 -> 2
    score >= 30 -> 1
    else -> 0
}

private fun ratingFa(score: Int) = when {
    score >= 95 -> "بی‌نقص! چشمت لیزره"
    score >= 85 -> "عالی بود"
    score >= 70 -> "خیلی خوب"
    score >= 50 -> "بد نیست"
    score >= 30 -> "نزدیک شدی"
    else -> "دور بود، دفعه بعد!"
}

@Stable
class ColorLabState(private val onNewBest: (Int) -> Unit) {
    var phase by mutableStateOf(ColorPhase.Intro)
    var round by mutableIntStateOf(0)
    var target by mutableStateOf(Hsv(200f, 0.6f, 0.8f))
    var guess by mutableStateOf(Hsv(180f, 0.5f, 0.5f))
    var best by mutableIntStateOf(0)
    var isNewBest by mutableStateOf(false)
    var confettiTrigger by mutableIntStateOf(0)
    val results = mutableStateListOf<RoundResult>()

    val total: Int get() = results.sumOf { it.score }

    fun start() {
        results.clear()
        round = 0
        isNewBest = false
        nextRound()
    }

    private fun nextRound() {
        target = Hsv(
            h = Random.nextFloat() * 360f,
            s = 0.3f + Random.nextFloat() * 0.7f,
            v = 0.35f + Random.nextFloat() * 0.65f
        )
        guess = Hsv(180f, 0.5f, 0.5f)
        phase = ColorPhase.Memorize
    }

    fun finishMemorize() {
        if (phase == ColorPhase.Memorize) phase = ColorPhase.Recreate
    }

    fun submit() {
        if (phase != ColorPhase.Recreate) return
        val s = colorScore(target, guess)
        results.add(RoundResult(target, guess, s))
        if (s >= 90) confettiTrigger++
        phase = ColorPhase.Reveal
    }

    fun advance() {
        if (round + 1 >= COLOR_ROUNDS) {
            finish()
        } else {
            round++
            nextRound()
        }
    }

    private fun finish() {
        phase = ColorPhase.Summary
        val t = total
        if (t > best) {
            best = t
            isNewBest = true
            onNewBest(t)
        }
        if (isNewBest || t >= 400) confettiTrigger++
    }
}

@Composable
fun ColorLabGame(
    state: ColorLabState,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GameTopBar(best = state.best)
            Spacer(Modifier.height(10.dp))
            AnimatedContent(
                targetState = state.phase,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280))) togetherWith
                            fadeOut(tween(140))
                },
                label = "colorPhase"
            ) { phase ->
                when (phase) {
                    ColorPhase.Intro -> ColorIntro(onStart = state::start)
                    ColorPhase.Memorize -> MemorizePanel(state)
                    ColorPhase.Recreate -> RecreatePanel(state)
                    ColorPhase.Reveal -> RevealPanel(state)
                    ColorPhase.Summary -> SummaryPanel(state)
                }
            }
        }
        ConfettiBurst(Modifier.fillMaxSize(), state.confettiTrigger)
    }
}

@Composable
private fun ColorIntro(onStart: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        GlowOrbs(
            modifier = Modifier.fillMaxSize(),
            colors = listOf(Color(0xFFFF5E7E), Color(0xFF4EABCD), Color(0xFFF0A634))
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BouncingRow(
                colors = (0..6).map { Color.hsv(it * 55f, 0.85f, 1f) },
                size = 34.dp
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = "رنگ رو یادته؟",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "یه رنگ رو فقط ۳ ثانیه می‌بینی؛ بعدش باید از حافظه بازسازیش کنی. ۵ مرحله، حداکثر ۵۰۰ امتیاز.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepChip("۱", "حفظ کن")
                    StepChip("۲", "بازسازی کن")
                    StepChip("۳", "امتیاز بگیر")
                }
            }
            Spacer(Modifier.height(32.dp))
            GameButton(
                text = "بزن بریم",
                onClick = onStart,
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth(0.75f)
            )
        }
    }
}

@Composable
private fun StepChip(number: String, text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = number,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun RoundPips(current: Int, total: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { i ->
            val w by animateDpAsState(if (i == current) 28.dp else 10.dp, label = "pip")
            Box(
                Modifier
                    .width(w)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(
                        if (i <= current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                    )
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "مرحله ${(current + 1).toFarsiNumber()} از ${total.toFarsiNumber()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun MemorizePanel(state: ColorLabState) {
    var remaining by remember { mutableLongStateOf(MEMORIZE_MS) }

    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (remaining > 0) {
            val now = withFrameMillis { it }
            remaining = (MEMORIZE_MS - (now - start)).coerceAtLeast(0L)
        }
        state.finishMemorize()
    }

    val color = state.target.toColor()
    val onColor = contrastOn(color)
    val breathe = rememberInfiniteTransition(label = "breathe")
    val pulse by breathe.animateFloat(
        initialValue = 1f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        RoundPips(state.round, COLOR_ROUNDS)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
                .clip(RoundedCornerShape(40.dp))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "این رنگ رو خوب نگاه کن",
                    color = onColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(20.dp))
                CountdownRing(
                    progress = remaining / MEMORIZE_MS.toFloat(),
                    label = ((remaining + 999) / 1000).toInt().toFarsiNumber(),
                    color = onColor
                )
            }
        }
    }
}

@Composable
private fun GradientSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    brush: Brush,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(brush)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                )
                Slider(
                    value = value,
                    onValueChange = onChange,
                    valueRange = range,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun RecreatePanel(state: ColorLabState) {
    val guess = state.guess
    val animated by animateColorAsState(guess.toColor(), tween(90), label = "guess")
    val hueBrush = remember {
        Brush.horizontalGradient((0..6).map { Color.hsv((it * 60f).coerceAtMost(360f), 1f, 1f) })
    }
    val satBrush = remember(guess.h, guess.v) {
        Brush.horizontalGradient(
            listOf(Color.hsv(guess.h, 0f, guess.v), Color.hsv(guess.h, 1f, guess.v))
        )
    }
    val briBrush = remember(guess.h, guess.s) {
        Brush.horizontalGradient(
            listOf(Color.hsv(guess.h, guess.s, 0f), Color.hsv(guess.h, guess.s, 1f))
        )
    }
    val onGuess = contrastOn(animated)

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        RoundPips(state.round, COLOR_ROUNDS)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .heightIn(min = 90.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(animated),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("؟", color = onGuess.copy(alpha = 0.45f), fontSize = 54.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "رنگی که دیدی رو بازسازی کن",
                    color = onGuess.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        GradientSlider("رنگ‌مایه", guess.h, 0f..360f, hueBrush) {
            state.guess = state.guess.copy(h = it)
        }
        GradientSlider("شدت رنگ", guess.s, 0f..1f, satBrush) {
            state.guess = state.guess.copy(s = it)
        }
        GradientSlider("روشنایی", guess.v, 0f..1f, briBrush) {
            state.guess = state.guess.copy(v = it)
        }
        Spacer(Modifier.height(10.dp))
        GameButton(
            text = "ثبت رنگ",
            onClick = state::submit,
            icon = Icons.Rounded.Check,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Swatch(label: String, color: Color, shape: RoundedCornerShape, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = label,
            color = contrastOn(color),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.W600,
            modifier = Modifier.padding(bottom = 14.dp)
        )
    }
}

@Composable
private fun AccuracyBar(label: String, accuracy: Float) {
    val anim by animateFloatAsState(accuracy, tween(800, delayMillis = 300), label = "bar")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${(accuracy * 100).roundToInt().toFarsiNumber()}٪",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
            modifier = Modifier.width(44.dp)
        )
        Box(
            Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(anim.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(lerp(GameRed, GameGreen, anim.coerceIn(0f, 1f)))
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.End,
            modifier = Modifier.width(70.dp)
        )
    }
}

@Composable
private fun RevealPanel(state: ColorLabState) {
    val r = state.results.lastOrNull() ?: return
    val isLast = state.round + 1 >= COLOR_ROUNDS
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
    }
    val scoreAnim by animateIntAsState(r.score, tween(900), label = "score")
    val (hAcc, sAcc, vAcc) = accuracies(r.target, r.guess)
    val ringColor = lerp(GameRed, GameGreen, r.score / 100f)

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        RoundPips(state.round, COLOR_ROUNDS)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 120.dp, max = 220.dp)
        ) {
            Row(Modifier.fillMaxSize()) {
                Swatch(
                    label = "رنگ اصلی",
                    color = r.target.toColor(),
                    shape = RoundedCornerShape(36.dp, 8.dp, 8.dp, 36.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = -(1f - appear.value) * 90f
                            alpha = appear.value.coerceIn(0f, 1f)
                        }
                )
                Spacer(Modifier.width(4.dp))
                Swatch(
                    label = "رنگ تو",
                    color = r.guess.toColor(),
                    shape = RoundedCornerShape(8.dp, 36.dp, 36.dp, 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = (1f - appear.value) * 90f
                            alpha = appear.value.coerceIn(0f, 1f)
                        }
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(86.dp)
                    .graphicsLayer {
                        scaleX = appear.value
                        scaleY = appear.value
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .border(5.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = scoreAnim.toFarsiNumber(),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        StarRow(stars = starsFor(r.score))
        Spacer(Modifier.height(6.dp))
        Text(
            text = ratingFa(r.score),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AccuracyBar("رنگ‌مایه", hAcc)
            AccuracyBar("شدت رنگ", sAcc)
            AccuracyBar("روشنایی", vAcc)
        }
        Spacer(Modifier.height(16.dp))
        GameButton(
            text = if (isLast) "نتیجه نهایی" else "مرحله بعد",
            onClick = state::advance,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SummaryPanel(state: ColorLabState) {
    val total = state.total
    val animated by animateIntAsState(total, tween(1200), label = "total")
    val avg = total / COLOR_ROUNDS

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (state.isNewBest) "رکورد جدید!" else "تموم شد!",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (state.isNewBest) GameGold else MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = animated.toFarsiNumber(),
            fontSize = 72.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "از ${(COLOR_ROUNDS * 100).toFarsiNumber()} امتیاز",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(12.dp))
        StarRow(stars = starsFor(avg), size = 34.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = ratingFa(avg),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            state.results.forEach { res ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(res.target.toColor())
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(res.guess.toColor())
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = res.score.toFarsiNumber(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                    )
                }
            }
        }
        Spacer(Modifier.height(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton(
                text = "دوباره",
                onClick = state::start,
                icon = Icons.Rounded.Replay,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
