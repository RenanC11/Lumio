package com.lumio.tv.ui.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.lumio.tv.data.HighlightMode
import com.lumio.tv.data.Title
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

/** Layout 2: destaque grande + linhas de apps e de filmes/séries. */
@Composable
fun RowsHome(vm: MainViewModel) {
    val apps by vm.homeApps.collectAsStateWithLifecycle()
    val highlights by vm.highlights.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by rememberNow()
    val list = (highlights as? Load.Ok)?.data.orEmpty()
    var hero by remember { mutableStateOf<Title?>(null) }
    val shown = hero ?: list.firstOrNull()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    LazyColumn(
        Modifier.fillMaxSize().background(Palette.Bg),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("Início", selected = true, onClick = {})
                Chip("Jogos", selected = false, onClick = { vm.openGames() })
                Spacer(Modifier.weight(1f))
                Text(now.clock(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                SettingsButton(onClick = { vm.open(Screen.SettingsScreen()) }, size = 44.dp)
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(230.dp)) {
                Backdrop(shown, Modifier.fillMaxSize())
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    HighlightToggle(vm)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.width(520.dp)) {
                        Muted(if (settings.highlight == HighlightMode.TOP) "Em alta esta semana" else "Acabou de chegar")
                        Text(shown?.name ?: " ", fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PrimaryButton("Onde assistir", onClick = { shown?.let { vm.showWhereToWatch(it) } }, modifier = Modifier.focusRequester(first))
                            PrimaryButton("Trailer", onClick = { shown?.let { vm.playTrailer(it) } }, light = false)
                        }
                    }
                }
            }
        }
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
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle(if (settings.highlight == HighlightMode.TOP) "Mais assistidos da semana" else "Lançamentos recentes")
                when (val h = highlights) {
                    is Load.Ok -> LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                        items(h.data, key = { it.key }) { t ->
                            TitleCard(
                                t,
                                onClick = { vm.showWhereToWatch(t) },
                                onFocused = { hero = t },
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
