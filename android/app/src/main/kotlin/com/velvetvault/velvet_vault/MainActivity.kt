package com.velvetvault.velvetvaultgame

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

val Burgundy = Color(0xFF6D1233)
val Raspberry = Color(0xFFC6255C)
val Gold = Color(0xFFF2B633)
val Cream = Color(0xFFFFF8E8)
val GardenGreen = Color(0xFF2E7D50)

enum class GardenMood(
    val title: String,
    val subtitle: String,
    val tint: Color,
    val sparkle: Color,
) {
    GoldenMorning(
        "GOLDEN MORNING",
        "Fruit is worth +10% today",
        Color(0x33FFD36A),
        Color(0xFFFFE39B),
    ),
    BerryTwilight(
        "BERRY TWILIGHT",
        "Berries appear more often",
        Color(0x334E174F),
        Color(0xFFFF82C8),
    ),
    VelvetMist(
        "VELVET MIST",
        "Star shields last longer",
        Color(0x335A77A8),
        Color(0xFFBFE8FF),
    ),
}

fun gardenMoodOfTheDay(): GardenMood =
    GardenMood.entries[LocalDate.now().dayOfYear % GardenMood.entries.size]

private object AssetBitmapCache {
    private val bitmaps = ConcurrentHashMap<String, Bitmap>()

    fun load(context: Context, name: String): Bitmap? = bitmaps[name] ?: runCatching {
        context.assets.open(name).use(BitmapFactory::decodeStream)
    }.getOrNull()?.also { bitmaps[name] = it }
}

fun spriteCountForAsset(name: String): Int = when {
    name.contains("Number_7") || name.contains("Star_Set") || name.contains("R_Symbol") -> 2
    name.contains("Dark_Bell") -> 3
    name.contains("_Set_") || name.contains("Bell_Set") || name.contains("Rotten_Fruit") -> 4
    else -> 1
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()
        setContent {
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme.copy(
                    primary = Burgundy,
                    secondary = Gold,
                    background = Color.White,
                    surface = Color.White,
                ),
            ) {
                VelvetVaultApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

enum class AppScreen {
    Loading,
    MainMenu,
    RunSelection,
    Difficulty,
    Game,
    Upgrades,
    VaultUpgrades,
    SpecialUpgrades,
    Collection,
    FruitCollection,
    BerryBellCollection,
    Progress,
    DailyQuests,
    Settings,
    PrivacyPolicy,
    Support,
}

enum class Difficulty(
    val title: String,
    val description: String,
    val speed: Float,
    val rewardMultiplier: Int,
) {
    Standard("STANDARD", "Relaxed speed • Few hazards", 0.0058f, 1),
    Boosted("BOOSTED", "Faster flows • Dark bells", 0.0075f, 2),
    Extreme("EXTREME", "Maximum risk • Best rewards", 0.0092f, 3),
}

class PlayerStore(context: Context) {
    private val prefs = context.getSharedPreferences("velvet_progress", Context.MODE_PRIVATE)
    var shards by mutableIntStateOf(prefs.getInt("shards", 180))
    var bestScore by mutableIntStateOf(prefs.getInt("best_score", 0))
    var runs by mutableIntStateOf(prefs.getInt("runs", 0))
    var fruitCollected by mutableIntStateOf(prefs.getInt("fruit", 0))
    var vaultLevel by mutableIntStateOf(prefs.getInt("vault_level", 1))
    var specialLevel by mutableIntStateOf(prefs.getInt("special_level", 1))
    var soundEnabled by mutableStateOf(prefs.getBoolean("sound", true))
    var musicEnabled by mutableStateOf(prefs.getBoolean("music", true))

    fun finishRun(score: Int, fruit: Int, reward: Int) {
        runs++
        bestScore = maxOf(bestScore, score)
        fruitCollected += fruit
        shards += reward
        save()
    }

    fun upgrade(vault: Boolean): Boolean {
        val level = if (vault) vaultLevel else specialLevel
        val cost = level * 75
        if (shards < cost) return false
        shards -= cost
        if (vault) vaultLevel++ else specialLevel++
        save()
        return true
    }

    fun save() {
        prefs.edit()
            .putInt("shards", shards)
            .putInt("best_score", bestScore)
            .putInt("runs", runs)
            .putInt("fruit", fruitCollected)
            .putInt("vault_level", vaultLevel)
            .putInt("special_level", specialLevel)
            .putBoolean("sound", soundEnabled)
            .putBoolean("music", musicEnabled)
            .apply()
    }
}

@Composable
fun VelvetVaultApp() {
    val context = LocalContext.current
    val store = remember { PlayerStore(context) }
    var screen by remember { mutableStateOf(AppScreen.Loading) }
    var difficulty by remember { mutableStateOf(Difficulty.Standard) }

    when (screen) {
        AppScreen.Loading -> LoadingScreen {
            (context as? Activity)?.requestedOrientation =
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            screen = AppScreen.MainMenu
        }
        AppScreen.MainMenu -> MainMenuScreen(
            store = store,
            navigate = { screen = it },
        )
        AppScreen.RunSelection -> RunSelectionScreen(
            store = store,
            back = { screen = AppScreen.MainMenu },
            choose = { screen = AppScreen.Difficulty },
        )
        AppScreen.Difficulty -> DifficultyScreen(
            store = store,
            back = { screen = AppScreen.RunSelection },
            choose = {
                difficulty = it
                screen = AppScreen.Game
            },
        )
        AppScreen.Game -> GameScreen(
            difficulty = difficulty,
            store = store,
            quit = { screen = AppScreen.MainMenu },
        )
        AppScreen.Upgrades -> UpgradeHubScreen(
            store = store,
            back = { screen = AppScreen.MainMenu },
            navigate = { screen = it },
        )
        AppScreen.VaultUpgrades -> UpgradeScreen(
            store = store,
            vault = true,
            back = { screen = AppScreen.Upgrades },
        )
        AppScreen.SpecialUpgrades -> UpgradeScreen(
            store = store,
            vault = false,
            back = { screen = AppScreen.Upgrades },
        )
        AppScreen.Collection -> CollectionHubScreen(
            store = store,
            back = { screen = AppScreen.MainMenu },
            navigate = { screen = it },
        )
        AppScreen.FruitCollection -> CollectionScreen(
            store = store,
            fruit = true,
            back = { screen = AppScreen.Collection },
        )
        AppScreen.BerryBellCollection -> CollectionScreen(
            store = store,
            fruit = false,
            back = { screen = AppScreen.Collection },
        )
        AppScreen.Progress -> ProgressScreen(
            store = store,
            back = { screen = AppScreen.MainMenu },
        )
        AppScreen.DailyQuests -> DailyQuestsScreen(
            store = store,
            back = { screen = AppScreen.MainMenu },
        )
        AppScreen.Settings -> SettingsScreen(
            store = store,
            back = { screen = AppScreen.MainMenu },
            navigate = { screen = it },
        )
        AppScreen.PrivacyPolicy -> WebViewScreen(
            title = "PRIVACY POLICY",
            url = "https://velvetvaullt.site/privacy-policy.html",
            back = { screen = AppScreen.Settings },
        )
        AppScreen.Support -> WebViewScreen(
            title = "SUPPORT",
            url = "https://velvetvaullt.site/support.html",
            back = { screen = AppScreen.Settings },
        )
    }
}

@Composable
private fun LoadingScreen(onFinished: () -> Unit) {
    val configuration = LocalConfiguration.current
    val portrait = configuration.screenHeightDp > configuration.screenWidthDp
    var progress by remember { mutableStateOf(0f) }
    var dots by remember { mutableIntStateOf(1) }

    LaunchedEffect(Unit) {
        repeat(100) {
            delay(24)
            progress = (it + 1) / 100f
            dots = 1 + (it / 10) % 3
        }
        onFinished()
    }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        AssetImage(
            name = if (portrait) {
                "Vertical_Loading_Screen.webp"
            } else {
                "Horizontal_Loading_Screen.webp"
            },
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (portrait) 0.78f else 0.46f)
                .padding(bottom = if (portrait) 54.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Loading${".".repeat(dots)}",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(13.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = Gold,
                trackColor = Color.White.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun GardenScreen(
    title: String?,
    shards: Int?,
    back: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val mood = remember { gardenMoodOfTheDay() }
    Scaffold(
        containerColor = Color.White,
        topBar = {
            if (title != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(7.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.White, Cream, mood.sparkle.copy(alpha = 0.72f)),
                                ),
                            )
                            .border(1.5.dp, Gold.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (back != null) {
                            IconButton(onClick = back) {
                                Icon(Icons.Rounded.ArrowBack, "Back", tint = Burgundy)
                            }
                        } else {
                            Spacer(Modifier.width(48.dp))
                        }
                        Text(
                            text = title,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = Burgundy,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                        )
                        if (shards != null) {
                            ShardBadge(shards)
                        } else {
                            Spacer(Modifier.width(48.dp))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White),
        ) {
            AssetImage(
                name = "Fantasy_Garden_Background_asset.webp",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.82f,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.34f),
                                Cream.copy(alpha = 0.58f),
                                Color.White.copy(alpha = 0.42f),
                            ),
                        ),
                    ),
            )
            Box(Modifier.fillMaxSize().background(mood.tint))
            Canvas(Modifier.fillMaxSize()) {
                repeat(18) { index ->
                    val x = ((index * 97) % 1000) / 1000f * size.width
                    val y = ((index * 173 + 71) % 1000) / 1000f * size.height
                    drawCircle(
                        color = mood.sparkle.copy(alpha = 0.24f),
                        radius = 2f + (index % 3),
                        center = androidx.compose.ui.geometry.Offset(x, y),
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun AssetImage(
    name: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
) {
    val context = LocalContext.current
    val bitmap = remember(name) { AssetBitmapCache.load(context, name)?.asImageBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
            alpha = alpha,
        )
    } else {
        Box(modifier.background(Cream))
    }
}

@Composable
fun SpriteAsset(
    name: String,
    index: Int = 0,
    count: Int = spriteCountForAsset(name),
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
) {
    val context = LocalContext.current
    val sprite = remember(name, index, count) {
        AssetBitmapCache.load(context, name)?.let { source ->
            val safeCount = count.coerceAtLeast(1)
            val width = source.width / safeCount
            val safeIndex = index.coerceIn(0, safeCount - 1)
            Bitmap.createBitmap(source, safeIndex * width, 0, width, source.height)
                .asImageBitmap()
        }
    }
    if (sprite != null) {
        Image(
            bitmap = sprite,
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
            alpha = alpha,
        )
    }
}

@Composable
fun GridSpriteAsset(
    name: String,
    column: Int,
    row: Int,
    columns: Int,
    rows: Int,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    val context = LocalContext.current
    val sprite = remember(name, column, row, columns, rows) {
        AssetBitmapCache.load(context, name)?.let { source ->
            val cellWidth = source.width / columns
            val cellHeight = source.height / rows
            Bitmap.createBitmap(
                source,
                column.coerceIn(0, columns - 1) * cellWidth,
                row.coerceIn(0, rows - 1) * cellHeight,
                cellWidth,
                cellHeight,
            ).asImageBitmap()
        }
    }
    if (sprite != null) {
        Image(
            bitmap = sprite,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit,
            alpha = alpha,
        )
    }
}

@Composable
fun CroppedAsset(
    name: String,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cropped = remember(name, left, top, right, bottom) {
        AssetBitmapCache.load(context, name)?.let { source ->
            val x = (source.width * left).toInt()
            val y = (source.height * top).toInt()
            val width = (source.width * (right - left)).toInt()
            val height = (source.height * (bottom - top)).toInt()
            Bitmap.createBitmap(source, x, y, width, height).asImageBitmap()
        }
    }
    if (cropped != null) {
        Image(
            bitmap = cropped,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
fun ShardBadge(value: Int) {
    Row(
        modifier = Modifier
            .shadow(5.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color.White, Cream, Color(0xFFFFE2A1)),
                ),
            )
            .border(2.dp, Gold, RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Diamond, null, tint = Raspberry, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text("$value", color = Burgundy, fontWeight = FontWeight.Black)
    }
}

@Composable
fun VelvetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondary: Boolean = false,
) {
    Box(
        modifier = modifier
            .width(225.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (secondary) {
                    Brush.horizontalGradient(listOf(Color.White, Cream))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF511027), Burgundy, Raspberry))
                },
            )
            .border(
                2.dp,
                if (secondary) Burgundy else Gold,
                RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.AutoAwesome,
                null,
                modifier = Modifier.size(18.dp),
                tint = if (secondary) Burgundy else Gold,
            )
            Spacer(Modifier.width(7.dp))
            Text(
                label,
                color = if (secondary) Burgundy else Color.White,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
fun AssetCard(
    title: String,
    asset: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .size(250.dp, 205.dp)
            .border(2.dp, Gold.copy(alpha = 0.8f), RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Cream.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpriteAsset(asset, modifier = Modifier.weight(1f).fillMaxWidth())
            Text(
                title,
                color = Burgundy,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

fun playSound(context: Context, store: PlayerStore, fileName: String) {
    if (!store.soundEnabled) return
    runCatching {
        val descriptor = context.assets.openFd(fileName)
        MediaPlayer().apply {
            setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            descriptor.close()
            setOnCompletionListener { player -> player.release() }
            prepare()
            start()
        }
    }
}
