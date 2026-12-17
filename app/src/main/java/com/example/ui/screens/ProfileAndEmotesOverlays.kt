package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.ui.components.CozyActionButton
import com.example.ui.components.CozyCard
import com.example.ui.theme.CedarBorder
import com.example.ui.theme.CedarBorderStrong
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CedarMuted
import com.example.ui.theme.CranberryContainer
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.SprucePrimary

@Composable
fun ProfileOverlay(
    profile: UserProfile,
    onSaveName: (String) -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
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
                .widthIn(max = 440.dp)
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
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineSmall, color = CedarInk)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("profile_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.profile_name_label), style = MaterialTheme.typography.titleSmall, color = CedarMuted)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(24) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_name_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SprucePrimary,
                        unfocusedBorderColor = CedarBorderStrong,
                    ),
                )
                CozyActionButton(
                    text = stringResource(R.string.save),
                    icon = Icons.Rounded.Check,
                    enabled = nameInput.trim().isNotEmpty(),
                    onClick = { onSaveName(nameInput.trim()) },
                    modifier = Modifier.testTag("profile_save_name_button"),
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(stringResource(R.string.profile_stats_stars), "${profile.stars} ★", Modifier.weight(1f))
                StatTile(stringResource(R.string.profile_stats_decor), profile.decorationsPlaced.toString(), Modifier.weight(1f))
                StatTile(stringResource(R.string.profile_stats_gifts), profile.giftsCollected.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(stringResource(R.string.profile_stats_bakery), profile.bakeryOrdersDone.toString(), Modifier.weight(1f))
                StatTile(stringResource(R.string.profile_stats_snowball), profile.bestSnowballScore.toString(), Modifier.weight(1f))
            }

            Spacer(Modifier.height(18.dp))
            CozyActionButton(
                text = stringResource(R.string.profile_sign_out),
                icon = Icons.AutoMirrored.Rounded.Logout,
                containerColor = CranberryContainer,
                contentColor = CranberryRed,
                borderColor = CranberryRed,
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_sign_out_button"),
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CreamCard,
        border = BorderStroke(1.5.dp, CedarBorder),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = SprucePrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = CedarMuted, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotePickerOverlay(
    onPickEmote: (text: String, kind: String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val emotes = listOf(
        stringResource(R.string.emote_wave) to "wave",
        stringResource(R.string.emote_jump) to "jump",
        stringResource(R.string.emote_hello) to "wave",
        stringResource(R.string.emote_merry) to "jump",
        stringResource(R.string.emote_nice) to "chat",
        stringResource(R.string.emote_heart) to "chat",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
    ) {
        CozyCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                for ((text, kind) in emotes) {
                    Surface(
                        onClick = {
                            onPickEmote(text, kind)
                            onClose()
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = CreamCard,
                        border = BorderStroke(1.5.dp, CedarBorderStrong),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(text, style = MaterialTheme.typography.labelLarge, color = CedarInk)
                        }
                    }
                }
            }
        }
    }
}
