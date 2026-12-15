package com.gargagusu.hexbridge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.LiveCoachUiState
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HairlineBorderBright
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinLow

/**
 * Lobi ve Şampiyon Seçimi (ChampSelect) aşamalarında gerçek LCU JSON verisi ve
 * kayıtlı Yapay Zekâ API ayarları üzerinden koçluk analizi sunan kart.
 */
@Composable
fun LiveCoachCard(
    coachState: LiveCoachUiState,
    onRequestAnalysis: () -> Unit,
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLoading = coachState is LiveCoachUiState.Loading

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_coach_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.65f)),
        tonalElevation = 3.dp,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(HextechGoldContainer)
                        .border(1.dp, HextechGold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = HextechGold,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.live_coach_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.live_coach_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onOpenAiSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("live_coach_settings_icon_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.ai_settings_open_cd),
                        tint = HextechGold,
                    )
                }
            }

            when (coachState) {
                LiveCoachUiState.Idle -> {
                    Text(
                        text = stringResource(R.string.live_coach_idle_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is LiveCoachUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(InputSurface)
                            .padding(14.dp)
                            .testTag("live_coach_loading"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            color = HextechGold,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.live_coach_loading_format, coachState.phaseLabelTr),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is LiveCoachUiState.MissingApiKey -> {
                    MissingApiKeyBanner(
                        message = coachState.message,
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }

                is LiveCoachUiState.WaitingForLcuData -> {
                    WaitingForLcuBanner(message = coachState.message)
                }

                is LiveCoachUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatWinLow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_coach_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = StatWinLow,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = coachState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                is LiveCoachUiState.Success -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HextechTealContainer,
                            border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = coachState.phaseLabelTr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HextechTeal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = coachState.modelUsed,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    FormattedCoachTextBox(
                        text = coachState.responseText,
                        modifier = Modifier.testTag("live_coach_response_box"),
                    )
                }
            }

            Button(
                onClick = onRequestAnalysis,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("live_coach_analyze_btn"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechTeal,
                    contentColor = InkOnAccent,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (isLoading) R.string.live_coach_analyzing_btn else R.string.live_coach_analyze_btn
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
internal fun MissingApiKeyBanner(
    message: String,
    onOpenAiSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HextechGoldContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("coach_missing_api_key_banner"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = HextechGold,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            if (onOpenAiSettings != null) {
                Button(
                    onClick = onOpenAiSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("coach_go_to_api_settings_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechGold,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.coach_open_api_settings_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
internal fun WaitingForLcuBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.dp, HairlineBorderBright),
        modifier = modifier
            .fillMaxWidth()
            .testTag("coach_waiting_lcu_banner"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = HextechTeal,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun FormattedCoachTextBox(
    text: String,
    modifier: Modifier = Modifier,
) {
    val lines = text
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = InputSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            lines.forEach { rawLine ->
                val cleanLine = rawLine.replace("**", "").replace("###", "").replace("##", "").trim()
                val isSectionHeader = cleanLine.startsWith("1)") ||
                    cleanLine.startsWith("2)") ||
                    cleanLine.startsWith("3)") ||
                    cleanLine.startsWith("1.") ||
                    cleanLine.startsWith("2.") ||
                    cleanLine.startsWith("3.")

                Text(
                    text = cleanLine,
                    style = if (isSectionHeader) {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = if (isSectionHeader) HextechGold else MaterialTheme.colorScheme.onSurface,
                    modifier = if (isSectionHeader) Modifier.padding(top = 4.dp) else Modifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChampSelectCoachBottomSheet(
    coachState: LiveCoachUiState,
    onRequestAnalysis: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = HairlineBorderBright) },
        modifier = Modifier.testTag("champ_select_coach_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.live_coach_sheet_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.bridge_modal_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LiveCoachCard(
                coachState = coachState,
                onRequestAnalysis = onRequestAnalysis,
                onOpenAiSettings = {
                    onDismiss()
                    onOpenAiSettings()
                },
            )
        }
    }
}
