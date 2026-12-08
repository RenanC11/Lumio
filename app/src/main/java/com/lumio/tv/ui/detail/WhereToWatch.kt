package com.lumio.tv.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.AppStore
import com.lumio.tv.data.WatchOption
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.WhereToWatch
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.SectionTitle

/** Janela "Onde assistir": serviços onde o título está, abrir o app e outras opções. */
@Composable
fun WhereToWatchDialog(vm: MainViewModel, state: WhereToWatch) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val title = state.title
    val firstFocus = remember { FocusRequester() }
    var lastProvider by remember { mutableStateOf<WatchOption?>(null) }
    var installFor by remember { mutableStateOf<WatchOption?>(null) }
    val stores = remember { vm.availableStores() }

    Dialog(onDismissRequest = { vm.closeDetail() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Row(
            Modifier.width(820.dp).height(460.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF161B23))
        ) {
            Box(Modifier.width(260.dp).fillMaxHeight()) {
                AsyncImage(model = title.posterUrl ?: title.backdropUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000)))))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Muted(listOfNotNull(title.type.label, title.date?.take(4)).joinToString(" · "))
                    Text(title.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("Onde assistir")
                if (title.overview.isNotBlank()) {
                    Muted(title.overview, size = 13)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (val opts = state.options) {
                        is Load.Loading -> Muted("Procurando serviços…")
                        is Load.Error -> Muted(opts.message)
                        is Load.Ok -> if (opts.data.isEmpty()) {
                            Muted("Nenhum serviço disponível na sua região no momento.")
                        } else {
                            LaunchedEffect(opts.data) { runCatching { firstFocus.requestFocus() } }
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
                                        modifier = if (option == opts.data.first()) Modifier.focusRequester(firstFocus) else Modifier,
                                    )
                                }
                            }
                        }
                    }
                }
                installFor?.let { option ->
                    Muted("Instalar ${option.providerName} pela:", size = 13)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppStore.entries.forEach { store ->
                            SmallAction(
                                if (store in stores) store.label else "${store.label} (web)",
                                Modifier.weight(1f),
                            ) { vm.installFrom(option, store) }
                        }
                        SmallAction("Cancelar", Modifier.weight(0.6f)) { installFor = null }
                    }
                }
                Muted("Outras opções", size = 13)
                val chosen = lastProvider ?: (state.options as? Load.Ok)?.data?.firstOrNull()
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallAction("Trailer", Modifier.weight(1f)) { vm.playTrailer(title) }
                    SmallAction(if (title.key in settings.watchlist) "Na minha lista ✓" else "Minha lista", Modifier.weight(1f)) { vm.toggleWatchlist(title) }
                    SmallAction(if (title.key in settings.watched) "Assistido ✓" else "Já assisti", Modifier.weight(1f)) { vm.toggleWatched(title) }
                    SmallAction(chosen?.let { "Sempre usar ${it.providerName}" } ?: "Sempre abrir neste app", Modifier.weight(1.4f)) { chosen?.let { vm.setPreferredProvider(it) } }
                }
            }
        }
    }
}

@Composable
internal fun ProviderRow(option: WatchOption, preferred: Boolean, onClick: () -> Unit, onFocused: () -> Unit, modifier: Modifier = Modifier) {
    FocusCard(onClick = onClick, onFocused = onFocused, modifier = modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(14.dp), color = Color(0xFF1F2630), focusedScale = 1.02f) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AsyncImage(model = option.logoUrl, contentDescription = null, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)))
            Column(Modifier.weight(1f)) {
                Text(option.providerName + if (preferred) "  ★" else "", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Muted(option.kinds.joinToString(" · ") { it.label }, size = 13)
            }
            Text(
                when {
                    option.installed -> "Abrir app"
                    option.packageName != null -> "Instalar"
                    else -> "Ver na web"
                },
                fontSize = 14.sp,
                color = if (option.installed) Palette.Accent else Palette.Muted,
            )
        }
    }
}

@Composable
internal fun SmallAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FocusCard(onClick = onClick, modifier = modifier.height(44.dp), shape = RoundedCornerShape(12.dp), color = Color(0xFF1F2630), focusedScale = 1.04f) {
        Text(text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp))
    }
}
