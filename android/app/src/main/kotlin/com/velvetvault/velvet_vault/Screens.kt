package com.velvetvault.velvetvaultgame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MainMenuScreen(store: PlayerStore, navigate: (AppScreen) -> Unit) {
    val mood = remember { gardenMoodOfTheDay() }
    GardenScreen(title = null, shards = store.shards) {
        Row(
            modifier = Modifier.fillMaxSize().padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssetImage(
                name = "Game_Name.webp",
                modifier = Modifier.weight(1f).fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .padding(10.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.94f),
                                Cream.copy(alpha = 0.94f),
                                mood.sparkle.copy(alpha = 0.72f),
                            ),
                        ),
                    )
                    .border(2.dp, Gold, RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    ShardBadge(store.shards)
                    Spacer(Modifier.height(8.dp))
                    Card(
                    colors = CardDefaults.cardColors(
                        containerColor = mood.sparkle.copy(alpha = 0.88f),
                    ),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            mood.title,
                            color = Burgundy,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                        )
                        Text(mood.subtitle, color = Burgundy, fontSize = 10.sp)
                    }
                }
                    Spacer(Modifier.height(12.dp))
                    VelvetButton("PLAY", { navigate(AppScreen.RunSelection) })
                    Spacer(Modifier.height(8.dp))
                    VelvetButton("UPGRADES", { navigate(AppScreen.Upgrades) }, secondary = true)
                    Spacer(Modifier.height(8.dp))
                    VelvetButton("COLLECTION", { navigate(AppScreen.Collection) }, secondary = true)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MenuIcon(Icons.Rounded.CalendarMonth, "Daily Quests") {
                            navigate(AppScreen.DailyQuests)
                        }
                        MenuIcon(Icons.Rounded.BarChart, "Progress") {
                            navigate(AppScreen.Progress)
                        }
                        MenuIcon(Icons.Rounded.Settings, "Settings") {
                            navigate(AppScreen.Settings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Cream)
            .border(1.dp, Gold, CircleShape),
    ) {
        Icon(icon, label, tint = Burgundy)
    }
}

@Composable
fun RunSelectionScreen(store: PlayerStore, back: () -> Unit, choose: () -> Unit) {
    GardenScreen("CHOOSE A RUN", store.shards, back) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RunCard(
                title = "Golden Orchard",
                detail = "Classic connected routes",
                asset = "Golden_Decorative_Portal_asset.webp",
                unlocked = true,
                onClick = choose,
            )
            Spacer(Modifier.width(18.dp))
            RunCard(
                title = "Berry Moon",
                detail = "Unlock at 1,500 best score",
                asset = "Central_Decorative_Platform_asset.webp",
                unlocked = store.bestScore >= 1500,
                onClick = choose,
            )
            Spacer(Modifier.width(18.dp))
            RunCard(
                title = "Royal Garden",
                detail = "Coming soon",
                asset = "Decorative_Bush_Set_asset.webp",
                unlocked = false,
                onClick = {},
            )
        }
    }
}

@Composable
private fun RunCard(
    title: String,
    detail: String,
    asset: String,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = { if (unlocked) onClick() },
        modifier = Modifier.size(205.dp, 225.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(5.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AssetImage(asset, Modifier.weight(1f).fillMaxWidth(), alpha = if (unlocked) 1f else 0.3f)
            Text(title, color = Burgundy, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Text(detail, textAlign = TextAlign.Center, fontSize = 12.sp)
            if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = Color.Gray)
        }
    }
}

@Composable
fun DifficultyScreen(
    store: PlayerStore,
    back: () -> Unit,
    choose: (Difficulty) -> Unit,
) {
    GardenScreen("DIFFICULTY", store.shards, back) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Difficulty.entries.forEach { difficulty ->
                Card(
                    modifier = Modifier.padding(8.dp).size(220.dp, 210.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(5.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(17.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            if (difficulty == Difficulty.Extreme) {
                                Icons.Rounded.Extension
                            } else {
                                Icons.Rounded.Forest
                            },
                            null,
                            modifier = Modifier.size(42.dp),
                            tint = if (difficulty == Difficulty.Extreme) Raspberry else GardenGreen,
                        )
                        Text(difficulty.title, color = Burgundy, fontWeight = FontWeight.Black)
                        Text(difficulty.description, textAlign = TextAlign.Center, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { choose(difficulty) }) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Text("START RUN")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpgradeHubScreen(store: PlayerStore, back: () -> Unit, navigate: (AppScreen) -> Unit) {
    GardenScreen("UPGRADES", store.shards, back) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssetCard("Vault Upgrades", "Velvet_Vault_asset.webp", {
                navigate(AppScreen.VaultUpgrades)
            })
            Spacer(Modifier.width(24.dp))
            AssetCard("Special Items", "Star_Set_asset.webp", {
                navigate(AppScreen.SpecialUpgrades)
            })
        }
    }
}

@Composable
fun UpgradeScreen(store: PlayerStore, vault: Boolean, back: () -> Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    val level = if (vault) store.vaultLevel else store.specialLevel
    val cost = level * 75
    GardenScreen(
        if (vault) "VAULT UPGRADES" else "SPECIAL ITEM UPGRADES",
        store.shards,
        back,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (vault) {
                AssetImage("Velvet_Vault_asset.webp", Modifier.size(300.dp, 220.dp))
            } else {
                SpriteAsset("Number_7_Set_asset.webp", modifier = Modifier.size(220.dp))
            }
            Spacer(Modifier.width(28.dp))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Cream.copy(alpha = 0.96f)),
                elevation = CardDefaults.cardElevation(9.dp),
                modifier = Modifier.border(2.dp, Gold, RoundedCornerShape(24.dp)),
            ) {
                Column(
                    modifier = Modifier.width(360.dp).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("LEVEL $level", color = Burgundy, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(
                        if (vault) {
                            "Increase vault resilience and starting protection."
                        } else {
                            "Extend Number 7 boost and Star shield duration."
                        },
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    VelvetButton("UPGRADE • ◆ $cost", {
                        if (store.upgrade(vault)) refresh++
                    })
                    if (store.shards < cost) {
                        Text("Not enough Velvet Shards", color = Raspberry, fontSize = 12.sp)
                    }
                    if (refresh < 0) Text("")
                }
            }
        }
    }
}

@Composable
fun CollectionHubScreen(store: PlayerStore, back: () -> Unit, navigate: (AppScreen) -> Unit) {
    GardenScreen("COLLECTION", store.shards, back) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssetCard("Fruit Collection", "Fruit_Set_1_asset.webp", {
                navigate(AppScreen.FruitCollection)
            })
            Spacer(Modifier.width(24.dp))
            AssetCard("Berries & Bells", "Berry_Set_1_asset.webp", {
                navigate(AppScreen.BerryBellCollection)
            })
        }
    }
}

@Composable
fun CollectionScreen(store: PlayerStore, fruit: Boolean, back: () -> Unit) {
    val assets = if (fruit) {
        listOf(
            "Fruit_Set_1_asset.webp",
            "Fruit_Set_2_asset.webp",
            "Rotten_Fruit_Set_asset.webp",
        )
    } else {
        listOf(
            "Berry_Set_1_asset.webp",
            "Berry_Set_2_asset.webp",
            "Magical_Bell_Set_asset.webp",
            "Dark_Bell_Set_asset.webp",
        )
    }
    val sprites = assets.flatMap { asset ->
        List(spriteCountForAsset(asset)) { index -> asset to index }
    }
    GardenScreen(if (fruit) "FRUIT COLLECTION" else "BERRIES & BELLS", store.shards, back) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(sprites) { (asset, index) ->
                Card(
                    modifier = Modifier.height(150.dp),
                    colors = CardDefaults.cardColors(containerColor = Cream.copy(alpha = 0.94f)),
                    elevation = CardDefaults.cardElevation(4.dp),
                ) {
                    SpriteAsset(
                        name = asset,
                        index = index,
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressScreen(store: PlayerStore, back: () -> Unit) {
    val values = listOf(
        Triple(Icons.Rounded.EmojiEvents, "BEST SCORE", store.bestScore),
        Triple(Icons.Rounded.Route, "RUNS", store.runs),
        Triple(Icons.Rounded.Inventory2, "FRUIT SAVED", store.fruitCollected),
        Triple(Icons.Rounded.Shield, "VAULT LEVEL", store.vaultLevel),
    )
    GardenScreen("OVERALL PROGRESS", store.shards, back) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            values.forEach { (icon, label, value) ->
                Card(
                    modifier = Modifier
                        .padding(8.dp)
                        .size(180.dp, 140.dp)
                        .border(1.5.dp, Gold, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Cream.copy(alpha = 0.96f)),
                    elevation = CardDefaults.cardElevation(7.dp),
                ) {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(icon, null, tint = Burgundy, modifier = Modifier.size(34.dp))
                        Text("$value", color = Burgundy, fontSize = 25.sp, fontWeight = FontWeight.Black)
                        Text(label, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DailyQuestsScreen(store: PlayerStore, back: () -> Unit) {
    val quests = listOf(
        Triple("Send 30 fruits to Velvet Vault", store.fruitCollected % 30, 30),
        Triple("Complete 3 garden runs", store.runs % 3, 3),
        Triple("Reach a 500 run score", minOf(store.bestScore, 500), 500),
    )
    GardenScreen("DAILY QUESTS", store.shards, back) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 72.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(quests) { (label, value, goal) ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Text("$value/$goal   ◆ ${25 + quests.indexOfFirst { it.first == label } * 10}")
                        }
                        Spacer(Modifier.height(7.dp))
                        LinearProgressIndicator(
                            progress = { value.toFloat() / goal },
                            modifier = Modifier.fillMaxWidth(),
                            color = Burgundy,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    store: PlayerStore,
    back: () -> Unit,
    navigate: (AppScreen) -> Unit,
) {
    GardenScreen("SETTINGS", store.shards, back) {
        Card(
            modifier = Modifier.align(Alignment.Center).width(570.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(5.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                SettingSwitch(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Sound Effects",
                    checked = store.soundEnabled,
                ) {
                    store.soundEnabled = it
                    store.save()
                }
                SettingSwitch(
                    icon = Icons.Rounded.MusicNote,
                    title = "Music",
                    checked = store.musicEnabled,
                ) {
                    store.musicEnabled = it
                    store.save()
                }
                LinkRow(Icons.Rounded.Shield, "Privacy Policy") {
                    navigate(AppScreen.PrivacyPolicy)
                }
                LinkRow(Icons.Rounded.SupportAgent, "Support") {
                    navigate(AppScreen.Support)
                }
                Text(
                    "Velvet Vault • Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                )
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, null, tint = Burgundy) },
        trailingContent = { Switch(checked, onChecked) },
    )
}

@Composable
private fun LinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, null, tint = Burgundy) },
        trailingContent = {
            IconButton(onClick = onClick) {
                Icon(Icons.Rounded.Launch, "Open")
            }
        },
    )
}
