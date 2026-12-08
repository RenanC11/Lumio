package com.lumio.tv.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.lumio.tv.data.HighlightMode
import com.lumio.tv.data.MediaType
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.theme.AppArt
import com.lumio.tv.ui.theme.Chip
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.GamesArt
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.PrimaryButton
import com.lumio.tv.ui.theme.SectionTitle
import com.lumio.tv.ui.theme.SettingsButton
import com.lumio.tv.ui.theme.clock
import com.lumio.tv.ui.theme.rememberNow
import kotlinx.coroutines.delay

private enum class Tab(val label: String) { HOME("Início"), MOVIES("Filmes"), SHOWS("Séries") }

/** Tempo que cada filme/série fica no destaque antes de passar para o próximo. */
private const val HERO_INTERVAL_MS = 7000L

/** Layout 2: menu Início/Filmes/Séries/Jogos, destaque que passa sozinho e linhas de apps e títulos. */
@Composable
fun RowsHome(vm: MainViewModel) {
    val apps by vm.homeApps.collectAsStateWithLifecycle()
    val highlights by vm.highlights.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by rememberNow()
    var tab by remember { mutableStateOf(Tab.HOME) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    val all = (highlights as? Load.Ok)?.data.orEmpty()
    val titles = when (tab) {
        Tab.HOME -> all
        Tab.MOVIES -> all.filter { it.type == MediaType.MOVIE }
        Tab.SHOWS -> all.filter { it.type == MediaType.TV }
    }
    val heroList = titles.filter { it.backdropUrl != null }.take(10)

    // Destaque em loop: passa para o próximo a cada 7 s; ao focar um cartão, ele vai para o destaque
    var index by remember(tab) { mutableIntStateOf(0) }
    LaunchedEffect(tab, heroList.size, index) {
        if (heroList.size > 1) {
            delay(HERO_INTERVAL_MS)
            index = (index + 1) % heroList.size
        }
    }
    val shown = heroList.getOrNull(index.coerceIn(0, (heroList.size - 1).coerceAtLeast(0)))
    val top = settings.highlight == HighlightMode.TOP

    LazyColumn(
        Modifier.fillMaxSize().background(Palette.Bg),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tab.entries.forEach { t ->
                    Chip(
                        t.label,
                        selected = tab == t,
                        onClick = { tab = t },
                        modifier = if (t == Tab.HOME) Modifier.focusRequester(first) else Modifier,
                    )
                }
                Chip("Jogos", selected = false, onClick = { vm.openGames() })
                Spacer(Modifier.weight(1f))
                Text(now.clock(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                SettingsButton(onClick = { vm.open(Screen.SettingsScreen()) }, size = 44.dp)
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                Crossfade(targetState = shown, animationSpec = tween(700), label = "destaque") { t ->
                    Backdrop(t, Modifier.fillMaxSize())
                }
                Column(
                    Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.width(560.dp)) {
                        Muted(
                            listOfNotNull(
                                if (top) "Em alta esta semana" else "Acabou de chegar",
                                shown?.type?.label,
                            ).joinToString(" · ")
                        )
                        Text(shown?.name ?: " ", fontSize = 32.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!shown?.overview.isNullOrBlank()) {
                            Text(shown?.overview.orEmpty(), fontSize = 14.sp, color = Color(0xFFD5DAE2), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            PrimaryButton("Onde assistir", onClick = { shown?.let { vm.showWhereToWatch(it) } })
                            PrimaryButton("Trailer", onClick = { shown?.let { vm.playTrailer(it) } }, light = false)
                            Spacer(Modifier.width(12.dp))
                            // Indicador de posição do destaque
                            heroList.indices.forEach { i ->
                                Box(
                                    Modifier.size(width = if (i == index) 22.dp else 8.dp, height = 8.dp)
                                        .clip(CircleShape)
                                        .background(if (i == index) Palette.Text else Color(0x66FFFFFF))
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                        }
                    }
                }
            }
        }
        if (tab == Tab.HOME) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Meus apps")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                        item(key = "jogos") {
                            FocusCard(onClick = { vm.openGames() }, modifier = Modifier.width(160.dp).height(90.dp), shape = RoundedCornerShape(14.dp), focusedScale = 1.08f) {
                                GamesArt(Modifier.fillMaxSize())
                            }
                        }
                        items(apps, key = { it.packageName }) { app ->
                            FocusCard(onClick = { vm.launch(app) }, modifier = Modifier.width(160.dp).height(90.dp), shape = RoundedCornerShape(14.dp), focusedScale = 1.08f) {
                                AppArt(app, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle(
                    when (tab) {
                        Tab.HOME -> if (top) "Em alta esta semana" else "Lançamentos recentes"
                        Tab.MOVIES -> if (top) "Filmes em alta" else "Filmes recentes"
                        Tab.SHOWS -> if (top) "Séries em alta" else "Séries recentes"
                    }
                )
                when (val h = highlights) {
                    is Load.Ok -> LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                        items(titles, key = { it.key }) { t ->
                            TitleCard(
                                t,
                                onClick = { vm.showWhereToWatch(t) },
                                onFocused = { heroList.indexOf(t).takeIf { it >= 0 }?.let { index = it } },
                                modifier = Modifier.width(240.dp).height(135.dp),
                            )
                        }
                    }
                    else -> TitlesRow(h, onOpen = { vm.showWhereToWatch(it) })
                }
                TmdbCredit()
            }
        }
    }
}
