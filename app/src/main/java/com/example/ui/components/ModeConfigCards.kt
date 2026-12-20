package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GeneratorMode
import com.example.data.PoolConfig
import com.example.data.RandomSubMode
import com.example.data.TexvaUiState
import com.example.domain.StringGeneratorEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoInputStyle
import kotlin.math.roundToInt

@Composable
fun ModeSegmentedSelector(
    selectedMode: GeneratorMode,
    onSelectMode: (GeneratorMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modes = listOf(
        GeneratorMode.RANDOM to stringResource(R.string.mode_random),
        GeneratorMode.ARRANGE to stringResource(R.string.mode_arrange),
        GeneratorMode.FIXED to stringResource(R.string.mode_fixed),
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            modes.forEach { (mode, label) ->
                val selected = mode == selectedMode
                val bgColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "mode_pill_bg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        if (mode == GeneratorMode.FIXED) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "mode_pill_text",
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("mode_tab_${mode.name.lowercase()}")
                        .clickable(role = Role.Tab) { onSelectMode(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RandomConfigCard(
    state: TexvaUiState,
    onLengthChange: (Int) -> Unit,
    onSubModeChange: (RandomSubMode) -> Unit,
    onQuantityChange: (String) -> Unit,
    onStepQuantity: (Int) -> Unit,
    onQuickQuantity: (Int) -> Unit,
    onToggleLower: () -> Unit,
    onToggleUpper: () -> Unit,
    onToggleDigits: () -> Unit,
    onCustomCharsChange: (String) -> Unit,
    onAllowRepeatChange: (Boolean) -> Unit,
    onEnsureUniqueChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ConfigCardShell(modifier = modifier) {
        LengthSelector(
            label = stringResource(R.string.length_label),
            selected = state.randomLength,
            onSelect = onLengthChange,
            tagPrefix = "random_len",
        )

        Spacer(Modifier.height(16.dp))
        TwoOptionToggle(
            leftLabel = stringResource(R.string.random_type_sample),
            rightLabel = stringResource(R.string.random_type_all),
            leftSelected = state.randomSubMode == RandomSubMode.SAMPLE,
            onSelectLeft = { onSubModeChange(RandomSubMode.SAMPLE) },
            onSelectRight = { onSubModeChange(RandomSubMode.ALL) },
            leftTag = "random_sub_sample",
            rightTag = "random_sub_all",
        )

        AnimatedVisibility(visible = state.randomSubMode == RandomSubMode.SAMPLE) {
            Column {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.quantity_label))
                Spacer(Modifier.height(8.dp))
                QuantityRow(
                    quantityText = state.quantityText,
                    onQuantityChange = onQuantityChange,
                    onStep = onStepQuantity,
                    onQuickSelect = onQuickQuantity,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(14.dp))

        SectionLabel(stringResource(R.string.pool_label))
        Spacer(Modifier.height(8.dp))
        PoolChipsRow(
            pool = state.pool,
            onToggleLower = onToggleLower,
            onToggleUpper = onToggleUpper,
            onToggleDigits = onToggleDigits,
        )

        Spacer(Modifier.height(10.dp))
        CompactMonoTextField(
            value = state.pool.customChars,
            onValueChange = onCustomCharsChange,
            label = stringResource(R.string.pool_custom_label),
            placeholder = stringResource(R.string.pool_custom_hint),
            tag = "pool_custom_input",
        )

        Spacer(Modifier.height(12.dp))
        CompactSwitchRow(
            label = stringResource(R.string.allow_repeat_label),
            checked = state.allowRepeatInString,
            onCheckedChange = onAllowRepeatChange,
            tag = "random_repeat_switch",
        )
        AnimatedVisibility(visible = state.randomSubMode == RandomSubMode.SAMPLE) {
            CompactSwitchRow(
                label = stringResource(R.string.unique_results_label),
                checked = state.ensureUniqueResults,
                onCheckedChange = onEnsureUniqueChange,
                tag = "random_unique_switch",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArrangeConfigCard(
    state: TexvaUiState,
    onInputChange: (String) -> Unit,
    onIgnoreSpacesChange: (Boolean) -> Unit,
    onAllowRepeatChange: (Boolean) -> Unit,
    onOutputLengthChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = StringGeneratorEngine.parseArrangeTokens(state.arrangeInput, state.arrangeIgnoreSpaces)

    ConfigCardShell(modifier = modifier) {
        SectionLabel(stringResource(R.string.arrange_input_label))
        Spacer(Modifier.height(8.dp))
        CompactMonoTextField(
            value = state.arrangeInput,
            onValueChange = onInputChange,
            label = null,
            placeholder = stringResource(R.string.arrange_input_hint),
            tag = "arrange_input",
        )

        if (tokens.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.arrange_tokens_label, tokens.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tokens.forEachIndexed { index, ch ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("arrange_token_$index"),
                    ) {
                        Text(
                            text = if (ch == ' ') "␣" else ch.toString(),
                            style = MonoInputStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        TwoOptionToggle(
            leftLabel = stringResource(R.string.arrange_perm_no_repeat),
            rightLabel = stringResource(R.string.arrange_perm_repeat),
            leftSelected = !state.arrangeAllowRepeat,
            onSelectLeft = { onAllowRepeatChange(false) },
            onSelectRight = { onAllowRepeatChange(true) },
            leftTag = "arrange_no_repeat",
            rightTag = "arrange_allow_repeat",
        )

        AnimatedVisibility(visible = state.arrangeAllowRepeat) {
            Column {
                Spacer(Modifier.height(14.dp))
                LengthSelector(
                    label = stringResource(R.string.arrange_output_length),
                    selected = state.arrangeOutputLength,
                    onSelect = onOutputLengthChange,
                    tagPrefix = "arrange_len",
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        CompactSwitchRow(
            label = stringResource(R.string.arrange_ignore_spaces),
            checked = state.arrangeIgnoreSpaces,
            onCheckedChange = onIgnoreSpacesChange,
            tag = "arrange_ignore_spaces_switch",
        )
    }
}

@Composable
fun FixedConfigCard(
    state: TexvaUiState,
    onLengthChange: (Int) -> Unit,
    onFixedTextChange: (String) -> Unit,
    onSlotSelect: (Int?) -> Unit,
    onCustomFillChange: (String) -> Unit,
    onToggleLower: () -> Unit,
    onToggleUpper: () -> Unit,
    onToggleDigits: () -> Unit,
    onAllowRepeatChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxSlot = (state.fixedLength - state.fixedText.length).coerceAtLeast(0)

    ConfigCardShell(modifier = modifier) {
        LengthSelector(
            label = stringResource(R.string.length_label),
            selected = state.fixedLength,
            onSelect = onLengthChange,
            tagPrefix = "fixed_len",
        )

        Spacer(Modifier.height(14.dp))
        SectionLabel(stringResource(R.string.fixed_char_label))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.fixedText,
            onValueChange = onFixedTextChange,
            singleLine = true,
            textStyle = MonoInputStyle.copy(
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
            ),
            placeholder = {
                Text(
                    text = stringResource(R.string.fixed_char_hint),
                    style = MonoInputStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = if (state.fixedText.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onFixedTextChange("") },
                        modifier = Modifier.testTag("fixed_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.cd_clear_input),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else null,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                cursorColor = MaterialTheme.colorScheme.secondary,
                focusedContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fixed_char_input"),
        )

        Spacer(Modifier.height(14.dp))
        SectionLabel(stringResource(R.string.fixed_position_label))
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SlotChoiceChip(
                label = stringResource(R.string.fixed_pos_any),
                selected = state.fixedSlotIndex == null,
                onClick = { onSlotSelect(null) },
                tag = "fixed_slot_any",
            )
            if (state.fixedText.isNotEmpty()) {
                for (slotIdx in 0..maxSlot) {
                    val slotPreview = buildSlotPreview(
                        totalLen = state.fixedLength,
                        fixedText = state.fixedText,
                        slotIndex = slotIdx,
                    )
                    SlotChoiceChip(
                        label = slotPreview,
                        selected = state.fixedSlotIndex == slotIdx,
                        onClick = { onSlotSelect(slotIdx) },
                        isMono = true,
                        tag = "fixed_slot_$slotIdx",
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(14.dp))

        SectionLabel(stringResource(R.string.fixed_extra_pool_label))
        Spacer(Modifier.height(8.dp))
        PoolChipsRow(
            pool = state.pool,
            onToggleLower = onToggleLower,
            onToggleUpper = onToggleUpper,
            onToggleDigits = onToggleDigits,
            dimmed = state.fixedCustomFill.any { !it.isWhitespace() },
        )

        Spacer(Modifier.height(10.dp))
        CompactMonoTextField(
            value = state.fixedCustomFill,
            onValueChange = onCustomFillChange,
            label = stringResource(R.string.fixed_fill_custom_label),
            placeholder = stringResource(R.string.fixed_fill_custom_hint),
            tag = "fixed_custom_fill_input",
        )

        Spacer(Modifier.height(12.dp))
        CompactSwitchRow(
            label = stringResource(R.string.fixed_allow_repeat),
            checked = state.fixedAllowRepeat,
            onCheckedChange = onAllowRepeatChange,
            tag = "fixed_repeat_switch",
        )
    }
}

private fun buildSlotPreview(totalLen: Int, fixedText: String, slotIndex: Int): String {
    val sb = StringBuilder()
    var i = 0
    while (i < totalLen) {
        if (i == slotIndex) {
            sb.append(fixedText)
            i += fixedText.length
        } else {
            sb.append('·')
            i++
        }
    }
    return sb.toString()
}

@Composable
private fun SlotChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    isMono: Boolean = false,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(tag)
            .clickable(role = Role.RadioButton) { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = if (isMono) {
                    MonoInputStyle.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ConfigCardShell(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

private val QUICK_LENGTH_PRESETS = listOf(3, 4, 5, 8, 12, 15)

@Composable
private fun LengthSelector(
    label: String,
    selected: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel(label)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    IconButton(
                        onClick = { if (selected > 2) onSelect(selected - 1) },
                        enabled = selected > 2,
                        modifier = Modifier.testTag("${tagPrefix}_dec"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_length),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.length_option_format, selected),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("${tagPrefix}_value"),
                        maxLines = 1,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    IconButton(
                        onClick = { if (selected < 15) onSelect(selected + 1) },
                        enabled = selected < 15,
                        modifier = Modifier.testTag("${tagPrefix}_inc"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_increase_length),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Slider(
            value = selected.toFloat(),
            onValueChange = { raw ->
                val snapped = raw.roundToInt().coerceIn(2, 15)
                if (snapped != selected) onSelect(snapped)
            },
            valueRange = 2f..15f,
            steps = 12,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QUICK_LENGTH_PRESETS.forEach { preset ->
                val isSelected = preset == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("${tagPrefix}_$preset")
                        .clickable(role = Role.RadioButton) { onSelect(preset) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = preset.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TwoOptionToggle(
    leftLabel: String,
    rightLabel: String,
    leftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    leftTag: String,
    rightTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ToggleHalf(
            label = leftLabel,
            selected = leftSelected,
            onClick = onSelectLeft,
            tag = leftTag,
            modifier = Modifier.weight(1f),
        )
        ToggleHalf(
            label = rightLabel,
            selected = !leftSelected,
            onClick = onSelectRight,
            tag = rightTag,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToggleHalf(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .testTag(tag)
            .clickable(role = Role.RadioButton) { onClick() },
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = if (selected) 1.dp else 0.dp,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuantityRow(
    quantityText: String,
    onQuantityChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onQuickSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                IconButton(
                    onClick = { onStep(-1) },
                    modifier = Modifier.testTag("quantity_decrease"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_count),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            OutlinedTextField(
                value = quantityText,
                onValueChange = onQuantityChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MonoInputStyle.copy(
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quantity_input"),
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                IconButton(
                    onClick = { onStep(1) },
                    modifier = Modifier.testTag("quantity_increase"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase_count),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val presets = listOf(1, 10, 50, 100)
            val currentVal = quantityText.toIntOrNull()
            presets.forEach { preset ->
                val isSelected = currentVal == preset
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("quantity_preset_$preset")
                        .clickable { onQuickSelect(preset) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = preset.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PoolChipsRow(
    pool: PoolConfig,
    onToggleLower: () -> Unit,
    onToggleUpper: () -> Unit,
    onToggleDigits: () -> Unit,
    dimmed: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PoolToggleChip(
            label = stringResource(R.string.pool_lower),
            selected = pool.includeLower && !dimmed,
            onClick = onToggleLower,
            tag = "pool_chip_lower",
            modifier = Modifier.weight(1f),
        )
        PoolToggleChip(
            label = stringResource(R.string.pool_upper),
            selected = pool.includeUpper && !dimmed,
            onClick = onToggleUpper,
            tag = "pool_chip_upper",
            modifier = Modifier.weight(1f),
        )
        PoolToggleChip(
            label = stringResource(R.string.pool_digits),
            selected = pool.includeDigits && !dimmed,
            onClick = onToggleDigits,
            tag = "pool_chip_digits",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PoolToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier
            .height(48.dp)
            .testTag(tag),
    )
}

@Composable
private fun CompactMonoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String?,
    placeholder: String,
    tag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MonoInputStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        label = if (label != null) {
            { Text(text = label, style = MaterialTheme.typography.labelMedium) }
        } else null,
        placeholder = {
            Text(
                text = placeholder,
                style = MonoInputStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.testTag("${tag}_clear"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = stringResource(R.string.cd_clear_input),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else null,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    )
}

@Composable
private fun CompactSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}
