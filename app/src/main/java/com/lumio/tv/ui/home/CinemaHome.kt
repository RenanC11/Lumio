package com.lumio.tv.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.HighlightMode
import com.lumio.tv.data.Title
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.theme.AppArt
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.GamesArt
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.SectionTitle
import com.lumio.tv.ui.theme.TvSearchField
import com.lumio.tv.ui.theme.clock
import com.lumio.tv.ui.theme.rememberNow

private enum class CinemaTab { HOME, MOVIES, SHOWS }

private val POSTER_W = 128.dp
private val POSTER_H = 192.dp

/**
 * Layout 5 "Cinema" (inspirado na estrutura do Stremio): barra de ícones à esquerda, busca no topo,
 * apps em 16:9 e linhas de pôsteres verticais. Ao abrir um título, mostra a página de detalhes em tela cheia.
 */
@Composable
fun CinemaHome(vm: MainViewModel) {
    val apps by vm.homeApps.collectAsStateWithLifecycle()
    val movies by vm.movies.collectAsStateWithLifecycle()
    val shows by vm.shows.collectAsStateWithLifecycle()
    val query by vm.titleQuery.collectAsStateWithLifecycle()
    val results by vm.titleResults.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by rememberNow()
    val tabIndex by vm.cinemaTab.collectAsStateWithLifecycle()
    val tab = CinemaTab.entries[tabIndex.coerceIn(0, 2)]
    fun select(t: CinemaTab) { vm.cinemaTab.value = t.ordinal }
    // Um "endereço de foco" para cada aba da barra lateral. Apertar ← no primeiro cartão de uma linha
    // leva o foco de volta para a aba atual (antes ele ficava preso no conteúdo).
    val railFocus = remember { List(3) { FocusRequester() } }
    LaunchedEffect(Unit) { runCatching { railFocus[0].requestFocus() } }
    val toRail = Modifier.onPreviewKeyEvent { e ->
        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft) {
            runCatching { railFocus[tab.ordinal].requestFocus() }
            true
        } else false
    }
    val top = settings.highlight == HighlightMode.TOP

    Row(Modifier.fillMaxSize().background(Palette.Bg)) {
        // ---------- Barra de ícones ----------
        Column(
            Modifier.width(96.dp).fillMaxHeight().background(Palette.Panel).padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LumioMark(Modifier.size(42.dp))
            Spacer(Modifier.height(14.dp))
            RailItem("Início", Icons.Filled.Home, tab == CinemaTab.HOME, Modifier.focusRequester(railFocus[0])) { select(CinemaTab.HOME) }
            RailItem("Filmes", Icons.Filled.PlayArrow, tab == CinemaTab.MOVIES, Modifier.focusRequester(railFocus[1])) { select(CinemaTab.MOVIES) }
            RailItem("Séries", Icons.Filled.List, tab == CinemaTab.SHOWS, Modifier.focusRequester(railFocus[2])) { select(CinemaTab.SHOWS) }
            RailItem("Jogos", null, false) { vm.openGames() }
            Spacer(Modifier.weight(1f))
            RailItem("Ajustes", Icons.Filled.Settings, false) { vm.open(Screen.SettingsScreen()) }
        }

        // ---------- Conteúdo ----------
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 36.dp, end = 0.dp, top = 22.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Row(Modifier.padding(end = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    TvSearchField(
                        query,
                        onChange = { vm.titleQuery.value = it },
                        placeholder = "Pesquisar filmes e séries",
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(27.dp),
                    )
                    Text(now.clock(), fontSize = 24.sp, fontWeight = FontWeight.Medium)
                }
            }

            val searching = results
            if (searching != null) {
                item { PosterRow("Resultados para \"$query\"", searching, vm, toRail) }
            } else {
                when (tab) {
                    CinemaTab.HOME -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionTitle("Seus apps")
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                                    item(key = "jogos") {
                                        FocusCard(onClick = { vm.openGames() }, modifier = Modifier.width(160.dp).height(90.dp).then(toRail), shape = RoundedCornerShape(14.dp), focusedScale = 1.08f) {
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
                        item { PosterRow(if (top) "Filmes em alta" else "Filmes recentes", movies, vm, toRail) }
                        item { PosterRow(if (top) "Séries em alta" else "Séries recentes", shows, vm, toRail) }
                        item { TmdbCredit(Modifier.padding(end = 40.dp)) }
                    }
                    CinemaTab.MOVIES -> posterGrid(if (top) "Filmes em alta" else "Filmes recentes", movies, vm, toRail)
                    CinemaTab.SHOWS -> posterGrid(if (top) "Séries em alta" else "Séries recentes", shows, vm, toRail)
                }
            }
        }
    }
}

@Composable
private fun RailItem(label: String, icon: ImageVector?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FocusCard(
        onClick = onClick,
        modifier = modifier.size(66.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Palette.Accent else Color.Transparent,
        focusedColor = if (selected) Palette.Accent else Palette.CardFocused,
        focusedScale = 1.08f,
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            val tint = if (selected) Palette.Bg else Palette.Text
            if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            else Text("⚽", fontSize = 22.sp)
            Text(label, fontSize = 11.sp, color = tint, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun PosterRow(title: String, state: Load<List<Title>>, vm: MainViewModel, toRail: Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(title)
        when (state) {
            is Load.Loading -> Muted("Carregando…")
            is Load.Error -> Muted(state.message)
            is Load.Ok -> if (state.data.isEmpty()) Muted("Nada encontrado.") else LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
            ) {
                itemsIndexed(state.data, key = { _, t -> t.key }) { i, t ->
                    Poster(t, if (i == 0) toRail else Modifier) { vm.showWhereToWatch(t) }
                }
            }
        }
    }
}

/** Grade de pôsteres (abas Filmes e Séries), em linhas de 7. */
private fun androidx.compose.foundation.lazy.LazyListScope.posterGrid(title: String, state: Load<List<Title>>, vm: MainViewModel, toRail: Modifier) {
    item { SectionTitle(title) }
    when (state) {
        is Load.Loading -> item { Muted("Carregando…") }
        is Load.Error -> item { Muted(state.message) }
        is Load.Ok -> state.data.chunked(7).forEach { line ->
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    line.forEachIndexed { i, t -> Poster(t, if (i == 0) toRail else Modifier) { vm.showWhereToWatch(t) } }
                }
            }
        }
    }
}

@Composable
private fun Poster(title: Title, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FocusCard(
        onClick = onClick,
        modifier = modifier.width(POSTER_W).height(POSTER_H),
        shape = RoundedCornerShape(12.dp),
        focusedScale = 1.08f,
    ) {
        AsyncImage(
            model = title.posterUrl ?: title.backdropUrl,
            contentDescription = title.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (title.posterUrl == null) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000)))))
            Text(
                title.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
            )
        }
    }
}

/** Logo do Lumio (tela acendendo) desenhado direto, sem imagem. */
@Composable
fun LumioMark(modifier: Modifier = Modifier) {
    val fg = Color(0xFFF4F1EA)
    val sun = Color(0xFF6C8CFF)
    Canvas(modifier) {
        scale(size.width / 100f, pivot = Offset.Zero) {
            drawRoundRect(fg, topLeft = Offset(14f, 22f), size = Size(72f, 50f), cornerRadius = CornerRadius(11f, 11f), style = Stroke(width = 7f))
            drawArc(sun, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(34f, 48f), size = Size(32f, 32f))
            drawLine(fg, Offset(40f, 84f), Offset(60f, 84f), strokeWidth = 7f, cap = StrokeCap.Round)
        }
    }
}
