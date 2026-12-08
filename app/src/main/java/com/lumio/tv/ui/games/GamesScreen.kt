package com.lumio.tv.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.Match
import com.lumio.tv.data.MatchKind
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.theme.Chip
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.PrimaryButton
import com.lumio.tv.ui.theme.PtBr
import com.lumio.tv.ui.theme.SettingsButton
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Aba Jogos: todos os jogos dos times seguidos, inclusive amistosos. */
@Composable
fun GamesScreen(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val matches by vm.matches.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<MatchKind?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    LaunchedEffect(settings.teams) { vm.loadMatches() }
    val allowed = vm.visibleKinds(settings)

    Column(
        Modifier.fillMaxSize().background(Palette.Bg).padding(horizontal = 48.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jogos dos seus times", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            SettingsButton(onClick = { vm.open(Screen.SettingsScreen(section = 3)) }, size = 44.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip("Todos", filter == null, onClick = { filter = null }, modifier = Modifier.focusRequester(first))
            MatchKind.entries.filter { it in allowed }.forEach { kind ->
                Chip(kind.plural(), filter == kind, onClick = { filter = kind })
            }
            Box(Modifier.weight(1f))
            Muted(
                if (settings.teams.isEmpty()) "Nenhum time seguido"
                else "Seguindo: " + settings.teams.joinToString(", ") { it.name },
            )
        }

        when (val m = matches) {
            is Load.Loading -> Muted("Carregando jogos…")
            is Load.Error -> Muted(m.message)
            is Load.Ok -> {
                val list = m.data.filter { it.kind in allowed && (filter == null || it.kind == filter) }
                if (settings.teams.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Muted("Escolha os times que você quer acompanhar.", size = 16)
                        PrimaryButton("Pesquisar times", onClick = { vm.open(Screen.SettingsScreen(section = 3)) })
                    }
                } else if (list.isEmpty()) {
                    Muted("Nenhum jogo marcado para estes filtros.", size = 16)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                        items(list, key = { it.id }) { MatchRow(it) }
                    }
                }
            }
        }
        Muted("Dados de jogos: ESPN", size = 12)
    }
}

private fun MatchKind.plural() = when (this) {
    MatchKind.LEAGUE -> "Campeonatos"
    MatchKind.CUP -> "Copas"
    MatchKind.FRIENDLY -> "Amistosos"
}

private val dayFmt = DateTimeFormatter.ofPattern("EEE dd/MM · HH:mm", PtBr)

@Composable
private fun MatchRow(match: Match) {
    FocusCard(onClick = {}, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(14.dp), focusedScale = 1.02f) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                match.date.atZoneSameInstant(ZoneId.systemDefault()).format(dayFmt).replaceFirstChar { it.titlecase(PtBr) },
                fontSize = 14.sp, color = Palette.Muted, modifier = Modifier.width(140.dp),
            )
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TeamName(match.home.name, match.home.logo, Modifier.weight(1f), alignEnd = true)
                Text("x", fontSize = 16.sp, color = Palette.Muted)
                TeamName(match.away.name, match.away.logo, Modifier.weight(1f), alignEnd = false)
            }
            Text(match.competition, fontSize = 13.sp, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
            Box(
                Modifier.width(96.dp).clip(RoundedCornerShape(10.dp)).background(
                    when (match.kind) {
                        MatchKind.LEAGUE -> Palette.League
                        MatchKind.CUP -> Palette.Cup
                        MatchKind.FRIENDLY -> Palette.Friendly
                    }
                ).padding(vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) { Text(match.kind.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun TeamName(name: String, logo: String?, modifier: Modifier, alignEnd: Boolean) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start) {
        if (!alignEnd) AsyncImage(model = logo, contentDescription = null, modifier = Modifier.size(26.dp))
        Text(
            name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
            modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp),
        )
        if (alignEnd) AsyncImage(model = logo, contentDescription = null, modifier = Modifier.size(26.dp))
    }
}
