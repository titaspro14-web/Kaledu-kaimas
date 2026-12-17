package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AvatarOutfit
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VillageStation
import com.example.game3d.VillageGLView
import com.example.game3d.VillageRenderer
import com.example.ui.components.CozyActionButton
import com.example.ui.components.CozyCard
import com.example.ui.components.CozyHudPill
import com.example.ui.components.CozyRoundButton
import com.example.ui.components.CozyToastBanner
import com.example.ui.components.FloatingNameTagsLayer
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CranberryDark
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldContainer
import com.example.ui.theme.IceBlue
import com.example.ui.theme.SpruceDark
import com.example.ui.theme.SprucePrimary
import com.example.viewmodel.ActiveOverlay
import com.example.viewmodel.GameViewModel

@Composable
fun VillageScreen(
    viewModel: GameViewModel,
    onSignOutRequested: () -> Unit,
) {
    val context = LocalContext.current
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val nearbyStation by viewModel.nearbyStation.collectAsStateWithLifecycle()
    val nameTags by viewModel.nameTags.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val roundGiftsFound by viewModel.roundGiftsFound.collectAsStateWithLifecycle()
    val worldSnapshot by viewModel.worldSnapshot.collectAsStateWithLifecycle()
    val cameraMode by viewModel.cameraMode.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val myVillages by viewModel.myVillages.collectAsStateWithLifecycle()
    val remotePlayers by viewModel.remotePlayers.collectAsStateWithLifecycle()
    val incomingGifts by viewModel.incomingGifts.collectAsStateWithLifecycle()
    val roomBusy by viewModel.roomBusy.collectAsStateWithLifecycle()
    val roomErrorCode by viewModel.roomErrorCode.collectAsStateWithLifecycle()
    val previewOutfit by viewModel.previewOutfit.collectAsStateWithLifecycle()
    val nightMode by viewModel.nightMode.collectAsStateWithLifecycle()
    val hintSeen by viewModel.hintSeen.collectAsStateWithLifecycle()
    val respawnSignal by viewModel.respawnSignal.collectAsStateWithLifecycle()
    val celebrateSignal by viewModel.celebrateSignal.collectAsStateWithLifecycle()

    val renderer = remember(viewModel) {
        VillageRenderer(
            onPlayerPoseSync = { x, z, yaw -> viewModel.syncPose(x, z, yaw) },
            onNearbyStationChanged = { st -> viewModel.updateNearbyStation(st) },
            onCollectiblePicked = { _ ->
                viewModel.onCollectibleGiftPicked { _, allDone, reward ->
                    val msg = if (allDone) {
                        context.getString(R.string.gifts_all_toast, reward)
                    } else {
                        context.getString(R.string.gifts_collected_toast, reward)
                    }
                    viewModel.showToast(msg)
                }
            },
            onNameTagsUpdated = { tags -> viewModel.updateNameTags(tags) },
        )
    }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data

    // Push reactive state changes into the OpenGL renderer
    LaunchedEffect(worldSnapshot) { renderer.setWorldSnapshot(worldSnapshot) }
    LaunchedEffect(cameraMode) { renderer.setCameraMode(cameraMode) }
    LaunchedEffect(remotePlayers) { renderer.setRemotePlayers(remotePlayers) }
    LaunchedEffect(profile?.outfit, previewOutfit) {
        renderer.setLocalOutfit(previewOutfit ?: profile?.parsedOutfit() ?: AvatarOutfit())
    }
    LaunchedEffect(profile?.displayName) {
        if (profile != null) renderer.setLocalName(profile.displayName)
    }
    LaunchedEffect(respawnSignal) {
        if (respawnSignal > 0) renderer.respawnCollectibles()
    }
    LaunchedEffect(celebrateSignal) {
        val pos = celebrateSignal
        if (pos != null) {
            renderer.triggerCelebrationBurstAt(pos.first, pos.second, pos.third)
            viewModel.consumeCelebrateSignal()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live 3D Hay Day-style Christmas Village
        VillageGLView(renderer = renderer, modifier = Modifier.fillMaxSize())

        // Projected 3D friend name tags & emote bubbles
        if (overlay == ActiveOverlay.NONE) {
            FloatingNameTagsLayer(tags = nameTags)
        }

        // Main exploration HUD
        if (profile != null && overlay == ActiveOverlay.NONE) {
            VillageHud(
                profile = profile,
                activeRoomCode = activeRoom?.roomCode,
                friendCount = (activeRoom?.memberUids?.size ?: 1) - 1,
                incomingGiftCount = incomingGifts.size,
                roundGiftsFound = roundGiftsFound,
                nightMode = nightMode,
                showHint = !hintSeen,
                nearbyStation = nearbyStation,
                onJoystickMove = { x, y ->
                    if (!hintSeen && (x * x + y * y > 0.09f)) viewModel.dismissHint()
                    renderer.setJoystick(x, y)
                },
                onOpenWardrobe = { viewModel.openOverlay(ActiveOverlay.WARDROBE) },
                onOpenFriends = { viewModel.openOverlay(ActiveOverlay.FRIENDS) },
                onOpenActivities = { viewModel.openOverlay(ActiveOverlay.ACTIVITIES) },
                onOpenGifts = { viewModel.openOverlay(ActiveOverlay.GIFTS) },
                onOpenProfile = { viewModel.openOverlay(ActiveOverlay.PROFILE) },
                onOpenEmotes = { viewModel.openOverlay(ActiveOverlay.EMOTES) },
                onToggleNight = { viewModel.toggleNightMode() },
                onCycleZoom = { renderer.cycleZoom() },
                onThrowSnowball = {
                    val (sx, sz, syaw) = renderer.triggerLocalSnowball()
                    viewModel.broadcastSnowballThrow(sx, sz, syaw)
                },
                onInteractStation = { st -> viewModel.openStation(st) },
            )
        }

        // Active modal / studio overlay
        if (profile != null) {
            when (overlay) {
                ActiveOverlay.NONE -> Unit

                ActiveOverlay.WARDROBE -> WardrobeOverlay(
                    profile = profile,
                    previewOutfit = previewOutfit ?: profile.parsedOutfit(),
                    onPreviewChange = { viewModel.setPreviewOutfit(it) },
                    onCloseUpChange = { renderer.setWardrobeCloseUp(it) },
                    onUnlockAndEquip = { key, price, nextOutfit, label ->
                        viewModel.unlockAndEquip(
                            unlockKey = key,
                            price = price,
                            newOutfit = nextOutfit,
                            onSuccess = {
                                viewModel.showToast(context.getString(R.string.wardrobe_unlocked_toast, label))
                            },
                            onFailure = { code ->
                                val msg = if (code == "NO_STARS") {
                                    context.getString(R.string.wardrobe_not_enough_stars)
                                } else {
                                    context.getString(R.string.error_save_failed)
                                }
                                viewModel.showToast(msg)
                            },
                        )
                    },
                    onSave = { outfit ->
                        viewModel.saveCurrentOutfit(outfit) { ok ->
                            viewModel.showToast(
                                context.getString(if (ok) R.string.wardrobe_saved_toast else R.string.error_save_failed)
                            )
                            if (ok) viewModel.closeOverlay()
                        }
                    },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.ACTIVITIES -> ActivitiesHubOverlay(
                    profile = profile,
                    world = worldSnapshot,
                    roundGiftsFound = roundGiftsFound,
                    onWalkTo = { st ->
                        viewModel.closeOverlay()
                        renderer.walkToStation(st)
                    },
                    onPlayStation = { st -> viewModel.openStation(st) },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.TREE -> TreeDecorateOverlay(
                    world = worldSnapshot,
                    sharedWithFriends = activeRoom != null,
                    onHangOrnament = {
                        viewModel.hangTreeOrnament {
                            viewModel.showToast(context.getString(R.string.tree_complete))
                        }
                    },
                    onSelectTheme = { viewModel.setTreeTheme(it) },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.SNOWMAN -> SnowmanOverlay(
                    world = worldSnapshot,
                    onUpdateSnowman = { stage, hat, scarf, reward ->
                        viewModel.updateSnowman(stage, hat, scarf, reward)
                        if (reward > 0L) viewModel.showToast("+$reward ★")
                    },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.BAKERY -> BakeryMiniGameOverlay(
                    onFinish = { orders, stars -> viewModel.recordBakeryFinish(orders, stars) },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.SNOWBALL -> SnowballMiniGameOverlay(
                    previousBest = profile.bestSnowballScore,
                    onFinish = { score, stars -> viewModel.recordSnowballFinish(score, stars) },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.GIFTS -> GiftsStationOverlay(
                    foundCount = roundGiftsFound,
                    onRespawn = { viewModel.triggerRespawnGifts() },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.FRIENDS -> FriendsOverlay(
                    profile = profile,
                    activeRoom = activeRoom,
                    myVillages = myVillages,
                    remotePlayers = remotePlayers,
                    incomingGifts = incomingGifts,
                    busy = roomBusy,
                    errorCode = roomErrorCode,
                    onCreateRoom = { name ->
                        viewModel.createRoom(name, renderer.playerX, renderer.playerZ, renderer.playerYaw) { room ->
                            viewModel.showToast(context.getString(R.string.friends_created_toast, room.roomCode))
                        }
                    },
                    onJoinRoom = { code ->
                        viewModel.joinRoom(code, renderer.playerX, renderer.playerZ, renderer.playerYaw) { room ->
                            viewModel.showToast(context.getString(R.string.friends_joined_toast, room.name))
                        }
                    },
                    onSwitchSolo = { viewModel.switchToSolo() },
                    onLeaveRoom = { viewModel.leaveRoom(it) },
                    onDeleteRoom = { viewModel.deleteRoom(it) },
                    onSendGift = { uid, name ->
                        val wish = context.getString(R.string.friends_gift_wish)
                        viewModel.sendGiftToFriend(uid, name, wish) { sentTo ->
                            viewModel.showToast(context.getString(R.string.friends_gift_sent, sentTo))
                        }
                    },
                    onClaimGift = { gift ->
                        viewModel.claimIncomingGift(gift) { amount ->
                            viewModel.showToast("+$amount ★")
                        }
                    },
                    onCodeCopied = { code ->
                        viewModel.showToast(context.getString(R.string.friends_code_copied, code))
                    },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.PROFILE -> ProfileOverlay(
                    profile = profile,
                    onSaveName = { newName ->
                        viewModel.updateDisplayName(newName) { ok ->
                            viewModel.showToast(
                                context.getString(if (ok) R.string.profile_name_saved else R.string.error_save_failed)
                            )
                        }
                    },
                    onSignOut = {
                        viewModel.closeOverlay()
                        onSignOutRequested()
                    },
                    onClose = { viewModel.closeOverlay() },
                )

                ActiveOverlay.EMOTES -> EmotePickerOverlay(
                    onPickEmote = { text, kind ->
                        renderer.triggerLocalEmote(text, kind)
                        viewModel.broadcastEmote(text, kind)
                    },
                    onClose = { viewModel.closeOverlay() },
                )
            }
        }

        // Loading / Error states while user profile initializes
        when (val st = profileState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SpruceDark.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CozyCard(modifier = Modifier.padding(24.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CranberryRed)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.loading_village),
                                style = MaterialTheme.typography.titleMedium,
                                color = CedarInk,
                            )
                        }
                    }
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SpruceDark.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CozyCard(modifier = Modifier.widthIn(max = 380.dp).padding(24.dp)) {
                        Text(st.message, style = MaterialTheme.typography.bodyLarge, color = CedarInk, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        CozyActionButton(
                            text = stringResource(R.string.profile_sign_out),
                            onClick = onSignOutRequested,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            is UiState.Success -> Unit
        }

        // Animated celebratory toast banner
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.88f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp, start = 20.dp, end = 20.dp),
        ) {
            CozyToastBanner(message = toastMessage.orEmpty())
        }
    }
}

@Composable
private fun VillageHud(
    profile: UserProfile,
    activeRoomCode: String?,
    friendCount: Int,
    incomingGiftCount: Int,
    roundGiftsFound: Int,
    nightMode: Boolean,
    showHint: Boolean,
    nearbyStation: VillageStation?,
    onJoystickMove: (Float, Float) -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenActivities: () -> Unit,
    onOpenGifts: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenEmotes: () -> Unit,
    onToggleNight: () -> Unit,
    onCycleZoom: () -> Unit,
    onThrowSnowball: () -> Unit,
    onInteractStation: (VillageStation) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Top HUD Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CozyHudPill(
                    text = profile.stars.toString(),
                    icon = Icons.Rounded.Star,
                    iconTint = HoneyGold,
                    contentDesc = stringResource(R.string.cd_stars),
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("hud_stars_pill"),
                )
                CozyHudPill(
                    text = stringResource(R.string.hud_gifts_progress, roundGiftsFound),
                    icon = Icons.Rounded.CardGiftcard,
                    iconTint = CranberryRed,
                    contentDesc = stringResource(R.string.gifts_title),
                    onClick = onOpenGifts,
                    modifier = Modifier.testTag("hud_gifts_pill"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CozyRoundButton(
                    icon = if (nightMode) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                    label = null,
                    contentDesc = stringResource(R.string.cd_day_night),
                    onClick = onToggleNight,
                    iconTint = if (nightMode) HoneyGold else SprucePrimary,
                    diameter = 48.dp,
                    modifier = Modifier.testTag("hud_night_toggle"),
                )
                CozyRoundButton(
                    icon = Icons.Rounded.ZoomIn,
                    label = null,
                    contentDesc = stringResource(R.string.cd_zoom),
                    onClick = onCycleZoom,
                    diameter = 48.dp,
                    modifier = Modifier.testTag("hud_zoom_button"),
                )
                CozyRoundButton(
                    icon = Icons.Rounded.Person,
                    label = null,
                    contentDesc = stringResource(R.string.cd_profile),
                    onClick = onOpenProfile,
                    diameter = 48.dp,
                    modifier = Modifier.testTag("hud_profile_button"),
                )
            }
        }

        // Active room chip under top-left if currently playing with friends
        if (!activeRoomCode.isNullOrBlank()) {
            Surface(
                onClick = onOpenFriends,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 56.dp)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(18.dp),
                color = SprucePrimary.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, Color.White),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hud_room_prefix, activeRoomCode),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }

        // Incoming gift quick reminder pill
        if (incomingGiftCount > 0) {
            Surface(
                onClick = onOpenFriends,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(18.dp),
                color = HoneyGoldContainer,
                border = BorderStroke(2.dp, HoneyGold),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CranberryRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("+$incomingGiftCount", style = MaterialTheme.typography.labelLarge, color = CedarInk)
                }
            }
        }

        // Contextual interaction prompt pill when walking near a landmark
        AnimatedVisibility(
            visible = nearbyStation != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 138.dp),
        ) {
            val st = nearbyStation
            if (st != null) {
                val label = stringResource(stationLabelRes(st))
                CozyActionButton(
                    text = label,
                    icon = stationIcon(st),
                    containerColor = CranberryRed,
                    borderColor = CranberryDark,
                    onClick = { onInteractStation(st) },
                    modifier = Modifier.testTag("station_prompt_${st.name.lowercase()}"),
                )
            }
        }

        // Gentle first-time movement hint
        AnimatedVisibility(
            visible = showHint && nearbyStation == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp, start = 24.dp, end = 24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CedarInk.copy(alpha = 0.72f),
            ) {
                Text(
                    text = stringResource(R.string.hint_walk_around),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        // Bottom-left virtual joystick
        VirtualJoystick(
            onMove = onJoystickMove,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = 6.dp),
        )

        // Bottom-right primary cozy game action cluster
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CozyRoundButton(
                    icon = Icons.Rounded.AcUnit,
                    label = stringResource(R.string.hud_snowball),
                    contentDesc = stringResource(R.string.cd_throw_snowball),
                    onClick = onThrowSnowball,
                    iconTint = IceBlue,
                    diameter = 52.dp,
                    modifier = Modifier.testTag("hud_snowball_button"),
                )
                CozyRoundButton(
                    icon = Icons.Rounded.WavingHand,
                    label = stringResource(R.string.hud_wave),
                    contentDesc = stringResource(R.string.cd_emote_menu),
                    onClick = onOpenEmotes,
                    iconTint = HoneyGold,
                    diameter = 52.dp,
                    modifier = Modifier.testTag("hud_emote_button"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CozyRoundButton(
                    icon = Icons.Rounded.Celebration,
                    label = stringResource(R.string.hud_activities),
                    contentDesc = stringResource(R.string.hud_activities),
                    onClick = onOpenActivities,
                    iconTint = CranberryRed,
                    diameter = 56.dp,
                    modifier = Modifier.testTag("hud_activities_button"),
                )
                CozyRoundButton(
                    icon = Icons.Rounded.Groups,
                    label = stringResource(R.string.hud_friends),
                    contentDesc = stringResource(R.string.hud_friends),
                    onClick = onOpenFriends,
                    iconTint = SprucePrimary,
                    badgeCount = friendCount + incomingGiftCount,
                    diameter = 56.dp,
                    modifier = Modifier.testTag("hud_friends_button"),
                )
                CozyRoundButton(
                    icon = Icons.Rounded.Checkroom,
                    label = stringResource(R.string.hud_wardrobe),
                    contentDesc = stringResource(R.string.hud_wardrobe),
                    onClick = onOpenWardrobe,
                    containerColor = CranberryRed,
                    iconTint = Color.White,
                    borderColor = CranberryDark,
                    diameter = 60.dp,
                    modifier = Modifier.testTag("hud_wardrobe_button"),
                )
            }
        }
    }
}

private fun stationLabelRes(station: VillageStation): Int = when (station) {
    VillageStation.TREE -> R.string.station_tree
    VillageStation.WARDROBE -> R.string.station_wardrobe
    VillageStation.BAKERY -> R.string.station_bakery
    VillageStation.SNOWMAN -> R.string.station_snowman
    VillageStation.SNOWBALL -> R.string.station_snowball
    VillageStation.GIFTS -> R.string.station_gifts
}

private fun stationIcon(station: VillageStation) = when (station) {
    VillageStation.TREE -> Icons.Rounded.Celebration
    VillageStation.WARDROBE -> Icons.Rounded.Checkroom
    VillageStation.BAKERY -> Icons.Rounded.Star
    VillageStation.SNOWMAN -> Icons.Rounded.AcUnit
    VillageStation.SNOWBALL -> Icons.Rounded.AcUnit
    VillageStation.GIFTS -> Icons.Rounded.CardGiftcard
}
