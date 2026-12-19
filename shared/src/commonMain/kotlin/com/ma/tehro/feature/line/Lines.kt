package com.ma.tehro.feature.line

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ma.tehro.common.LineEndpoints
import com.ma.tehro.common.getLineColorByNumber
import com.ma.tehro.common.getWindowHeight
import com.ma.tehro.common.ui.Appbar
import com.ma.tehro.common.ui.ExtendableFab
import com.ma.tehro.feature.line.components.BranchSelectionDialog
import com.ma.tehro.feature.line.components.DrawerContent
import com.ma.tehro.feature.line.components.LineItem
import com.ma.thero.resources.Res
import com.ma.thero.resources.route
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Lines(
    modifier: Modifier = Modifier,
    lines: List<Int>,
    onFindPathClicked: () -> Unit,
    onlineClick: (line: Int, seeBranchStations: Boolean) -> Unit,
    onMapClick: () -> Unit,
    onSubmitFeedbackClick: () -> Unit,
    onPathFinderClick: () -> Unit,
    onMetroMapClick: () -> Unit,
    onMoreClick: () -> Unit,
    onMetroGuideClick: () -> Unit,
    onSearchClick: () -> Unit,
    onGamesClick: () -> Unit = {},
) {
    val screenHeight = getWindowHeight()

    val itemHeight = remember(screenHeight, lines.size) {
        ((screenHeight / (lines.size + 1)) * 1.2f)
            .coerceAtLeast(74.dp)
    }

    val lazyListState = rememberLazyListState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    var showBranchDialog by remember { mutableStateOf(false) }
    var selectedLine by remember { mutableStateOf<Int?>(null) }

//    BackHandler(enabled = drawerState.isOpen) {
//        coroutineScope.launch { drawerState.close() }
//    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                onCityMapClick = {
                    coroutineScope.launch { drawerState.close() }
                    onMapClick()
                },
                onSubmitFeedbackClick = {
                    coroutineScope.launch { drawerState.close() }
                    onSubmitFeedbackClick()
                },
                onPathFinderClick = {
                    coroutineScope.launch { drawerState.close() }
                    onPathFinderClick()
                },
                onMetroMapClick = {
                    coroutineScope.launch { drawerState.close() }
                    onMetroMapClick()
                },
                onMoreClick = {
                    coroutineScope.launch { drawerState.close() }
                    onMoreClick()
                },
                onMetroGuideClick = {
                    coroutineScope.launch { drawerState.close() }
                    onMetroGuideClick()
                },
                onGamesClick = {
                    coroutineScope.launch { drawerState.close() }
                    onGamesClick()
                },
            )
        }
    ) {
        Scaffold(
            modifier = modifier,
            topBar = {
                Appbar(
                    modifier = Modifier.fillMaxWidth(),
                    fa = "فهرست خطوط",
                    en = "lines list",
                    startIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch { drawerState.open() }
                                },
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "باز کردن منو"
                                )
                            }
                            IconButton(
                                onClick = onSearchClick,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "جستجوی ایستگاه"
                                )
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                ExtendableFab(
                    lazyListState = lazyListState,
                    containerColor = MaterialTheme.colorScheme.primary,
                    iconRes = Res.drawable.route,
                    faText = "مسیریابی",
                    enText = "ROUTING",
                    onClick = onFindPathClicked,
                    textColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        ) { innerPadding ->
            LazyColumn(
                state = lazyListState,
                contentPadding = innerPadding
            ) {
                items(lines, key = { it }) { line ->
                    LineItem(
                        lineNumber = line,
                        lineColor = getLineColorByNumber(line),
                        onClick = {
                            if (LineEndpoints.hasBranch(line)) {
                                selectedLine = line
                                showBranchDialog = true
                            } else {
                                onlineClick(line, false)
                            }
                        },
                        itemHeight = itemHeight
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(itemHeight - (itemHeight / 4)))
                }
            }
        }

        if (showBranchDialog && selectedLine != null) {
            BranchSelectionDialog(
                line = selectedLine!!,
                onDismiss = { showBranchDialog = false },
                onSelect = { useBranch ->
                    onlineClick(selectedLine!!, useBranch)
                    showBranchDialog = false
                }
            )
        }
    }
}