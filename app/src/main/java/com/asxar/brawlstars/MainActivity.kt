
package com.asxar.brawlstars

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Bg = Color(0xFF090A12)
private val Panel = Color(0xFF151725)
private val Accent = Color(0xFFFF416C)
private val Purple = Color(0xFF9667FF)
private val Cyan = Color(0xFF4EDDE2)
private val Muted = Color(0xFF9BA0B5)

private data class Brawler(
    val id: Int,
    val name: String,
    val rarity: String,
    val rarityColor: String,
    val image: String,
    val description: String = ""
)

private data class SkinEntry(
    val id: Int,
    val name: String,
    val character: String,
    val image: String
)

private val fallbackBrawlers = listOf(
    Brawler(16000000, "Shelly", "Common", "#B9EAFF", "https://cdn.brawlify.com/brawlers/borderless/16000000.png"),
    Brawler(16000001, "Colt", "Rare", "#75D56B", "https://cdn.brawlify.com/brawlers/borderless/16000001.png"),
    Brawler(16000002, "Bull", "Rare", "#75D56B", "https://cdn.brawlify.com/brawlers/borderless/16000002.png"),
    Brawler(16000003, "Brock", "Rare", "#75D56B", "https://cdn.brawlify.com/brawlers/borderless/16000003.png"),
    Brawler(16000004, "Rico", "Super Rare", "#4F9BFF", "https://cdn.brawlify.com/brawlers/borderless/16000004.png"),
    Brawler(16000005, "Spike", "Legendary", "#F6C64B", "https://cdn.brawlify.com/brawlers/borderless/16000005.png")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    secondary = Purple,
                    background = Bg,
                    surface = Panel
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = Bg) {
                    AsxarApp(::launchOriginalGame, ::openPlayStore)
                }
            }
        }
    }

    private fun launchOriginalGame() {
        val intent = packageManager.getLaunchIntentForPackage("com.supercell.brawlstars")
        if (intent != null) startActivity(intent) else openPlayStore()
    }

    private fun openPlayStore() {
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=com.supercell.brawlstars")
                )
            )
        } catch (_: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=com.supercell.brawlstars")
                )
            )
        }
    }
}

private suspend fun fetchJson(path: String): JSONObject =
    withContext(Dispatchers.IO) {
        val connection =
            URL("https://api.brawlapi.com$path").openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 15000
        try {
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

private suspend fun loadBrawlers(): List<Brawler> = runCatching {
    val list = fetchJson("/v1/brawlers").getJSONArray("list")
    buildList {
        for (i in 0 until list.length()) {
            val obj = list.getJSONObject(i)
            val rarity = obj.optJSONObject("rarity")
            add(
                Brawler(
                    obj.optInt("id"),
                    obj.optString("name"),
                    rarity?.optString("name") ?: "Brawler",
                    rarity?.optString("color") ?: "#8E75FF",
                    obj.optString("imageUrl2", obj.optString("imageUrl")),
                    obj.optString("description")
                )
            )
        }
    }.filter { it.image.isNotBlank() }.sortedBy { it.name }
}.getOrElse { fallbackBrawlers }

private suspend fun loadSkins(): List<SkinEntry> = runCatching {
    val data = fetchJson("/game/csv_logic/skins")
    buildList {
        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val row = data.optJSONObject(key) ?: continue
            val id = row.optInt("id", 0)
            val name = row.optString("Name", key)
                .replace('_', ' ')
                .replace('-', ' ')
            val character = row.optString(
                "Character",
                row.optString("Brawler", "Brawler")
            )
            if (id > 0) {
                add(
                    SkinEntry(
                        id,
                        name,
                        character,
                        "https://cdn.bsinfox.com/brawlers/skins/$id.webp"
                    )
                )
            }
        }
    }.sortedBy { it.name }
}.getOrDefault(emptyList())

@Composable
private fun AsxarApp(
    onLaunchGame: () -> Unit,
    onOpenStore: () -> Unit
) {
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }
    var page by remember { mutableStateOf("Home") }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(fallbackBrawlers.first()) }
    var selectedSkin by remember { mutableStateOf<SkinEntry?>(null) }
    var favorites by remember { mutableStateOf(setOf<Int>()) }
    var rarity by remember { mutableStateOf("All") }
    var brawlers by remember { mutableStateOf(fallbackBrawlers) }
    var skins by remember { mutableStateOf(emptyList<SkinEntry>()) }
    var dataLoading by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        for (i in 1..100) {
            progress = i / 100f
            delay(13)
        }
        loading = false
        dataLoading = true
        brawlers = loadBrawlers()
        skins = loadSkins()
        dataLoading = false
    }

    if (loading) {
        LoadingScreen(progress)
        return
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Header { menuExpanded = !menuExpanded }

        AnimatedVisibility(menuExpanded) {
            Row(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Home", "Brawlers", "All Skins", "Favorites").forEach {
                    NavigationPill(it, page == it) {
                        page = it
                        menuExpanded = false
                    }
                }
            }
        }

        when (page) {
            "Home" -> HomePage(
                brawlers.size,
                skins.size,
                onLaunchGame,
                onOpenStore,
                { page = "Brawlers" },
                { page = "All Skins" }
            )

            "Skin Preview" -> PreviewPage(
                selected,
                selectedSkin,
                selected.id in favorites
            ) {
                favorites =
                    if (selected.id in favorites) favorites - selected.id
                    else favorites + selected.id
            }

            "All Skins" -> CatalogPage(
                skins.map { it.name to it.image },
                search,
                { search = it },
                dataLoading
            ) { entry ->
                selectedSkin = skins.firstOrNull { it.name == entry.first }
                brawlers.firstOrNull {
                    it.name.equals(selectedSkin?.character, true)
                }?.let { selected = it }
                page = "Skin Preview"
            }

            "Favorites" -> BrawlerGridPage(
                brawlers.filter { it.id in favorites },
                search,
                { search = it },
                rarity,
                { rarity = it },
                dataLoading
            ) {
                selected = it
                selectedSkin = null
                page = "Skin Preview"
            }

            else -> BrawlerGridPage(
                brawlers,
                search,
                { search = it },
                rarity,
                { rarity = it },
                dataLoading
            ) {
                selected = it
                selectedSkin = null
                page = "Skin Preview"
            }
        }

        Footer()
    }
}

@Composable
private fun LoadingScreen(progress: Float) {
    val animated by animateFloatAsState(progress, label = "loading")
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(
                listOf(Bg, Color(0xFF261536), Color(0xFF101A32))
            )
        )
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark(104)
            Spacer(Modifier.height(22.dp))
            Text("ASXAR", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
            Text("BRAWL STARS COMPANION", color = Accent, fontSize = 10.sp)
            Spacer(Modifier.height(38.dp))
            LinearProgressIndicator(
                progress = { animated },
                modifier = Modifier.fillMaxWidth().height(7.dp),
                color = Accent
            )
            Text("${(animated * 100).toInt()}%", color = Muted)
        }
        Text(
            "ASXAR TEAM",
            Modifier.align(Alignment.BottomCenter).padding(26.dp),
            color = Muted
        )
    }
}

@Composable
private fun BrandMark(size: Int) {
    Box(
        Modifier.size(size.dp)
            .clip(RoundedCornerShape((size / 3).dp))
            .background(
                Brush.linearGradient(listOf(Accent, Purple, Color(0xFF4435A5)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "A",
            color = Color.White,
            fontSize = (size * .57).sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun Header(onMenu: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF10121D))
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark(42)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("ASXAR", color = Color.White, fontWeight = FontWeight.Black)
            Text("BRAWL STARS", color = Accent, fontSize = 9.sp)
        }
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.Menu, null, tint = Color.White)
        }
    }
}

@Composable
private fun NavigationPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Text(
        label,
        Modifier.clip(RoundedCornerShape(50))
            .background(if (active) Accent else Panel)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        color = Color.White,
        fontSize = 10.sp
    )
}

@Composable
private fun HomePage(
    brawlerCount: Int,
    skinCount: Int,
    onLaunch: () -> Unit,
    onStore: () -> Unit,
    onBrawlers: () -> Unit,
    onSkins: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(190.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF4A1D4C), Color(0xFF24234D), Color(0xFF172C46))
                    )
                )
        ) {
            Column(Modifier.align(Alignment.CenterStart).padding(21.dp)) {
                Text("YOUR COLLECTION. YOUR STYLE.", color = Cyan, fontSize = 9.sp)
                Text(
                    "BRAWL\nIN STYLE",
                    color = Color.White,
                    fontSize = 32.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Black
                )
                Text("Explore brawlers and discover looks", color = Color.White)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("BRAWLERS", brawlerCount.toString(), Modifier.weight(1f))
            StatCard("SKIN DATA", skinCount.toString(), Modifier.weight(1f))
        }

        HomeAction("BRAWLER COLLECTION", "Explore characters", onBrawlers)
        HomeAction("ALL SKINS", "Browse skin collection", onSkins)
        HomeAction("LAUNCH BRAWL STARS", "Open original game", onLaunch)
        HomeAction("GET THE GAME", "Open Play Store", onStore)

        Text(
            "Preview only. Online matches are unchanged.",
            color = Muted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(17.dp))
            .background(Panel).padding(14.dp)
    ) {
        Text(value, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text(title, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun HomeAction(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Panel).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text(subtitle, color = Muted, fontSize = 9.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Panel).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = Muted)
        Spacer(Modifier.width(9.dp))
        BasicTextField(
            value,
            onChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 13.sp
            ),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text("Search characters...", color = Muted)
                }
                inner()
            }
        )
    }
}

@Composable
private fun BrawlerGridPage(
    entries: List<Brawler>,
    search: String,
    onSearch: (String) -> Unit,
    rarity: String,
    onRarity: (String) -> Unit,
    loading: Boolean,
    onPick: (Brawler) -> Unit
) {
    val visible = entries.filter {
        (rarity == "All" || it.rarity == rarity) &&
            it.name.contains(search, true)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        PageHeading("BRAWLERS", "Character collection")
        SearchField(search, onSearch)

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("All", "Common", "Rare", "Epic", "Mythic", "Legendary").forEach {
                FilterChip(
                    selected = rarity == it,
                    onClick = { onRarity(it) },
                    label = { Text(it, fontSize = 9.sp) }
                )
            }
        }

        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(visible, key = { it.id }) { brawler ->
                BrawlerCard(brawler) { onPick(brawler) }
            }
        }
    }
}

@Composable
private fun BrawlerCard(brawler: Brawler, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(18.dp))
            .background(Panel).clickable(onClick = onClick)
    ) {
        SubcomposeAsyncImage(
            model = brawler.image,
            contentDescription = brawler.name,
            modifier = Modifier.fillMaxWidth().height(145.dp),
            loading = { ImagePlaceholder() },
            error = { ImagePlaceholder() }
        )
        Column(Modifier.padding(12.dp)) {
            Text(brawler.name, color = Color.White, fontWeight = FontWeight.Black)
            Text(brawler.rarity, color = Accent, fontSize = 9.sp)
        }
    }
}

@Composable
private fun CatalogPage(
    entries: List<Pair<String, String>>,
    search: String,
    onSearch: (String) -> Unit,
    loading: Boolean,
    onPick: (Pair<String, String>) -> Unit
) {
    val filtered = entries.filter { it.first.contains(search, true) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        PageHeading("ALL SKINS", "Skin artwork and collection")
        SearchField(search, onSearch)
        Spacer(Modifier.height(10.dp))

        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent)
        }

        if (entries.isEmpty() && !loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Skin feed unavailable", color = Muted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered) { entry ->
                    Column(
                        Modifier.clip(RoundedCornerShape(17.dp))
                            .background(Panel)
                            .clickable { onPick(entry) }
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(145.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF322343), Color(0xFF191B2A))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            SubcomposeAsyncImage(
                                model = entry.second,
                                contentDescription = entry.first,
                                modifier = Modifier.fillMaxSize().padding(7.dp),
                                loading = { ImagePlaceholder() },
                                error = { ImagePlaceholder() }
                            )
                        }

                        Text(
                            entry.first,
                            Modifier.padding(11.dp),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPage(
    brawler: Brawler,
    skin: SkinEntry?,
    favorite: Boolean,
    onFavorite: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(17.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PageHeading("SKIN PREVIEW", "Local visual preview")

        Box(
            Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(25.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF42214A), Color(0xFF242447), Color(0xFF172D40))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SubcomposeAsyncImage(
                    model = skin?.image ?: brawler.image,
                    contentDescription = skin?.name ?: brawler.name,
                    modifier = Modifier.fillMaxWidth().height(280.dp).padding(15.dp),
                    loading = { ImagePlaceholder() },
                    error = { ImagePlaceholder() }
                )
                Text(
                    skin?.name ?: brawler.name,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "LOCAL PREVIEW ONLY",
                    color = Cyan,
                    fontSize = 9.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onFavorite,
            colors = ButtonDefaults.buttonColors(containerColor = Accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                null
            )
            Spacer(Modifier.width(8.dp))
            Text(if (favorite) "REMOVE FAVORITE" else "ADD TO FAVORITES")
        }

        Text(
            "Your online game account is unchanged.",
            color = Muted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun PageHeading(title: String, subtitle: String) {
    Column(Modifier.padding(top = 13.dp, bottom = 12.dp)) {
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 20.sp
        )
        Text(subtitle, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ImagePlaceholder() {
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(
                listOf(Color(0xFF30243D), Color(0xFF20283D))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.ImageNotSupported,
            null,
            tint = Muted,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun Footer() {
    Text(
        "ASXAR TEAM • FAN COMPANION • PREVIEW ONLY",
        Modifier.fillMaxWidth().background(Color(0xFF10121D)).padding(10.dp),
        color = Muted,
        fontSize = 8.sp
    )
}
