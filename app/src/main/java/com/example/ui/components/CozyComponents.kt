package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ScreenNameTag
import com.example.ui.theme.CedarBorder
import com.example.ui.theme.CedarBorderStrong
import com.example.ui.theme.CedarInk
import com.example.ui.theme.CranberryDark
import com.example.ui.theme.CranberryRed
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.SpruceDark
import com.example.ui.theme.SprucePrimary
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun CozyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CreamSurface,
    borderColor: Color = CedarBorderStrong,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.shadow(10.dp, RoundedCornerShape(cornerRadius)),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor.copy(alpha = 0.97f),
        border = BorderStroke(2.5.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun CozyActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = SprucePrimary,
    contentColor: Color = Color.White,
    borderColor: Color = SpruceDark,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = CedarBorder,
            disabledContentColor = CedarInk.copy(alpha = 0.55f),
        ),
        border = BorderStroke(2.dp, if (enabled) borderColor else CedarBorderStrong),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CozyHudPill(
    text: String,
    icon: ImageVector,
    iconTint: Color,
    contentDesc: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    containerColor: Color = CreamCard.copy(alpha = 0.94f),
    textColor: Color = CedarInk,
) {
    val shape = RoundedCornerShape(24.dp)
    val baseMod = modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .shadow(6.dp, shape)
        .clip(shape)
        .background(containerColor)
        .border(2.dp, CedarBorderStrong, shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    onClick = onClick,
                )
            } else Modifier
        )
        .padding(horizontal = 14.dp, vertical = 8.dp)

    Row(
        modifier = baseMod.semantics { contentDescription = contentDesc },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CozyRoundButton(
    icon: ImageVector,
    label: String?,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CreamCard.copy(alpha = 0.95f),
    iconTint: Color = SprucePrimary,
    borderColor: Color = CedarBorderStrong,
    badgeCount: Int = 0,
    diameter: Dp = 54.dp,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                onClick = onClick,
                modifier = Modifier
                    .size(diameter.coerceAtLeast(48.dp))
                    .shadow(7.dp, CircleShape),
                shape = CircleShape,
                color = containerColor,
                border = BorderStroke(2.5.dp, borderColor),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDesc,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(CranberryRed)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }
        if (!label.isNullOrBlank()) {
            Spacer(Modifier.size(3.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CedarInk.copy(alpha = 0.72f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun VirtualJoystick(
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
    outerSize: Dp = 124.dp,
    knobSize: Dp = 52.dp,
) {
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { ((outerSize - knobSize) / 2f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val desc = stringResource(R.string.cd_joystick)

    Box(
        modifier = modifier
            .size(outerSize)
            .testTag("virtual_joystick")
            .semantics { contentDescription = desc }
            .clip(CircleShape)
            .background(CreamSurface.copy(alpha = 0.34f))
            .border(2.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
            .pointerInput(maxRadiusPx) {
                detectDragGestures(
                    onDragStart = { _ -> },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = sqrt(raw.x * raw.x + raw.y * raw.y)
                        knobOffset = if (dist > maxRadiusPx && dist > 0.001f) {
                            Offset(raw.x / dist * maxRadiusPx, raw.y / dist * maxRadiusPx)
                        } else {
                            raw
                        }
                        if (maxRadiusPx > 0.001f) {
                            onMove(knobOffset.x / maxRadiusPx, knobOffset.y / maxRadiusPx)
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobSize)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(CreamCard.copy(alpha = 0.94f))
                .border(3.dp, SprucePrimary, CircleShape)
        )
    }
}

@Composable
fun FloatingNameTagsLayer(
    tags: List<ScreenNameTag>,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        for (tag in tags) {
            val px = (tag.normX * wPx).roundToInt()
            val py = (tag.normY * hPx).roundToInt()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(px - 70, py - 48) }
                    .defaultMinSize(minWidth = 56.dp),
            ) {
                if (tag.emoteText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamCard,
                        border = BorderStroke(1.5.dp, HoneyGold),
                        shadowElevation = 4.dp,
                    ) {
                        Text(
                            text = tag.emoteText,
                            style = MaterialTheme.typography.labelMedium,
                            color = CedarInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.size(3.dp))
                }
                if (!tag.isLocal) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SprucePrimary.copy(alpha = 0.88f))
                            .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = tag.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CozyToastBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.shadow(8.dp, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = CranberryRed,
        border = BorderStroke(2.dp, CranberryDark),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            maxLines = 2,
        )
    }
}
