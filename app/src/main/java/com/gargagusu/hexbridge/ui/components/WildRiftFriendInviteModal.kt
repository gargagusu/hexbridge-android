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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.model.LcuFriend
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftGold

/**
 * LCU Arkadaş Davet Et penceresi (ModalBottomSheet).
 * `GET_FRIENDS` komutuyla arkadaş listesini çeker, çevrimiçi olanları üstte listeler,
 * arama filtresi sunar ve `INVITE_FRIEND` komutuyla davet gönderir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WildRiftFriendInviteModal(
    lcuConnected: Boolean,
    friends: List<LcuFriend>,
    isLoadingFriends: Boolean,
    friendsErrorTr: String?,
    onLoadFriends: () -> Unit,
    onInviteFriend: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var invitedSummonerIds by remember { mutableStateOf(setOf<Long>()) }

    LaunchedEffect(Unit) {
        if (lcuConnected) {
            onLoadFriends()
        }
    }

    val filteredFriends = remember(friends, searchQuery) {
        val q = searchQuery.trim().lowercase()
        friends.filter { friend ->
            if (q.isEmpty()) return@filter true
            friend.gameName.lowercase().contains(q) ||
                friend.tagLine.lowercase().contains(q) ||
                friend.displayNameWithTag.lowercase().contains(q)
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
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                .testTag("lobby_friend_invite_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                            text = "Arkadaş Davet Et",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = WildRiftGold,
                        )
                        if (friends.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = HextechTealContainer,
                                border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = "${friends.size} kişi",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HextechTeal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Oyun istemcisi çevrimiçi arkadaş listesi",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }

                if (lcuConnected) {
                    IconButton(
                        onClick = onLoadFriends,
                        enabled = !isLoadingFriends,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lobby_refresh_friends_btn"),
                    ) {
                        if (isLoadingFriends) {
                            CircularProgressIndicator(
                                color = HextechTeal,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Arkadaşları Yenile",
                                tint = HextechTeal,
                            )
                        }
                    }
                }
            }

            if (lcuConnected && friends.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Arkadaş ara (#TAG veya isim)…",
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
                                    contentDescription = "Aramayı Temizle",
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
                        .testTag("lobby_friend_search_input"),
                )
            }

            when {
                !lcuConnected -> {
                    FriendInviteNoticeCard(
                        icon = Icons.Rounded.LinkOff,
                        title = "PC Köprüsü Bağlı Değil",
                        body = "Arkadaş listesini LCU istemcisinden çekmek için önce Bağlantı sekmesinden köprüye bağlanın.",
                    )
                }

                isLoadingFriends && friends.isEmpty() -> {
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
                                text = "Arkadaşlar yükleniyor…",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                !friendsErrorTr.isNullOrBlank() && friends.isEmpty() -> {
                    FriendInviteNoticeCard(
                        icon = Icons.Rounded.LinkOff,
                        title = "Arkadaşlar Alınamadı",
                        body = friendsErrorTr,
                        actionLabel = "Tekrar Dene",
                        onAction = onLoadFriends,
                    )
                }

                friends.isEmpty() -> {
                    FriendInviteNoticeCard(
                        icon = Icons.Rounded.GroupAdd,
                        title = "Çevrimiçi Arkadaş Bulunamadı",
                        body = "Oyun istemcisinde şu an çevrimiçi arkadaş yok veya köprüden liste dönmedi.",
                        actionLabel = "Yenile",
                        onAction = onLoadFriends,
                    )
                }

                filteredFriends.isEmpty() -> {
                    FriendInviteNoticeCard(
                        icon = Icons.Rounded.Search,
                        title = "Sonuç Bulunamadı",
                        body = "Arama kriterine uygun arkadaş bulunamadı.",
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .testTag("lobby_friends_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = filteredFriends,
                            key = { it.summonerId },
                        ) { friend ->
                            val isInvited = invitedSummonerIds.contains(friend.summonerId) || friend.isInvited
                            FriendRowItem(
                                friend = friend,
                                isInvited = isInvited,
                                onInviteClick = {
                                    if (!isInvited) {
                                        invitedSummonerIds = invitedSummonerIds + friend.summonerId
                                        onInviteFriend(friend.summonerId)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendRowItem(
    friend: LcuFriend,
    isInvited: Boolean,
    onInviteClick: () -> Unit,
) {
    val statusColor = when (friend.status.lowercase()) {
        "online" -> StatWinHigh
        "away" -> WildRiftGold
        "ingame" -> HextechTeal
        else -> InkSecondary
    }
    val statusLabel = when (friend.status.lowercase()) {
        "online" -> "Çevrimiçi"
        "away" -> "Uzakta"
        "ingame" -> "Oyunda"
        else -> "Çevrimdışı"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_row_${friend.summonerId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(InputSurface)
                        .border(1.dp, WildRiftGold.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = WildRiftGold,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                        .border(1.5.dp, WildRiftBannerBottom, CircleShape),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = friend.displayNameWithTag,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = friend.statusMessage.ifBlank { statusLabel },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = if (friend.statusMessage.isNotBlank()) HextechTeal else InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onInviteClick,
                enabled = !isInvited,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isInvited) HextechTealContainer else HextechTeal,
                    contentColor = if (isInvited) HextechTeal else InkOnAccent,
                    disabledContainerColor = HextechTealContainer,
                    disabledContentColor = HextechTeal,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("invite_btn_${friend.summonerId}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isInvited) Icons.Rounded.Check else Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (isInvited) "Davet Edildi" else "Davet Et",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendInviteNoticeCard(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.4f)),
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
                tint = WildRiftGold,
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
                    modifier = Modifier.heightIn(min = 40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
