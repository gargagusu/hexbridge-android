package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.CounterItemSuggestion
import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.model.EnemyThreatCategory
import com.gargagusu.hexbridge.model.EnemyThreatReport
import com.gargagusu.hexbridge.model.LiveGamePlayer
import com.gargagusu.hexbridge.model.LiveGameSnapshot
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerMid
import com.gargagusu.hexbridge.ui.theme.WildRiftGold
import java.text.NumberFormat
import java.util.Locale

private val BlueTeamAccent = Color(0xFF2FA4FF)
private val RedTeamAccent = Color(0xFFFF5A5F)
private val HealingAccent = Color(0xFF43D18E)
private val ApPurpleAccent = Color(0xFF9B7BFF)

@Composable
fun LiveScoreboardHeroCard(
    snapshot: LiveGameSnapshot,
    modifier: Modifier = Modifier,
) {
    val pulseAlpha by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        durationMillis = 900,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.85f,
        label = "live_dot_alpha",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_game_scoreboard_card"),
        shape = RoundedCornerShape(18.dp),
        color = WildRiftBannerBottom,
        border = BorderStroke(1.25.dp, WildRiftGold.copy(alpha = 0.65f)),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            WildRiftBannerMid.copy(alpha = 0.72f),
                            WildRiftBannerBottom,
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Üst Şerit: CANLI + Harita + Süre
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(StatWinHigh),
                    )
                    Text(
                        text = stringResource(R.string.live_game_live_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                        ),
                        color = StatWinHigh,
                    )
                    Text(
                        text = "• ${snapshot.mapName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HextechTealContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = HextechTeal,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = snapshot.formattedGameTime,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = InkPrimary,
                        )
                    }
                }
            }

            // Merkez Skor Çatışması: Mavi vs Kırmızı
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.live_game_blue_team),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        ),
                        color = BlueTeamAccent,
                    )
                    Text(
                        text = snapshot.blueObjectives.totalKills.toString(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = InkPrimary,
                    )
                }

                Text(
                    text = "VS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = WildRiftGold,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.live_game_red_team),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        ),
                        color = RedTeamAccent,
                    )
                    Text(
                        text = snapshot.redObjectives.totalKills.toString(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = InkPrimary,
                    )
                }
            }

            HorizontalDivider(color = HairlineBorder)

            // Ejder & Baron Sayıları (Mavi vs Kırmızı)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamObjectivePills(
                    dragons = snapshot.blueObjectives.dragons,
                    barons = snapshot.blueObjectives.barons,
                    accent = BlueTeamAccent,
                )
                TeamObjectivePills(
                    dragons = snapshot.redObjectives.dragons,
                    barons = snapshot.redObjectives.barons,
                    accent = RedTeamAccent,
                )
            }
        }
    }
}

@Composable
private fun TeamObjectivePills(
    dragons: Int,
    barons: Int,
    accent: Color,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = WildRiftGold,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = stringResource(R.string.live_game_dragon_count, dragons),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    softWrap = false,
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = ApPurpleAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ApPurpleAccent.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ApPurpleAccent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = stringResource(R.string.live_game_baron_count, barons),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun LiveMyChampionCard(
    snapshot: LiveGameSnapshot,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val me = snapshot.localPlayer
    val goldFormatted = NumberFormat.getNumberInstance(Locale("tr", "TR"))
        .format(snapshot.activePlayerCurrentGold)
    val csPerMin = me?.csPerMinute(snapshot.gameTimeSeconds) ?: 0.0
    val csPerMinText = String.format(Locale.US, "%.1f", csPerMin)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_game_my_champion_card"),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.25.dp, HextechTeal.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.size(52.dp)) {
                    LiveChampionAvatar(
                        championId = me?.championDDragonId ?: "Ahri",
                        championName = me?.championName ?: snapshot.activePlayerName,
                        ddragonVersion = ddragonVersion,
                        isDead = me?.isDead == true,
                        respawnSeconds = me?.respawnTimerSeconds ?: 0,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = WildRiftBannerBottom,
                        border = BorderStroke(1.dp, WildRiftGold),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    ) {
                        Text(
                            text = "${snapshot.activePlayerLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = WildRiftGold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = me?.championName ?: snapshot.activePlayerName.ifBlank {
                                stringResource(R.string.live_game_my_champion_fallback)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = HextechTealContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.live_game_level_badge, snapshot.activePlayerLevel),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HextechTeal,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = snapshot.activePlayerName.ifBlank { me?.displayName.orEmpty() },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Mevcut Altın Rozeti
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HextechGoldContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.8f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = WildRiftGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = goldFormatted,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = WildRiftGold,
                        )
                    }
                }
            }

            // 3 Özet Metrik: KDA • CS / dk • Altın / Durum
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiveMetricTile(
                    label = stringResource(R.string.live_game_metric_kda),
                    value = me?.kdaText ?: "0/0/0",
                    subValue = me?.let { "${it.kdaRatioText} KDA" } ?: "-",
                    accent = HextechTeal,
                    modifier = Modifier.weight(1f),
                )
                LiveMetricTile(
                    label = stringResource(R.string.live_game_metric_cs_min),
                    value = "$csPerMinText/dk",
                    subValue = "${me?.creepScore ?: 0} CS",
                    accent = WildRiftGold,
                    modifier = Modifier.weight(1f),
                )
                LiveMetricTile(
                    label = stringResource(R.string.live_game_metric_status),
                    value = if (me?.isDead == true && me.respawnTimerSeconds > 0) {
                        "${me.respawnTimerSeconds} sn"
                    } else if (me?.isDead == true) {
                        stringResource(R.string.live_game_dead_label)
                    } else {
                        stringResource(R.string.live_game_alive_label)
                    },
                    subValue = if (me?.isDead == true) {
                        stringResource(R.string.live_game_respawning_short)
                    } else {
                        stringResource(R.string.live_game_current_gold_short)
                    },
                    accent = if (me?.isDead == true) StatWinLow else StatWinHigh,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LiveMetricTile(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = InputSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun LiveEnemyThreatCard(
    report: EnemyThreatReport,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_game_enemy_threat_card"),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = WildRiftGold,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.live_game_threat_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = WildRiftGold,
                    )
                }

                if (!report.primaryThreatChampionName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StatWinLow.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = stringResource(R.string.live_game_top_threat_badge, report.primaryThreatChampionName),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StatWinLow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (report.summaryTr.isNotBlank()) {
                Text(
                    text = report.summaryTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary,
                )
            }

            // AD vs AP Hasar Dağılım Çubuğu
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "AD %${report.adPercent}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RedTeamAccent,
                    )
                    Text(
                        text = "AP %${report.apPercent}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ApPurpleAccent,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(InputSurface),
                ) {
                    val adWeight = report.adPercent.coerceIn(5, 95).toFloat()
                    val apWeight = (100f - adWeight).coerceAtLeast(5f)
                    Box(
                        modifier = Modifier
                            .weight(adWeight)
                            .fillMaxHeight()
                            .background(RedTeamAccent),
                    )
                    Box(
                        modifier = Modifier
                            .weight(apWeight)
                            .fillMaxHeight()
                            .background(ApPurpleAccent),
                    )
                }
            }

            // Şifa / Tank Tehdit Etiketleri
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThreatBadgePill(
                    label = stringResource(R.string.live_game_healing_level, threatLevelTr(report.healingScore)),
                    accent = if (report.healingScore >= 2) HealingAccent else InkSecondary,
                    highlighted = report.healingScore >= 2,
                    modifier = Modifier.weight(1f),
                )
                ThreatBadgePill(
                    label = stringResource(R.string.live_game_tank_level, threatLevelTr(report.tankScore)),
                    accent = if (report.tankScore >= 3) WildRiftGold else InkSecondary,
                    highlighted = report.tankScore >= 3,
                    modifier = Modifier.weight(1f),
                )
            }

            // Karşı Eşya Önerileri
            if (report.recommendations.isNotEmpty()) {
                HorizontalDivider(color = HairlineBorder)
                Text(
                    text = stringResource(R.string.live_game_counter_items_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = HextechTeal,
                )
                report.recommendations.forEach { rec ->
                    CounterItemSuggestionRow(
                        suggestion = rec,
                        ddragonVersion = ddragonVersion,
                    )
                }
            }
        }
    }
}

private fun threatLevelTr(score: Int): String = when {
    score >= 5 -> "Çok Yüksek"
    score >= 3 -> "Yüksek"
    score >= 2 -> "Orta"
    else -> "Düşük"
}

@Composable
private fun ThreatBadgePill(
    label: String,
    accent: Color,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) accent.copy(alpha = 0.14f) else InputSurface,
        border = BorderStroke(1.dp, if (highlighted) accent.copy(alpha = 0.65f) else HairlineBorder),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CounterItemSuggestionRow(
    suggestion: CounterItemSuggestion,
    ddragonVersion: String,
) {
    val badgeColor = when (suggestion.category) {
        EnemyThreatCategory.AD -> RedTeamAccent
        EnemyThreatCategory.AP -> ApPurpleAccent
        EnemyThreatCategory.HEALING -> HealingAccent
        EnemyThreatCategory.TANK -> WildRiftGold
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiveItemIcon(
                itemId = suggestion.itemId,
                ddragonVersion = ddragonVersion,
                modifier = Modifier.size(34.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = suggestion.itemNameTr,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = badgeColor.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = suggestion.statTagTr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                            softWrap = false,
                        )
                    }
                }
                Text(
                    text = suggestion.reasonTr,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun LivePlayerRowCard(
    player: LiveGamePlayer,
    gameTimeSeconds: Int,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val teamAccent = if (player.side == DraftSide.BLUE) BlueTeamAccent else RedTeamAccent
    val borderColor = when {
        player.isLocalPlayer -> WildRiftGold
        player.isDead -> StatWinLow.copy(alpha = 0.55f)
        else -> HairlineBorder
    }
    val csPerMin = String.format(Locale.US, "%.1f", player.csPerMinute(gameTimeSeconds))

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_player_row_${player.championDDragonId}_${player.side.name.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = if (player.isLocalPlayer) HextechGoldContainer.copy(alpha = 0.3f) else CardSurface,
        border = BorderStroke(if (player.isLocalPlayer) 1.4.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Şampiyon Portresi + Seviye + Ölüyse Dirilme Geri Sayımı
                Box(modifier = Modifier.size(42.dp)) {
                    LiveChampionAvatar(
                        championId = player.championDDragonId,
                        championName = player.championName,
                        ddragonVersion = ddragonVersion,
                        isDead = player.isDead,
                        respawnSeconds = player.respawnTimerSeconds,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = WildRiftBannerBottom.copy(alpha = 0.94f),
                        border = BorderStroke(0.75.dp, teamAccent.copy(alpha = 0.85f)),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    ) {
                        Text(
                            text = "${player.level}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                        )
                    }
                }

                // Oyuncu Adı + Şampiyon + Dirilme Rozeti
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (player.isLocalPlayer) WildRiftGold else InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (player.isLocalPlayer) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = HextechTeal,
                            ) {
                                Text(
                                    text = stringResource(R.string.live_game_you_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = InkOnAccent,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = player.championName,
                            style = MaterialTheme.typography.labelSmall,
                            color = teamAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (player.isDead) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = StatWinLow.copy(alpha = 0.2f),
                                border = BorderStroke(0.75.dp, StatWinLow),
                            ) {
                                Text(
                                    text = if (player.respawnTimerSeconds > 0) {
                                        stringResource(R.string.live_game_respawn_countdown, player.respawnTimerSeconds)
                                    } else {
                                        stringResource(R.string.live_game_dead_label)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = StatWinLow,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // KDA ve CS
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = player.kdaText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary,
                        softWrap = false,
                    )
                    Text(
                        text = "${player.creepScore} CS ($csPerMin)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = InkSecondary,
                        softWrap = false,
                    )
                }
            }

            // Canlı Eşya Yuvaları (7 slot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (slotIndex in 0 until 7) {
                    val itemId = player.itemIds.getOrNull(slotIndex)
                    if (itemId != null && itemId > 0) {
                        LiveItemIcon(
                            itemId = itemId,
                            ddragonVersion = ddragonVersion,
                            modifier = Modifier.size(26.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(InputSurface.copy(alpha = 0.7f))
                                .border(0.75.dp, HairlineBorder, RoundedCornerShape(5.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveGameWaitingCard(
    isBridgeConnected: Boolean,
    isRefreshing: Boolean,
    statusNoticeTr: String?,
    onRefreshNow: () -> Unit,
    onOpenConnectionTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_game_waiting_card"),
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.25.dp, if (isBridgeConnected) HextechTeal.copy(alpha = 0.65f) else WildRiftGold.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (isBridgeConnected) HextechTealContainer else HextechGoldContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (isBridgeConnected) {
                    CircularProgressIndicator(
                        color = HextechTeal,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = WildRiftGold,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.live_game_waiting_port_2999),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = InkPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = if (isBridgeConnected) {
                    stringResource(R.string.live_game_waiting_connected_hint)
                } else {
                    stringResource(R.string.live_game_waiting_disconnected_hint)
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                textAlign = TextAlign.Center,
            )

            if (!statusNoticeTr.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatWinLow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatWinLow,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = statusNoticeTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isBridgeConnected) {
                Button(
                    onClick = onRefreshNow,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("live_game_waiting_refresh_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.live_game_refresh_now_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            } else {
                Button(
                    onClick = onOpenConnectionTab,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("live_game_open_connection_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WildRiftGold,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.lobby_require_bridge_action),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveChampionAvatar(
    championId: String,
    championName: String,
    ddragonVersion: String,
    isDead: Boolean,
    respawnSeconds: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(CardSurfaceElevated)
            .border(1.dp, if (isDead) StatWinLow else HairlineBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(DDragonUrlProvider.championIconUrl(championId, ddragonVersion))
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.champion_portrait_cd, championName),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isDead) 0.4f else 1f),
            loading = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CardSurfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = championName.take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = HextechGold,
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
                        text = championName.take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = HextechGold,
                    )
                }
            },
        )
        if (isDead && respawnSeconds > 0) {
            Text(
                text = "${respawnSeconds}s",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = StatWinLow,
            )
        }
    }
}

@Composable
private fun LiveItemIcon(
    itemId: Int,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(5.dp)
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(DDragonUrlProvider.itemIconUrl(itemId, ddragonVersion))
            .crossfade(true)
            .build(),
        contentDescription = stringResource(R.string.pg_item_icon_cd, itemId),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(shape)
            .border(0.75.dp, HairlineBorder, shape),
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InputSurface),
            )
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InputSurface),
            )
        },
    )
}
