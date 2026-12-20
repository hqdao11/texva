package com.example.data

import java.math.BigInteger

enum class GeneratorMode {
    RANDOM,
    ARRANGE,
    FIXED,
}

enum class RandomSubMode {
    SAMPLE,
    ALL,
}

enum class CopySeparator(val delimiter: String) {
    NEWLINE("\n"),
    SPACE(" "),
    COMMA(", "),
}

sealed interface GenerationSnapshot {
    data object Idle : GenerationSnapshot
    data object Generating : GenerationSnapshot
    data class Success(
        val items: List<String>,
        val totalPossible: BigInteger,
        val currentPage: Int,
        val totalPages: Int,
        val isPaged: Boolean,
        val summaryLabel: String,
    ) : GenerationSnapshot
    data class Error(val messageResId: Int) : GenerationSnapshot
}

data class PoolConfig(
    val includeLower: Boolean = true,
    val includeUpper: Boolean = false,
    val includeDigits: Boolean = true,
    val customChars: String = "",
)

data class TexvaUiState(
    val mode: GeneratorMode = GeneratorMode.RANDOM,
    val darkThemeOverride: Boolean? = null,

    // Mode 1: Random / All combinations (3, 4, or 5 chars)
    val randomLength: Int = 3,
    val randomSubMode: RandomSubMode = RandomSubMode.SAMPLE,
    val pool: PoolConfig = PoolConfig(),
    val quantityText: String = "12",
    val allowRepeatInString: Boolean = true,
    val ensureUniqueResults: Boolean = true,

    // Mode 2: Arrange custom text/characters (e.g., z y v)
    val arrangeInput: String = "z y v",
    val arrangeIgnoreSpaces: Boolean = true,
    val arrangeAllowRepeat: Boolean = false,
    val arrangeOutputLength: Int = 3,

    // Mode 3: Fixed required character(s) (e.g., $ in 3 chars)
    val fixedLength: Int = 3,
    val fixedText: String = "$",
    // null = any position; 0..(length - fixedText.length) = locked slot index
    val fixedSlotIndex: Int? = null,
    val fixedCustomFill: String = "",
    val fixedAllowRepeat: Boolean = true,

    // Live math estimate
    val estimatedTotal: BigInteger = BigInteger.ZERO,
    val validationErrorResId: Int? = null,

    // Results & UI state
    val results: GenerationSnapshot = GenerationSnapshot.Idle,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val copySeparator: CopySeparator = CopySeparator.NEWLINE,
    val lastCopiedItem: String? = null,
)
