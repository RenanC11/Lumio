package com.lumio.tv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.lumio.tv.data.HighlightMode
import com.lumio.tv.data.TvApp
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.theme.AppArt
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.GamesArt
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.PrimaryButton
import com.lumio.tv.ui.theme.SectionTitle
import com.lumio.tv.ui.theme.SettingsButton
import com.lumio.tv.ui.theme.clock
import com.lumio.tv.ui.theme.rememberNow

// Miniaturas da lista em 16:9
private val THUMB_W = 80.dp
private val THUMB_H = 45.dp

/** Layout 3: lista de apps à esquerda e prévia do conteúdo do app focado à direita. */
@Composable
fun SidebarHome(vm: MainViewModel) {
    val apps by vm.homeApps.collectAsStateWithLifecycle()
    val highlights by vm.highlights.collectAsStateWithLifecycle()
    val appTitles by vm.appTitles.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by rememberNow()
    var focused by remember { mutableStateOf<TvApp?>(null) }
    var gamesFocused by remember { mutableStateOf(true) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    Row(Modifier.fillMaxSize().background(Palette.Bg)) {
        Column(
            Modifier.width(280.dp).fillMaxHeight().background(Palette.Panel).padding(horizontal = 14.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(now.clock(), fontSize = 24.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                SettingsButton(onClick = { vm.open(Screen.SettingsScreen()) }, size = 44.dp)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(4.dp)) {
                item(key = "jogos") {
                    SidebarItem(
                        label = "Jogos",
                        onClick = { vm.openGames() },
                        onFocused = { gamesFocused = true; focused = null; vm.focusApp(null) },
                        modifier = Modifier.focusRequester(first),
                    ) { GamesArt(Modifier.width(THUMB_W).height(THUMB_H).clip(RoundedCornerShape(8.dp)), compact = true) }
                }
                items(apps, key = { it.packageName }) { app ->
                    SidebarItem(
                        label = app.label,
                        onClick = { vm.launch(app) },
                        onFocused = { gamesFocused = false; focused = app; vm.focusApp(app) },
                    ) {
                        AppArt(
                            app,
                            Modifier.width(THUMB_W).height(THUMB_H).clip(RoundedCornerShape(8.dp)).background(Palette.CardFocused),
                            compact = true,
                        )
                    }
                }
            }
        }

        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.size(520.dp).offset(x = 420.dp, y = (-200).dp).clip(CircleShape)
                    .background(Palette.Accent.copy(alpha = 0.22f))
            )
            Column(
                Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Muted("App selecionado")
                Text(
                    if (gamesFocused) "Jogos" else focused?.label ?: "",
                    fontSize = 44.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton("Abrir", onClick = { if (gamesFocused) vm.openGames() else focused?.let { vm.launch(it) } })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val prefix = if (settings.highlight == HighlightMode.TOP) "Mais assistidos" else "Recentes"
                    SectionTitle(if (appTitles != null && focused != null) "$prefix em ${focused?.label}" else prefix)
                    HighlightToggle(vm)
                }
                TitlesRow(appTitles ?: highlights, onOpen = { vm.showWhereToWatch(it) }, cardWidth = 220, cardHeight = 124)
                TmdbCredit()
            }
        }
    }
}

@Composable
private fun SidebarItem(
    label: String,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    FocusCard(
        onClick = onClick,
        onFocused = onFocused,
        modifier = modifier.fillMaxWidth().height(62.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        focusedScale = 1.03f,
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            art()
            Text(label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
