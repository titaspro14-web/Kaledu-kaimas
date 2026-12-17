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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.data.VillageStation
import com.example.data.VillageWorldSnapshot
import com.example.ui.components.CozyCard
import com.example.ui.theme.CedarBorder
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CedarMuted
import com.example.ui.theme.CranberryContainer
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldContainer
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueContainer
import com.example.ui.theme.SpruceContainer
import com.example.ui.theme.SprucePrimary

@Composable
fun ActivitiesHubOverlay(
    profile: UserProfile,
    world: VillageWorldSnapshot,
    roundGiftsFound: Int,
    onWalkTo: (VillageStation) -> Unit,
    onPlayStation: (VillageStation) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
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
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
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
                    Icon(Icons.Rounded.Celebration, contentDescription = null, tint = CranberryRed, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.activities_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = CedarInk,
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("activities_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActivityRowCard(
                    icon = Icons.Rounded.Park,
                    iconBg = SpruceContainer,
                    iconTint = SprucePrimary,
                    title = stringResource(R.string.act_tree_title),
                    desc = stringResource(R.string.act_tree_desc, world.treeLevel),
                    tagPrefix = "act_tree",
                    onWalk = { onWalkTo(VillageStation.TREE) },
                    onPlay = { onPlayStation(VillageStation.TREE) },
                )
                ActivityRowCard(
                    icon = Icons.Rounded.AcUnit,
                    iconBg = IceBlueContainer,
                    iconTint = IceBlue,
                    title = stringResource(R.string.act_snowman_title),
                    desc = stringResource(R.string.act_snowman_desc, world.snowmanStage),
                    tagPrefix = "act_snowman",
                    onWalk = { onWalkTo(VillageStation.SNOWMAN) },
                    onPlay = { onPlayStation(VillageStation.SNOWMAN) },
                )
                ActivityRowCard(
                    icon = Icons.Rounded.BakeryDining,
                    iconBg = HoneyGoldContainer,
                    iconTint = HoneyGold,
                    title = stringResource(R.string.act_bakery_title),
                    desc = stringResource(R.string.act_bakery_desc),
                    tagPrefix = "act_bakery",
                    onWalk = { onWalkTo(VillageStation.BAKERY) },
                    onPlay = { onPlayStation(VillageStation.BAKERY) },
                )
                ActivityRowCard(
                    icon = Icons.Rounded.TrackChanges,
                    iconBg = CranberryContainer,
                    iconTint = CranberryRed,
                    title = stringResource(R.string.act_snowball_title),
                    desc = stringResource(R.string.act_snowball_desc, profile.bestSnowballScore),
                    tagPrefix = "act_snowball",
                    onWalk = { onWalkTo(VillageStation.SNOWBALL) },
                    onPlay = { onPlayStation(VillageStation.SNOWBALL) },
                )
                ActivityRowCard(
                    icon = Icons.Rounded.CardGiftcard,
                    iconBg = CranberryContainer,
                    iconTint = CranberryRed,
                    title = stringResource(R.string.act_gifts_title),
                    desc = stringResource(R.string.act_gifts_desc, roundGiftsFound),
                    tagPrefix = "act_gifts",
                    onWalk = { onWalkTo(VillageStation.GIFTS) },
                    onPlay = { onPlayStation(VillageStation.GIFTS) },
                )
            }
        }
    }
}

@Composable
private fun ActivityRowCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    desc: String,
    tagPrefix: String,
    onWalk: () -> Unit,
    onPlay: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CreamCard,
        border = BorderStroke(1.5.dp, CedarBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = CedarInk)
                    Text(text = desc, style = MaterialTheme.typography.bodySmall, color = CedarMuted)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onWalk,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${tagPrefix}_walk"),
                    shape = RoundedCornerShape(14.dp),
                    color = SpruceContainer,
                    border = BorderStroke(1.5.dp, SprucePrimary),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Rounded.NearMe, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.activities_go), style = MaterialTheme.typography.labelLarge, color = SprucePrimary)
                    }
                }
                Surface(
                    onClick = onPlay,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${tagPrefix}_play"),
                    shape = RoundedCornerShape(14.dp),
                    color = SprucePrimary,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.activities_play), style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
    }
}
