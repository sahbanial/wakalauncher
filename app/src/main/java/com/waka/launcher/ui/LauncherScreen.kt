package com.waka.launcher.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Text
import com.waka.launcher.LauncherViewModel
import com.waka.launcher.data.AppInfo
import com.waka.launcher.data.DefaultAccent
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LauncherActions(
    val launch: (AppInfo) -> Unit,
    val openSettings: () -> Unit,
    val openNetwork: () -> Unit,
    val appInfo: (AppInfo) -> Unit,
    val uninstall: (AppInfo) -> Unit,
)

private val CardGap = 22.dp

@Composable
fun LauncherScreen(vm: LauncherViewModel, actions: LauncherActions) {
    var focusedApp by remember { mutableStateOf<AppInfo?>(null) }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var lastFocusKey by remember { mutableStateOf<String?>(null) }
    val requesters = remember { HashMap<String, FocusRequester>() }
    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }

    val accent by animateColorAsState(
        targetValue = focusedApp?.accent ?: DefaultAccent,
        animationSpec = tween(700),
        label = "accent",
    )

    val favorites = vm.favoriteApps()
    val allApps = vm.visibleApps()
    val listState = rememberLazyListState()
    val favRowState = rememberLazyListState()

    // Le launcher est l'écran d'accueil : "Retour" ne doit rien fermer.
    BackHandler(enabled = menuApp == null) { }

    fun firstKey(): String? = favorites.firstOrNull()?.let { "fav:${it.packageName}" }
        ?: allApps.firstOrNull()?.let { "all:${it.packageName}" }

    fun focusKey(key: String?): Boolean =
        key != null && runCatching { requesters[key]?.requestFocus() ?: error("absent") }.isSuccess

    // Focus initial + retour en haut quand on appuie sur Home.
    LaunchedEffect(vm.loaded, vm.homeEvents) {
        if (!vm.loaded) return@LaunchedEffect
        if (vm.homeEvents > 0) {
            listState.scrollToItem(0)
            favRowState.scrollToItem(0)
        }
        delay(80)
        focusKey(firstKey())
    }

    // Après fermeture du menu, on remet le focus sur la carte d'origine.
    LaunchedEffect(menuApp) {
        if (menuApp == null && vm.loaded) {
            delay(80)
            if (!focusKey(lastFocusKey)) focusKey(firstKey())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(BgColor)
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.02f),
                        radius = size.width * 0.62f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF3D5AFE).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.width * 0.55f,
                    ),
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 48.dp, end = 48.dp, top = 28.dp),
        ) {
            TopBar(
                hiddenCount = vm.hidden.size,
                showHidden = vm.showHidden,
                onToggleHidden = vm::toggleShowHidden,
                onNetwork = actions.openNetwork,
                onSettings = actions.openSettings,
            )
            Spacer(Modifier.height(22.dp))
            Hero(app = focusedApp, accent = accent, appCount = allApps.size)
            Spacer(Modifier.height(18.dp))

            BoxWithConstraints(Modifier.fillMaxSize()) {
                val columns = ((maxWidth - 24.dp + CardGap) / (CardWidth + CardGap)).toInt().coerceAtLeast(1)
                val rows = allApps.chunked(columns)

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 60.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "fav-title") { SectionTitle("Favoris", favorites.size) }
                    item(key = "fav-row") {
                        if (favorites.isEmpty()) {
                            EmptyFavorites()
                        } else {
                            LazyRow(
                                state = favRowState,
                                horizontalArrangement = Arrangement.spacedBy(CardGap),
                                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 4.dp),
                            ) {
                                itemsIndexed(favorites, key = { _, a -> "fav:${a.packageName}" }) { _, app ->
                                    val key = "fav:${app.packageName}"
                                    AppCard(
                                        app = app,
                                        isFavorite = true,
                                        dimmed = false,
                                        focusRequester = requester(key),
                                        onClick = { actions.launch(app) },
                                        onLongClick = { menuApp = app },
                                        onFocused = { focusedApp = app; lastFocusKey = key },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "all-title") {
                        SectionTitle(if (vm.showHidden) "Toutes les applications (masquées incluses)" else "Toutes les applications", allApps.size)
                    }
                    if (!vm.loaded) {
                        item(key = "loading") {
                            Text("Chargement…", color = TextSecondary, fontSize = 15.sp, modifier = Modifier.padding(8.dp))
                        }
                    }
                    itemsIndexed(rows, key = { i, _ -> "row-$i" }) { _, row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(CardGap),
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        ) {
                            row.forEach { app ->
                                val key = "all:${app.packageName}"
                                AppCard(
                                    app = app,
                                    isFavorite = app.packageName in vm.favorites,
                                    dimmed = app.packageName in vm.hidden,
                                    focusRequester = requester(key),
                                    onClick = { actions.launch(app) },
                                    onLongClick = { menuApp = app },
                                    onFocused = { focusedApp = app; lastFocusKey = key },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    menuApp?.let { app ->
        AppMenu(
            app = app,
            isFavorite = app.packageName in vm.favorites,
            isHidden = app.packageName in vm.hidden,
            onDismiss = { menuApp = null },
            onToggleFavorite = { vm.toggleFavorite(app.packageName); menuApp = null },
            onMove = { delta -> vm.moveFavorite(app.packageName, delta) },
            onToggleHidden = { vm.toggleHidden(app.packageName); menuApp = null },
            onInfo = { menuApp = null; actions.appInfo(app) },
            onUninstall = { menuApp = null; actions.uninstall(app) },
        )
    }
}

@Composable
private fun TopBar(
    hiddenCount: Int,
    showHidden: Boolean,
    onToggleHidden: () -> Unit,
    onNetwork: () -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    var network by remember { mutableStateOf(networkStatus(context)) }

    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            now = Date()
            if (tick++ % 5 == 0) network = networkStatus(context)
            delay(1000)
        }
    }

    val is24h = android.text.format.DateFormat.is24HourFormat(context)
    val time = SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", Locale.getDefault()).format(now)
    val date = SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(now)
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(greeting(), color = TextSecondary, fontSize = 15.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(time, color = TextPrimary, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(14.dp))
                Text(date, color = TextSecondary, fontSize = 17.sp, modifier = Modifier.padding(bottom = 7.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hiddenCount > 0) {
                PillButton(
                    icon = Icons.AutoMirrored.Filled.List,
                    text = if (showHidden) "Cacher masquées" else "Masquées ($hiddenCount)",
                    onClick = onToggleHidden,
                )
            }
            PillButton(
                icon = null,
                text = network.first,
                dotColor = if (network.second) Color(0xFF69F0AE) else Color(0xFFFF5252),
                onClick = onNetwork,
            )
            PillButton(icon = Icons.Filled.Settings, text = null, onClick = onSettings)
        }
    }
}

@Composable
private fun Hero(app: AppInfo?, accent: Color, appCount: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(112.dp)) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.35f)))),
            contentAlignment = Alignment.Center,
        ) {
            val icon = app?.icon
            if (icon != null) {
                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(62.dp))
            } else {
                Text("W", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.width(24.dp))
        Column {
            Text(
                text = app?.label ?: "Bienvenue",
                color = TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (app != null) "OK pour ouvrir  ·  Maintenir OK pour les options"
                else "$appCount applications installées",
                color = TextSecondary,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 6.dp)) {
        Text(title, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        if (count > 0) {
            Spacer(Modifier.width(10.dp))
            Text("$count", color = TextSecondary, fontSize = 15.sp)
        }
    }
}

@Composable
private fun EmptyFavorites() {
    Box(
        modifier = Modifier
            .padding(vertical = 14.dp, horizontal = 4.dp)
            .fillMaxWidth()
            .height(CardHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Maintiens OK sur une application puis choisis « Ajouter aux favoris »",
            color = TextSecondary,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun AppMenu(
    app: AppInfo,
    isFavorite: Boolean,
    isHidden: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMove: (Int) -> Unit,
    onToggleHidden: () -> Unit,
    onInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(50)
        runCatching { first.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(440.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF21A1B26))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(app.accent.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(38.dp)) }
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(app.label, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(app.packageName, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                }
            }

            MenuItem(
                icon = Icons.Filled.Star,
                text = if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                onClick = onToggleFavorite,
                modifier = Modifier.focusRequester(first),
            )
            if (isFavorite) {
                MenuItem(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Déplacer à gauche", { onMove(-1) })
                MenuItem(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Déplacer à droite", { onMove(1) })
            }
            MenuItem(Icons.Filled.Info, "Infos de l'application", onInfo)
            MenuItem(
                icon = if (isHidden) Icons.Filled.Check else Icons.Filled.Close,
                text = if (isHidden) "Ne plus masquer" else "Masquer l'application",
                onClick = onToggleHidden,
            )
            MenuItem(Icons.Filled.Delete, "Désinstaller", onUninstall, destructive = true)
        }
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Bonjour"
    in 12..17 -> "Bon après-midi"
    in 18..22 -> "Bonsoir"
    else -> "Bonne nuit"
}

/** Retourne (libellé, connecté ?). */
@Suppress("DEPRECATION")
private fun networkStatus(context: Context): Pair<String, Boolean> {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return "Réseau" to false
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "Hors ligne" to false
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet" to true
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi" to true
                else -> "Connecté" to true
            }
        } else {
            val info = cm.activeNetworkInfo
            when {
                info == null || !info.isConnected -> "Hors ligne" to false
                info.type == ConnectivityManager.TYPE_ETHERNET -> "Ethernet" to true
                info.type == ConnectivityManager.TYPE_WIFI -> "Wi-Fi" to true
                else -> "Connecté" to true
            }
        }
    }.getOrDefault("Réseau" to false)
}
