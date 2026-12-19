package com.ma.tehro.feature.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.toFarsiNumber
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private const val GLOW_LIVES = 3
private val GlowCyan = Color(0xFF4EABCD)

enum class GlowPhase { Intro, Showing, Input, Cleared, Failed, Over }

private fun glowRank(clearedLevels: Int) = when {
    clearedLevels >= 10 -> "حافظه‌ی فیل"
    clearedLevels >= 7 -> "نابغه"
    clearedLevels >= 4 -> "تیزبین"
    else -> "تازه‌کار"
}

@Stable
class GlowMemoryState(private val onNewBest: (Int) -> Unit) {
    var phase by mutableStateOf(GlowPhase.Intro)
    var level by mutableIntStateOf(1)
    var pattern by mutableStateOf<Set<Int>>(emptySet())
    var tapped by mutableStateOf<Set<Int>>(emptySet())
    var wrong by mutableStateOf<Set<Int>>(emptySet())
    var litOn by mutableStateOf(false)
    var lives by mutableIntStateOf(GLOW_LIVES)
    var score by mutableIntStateOf(0)
    var best by mutableIntStateOf(0)
    var isNewBest by mutableStateOf(false)
    var confettiTrigger by mutableIntStateOf(0)
    var roundId by mutableIntStateOf(0)
    var shakeId by mutableIntStateOf(0)

    val gridSize: Int get() = if (level <= 4) 3 else 4
    val clearedLevels: Int get() = level - 1

    fun start() {
        level = 1
        score = 0
        lives = GLOW_LIVES
        isNewBest = false
        beginRound()
    }

    private fun beginRound() {
        val cells = gridSize * gridSize
        val count = if (gridSize == 3) min(level + 2, 6) else min(level + 2, 13)
        pattern = (0 until cells).shuffled().take(count).toSet()
        tapped = emptySet()
        wrong = emptySet()
        litOn = false
        phase = GlowPhase.Showing
        roundId++
    }

    fun beginInput() {
        if (phase == GlowPhase.Showing) phase = GlowPhase.Input
    }

    fun tap(i: Int) {
        if (phase != GlowPhase.Input || i in tapped || i in wrong) return
        if (i in pattern) {
            tapped = tapped + i
            if (tapped.size == pattern.size) {
                score += 10 * level + lives * 5
                if (level % 3 == 0) confettiTrigger++
                phase = GlowPhase.Cleared
            }
        } else {
            wrong = wrong + i
            lives--
            shakeId++
            if (lives <= 0) phase = GlowPhase.Failed
        }
    }

    fun nextLevel() {
        if (phase != GlowPhase.Cleared) return
        level++
        beginRound()
    }

    fun finish() {
        if (phase != GlowPhase.Failed) return
        phase = GlowPhase.Over
        if (score > best) {
            best = score
            isNewBest = true
            onNewBest(score)
            confettiTrigger++
        }
    }
}

@Composable
fun GlowMemoryGame(state: GlowMemoryState, modifier: Modifier = Modifier) {
    LaunchedEffect(state.roundId) {
        if (state.phase == GlowPhase.Showing) {
            state.litOn = false
            delay(700)
            state.litOn = true
            delay(1100L + state.pattern.size * 120L)
            state.litOn = false
            delay(350)
            state.beginInput()
        }
    }

    LaunchedEffect(state.phase) {
        when (state.phase) {
            GlowPhase.Cleared -> {
                delay(850)
                state.nextLevel()
            }
            GlowPhase.Failed -> {
                delay(1600)
                state.finish()
            }
            else -> Unit
        }
    }

    val screen = when (state.phase) {
        GlowPhase.Intro -> 0
        GlowPhase.Over -> 2
        else -> 1
    }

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
                targetState = screen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280))) togetherWith
                            fadeOut(tween(140))
                },
                label = "glowScreen"
            ) { s ->
                when (s) {
                    0 -> GlowIntro(onStart = state::start)
                    1 -> GlowPlaying(state)
                    else -> GlowOver(state)
                }
            }
        }
        ConfettiBurst(Modifier.fillMaxSize(), state.confettiTrigger)
    }
}

@Composable
private fun GlowIntro(onStart: () -> Unit) {
    var lit by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            lit = Random.nextInt(9)
            delay(520)
        }
    }
    Box(Modifier.fillMaxSize()) {
        GlowOrbs(
            modifier = Modifier.fillMaxSize(),
            colors = listOf(GlowCyan, Color(0xFF994CA1), Color(0xFFF0A634))
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { c ->
                            val i = r * 3 + c
                            val color by animateColorAsState(
                                targetValue = if (i == lit) GlowCyan
                                else MaterialTheme.colorScheme.primaryContainer,
                                animationSpec = tween(250),
                                label = "introCell"
                            )
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "کدوم‌ها روشن شد؟",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "چند تا کاشی برای چند لحظه روشن می‌شن. حفظشون کن و بعد همونا رو بزن. هر اشتباه یه قلب ازت می‌گیره، ولی هر مرحله سخت‌تر می‌شه!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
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
private fun GlowPlaying(state: GlowMemoryState) {
    val animatedScore by animateIntAsState(state.score, tween(300), label = "glowScore")
    val status = when (state.phase) {
        GlowPhase.Showing -> "الگو رو حفظ کن…"
        GlowPhase.Input -> "حالا بزن! ${(state.pattern.size - state.tapped.size).toFarsiNumber()} تا مونده"
        GlowPhase.Cleared -> "آفرین، درست بود!"
        GlowPhase.Failed -> "اینا رو جا انداختی…"
        else -> ""
    }
    val statusColor = when (state.phase) {
        GlowPhase.Cleared -> GameGreen
        GlowPhase.Failed -> GameRed
        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(GLOW_LIVES) { i ->
                    val alive = i < state.lives
                    val s by animateFloatAsState(
                        targetValue = if (alive) 1f else 0.7f,
                        animationSpec = spring(Spring.DampingRatioMediumBouncy),
                        label = "heart"
                    )
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = if (alive) GameRed else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = s
                                scaleY = s
                            }
                    )
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "مرحله ${state.level.toFarsiNumber()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = animatedScore.toFarsiNumber(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "امتیاز",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = status,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W600,
            color = statusColor
        )
        Spacer(Modifier.height(18.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val side = if (maxWidth < maxHeight) maxWidth else maxHeight
            GlowGrid(state, Modifier.size(side))
        }
    }
}

@Composable
private fun GlowGrid(state: GlowMemoryState, modifier: Modifier = Modifier) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state.shakeId) {
        if (state.shakeId > 0) {
            repeat(2) {
                shake.animateTo(12f, tween(40))
                shake.animateTo(-12f, tween(40))
            }
            shake.animateTo(0f, tween(40))
        }
    }
    val n = state.gridSize
    Column(
        modifier = modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(n) { r ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(n) { c ->
                    val i = r * n + c
                    val showing = state.phase == GlowPhase.Showing && state.litOn && i in state.pattern
                    val lit = showing || i in state.tapped
                    val missed = state.phase == GlowPhase.Failed && i in state.pattern && i !in state.tapped
                    GlowCell(
                        lit = lit,
                        wrong = i in state.wrong,
                        missed = missed,
                        enabled = state.phase == GlowPhase.Input,
                        onClick = { state.tap(i) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun GlowCell(
    lit: Boolean,
    wrong: Boolean,
    missed: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = MaterialTheme.colorScheme.primaryContainer
    val target = when {
        wrong -> GameRed
        lit -> GlowCyan
        missed -> GameGold.copy(alpha = 0.75f)
        else -> base
    }
    val color by animateColorAsState(target, tween(160), label = "cell")
    val scale by animateFloatAsState(
        targetValue = when {
            lit -> 1.07f
            wrong -> 0.92f
            else -> 1f
        },
        animationSpec = spring(Spring.DampingRatioMediumBouncy),
        label = "cellScale"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(22.dp),
        color = color,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    if (lit || missed) {
                        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent))
                    } else {
                        Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )
    }
}

@Composable
private fun GlowOver(state: GlowMemoryState) {
    val animated by animateIntAsState(state.score, tween(1000), label = "glowFinal")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (state.isNewBest) "رکورد جدید!" else "قلب‌هات تموم شد",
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
            text = "امتیاز",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(14.dp))
        Surface(shape = CircleShape, color = GlowCyan.copy(alpha = 0.2f)) {
            Text(
                text = "رتبه: ${glowRank(state.clearedLevels)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W600,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile(state.clearedLevels.toFarsiNumber(), "مرحله‌ی موفق", Modifier.weight(1f), GameGreen)
            StatTile(state.best.toFarsiNumber(), "بهترین امتیاز", Modifier.weight(1f), GameGold)
        }
        Spacer(Modifier.height(26.dp))
        GameButton(
            text = "دوباره",
            onClick = state::start,
            icon = Icons.Rounded.Replay,
            modifier = Modifier.fillMaxWidth(0.75f)
        )
    }
}
