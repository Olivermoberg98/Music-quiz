package com.example.musikquiz.ui.categories

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.musikquiz.Category
import com.example.musikquiz.R
import com.example.musikquiz.ui.theme.BottomDock
import com.example.musikquiz.ui.theme.Ink
import com.example.musikquiz.ui.theme.MusikQuizTheme
import kotlinx.coroutines.launch

/** Connects [CategoriesScreen] to the ViewModel: state, snackbars and playback effects. */
@Composable
fun CategoriesRoute(
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
    onPlayTrack: (uri: String) -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        val scope = this
        viewModel.effects.collect { effect ->
            when (effect) {
                is CategoriesEffect.PlayTrack -> onPlayTrack(effect.uri)
                is CategoriesEffect.ShowMessage -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        context.getString(effect.message, *effect.args.toTypedArray())
                    )
                }
                CategoriesEffect.PlayedSongsReset -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result =
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.categories_reset_done),
                            actionLabel = context.getString(R.string.undo),
                            duration = SnackbarDuration.Long
                        )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoResetPlayedSongs()
                }
            }
        }
    }

    CategoriesScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onCategoryClick = viewModel::onCategoryClicked,
        onSaveEnabled = viewModel::saveEnabledCategories,
        onResetPlayed = viewModel::resetPlayedSongs,
        onTogglePlayPause = onTogglePlayPause
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onCategoryClick: (Category) -> Unit,
    onSaveEnabled: (Set<String>) -> Unit,
    onResetPlayed: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showManageSheet by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        // Transparent to show the stage backdrop, so the text color must be set explicitly
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.categories_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_ms_arrow_back),
                            stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showManageSheet = true },
                        enabled = state.allCategories.isNotEmpty()
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_ms_tune),
                            stringResource(R.string.categories_manage)
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                painterResource(R.drawable.ic_ms_more_vert),
                                stringResource(R.string.more_options)
                            )
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = {
                            menuExpanded =
                                false
                        }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.categories_reset)) },
                                leadingIcon = {
                                    Icon(painterResource(R.drawable.ic_ms_restart_alt), null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onResetPlayed()
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { NowPlayingBar(state.nowPlaying, state.isPaused, onTogglePlayPause) }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            state.tiles.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.categories_none_found),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                ) {
                    items(state.tiles, key = { it.category.name }) { tile ->
                        CategoryTileCard(
                            tile = tile,
                            isPlaying = state.nowPlaying?.categoryName == tile.category.name,
                            onClick = { onCategoryClick(tile.category) }
                        )
                    }
                }
            }
        }
    }

    if (showManageSheet) {
        ManageCategoriesSheet(
            allCategories = state.allCategories,
            enabled = state.enabledNames,
            onDismiss = { showManageSheet = false },
            onSave = {
                onSaveEnabled(it)
                showManageSheet = false
            }
        )
    }
}

@Composable
private fun CategoryTileCard(tile: CategoryTile, isPlaying: Boolean, onClick: () -> Unit) {
    val color = categoryColor(tile.colorIndex)
    val contentColor = contentColorOn(color)
    // The playing tile lifts a little, so it is easy to see which category is on
    val scale by animateFloatAsState(if (isPlaying) 1.03f else 1f, label = "tileScale")
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = color,
            contentColor = contentColor
        ),
        border = if (isPlaying) BorderStroke(3.dp, Color.White) else null,
        modifier =
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            BasicText(
                text = tile.category.name,
                style = MaterialTheme.typography.headlineSmall.copy(color = contentColor),
                maxLines = 2,
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 26.sp),
                modifier = Modifier.align(Alignment.TopStart).fillMaxWidth()
            )
            Text(
                text =
                tile.totalCount?.let {
                    stringResource(R.string.categories_played_count, tile.playedCount, it)
                }
                    ?: stringResource(
                        R.string.categories_played_count_loading,
                        tile.playedCount
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .clip(RoundedCornerShape(50))
                    .background(contentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            if (isPlaying) {
                Icon(
                    painter = painterResource(R.drawable.ic_ms_graphic_eq),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.align(Alignment.BottomEnd).size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingBar(
    nowPlaying: NowPlaying?,
    isPaused: Boolean,
    onTogglePlayPause: () -> Unit
) {
    BottomDock {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (nowPlaying == null) {
                Text(
                    text = stringResource(R.string.categories_tap_to_play),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            } else {
                val color = categoryColor(nowPlaying.colorIndex)
                Box(
                    modifier = Modifier.size(
                        48.dp
                    ).clip(RoundedCornerShape(16.dp)).background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_ms_graphic_eq),
                        null,
                        tint = contentColorOn(color)
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = nowPlaying.categoryName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = nowPlaying.answer,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            FilledIconButton(
                onClick = onTogglePlayPause,
                enabled = nowPlaying != null,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (isPaused) R.drawable.ic_ms_play_arrow else R.drawable.ic_ms_pause
                    ),
                    contentDescription = stringResource(
                        if (isPaused) R.string.play else R.string.pause
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManageCategoriesSheet(
    allCategories: List<Category>,
    enabled: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    // Opens straight to fully expanded (no half-open state)
    val sheetState =
        rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    var selection by remember { mutableStateOf(enabled) }
    val dismiss: () -> Unit = {
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.categories_manage),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.categories_manage_hint, REQUIRED_CATEGORY_COUNT),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(
                    R.string.categories_selected_count,
                    selection.size,
                    REQUIRED_CATEGORY_COUNT
                ),
                style = MaterialTheme.typography.labelLarge,
                color =
                if (selection.size == REQUIRED_CATEGORY_COUNT) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allCategories.forEach { category ->
                    val selected = category.name in selection
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selection =
                                if (selected) {
                                    selection - category.name
                                } else {
                                    selection +
                                        category.name
                                }
                        },
                        label = { Text(category.name) },
                        leadingIcon =
                        if (selected) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_ms_check),
                                    null,
                                    Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        },
                        // Once 6 are chosen, the rest are disabled until one is deselected
                        enabled = selected || selection.size < REQUIRED_CATEGORY_COUNT
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(selection) },
                    enabled = selection.size == REQUIRED_CATEGORY_COUNT
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

// The six category colors from the original design: blue, pink, yellow, brown, green, orange
// The classic board-game colors (blue, pink, yellow, brown, green, orange) in the same order as
// before, so they still match the board; only the shades are tuned to glow on the dark stage.
private val CategoryColors =
    listOf(0xFF3B82F6, 0xFFEC4899, 0xFFFACC15, 0xFFA0652F, 0xFF22A55B, 0xFFF97316).map { Color(it) }

private fun categoryColor(index: Int): Color = CategoryColors[index % CategoryColors.size]

private fun contentColorOn(color: Color): Color = if (color.luminance() > 0.3f) Ink else Color.White

private val PreviewCategories =
    listOf("70s", "80s & 90s", "Melodifestivalen", "Christmas", "Countries", "EDM").map {
        Category(name = it, fileName = "", keyColumn = 3, valueColumn = 0)
    }

@Preview(showBackground = true, backgroundColor = 0xFF0E0B14, heightDp = 800)
@Composable
private fun CategoriesScreenPreview() {
    MusikQuizTheme {
        CategoriesScreen(
            state =
            CategoriesUiState(
                isLoading = false,
                allCategories = PreviewCategories,
                enabledNames = PreviewCategories.map { it.name }.toSet(),
                tiles =
                PreviewCategories.mapIndexed { i, c ->
                    CategoryTile(
                        c,
                        i,
                        playedCount = i * 3,
                        totalCount = if (i ==
                            5
                        ) {
                            null
                        } else {
                            40
                        }
                    )
                },
                nowPlaying = NowPlaying("Melodifestivalen", 2, "Carola"),
                isPaused = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onCategoryClick = {},
            onSaveEnabled = {},
            onResetPlayed = {},
            onTogglePlayPause = {}
        )
    }
}
