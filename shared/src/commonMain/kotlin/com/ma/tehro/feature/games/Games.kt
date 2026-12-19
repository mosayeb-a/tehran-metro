package com.ma.tehro.feature.games

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ma.tehro.common.ui.Appbar
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.coroutines.FlowSettings
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val KEY_BEST_COLOR = "best_color_lab"
private const val KEY_BEST_GLOW = "best_glow_memory"
private const val GAME_COUNT = 2

@OptIn(ExperimentalSettingsApi::class)
@Composable
fun Games(onBack: () -> Unit) {
    val settings: FlowSettings = koinInject()
    val scope = rememberCoroutineScope()

    val colorLab = remember {
        ColorLabState { best -> scope.launch { settings.putInt(KEY_BEST_COLOR, best) } }
    }
    val glow = remember {
        GlowMemoryState { best -> scope.launch { settings.putInt(KEY_BEST_GLOW, best) } }
    }

    LaunchedEffect(Unit) {
        colorLab.best = settings.getInt(KEY_BEST_COLOR, 0)
        glow.best = settings.getInt(KEY_BEST_GLOW, 0)
    }

    val pagerState = rememberPagerState(pageCount = { GAME_COUNT })

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Appbar(
                fa = "بازی‌ها",
                en = "mini games",
                onBackClick = onBack
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp)
                ) {
                    when (page) {
                        0 -> ColorLabGame(colorLab)
                        else -> GlowMemoryGame(glow)
                    }
                }
            }

            PagerDots(
                count = GAME_COUNT,
                current = pagerState.currentPage,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
            )
        }
    }
}

@Composable
private fun PagerDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(count) { i ->
            val selected = i == current
            val h = animateDpAsState(if (selected) 22.dp else 6.dp, label = "dot").value
            Box(
                Modifier
                    .width(6.dp)
                    .height(h)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.onBackground.copy(alpha = if (selected) 0.9f else 0.3f)
                    )
            )
        }
    }
}
