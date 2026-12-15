package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.ChampionSelectCandidate
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.LoadoutSyncState
import com.gargagusu.hexbridge.model.RunePageOption
import com.gargagusu.hexbridge.model.SummonerSpellOption
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow

/**
 * Ban / seçim engelleme uyarı çubuğu (ör. "Takım arkadaşın bu şampiyonu göstermek istiyor, banlanamaz").
 */
@Composable
fun GuardWarningBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_guard_warning_banner"),
        shape = RoundedCornerShape(14.dp),
        color = StatWinLow.copy(alpha = 0.16f),
        border = BorderStroke(1.25.dp, StatWinLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = StatWinLow,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cs_dismiss_warning_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cs_dismiss_warning_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Rün ve Sihirdar Büyüsü LCU aktarım sonucu bildirim çubuğu:
 * - Başarıda yeşil "Rün ve Büyüler İstemciye Aktarıldı"
 * - Hatada LCU'dan dönen gerçek hata mesajı
 */
@Composable
fun LoadoutSyncBanner(
    loadoutSyncState: LoadoutSyncState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (loadoutSyncState) {
        LoadoutSyncState.Idle -> Unit

        is LoadoutSyncState.Sending -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("cs_loadout_sending_banner"),
                shape = RoundedCornerShape(14.dp),
                color = HextechTealContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, HextechTeal),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = HextechTeal,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = loadoutSyncState.labelTr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        is LoadoutSyncState.Success -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("cs_loadout_success_banner"),
                shape = RoundedCornerShape(14.dp),
                color = StatWinHigh.copy(alpha = 0.16f),
                border = BorderStroke(1.25.dp, StatWinHigh),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatWinHigh,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = loadoutSyncState.messageTr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = StatWinHigh,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cs_dismiss_loadout_feedback_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cs_dismiss_warning_cd),
                            tint = StatWinHigh,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        is LoadoutSyncState.Error -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("cs_loadout_error_banner"),
                shape = RoundedCornerShape(14.dp),
                color = StatWinLow.copy(alpha = 0.16f),
                border = BorderStroke(1.25.dp, StatWinLow),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = StatWinLow,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = loadoutSyncState.messageTr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cs_dismiss_loadout_feedback_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cs_dismiss_warning_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Alt Lobi Kontrol Çubuğu:
 * - D / F Sihirdar Büyüsü butonları + Rün seçici + Banla / Seç & Kilitle
 * - LCU'ya doğrudan aktarım yapan "Rün & Büyüleri İstemciye Aktar" butonu
 *   (yalnızca PC Köprüsü bağlıyken ve LCU aşaması `ChampSelect` iken aktif;
 *   aksi halde buton üzerinde neden uygulanamadığı açıkça yazar).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyControlBar(
    phase: ChampionSelectPhase,
    highlightedChampion: ChampionSelectCandidate?,
    isMyTurn: Boolean,
    ddragonVersion: String,
    selectedSpell1: SummonerSpellOption,
    selectedSpell2: SummonerSpellOption,
    selectedRunePage: RunePageOption,
    customRunePages: List<RunePageOption>,
    canApplyLoadoutToLcu: Boolean,
    loadoutDisabledReasonTr: String?,
    loadoutSyncState: LoadoutSyncState,
    onBanConfirm: (ChampionSelectCandidate) -> Unit,
    onPickLockConfirm: (ChampionSelectCandidate) -> Unit,
    onSelectSpell: (slot: Int, spell: SummonerSpellOption) -> Unit,
    onSelectRune: (RunePageOption) -> Unit,
    onSaveCustomRunePage: (RunePageOption, Boolean) -> Unit,
    onDeleteCustomRunePage: (String) -> Unit,
    onApplySpells: () -> Unit,
    onApplyRune: () -> Unit,
    onApplyLoadout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingSpellSlot by remember { mutableIntStateOf(0) }
    var showRuneSheet by remember { mutableStateOf(false) }
    var showCustomRuneEditor by remember { mutableStateOf(false) }
    var editingCustomRunePage by remember { mutableStateOf<RunePageOption?>(null) }

    val isBanMode = phase == ChampionSelectPhase.BAN_PHASE
    val isPickMode = phase == ChampionSelectPhase.PICK_PHASE
    val showPrimaryButton = isBanMode || isPickMode
    val isSendingLoadout = loadoutSyncState is LoadoutSyncState.Sending
    val canAct = when {
        isBanMode -> highlightedChampion != null // Eş zamanlı ban — sıra bekleme yok
        isPickMode -> isMyTurn && highlightedChampion != null
        else -> false
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_lobby_control_bar"),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SummonerSpellButton(
                    keyLabel = "D",
                    spell = selectedSpell1,
                    ddragonVersion = ddragonVersion,
                    onClick = { editingSpellSlot = 1 },
                    testTag = "cs_spell_slot_1",
                )
                SummonerSpellButton(
                    keyLabel = "F",
                    spell = selectedSpell2,
                    ddragonVersion = ddragonVersion,
                    onClick = { editingSpellSlot = 2 },
                    testTag = "cs_spell_slot_2",
                )

                // Rün Seçici Butonu (min 48dp)
                val runeBtnInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .then(if (showPrimaryButton) Modifier else Modifier.weight(1f))
                        .heightIn(min = 48.dp)
                        .tactilePressScale(runeBtnInteraction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = runeBtnInteraction,
                            indication = ripple(color = HextechGold.copy(alpha = 0.25f)),
                            onClick = { showRuneSheet = true },
                        )
                        .testTag("cs_rune_selector_btn"),
                    shape = RoundedCornerShape(10.dp),
                    color = InputSurface,
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = selectedRunePage.nameTr,
                            tint = HextechGold,
                            modifier = Modifier.size(18.dp),
                        )
                        if (!showPrimaryButton) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedRunePage.nameTr,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${selectedRunePage.treeTr} • ${selectedRunePage.subTreeTr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HextechGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Ana Banla / Seç & Kilitle Butonu (min 48dp, press scale + renk geçişli)
                if (showPrimaryButton) {
                    val primaryBtnInteraction = remember { MutableInteractionSource() }
                    val primaryBtnColor by animateColorAsState(
                        targetValue = if (isBanMode) StatWinLow else HextechTeal,
                        animationSpec = tween(durationMillis = 240),
                        label = "cs_primary_action_color",
                    )
                    val buttonText = when {
                        isBanMode && highlightedChampion != null ->
                            "${stringResource(R.string.cs_action_ban)}: ${highlightedChampion.name}"
                        isBanMode -> stringResource(R.string.cs_action_ban)
                        !isMyTurn -> stringResource(R.string.cs_waiting_turn_reason)
                        highlightedChampion != null ->
                            "${stringResource(R.string.cs_action_pick_lock)}: ${highlightedChampion.name}"
                        else -> stringResource(R.string.cs_action_pick_lock)
                    }

                    Button(
                        onClick = {
                            highlightedChampion?.let { champ ->
                                if (isBanMode) onBanConfirm(champ) else onPickLockConfirm(champ)
                            }
                        },
                        enabled = canAct,
                        interactionSource = primaryBtnInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tactilePressScale(primaryBtnInteraction, pressedScale = 0.96f)
                            .testTag(if (isBanMode) "cs_action_bar_ban_btn" else "cs_action_bar_pick_lock_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryBtnColor,
                            contentColor = InkOnAccent,
                            disabledContainerColor = CardSurfaceElevated,
                            disabledContentColor = if (isPickMode && !isMyTurn) HextechGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Icon(
                            imageVector = when {
                                isPickMode && !isMyTurn -> Icons.Rounded.HourglassTop
                                isBanMode -> Icons.Rounded.Block
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Rün & Büyüleri LCU İstemcisine Aktar Butonu (durum korumalı + press scale)
            val applyLoadoutInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onApplyLoadout,
                enabled = canApplyLoadoutToLcu && !isSendingLoadout,
                interactionSource = applyLoadoutInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .tactilePressScale(applyLoadoutInteraction, pressedScale = 0.96f)
                    .testTag("cs_apply_loadout_btn"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechGold,
                    contentColor = InkOnAccent,
                    disabledContainerColor = CardSurfaceElevated,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                if (isSendingLoadout) {
                    CircularProgressIndicator(
                        color = HextechGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (canApplyLoadoutToLcu) Icons.Rounded.CloudUpload else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isSendingLoadout -> stringResource(R.string.cs_loadout_sending_btn)
                        !canApplyLoadoutToLcu -> loadoutDisabledReasonTr
                            ?: stringResource(R.string.cs_loadout_only_champ_select)
                        else -> stringResource(
                            R.string.cs_apply_loadout_btn_format,
                            selectedRunePage.nameTr,
                            selectedSpell1.nameTr,
                            selectedSpell2.nameTr,
                        )
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    // Sihirdar Büyüsü Seçim Sheet (D / F)
    if (editingSpellSlot in 1..2) {
        val currentSpell = if (editingSpellSlot == 1) selectedSpell1 else selectedSpell2
        val otherSpell = if (editingSpellSlot == 1) selectedSpell2 else selectedSpell1
        val slotKey = if (editingSpellSlot == 1) "D" else "F"

        ModalBottomSheet(
            onDismissRequest = { editingSpellSlot = 0 },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardSurface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.cs_spell_picker_slot_title, slotKey),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )

                // Canlı D / F önizleme şeridi
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InputSurface,
                    border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "D: ${selectedSpell1.nameTr} (${selectedSpell1.lcuSpellId})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HextechTeal,
                        )
                        Text(
                            text = "F: ${selectedSpell2.nameTr} (${selectedSpell2.lcuSpellId})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HextechGold,
                        )
                    }
                }

                DDragonUrlProvider.officialSummonerSpells.forEach { spell ->
                    val isSelected = spell.lcuSpellId == currentSpell.lcuSpellId
                    val isInOtherSlot = spell.lcuSpellId == otherSpell.lcuSpellId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectSpell(editingSpellSlot, spell)
                            }
                            .testTag("cs_spell_option_${spell.lcuSpellId}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) HextechTealContainer else CardSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isSelected -> HextechTeal
                                isInOtherSlot -> HextechGold.copy(alpha = 0.65f)
                                else -> HairlineBorder
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SummonerSpellIcon(
                                spell = spell,
                                ddragonVersion = ddragonVersion,
                                modifier = Modifier.size(34.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spell.nameTr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = if (isInOtherSlot) {
                                        stringResource(R.string.cs_spell_swap_hint, spell.lcuSpellId)
                                    } else {
                                        stringResource(R.string.cs_spell_id_label, spell.lcuSpellId)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isInOtherSlot) HextechGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = HextechTeal,
                                )
                            } else if (isInOtherSlot) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = HextechGold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.size(4.dp))

                Button(
                    onClick = {
                        onApplySpells()
                        editingSpellSlot = 0
                    },
                    enabled = canApplyLoadoutToLcu && !isSendingLoadout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("cs_apply_spells_sheet_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                        disabledContainerColor = CardSurfaceElevated,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        imageVector = if (canApplyLoadoutToLcu) Icons.Rounded.CloudUpload else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (canApplyLoadoutToLcu) {
                            stringResource(R.string.cs_apply_spells_btn)
                        } else {
                            loadoutDisabledReasonTr ?: stringResource(R.string.cs_loadout_only_champ_select)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }

    // Rün Seçim Sheet (Özel Rün Sayfalarım + 6 Hazır Sayfa + Tek Tek Rün Diz)
    if (showRuneSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRuneSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardSurface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.cs_rune_picker_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = stringResource(R.string.cs_rune_picker_lcu_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Özel Rün Sayfası Oluştur Butonu
                OutlinedButton(
                    onClick = {
                        editingCustomRunePage = null
                        showRuneSheet = false
                        showCustomRuneEditor = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cs_create_custom_rune_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.25.dp, HextechTeal),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HextechTealContainer.copy(alpha = 0.45f),
                        contentColor = HextechTeal,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.rune_editor_create_new_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }

                // Kayıtlı Özel Rün Sayfaları
                if (customRunePages.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.rune_editor_custom_section_title, customRunePages.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = HextechTeal,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    customRunePages.forEach { rune ->
                        val isSelected = rune.id == selectedRunePage.id
                        RunePageOptionRow(
                            rune = rune,
                            isSelected = isSelected,
                            onSelect = { onSelectRune(rune) },
                            onEdit = {
                                editingCustomRunePage = rune
                                showRuneSheet = false
                                showCustomRuneEditor = true
                            },
                            onDelete = { onDeleteCustomRunePage(rune.id) },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.rune_editor_presets_section_title, DDragonUrlProvider.officialRunePages.size),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = HextechGold,
                    modifier = Modifier.padding(top = 4.dp),
                )

                DDragonUrlProvider.officialRunePages.forEach { rune ->
                    val isSelected = rune.id == selectedRunePage.id
                    RunePageOptionRow(
                        rune = rune,
                        isSelected = isSelected,
                        onSelect = { onSelectRune(rune) },
                        onEdit = {
                            editingCustomRunePage = rune
                            showRuneSheet = false
                            showCustomRuneEditor = true
                        },
                        onDelete = null,
                    )
                }

                Spacer(modifier = Modifier.size(4.dp))

                Button(
                    onClick = {
                        onApplyRune()
                        showRuneSheet = false
                    },
                    enabled = canApplyLoadoutToLcu && !isSendingLoadout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("cs_apply_runes_sheet_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechGold,
                        contentColor = InkOnAccent,
                        disabledContainerColor = CardSurfaceElevated,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        imageVector = if (canApplyLoadoutToLcu) Icons.Rounded.CloudUpload else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (canApplyLoadoutToLcu) {
                            stringResource(R.string.cs_apply_runes_btn, selectedRunePage.nameTr)
                        } else {
                            loadoutDisabledReasonTr ?: stringResource(R.string.cs_loadout_only_champ_select)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }

    if (showCustomRuneEditor) {
        CustomRuneEditorSheet(
            initialPage = editingCustomRunePage,
            canApplyToLcu = canApplyLoadoutToLcu && !isSendingLoadout,
            applyDisabledReasonTr = loadoutDisabledReasonTr,
            onSavePage = { savedPage, applyImmediately ->
                onSaveCustomRunePage(savedPage, applyImmediately)
            },
            onDismiss = {
                showCustomRuneEditor = false
                editingCustomRunePage = null
            },
        )
    }
}

@Composable
private fun RunePageOptionRow(
    rune: RunePageOption,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
            .testTag("cs_rune_option_${rune.id}"),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) HextechGoldContainer else CardSurfaceElevated,
        border = BorderStroke(1.dp, if (isSelected) HextechGold else HairlineBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rune.nameTr,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${rune.treeTr} (${rune.primaryStyleId}) • ${rune.subTreeTr} (${rune.subStyleId}) • ${rune.selectedPerkIds.size}/9",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rune.isCustom) HextechTeal else HextechGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = HextechGold,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("cs_rune_edit_${rune.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.rune_editor_edit_cd),
                    tint = HextechTeal,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("cs_rune_delete_${rune.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.rune_editor_delete_cd),
                        tint = StatWinLow,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummonerSpellButton(
    keyLabel: String,
    spell: SummonerSpellOption,
    ddragonVersion: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(InputSurface)
            .border(1.dp, HextechTeal.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        SummonerSpellIcon(
            spell = spell,
            ddragonVersion = ddragonVersion,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = CardSurface.copy(alpha = 0.92f),
            border = BorderStroke(0.75.dp, HextechGold.copy(alpha = 0.8f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp),
        ) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = HextechGold,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
            )
        }
    }
}

@Composable
private fun SummonerSpellIcon(
    spell: SummonerSpellOption,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(DDragonUrlProvider.summonerSpellIconUrl(spell.spellId, ddragonVersion))
            .crossfade(true)
            .build(),
        contentDescription = stringResource(R.string.cs_spell_cd, spell.nameTr),
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = spell.nameTr.take(2).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = HextechTeal,
                )
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = spell.nameTr.take(2).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = HextechTeal,
                )
            }
        },
    )
}
