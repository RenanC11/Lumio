package com.lumio.tv.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.ACCENT_COLORS
import com.lumio.tv.data.AppTheme
import com.lumio.tv.data.GamesAction
import com.lumio.tv.data.HighlightMode
import com.lumio.tv.data.HomeLayout
import com.lumio.tv.data.UpdateState
import com.lumio.tv.ui.Load
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.home.BackgroundOptions
import com.lumio.tv.ui.theme.Chip
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.PrimaryButton
import com.lumio.tv.ui.theme.SectionTitle
import com.lumio.tv.ui.theme.ToggleRow

private val SECTIONS = listOf("Tela inicial", "Apps na tela principal", "Filmes e séries", "Jogos", "Atualizações", "Sistema")

@Composable
fun SettingsScreen(vm: MainViewModel, initialSection: Int) {
    var section by remember { mutableIntStateOf(initialSection.coerceIn(SECTIONS.indices)) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    Row(Modifier.fillMaxSize().background(Palette.Bg)) {
        Column(
            Modifier.width(260.dp).fillMaxHeight().background(Palette.Panel).padding(horizontal = 14.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Configurações", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp, bottom = 12.dp))
            SECTIONS.forEachIndexed { i, name ->
                FocusCard(
                    onClick = { section = i },
                    onFocused = { section = i },
                    modifier = Modifier.fillMaxWidth().height(48.dp).let { if (i == section) it.focusRequester(first) else it },
                    shape = RoundedCornerShape(12.dp),
                    color = if (i == section) Palette.CardFocused else Color.Transparent,
                    focusedScale = 1.03f,
                ) {
                    Text(name, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 14.dp))
                }
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 40.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (section) {
                0 -> homeSection(vm)
                1 -> appsSection(vm)
                2 -> moviesSection(vm)
                3 -> gamesSection(vm)
                4 -> updatesSection(vm)
                else -> systemSection(vm)
            }
        }
    }
}

// ---------- Tela inicial ----------

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.homeSection(vm: MainViewModel) {
    item { SectionTitle("Layout da tela inicial") }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeLayout.entries.forEach { layout ->
                Chip(layout.label, s.layout == layout, onClick = { vm.updateSettings { it.copy(layout = layout) } })
            }
        }
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        ToggleRow("Animação do logo ao abrir", s.showSplash, { vm.updateSettings { it.copy(showSplash = !it.showSplash) } }, modifier = Modifier.padding(top = 12.dp))
    }
    item { SectionTitle("Tom do fundo", Modifier.padding(top = 12.dp)) }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTheme.entries.forEach { theme ->
                ThemeSwatch(theme, selected = s.theme == theme) { vm.updateSettings { it.copy(theme = theme) } }
            }
        }
    }
    item { SectionTitle("Cor de destaque", Modifier.padding(top = 12.dp)) }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ACCENT_COLORS.forEach { (name, value) ->
                AccentSwatch(name, Color(value), selected = s.accent == value) { vm.updateSettings { it.copy(accent = value) } }
            }
        }
    }
    item { SectionTitle("Fundo (layout Ambiente + dock)", Modifier.padding(top = 12.dp)) }
    item { Box(Modifier.width(420.dp)) { BackgroundOptions(vm) } }
}

// ---------- Apps na tela principal ----------

private fun LazyListScope.appsSection(vm: MainViewModel) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle("Apps que aparecem na tela principal")
            Muted("Ligue os apps que devem aparecer. Use Subir/Descer para mudar a ordem.")
        }
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        ToggleRow(
            "Mostrar todos os apps instalados",
            checked = s.showAllApps,
            onToggle = {
                vm.updateSettings {
                    if (it.showAllApps) it.copy(showAllApps = false, visibleApps = vm.installed.value.map { a -> a.packageName })
                    else it.copy(showAllApps = true)
                }
            },
        )
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        val installed by vm.installed.collectAsStateWithLifecycle()
        // Escolhidos primeiro (na ordem), depois os ocultos em ordem alfabética
        val chosen = if (s.showAllApps) installed else s.visibleApps.mapNotNull { p -> installed.firstOrNull { it.packageName == p } }
        val hidden = if (s.showAllApps) emptyList() else installed.filter { it.packageName !in s.visibleApps }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (chosen + hidden).forEach { app ->
                val visible = s.showAllApps || app.packageName in s.visibleApps
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(40.dp)) {
                        app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                    }
                    ToggleRow(app.label, checked = visible, onToggle = { vm.setAppVisible(app.packageName, !visible) }, modifier = Modifier.weight(1f))
                    if (visible && !s.showAllApps) {
                        SmallButton("Subir") { vm.moveApp(app.packageName, -1) }
                        SmallButton("Descer") { vm.moveApp(app.packageName, +1) }
                    }
                }
            }
        }
    }
}

// ---------- Filmes e séries ----------

private fun LazyListScope.moviesSection(vm: MainViewModel) {
    item { SectionTitle("O que aparece nos fundos e destaques") }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HighlightMode.entries.forEach { m -> Chip(m.label, s.highlight == m, onClick = { vm.updateSettings { it.copy(highlight = m) } }) }
        }
    }
    item { SectionTitle("País (catálogo e serviços)", Modifier.padding(top = 12.dp)) }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("BR" to "Brasil", "PT" to "Portugal", "US" to "Estados Unidos").forEach { (code, name) ->
                Chip(name, s.region == code, onClick = { vm.updateSettings { it.copy(region = code) } })
            }
        }
    }
    item {
        if (!vm.hasTmdbKey) Muted("Atenção: o app foi gerado sem a chave do TMDB, então filmes e séries não vão carregar.", Modifier.padding(top = 12.dp))
    }
}

// ---------- Jogos ----------

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.gamesSection(vm: MainViewModel) {
    item { SectionTitle("Ao clicar em Jogos") }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("Abrir a aba Jogos do launcher", s.gamesAction == GamesAction.TAB, onClick = { vm.updateSettings { it.copy(gamesAction = GamesAction.TAB) } })
            Chip("Abrir um aplicativo específico", s.gamesAction == GamesAction.APP, onClick = { vm.updateSettings { it.copy(gamesAction = GamesAction.APP) } })
        }
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        val installed by vm.installed.collectAsStateWithLifecycle()
        if (s.gamesAction == GamesAction.APP) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Muted("Escolha o app que abre direto:")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    installed.forEach { app ->
                        Chip(app.label, s.gamesAppPackage == app.packageName, onClick = { vm.updateSettings { it.copy(gamesAppPackage = app.packageName) } })
                    }
                }
            }
        }
    }

    item { SectionTitle("Times que você segue", Modifier.padding(top = 12.dp)) }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        if (s.teams.isEmpty()) Muted("Nenhum time ainda. Pesquise abaixo.")
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.teams.forEach { team -> Chip("${team.name}  ×", selected = false, onClick = { vm.toggleTeam(team) }) }
        }
    }
    item {
        val query by vm.teamQuery.collectAsStateWithLifecycle()
        SearchField(query, onChange = { vm.teamQuery.value = it }, placeholder = "Pesquisar time ou seleção")
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        val results by vm.teamResults.collectAsStateWithLifecycle()
        when (val r = results) {
            is Load.Loading -> Muted("Buscando…")
            is Load.Error -> Muted(r.message)
            is Load.Ok -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                r.data.take(8).forEach { team ->
                    val following = s.teams.any { it.id == team.id }
                    FocusCard(
                        onClick = { vm.toggleTeam(team) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (following) Color(0xFF2A3445) else Palette.Card,
                        focusedScale = 1.02f,
                    ) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AsyncImage(model = team.logo, contentDescription = null, modifier = Modifier.size(30.dp))
                            Text(team.name, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (following) "Seguindo ✓" else "Seguir", fontSize = 14.sp, color = if (following) Palette.Accent else Palette.Muted)
                        }
                    }
                }
            }
        }
    }

    item { SectionTitle("Mostrar na aba Jogos", Modifier.padding(top = 12.dp)) }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleRow("Campeonatos", s.showLeagues, { vm.updateSettings { it.copy(showLeagues = !it.showLeagues) } })
            ToggleRow("Copas", s.showCups, { vm.updateSettings { it.copy(showCups = !it.showCups) } })
            ToggleRow("Amistosos", s.showFriendlies, { vm.updateSettings { it.copy(showFriendlies = !it.showFriendlies) } }, detail = "Inclui pré-temporada e amistosos de seleções")
        }
    }
}

// ---------- Atualizações ----------

private fun LazyListScope.updatesSection(vm: MainViewModel) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle("Atualizações pelo GitHub")
            Muted("Versão instalada: ${vm.currentVersion}")
        }
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Muted("Repositório (dono/repositório)")
            SearchField(
                s.githubRepo.ifBlank { com.lumio.tv.BuildConfig.GITHUB_REPO },
                onChange = { v -> vm.updateSettings { it.copy(githubRepo = v.trim()) } },
                placeholder = "ex.: seu-usuario/lumio",
            )
        }
    }
    item {
        val state by vm.update.collectAsStateWithLifecycle()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Muted(
                when (val u = state) {
                    UpdateState.Idle -> "Clique para procurar uma versão nova."
                    UpdateState.Checking -> "Verificando…"
                    UpdateState.NotConfigured -> "Preencha o repositório acima."
                    is UpdateState.UpToDate -> "Você já está na versão mais recente (${u.current})."
                    is UpdateState.Available -> "Nova versão ${u.version} disponível (${u.size / 1_000_000} MB)."
                    is UpdateState.Downloading -> "Baixando ${u.version}… ${(u.progress * 100).toInt()}%"
                    is UpdateState.ReadyToInstall -> "Download concluído. Confirme a instalação na tela do Android."
                    UpdateState.NeedsInstallPermission -> "Permita que o Lumio instale apps e clique em Baixar e instalar de novo."
                    is UpdateState.Failed -> u.message
                },
                size = 16,
            )
            (state as? UpdateState.Available)?.notes?.takeIf { it.isNotBlank() }?.let { Muted(it.take(600), size = 13) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("Verificar atualizações", onClick = { vm.checkUpdates() })
                when (state) {
                    is UpdateState.Available, UpdateState.NeedsInstallPermission ->
                        PrimaryButton("Baixar e instalar", onClick = {
                            if (state is UpdateState.NeedsInstallPermission) vm.checkUpdates() else vm.downloadAndInstall()
                        }, light = false)
                    is UpdateState.ReadyToInstall -> PrimaryButton("Instalar", onClick = { vm.installAgain() }, light = false)
                    else -> {}
                }
            }
        }
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        ToggleRow("Verificar automaticamente ao ligar", s.autoCheckUpdates, { vm.updateSettings { it.copy(autoCheckUpdates = !it.autoCheckUpdates) } })
    }
}

// ---------- Sistema ----------

private fun LazyListScope.systemSection(vm: MainViewModel) {
    item { SectionTitle("Abrir automaticamente") }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleRow(
                "Abrir o Lumio ao ligar o Fire Stick",
                s.openOnBoot,
                { vm.setOpenOnBoot(!s.openOnBoot) },
                detail = "Quando o aparelho é ligado na tomada ou reiniciado",
            )
            ToggleRow(
                "Abrir também ao sair do modo de espera",
                s.openOnWake,
                { vm.setOpenOnWake(!s.openOnWake) },
                detail = "Quando você liga a TV pelo controle",
            )
        }
    }
    item {
        val s by vm.settings.collectAsStateWithLifecycle()
        val canOpen by vm.canAutoOpen.collectAsStateWithLifecycle()
        if ((s.openOnBoot || s.openOnWake) && !canOpen) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF2A2318)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Falta uma permissão para o app se abrir sozinho", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Muted("Permita \"Exibir sobre outros apps\" para o Lumio. Se o botão não abrir nada, rode este comando no computador, com a TV conectada pelo adb:", size = 13)
                Text("adb shell appops set com.lumio.tv SYSTEM_ALERT_WINDOW allow", fontSize = 13.sp, color = Palette.Accent)
                PrimaryButton("Dar permissão", onClick = { vm.requestAutoOpenPermission() })
            }
        }
    }
    item { SectionTitle("Sistema", Modifier.padding(top = 12.dp)) }
    item { PrimaryButton("Definir Lumio como tela inicial (Android TV)", onClick = { vm.openHomeChooser() }) }
    item { PrimaryButton("Abrir configurações do Android", onClick = { vm.openSystemSettings() }, light = false) }
    item { PrimaryButton("Recarregar lista de apps", onClick = { vm.refreshApps() }, light = false) }
    item {
        Muted("Dados de filmes e séries fornecidos pelo TMDB. Este produto usa a API do TMDB, mas não é endossado nem certificado pelo TMDB. Onde assistir: JustWatch. Jogos: ESPN.", size = 12)
    }
}

// ---------- Componentes ----------

@Composable
private fun SmallButton(text: String, onClick: () -> Unit) {
    FocusCard(onClick = onClick, modifier = Modifier.height(44.dp), shape = RoundedCornerShape(12.dp), focusedScale = 1.05f) {
        Text(text, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center).padding(horizontal = 14.dp))
    }
}

/**
 * Caixa de texto que NÃO abre o teclado só de passar o foco por ela.
 * Mostra um botão; o teclado só abre quando você aperta OK nele.
 */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    var editing by remember { mutableStateOf(false) }
    var focusedOnce by remember { mutableStateOf(false) }
    var returnFocus by remember { mutableStateOf(false) }
    val fieldFocus = remember { FocusRequester() }
    val buttonFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun finish() {
        keyboard?.hide()
        editing = false
        focusedOnce = false
        returnFocus = true
    }

    if (!editing) {
        LaunchedEffect(returnFocus) {
            if (returnFocus) { runCatching { buttonFocus.requestFocus() }; returnFocus = false }
        }
        FocusCard(
            onClick = { editing = true },
            modifier = Modifier.fillMaxWidth().height(54.dp).focusRequester(buttonFocus),
            shape = RoundedCornerShape(14.dp),
            focusedScale = 1.02f,
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value.ifEmpty { placeholder },
                    fontSize = 17.sp,
                    color = if (value.isEmpty()) Palette.Muted else Palette.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("OK para digitar", fontSize = 13.sp, color = Palette.Muted)
            }
        }
    } else {
        LaunchedEffect(Unit) {
            runCatching { fieldFocus.requestFocus() }
            keyboard?.show()
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Palette.Text, fontSize = 18.sp),
            cursorBrush = SolidColor(Palette.Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { finish() }, onDone = { finish() }),
            modifier = Modifier.fillMaxWidth().height(54.dp)
                .focusRequester(fieldFocus)
                .onFocusChanged { state ->
                    if (state.isFocused) focusedOnce = true
                    else if (focusedOnce) { editing = false; focusedOnce = false; keyboard?.hide() }
                }
                .clip(RoundedCornerShape(14.dp))
                .background(Palette.Card)
                .border(BorderStroke(2.dp, Palette.Accent), RoundedCornerShape(14.dp)),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, fontSize = 16.sp, color = Palette.Muted)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun ThemeSwatch(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    FocusCard(
        onClick = onClick,
        modifier = Modifier.width(150.dp).height(84.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(theme.bg),
        focusedColor = Color(theme.cardFocused),
        focusedScale = 1.05f,
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.width(36.dp).height(20.dp).clip(RoundedCornerShape(5.dp)).background(Color(theme.card)))
                Box(Modifier.width(36.dp).height(20.dp).clip(RoundedCornerShape(5.dp)).background(Color(theme.cardFocused)))
            }
            Text(theme.label + if (selected) "  ✓" else "", fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun AccentSwatch(name: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FocusCard(
            onClick = onClick,
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            color = color,
            focusedColor = color,
            focusedScale = 1.15f,
        ) {
            if (selected) Text("✓", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0E1116), modifier = Modifier.align(Alignment.Center))
        }
        Text(name, fontSize = 12.sp, color = if (selected) Palette.Text else Palette.Muted)
    }
}
