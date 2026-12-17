package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldContainer
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueContainer
import com.example.ui.theme.SnowFrost
import com.example.ui.theme.SpruceContainer
import com.example.ui.theme.SprucePrimary
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class Ingredient(val id: String, val label: String, val emoji: String, val tint: Color)
private data class BakeryRecipe(val name: String, val emoji: String, val steps: List<String>)

private val BAKERY_INGREDIENTS = listOf(
    Ingredient("cocoa", "Kakava", "☕", Color(0xFF6B3E26)),
    Ingredient("milk", "Pienas", "🥛", Color(0xFF56A3C9)),
    Ingredient("mallow", "Zefyrai", "☁️", Color(0xFFD96B8A)),
    Ingredient("ginger", "Imbieras", "🍪", Color(0xFFB36A33)),
    Ingredient("icing", "Glajus", "❄️", Color(0xFF4F8FC0)),
    Ingredient("honey", "Medus", "🍯", Color(0xFFE09F1F)),
    Ingredient("cinnamon", "Cinamonas", "✨", Color(0xFF9E472A)),
    Ingredient("berry", "Uogos", "🍒", Color(0xFFC83A32)),
)

private val BAKERY_RECIPES = listOf(
    BakeryRecipe("Karšta kakava", "☕", listOf("milk", "cocoa", "mallow")),
    BakeryRecipe("Meduolinis žmogeliukas", "🍪", listOf("ginger", "honey", "icing")),
    BakeryRecipe("Cinamoninė žvaigždutė", "⭐", listOf("ginger", "cinnamon", "icing")),
    BakeryRecipe("Uogų pyragėlis", "🥧", listOf("honey", "berry", "icing")),
    BakeryRecipe("Kalėdinis latė", "🎄", listOf("milk", "cocoa", "cinnamon")),
    BakeryRecipe("Sniego meduolis", "❄️", listOf("ginger", "mallow", "berry")),
)

private enum class MiniPhase { INTRO, PLAYING, FINISHED }

@Composable
fun BakeryMiniGameOverlay(
    onFinish: (ordersDone: Int, starsEarned: Long) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    var phase by remember { mutableStateOf(MiniPhase.INTRO) }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var orderNumber by remember { mutableIntStateOf(1) }
    var currentRecipe by remember { mutableStateOf(BAKERY_RECIPES.first()) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var ordersDone by remember { mutableIntStateOf(0) }
    var wrongFlash by remember { mutableStateOf(false) }

    fun pickNextRecipe() {
        currentRecipe = BAKERY_RECIPES[Random.nextInt(BAKERY_RECIPES.size)]
        stepIndex = 0
        wrongFlash = false
    }

    LaunchedEffect(phase) {
        if (phase == MiniPhase.PLAYING) {
            while (secondsLeft > 0 && phase == MiniPhase.PLAYING) {
                delay(1000L)
                secondsLeft -= 1
            }
            if (phase == MiniPhase.PLAYING) {
                phase = MiniPhase.FINISHED
                onFinish(ordersDone, (ordersDone * 25L).coerceAtMost(200L))
            }
        }
    }

    LaunchedEffect(wrongFlash) {
        if (wrongFlash) {
            delay(550L)
            wrongFlash = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f)),
        contentAlignment = Alignment.Center,
    ) {
        CozyCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BakeryDining, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bakery_title), style = MaterialTheme.typography.titleLarge, color = CedarInk)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("bakery_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            Spacer(Modifier.height(10.dp))

            when (phase) {
                MiniPhase.INTRO -> {
                    Text(stringResource(R.string.bakery_intro), style = MaterialTheme.typography.bodyLarge, color = CedarMuted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    CozyActionButton(
                        text = stringResource(R.string.bakery_start),
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = CranberryRed,
                        borderColor = CranberryDark,
                        onClick = {
                            secondsLeft = 30
                            orderNumber = 1
                            ordersDone = 0
                            pickNextRecipe()
                            phase = MiniPhase.PLAYING
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bakery_start_button"),
                    )
                }

                MiniPhase.PLAYING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatusChip(Icons.Rounded.Timer, stringResource(R.string.bakery_time, secondsLeft), CranberryContainer, CranberryRed)
                        StatusChip(Icons.Rounded.Star, stringResource(R.string.bakery_score, ordersDone * 25), HoneyGoldContainer, CedarInk)
                    }
                    Spacer(Modifier.height(12.dp))

                    // Current order card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (wrongFlash) CranberryContainer else CreamCard,
                        border = BorderStroke(2.dp, if (wrongFlash) CranberryRed else HoneyGold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(stringResource(R.string.bakery_order_label, orderNumber), style = MaterialTheme.typography.labelMedium, color = CedarMuted)
                            Text(
                                text = "${currentRecipe.emoji} ${currentRecipe.name}",
                                style = MaterialTheme.typography.titleLarge,
                                color = CedarInk,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                currentRecipe.steps.forEachIndexed { idx, ingId ->
                                    val ing = BAKERY_INGREDIENTS.first { it.id == ingId }
                                    val done = idx < stepIndex
                                    val current = idx == stepIndex
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            done -> SpruceContainer
                                            current -> HoneyGoldContainer
                                            else -> CreamElevated
                                        },
                                        border = BorderStroke(
                                            if (current || done) 2.dp else 1.dp,
                                            if (done) SprucePrimary else if (current) HoneyGold else CedarBorder,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        ) {
                                            if (done) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = SprucePrimary, modifier = Modifier.size(20.dp))
                                            } else {
                                                Text(ing.emoji, style = MaterialTheme.typography.titleMedium)
                                            }
                                            Text(ing.label, style = MaterialTheme.typography.labelSmall, color = CedarInk, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            if (wrongFlash) {
                                Spacer(Modifier.height(6.dp))
                                Text(stringResource(R.string.bakery_wrong), style = MaterialTheme.typography.labelMedium, color = CranberryRed)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 2x4 ingredient buttons
                    val rows = BAKERY_INGREDIENTS.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (pair in rows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                for (ing in pair) {
                                    Surface(
                                        onClick = {
                                            if (currentRecipe.steps.getOrNull(stepIndex) == ing.id) {
                                                if (stepIndex + 1 >= currentRecipe.steps.size) {
                                                    ordersDone += 1
                                                    orderNumber += 1
                                                    pickNextRecipe()
                                                } else {
                                                    stepIndex += 1
                                                }
                                            } else {
                                                wrongFlash = true
                                                stepIndex = 0
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 54.dp)
                                            .testTag("bakery_ing_${ing.id}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = CreamCard,
                                        border = BorderStroke(2.dp, ing.tint.copy(alpha = 0.7f)),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        ) {
                                            Text(ing.emoji, style = MaterialTheme.typography.titleMedium)
                                            Spacer(Modifier.width(6.dp))
                                            Text(ing.label, style = MaterialTheme.typography.labelLarge, color = CedarInk, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MiniPhase.FINISHED -> {
                    val earned = (ordersDone * 25L).coerceAtMost(200L)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.bakery_finish_title), style = MaterialTheme.typography.headlineSmall, color = SprucePrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.bakery_finish_desc, ordersDone, earned), style = MaterialTheme.typography.bodyLarge, color = CedarInk, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        CozyActionButton(
                            text = stringResource(R.string.bakery_play_again),
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                secondsLeft = 30
                                orderNumber = 1
                                ordersDone = 0
                                pickNextRecipe()
                                phase = MiniPhase.PLAYING
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

private enum class TargetKind(val points: Int, val color: Color) {
    BULLSEYE(10, CranberryRed),
    BELL(15, HoneyGold),
    GIFT(25, SprucePrimary),
}

@Composable
fun SnowballMiniGameOverlay(
    previousBest: Long,
    onFinish: (score: Int, starsEarned: Long) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    var phase by remember { mutableStateOf(MiniPhase.INTRO) }
    var secondsLeft by remember { mutableIntStateOf(20) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var activeSlots by remember { mutableStateOf<Map<Int, TargetKind>>(emptyMap()) }
    var popSlot by remember { mutableIntStateOf(-1) }

    LaunchedEffect(phase) {
        if (phase == MiniPhase.PLAYING) {
            while (secondsLeft > 0 && phase == MiniPhase.PLAYING) {
                delay(1000L)
                secondsLeft -= 1
            }
            if (phase == MiniPhase.PLAYING) {
                phase = MiniPhase.FINISHED
                activeSlots = emptyMap()
                val stars = if (score > 0) (score / 2L + 15L).coerceIn(15L, 120L) else 0L
                onFinish(score, stars)
            }
        }
    }

    LaunchedEffect(phase) {
        if (phase == MiniPhase.PLAYING) {
            while (phase == MiniPhase.PLAYING) {
                val count = if (Random.nextFloat() < 0.55f) 2 else 1
                val chosen = (0 until 9).shuffled().take(count)
                activeSlots = chosen.associateWith {
                    val r = Random.nextFloat()
                    when {
                        r < 0.22f -> TargetKind.GIFT
                        r < 0.58f -> TargetKind.BELL
                        else -> TargetKind.BULLSEYE
                    }
                }
                delay(1080L)
            }
        }
    }

    LaunchedEffect(popSlot) {
        if (popSlot >= 0) {
            delay(220L)
            popSlot = -1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f)),
        contentAlignment = Alignment.Center,
    ) {
        CozyCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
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
                    Text(stringResource(R.string.snowball_title), style = MaterialTheme.typography.titleLarge, color = CedarInk)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("snowball_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = CedarInk)
                }
            }

            Spacer(Modifier.height(10.dp))

            when (phase) {
                MiniPhase.INTRO -> {
                    Text(stringResource(R.string.snowball_intro), style = MaterialTheme.typography.bodyLarge, color = CedarMuted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    CozyActionButton(
                        text = stringResource(R.string.snowball_start),
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = SprucePrimary,
                        onClick = {
                            secondsLeft = 20
                            score = 0
                            combo = 0
                            phase = MiniPhase.PLAYING
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("snowball_start_button"),
                    )
                }

                MiniPhase.PLAYING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusChip(Icons.Rounded.Timer, stringResource(R.string.bakery_time, secondsLeft), CranberryContainer, CranberryRed)
                        if (combo >= 2) {
                            StatusChip(Icons.Rounded.AutoAwesome, stringResource(R.string.snowball_combo, combo), HoneyGoldContainer, CedarInk)
                        }
                        StatusChip(Icons.Rounded.Star, stringResource(R.string.snowball_points, score), IceBlueContainer, CedarInk)
                    }

                    Spacer(Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF9DD5EE), SnowFrost)))
                            .border(2.dp, CedarBorderStrong, RoundedCornerShape(22.dp))
                            .padding(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (row in 0 until 3) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    for (col in 0 until 3) {
                                        val idx = row * 3 + col
                                        val target = activeSlots[idx]
                                        val scale by animateFloatAsState(
                                            targetValue = if (target != null) 1f else if (popSlot == idx) 1.25f else 0.72f,
                                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                                            label = "targetScale",
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.65f))
                                                .border(2.dp, IceBlue.copy(alpha = 0.5f), CircleShape)
                                                .clickable(enabled = target != null) {
                                                    if (target != null) {
                                                        combo = (combo + 1).coerceAtMost(5)
                                                        score += target.points + (combo - 1) * 3
                                                        popSlot = idx
                                                        activeSlots = activeSlots - idx
                                                    }
                                                }
                                                .testTag("snowball_slot_$idx"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (target != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize(0.76f)
                                                        .scale(scale)
                                                        .clip(CircleShape)
                                                        .background(target.color)
                                                        .border(3.dp, Color.White, CircleShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    val icon = when (target) {
                                                        TargetKind.BULLSEYE -> Icons.Rounded.TrackChanges
                                                        TargetKind.BELL -> Icons.Rounded.NotificationsActive
                                                        TargetKind.GIFT -> Icons.Rounded.CardGiftcard
                                                    }
                                                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                                                }
                                            } else if (popSlot == idx) {
                                                Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = IceBlue, modifier = Modifier.size(34.dp).scale(scale))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MiniPhase.FINISHED -> {
                    val stars = if (score > 0) (score / 2L + 15L).coerceIn(15L, 120L) else 0L
                    val isNewRecord = score > previousBest && score > 0
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(44.dp))
                        if (isNewRecord) {
                            Spacer(Modifier.height(4.dp))
                            Surface(shape = RoundedCornerShape(12.dp), color = HoneyGoldContainer) {
                                Text(
                                    stringResource(R.string.snowball_new_record),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CranberryRed,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.snowball_finish_desc, score, stars), style = MaterialTheme.typography.bodyLarge, color = CedarInk, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        CozyActionButton(
                            text = stringResource(R.string.snowball_play_again),
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                secondsLeft = 20
                                score = 0
                                combo = 0
                                phase = MiniPhase.PLAYING
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.5.dp, fg.copy(alpha = 0.35f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
}
