package com.example

import com.example.data.GeneratorMode
import com.example.data.PoolConfig
import com.example.data.RandomSubMode
import com.example.data.TexvaUiState
import com.example.domain.StringGeneratorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

class StringGeneratorEngineTest {

    @Test
    fun digits3AllPossibilities_exactThousandUnique() {
        val state = TexvaUiState(
            mode = GeneratorMode.RANDOM,
            randomLength = 3,
            randomSubMode = RandomSubMode.ALL,
            pool = PoolConfig(includeLower = false, includeUpper = false, includeDigits = true),
            allowRepeatInString = true,
        )
        assertEquals(BigInteger.valueOf(1000), StringGeneratorEngine.estimateTotal(state))

        val page0 = StringGeneratorEngine.generate(state, page = 0)
        val page1 = StringGeneratorEngine.generate(state, page = 1)
        val all = page0.items + page1.items

        assertEquals(1000, all.size)
        assertEquals(1000, all.toSet().size)
        assertEquals("000", all.first())
        assertEquals("999", all.last())
    }

    @Test
    fun random4And5DigitTotals_exact() {
        val state4 = TexvaUiState(
            mode = GeneratorMode.RANDOM,
            randomLength = 4,
            pool = PoolConfig(includeLower = false, includeUpper = false, includeDigits = true),
        )
        val state5 = state4.copy(randomLength = 5)

        assertEquals(BigInteger.valueOf(10_000), StringGeneratorEngine.estimateTotal(state4))
        assertEquals(BigInteger.valueOf(100_000), StringGeneratorEngine.estimateTotal(state5))
    }

    @Test
    fun randomSample_returnsUniqueRequestedCount() {
        val state = TexvaUiState(
            mode = GeneratorMode.RANDOM,
            randomLength = 3,
            randomSubMode = RandomSubMode.SAMPLE,
            quantityText = "15",
            ensureUniqueResults = true,
        )
        val result = StringGeneratorEngine.generate(state)
        assertEquals(15, result.items.size)
        assertEquals(15, result.items.toSet().size)
        assertTrue(result.items.all { it.length == 3 })
    }

    @Test
    fun arrangeZYV_exactSixPermutations() {
        val state = TexvaUiState(
            mode = GeneratorMode.ARRANGE,
            arrangeInput = "z y v",
            arrangeIgnoreSpaces = true,
            arrangeAllowRepeat = false,
            arrangeOutputLength = 3,
        )
        val result = StringGeneratorEngine.generate(state)
        assertEquals(BigInteger.valueOf(6), result.totalPossible)
        assertEquals(setOf("zyv", "zvy", "yzv", "yvz", "vzy", "vyz"), result.items.toSet())
    }

    @Test
    fun arrangeWithDuplicates_exactDistinctPermutations() {
        val state = TexvaUiState(
            mode = GeneratorMode.ARRANGE,
            arrangeInput = "aab",
            arrangeIgnoreSpaces = true,
            arrangeAllowRepeat = false,
            arrangeOutputLength = 3,
        )
        val result = StringGeneratorEngine.generate(state)
        assertEquals(BigInteger.valueOf(3), result.totalPossible)
        assertEquals(setOf("aab", "aba", "baa"), result.items.toSet())
    }

    @Test
    fun fixedDollarAnywhereWithRepeat_exactNineteenUnique() {
        val state = TexvaUiState(
            mode = GeneratorMode.FIXED,
            fixedLength = 3,
            fixedText = "$",
            fixedSlotIndex = null,
            fixedCustomFill = "xy",
            fixedAllowRepeat = true,
        )
        val result = StringGeneratorEngine.generate(state)
        assertEquals(BigInteger.valueOf(19), result.totalPossible)
        assertEquals(19, result.items.size)
        assertEquals(19, result.items.toSet().size)
        assertTrue(result.items.all { it.contains('$') && it.length == 3 })
    }

    @Test
    fun fixedDollarAnywhereNoRepeat_exactSix() {
        val state = TexvaUiState(
            mode = GeneratorMode.FIXED,
            fixedLength = 3,
            fixedText = "$",
            fixedSlotIndex = null,
            fixedCustomFill = "xy",
            fixedAllowRepeat = false,
        )
        val result = StringGeneratorEngine.generate(state)
        assertEquals(BigInteger.valueOf(6), result.totalPossible)
        assertEquals(setOf("\$xy", "\$yx", "x\$y", "y\$x", "xy\$", "yx\$"), result.items.toSet())
    }

    @Test
    fun fixedDollarLockedMiddleSlot_exactFour() {
        val state = TexvaUiState(
            mode = GeneratorMode.FIXED,
            fixedLength = 3,
            fixedText = "$",
            fixedSlotIndex = 1,
            fixedCustomFill = "ab",
            fixedAllowRepeat = true,
        )
        val result = StringGeneratorEngine.generate(state)
        assertEquals(BigInteger.valueOf(4), result.totalPossible)
        assertEquals(setOf("a\$a", "a\$b", "b\$a", "b\$b"), result.items.toSet())
    }

    @Test
    fun exportToWriter_streamsAllThousandDigits() {
        val state = TexvaUiState(
            mode = GeneratorMode.RANDOM,
            randomLength = 3,
            randomSubMode = RandomSubMode.ALL,
            pool = PoolConfig(includeLower = false, includeUpper = false, includeDigits = true),
            allowRepeatInString = true,
        )
        val firstPage = StringGeneratorEngine.generate(state, page = 0)
        val stringWriter = java.io.StringWriter()
        val (count, isPartial) = java.io.BufferedWriter(stringWriter).use { bw ->
            StringGeneratorEngine.exportToWriter(
                state = state,
                currentItems = firstPage.items,
                totalPossible = firstPage.totalPossible,
                isPaged = firstPage.isPaged,
                hasActiveSearch = false,
                delimiter = "\n",
                writer = bw,
            )
        }
        val lines = stringWriter.toString().split("\n")
        assertEquals(1000, count)
        assertEquals(false, isPartial)
        assertEquals(1000, lines.size)
        assertEquals(1000, lines.toSet().size)
        assertEquals("000", lines.first())
        assertEquals("999", lines.last())
    }

    @Test
    fun length15_randomAndFixedWorkWithoutOverflow() {
        val randomState = TexvaUiState(
            mode = GeneratorMode.RANDOM,
            randomLength = 15,
            randomSubMode = RandomSubMode.SAMPLE,
            quantityText = "5",
        )
        val randomRes = StringGeneratorEngine.generate(randomState)
        assertEquals(5, randomRes.items.size)
        assertTrue(randomRes.items.all { it.length == 15 })
        assertTrue(StringGeneratorEngine.formatCount(randomRes.totalPossible).contains("10^"))

        val fixedState = TexvaUiState(
            mode = GeneratorMode.FIXED,
            fixedLength = 15,
            fixedText = "$",
            fixedSlotIndex = null,
            fixedCustomFill = "ab",
            fixedAllowRepeat = true,
        )
        val fixedRes = StringGeneratorEngine.generate(fixedState, page = 0)
        assertTrue(fixedRes.items.isNotEmpty())
        assertTrue(fixedRes.items.all { it.length == 15 && it.contains('$') })
    }
}
