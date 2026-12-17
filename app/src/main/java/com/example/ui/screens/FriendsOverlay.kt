package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerPresence
import com.example.data.UserProfile
import com.example.data.VillageGift
import com.example.data.VillageRoom
import com.example.ui.components.CozyActionButton
import com.example.ui.components.CozyCard
import com.example.ui.theme.CedarBorder
import com.example.ui.theme.CedarBorderStrong
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CedarMuted
import com.example.ui.theme.CranberryContainer
import com.example.ui.theme.CranberryDark
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldContainer
import com.example.ui.theme.SpruceContainer
import com.example.ui.theme.SprucePrimary

@Composable
fun FriendsOverlay(
    profile: UserProfile,
    activeRoom: VillageRoom?,
    myVillages: List<VillageRoom>,
    remotePlayers: List<PlayerPresence>,
    incomingGifts: List<VillageGift>,
    busy: Boolean,
    errorCode: String?,
    onCreateRoom: (name: String) -> Unit,
    onJoinRoom: (code: String) -> Unit,
    onSwitchSolo: () -> Unit,
    onLeaveRoom: (VillageRoom) -> Unit,
    onDeleteRoom: (VillageRoom) -> Unit,
    onSendGift: (recipientId: String, recipientName: String) -> Unit,
    onClaimGift: (VillageGift) -> Unit,
    onCodeCopied: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val clipboard = LocalClipboardManager.current
    var newRoomName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    val errorText = when (errorCode) {
        "INVALID_CODE" -> stringResource(R.string.friends_error_invalid_code)
        "NOT_FOUND" -> stringResource(R.string.friends_error_not_found)
        "FULL" -> stringResource(R.string.friends_error_full)
        null -> null
        else -> stringResource(R.string.error_save_failed)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CozyCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.friends_title), style = MaterialTheme.typography.headlineSmall, color = CedarInk)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("friends_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            if (busy) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SprucePrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.signing_in), style = MaterialTheme.typography.bodySmall, color = CedarMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Incoming gifts from friends
                for (gift in incomingGifts) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = HoneyGoldContainer,
                        border = BorderStroke(2.dp, HoneyGold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CranberryRed, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.friends_incoming_gift, gift.senderName), style = MaterialTheme.typography.titleSmall, color = CedarInk)
                                Text(gift.message, style = MaterialTheme.typography.bodySmall, color = CedarMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                onClick = { onClaimGift(gift) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("claim_gift_${gift.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = CranberryRed,
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(stringResource(R.string.friends_claim_gift, gift.starsAmount), style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }

                // Active shared room card
                if (activeRoom != null) {
                    val isHost = activeRoom.hostId == profile.userId
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SpruceContainer,
                        border = BorderStroke(2.dp, SprucePrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(stringResource(R.string.friends_current_room), style = MaterialTheme.typography.labelMedium, color = SprucePrimary)
                            Text(activeRoom.name, style = MaterialTheme.typography.titleLarge, color = CedarInk)
                            Spacer(Modifier.height(10.dp))

                            // Invite code box
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeRoom.roomCode))
                                    onCodeCopied(activeRoom.roomCode)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 54.dp)
                                    .testTag("copy_room_code_button"),
                                shape = RoundedCornerShape(16.dp),
                                color = CreamCard,
                                border = BorderStroke(2.dp, CedarBorderStrong),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(stringResource(R.string.friends_code_label), style = MaterialTheme.typography.labelSmall, color = CedarMuted)
                                        Text(
                                            text = activeRoom.roomCode,
                                            style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 4.sp),
                                            color = CranberryRed,
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_code),
                                        tint = SprucePrimary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(stringResource(R.string.friends_share_hint), style = MaterialTheme.typography.bodySmall, color = CedarMuted)

                            Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(R.string.friends_members, activeRoom.memberUids.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = CedarInk,
                            )
                            Spacer(Modifier.height(6.dp))

                            // Self row
                            MemberRow(
                                name = profile.displayName,
                                badge = if (isHost) stringResource(R.string.friends_host_badge) else stringResource(R.string.friends_you_badge),
                                canGift = false,
                                onGift = {},
                            )

                            if (remotePlayers.isEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(stringResource(R.string.friends_no_friends_yet), style = MaterialTheme.typography.bodySmall, color = CedarMuted)
                            } else {
                                for (rp in remotePlayers) {
                                    Spacer(Modifier.height(6.dp))
                                    MemberRow(
                                        name = rp.displayName,
                                        badge = if (rp.userId == activeRoom.hostId) stringResource(R.string.friends_host_badge) else null,
                                        canGift = true,
                                        onGift = { onSendGift(rp.userId, rp.displayName) },
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CozyActionButton(
                                    text = stringResource(R.string.friends_go_solo),
                                    icon = Icons.Rounded.Home,
                                    enabled = !busy,
                                    onClick = onSwitchSolo,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("switch_solo_button"),
                                )
                                Surface(
                                    onClick = { if (isHost) onDeleteRoom(activeRoom) else onLeaveRoom(activeRoom) },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag(if (isHost) "delete_room_button" else "leave_room_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = CranberryContainer,
                                    border = BorderStroke(1.5.dp, CranberryRed),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Icon(
                                            imageVector = if (isHost) Icons.Rounded.Delete else Icons.AutoMirrored.Rounded.ExitToApp,
                                            contentDescription = stringResource(if (isHost) R.string.friends_delete_room else R.string.friends_leave_room),
                                            tint = CranberryDark,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Join by code
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CreamCard,
                    border = BorderStroke(1.5.dp, CedarBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(stringResource(R.string.friends_join_title), style = MaterialTheme.typography.titleMedium, color = CedarInk)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { raw -> joinCode = raw.uppercase().filter { it in 'A'..'Z' || it in '2'..'9' }.take(6) },
                                placeholder = { Text(stringResource(R.string.friends_join_hint)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_room_code_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SprucePrimary,
                                    unfocusedBorderColor = CedarBorderStrong,
                                ),
                            )
                            CozyActionButton(
                                text = stringResource(R.string.friends_join_btn),
                                icon = Icons.Rounded.Login,
                                enabled = !busy && joinCode.length == 6,
                                onClick = { onJoinRoom(joinCode) },
                                modifier = Modifier.testTag("join_room_button"),
                            )
                        }
                        if (errorText != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(errorText, style = MaterialTheme.typography.bodySmall, color = CranberryRed)
                        }
                    }
                }

                // Create shared village
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CreamCard,
                    border = BorderStroke(1.5.dp, CedarBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(stringResource(R.string.friends_create_title), style = MaterialTheme.typography.titleMedium, color = CedarInk)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newRoomName,
                            onValueChange = { newRoomName = it.take(32) },
                            placeholder = { Text(stringResource(R.string.friends_room_name_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_room_name_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SprucePrimary,
                                unfocusedBorderColor = CedarBorderStrong,
                            ),
                        )
                        Spacer(Modifier.height(10.dp))
                        val defaultName = stringResource(R.string.friends_default_room_name)
                        CozyActionButton(
                            text = stringResource(R.string.friends_create_btn),
                            icon = Icons.Rounded.Add,
                            containerColor = CranberryRed,
                            borderColor = CranberryDark,
                            enabled = !busy,
                            onClick = { onCreateRoom(newRoomName.ifBlank { defaultName }) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_room_button"),
                        )
                    }
                }

                // Previously joined villages for quick switching
                val otherRooms = myVillages.filter { it.roomCode != activeRoom?.roomCode }
                if (otherRooms.isNotEmpty()) {
                    Text(stringResource(R.string.friends_my_rooms), style = MaterialTheme.typography.titleSmall, color = CedarMuted)
                    for (r in otherRooms) {
                        Surface(
                            onClick = { onJoinRoom(r.roomCode) },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .testTag("saved_room_${r.roomCode}"),
                            shape = RoundedCornerShape(16.dp),
                            color = CreamCard,
                            border = BorderStroke(1.5.dp, CedarBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.name, style = MaterialTheme.typography.titleSmall, color = CedarInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${r.roomCode} • ${r.memberUids.size}/8", style = MaterialTheme.typography.bodySmall, color = CedarMuted)
                                }
                                Icon(Icons.Rounded.Login, contentDescription = null, tint = SprucePrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberRow(
    name: String,
    badge: String?,
    canGift: Boolean,
    onGift: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamCard,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(SprucePrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(name, style = MaterialTheme.typography.titleSmall, color = CedarInk, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (badge != null) {
                Surface(shape = RoundedCornerShape(10.dp), color = HoneyGoldContainer) {
                    Text(badge, style = MaterialTheme.typography.labelSmall, color = CedarInk, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            if (canGift) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    onClick = onGift,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = CranberryRed,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.friends_send_gift), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }
    }
}
