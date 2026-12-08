package com.lumio.tv.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.AppStore
import com.lumio.tv.data.WatchOption
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.WhereToWatch
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.PrimaryButton
import com.lumio.tv.ui.theme.SectionTitle

/**
 * Página do título em tela cheia (layout Cinema): imagem de fundo grande, informações à esquerda
 * e "Onde assistir" à direita. Voltar fecha a página.
 */
@Composable
fun TitleDetailScreen(vm: MainViewModel, state: WhereToWatch) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val title = state.title
    val firstFocus = remember { FocusRequester() }
    var lastProvider by remember { mutableStateOf<WatchOption?>(null) }
    var installFor by remember { mutableStateOf<WatchOption?>(null) }
    val stores = remember { vm.availableStores() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        AsyncImage(
            model = title.backdropUrl ?: title.posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Palette.Bg.copy(alpha = 0.97f), Palette.Bg.copy(alpha = 0.85f), Palette.Bg.copy(alpha = 0.5f)))
            )
        )
        Row(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 36.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            // Informações
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Spacer(Modifier.weight(1f))
                Muted(listOfNotNull(title.type.label, title.date?.take(4)).joinToString(" · "), size = 15)
                Text(title.name, fontSize = 44.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (title.overview.isNotBlank()) {
                    Text(title.overview, fontSize = 16.sp, color = Color(0xFFD5DAE2), maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(620.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton("Trailer", onClick = { vm.playTrailer(title) }, modifier = Modifier.focusRequester(firstFocus))
                    PrimaryButton(if (title.key in settings.watchlist) "Na minha lista ✓" else "+ Minha lista", onClick = { vm.toggleWatchlist(title) }, light = false)
                    PrimaryButton(if (title.key in settings.watched) "Assistido ✓" else "Já assisti", onClick = { vm.toggleWatched(title) }, light = false)
                }
                Spacer(Modifier.weight(1f))
            }
            // Onde assistir
            Column(
                Modifier.width(380.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(Palette.Panel.copy(alpha = 0.92f)).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionTitle("Onde assistir")
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (val opts = state.options) {
                        is Load.Loading -> Muted("Procurando serviços…")
                        is Load.Error -> Muted(opts.message)
                        is Load.Ok -> if (opts.data.isEmpty()) {
                            Muted("Nenhum serviço disponível na sua região no momento.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(opts.data, key = { it.providerId }) { option ->
                                    ProviderRow(
                                        option,
                                        preferred = option.providerId == settings.preferredProviderId,
                                        onClick = {
                                            if (!option.installed && option.packageName != null) installFor = option
                                            else vm.openOption(option)
                                        },
                                        onFocused = { lastProvider = option },
                                    )
                                }
                            }
                        }
                    }
                }
                installFor?.let { option ->
                    Muted("Instalar ${option.providerName} pela:", size = 13)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppStore.entries.forEach { store ->
                            SmallAction(if (store in stores) store.label else "${store.label} (web)", Modifier.weight(1f)) { vm.installFrom(option, store) }
                        }
                    }
                    SmallAction("Cancelar", Modifier.fillMaxWidth()) { installFor = null }
                }
                val chosen = lastProvider ?: (state.options as? Load.Ok)?.data?.firstOrNull()
                if (chosen != null) {
                    SmallAction("Sempre usar ${chosen.providerName}", Modifier.fillMaxWidth()) { vm.setPreferredProvider(chosen) }
                }
                Muted("Dados: TMDB · Onde assistir: JustWatch", size = 12)
            }
        }
    }
}
