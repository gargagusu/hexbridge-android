package com.gargagusu.hexbridge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.LobbyGameMode
import com.gargagusu.hexbridge.model.LobbySlot
import com.gargagusu.hexbridge.model.LobbyUiState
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
import java.util.Locale

fun laneRoleIcon(role: ChampionRole): ImageVector = when (role) {
    ChampionRole.TOP -> Icons.Rounded.Shield
    ChampionRole.JUNGLE -> Icons.Rounded.Forest
    ChampionRole.MID -> Icons.Rounded.Bolt
    ChampionRole.ADC -> Icons.Rounded.GpsFixed
    ChampionRole.SUPPORT -> Icons.Rounded.Favorite
    ChampionRole.ALL -> Icons.Rounded.Tune
}

@Composable
fun LobbyHeaderCard(
    isLobbyActive: Boolean,
    isSearchingMatch: Boolean,
    formattedSearchTime: String,
    occupiedSlots: Int,
    onCreateLobby: () -> Unit,
    onDisbandLobby: () -> Unit,
    isCommandSyncing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val headerBorderColor = when {
        isSearchingMatch -> HextechGold
        isLobbyActive -> HextechTeal.copy(alpha = 0.7f)
        else -> HairlineBorder
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_header_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, headerBorderColor),
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isLobbyActive) HextechTealContainer else CardSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isLobbyActive) HextechTeal.copy(alpha = 0.65f) else HairlineBorder,
                        ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = if (isSearchingMatch) HextechGold else if (isLobbyActive) HextechTeal else HextechGold,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.lobby_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.lobby_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val statusAccent = when {
                    isSearchingMatch -> HextechGold
                    isLobbyActive -> HextechTeal
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val statusContainer = when {
                    isSearchingMatch -> HextechGoldContainer
                    isLobbyActive -> HextechTealContainer
                    else -> InputSurface
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusContainer,
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = when {
                            isSearchingMatch -> stringResource(R.string.lobby_status_searching, formattedSearchTime)
                            isLobbyActive -> stringResource(R.string.lobby_status_active, occupiedSlots)
                            else -> stringResource(R.string.lobby_status_closed)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = statusAccent,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (!isLobbyActive) {
                Button(
                    onClick = onCreateLobby,
                    enabled = !isCommandSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lobby_create_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    if (isCommandSyncing) {
                        CircularProgressIndicator(
                            color = InkOnAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.lobby_create_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onDisbandLobby,
                    enabled = !isCommandSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lobby_disband_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    border = BorderStroke(1.25.dp, StatWinLow),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StatWinLow,
                    ),
                ) {
                    if (isCommandSyncing) {
                        CircularProgressIndicator(
                            color = StatWinLow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.lobby_disband_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
fun LobbyGameModeCard(
    selectedMode: LobbyGameMode,
    onSelectMode: (LobbyGameMode) -> Unit,
    liveQueueExtraLabelTr: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_game_mode_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.lobby_mode_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!liveQueueExtraLabelTr.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HextechTealContainer,
                        border = BorderStroke(0.75.dp, HextechTeal.copy(alpha = 0.75f)),
                    ) {
                        Text(
                            text = liveQueueExtraLabelTr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HextechTeal,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LobbyGameMode.entries, key = { it.name }) { mode ->
                    val isSelected = mode == selectedMode
                    val shape = RoundedCornerShape(12.dp)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(shape)
                            .clickable { onSelectMode(mode) }
                            .testTag("lobby_mode_${mode.name.lowercase(Locale.US)}"),
                        shape = shape,
                        color = if (isSelected) HextechGoldContainer else InputSurface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) HextechGold else HairlineBorder,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.labelTr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected) HextechGold else MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LobbyRolePreferencesCard(
    primaryRole: ChampionRole,
    secondaryRole: ChampionRole,
    onSelectPrimary: (ChampionRole) -> Unit,
    onSelectSecondary: (ChampionRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_role_preferences_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.lobby_roles_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_primary_role_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = HextechTeal,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                RoleChipRow(
                    selectedRole = primaryRole,
                    accentTeal = true,
                    testTagPrefix = "lobby_primary_role",
                    onRoleSelected = onSelectPrimary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_secondary_role_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = HextechGold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                RoleChipRow(
                    selectedRole = secondaryRole,
                    accentTeal = false,
                    testTagPrefix = "lobby_secondary_role",
                    onRoleSelected = onSelectSecondary,
                )
            }
        }
    }
}

@Composable
private fun RoleChipRow(
    selectedRole: ChampionRole,
    accentTeal: Boolean,
    testTagPrefix: String,
    onRoleSelected: (ChampionRole) -> Unit,
) {
    val accent = if (accentTeal) HextechTeal else HextechGold
    val container = if (accentTeal) HextechTealContainer else HextechGoldContainer

    // Tüm 5 koridor (Üst, Orman, Orta, Alt, Destek) standart mobil genişlikte kırpılmadan tek satıra sığar;
    // çok dar ekranlarda (< 290dp) yatay kaydırma devreye girer.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val fitsAllFiveWithoutScroll = maxWidth >= 290.dp

        if (fitsAllFiveWithoutScroll) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LobbyUiState.selectableRoles.forEach { role ->
                    RoleChipItem(
                        role = role,
                        isSelected = role == selectedRole,
                        accent = accent,
                        container = container,
                        testTag = "${testTagPrefix}_${role.name.lowercase(Locale.US)}",
                        onClick = { onRoleSelected(role) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LobbyUiState.selectableRoles.forEach { role ->
                    RoleChipItem(
                        role = role,
                        isSelected = role == selectedRole,
                        accent = accent,
                        container = container,
                        testTag = "${testTagPrefix}_${role.name.lowercase(Locale.US)}",
                        onClick = { onRoleSelected(role) },
                        modifier = Modifier.widthIn(min = 58.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleChipItem(
    role: ChampionRole,
    isSelected: Boolean,
    accent: Color,
    container: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (isSelected) container else InputSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else HairlineBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = laneRoleIcon(role),
                contentDescription = null,
                tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = role.labelTr,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * 5 Kişilik Lobi Kadrosu — Kompakt 3 + 2 Yan Yana Izgara Yerleşimi:
 * 1. Satır: 3 eşit genişlikte kart (Slot 1–3)
 * 2. Satır: Ortalanmış 2 eşit genişlikte kart (Slot 4–5)
 * Her kartta taşmayan oyuncu adı, lider tacı, 1./2. koridor ikonları ve boş slotlarda "Davet Et" yer alır.
 */
@Composable
fun LobbyRosterCard(
    slots: List<LobbySlot>,
    modifier: Modifier = Modifier,
) {
    val occupiedCount = slots.count { !it.isEmpty }
    val topRowSlots = slots.take(3)
    val bottomRowSlots = slots.drop(3).take(2)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_roster_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.lobby_slots_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HextechTealContainer,
                    border = BorderStroke(0.75.dp, HextechTeal.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "$occupiedCount/5",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HextechTeal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // 1. Satır: 3 kompakt kart yan yana
            if (topRowSlots.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    topRowSlots.forEach { slot ->
                        LobbyCompactSlotCard(
                            slot = slot,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 2. Satır: 2 kompakt kart aynı kart genişliğinde ortalanmış (3 + 2 düzeni)
            if (bottomRowSlots.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))
                    bottomRowSlots.forEachIndexed { index, slot ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        LobbyCompactSlotCard(
                            slot = slot,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.weight(0.5f))
                }
            }
        }
    }
}

@Composable
private fun LobbyCompactSlotCard(
    slot: LobbySlot,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)

    if (slot.isEmpty) {
        Surface(
            modifier = modifier
                .heightIn(min = 128.dp)
                .testTag("lobby_empty_slot_${slot.slotIndex}"),
            shape = shape,
            color = InputSurface,
            border = BorderStroke(1.dp, HairlineBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CardSurfaceElevated)
                        .border(1.dp, HairlineBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.lobby_slot_number_format, slot.slotIndex + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = stringResource(R.string.lobby_empty_slot_title),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
    } else {
        val frameBorderColor = if (slot.isHost) HextechGold else HextechTeal.copy(alpha = 0.7f)
        Surface(
            modifier = modifier
                .heightIn(min = 128.dp)
                .testTag("lobby_member_slot_${slot.slotIndex}"),
            shape = shape,
            color = if (slot.isLocalPlayer) HextechTealContainer.copy(alpha = 0.4f) else CardSurfaceElevated,
            border = BorderStroke(
                width = if (slot.isHost) 1.5.dp else 1.dp,
                color = frameBorderColor,
            ),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (slot.isHost) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = stringResource(R.string.lobby_host_badge),
                        tint = HextechGold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(15.dp),
                    )
                }

                if (slot.isReady) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.lobby_ready_badge),
                        tint = StatWinHigh,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(15.dp),
                    )
                }

                // Orta: Çerçeveli avatar, taşmayan ad, 1./2. koridor ikonları
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (slot.isHost) HextechGoldContainer else InputSurface)
                            .border(1.5.dp, frameBorderColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (slot.isHost) Icons.Rounded.WorkspacePremium else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (slot.isHost) HextechGold else HextechTeal,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = slot.summonerName.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = if (slot.isHost) {
                            stringResource(R.string.lobby_host_short_badge)
                        } else {
                            slot.tagLine.orEmpty()
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (slot.isHost) HextechGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )

                    val readyColor = if (slot.isReady) StatWinHigh else HextechGold
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = readyColor.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, readyColor.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = if (slot.isReady) {
                                stringResource(R.string.lobby_ready_badge)
                            } else {
                                stringResource(R.string.lobby_not_ready_badge)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = readyColor,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    if (slot.primaryRole != null || slot.secondaryRole != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            slot.primaryRole?.let { primary ->
                                CompactSlotLaneBadge(
                                    orderPrefix = "1.",
                                    role = primary,
                                    accentColor = HextechTeal,
                                    containerColor = HextechTealContainer,
                                )
                            }
                            slot.secondaryRole?.let { secondary ->
                                CompactSlotLaneBadge(
                                    orderPrefix = "2.",
                                    role = secondary,
                                    accentColor = HextechGold,
                                    containerColor = HextechGoldContainer,
                                )
                            }
                        }

                        val laneSummary = listOfNotNull(
                            slot.primaryRole?.labelTr,
                            slot.secondaryRole?.labelTr,
                        ).joinToString(" / ")
                        if (laneSummary.isNotEmpty()) {
                            Text(
                                text = laneSummary,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSlotLaneBadge(
    orderPrefix: String,
    role: ChampionRole,
    accentColor: Color,
    containerColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = containerColor.copy(alpha = 0.78f),
        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = orderPrefix,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = accentColor,
                softWrap = false,
            )
            Icon(
                imageVector = laneRoleIcon(role),
                contentDescription = stringResource(R.string.lobby_slot_lane_cd, orderPrefix, role.labelTr),
                tint = accentColor,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

/**
 * Lobi Alt Kontrol Çubuğu ("Maç Ara" / "Aranıyor... (İptal Et)" + Koridor Seçici):
 * `SEARCHING_MATCH` durumunda canlı sıra sayacı ve iptal aksiyonu sunar.
 */
@Composable
fun LobbyMatchSearchBar(
    isSearchingMatch: Boolean,
    formattedSearchTime: String,
    primaryRole: ChampionRole,
    secondaryRole: ChampionRole,
    onStartSearch: () -> Unit,
    onCancelSearch: () -> Unit,
    onOpenRolePicker: () -> Unit,
    isCommandSyncing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_match_search_bar"),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(
            width = if (isSearchingMatch) 1.5.dp else 1.dp,
            color = if (isSearchingMatch) HextechGold else HextechTeal.copy(alpha = 0.55f),
        ),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isSearchingMatch) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            color = HextechGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.lobby_searching_banner_format, formattedSearchTime),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = HextechGold,
                        )
                    }
                }
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = HextechGold,
                    trackColor = HairlineBorder,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Koridor Seçici Butonu (min 48dp dokunma alanı)
                Surface(
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenRolePicker)
                        .testTag("lobby_bar_role_picker_btn"),
                    shape = RoundedCornerShape(12.dp),
                    color = InputSurface,
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = laneRoleIcon(primaryRole),
                            contentDescription = stringResource(R.string.lobby_role_picker_cd),
                            tint = HextechTeal,
                            modifier = Modifier.size(18.dp),
                        )
                        Icon(
                            imageVector = laneRoleIcon(secondaryRole),
                            contentDescription = null,
                            tint = HextechGold,
                            modifier = Modifier.size(15.dp),
                        )
                        Column {
                            Text(
                                text = primaryRole.labelTr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HextechTeal,
                                softWrap = false,
                            )
                            Text(
                                text = secondaryRole.labelTr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = HextechGold,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Büyük "Maç Ara" / "Aranıyor... (İptal Et)" Butonu (min 50dp)
                if (!isSearchingMatch) {
                    Button(
                        onClick = onStartSearch,
                        enabled = !isCommandSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("lobby_find_match_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HextechTeal,
                            contentColor = InkOnAccent,
                        ),
                    ) {
                        if (isCommandSyncing) {
                            CircularProgressIndicator(
                                color = InkOnAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.lobby_find_match_button),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            softWrap = false,
                        )
                    }
                } else {
                    Button(
                        onClick = onCancelSearch,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("lobby_cancel_search_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatWinLow.copy(alpha = 0.2f),
                            contentColor = StatWinLow,
                        ),
                        border = BorderStroke(1.25.dp, StatWinLow),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.lobby_searching_cancel_button),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
fun LobbyClosedStateCard(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_closed_state_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(CardSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = HextechGold,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = stringResource(R.string.lobby_closed_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.lobby_closed_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RolePreferenceBottomSheet(
    primaryRole: ChampionRole,
    secondaryRole: ChampionRole,
    onSelectPrimary: (ChampionRole) -> Unit,
    onSelectSecondary: (ChampionRole) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("lobby_role_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.lobby_role_picker_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_primary_role_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = HextechTeal,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                RoleChipRow(
                    selectedRole = primaryRole,
                    accentTeal = true,
                    testTagPrefix = "sheet_primary_role",
                    onRoleSelected = onSelectPrimary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_secondary_role_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = HextechGold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                RoleChipRow(
                    selectedRole = secondaryRole,
                    accentTeal = false,
                    testTagPrefix = "sheet_secondary_role",
                    onRoleSelected = onSelectSecondary,
                )
            }
        }
    }
}
