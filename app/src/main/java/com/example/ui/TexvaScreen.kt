package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GenerationSnapshot
import com.example.data.GeneratorMode
import com.example.data.RandomSubMode
import com.example.data.TexvaUiState
import com.example.domain.StringGeneratorEngine
import com.example.ui.components.ArrangeConfigCard
import com.example.ui.components.EmptyResultsCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FixedConfigCard
import com.example.ui.components.GeneratingIndicator
import com.example.ui.components.ModeSegmentedSelector
import com.example.ui.components.PaginationBar
import com.example.ui.components.RandomConfigCard
import com.example.ui.components.ResultTokenTile
import com.example.ui.components.ResultsHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.math.BigInteger
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TexvaScreen(
    state: TexvaUiState,
    isDarkTheme: Boolean,
    viewModel: TexvaViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val copySingle: (String) -> Unit = { value ->
        copyToClipboard(context, "texva", value)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.markCopiedItem(value)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(context.getString(R.string.copied_single, value))
        }
    }

    val filteredItems by remember(state.results, state.searchQuery) {
        derivedStateOf {
            val success = state.results as? GenerationSnapshot.Success ?: return@derivedStateOf emptyList()
            val q = state.searchQuery.trim()
            if (q.isEmpty()) success.items else success.items.filter { it.contains(q, ignoreCase = false) }
        }
    }

    val copyAll: () -> Unit = {
        if (filteredItems.isEmpty()) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(context.getString(R.string.copied_empty))
            }
        } else {
            val joined = filteredItems.joinToString(state.copySeparator.delimiter)
            copyToClipboard(context, "texva", joined)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(context.getString(R.string.copied_all, filteredItems.size))
            }
        }
    }

    var isExportingTxt by remember { mutableStateOf(false) }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val successSnapshot = state.results as? GenerationSnapshot.Success ?: return@rememberLauncherForActivityResult
        val itemsSnapshot = filteredItems
        val hasSearch = state.searchQuery.trim().isNotEmpty()
        val delimiter = state.copySeparator.delimiter
        val stateSnapshot = state

        isExportingTxt = true
        scope.launch {
            val exportResult = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("Cannot open output stream")
                    stream.use { os ->
                        BufferedWriter(OutputStreamWriter(os, Charsets.UTF_8)).use { writer ->
                            StringGeneratorEngine.exportToWriter(
                                state = stateSnapshot,
                                currentItems = itemsSnapshot,
                                totalPossible = successSnapshot.totalPossible,
                                isPaged = successSnapshot.isPaged,
                                hasActiveSearch = hasSearch,
                                delimiter = delimiter,
                                writer = writer,
                            )
                        }
                    }
                }
            }
            isExportingTxt = false
            exportResult.onSuccess { (count, isPartial) ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val formatted = StringGeneratorEngine.formatCount(BigInteger.valueOf(count.toLong()))
                val msg = if (isPartial) {
                    context.getString(R.string.saved_txt_partial, formatted)
                } else {
                    context.getString(R.string.saved_txt_success, formatted)
                }
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg)
            }.onFailure {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(context.getString(R.string.saved_txt_error))
            }
        }
    }

    val downloadTxt: () -> Unit = {
        if (filteredItems.isEmpty()) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(context.getString(R.string.copied_empty))
            }
        } else {
            val suggestedName = buildExportFileName(state)
            saveTxtLauncher.launch(suggestedName)
        }
    }

    val shareAll: () -> Unit = {
        if (filteredItems.isNotEmpty()) {
            val joined = filteredItems.joinToString(state.copySeparator.delimiter)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, joined)
            }
            val chooser = Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title))
            context.startActivity(chooser)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isWide = maxWidth >= 840.dp
            val highlightText = if (state.mode == GeneratorMode.FIXED && state.fixedText.isNotEmpty()) {
                state.fixedText
            } else {
                null
            }

            if (isWide) {
                // Canonical two-pane layout for tablets/foldables
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .width(400.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        item {
                            TexvaHeader(
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = { viewModel.toggleDarkTheme(isDarkTheme) },
                            )
                        }
                        item {
                            ControlsColumn(
                                state = state,
                                viewModel = viewModel,
                                onGenerate = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.generate(0)
                                },
                            )
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        val columns = computeColumnCount(maxWidth.value, filteredItems.firstOrNull()?.length ?: 3)
                        val rows = remember(filteredItems, columns) { filteredItems.chunked(columns) }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 28.dp),
                        ) {
                            item {
                                ResultsHeader(
                                    snapshot = state.results,
                                    isSearchVisible = state.isSearchVisible,
                                    searchQuery = state.searchQuery,
                                    copySeparator = state.copySeparator,
                                    onToggleSearch = viewModel::toggleSearchVisibility,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onCopyAll = copyAll,
                                    onDownloadTxt = downloadTxt,
                                    isExportingTxt = isExportingTxt,
                                    onShare = shareAll,
                                    onClear = viewModel::clearResults,
                                    onSelectSeparator = viewModel::setCopySeparator,
                                )
                            }
                            renderResultsBody(
                                snapshot = state.results,
                                rows = rows,
                                columns = columns,
                                highlightText = highlightText,
                                lastCopied = state.lastCopiedItem,
                                onCopySingle = copySingle,
                                onPageChange = viewModel::goToPage,
                            )
                        }
                    }
                }
            } else {
                // Single smooth scrollable column for compact phones
                val columns = computeColumnCount((maxWidth.value - 32f).coerceAtLeast(240f), filteredItems.firstOrNull()?.length ?: 3)
                val rows = remember(filteredItems, columns) { filteredItems.chunked(columns) }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 32.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "header") {
                            TexvaHeader(
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = { viewModel.toggleDarkTheme(isDarkTheme) },
                            )
                        }

                        item(key = "controls") {
                            ControlsColumn(
                                state = state,
                                viewModel = viewModel,
                                onGenerate = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.generate(0)
                                },
                            )
                        }

                        item(key = "results_header") {
                            Spacer(Modifier.height(4.dp))
                            ResultsHeader(
                                snapshot = state.results,
                                isSearchVisible = state.isSearchVisible,
                                searchQuery = state.searchQuery,
                                copySeparator = state.copySeparator,
                                onToggleSearch = viewModel::toggleSearchVisibility,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onCopyAll = copyAll,
                                onDownloadTxt = downloadTxt,
                                isExportingTxt = isExportingTxt,
                                onShare = shareAll,
                                onClear = viewModel::clearResults,
                                onSelectSeparator = viewModel::setCopySeparator,
                            )
                        }

                        renderResultsBody(
                            snapshot = state.results,
                            rows = rows,
                            columns = columns,
                            highlightText = highlightText,
                            lastCopied = state.lastCopiedItem,
                            onCopySingle = copySingle,
                            onPageChange = viewModel::goToPage,
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.renderResultsBody(
    snapshot: GenerationSnapshot,
    rows: List<List<String>>,
    columns: Int,
    highlightText: String?,
    lastCopied: String?,
    onCopySingle: (String) -> Unit,
    onPageChange: (Int) -> Unit,
) {
    when (snapshot) {
        GenerationSnapshot.Idle -> {
            item(key = "empty") { EmptyResultsCard() }
        }
        GenerationSnapshot.Generating -> {
            item(key = "generating") { GeneratingIndicator() }
        }
        is GenerationSnapshot.Error -> {
            item(key = "error") {
                ErrorBanner(message = stringResource(snapshot.messageResId))
            }
        }
        is GenerationSnapshot.Success -> {
            if (rows.isEmpty()) {
                item(key = "no_match") {
                    EmptyResultsCard()
                }
            } else {
                itemsIndexed(
                    items = rows,
                    key = { rowIdx, row -> "r_${snapshot.currentPage}_${rowIdx}_${row.first()}" },
                ) { rowIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEachIndexed { colIdx, item ->
                            ResultTokenTile(
                                value = item,
                                highlightText = highlightText,
                                isCopied = item == lastCopied,
                                onClick = { onCopySingle(item) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("result_tile_${rowIdx}_$colIdx"),
                            )
                        }
                        repeat(columns - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (snapshot.isPaged) {
                    item(key = "pagination") {
                        PaginationBar(
                            currentPage = snapshot.currentPage,
                            totalPages = snapshot.totalPages,
                            onPrev = { onPageChange(snapshot.currentPage - 1) },
                            onNext = { onPageChange(snapshot.currentPage + 1) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TexvaHeader(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TexvaBrandMark(modifier = Modifier.size(38.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("theme_toggle_button"),
        ) {
            Icon(
                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = stringResource(R.string.cd_theme_toggle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun TexvaBrandMark(modifier: Modifier = Modifier) {
    val bgColor = MaterialTheme.colorScheme.primary
    val glyphColor = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier = modifier) {
        drawRoundRect(
            color = bgColor,
            cornerRadius = CornerRadius(size.minDimension * 0.28f, size.minDimension * 0.28f),
        )
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.25f
        val stroke = size.minDimension * 0.10f
        for (i in 0 until 3) {
            val angle = Math.toRadians((i * 60 + 90).toDouble())
            val dx = (cos(angle) * radius).toFloat()
            val dy = (sin(angle) * radius).toFloat()
            drawLine(
                color = glyphColor,
                start = Offset(cx - dx, cy - dy),
                end = Offset(cx + dx, cy + dy),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun ControlsColumn(
    state: TexvaUiState,
    viewModel: TexvaViewModel,
    onGenerate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModeSegmentedSelector(
            selectedMode = state.mode,
            onSelectMode = viewModel::selectMode,
        )

        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "mode_card_transition",
        ) { mode ->
            when (mode) {
                GeneratorMode.RANDOM -> RandomConfigCard(
                    state = state,
                    onLengthChange = viewModel::setRandomLength,
                    onSubModeChange = viewModel::setRandomSubMode,
                    onQuantityChange = viewModel::setQuantityText,
                    onStepQuantity = viewModel::stepQuantity,
                    onQuickQuantity = viewModel::setQuickQuantity,
                    onToggleLower = viewModel::togglePoolLower,
                    onToggleUpper = viewModel::togglePoolUpper,
                    onToggleDigits = viewModel::togglePoolDigits,
                    onCustomCharsChange = viewModel::setPoolCustomChars,
                    onAllowRepeatChange = viewModel::setAllowRepeatInString,
                    onEnsureUniqueChange = viewModel::setEnsureUniqueResults,
                )
                GeneratorMode.ARRANGE -> ArrangeConfigCard(
                    state = state,
                    onInputChange = viewModel::setArrangeInput,
                    onIgnoreSpacesChange = viewModel::setArrangeIgnoreSpaces,
                    onAllowRepeatChange = viewModel::setArrangeAllowRepeat,
                    onOutputLengthChange = viewModel::setArrangeOutputLength,
                )
                GeneratorMode.FIXED -> FixedConfigCard(
                    state = state,
                    onLengthChange = viewModel::setFixedLength,
                    onFixedTextChange = viewModel::setFixedText,
                    onSlotSelect = viewModel::setFixedSlotIndex,
                    onCustomFillChange = viewModel::setFixedCustomFill,
                    onToggleLower = viewModel::togglePoolLower,
                    onToggleUpper = viewModel::togglePoolUpper,
                    onToggleDigits = viewModel::togglePoolDigits,
                    onAllowRepeatChange = viewModel::setFixedAllowRepeat,
                )
            }
        }

        // Live mathematical estimate + primary Generate button
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val errorRes = state.validationErrorResId
                if (errorRes != null) {
                    Text(
                        text = stringResource(errorRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.total_possible_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = StringGeneratorEngine.formatCount(state.estimatedTotal),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (state.mode == GeneratorMode.FIXED) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.testTag("estimated_total_text"),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                val isGenerating = state.results is GenerationSnapshot.Generating
                Button(
                    onClick = onGenerate,
                    enabled = errorRes == null && !isGenerating,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.mode == GeneratorMode.FIXED) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("generate_button"),
                ) {
                    Icon(
                        imageVector = if (state.mode == GeneratorMode.RANDOM && state.randomSubMode == RandomSubMode.SAMPLE) {
                            Icons.Rounded.Shuffle
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGenerating) {
                            stringResource(R.string.generating_action)
                        } else {
                            stringResource(R.string.generate_action)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

private fun computeColumnCount(availableWidthDp: Float, sampleLength: Int): Int {
    val minTileWidth = when {
        sampleLength <= 3 -> 78f
        sampleLength == 4 -> 90f
        sampleLength == 5 -> 104f
        sampleLength in 6..8 -> 136f
        sampleLength in 9..11 -> 172f
        else -> 216f
    }
    val gap = 8f
    return ((availableWidthDp + gap) / (minTileWidth + gap)).toInt().coerceIn(1, 6)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun buildExportFileName(state: TexvaUiState): String {
    val stamp = System.currentTimeMillis() % 100_000
    return when (state.mode) {
        GeneratorMode.RANDOM -> "texva_${state.randomLength}kytu_$stamp.txt"
        GeneratorMode.ARRANGE -> "texva_sapxep_$stamp.txt"
        GeneratorMode.FIXED -> "texva_codinh_${state.fixedLength}kytu_$stamp.txt"
    }
}
