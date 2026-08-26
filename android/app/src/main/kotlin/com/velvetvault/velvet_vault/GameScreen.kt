package com.velvetvault.velvetvaultgame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class FlowKind {
    Fruit,
    Berry,
    Rotten,
    Seven,
    Star,
    Reverse,
    Bell,
    DarkBell,
}

data class FlowItem(
    val id: Long,
    val lane: Int,
    val kind: FlowKind,
    val spriteVariant: Int,
    var progress: Float = 0f,
    var committedToVault: Boolean? = null,
)

data class EchoDecision(
    val lane: Int,
    val toVault: Boolean,
    val correct: Boolean,
)

@Composable
fun GameScreen(
    difficulty: Difficulty,
    store: PlayerStore,
    quit: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val gardenMood = remember { gardenMoodOfTheDay() }
    val items = remember { mutableStateListOf<FlowItem>() }
    val routes = remember { mutableStateListOf(true, false, true, false) }
    val lockedTicks = remember { mutableStateListOf(0, 0, 0, 0) }
    val routeEcho = remember { mutableStateListOf<EchoDecision>() }
    var ticks by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var health by remember { mutableIntStateOf(100 + (store.vaultLevel - 1) * 5) }
    var collected by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var shieldTicks by remember { mutableIntStateOf(0) }
    var boostTicks by remember { mutableIntStateOf(0) }
    var stormCharge by remember { mutableIntStateOf(0) }
    var stormTicks by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf<Boolean?>(null) }
    var showResults by remember { mutableStateOf(false) }
    var reward by remember { mutableIntStateOf(0) }
    var runId by remember { mutableIntStateOf(0) }
    var eventText by remember { mutableStateOf("") }
    var eventTicks by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(true) }
    var vaultPulseTicks by remember { mutableIntStateOf(0) }

    fun generateKind(): FlowKind {
        val wave = (ticks / 1434).coerceIn(0, 2)
        val hazardPressure = difficulty.ordinal * 3 + wave * 2
        val roll = Random.nextInt(100)
        val berryBonus = if (gardenMood == GardenMood.BerryTwilight) 8 else 0
        return when {
            roll < 38 - hazardPressure -> FlowKind.Fruit
            roll < 58 - hazardPressure + berryBonus -> FlowKind.Berry
            roll < 72 -> FlowKind.Rotten
            roll < 79 -> FlowKind.Seven
            roll < 85 -> FlowKind.Star
            roll < 90 -> FlowKind.Reverse
            roll < 96 - wave -> FlowKind.Bell
            else -> FlowKind.DarkBell
        }
    }

    var nextKind by remember { mutableStateOf(generateKind()) }

    fun switchLane(lane: Int, towardVault: Boolean) {
        if (lockedTicks[lane] > 0 || routes[lane] == towardVault) return
        routes[lane] = towardVault
        showHint = false
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        playSound(context, store, "Route_Switch_asset.mp3")
    }

    fun updateStormCombo(correct: Boolean) {
        if (stormTicks > 0) return
        if (correct) {
            stormCharge++
            if (stormCharge >= 7) {
                stormCharge = 0
                stormTicks = 360
                lockedTicks.indices.forEach { lockedTicks[it] = 0 }
                eventText = "STORM COMBO — TRIPLE SCORE!"
                eventTicks = 130
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                playSound(context, store, "R_Activated_asset.mp3")
                logGameEvent(
                    context,
                    "storm_combo_activated",
                    mapOf("difficulty" to difficulty.title, "wave" to ticks / 1434 + 1),
                )
            }
        } else {
            stormCharge = max(0, stormCharge - 2)
        }
    }

    fun resolve(item: FlowItem) {
        val toVault = item.committedToVault ?: routes[item.lane]
        val dangerous = item.kind == FlowKind.Rotten || item.kind == FlowKind.DarkBell
        routeEcho += EchoDecision(
            lane = item.lane,
            toVault = toVault,
            correct = if (dangerous) !toVault else toVault,
        )
        while (routeEcho.size > 16) routeEcho.removeAt(0)
        if (dangerous) {
            if (item.kind == FlowKind.DarkBell) {
                lockedTicks[item.lane] = 210
                eventText = "DARK BELL — LANE ${item.lane + 1} LOCKED"
                eventTicks = 110
                playSound(context, store, "Bell_Trigger_asset.mp3")
            }
            if (toVault) {
                streak = 0
                if (shieldTicks <= 0) {
                    health -= if (item.kind == FlowKind.DarkBell) 18 else 12
                    vaultPulseTicks = 28
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    eventText = "VAULT HIT!"
                    eventTicks = 70
                }
            } else {
                score += if (stormTicks > 0) 60 else 20
                streak++
                eventText =
                    if (stormTicks > 0) "STORM DISPOSAL  +60" else "CLEAN DISPOSAL  +20"
                eventTicks = 70
            }
            updateStormCombo(!toVault)
            return
        }
        if (!toVault) {
            streak = 0
            updateStormCombo(false)
            return
        }
        when (item.kind) {
            FlowKind.Fruit -> {
                collected++
                streak++
                val moodMultiplier =
                    if (gardenMood == GardenMood.GoldenMorning) 1.1f else 1f
                score += (
                    (10 + min(streak, 10)) *
                        (if (boostTicks > 0) 2 else 1) *
                        (if (stormTicks > 0) 3 else 1) *
                        moodMultiplier
                    ).toInt()
                if (streak >= 5 && streak % 5 == 0) {
                    eventText = "VELVET COMBO  ×$streak"
                    eventTicks = 80
                }
                playSound(context, store, "Fruit_Collected_asset.mp3")
            }
            FlowKind.Berry -> {
                collected++
                streak++
                score += (14 + min(streak, 10)) *
                    (if (boostTicks > 0) 2 else 1) *
                    (if (stormTicks > 0) 3 else 1)
                playSound(context, store, "Berry_Collected_asset.mp3")
            }
            FlowKind.Seven -> {
                boostTicks = 240 + store.specialLevel * 18
                score += 35
                eventText = "LUCKY 7 — DOUBLE VALUE"
                eventTicks = 100
                playSound(context, store, "Number_7_Activated_asset.mp3")
            }
            FlowKind.Star -> {
                shieldTicks = 240 + store.specialLevel * 18 +
                    if (gardenMood == GardenMood.VelvetMist) 100 else 0
                eventText = "STAR SHIELD ACTIVATED"
                eventTicks = 100
                playSound(context, store, "Star_Activated_asset.mp3")
            }
            FlowKind.Reverse -> {
                routes.indices.forEach {
                    if (lockedTicks[it] == 0) routes[it] = !routes[it]
                }
                eventText = "ROUTES REVERSED"
                eventTicks = 85
                playSound(context, store, "R_Activated_asset.mp3")
            }
            FlowKind.Bell -> {
                val neighbour = (item.lane + 1) % routes.size
                if (lockedTicks[neighbour] == 0) {
                    routes[neighbour] = !routes[neighbour]
                }
                score += 20
                playSound(context, store, "Bell_Trigger_asset.mp3")
            }
            FlowKind.Rotten, FlowKind.DarkBell -> Unit
        }
        vaultPulseTicks = 16
        updateStormCombo(true)
    }

    fun finish(victory: Boolean) {
        if (finished != null) return
        paused = true
        reward = (score / 25 + if (victory) 25 else 8) * difficulty.rewardMultiplier
        store.finishRun(score, collected, reward)
        logGameEvent(
            context,
            "run_finished",
            mapOf(
                "result" to if (victory) "victory" else "defeat",
                "score" to score,
                "collected" to collected,
                "difficulty" to difficulty.title,
            ),
        )
        playSound(
            context,
            store,
            if (victory) "Victory_asset.mp3" else "Defeat_asset.mp3",
        )
        finished = victory
    }

    fun reset() {
        items.clear()
        routes.clear()
        routes.addAll(listOf(true, false, true, false))
        lockedTicks.indices.forEach { lockedTicks[it] = 0 }
        routeEcho.clear()
        ticks = 0
        score = 0
        health = 100 + (store.vaultLevel - 1) * 5
        collected = 0
        streak = 0
        shieldTicks = 0
        boostTicks = 0
        stormCharge = 0
        stormTicks = 0
        eventText = ""
        eventTicks = 0
        showHint = true
        vaultPulseTicks = 0
        nextKind = generateKind()
        paused = false
        finished = null
        showResults = false
        reward = 0
        runId++
    }

    LaunchedEffect(runId) {
        while (finished == null) {
            delay(16)
            if (paused) continue
            ticks++
            val spawnRate = max(25, 70 - ticks / 110)
            if (ticks % spawnRate == 0) {
                val kind = nextKind
                nextKind = generateKind()
                items += FlowItem(
                    id = System.nanoTime(),
                    lane = Random.nextInt(4),
                    kind = kind,
                    spriteVariant = Random.nextInt(
                        when (kind) {
                            FlowKind.Seven, FlowKind.Star, FlowKind.Reverse -> 2
                            FlowKind.DarkBell -> 3
                            else -> 4
                        },
                    ),
                )
            }
            val completed = mutableListOf<FlowItem>()
            items.forEach { item ->
                item.progress += difficulty.speed + min(0.0045f, ticks / 900000f)
                if (item.progress >= 0.52f && item.committedToVault == null) {
                    item.committedToVault = routes[item.lane]
                }
                if (item.progress >= 1f) completed += item
            }
            completed.forEach {
                items.remove(it)
                resolve(it)
            }
            if (shieldTicks > 0) shieldTicks--
            if (boostTicks > 0) boostTicks--
            if (stormTicks > 0) stormTicks--
            if (eventTicks > 0) eventTicks--
            if (vaultPulseTicks > 0) vaultPulseTicks--
            lockedTicks.indices.forEach {
                if (lockedTicks[it] > 0) lockedTicks[it]--
            }
            if (health <= 0) finish(false)
            if (ticks >= 4300 || score >= 1200) finish(true)
        }
    }

    LaunchedEffect(finished) {
        if (finished != null) {
            showResults = false
            delay(4000)
            showResults = true
        }
    }

    LaunchedEffect(runId) {
        delay(6500)
        showHint = false
    }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize()) {
            GameHud(
                health = health,
                maxHealth = 100 + (store.vaultLevel - 1) * 5,
                score = score,
                ticks = ticks,
                streak = streak,
                nextKind = nextKind,
                shield = shieldTicks > 0,
                boost = boostTicks > 0,
                stormCharge = stormCharge,
                stormActive = stormTicks > 0,
                mood = gardenMood,
                pause = { paused = true },
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        var startY = 0f
                        var dragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startY = it.y
                                dragX = 0f
                            },
                            onHorizontalDrag = { _, amount -> dragX += amount },
                            onDragEnd = {
                                val lane = (startY / size.height * 4).toInt().coerceIn(0, 3)
                                switchLane(lane, dragX > 0f)
                            },
                        )
                    },
            ) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val laneStartX = with(density) { 92.dp.toPx() }
                val vaultCenter = remember(widthPx, heightPx) {
                    Offset(widthPx / 2f, heightPx / 2f)
                }
                val safeZoneCenter = with(density) {
                    Offset(widthPx - 64.dp.toPx(), heightPx - 64.dp.toPx())
                }

                AssetImage(
                    "Fantasy_Garden_Background_asset.webp",
                    Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alpha = 0.88f,
                )
                Box(Modifier.fillMaxSize().background(gardenMood.tint))
                if (stormTicks > 0) {
                    Canvas(Modifier.fillMaxSize()) {
                        repeat(5) { index ->
                            val x = size.width * (index + 1) / 6f
                            val bolt = Path().apply {
                                moveTo(x, 0f)
                                lineTo(x - 20f, size.height * 0.32f)
                                lineTo(x + 12f, size.height * 0.52f)
                                lineTo(x - 8f, size.height)
                            }
                            drawPath(
                                path = bolt,
                                color = Color(0xFF7EE8FF).copy(alpha = 0.2f),
                                style = Stroke(width = 5f),
                            )
                        }
                    }
                }
                RouteCanvas(routes, lockedTicks, laneStartX, vaultCenter, safeZoneCenter)
                SpriteAsset(
                    "Decorative_Bush_Set_asset.webp",
                    index = 1,
                    modifier = Modifier.align(Alignment.TopEnd).size(130.dp),
                    alpha = 0.92f,
                )
                SpriteAsset(
                    "Decorative_Stone_Set_asset.webp",
                    index = 2,
                    modifier = Modifier.align(Alignment.BottomStart).size(110.dp),
                    alpha = 0.9f,
                )
                CroppedAsset(
                    "Velvet_Vault_asset.webp",
                    left = 0.14f,
                    top = 0f,
                    right = 0.86f,
                    bottom = 1f,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(min(maxHeight.value * 0.52f, 215f).dp)
                        .graphicsLayer {
                            val pulse = if (vaultPulseTicks > 0) {
                                1f + (vaultPulseTicks % 8) * 0.008f
                            } else {
                                1f
                            }
                            scaleX = pulse
                            scaleY = pulse
                            alpha = if (health < 30 && vaultPulseTicks > 0) 0.72f else 1f
                        },
                )
                CroppedAsset(
                    "Safe_Disposal_Zone_asset.webp",
                    left = 0.27f,
                    top = 0f,
                    right = 0.73f,
                    bottom = 1f,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(112.dp),
                )

                routes.indices.forEach { lane ->
                    Box(
                        modifier = Modifier
                            .offset(x = 10.dp, y = maxHeight * ((lane + 0.5f) / 4f) - 18.dp)
                            .size(78.dp, 46.dp)
                            .clickable(enabled = lockedTicks[lane] == 0) {
                                switchLane(lane, !routes[lane])
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        GridSpriteAsset(
                            name = "Route_Switch_Set_asset.webp",
                            column = if (routes[lane]) 0 else 1,
                            row = if (lockedTicks[lane] > 0) 1 else 0,
                            columns = 2,
                            rows = 2,
                            modifier = Modifier.fillMaxSize(),
                            alpha = if (lockedTicks[lane] > 0) 0.58f else 1f,
                        )
                        Text(
                            if (lockedTicks[lane] > 0) {
                                "LOCK"
                            } else if (routes[lane]) {
                                "VAULT"
                            } else {
                                "SAFE"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                        )
                    }
                }

                items.forEach { item ->
                    val laneY = heightPx * (item.lane + 0.5f) / 4f
                    val towardVault = item.committedToVault ?: routes[item.lane]
                    val target = if (towardVault) vaultCenter else safeZoneCenter
                    val pos = laneBezierPoint(
                        startX = laneStartX,
                        laneY = laneY,
                        width = widthPx,
                        target = target,
                        t = item.progress.coerceIn(0f, 1f),
                    )
                    FlowIcon(
                        kind = item.kind,
                        variant = item.spriteVariant,
                        progress = item.progress,
                        modifier = Modifier.offset {
                            IntOffset((pos.x - 27f).toInt(), (pos.y - 27f).toInt())
                        },
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showHint,
                    modifier = Modifier.align(Alignment.BottomStart).padding(92.dp, 8.dp),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        "SWIPE RIGHT → VAULT   •   LEFT → SAFE ZONE",
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.88f))
                            .border(1.dp, Gold, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        color = Burgundy,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        if (paused && finished == null) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("RUN PAUSED", textAlign = TextAlign.Center) },
                text = { Text("The garden flows are waiting for you.") },
                confirmButton = {
                    Button(onClick = { paused = false }) { Text("RESUME") }
                },
                dismissButton = {
                    Button(onClick = quit) { Text("QUIT RUN") }
                },
                containerColor = Color.White,
            )
        }

        AnimatedVisibility(
            visible = eventTicks > 0 && finished == null,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 58.dp),
            enter = fadeIn() + scaleIn(initialScale = 0.82f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            Text(
                eventText,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Burgundy.copy(alpha = 0.94f))
                    .border(2.dp, Gold, RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
            )
        }

        finished?.let { victory ->
            if (showResults) {
                ResultOverlay(
                    victory = victory,
                    score = score,
                    collected = collected,
                    reward = reward,
                    accuracy = if (routeEcho.isEmpty()) {
                        0
                    } else {
                        routeEcho.count { it.correct } * 100 / routeEcho.size
                    },
                    difficulty = difficulty,
                    home = quit,
                    replay = { reset() },
                )
            } else {
                EchoRoutesOverlay(
                    decisions = routeEcho,
                    score = score,
                )
            }
        }
    }
}

@Composable
private fun GameHud(
    health: Int,
    maxHealth: Int,
    score: Int,
    ticks: Int,
    streak: Int,
    nextKind: FlowKind,
    shield: Boolean,
    boost: Boolean,
    stormCharge: Int,
    stormActive: Boolean,
    mood: GardenMood,
    pause: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .background(Color.White)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFFDF9F0), Color.White, mood.sparkle.copy(alpha = 0.45f)),
                ),
            )
            .border(1.5.dp, Gold.copy(alpha = 0.86f), RoundedCornerShape(22.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = pause, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Pause, "Pause", tint = Burgundy)
            }
            HudMetric(
                icon = Icons.Rounded.Favorite,
                value = "$health",
                color = Raspberry,
                progress = health.toFloat() / maxHealth.coerceAtLeast(1),
            )
            Spacer(Modifier.width(6.dp))
            HudMetric(Icons.Rounded.Star, "$score", Gold)
            Spacer(Modifier.width(8.dp))
            Column(
                modifier = Modifier.width(92.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (stormActive) "⚡ STORM ×3" else "STORM $stormCharge/7",
                    color = if (stormActive) Color(0xFF168EB9) else Burgundy,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(7) { index ->
                        Box(
                            Modifier
                                .size(8.dp, 5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (stormActive || index < stormCharge) {
                                        Color(0xFF4CC9FF)
                                    } else {
                                        Color(0xFFD7D0C6)
                                    },
                                ),
                        )
                    }
                }
            }
            if (streak >= 3) {
                Spacer(Modifier.width(7.dp))
                Text(
                    "×$streak",
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Raspberry.copy(alpha = 0.12f))
                        .border(1.dp, Raspberry, RoundedCornerShape(12.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    color = Raspberry,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            if (boost) StatusBadge("7×2", Gold)
            if (shield) StatusBadge("SHIELD", Color(0xFF3199DD))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NEXT", color = Burgundy, fontWeight = FontWeight.Black, fontSize = 8.sp)
                FlowPreview(nextKind)
            }
            Spacer(Modifier.width(7.dp))
            Column(
                modifier = Modifier.width(88.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    "WAVE ${min(3, ticks / 1434 + 1)}/3",
                    color = Burgundy,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                )
                LinearProgressIndicator(
                    progress = { ticks.coerceAtMost(4300) / 4300f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = Burgundy,
                    trackColor = Color(0xFFE4D9C8),
                )
                Text(
                    mood.title.substringBefore(' '),
                    color = Burgundy.copy(alpha = 0.7f),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HudMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    color: Color,
    progress: Float? = null,
) {
    Column(
        modifier = Modifier
            .width(67.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(15.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(3.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 11.sp)
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                color = color,
                trackColor = Color.White.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun StatusBadge(label: String, color: Color) {
    Text(
        label,
        modifier = Modifier
            .padding(end = 5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color, RoundedCornerShape(10.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        color = Burgundy,
        fontWeight = FontWeight.Black,
        fontSize = 8.sp,
    )
}

/**
 * Evaluates the same cubic Bezier curve drawn by [RouteCanvas] for a lane, so flow
 * items visually travel exactly along the rendered garden path instead of cutting
 * across it.
 */
private fun laneBezierPoint(
    startX: Float,
    laneY: Float,
    width: Float,
    target: Offset,
    t: Float,
): Offset {
    val p0 = Offset(startX, laneY)
    val p1 = Offset(width * 0.28f, laneY)
    val p2 = Offset(width * 0.38f, target.y)
    val p3 = target
    val u = 1f - t
    val uu = u * u
    val uuu = uu * u
    val tt = t * t
    val ttt = tt * t
    val x = uuu * p0.x + 3 * uu * t * p1.x + 3 * u * tt * p2.x + ttt * p3.x
    val y = uuu * p0.y + 3 * uu * t * p1.y + 3 * u * tt * p2.y + ttt * p3.y
    return Offset(x, y)
}

@Composable
private fun RouteCanvas(
    routes: List<Boolean>,
    lockedTicks: List<Int>,
    laneStartX: Float,
    vaultCenter: Offset,
    safeZoneCenter: Offset,
) {
    Canvas(Modifier.fillMaxSize()) {
        routes.indices.forEach { lane ->
            val laneY = size.height * (lane + 0.5f) / 4f
            val target = if (routes[lane]) vaultCenter else safeZoneCenter
            val path = Path().apply {
                moveTo(laneStartX, laneY)
                cubicTo(
                    size.width * 0.28f,
                    laneY,
                    size.width * 0.38f,
                    target.y,
                    target.x,
                    target.y,
                )
            }
            drawPath(
                path,
                color = Color(0x66000000),
                style = Stroke(width = 34f, cap = StrokeCap.Round),
            )
            drawPath(
                path,
                color = if (lockedTicks[lane] > 0) Color(0xFF2B2135) else Color(0xFFA66C26),
                style = Stroke(width = 28f, cap = StrokeCap.Round),
            )
            drawPath(
                path,
                color = if (lockedTicks[lane] > 0) Color(0xFF4A4059) else Color(0xFFD7BD8D),
                style = Stroke(width = 20f, cap = StrokeCap.Round),
            )
            drawPath(
                path,
                color = if (lockedTicks[lane] > 0) Color(0xFF8B789C) else Color(0xFFFFE8A8),
                style = Stroke(
                    width = 3f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f)),
                ),
            )
            val decisionPoint = laneBezierPoint(
                startX = laneStartX,
                laneY = laneY,
                width = size.width,
                target = target,
                t = 0.52f,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = 9f,
                center = decisionPoint,
            )
            drawCircle(
                color = if (routes[lane]) GardenGreen else Raspberry,
                radius = 6f,
                center = decisionPoint,
            )
        }
    }
}

@Composable
private fun FlowPreview(kind: FlowKind) {
    val (asset, count) = when (kind) {
        FlowKind.Fruit -> "Fruit_Set_1_asset.webp" to 4
        FlowKind.Berry -> "Berry_Set_1_asset.webp" to 4
        FlowKind.Rotten -> "Rotten_Fruit_Set_asset.webp" to 4
        FlowKind.Seven -> "Number_7_Set_asset.webp" to 2
        FlowKind.Star -> "Star_Set_asset.webp" to 2
        FlowKind.Reverse -> "R_Symbol_Set_asset.webp" to 2
        FlowKind.Bell -> "Magical_Bell_Set_asset.webp" to 4
        FlowKind.DarkBell -> "Dark_Bell_Set_asset.webp" to 3
    }
    SpriteAsset(
        name = asset,
        index = 0,
        count = count,
        modifier = Modifier.size(36.dp),
    )
}

@Composable
private fun FlowIcon(
    kind: FlowKind,
    variant: Int,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val (asset, count) = when (kind) {
        FlowKind.Fruit -> "Fruit_Set_1_asset.webp" to 4
        FlowKind.Berry -> "Berry_Set_1_asset.webp" to 4
        FlowKind.Rotten -> "Rotten_Fruit_Set_asset.webp" to 4
        FlowKind.Seven -> "Number_7_Set_asset.webp" to 2
        FlowKind.Star -> "Star_Set_asset.webp" to 2
        FlowKind.Reverse -> "R_Symbol_Set_asset.webp" to 2
        FlowKind.Bell -> "Magical_Bell_Set_asset.webp" to 4
        FlowKind.DarkBell -> "Dark_Bell_Set_asset.webp" to 3
    }
    val glow = when (kind) {
        FlowKind.Rotten, FlowKind.DarkBell -> Color(0xFF4A164F)
        FlowKind.Star -> Color(0xFF72D8FF)
        FlowKind.Seven, FlowKind.Bell -> Gold
        FlowKind.Reverse -> Raspberry
        else -> Color.White
    }
    val entranceScale = (progress * 8f).coerceIn(0.2f, 1f)
    Box(
        modifier = modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = entranceScale
                scaleY = entranceScale
                alpha = (progress * 10f).coerceIn(0.35f, 1f)
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.78f))
            .border(3.dp, glow, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        SpriteAsset(
            name = asset,
            index = variant,
            count = count,
            modifier = Modifier.fillMaxSize().padding(1.dp),
        )
    }
}

@Composable
private fun EchoRoutesOverlay(
    decisions: List<EchoDecision>,
    score: Int,
) {
    val safeMoves = decisions.count { it.correct }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6120918)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.82f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "ECHO ROUTES",
                color = Gold,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                "Your final flow decisions",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Burgundy.copy(alpha = 0.48f))
                    .border(2.dp, Gold, RoundedCornerShape(24.dp)),
            ) {
                decisions.forEachIndexed { index, decision ->
                    val laneY = size.height * (decision.lane + 0.5f) / 4f
                    val start = Offset(28f, laneY)
                    val target = if (decision.toVault) {
                        Offset(size.width * 0.55f, size.height / 2f)
                    } else {
                        Offset(size.width - 34f, size.height - 28f)
                    }
                    val alpha = 0.2f + 0.75f * (index + 1f) / decisions.size.coerceAtLeast(1)
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        cubicTo(
                            size.width * 0.25f,
                            laneY,
                            size.width * 0.38f,
                            target.y,
                            target.x,
                            target.y,
                        )
                    }
                    drawPath(
                        path = path,
                        color = if (decision.correct) {
                            Color(0xFF79F2A0).copy(alpha = alpha)
                        } else {
                            Color(0xFFFF627F).copy(alpha = alpha)
                        },
                        style = Stroke(width = if (index == decisions.lastIndex) 8f else 4f),
                    )
                    drawCircle(
                        color = if (decision.correct) Color(0xFF79F2A0) else Color(0xFFFF627F),
                        radius = 5f,
                        center = target,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "$safeMoves/${decisions.size} SAFE DECISIONS  •  SCORE $score",
                color = Color.White,
                fontWeight = FontWeight.Black,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("● CORRECT", color = Color(0xFF79F2A0), fontSize = 10.sp)
                Text("● MISTAKE", color = Color(0xFFFF627F), fontSize = 10.sp)
                Text(
                    "ACCURACY ${
                        if (decisions.isEmpty()) 0 else safeMoves * 100 / decisions.size
                    }%",
                    color = Gold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Text(
                "Results in 4 seconds…",
                color = Gold.copy(alpha = 0.85f),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun ResultOverlay(
    victory: Boolean,
    score: Int,
    collected: Int,
    reward: Int,
    accuracy: Int,
    difficulty: Difficulty,
    home: () -> Unit,
    replay: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .border(2.dp, Gold, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Cream),
            elevation = CardDefaults.cardElevation(12.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    if (victory) Icons.Rounded.EmojiEvents else Icons.Rounded.Favorite,
                    null,
                    modifier = Modifier.size(48.dp),
                    tint = if (victory) Gold else Raspberry,
                )
                Text(
                    if (victory) "VAULT SECURED!" else "VAULT OVERWHELMED",
                    color = Burgundy,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                )
                Text("${difficulty.title} RUN RESULTS")
                Spacer(Modifier.height(13.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ResultValue("SCORE", score.toString())
                    ResultValue("COLLECTED", collected.toString())
                    ResultValue("SHARDS", "+$reward")
                    ResultValue("ACCURACY", "$accuracy%")
                }
                Spacer(Modifier.height(17.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VelvetButton("MAIN MENU", home, secondary = true)
                    VelvetButton("PLAY AGAIN", replay)
                }
            }
        }
    }
}

@Composable
private fun ResultValue(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Burgundy, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
