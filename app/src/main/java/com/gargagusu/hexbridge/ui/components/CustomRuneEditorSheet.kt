package com.gargagusu.hexbridge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.RuneCatalog
import com.gargagusu.hexbridge.data.RuneOption
import com.gargagusu.hexbridge.data.RuneTreeDefinition
import com.gargagusu.hexbridge.model.RunePageOption
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftGold

/**
 * Tek Tek Rün Dizme (Özel Rün Sayfası Düzenleyici) alt sayfası:
 * - Sayfa adı
 * - Birincil ağaç (5 resmi ağaç) -> Anahtar Rün + 3 alt rün sırası
 * - İkincil ağaç (birincilden farklı) -> Farklı 2 satırdan 2 alt rün
 * - 3 Stat Parçası (Saldırı / Esnek / Savunma)
 * - Kaydet veya doğrudan PC Köprüsüne (`APPLY_RUNES`) gönder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRuneEditorSheet(
    initialPage: RunePageOption? = null,
    canApplyToLcu: Boolean,
    applyDisabledReasonTr: String?,
    onSavePage: (page: RunePageOption, applyImmediately: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initPrimaryTree = remember(initialPage) {
        RuneCatalog.findTree(initialPage?.primaryStyleId ?: 8000)
    }
    val initSecondaryTree = remember(initialPage, initPrimaryTree) {
        val rawSub = initialPage?.subStyleId ?: 8400
        if (rawSub == initPrimaryTree.styleId) {
            RuneCatalog.findSecondaryFallbackTree(initPrimaryTree.styleId)
        } else {
            RuneCatalog.findTree(rawSub)
        }
    }

    var pageName by remember(initialPage) {
        mutableStateOf(if (initialPage?.isCustom == true) initialPage.nameTr else "")
    }
    var primaryStyleId by remember(initialPage) { mutableIntStateOf(initPrimaryTree.styleId) }
    var subStyleId by remember(initialPage) { mutableIntStateOf(initSecondaryTree.styleId) }

    val primaryTree = RuneCatalog.findTree(primaryStyleId)
    val secondaryTree = RuneCatalog.findTree(subStyleId)

    var keystoneId by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(0)
        val valid = primaryTree.keystones.firstOrNull { it.perkId == initId }?.perkId
            ?: primaryTree.keystones.first().perkId
        mutableIntStateOf(valid)
    }
    var primarySlot1Id by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(1)
        val valid = primaryTree.slot1.firstOrNull { it.perkId == initId }?.perkId
            ?: primaryTree.slot1.first().perkId
        mutableIntStateOf(valid)
    }
    var primarySlot2Id by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(2)
        val valid = primaryTree.slot2.firstOrNull { it.perkId == initId }?.perkId
            ?: primaryTree.slot2.first().perkId
        mutableIntStateOf(valid)
    }
    var primarySlot3Id by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(3)
        val valid = primaryTree.slot3.firstOrNull { it.perkId == initId }?.perkId
            ?: primaryTree.slot3.first().perkId
        mutableIntStateOf(valid)
    }

    // İkincil ağaçta seçili 2 (rowIndex -> perkId) çifti — her zaman farklı 2 satırdan
    var secondaryPicks by remember(initialPage) {
        val initialList = extractInitialSecondaryPicks(secondaryTree, initialPage)
        mutableStateOf(initialList)
    }

    var shardOffenseId by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(6)
        val valid = RuneCatalog.statShardRows[0].options.firstOrNull { it.perkId == initId }?.perkId
            ?: RuneCatalog.statShardRows[0].options.first().perkId
        mutableIntStateOf(valid)
    }
    var shardFlexId by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(7)
        val valid = RuneCatalog.statShardRows[1].options.firstOrNull { it.perkId == initId }?.perkId
            ?: RuneCatalog.statShardRows[1].options.first().perkId
        mutableIntStateOf(valid)
    }
    var shardDefenseId by remember(initialPage) {
        val initId = initialPage?.selectedPerkIds?.getOrNull(8)
        val valid = RuneCatalog.statShardRows[2].options.firstOrNull { it.perkId == initId }?.perkId
            ?: RuneCatalog.statShardRows[2].options.first().perkId
        mutableIntStateOf(valid)
    }

    fun selectPrimaryTree(newTree: RuneTreeDefinition) {
        if (newTree.styleId == primaryStyleId) return
        primaryStyleId = newTree.styleId
        keystoneId = newTree.keystones.first().perkId
        primarySlot1Id = newTree.slot1.first().perkId
        primarySlot2Id = newTree.slot2.first().perkId
        primarySlot3Id = newTree.slot3.first().perkId
        if (subStyleId == newTree.styleId) {
            val nextSub = RuneCatalog.findSecondaryFallbackTree(newTree.styleId)
            subStyleId = nextSub.styleId
            secondaryPicks = listOf(
                0 to nextSub.slot1.first().perkId,
                1 to nextSub.slot2.first().perkId,
            )
        }
    }

    fun selectSecondaryTree(newTree: RuneTreeDefinition) {
        if (newTree.styleId == subStyleId || newTree.styleId == primaryStyleId) return
        subStyleId = newTree.styleId
        secondaryPicks = listOf(
            0 to newTree.slot1.first().perkId,
            1 to newTree.slot2.first().perkId,
        )
    }

    fun selectSecondaryRune(rowIndex: Int, perkId: Int) {
        val existingRowIdx = secondaryPicks.indexOfFirst { it.first == rowIndex }
        secondaryPicks = if (existingRowIdx >= 0) {
            secondaryPicks.toMutableList().apply {
                this[existingRowIdx] = rowIndex to perkId
            }
        } else {
            // En eski seçimi bırak, yeni satırdaki seçimi ekle (her zaman farklı 2 satırdan 2 rün)
            val kept = secondaryPicks.lastOrNull()
            if (kept != null) {
                listOf(kept, rowIndex to perkId)
            } else {
                listOf(rowIndex to perkId)
            }
        }
    }

    fun buildCurrentPage(): RunePageOption {
        val sortedSec = secondaryPicks.sortedBy { it.first }
        val sec1 = sortedSec.getOrNull(0)?.second ?: secondaryTree.slot1.first().perkId
        val sec2 = sortedSec.getOrNull(1)?.second ?: secondaryTree.slot2.first().perkId
        return RuneCatalog.buildCustomRunePage(
            existingId = if (initialPage?.isCustom == true) initialPage.id else null,
            rawName = pageName,
            primaryStyleId = primaryTree.styleId,
            subStyleId = secondaryTree.styleId,
            keystoneId = keystoneId,
            primarySlot1Id = primarySlot1Id,
            primarySlot2Id = primarySlot2Id,
            primarySlot3Id = primarySlot3Id,
            secondaryPerk1Id = sec1,
            secondaryPerk2Id = sec2,
            shardOffenseId = shardOffenseId,
            shardFlexId = shardFlexId,
            shardDefenseId = shardDefenseId,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WildRiftBannerBottom,
        contentColor = InkPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WildRiftGold.copy(alpha = 0.7f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                .testTag("custom_rune_editor_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Başlık
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = WildRiftGold,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rune_editor_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = WildRiftGold,
                    )
                    Text(
                        text = stringResource(R.string.rune_editor_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
            }

            // Sayfa Adı
            OutlinedTextField(
                value = pageName,
                onValueChange = { if (it.length <= 28) pageName = it },
                label = { Text(stringResource(R.string.rune_editor_name_label)) },
                placeholder = { Text(stringResource(R.string.rune_editor_name_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = WildRiftGold,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_rune_name_input"),
            )

            // 1. BİRİNCİL AĞAÇ
            RuneSectionHeader(
                title = stringResource(R.string.rune_editor_primary_tree_label),
                badge = "${primaryTree.nameTr} (${primaryTree.styleId})",
                accent = primaryTree.accentColor,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_rune_primary_trees"),
            ) {
                items(RuneCatalog.trees, key = { "pri_${it.styleId}" }) { tree ->
                    RuneTreeChip(
                        tree = tree,
                        isSelected = tree.styleId == primaryTree.styleId,
                        onClick = { selectPrimaryTree(tree) },
                        testTag = "custom_rune_pri_tree_${tree.styleId}",
                    )
                }
            }

            // Anahtar Rün (Keystone)
            RuneRowLabel(text = stringResource(R.string.rune_editor_keystone_label), accent = primaryTree.accentColor)
            RuneOptionGridRow(
                options = primaryTree.keystones,
                selectedPerkIds = setOf(keystoneId),
                accent = primaryTree.accentColor,
                testTagPrefix = "custom_rune_keystone",
                onSelect = { keystoneId = it.perkId },
            )

            // Birincil Alt Rünler (3 sıra)
            RuneRowLabel(text = stringResource(R.string.rune_editor_slot_n, 1), accent = primaryTree.accentColor)
            RuneOptionGridRow(
                options = primaryTree.slot1,
                selectedPerkIds = setOf(primarySlot1Id),
                accent = primaryTree.accentColor,
                testTagPrefix = "custom_rune_p1",
                onSelect = { primarySlot1Id = it.perkId },
            )

            RuneRowLabel(text = stringResource(R.string.rune_editor_slot_n, 2), accent = primaryTree.accentColor)
            RuneOptionGridRow(
                options = primaryTree.slot2,
                selectedPerkIds = setOf(primarySlot2Id),
                accent = primaryTree.accentColor,
                testTagPrefix = "custom_rune_p2",
                onSelect = { primarySlot2Id = it.perkId },
            )

            RuneRowLabel(text = stringResource(R.string.rune_editor_slot_n, 3), accent = primaryTree.accentColor)
            RuneOptionGridRow(
                options = primaryTree.slot3,
                selectedPerkIds = setOf(primarySlot3Id),
                accent = primaryTree.accentColor,
                testTagPrefix = "custom_rune_p3",
                onSelect = { primarySlot3Id = it.perkId },
            )

            HorizontalDivider(color = HairlineBorder)

            // 2. İKİNCİL AĞAÇ
            RuneSectionHeader(
                title = stringResource(R.string.rune_editor_secondary_tree_label),
                badge = "${secondaryTree.nameTr} (${secondaryTree.styleId}) • 2 Rün",
                accent = secondaryTree.accentColor,
            )
            val availableSecondaryTrees = remember(primaryStyleId) {
                RuneCatalog.trees.filter { it.styleId != primaryStyleId }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_rune_secondary_trees"),
            ) {
                items(availableSecondaryTrees, key = { "sec_${it.styleId}" }) { tree ->
                    RuneTreeChip(
                        tree = tree,
                        isSelected = tree.styleId == secondaryTree.styleId,
                        onClick = { selectSecondaryTree(tree) },
                        testTag = "custom_rune_sec_tree_${tree.styleId}",
                    )
                }
            }

            Text(
                text = stringResource(R.string.rune_editor_secondary_rule_hint),
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
            )

            val selectedSecondarySet = remember(secondaryPicks) {
                secondaryPicks.map { it.second }.toSet()
            }
            secondaryTree.minorRows.forEachIndexed { rowIdx, options ->
                RuneOptionGridRow(
                    options = options,
                    selectedPerkIds = selectedSecondarySet,
                    accent = secondaryTree.accentColor,
                    testTagPrefix = "custom_rune_s${rowIdx + 1}",
                    onSelect = { option -> selectSecondaryRune(rowIdx, option.perkId) },
                )
            }

            HorizontalDivider(color = HairlineBorder)

            // 3. STAT PARÇALARI (3 SATIR)
            RuneSectionHeader(
                title = stringResource(R.string.rune_editor_shards_label),
                badge = "3/3",
                accent = HextechTeal,
            )

            RuneRowLabel(text = RuneCatalog.statShardRows[0].titleTr, accent = HextechTeal)
            RuneOptionGridRow(
                options = RuneCatalog.statShardRows[0].options,
                selectedPerkIds = setOf(shardOffenseId),
                accent = HextechTeal,
                testTagPrefix = "custom_rune_shard_0",
                onSelect = { shardOffenseId = it.perkId },
            )

            RuneRowLabel(text = RuneCatalog.statShardRows[1].titleTr, accent = HextechTeal)
            RuneOptionGridRow(
                options = RuneCatalog.statShardRows[1].options,
                selectedPerkIds = setOf(shardFlexId),
                accent = HextechTeal,
                testTagPrefix = "custom_rune_shard_1",
                onSelect = { shardFlexId = it.perkId },
            )

            RuneRowLabel(text = RuneCatalog.statShardRows[2].titleTr, accent = HextechTeal)
            RuneOptionGridRow(
                options = RuneCatalog.statShardRows[2].options,
                selectedPerkIds = setOf(shardDefenseId),
                accent = HextechTeal,
                testTagPrefix = "custom_rune_shard_2",
                onSelect = { shardDefenseId = it.perkId },
            )

            // Özet Şeridi
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${primaryTree.nameTr} (${RuneCatalog.findRuneNameById(keystoneId)}) + ${secondaryTree.nameTr}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WildRiftGold,
                    )
                    Text(
                        text = stringResource(R.string.rune_editor_summary_ready),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                }
            }

            // Kaydet & İstemciye Gönder Butonları
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onSavePage(buildCurrentPage(), false)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("custom_rune_save_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, WildRiftGold),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HextechGoldContainer.copy(alpha = 0.35f),
                        contentColor = WildRiftGold,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.rune_editor_save_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                Button(
                    onClick = {
                        onSavePage(buildCurrentPage(), true)
                        onDismiss()
                    },
                    enabled = canApplyToLcu,
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 50.dp)
                        .testTag("custom_rune_save_apply_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                        disabledContainerColor = CardSurfaceElevated,
                        disabledContentColor = InkSecondary,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canApplyToLcu) {
                            stringResource(R.string.rune_editor_save_and_apply_btn)
                        } else {
                            applyDisabledReasonTr ?: stringResource(R.string.cs_loadout_only_champ_select)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun extractInitialSecondaryPicks(
    secondaryTree: RuneTreeDefinition,
    initialPage: RunePageOption?,
): List<Pair<Int, Int>> {
    val sec1 = initialPage?.selectedPerkIds?.getOrNull(4)
    val sec2 = initialPage?.selectedPerkIds?.getOrNull(5)
    val found = mutableListOf<Pair<Int, Int>>()
    if (sec1 != null) {
        secondaryTree.minorRows.forEachIndexed { rowIdx, opts ->
            if (opts.any { it.perkId == sec1 } && found.none { it.first == rowIdx }) {
                found.add(rowIdx to sec1)
            }
        }
    }
    if (sec2 != null) {
        secondaryTree.minorRows.forEachIndexed { rowIdx, opts ->
            if (opts.any { it.perkId == sec2 } && found.none { it.first == rowIdx }) {
                found.add(rowIdx to sec2)
            }
        }
    }
    if (found.size < 2) {
        for (rowIdx in 0..2) {
            if (found.size >= 2) break
            if (found.none { it.first == rowIdx }) {
                found.add(rowIdx to secondaryTree.minorRows[rowIdx].first().perkId)
            }
        }
    }
    return found.take(2)
}

@Composable
private fun RuneSectionHeader(
    title: String,
    badge: String,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = InkPrimary,
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun RuneRowLabel(
    text: String,
    accent: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
        ),
        color = accent.copy(alpha = 0.9f),
    )
}

@Composable
private fun RuneTreeChip(
    tree: RuneTreeDefinition,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val accent = tree.accentColor
    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accent.copy(alpha = 0.24f) else CardSurface,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else HairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = tree.nameTr,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) accent else InkPrimary,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun RuneOptionGridRow(
    options: List<RuneOption>,
    selectedPerkIds: Set<Int>,
    accent: Color,
    testTagPrefix: String,
    onSelect: (RuneOption) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val isSelected = option.perkId in selectedPerkIds
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(option) }
                    .testTag("${testTagPrefix}_${option.perkId}"),
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) accent.copy(alpha = 0.22f) else CardSurface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accent else HairlineBorder,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = option.nameTr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                        color = if (isSelected) accent else InkPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
