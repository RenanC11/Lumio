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
import com.lumio.tv.data.TvApp
import com.lumio.tv.ui.theme.AppArt
import com.lumio.tv.ui.theme.SectionTitle
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
                        items(list, key = { it.id }) { m -> MatchRow(m, onClick = { vm.openMatch(m) }) }
                    }
                }
            }
        }
        Muted("Dados de jogos: ESPN · Aperte OK num jogo para ver onde passa", size = 12)
    }

    val opened by vm.matchDetail.collectAsStateWithLifecycle()
    opened?.let { MatchDialog(vm, it) }
}

/** Palavras que indicam apps de esporte/TV, usadas para sugerir onde assistir primeiro. */
private val SPORTS_HINTS = listOf(
    "globo", "sportv", "premiere", "caz", "youtube", "prime", "disney", "espn", "max", "tnt",
    "paramount", "star", "dazn", "fifa", "onefootball", "band", "record", "sbt", "nsports", "fanatiz",
)

/** Janela do jogo: informações, onde será transmitido e escolha do app para assistir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchDialog(vm: MainViewModel, match: Match) {
    val installed by vm.installed.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val firstFocus = remember { FocusRequester() }

    // Ordem sugerida: app escolhido para Jogos > apps com o nome da transmissão > apps de esporte/TV > o resto
    val broadcastWords = match.broadcasts.map { it.lowercase() }
    fun score(app: TvApp): Int {
        val label = app.label.lowercase()
        return when {
            app.packageName == settings.gamesAppPackage -> 0
            broadcastWords.any { b -> b.contains(label) || label.contains(b) || b.split(" ").any { w -> w.length > 2 && label.contains(w) } } -> 1
            SPORTS_HINTS.any { label.contains(it) } -> 2
            else -> 3
        }
    }
    val apps = installed.sortedWith(compareBy<TvApp> { score(it) }.thenBy { it.label.lowercase() })
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    Dialog(onDismissRequest = { vm.closeMatch() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.width(860.dp).heightIn(max = 500.dp).clip(RoundedCornerShape(22.dp)).background(Palette.Panel).padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Muted(
                listOfNotNull(
                    match.competition,
                    match.date.atZoneSameInstant(ZoneId.systemDefault()).format(dayFmt).replaceFirstChar { it.titlecase(PtBr) },
                    match.venue,
                ).joinToString(" · "),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AsyncImage(model = match.home.logo, contentDescription = null, modifier = Modifier.size(40.dp))
                Text("${match.home.name}  x  ${match.away.name}", fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                AsyncImage(model = match.away.logo, contentDescription = null, modifier = Modifier.size(40.dp))
            }

            SectionTitle("Onde passa")
            if (match.broadcasts.isEmpty()) {
                Muted("A ESPN ainda não informou a transmissão deste jogo. Escolha abaixo o app em que quer assistir.")
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    match.broadcasts.forEach { name ->
                        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Palette.CardFocused).padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            SectionTitle("Assistir em")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                itemsIndexed(apps, key = { _, a -> a.packageName }) { i, app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FocusCard(
                            onClick = { vm.watchMatchIn(app) },
                            modifier = Modifier.width(160.dp).height(90.dp).let { if (i == 0) it.focusRequester(firstFocus) else it },
                            shape = RoundedCornerShape(14.dp),
                            focusedScale = 1.08f,
                        ) { AppArt(app, Modifier.fillMaxSize()) }
                        Text(
                            app.label + if (score(app) <= 1) "  ★" else "",
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(160.dp),
                        )
                    }
                }
            }
            Muted("★ = sugestão (app escolhido em Configurações › Jogos ou com o nome da transmissão)", size = 12)
        }
    }
}

private fun MatchKind.plural() = when (this) {
    MatchKind.LEAGUE -> "Campeonatos"
    MatchKind.CUP -> "Copas"
    MatchKind.FRIENDLY -> "Amistosos"
}

private val dayFmt = DateTimeFormatter.ofPattern("EEE dd/MM · HH:mm", PtBr)

@Composable
private fun MatchRow(match: Match, onClick: () -> Unit) {
    FocusCard(onClick = onClick, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(14.dp), focusedScale = 1.02f) {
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
