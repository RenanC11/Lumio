package com.lumio.tv.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.HighlightMode
import com.lumio.tv.data.HomeLayout
import com.lumio.tv.data.Title
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.theme.Chip
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette

@Composable
fun HomeScreen(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    when (settings.layout) {
        HomeLayout.GRID -> GridHome(vm)
        HomeLayout.ROWS -> RowsHome(vm)
        HomeLayout.SIDEBAR -> SidebarHome(vm)
        HomeLayout.DOCK -> DockHome(vm)
        HomeLayout.CINEMA -> CinemaHome(vm)
    }
}

/** Botões "Mais assistidos / Mais recentes" que trocam o que aparece nos fundos. */
@Composable
fun HighlightToggle(vm: MainViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        HighlightMode.entries.forEach { mode ->
            Chip(mode.label, s.highlight == mode, onClick = { vm.updateSettings { it.copy(highlight = mode) } })
        }
    }
}

@Composable
fun TitleCard(title: Title, onClick: () -> Unit, modifier: Modifier = Modifier, onFocused: (() -> Unit)? = null) {
    FocusCard(onClick = onClick, modifier = modifier, onFocused = onFocused) {
        AsyncImage(
            model = title.backdropUrl ?: title.posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000)))))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(title.type.label, fontSize = 12.sp, color = Palette.Muted)
            Text(title.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TitlesRow(state: Load<List<Title>>, onOpen: (Title) -> Unit, cardWidth: Int = 260, cardHeight: Int = 146) {
    when (state) {
        is Load.Loading -> Muted("Carregando…")
        is Load.Error -> Muted(state.message)
        is Load.Ok -> LazyRow(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp, horizontal = 4.dp),
        ) {
            items(state.data, key = { it.key }) { t ->
                TitleCard(t, onClick = { onOpen(t) }, modifier = Modifier.width(cardWidth.dp).height(cardHeight.dp))
            }
        }
    }
}

/** Fundo com imagem do filme/série em destaque. */
@Composable
fun Backdrop(title: Title?, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF1D2533))) {
        if (title != null) {
            AsyncImage(
                model = title.backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color(0xF00E1116), Color(0x990E1116), Color.Transparent))
            )
        )
    }
}

@Composable
fun TmdbCredit(modifier: Modifier = Modifier) {
    Muted("Dados de filmes e séries: TMDB · Onde assistir: JustWatch", modifier = modifier.fillMaxWidth(), size = 12)
}
