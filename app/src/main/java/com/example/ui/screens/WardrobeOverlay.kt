package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarOutfit
import com.example.data.StyleOption
import com.example.data.SwatchOption
import com.example.data.UserProfile
import com.example.data.WardrobeCatalog
import com.example.data.WardrobeCategory
import com.example.ui.components.CozyActionButton
import com.example.ui.components.CozyCard
import com.example.ui.components.CozyHudPill
import com.example.ui.components.CozyRoundButton
import com.example.ui.theme.CedarBorder
import com.example.ui.theme.CedarBorderStrong
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CedarMuted
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldContainer
import com.example.ui.theme.SpruceContainer
import com.example.ui.theme.SprucePrimary

@Composable
fun WardrobeOverlay(
    profile: UserProfile,
    previewOutfit: AvatarOutfit,
    onPreviewChange: (AvatarOutfit) -> Unit,
    onCloseUpChange: (Boolean) -> Unit,
    onUnlockAndEquip: (unlockKey: String, price: Long, newOutfit: AvatarOutfit, label: String) -> Unit,
    onSave: (AvatarOutfit) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    var selectedCategory by remember { mutableStateOf(WardrobeCategory.HAT) }

    LaunchedEffect(selectedCategory) {
        onCloseUpChange(
            selectedCategory == WardrobeCategory.HAT ||
                selectedCategory == WardrobeCategory.HAIR ||
                selectedCategory == WardrobeCategory.SKIN
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Top translucent bar above the open 3D turntable viewport
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CozyRoundButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = null,
                contentDesc = stringResource(R.string.back),
                onClick = onClose,
                modifier = Modifier.testTag("wardrobe_back_button"),
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CedarInk.copy(alpha = 0.68f),
            ) {
                Text(
                    text = stringResource(R.string.wardrobe_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            CozyHudPill(
                text = profile.stars.toString(),
                icon = Icons.Rounded.Star,
                iconTint = HoneyGold,
                contentDesc = stringResource(R.string.cd_stars),
            )
        }

        // Bottom tactile wardrobe panel leaving upper 3D avatar fully visible and draggable
        CozyCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.wardrobe_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = CedarInk,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = {
                            onPreviewChange(WardrobeCatalog.randomizeUnlocked(profile.unlockedItems, previewOutfit))
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("wardrobe_shuffle_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = HoneyGoldContainer,
                        border = BorderStroke(1.5.dp, HoneyGold),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.wardrobe_random),
                                tint = CedarInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    CozyActionButton(
                        text = stringResource(R.string.save),
                        icon = Icons.Rounded.Check,
                        onClick = { onSave(previewOutfit) },
                        modifier = Modifier.testTag("wardrobe_save_button"),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Category chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(WardrobeCategory.entries) { cat ->
                    val active = cat == selectedCategory
                    val label = stringResource(categoryLabelRes(cat))
                    Surface(
                        onClick = { selectedCategory = cat },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("wardrobe_cat_${cat.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) SprucePrimary else CreamElevated,
                        border = BorderStroke(1.5.dp, if (active) SprucePrimary else CedarBorder),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else CedarInk,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Category content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                when (selectedCategory) {
                    WardrobeCategory.SKIN -> {
                        SectionLabel(Icons.Rounded.Face, stringResource(R.string.cat_skin))
                        SwatchRow(
                            options = WardrobeCatalog.skinTones,
                            selectedId = previewOutfit.skin,
                            onSelect = { onPreviewChange(previewOutfit.copy(skin = it)) },
                        )
                    }
                    WardrobeCategory.HAIR -> {
                        SectionLabel(Icons.Rounded.Face, stringResource(R.string.label_style))
                        StyleRow(
                            options = WardrobeCatalog.hairStyles,
                            selectedId = previewOutfit.hairStyle,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(hairStyle = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        SectionLabel(Icons.Rounded.Palette, stringResource(R.string.label_color))
                        SwatchRow(
                            options = WardrobeCatalog.hairColors,
                            selectedId = previewOutfit.hairColor,
                            onSelect = { onPreviewChange(previewOutfit.copy(hairColor = it)) },
                        )
                    }
                    WardrobeCategory.HAT -> {
                        StyleRow(
                            options = WardrobeCatalog.hats,
                            selectedId = previewOutfit.hat,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(hat = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                    }
                    WardrobeCategory.TOP -> {
                        SectionLabel(Icons.Rounded.Checkroom, stringResource(R.string.label_style))
                        StyleRow(
                            options = WardrobeCatalog.topStyles,
                            selectedId = previewOutfit.topStyle,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(topStyle = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        SectionLabel(Icons.Rounded.Palette, stringResource(R.string.label_color))
                        SwatchRow(
                            options = WardrobeCatalog.topColors,
                            selectedId = previewOutfit.topColor,
                            onSelect = { onPreviewChange(previewOutfit.copy(topColor = it)) },
                        )
                    }
                    WardrobeCategory.BOTTOM -> {
                        SectionLabel(Icons.Rounded.Checkroom, stringResource(R.string.label_style))
                        StyleRow(
                            options = WardrobeCatalog.bottomStyles,
                            selectedId = previewOutfit.bottomStyle,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(bottomStyle = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        SectionLabel(Icons.Rounded.Palette, stringResource(R.string.label_color))
                        SwatchRow(
                            options = WardrobeCatalog.bottomColors,
                            selectedId = previewOutfit.bottomColor,
                            onSelect = { onPreviewChange(previewOutfit.copy(bottomColor = it)) },
                        )
                    }
                    WardrobeCategory.SCARF -> {
                        StyleRow(
                            options = WardrobeCatalog.scarves,
                            selectedId = previewOutfit.scarf,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(scarf = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                    }
                    WardrobeCategory.BOOTS -> {
                        StyleRow(
                            options = WardrobeCatalog.boots,
                            selectedId = previewOutfit.boots,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(boots = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                    }
                    WardrobeCategory.ACCESSORY -> {
                        StyleRow(
                            options = WardrobeCatalog.accessories,
                            selectedId = previewOutfit.accessory,
                            unlocked = profile.unlockedItems,
                            onPick = { opt ->
                                val next = previewOutfit.copy(accessory = opt.id)
                                if (WardrobeCatalog.isUnlocked(opt, profile.unlockedItems)) onPreviewChange(next)
                                else onUnlockAndEquip(opt.unlockKey, opt.price, next, opt.label)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
        Icon(icon, contentDescription = null, tint = CedarMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(text = text, style = MaterialTheme.typography.titleSmall, color = CedarMuted)
    }
}

@Composable
private fun StyleRow(
    options: List<StyleOption>,
    selectedId: String,
    unlocked: Collection<String>,
    onPick: (StyleOption) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(options, key = { it.unlockKey }) { opt ->
            val owned = WardrobeCatalog.isUnlocked(opt, unlocked)
            val selected = opt.id == selectedId
            Surface(
                onClick = { onPick(opt) },
                modifier = Modifier
                    .width(96.dp)
                    .defaultMinSize(minHeight = 92.dp)
                    .testTag("wardrobe_item_${opt.unlockKey}"),
                shape = RoundedCornerShape(18.dp),
                color = if (selected) SpruceContainer else CreamCard,
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.5.dp,
                    color = if (selected) SprucePrimary else CedarBorderStrong,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(opt.previewColor)
                            .border(2.5.dp, opt.accentColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!owned) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        } else if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = CedarInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            !owned -> "${opt.price} ★"
                            selected -> stringResource(R.string.wardrobe_equipped)
                            else -> stringResource(R.string.wardrobe_free)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!owned) CranberryRed else SprucePrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchRow(
    options: List<SwatchOption>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(options, key = { it.id }) { sw ->
            val selected = sw.id == selectedId
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (selected) 3.dp else 1.5.dp,
                        color = if (selected) SprucePrimary else CedarBorderStrong,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(sw.id) }
                    .padding(4.dp)
                    .testTag("swatch_${sw.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(sw.composeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = sw.label,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun categoryLabelRes(cat: WardrobeCategory): Int = when (cat) {
    WardrobeCategory.HAT -> R.string.cat_hat
    WardrobeCategory.TOP -> R.string.cat_top
    WardrobeCategory.BOTTOM -> R.string.cat_bottom
    WardrobeCategory.SCARF -> R.string.cat_scarf
    WardrobeCategory.BOOTS -> R.string.cat_boots
    WardrobeCategory.ACCESSORY -> R.string.cat_accessory
    WardrobeCategory.HAIR -> R.string.cat_hair
    WardrobeCategory.SKIN -> R.string.cat_skin
}
