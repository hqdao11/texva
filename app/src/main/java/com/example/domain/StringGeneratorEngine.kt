package com.example.domain

import com.example.R
import com.example.data.GeneratorMode
import com.example.data.PoolConfig
import com.example.data.RandomSubMode
import com.example.data.TexvaUiState
import java.math.BigInteger
import java.security.SecureRandom
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class EngineGenerationResult(
    val items: List<String>,
    val totalPossible: BigInteger,
    val currentPage: Int,
    val totalPages: Int,
    val isPaged: Boolean,
)

object StringGeneratorEngine {
    const val PAGE_SIZE: Int = 600
    const val MAX_RANDOM_SAMPLE: Int = 5000
    private val secureRandom = SecureRandom()

    private val lowerChars = ('a'..'z').toList()
    private val upperChars = ('A'..'Z').toList()
    private val digitChars = ('0'..'9').toList()

    private val vietnameseNumberFormat = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
    }

    fun formatCount(value: BigInteger): String {
        val str = value.toString()
        if (str.length <= 15) {
            return try {
                vietnameseNumberFormat.format(value.toLong())
            } catch (_: Exception) {
                str
            }
        }
        // Compact scientific display for astronomic values
        val exponent = str.length - 1
        val lead = "${str[0]},${str.substring(1, 3)}"
        return "$lead × 10^$exponent"
    }

    fun resolvePool(config: PoolConfig): List<Char> {
        val set = LinkedHashSet<Char>()
        if (config.includeLower) set.addAll(lowerChars)
        if (config.includeUpper) set.addAll(upperChars)
        if (config.includeDigits) set.addAll(digitChars)
        for (ch in config.customChars) {
            if (!ch.isWhitespace()) {
                set.add(ch)
            }
        }
        return set.toList()
    }

    fun parseArrangeTokens(input: String, ignoreSpaces: Boolean): List<Char> {
        return input.filter { ch ->
            if (ignoreSpaces) !ch.isWhitespace() else ch != '\n' && ch != '\r'
        }.toList()
    }

    fun resolveFixedFillPool(state: TexvaUiState): List<Char> {
        val custom = state.fixedCustomFill.filter { !it.isWhitespace() }.toList().distinct()
        return if (custom.isNotEmpty()) custom else resolvePool(state.pool)
    }

    fun validate(state: TexvaUiState): Int? {
        return when (state.mode) {
            GeneratorMode.RANDOM -> {
                val pool = resolvePool(state.pool)
                if (pool.isEmpty()) return R.string.error_empty_pool
                if (!state.allowRepeatInString && pool.size < state.randomLength) {
                    return R.string.error_not_enough_unique
                }
                null
            }
            GeneratorMode.ARRANGE -> {
                val tokens = parseArrangeTokens(state.arrangeInput, state.arrangeIgnoreSpaces)
                if (tokens.isEmpty()) return R.string.error_empty_arrange
                if (!state.arrangeAllowRepeat && tokens.isEmpty()) {
                    return R.string.error_empty_arrange
                }
                null
            }
            GeneratorMode.FIXED -> {
                val fixed = state.fixedText
                if (fixed.isEmpty()) return R.string.error_empty_fixed
                if (fixed.length > state.fixedLength) return R.string.error_fixed_too_long
                val remaining = state.fixedLength - fixed.length
                if (remaining > 0) {
                    val fillPool = resolveFixedFillPool(state)
                    if (fillPool.isEmpty()) return R.string.error_empty_fill_pool
                    if (!state.fixedAllowRepeat) {
                        val available = fillPool.filterNot { it in fixed }
                        if (available.size < remaining) return R.string.error_not_enough_unique
                    }
                }
                null
            }
        }
    }

    fun estimateTotal(state: TexvaUiState): BigInteger {
        if (validate(state) != null) return BigInteger.ZERO
        return when (state.mode) {
            GeneratorMode.RANDOM -> {
                val pool = resolvePool(state.pool)
                if (state.allowRepeatInString) {
                    BigInteger.valueOf(pool.size.toLong()).pow(state.randomLength)
                } else {
                    fallingFactorial(pool.size, state.randomLength)
                }
            }
            GeneratorMode.ARRANGE -> {
                val tokens = parseArrangeTokens(state.arrangeInput, state.arrangeIgnoreSpaces)
                if (state.arrangeAllowRepeat) {
                    val unique = tokens.distinct()
                    BigInteger.valueOf(unique.size.toLong()).pow(state.arrangeOutputLength.coerceAtLeast(1))
                } else {
                    countDistinctPermutations(tokens)
                }
            }
            GeneratorMode.FIXED -> estimateFixedTotal(state)
        }
    }

    private fun estimateFixedTotal(state: TexvaUiState): BigInteger {
        val length = state.fixedLength
        val fixed = state.fixedText
        val remaining = length - fixed.length
        if (remaining == 0) return BigInteger.ONE

        val fillPool = resolveFixedFillPool(state)
        val slot = state.fixedSlotIndex

        if (slot != null && slot in 0..remaining) {
            return if (state.fixedAllowRepeat) {
                BigInteger.valueOf(fillPool.size.toLong()).pow(remaining)
            } else {
                val available = fillPool.filterNot { it in fixed }
                fallingFactorial(available.size, remaining)
            }
        }

        // ANYWHERE position
        if (fixed.length == 1) {
            val fixedChar = fixed[0]
            return if (state.fixedAllowRepeat) {
                val without = fillPool.filterNot { it == fixedChar }
                val totalWithAll = BigInteger.valueOf((without.size + 1).toLong()).pow(length)
                val totalWithout = BigInteger.valueOf(without.size.toLong()).pow(length)
                totalWithAll - totalWithout
            } else {
                val without = fillPool.filterNot { it == fixedChar }
                BigInteger.valueOf(length.toLong()) * fallingFactorial(without.size, length - 1)
            }
        }

        // Multi-char fixed substring placed at any starting slot
        val slotCount = remaining + 1
        val perSlot = if (state.fixedAllowRepeat) {
            BigInteger.valueOf(fillPool.size.toLong()).pow(remaining)
        } else {
            val available = fillPool.filterNot { it in fixed }
            fallingFactorial(available.size, remaining)
        }
        return BigInteger.valueOf(slotCount.toLong()) * perSlot
    }

    fun generate(state: TexvaUiState, page: Int = 0): EngineGenerationResult {
        return when (state.mode) {
            GeneratorMode.RANDOM -> {
                val pool = resolvePool(state.pool)
                if (state.randomSubMode == RandomSubMode.SAMPLE) {
                    val requested = state.quantityText.toIntOrNull()?.coerceIn(1, MAX_RANDOM_SAMPLE) ?: 1
                    val totalPossible = estimateTotal(state)
                    val items = generateRandomSample(
                        pool = pool,
                        length = state.randomLength,
                        count = requested,
                        allowRepeatInString = state.allowRepeatInString,
                        ensureUniqueResults = state.ensureUniqueResults,
                        totalPossible = totalPossible,
                    )
                    EngineGenerationResult(
                        items = items,
                        totalPossible = totalPossible,
                        currentPage = 0,
                        totalPages = 1,
                        isPaged = false,
                    )
                } else {
                    generatePoolPage(
                        pool = pool,
                        length = state.randomLength,
                        allowRepeat = state.allowRepeatInString,
                        page = page,
                        pageSize = PAGE_SIZE,
                    )
                }
            }
            GeneratorMode.ARRANGE -> {
                val tokens = parseArrangeTokens(state.arrangeInput, state.arrangeIgnoreSpaces)
                if (state.arrangeAllowRepeat) {
                    val unique = tokens.distinct().sorted()
                    generatePoolPage(
                        pool = unique,
                        length = state.arrangeOutputLength.coerceAtLeast(1),
                        allowRepeat = true,
                        page = page,
                        pageSize = PAGE_SIZE,
                    )
                } else {
                    generateDistinctPermutationsPage(
                        tokens = tokens,
                        page = page,
                        pageSize = PAGE_SIZE,
                    )
                }
            }
            GeneratorMode.FIXED -> generateFixedPage(state, page, PAGE_SIZE)
        }
    }

    fun generateRandomSample(
        pool: List<Char>,
        length: Int,
        count: Int,
        allowRepeatInString: Boolean,
        ensureUniqueResults: Boolean,
        totalPossible: BigInteger,
    ): List<String> {
        if (pool.isEmpty() || length <= 0 || count <= 0) return emptyList()

        val targetCount = if (ensureUniqueResults) {
            minOf(BigInteger.valueOf(count.toLong()), totalPossible).toInt()
        } else {
            count
        }

        // If requesting nearly the entire small space uniquely, shuffle all indices for instant completion
        if (ensureUniqueResults && totalPossible <= BigInteger.valueOf(PAGE_SIZE.toLong()) &&
            BigInteger.valueOf(targetCount.toLong()) * BigInteger.valueOf(2) >= totalPossible
        ) {
            val all = generatePoolRange(pool, length, allowRepeatInString, BigInteger.ZERO, totalPossible.toInt()).toMutableList()
            all.shuffle(secureRandom)
            return all.take(targetCount)
        }

        if (ensureUniqueResults) {
            val unique = LinkedHashSet<String>(targetCount)
            var guard = 0
            val maxGuard = targetCount * 20 + 200
            while (unique.size < targetCount && guard < maxGuard) {
                unique.add(buildSingleRandom(pool, length, allowRepeatInString))
                guard++
            }
            return unique.toList()
        }

        return List(targetCount) { buildSingleRandom(pool, length, allowRepeatInString) }
    }

    private fun buildSingleRandom(pool: List<Char>, length: Int, allowRepeat: Boolean): String {
        val sb = StringBuilder(length)
        if (allowRepeat) {
            repeat(length) {
                sb.append(pool[secureRandom.nextInt(pool.size)])
            }
        } else {
            val copy = pool.toMutableList()
            for (i in 0 until length) {
                val pick = i + secureRandom.nextInt(copy.size - i)
                val tmp = copy[i]
                copy[i] = copy[pick]
                copy[pick] = tmp
                sb.append(copy[i])
            }
        }
        return sb.toString()
    }

    fun generatePoolPage(
        pool: List<Char>,
        length: Int,
        allowRepeat: Boolean,
        page: Int,
        pageSize: Int = PAGE_SIZE,
    ): EngineGenerationResult {
        val total = if (allowRepeat) {
            BigInteger.valueOf(pool.size.toLong()).pow(length)
        } else {
            fallingFactorial(pool.size, length)
        }
        val totalPages = computeTotalPages(total, pageSize)
        val safePage = page.coerceIn(0, maxOf(0, totalPages - 1))
        val offset = BigInteger.valueOf(safePage.toLong()) * BigInteger.valueOf(pageSize.toLong())
        val remaining = total - offset
        val take = minOf(remaining, BigInteger.valueOf(pageSize.toLong())).toInt()
        val items = generatePoolRange(pool, length, allowRepeat, offset, take)
        return EngineGenerationResult(
            items = items,
            totalPossible = total,
            currentPage = safePage,
            totalPages = totalPages,
            isPaged = totalPages > 1,
        )
    }

    private fun generatePoolRange(
        pool: List<Char>,
        length: Int,
        allowRepeat: Boolean,
        startOffset: BigInteger,
        count: Int,
    ): List<String> {
        if (count <= 0) return emptyList()
        val out = ArrayList<String>(count)
        for (i in 0 until count) {
            val idx = startOffset + BigInteger.valueOf(i.toLong())
            val s = if (allowRepeat) {
                unrankWithRepetition(idx, pool, length)
            } else {
                unrankWithoutRepetition(idx, pool, length)
            }
            out.add(s)
        }
        return out
    }

    private fun unrankWithRepetition(index: BigInteger, pool: List<Char>, length: Int): String {
        val base = BigInteger.valueOf(pool.size.toLong())
        val chars = CharArray(length)
        var current = index
        for (pos in length - 1 downTo 0) {
            val divRem = current.divideAndRemainder(base)
            chars[pos] = pool[divRem[1].toInt()]
            current = divRem[0]
        }
        return String(chars)
    }

    private fun unrankWithoutRepetition(index: BigInteger, pool: List<Char>, length: Int): String {
        val available = pool.toMutableList()
        val chars = CharArray(length)
        var remaining = index
        for (pos in 0 until length) {
            val blockSize = fallingFactorial(available.size - 1, length - pos - 1)
            val divRem = remaining.divideAndRemainder(blockSize)
            val pickIdx = divRem[0].toInt()
            chars[pos] = available.removeAt(pickIdx)
            remaining = divRem[1]
        }
        return String(chars)
    }

    fun generateDistinctPermutationsPage(
        tokens: List<Char>,
        page: Int,
        pageSize: Int = PAGE_SIZE,
    ): EngineGenerationResult {
        val total = countDistinctPermutations(tokens)
        val totalPages = computeTotalPages(total, pageSize)
        val safePage = page.coerceIn(0, maxOf(0, totalPages - 1))
        val offset = BigInteger.valueOf(safePage.toLong()) * BigInteger.valueOf(pageSize.toLong())
        val remaining = total - offset
        val take = minOf(remaining, BigInteger.valueOf(pageSize.toLong())).toInt()

        // Preserve input visual order for tokens when distinct, sorted for stable lexicographical unranking
        val freqMap = linkedMapOf<Char, Int>()
        for (ch in tokens) {
            freqMap[ch] = (freqMap[ch] ?: 0) + 1
        }
        val keys = freqMap.keys.toList()
        val counts = keys.map { freqMap.getValue(it) }.toIntArray()

        val items = ArrayList<String>(take)
        for (i in 0 until take) {
            val idx = offset + BigInteger.valueOf(i.toLong())
            items.add(unrankMultisetPermutation(idx, keys, counts.copyOf(), tokens.size))
        }
        return EngineGenerationResult(
            items = items,
            totalPossible = total,
            currentPage = safePage,
            totalPages = totalPages,
            isPaged = totalPages > 1,
        )
    }

    private fun unrankMultisetPermutation(
        index: BigInteger,
        keys: List<Char>,
        counts: IntArray,
        length: Int,
    ): String {
        val chars = CharArray(length)
        var remaining = index
        for (pos in 0 until length) {
            val leftToPlace = length - pos - 1
            for (k in keys.indices) {
                if (counts[k] == 0) continue
                counts[k]--
                val branchCount = multinomialFromCounts(leftToPlace, counts)
                if (remaining < branchCount) {
                    chars[pos] = keys[k]
                    break
                } else {
                    remaining -= branchCount
                    counts[k]++
                }
            }
        }
        return String(chars)
    }

    private fun generateFixedPage(
        state: TexvaUiState,
        page: Int,
        pageSize: Int,
    ): EngineGenerationResult {
        val length = state.fixedLength
        val fixed = state.fixedText
        val remaining = length - fixed.length
        if (remaining == 0) {
            return EngineGenerationResult(
                items = listOf(fixed),
                totalPossible = BigInteger.ONE,
                currentPage = 0,
                totalPages = 1,
                isPaged = false,
            )
        }

        val fillPool = resolveFixedFillPool(state)
        val slot = state.fixedSlotIndex

        // Case 1: Fixed substring locked at exact slot index
        if (slot != null && slot in 0..remaining) {
            val effectivePool = if (state.fixedAllowRepeat) fillPool else fillPool.filterNot { it in fixed }
            val total = if (state.fixedAllowRepeat) {
                BigInteger.valueOf(effectivePool.size.toLong()).pow(remaining)
            } else {
                fallingFactorial(effectivePool.size, remaining)
            }
            val totalPages = computeTotalPages(total, pageSize)
            val safePage = page.coerceIn(0, maxOf(0, totalPages - 1))
            val offset = BigInteger.valueOf(safePage.toLong()) * BigInteger.valueOf(pageSize.toLong())
            val take = minOf(total - offset, BigInteger.valueOf(pageSize.toLong())).toInt()
            val fillStrings = generatePoolRange(effectivePool, remaining, state.fixedAllowRepeat, offset, take)
            val items = fillStrings.map { fill ->
                fill.substring(0, slot) + fixed + fill.substring(slot)
            }
            return EngineGenerationResult(
                items = items,
                totalPossible = total,
                currentPage = safePage,
                totalPages = totalPages,
                isPaged = totalPages > 1,
            )
        }

        // Case 2: Single fixed character placed ANYWHERE (exact, zero duplicates!)
        if (fixed.length == 1) {
            val fixedChar = fixed[0]
            val without = fillPool.filterNot { it == fixedChar }
            if (state.fixedAllowRepeat) {
                // Keep fixed character first or in natural pool position; sorted for deterministic order
                val allChars = (listOf(fixedChar) + without)
                val total = BigInteger.valueOf(allChars.size.toLong()).pow(length) -
                    BigInteger.valueOf(without.size.toLong()).pow(length)
                val totalPages = computeTotalPages(total, pageSize)
                val safePage = page.coerceIn(0, maxOf(0, totalPages - 1))
                val offset = BigInteger.valueOf(safePage.toLong()) * BigInteger.valueOf(pageSize.toLong())
                val take = minOf(total - offset, BigInteger.valueOf(pageSize.toLong())).toInt()
                val items = ArrayList<String>(take)
                for (i in 0 until take) {
                    val idx = offset + BigInteger.valueOf(i.toLong())
                    items.add(unrankContainingChar(idx, allChars, fixedChar, length))
                }
                return EngineGenerationResult(
                    items = items,
                    totalPossible = total,
                    currentPage = safePage,
                    totalPages = totalPages,
                    isPaged = totalPages > 1,
                )
            } else {
                val perSlot = fallingFactorial(without.size, length - 1)
                val total = BigInteger.valueOf(length.toLong()) * perSlot
                val totalPages = computeTotalPages(total, pageSize)
                val safePage = page.coerceIn(0, maxOf(0, totalPages - 1))
                val offset = BigInteger.valueOf(safePage.toLong()) * BigInteger.valueOf(pageSize.toLong())
                val take = minOf(total - offset, BigInteger.valueOf(pageSize.toLong())).toInt()
                val items = ArrayList<String>(take)
                for (i in 0 until take) {
                    val idx = offset + BigInteger.valueOf(i.toLong())
                    val divRem = idx.divideAndRemainder(perSlot)
                    val fixedPos = divRem[0].toInt()
                    val fill = unrankWithoutRepetition(divRem[1], without, length - 1)
                    items.add(fill.substring(0, fixedPos) + fixedChar + fill.substring(fixedPos))
                }
                return EngineGenerationResult(
                    items = items,
                    totalPossible = total,
                    currentPage = safePage,
                    totalPages = totalPages,
                    isPaged = totalPages > 1,
                )
            }
        }

        // Case 3: Multi-character fixed block placed at any starting slot (0..remaining)
        val effectivePool = if (state.fixedAllowRepeat) fillPool else fillPool.filterNot { it in fixed }
        val perSlot = if (state.fixedAllowRepeat) {
            BigInteger.valueOf(effectivePool.size.toLong()).pow(remaining)
        } else {
            fallingFactorial(effectivePool.size, remaining)
        }
        val slotCount = remaining + 1
        val total = BigInteger.valueOf(slotCount.toLong()) * perSlot
        val totalPages = computeTotalPages(total, pageSize)
        val safePage = page.coerceIn(0, maxOf(0, totalPages - 1))
        val offset = BigInteger.valueOf(safePage.toLong()) * BigInteger.valueOf(pageSize.toLong())
        val take = minOf(total - offset, BigInteger.valueOf(pageSize.toLong())).toInt()
        val seen = LinkedHashSet<String>(take)
        for (i in 0 until take) {
            val idx = offset + BigInteger.valueOf(i.toLong())
            val divRem = idx.divideAndRemainder(perSlot)
            val startPos = divRem[0].toInt()
            val fill = if (state.fixedAllowRepeat) {
                unrankWithRepetition(divRem[1], effectivePool, remaining)
            } else {
                unrankWithoutRepetition(divRem[1], effectivePool, remaining)
            }
            seen.add(fill.substring(0, startPos) + fixed + fill.substring(startPos))
        }
        return EngineGenerationResult(
            items = seen.toList(),
            totalPossible = total,
            currentPage = safePage,
            totalPages = totalPages,
            isPaged = totalPages > 1,
        )
    }

    /**
     * Unranks the [index]-th length-[length] string over [allChars] that contains [requiredChar]
     * at least once, in O(length * allChars.size) time and O(length) space.
     */
    private fun unrankContainingChar(
        index: BigInteger,
        allChars: List<Char>,
        requiredChar: Char,
        length: Int,
    ): String {
        val m = BigInteger.valueOf(allChars.size.toLong())
        val mMinus1 = BigInteger.valueOf((allChars.size - 1).toLong())
        val chars = CharArray(length)
        var remaining = index
        var hasRequired = false

        for (pos in 0 until length) {
            val remLen = length - pos - 1
            for (ch in allChars) {
                val nowHas = hasRequired || ch == requiredChar
                val branchCount = if (nowHas) {
                    m.pow(remLen)
                } else {
                    m.pow(remLen) - mMinus1.pow(remLen)
                }
                if (remaining < branchCount) {
                    chars[pos] = ch
                    hasRequired = nowHas
                    break
                } else {
                    remaining -= branchCount
                }
            }
        }
        return String(chars)
    }

    fun countDistinctPermutations(tokens: List<Char>): BigInteger {
        if (tokens.isEmpty()) return BigInteger.ZERO
        val counts = tokens.groupingBy { it }.eachCount().values.toIntArray()
        return multinomialFromCounts(tokens.size, counts)
    }

    private fun multinomialFromCounts(n: Int, counts: IntArray): BigInteger {
        var result = factorial(n)
        for (c in counts) {
            if (c > 1) {
                result /= factorial(c)
            }
        }
        return result
    }

    private fun factorial(n: Int): BigInteger {
        var res = BigInteger.ONE
        for (i in 2..n) {
            res *= BigInteger.valueOf(i.toLong())
        }
        return res
    }

    private fun fallingFactorial(n: Int, k: Int): BigInteger {
        if (k < 0 || k > n) return BigInteger.ZERO
        var res = BigInteger.ONE
        for (i in 0 until k) {
            res *= BigInteger.valueOf((n - i).toLong())
        }
        return res
    }

    const val EXPORT_MAX_ITEMS: Int = 100_000

    /**
     * Streams generated results directly to [writer] separated by [delimiter].
     * When [state] has a paged total within [EXPORT_MAX_ITEMS], exports all pages sequentially
     * without holding the full list in memory.
     */
    fun exportToWriter(
        state: TexvaUiState,
        currentItems: List<String>,
        totalPossible: BigInteger,
        isPaged: Boolean,
        hasActiveSearch: Boolean,
        delimiter: String,
        writer: java.io.BufferedWriter,
    ): Pair<Int, Boolean> {
        // Export filtered or single-page sample directly
        if (hasActiveSearch || !isPaged || totalPossible > BigInteger.valueOf(EXPORT_MAX_ITEMS.toLong())) {
            currentItems.forEachIndexed { index, item ->
                if (index > 0) writer.write(delimiter)
                writer.write(item)
            }
            val isPartial = isPaged && !hasActiveSearch
            return currentItems.size to isPartial
        }

        // Stream full multi-page space cleanly in PAGE_SIZE chunks
        val totalPages = computeTotalPages(totalPossible, PAGE_SIZE)
        var written = 0
        for (p in 0 until totalPages) {
            val chunk = generate(state, page = p).items
            for (item in chunk) {
                if (written > 0) writer.write(delimiter)
                writer.write(item)
                written++
            }
        }
        return written to false
    }

    private fun computeTotalPages(total: BigInteger, pageSize: Int): Int {
        if (total <= BigInteger.ZERO) return 1
        val ps = BigInteger.valueOf(pageSize.toLong())
        val divRem = total.divideAndRemainder(ps)
        val pages = if (divRem[1] == BigInteger.ZERO) divRem[0] else divRem[0] + BigInteger.ONE
        // Cap displayed page count at Int.MAX_VALUE for astronomical exponents
        return if (pages > BigInteger.valueOf(Int.MAX_VALUE.toLong())) {
            Int.MAX_VALUE
        } else {
            pages.toInt()
        }
    }
}
