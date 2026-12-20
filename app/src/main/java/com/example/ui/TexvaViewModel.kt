package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CopySeparator
import com.example.data.GenerationSnapshot
import com.example.data.GeneratorMode
import com.example.data.PoolConfig
import com.example.data.RandomSubMode
import com.example.data.TexvaUiState
import com.example.domain.StringGeneratorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TexvaViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(recalculateMeta(TexvaUiState()))
    val uiState: StateFlow<TexvaUiState> = _uiState.asStateFlow()

    private var generateJob: Job? = null

    init {
        // Seed initial sample immediately so texva feels responsive on launch
        generate(page = 0)
    }

    fun selectMode(mode: GeneratorMode) {
        _uiState.update { state ->
            recalculateMeta(
                state.copy(
                    mode = mode,
                    searchQuery = "",
                    isSearchVisible = false,
                )
            )
        }
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        _uiState.update { it.copy(darkThemeOverride = !currentlyDark) }
    }

    // --- Random Mode ---
    fun setRandomLength(length: Int) {
        _uiState.update { recalculateMeta(it.copy(randomLength = length.coerceIn(2, 15))) }
    }

    fun setRandomSubMode(subMode: RandomSubMode) {
        _uiState.update { recalculateMeta(it.copy(randomSubMode = subMode)) }
    }

    fun setQuantityText(text: String) {
        val digitsOnly = text.filter { it.isDigit() }.take(4)
        _uiState.update { it.copy(quantityText = digitsOnly) }
    }

    fun stepQuantity(delta: Int) {
        _uiState.update { state ->
            val current = state.quantityText.toIntOrNull() ?: 1
            val next = (current + delta).coerceIn(1, StringGeneratorEngine.MAX_RANDOM_SAMPLE)
            state.copy(quantityText = next.toString())
        }
    }

    fun setQuickQuantity(count: Int) {
        _uiState.update { it.copy(quantityText = count.toString()) }
    }

    fun togglePoolLower() = updatePool { it.copy(includeLower = !it.includeLower) }
    fun togglePoolUpper() = updatePool { it.copy(includeUpper = !it.includeUpper) }
    fun togglePoolDigits() = updatePool { it.copy(includeDigits = !it.includeDigits) }
    fun setPoolCustomChars(value: String) = updatePool { it.copy(customChars = value.take(40)) }

    private fun updatePool(transform: (PoolConfig) -> PoolConfig) {
        _uiState.update { state ->
            recalculateMeta(state.copy(pool = transform(state.pool)))
        }
    }

    fun setAllowRepeatInString(allowed: Boolean) {
        _uiState.update { recalculateMeta(it.copy(allowRepeatInString = allowed)) }
    }

    fun setEnsureUniqueResults(unique: Boolean) {
        _uiState.update { it.copy(ensureUniqueResults = unique) }
    }

    // --- Arrange Mode ---
    fun setArrangeInput(value: String) {
        _uiState.update { state ->
            val trimmed = value.take(30)
            val tokens = StringGeneratorEngine.parseArrangeTokens(trimmed, state.arrangeIgnoreSpaces)
            val adjustedLen = if (state.arrangeAllowRepeat) {
                state.arrangeOutputLength.coerceIn(2, 15)
            } else {
                tokens.size.coerceAtLeast(1)
            }
            recalculateMeta(
                state.copy(
                    arrangeInput = trimmed,
                    arrangeOutputLength = adjustedLen,
                )
            )
        }
    }

    fun setArrangeIgnoreSpaces(ignore: Boolean) {
        _uiState.update { state ->
            val tokens = StringGeneratorEngine.parseArrangeTokens(state.arrangeInput, ignore)
            recalculateMeta(
                state.copy(
                    arrangeIgnoreSpaces = ignore,
                    arrangeOutputLength = if (!state.arrangeAllowRepeat) tokens.size.coerceAtLeast(1) else state.arrangeOutputLength,
                )
            )
        }
    }

    fun setArrangeAllowRepeat(allow: Boolean) {
        _uiState.update { state ->
            val tokens = StringGeneratorEngine.parseArrangeTokens(state.arrangeInput, state.arrangeIgnoreSpaces)
            val len = if (allow) {
                tokens.size.coerceIn(2, 15)
            } else {
                tokens.size.coerceAtLeast(1)
            }
            recalculateMeta(state.copy(arrangeAllowRepeat = allow, arrangeOutputLength = len))
        }
    }

    fun setArrangeOutputLength(length: Int) {
        _uiState.update { recalculateMeta(it.copy(arrangeOutputLength = length.coerceIn(2, 15))) }
    }

    // --- Fixed Mode ---
    fun setFixedLength(length: Int) {
        _uiState.update { state ->
            val safeLen = length.coerceIn(2, 15)
            val maxSlot = safeLen - state.fixedText.length
            val nextSlot = state.fixedSlotIndex?.takeIf { it in 0..maxSlot }
            recalculateMeta(
                state.copy(
                    fixedLength = safeLen,
                    fixedSlotIndex = nextSlot,
                )
            )
        }
    }

    fun setFixedText(value: String) {
        _uiState.update { state ->
            val cleaned = value.filter { it != '\n' && it != '\r' }.take(state.fixedLength)
            val maxSlot = state.fixedLength - cleaned.length
            val nextSlot = state.fixedSlotIndex?.takeIf { it in 0..maxSlot }
            recalculateMeta(
                state.copy(
                    fixedText = cleaned,
                    fixedSlotIndex = nextSlot,
                )
            )
        }
    }

    fun setFixedSlotIndex(slotIndex: Int?) {
        _uiState.update { recalculateMeta(it.copy(fixedSlotIndex = slotIndex)) }
    }

    fun setFixedCustomFill(value: String) {
        _uiState.update { recalculateMeta(it.copy(fixedCustomFill = value.take(40))) }
    }

    fun setFixedAllowRepeat(allow: Boolean) {
        _uiState.update { recalculateMeta(it.copy(fixedAllowRepeat = allow)) }
    }

    // --- Results & Actions ---
    fun setCopySeparator(separator: CopySeparator) {
        _uiState.update { it.copy(copySeparator = separator) }
    }

    fun toggleSearchVisibility() {
        _uiState.update { state ->
            val nextVisible = !state.isSearchVisible
            state.copy(
                isSearchVisible = nextVisible,
                searchQuery = if (!nextVisible) "" else state.searchQuery,
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearResults() {
        generateJob?.cancel()
        _uiState.update {
            it.copy(
                results = GenerationSnapshot.Idle,
                searchQuery = "",
                isSearchVisible = false,
                lastCopiedItem = null,
            )
        }
    }

    fun markCopiedItem(item: String?) {
        _uiState.update { it.copy(lastCopiedItem = item) }
    }

    fun generate(page: Int = 0) {
        val snapshot = _uiState.value
        val errorRes = StringGeneratorEngine.validate(snapshot)
        if (errorRes != null) {
            _uiState.update {
                it.copy(
                    validationErrorResId = errorRes,
                    results = GenerationSnapshot.Error(errorRes),
                )
            }
            return
        }

        generateJob?.cancel()
        _uiState.update { it.copy(results = GenerationSnapshot.Generating, searchQuery = "") }

        generateJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                StringGeneratorEngine.generate(snapshot, page)
            }
            val summary = buildSummaryLabel(snapshot, result.items.size, result.totalPossible)
            _uiState.update { state ->
                state.copy(
                    results = GenerationSnapshot.Success(
                        items = result.items,
                        totalPossible = result.totalPossible,
                        currentPage = result.currentPage,
                        totalPages = result.totalPages,
                        isPaged = result.isPaged,
                        summaryLabel = summary,
                    )
                )
            }
        }
    }

    fun goToPage(page: Int) {
        val current = _uiState.value.results as? GenerationSnapshot.Success ?: return
        val safePage = page.coerceIn(0, maxOf(0, current.totalPages - 1))
        if (safePage == current.currentPage) return
        generate(page = safePage)
    }

    private fun buildSummaryLabel(
        state: TexvaUiState,
        shownCount: Int,
        totalPossible: java.math.BigInteger,
    ): String {
        val formattedTotal = StringGeneratorEngine.formatCount(totalPossible)
        return when (state.mode) {
            GeneratorMode.RANDOM -> {
                if (state.randomSubMode == RandomSubMode.SAMPLE) {
                    "$shownCount / $formattedTotal"
                } else {
                    formattedTotal
                }
            }
            GeneratorMode.ARRANGE -> formattedTotal
            GeneratorMode.FIXED -> formattedTotal
        }
    }

    private fun recalculateMeta(state: TexvaUiState): TexvaUiState {
        val error = StringGeneratorEngine.validate(state)
        val total = if (error == null) StringGeneratorEngine.estimateTotal(state) else java.math.BigInteger.ZERO
        return state.copy(
            validationErrorResId = error,
            estimatedTotal = total,
        )
    }
}
