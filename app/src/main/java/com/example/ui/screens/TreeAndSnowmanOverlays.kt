package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StyleOption
import com.example.data.VillageWorldSnapshot
import com.example.data.WardrobeCatalog
import com.example.ui.components.CozyActionButton
import com.example.ui.components.CozyCard
import com.example.ui.theme.CedarBorder
import com.example.ui.theme.CedarBorderStrong
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CedarMuted
import com.example.ui.theme.CranberryDark
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldContainer
import com.example.ui.theme.IceBlue
import com.example.ui.theme.SpruceContainer
import com.example.ui.theme.SprucePrimary

@Composable
fun TreeDecorateOverlay(
    world: VillageWorldSnapshot,
    sharedWithFriends: Boolean,
    onHangOrnament: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    Box(modifier = Modifier.fillMaxSize()) {
        // Bottom-anchored so the live 3D Grand Christmas Tree gleams unobstructed above!
        CozyCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Park, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(stringResource(R.string.tree_title), style = MaterialTheme.typography.titleLarge, color = CedarInk)
                        if (sharedWithFriends) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.tree_shared_badge), style = MaterialTheme.typography.labelSmall, color = SprucePrimary)
                            }
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("tree_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            Spacer(Modifier.height(10.dp))

            val progress = (world.treeLevel / 24f).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = if (world.treeLevel >= 24) HoneyGold else SprucePrimary,
                trackColor = CreamElevated,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (world.treeLevel >= 24) stringResource(R.string.tree_complete)
                else stringResource(R.string.tree_progress, world.treeLevel),
                style = MaterialTheme.typography.titleSmall,
                color = if (world.treeLevel >= 24) CranberryRed else CedarMuted,
            )

            Spacer(Modifier.height(14.dp))

            CozyActionButton(
                text = if (world.treeLevel >= 24) stringResource(R.string.tree_hang_done)
                else stringResource(R.string.tree_hang_btn),
                icon = Icons.Rounded.AutoAwesome,
                enabled = world.treeLevel < 24,
                containerColor = CranberryRed,
                borderColor = CranberryDark,
                onClick = onHangOrnament,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tree_hang_button"),
            )

            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.tree_theme_label), style = MaterialTheme.typography.titleSmall, color = CedarMuted)
            Spacer(Modifier.height(8.dp))

            val themes = listOf(
                Triple("classic", R.string.theme_classic, CranberryRed),
                Triple("icy", R.string.theme_icy, IceBlue),
                Triple("golden", R.string.theme_golden, HoneyGold),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((id, labelRes, dotColor) in themes) {
                    val active = world.treeTheme == id
                    Surface(
                        onClick = { onSelectTheme(id) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tree_theme_$id"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) SpruceContainer else CreamCard,
                        border = BorderStroke(if (active) 2.5.dp else 1.5.dp, if (active) SprucePrimary else CedarBorder),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = CedarInk,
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
fun SnowmanOverlay(
    world: VillageWorldSnapshot,
    onUpdateSnowman: (stage: Int, hat: String, scarf: String, starsReward: Long) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    var tapsInStage by remember(world.snowmanStage) { mutableIntStateOf(0) }
    var chosenHat by remember(world.snowmanHat) { mutableStateOf(world.snowmanHat) }
    var chosenScarf by remember(world.snowmanScarf) { mutableStateOf(world.snowmanScarf) }
    val tapsNeeded = 5

    Box(modifier = Modifier.fillMaxSize()) {
        CozyCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = IceBlue, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.snowman_title), style = MaterialTheme.typography.titleLarge, color = CedarInk)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("snowman_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            val stageText = when (world.snowmanStage) {
                0 -> stringResource(R.string.snowman_stage_0)
                1 -> stringResource(R.string.snowman_stage_1)
                2 -> stringResource(R.string.snowman_stage_2)
                3 -> stringResource(R.string.snowman_stage_3)
                else -> stringResource(R.string.snowman_stage_4)
            }
            Text(text = stageText, style = MaterialTheme.typography.bodyMedium, color = CedarMuted)
            Spacer(Modifier.height(12.dp))

            if (world.snowmanStage < 3) {
                LinearProgressIndicator(
                    progress = { tapsInStage.toFloat() / tapsNeeded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = IceBlue,
                    trackColor = CreamElevated,
                )
                Spacer(Modifier.height(12.dp))
                CozyActionButton(
                    text = "${stringResource(R.string.snowman_roll_btn)} ($tapsInStage/$tapsNeeded)",
                    icon = Icons.Rounded.AcUnit,
                    onClick = {
                        val next = tapsInStage + 1
                        if (next >= tapsNeeded) {
                            tapsInStage = 0
                            onUpdateSnowman(world.snowmanStage + 1, chosenHat, chosenScarf, 10L)
                        } else {
                            tapsInStage = next
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("snowman_roll_button"),
                )
            } else {
                Text(stringResource(R.string.snowman_hat_label), style = MaterialTheme.typography.titleSmall, color = CedarMuted)
                Spacer(Modifier.height(6.dp))
                SnowmanOptionRow(WardrobeCatalog.snowmanHats, chosenHat) { chosenHat = it }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.snowman_scarf_label), style = MaterialTheme.typography.titleSmall, color = CedarMuted)
                Spacer(Modifier.height(6.dp))
                SnowmanOptionRow(WardrobeCatalog.snowmanScarves, chosenScarf) { chosenScarf = it }
                Spacer(Modifier.height(14.dp))

                if (world.snowmanStage == 3) {
                    CozyActionButton(
                        text = stringResource(R.string.snowman_finish_btn),
                        icon = Icons.Rounded.Check,
                        containerColor = CranberryRed,
                        borderColor = CranberryDark,
                        onClick = { onUpdateSnowman(4, chosenHat, chosenScarf, 45L) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("snowman_finish_button"),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CozyActionButton(
                            text = stringResource(R.string.snowman_save_style),
                            icon = Icons.Rounded.Check,
                            onClick = { onUpdateSnowman(4, chosenHat, chosenScarf, 0L) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("snowman_save_style_button"),
                        )
                        Surface(
                            onClick = { onUpdateSnowman(0, chosenHat, chosenScarf, 0L) },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("snowman_rebuild_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = HoneyGoldContainer,
                            border = BorderStroke(1.5.dp, HoneyGold),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.snowman_rebuild_btn), tint = CedarInk)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnowmanOptionRow(
    options: List<StyleOption>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options, key = { it.id }) { opt ->
            val active = opt.id == selectedId
            Surface(
                onClick = { onSelect(opt.id) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (active) SpruceContainer else CreamCard,
                border = BorderStroke(if (active) 2.5.dp else 1.5.dp, if (active) SprucePrimary else CedarBorderStrong),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(opt.previewColor)
                            .border(1.dp, Color.White, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(opt.label, style = MaterialTheme.typography.labelLarge, color = CedarInk)
                }
            }
        }
    }
}

@Composable
fun GiftsStationOverlay(
    foundCount: Int,
    onRespawn: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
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
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CranberryRed, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.gifts_title), style = MaterialTheme.typography.headlineSmall, color = CedarInk)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.gifts_status, foundCount), style = MaterialTheme.typography.titleMedium, color = SprucePrimary)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (foundCount / 5f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = CranberryRed,
                trackColor = CreamElevated,
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.gifts_desc), style = MaterialTheme.typography.bodyMedium, color = CedarMuted)
            Spacer(Modifier.height(16.dp))
            CozyActionButton(
                text = stringResource(R.string.gifts_respawn),
                icon = Icons.Rounded.Refresh,
                containerColor = CranberryRed,
                borderColor = CranberryDark,
                onClick = {
                    onRespawn()
                    onClose()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gifts_respawn_button"),
            )
        }
    }
}
