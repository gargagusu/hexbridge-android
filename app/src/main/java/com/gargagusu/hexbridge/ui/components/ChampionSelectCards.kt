package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSelectCandidate
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.ChampionSkin
import com.gargagusu.hexbridge.model.SkinLoadState
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import java.util.Locale

val CHAMPION_GRID_MIN_TILE_WIDTH: Dp = 64.dp
val CHAMPION_GRID_HORIZONTAL_GAP: Dp = 6.dp
val CHAMPION_GRID_VERTICAL_GAP: Dp = 8.dp

/**
 * CSS `repeat(auto-fill, minmax(64px, 1fr))` karşılığı duyarlı sütun sayısı hesabı.
 */
fun calculateResponsiveGridColumns(availableWidth: Dp): Int {
    if (availableWidth <= 0.dp) return 2
    return (((availableWidth + CHAMPION_GRID_HORIZONTAL_GAP) /
        (CHAMPION_GRID_MIN_TILE_WIDTH + CHAMPION_GRID_HORIZONTAL_GAP)).toInt())
        .coerceAtLeast(2)
}

/**
 * Türkçe koridor filtre çubuğu: Tümü, Üst, Orman, Orta, Alt, Destek.
 * Yatay kaydırılabilir, en az 44dp dokunma yüksekliğinde, harf/kelime kırpmasız.
 */
@Composable
fun TurkishRoleFilterBar(
    selectedRole: ChampionRole,
    onRoleSelected: (ChampionRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_turkish_role_filter_bar"),
        contentPadding = PaddingValues(start = 16.dp, end = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(ChampionRole.entries, key = { "tr_role_${it.name}" }) { role ->
            val isSelected = role == selectedRole
            val chipShape = RoundedCornerShape(12.dp)
            val chipInteraction = remember { MutableInteractionSource() }
            val chipBg by animateColorAsState(
                targetValue = if (isSelected) HextechTealContainer else CardSurface,
                animationSpec = tween(200),
                label = "role_chip_bg_${role.name}",
            )
            val chipBorder by animateColorAsState(
                targetValue = if (isSelected) HextechTeal else HairlineBorder,
                animationSpec = tween(200),
                label = "role_chip_border_${role.name}",
            )
            Surface(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .tactilePressScale(chipInteraction, pressedScale = 0.94f)
                    .clip(chipShape)
                    .clickable(
                        interactionSource = chipInteraction,
                        indication = ripple(color = HextechTeal.copy(alpha = 0.25f)),
                        onClick = { onRoleSelected(role) },
                    )
                    .testTag("cs_role_chip_${role.name.lowercase(Locale.US)}"),
                shape = chipShape,
                color = chipBg,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = chipBorder,
                ),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = role.labelTr,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) HextechTeal else MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * LCU bağlantı ve sıralama durumu bilgilendirme şeridi.
 * Bağlı değilken sahte veri uydurmaz; açıkça LCU istemci verisi beklendiğini belirtir.
 */
@Composable
fun LcuSyncStatusPill(
    isConnected: Boolean,
    modifier: Modifier = Modifier,
) {
    val tint = if (isConnected) HextechTeal else HextechGold
    val icon = if (isConnected) Icons.Rounded.Link else Icons.Rounded.LinkOff
    val text = if (isConnected) {
        stringResource(R.string.cs_lcu_connected_banner)
    } else {
        stringResource(R.string.cs_lcu_waiting_banner)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_lcu_status_pill"),
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DataDragonVersionBanner(
    version: String,
    usedFallbackVersion: Boolean,
    totalCount: Int,
    modifier: Modifier = Modifier,
) {
    val tint = if (usedFallbackVersion) HextechGold else HextechTeal
    val icon = if (usedFallbackVersion) Icons.Rounded.WarningAmber else Icons.Rounded.CloudDone
    val message = if (usedFallbackVersion) {
        stringResource(R.string.cs_data_source_fallback_version, version, totalCount)
    } else {
        stringResource(R.string.cs_data_source_live, version, totalCount)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_ddragon_version_banner"),
        shape = RoundedCornerShape(10.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ChampionListLoadingCard(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_champions_loading_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                color = HextechTeal,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = stringResource(R.string.cs_loading_champions_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.cs_loading_champions_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ChampionListErrorCard(
    errorMessage: String,
    usedFallbackVersion: Boolean,
    ddragonVersion: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_champions_error_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = StatWinLow,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = stringResource(R.string.cs_error_champions_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (usedFallbackVersion) {
                Text(
                    text = stringResource(R.string.cs_error_fallback_version_note, ddragonVersion),
                    style = MaterialTheme.typography.labelSmall,
                    color = HextechGold,
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .heightIn(min = 46.dp)
                    .testTag("cs_retry_champions_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechTeal,
                    contentColor = InkOnAccent,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cs_retry_button),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * LazyColumn içinde sanallaştırılmış ızgara satırı — 170+ Data Dragon şampiyonunu akıcı gösterir.
 */
@Composable
fun ChampionGridRow(
    rowItems: List<ChampionSelectCandidate>,
    columnCount: Int,
    ddragonVersion: String,
    phase: ChampionSelectPhase,
    favoriteChampionIds: Set<String>,
    bannedChampionIds: Set<String>,
    unavailableChampionIds: Set<String>,
    teammateIntentChampionIds: Set<String>,
    highlightedChampionId: String?,
    onChampionTap: (ChampionSelectCandidate) -> Unit,
    onToggleFavorite: (ChampionSelectCandidate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CHAMPION_GRID_HORIZONTAL_GAP),
    ) {
        rowItems.forEach { candidate ->
            val isBanned = candidate.championId in bannedChampionIds
            val isUnavailable = candidate.championId in unavailableChampionIds
            val isTeamIntent = candidate.championId in teammateIntentChampionIds
            val isHighlighted = !isBanned && !isUnavailable && highlightedChampionId == candidate.championId
            val isFavorite = candidate.championId in favoriteChampionIds
            ChampionGridTile(
                candidate = candidate,
                ddragonVersion = ddragonVersion,
                phase = phase,
                isFavorite = isFavorite,
                isTeamIntent = isTeamIntent,
                isBanned = isBanned,
                isUnavailable = isUnavailable,
                isHighlighted = isHighlighted,
                onClick = { onChampionTap(candidate) },
                onToggleFavorite = { onToggleFavorite(candidate) },
                testTagPrefix = "cs_grid_tile",
                modifier = Modifier.weight(1f),
            )
        }
        repeat(columnCount - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun ChampionGridTile(
    candidate: ChampionSelectCandidate,
    ddragonVersion: String,
    phase: ChampionSelectPhase,
    isFavorite: Boolean,
    isTeamIntent: Boolean,
    isBanned: Boolean,
    isUnavailable: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    testTagPrefix: String = "cs_grid_tile",
    modifier: Modifier = Modifier,
) {
    val isBanMode = phase == ChampionSelectPhase.BAN_PHASE
    val isBlocked = isBanned || isUnavailable
    val activeAccent = if (isBanMode) StatWinLow else HextechGold

    val tileInteraction = remember { MutableInteractionSource() }
    val targetBorderColor = when {
        isBanned -> StatWinLow.copy(alpha = 0.85f)
        isUnavailable -> HairlineBorder
        isHighlighted -> activeAccent
        isTeamIntent -> HextechTeal
        isFavorite -> HextechGold.copy(alpha = 0.65f)
        else -> HairlineBorder
    }
    val targetBgColor = when {
        isBanned -> StatWinLow.copy(alpha = 0.14f)
        isUnavailable -> CardSurface.copy(alpha = 0.52f)
        isHighlighted && isBanMode -> StatWinLow.copy(alpha = 0.18f)
        isHighlighted -> HextechGoldContainer.copy(alpha = 0.72f)
        isTeamIntent -> HextechTealContainer.copy(alpha = 0.45f)
        else -> CardSurface
    }

    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 250),
        label = "tile_border",
    )
    val containerColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 250),
        label = "tile_bg",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isHighlighted || isTeamIntent || isBanned) 1.75.dp else 1.dp,
        animationSpec = tween(durationMillis = 220),
        label = "tile_border_width",
    )
    val tileShape = RoundedCornerShape(10.dp)

    Surface(
        modifier = modifier
            .tactilePressScale(tileInteraction, pressedScale = 0.93f)
            .clip(tileShape)
            .clickable(
                enabled = !isBlocked,
                interactionSource = tileInteraction,
                indication = ripple(color = activeAccent.copy(alpha = 0.28f)),
                onClick = onClick,
            )
            .testTag("${testTagPrefix}_${candidate.championId.lowercase(Locale.US)}"),
        shape = tileShape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = if (isHighlighted) 4.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // 1) Şampiyon ikonu (1:1 kare, kenar rengi yumuşak geçişli)
            ChampionSquarePortrait(
                imageUrl = DDragonUrlProvider.championIconUrl(candidate.championId, ddragonVersion),
                name = candidate.name,
                borderColor = borderColor,
                isBanned = isBanned,
                isUnavailable = isUnavailable,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )

            // 2) Kısa şampiyon adı (taşarsa ... ile kesilir)
            Text(
                text = candidate.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (isBlocked) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            // 3) Takım İstiyor rozeti
            if (isTeamIntent && !isBlocked) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = HextechTealContainer,
                    border = BorderStroke(0.75.dp, HextechTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_intent_badge_${candidate.championId.lowercase(Locale.US)}"),
                ) {
                    Text(
                        text = stringResource(R.string.cs_badge_team_intent),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = HextechTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.5.dp),
                    )
                }
            }

            // 4) Alt durum veya Favori yıldız butonu
            when {
                isBanned -> {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StatWinLow.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.cs_grid_banned_short),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = StatWinLow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                isUnavailable -> {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = InputSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.cs_badge_unavailable),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                else -> {
                    val favShape = RoundedCornerShape(6.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(favShape)
                            .clickable(onClick = onToggleFavorite)
                            .testTag("${testTagPrefix}_fav_btn_${candidate.championId.lowercase(Locale.US)}"),
                        shape = favShape,
                        color = if (isFavorite) HextechGoldContainer else InputSurface,
                        border = BorderStroke(
                            width = 0.75.dp,
                            color = if (isFavorite) HextechGold.copy(alpha = 0.8f) else HairlineBorder,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = if (isFavorite) {
                                    stringResource(R.string.cs_fav_remove_cd, candidate.name)
                                } else {
                                    stringResource(R.string.cs_fav_add_cd, candidate.name)
                                },
                                tint = if (isFavorite) HextechGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Şampiyon kilitlendiğinde orta alanda gösterilen sade onay kartı.
 */
@Composable
fun LockedChampionCenterCard(
    champion: ChampionSelectCandidate,
    ddragonVersion: String,
    roleLabel: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_locked_champion_center_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.5.dp, HextechGold),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = HextechTealContainer,
                border = BorderStroke(1.dp, HextechTeal),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = HextechTeal,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.cs_badge_locked),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HextechTeal,
                    )
                }
            }

            ChampionSquarePortrait(
                imageUrl = DDragonUrlProvider.championIconUrl(champion.championId, ddragonVersion),
                name = champion.name,
                borderColor = HextechGold,
                isBanned = false,
                isUnavailable = false,
                modifier = Modifier.size(84.dp),
            )

            Text(
                text = champion.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            if (roleLabel != null) {
                Text(
                    text = stringResource(R.string.cs_role_assigned_title_format, roleLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = HextechGold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun SkinSelectorSection(
    champion: ChampionSelectCandidate,
    ddragonVersion: String,
    skinLoadState: SkinLoadState,
    selectedSkinId: Int?,
    selectedSkinNum: Int?,
    onSkinSelected: (ChampionSkin) -> Unit,
    onRetrySkins: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_skin_selector_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = HextechGold,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.cs_skin_section_title_format, champion.name),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        when (skinLoadState) {
            SkinLoadState.Idle -> Unit

            SkinLoadState.Loading -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("cs_skins_loading_card"),
                    shape = MaterialTheme.shapes.large,
                    color = CardSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            color = HextechGold,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.cs_skins_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is SkinLoadState.Error -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("cs_skins_error_card"),
                    shape = MaterialTheme.shapes.large,
                    color = CardSurface,
                    border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.cs_skins_error_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = skinLoadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = onRetrySkins,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("cs_retry_skins_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HextechTeal),
                        ) {
                            Text(
                                text = stringResource(R.string.cs_retry_button),
                                style = MaterialTheme.typography.labelMedium,
                                color = HextechTeal,
                            )
                        }
                    }
                }
            }

            is SkinLoadState.Success -> {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = skinLoadState.skins,
                        key = { "${champion.championId}_${it.skinId}_${it.skinNum}" },
                    ) { skin ->
                        val isActive = if (selectedSkinId != null && selectedSkinId > 0 && skin.skinId > 0) {
                            skin.skinId == selectedSkinId
                        } else {
                            skin.skinNum == selectedSkinNum
                        }
                        SkinSplashCard(
                            championId = champion.championId,
                            ddragonVersion = ddragonVersion,
                            skin = skin,
                            isSelected = isActive,
                            onClick = { onSkinSelected(skin) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinSplashCard(
    championId: String,
    ddragonVersion: String,
    skin: ChampionSkin,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val versionedUrl = DDragonUrlProvider.championSplashUrl(championId, skin.skinNum, ddragonVersion)
    val fallbackUrl = DDragonUrlProvider.championSplashFallbackUrl(championId, skin.skinNum)
    var useFallbackSplash by remember(championId, skin.skinNum, ddragonVersion) { mutableStateOf(false) }
    val activeUrl = if (useFallbackSplash) fallbackUrl else versionedUrl
    val cardInteraction = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) HextechGold else HairlineBorder,
        animationSpec = tween(durationMillis = 240),
        label = "skin_card_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = tween(durationMillis = 200),
        label = "skin_card_border_w",
    )

    Surface(
        modifier = Modifier
            .width(188.dp)
            .tactilePressScale(cardInteraction, pressedScale = 0.95f)
            .clip(MaterialTheme.shapes.large)
            .clickable(
                interactionSource = cardInteraction,
                indication = ripple(color = HextechGold.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .testTag("cs_skin_card_${championId.lowercase(Locale.US)}_${skin.skinNum}"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = if (isSelected) 4.dp else 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .background(CardSurfaceElevated),
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(activeUrl)
                        .crossfade(true)
                        .listener(
                            onError = { _, _ ->
                                if (!useFallbackSplash) {
                                    useFallbackSplash = true
                                }
                            }
                        )
                        .build(),
                    contentDescription = stringResource(R.string.cs_skin_splash_cd, skin.name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { SplashPlaceholder(skinName = skin.name) },
                    error = { SplashPlaceholder(skinName = skin.name) },
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ObsidianBg.copy(alpha = 0.65f),
                                )
                            )
                        )
                )

                if (isSelected) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = HextechGoldContainer,
                        border = BorderStroke(1.dp, HextechGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = HextechGold,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(R.string.cs_badge_selected),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = HextechGold,
                            )
                        }
                    }
                }
            }

            Text(
                text = skin.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (isSelected) HextechGold else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun SplashPlaceholder(skinName: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(CardSurfaceElevated, InputSurface)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = skinName,
            style = MaterialTheme.typography.labelSmall,
            color = HextechGold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}

@Composable
private fun ChampionSquarePortrait(
    imageUrl: String,
    name: String,
    borderColor: Color,
    isBanned: Boolean,
    isUnavailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(8.dp)
    val portraitAlpha by animateFloatAsState(
        targetValue = if (isBanned || isUnavailable) 0.35f else 1f,
        animationSpec = tween(durationMillis = 240),
        label = "portrait_alpha",
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(CardSurfaceElevated)
            .border(1.25.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.champion_portrait_cd, name),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(portraitAlpha),
            loading = {
                Text(
                    text = name.take(2).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = HextechGold,
                )
            },
            error = {
                Text(
                    text = name.take(2).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = HextechGold,
                )
            },
        )

        AnimatedVisibility(
            visible = isBanned,
            enter = scaleIn(initialScale = 0.65f, animationSpec = tween(220)) + fadeIn(tween(200)),
            exit = scaleOut(targetScale = 0.8f, animationSpec = tween(140)) + fadeOut(tween(140)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                tint = StatWinLow,
                modifier = Modifier.size(22.dp),
            )
        }
        AnimatedVisibility(
            visible = !isBanned && isUnavailable,
            enter = scaleIn(initialScale = 0.7f, animationSpec = tween(200)) + fadeIn(tween(180)),
            exit = scaleOut(targetScale = 0.85f, animationSpec = tween(140)) + fadeOut(tween(140)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
