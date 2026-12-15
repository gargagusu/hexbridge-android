package com.gargagusu.hexbridge.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.LcuAvailableQueue
import com.gargagusu.hexbridge.model.QueueCategory
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftGold

fun activeQueueIcon(queue: LcuAvailableQueue?): ImageVector = when {
    queue == null -> Icons.Rounded.SportsEsports
    queue.isCustom || queue.category == QueueCategory.CUSTOM -> Icons.Rounded.Tune
    queue.category == QueueCategory.ARAM -> Icons.Rounded.AcUnit
    queue.isRanked -> Icons.Rounded.EmojiEvents
    queue.category == QueueCategory.OTHER -> Icons.Rounded.AutoAwesome
    queue.maxLobbySize >= 5 -> Icons.Rounded.Groups
    else -> Icons.Rounded.SportsEsports
}

/**
 * LCU'dan çekilen tüm aktif oyun modlarını (Sihirdar Vadisi, ARAM, Özel Lobi ve diğer aktif modlar)
 * aranabilir ve kategoriye göre gruplanabilir biçimde listeleyen oyun modu seçici çekmecesi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WildRiftModeSelectorSheet(
    lcuConnected: Boolean,
    availableQueues: List<LcuAvailableQueue>,
    isUsingFallbackQueues: Boolean,
    selectedQueueId: Int?,
    isLoadingQueues: Boolean,
    queuesErrorTr: String?,
    onSelectQueue: (LcuAvailableQueue) -> Unit,
    onRefreshQueues: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<QueueCategory?>(null) }

    val activeQueues = remember(availableQueues) {
        availableQueues.filter { it.isAvailable }
    }

    val categoryCounts = remember(activeQueues) {
        QueueCategory.entries.associateWith { cat -> activeQueues.count { it.category == cat } }
    }

    val filteredQueues = remember(activeQueues, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        activeQueues.filter { queue ->
            val matchesCategory = selectedCategory == null || queue.category == selectedCategory
            val matchesSearch = q.isEmpty() ||
                queue.displayTitleTr.lowercase().contains(q) ||
                queue.shortName.lowercase().contains(q) ||
                queue.description.lowercase().contains(q) ||
                queue.gameMode.lowercase().contains(q) ||
                queue.category.labelTr.lowercase().contains(q) ||
                queue.queueId.toString().contains(q)
            matchesCategory && matchesSearch
        }
    }

    val groupedQueues = remember(filteredQueues) {
        QueueCategory.entries.mapNotNull { category ->
            val items = filteredQueues.filter { it.category == category }
            if (items.isEmpty()) null else category to items
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WildRiftBannerBottom,
        contentColor = InkPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WildRiftGold.copy(alpha = 0.65f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                .testTag("lobby_mode_selector_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Başlık + Aktif Mod Sayısı + Yenile
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.lobby_active_modes_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = WildRiftGold,
                        )
                        if (activeQueues.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = HextechTealContainer,
                                border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.lobby_active_modes_count, activeQueues.size),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HextechTeal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.lobby_active_modes_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }

                if (lcuConnected) {
                    IconButton(
                        onClick = onRefreshQueues,
                        enabled = !isLoadingQueues,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lobby_refresh_queues_btn"),
                    ) {
                        if (isLoadingQueues) {
                            CircularProgressIndicator(
                                color = HextechTeal,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.lobby_refresh_queues_cd),
                                tint = HextechTeal,
                            )
                        }
                    }
                }
            }

            if (activeQueues.isNotEmpty()) {
                // Arama Çubuğu
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.lobby_mode_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = HextechTeal,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.clear_search_cd),
                                    tint = InkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HextechTeal,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = InputSurface,
                        unfocusedContainerColor = InputSurface,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_mode_search_input"),
                )

                // Kategori Filtre Çipleri (Tümü / Sihirdar Vadisi / ARAM / Özel Lobi / Diğer)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_mode_category_filters"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = {
                                Text(
                                    text = stringResource(R.string.lobby_mode_cat_all, activeQueues.size),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HextechGoldContainer,
                                selectedLabelColor = WildRiftGold,
                                containerColor = CardSurface,
                                labelColor = InkSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCategory == null,
                                borderColor = HairlineBorder,
                                selectedBorderColor = WildRiftGold,
                            ),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("lobby_mode_cat_all"),
                        )
                    }

                    items(
                        items = QueueCategory.entries.filter { (categoryCounts[it] ?: 0) > 0 },
                        key = { it.name },
                    ) { category ->
                        val count = categoryCounts[category] ?: 0
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategory = if (isSelected) null else category
                            },
                            label = {
                                Text(
                                    text = "${category.labelTr} ($count)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HextechTealContainer,
                                selectedLabelColor = HextechTeal,
                                containerColor = CardSurface,
                                labelColor = InkSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = HairlineBorder,
                                selectedBorderColor = HextechTeal,
                            ),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("lobby_mode_cat_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            // Bağlantı yokken veya yedek 4 mod gösterilirken üst bilgilendirme şeridi
            if (!lcuConnected) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HextechGoldContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_modes_fallback_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            tint = WildRiftGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.lobby_modes_fallback_disconnected_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else if (!queuesErrorTr.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatWinLow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = queuesErrorTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            } else if (isUsingFallbackQueues) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HextechTealContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_modes_fallback_live_banner"),
                ) {
                    Text(
                        text = stringResource(R.string.lobby_modes_fallback_live_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // İçerik: Yükleniyor / Boş / Gruplanmış Mod Listesi (Yedek 4 mod veya Canlı LCU modları)
            when {
                isLoadingQueues && activeQueues.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = HextechTeal,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = stringResource(R.string.lobby_modes_loading_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                activeQueues.isEmpty() -> {
                    QueueSheetNoticeCard(
                        icon = Icons.Rounded.SportsEsports,
                        title = stringResource(R.string.lobby_modes_empty_title),
                        body = stringResource(R.string.lobby_modes_empty_body),
                        isError = false,
                        actionLabel = stringResource(R.string.lobby_refresh_queues_btn),
                        onAction = onRefreshQueues,
                    )
                }

                groupedQueues.isEmpty() -> {
                    QueueSheetNoticeCard(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.lobby_modes_search_empty_title),
                        body = stringResource(R.string.lobby_modes_search_empty_body),
                        isError = false,
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .testTag("lobby_active_queues_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        groupedQueues.forEach { (category, queuesInGroup) ->
                            item(key = "header_${category.name}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = category.labelTr.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = WildRiftGold,
                                    )
                                    Text(
                                        text = "${queuesInGroup.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                    )
                                }
                            }

                            items(
                                items = queuesInGroup,
                                key = { "queue_${it.queueId}" },
                            ) { queue ->
                                ActiveQueueRowCard(
                                    queue = queue,
                                    isSelected = queue.queueId == selectedQueueId,
                                    onClick = {
                                        onSelectQueue(queue)
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveQueueRowCard(
    queue: LcuAvailableQueue,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val itemInteraction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .tactilePressScale(itemInteraction, pressedScale = 0.97f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = itemInteraction,
                indication = ripple(color = HextechTeal.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .testTag("lobby_queue_${queue.queueId}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) HextechGoldContainer.copy(alpha = 0.65f) else CardSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) WildRiftGold else HairlineBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) WildRiftGold.copy(alpha = 0.22f) else InputSurface)
                    .border(
                        1.dp,
                        if (isSelected) WildRiftGold else HairlineBorder,
                        RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = activeQueueIcon(queue),
                    contentDescription = null,
                    tint = if (isSelected) WildRiftGold else HextechTeal,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = queue.displayTitleTr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) WildRiftGold else InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "#${queue.queueId}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = InkSecondary,
                        softWrap = false,
                    )
                }

                if (queue.description.isNotBlank() &&
                    !queue.description.equals(queue.displayTitleTr, ignoreCase = true)
                ) {
                    Text(
                        text = queue.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Özellik rozetleri (Koridor Seçimli / Koridorsuz • Dereceli • Max Kişi)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QueueMetaChip(
                        text = stringResource(
                            if (queue.requiresRoleSelection) {
                                R.string.lobby_mode_badge_role_select
                            } else {
                                R.string.lobby_mode_badge_no_role
                            }
                        ),
                        accent = if (queue.requiresRoleSelection) HextechTeal else InkSecondary,
                        filled = queue.requiresRoleSelection,
                    )
                    if (queue.isRanked) {
                        QueueMetaChip(
                            text = stringResource(R.string.lobby_mode_badge_ranked),
                            accent = WildRiftGold,
                            filled = true,
                        )
                    }
                    if (queue.isCustom) {
                        QueueMetaChip(
                            text = stringResource(R.string.lobby_mode_badge_custom),
                            accent = WildRiftGold,
                            filled = false,
                        )
                    }
                    QueueMetaChip(
                        text = stringResource(R.string.lobby_mode_badge_max_size, queue.maxLobbySize),
                        accent = InkSecondary,
                        filled = false,
                    )
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = WildRiftGold,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun QueueMetaChip(
    text: String,
    accent: androidx.compose.ui.graphics.Color,
    filled: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (filled) accent.copy(alpha = 0.16f) else CardSurfaceElevated,
        border = BorderStroke(0.75.dp, accent.copy(alpha = if (filled) 0.7f else 0.35f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = accent,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun QueueSheetNoticeCard(
    icon: ImageVector,
    title: String,
    body: String,
    isError: Boolean,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val accent = if (isError) StatWinLow else WildRiftGold
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
