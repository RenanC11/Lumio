package com.lumio.tv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lumio.tv.BuildConfig
import com.lumio.tv.LumioApp
import com.lumio.tv.data.AppStore
import com.lumio.tv.data.GamesAction
import com.lumio.tv.data.Match
import com.lumio.tv.data.MatchKind
import com.lumio.tv.data.Settings
import com.lumio.tv.data.Team
import com.lumio.tv.data.Title
import com.lumio.tv.data.TvApp
import com.lumio.tv.data.UpdateState
import com.lumio.tv.data.WatchOption
import com.lumio.tv.system.AutoStart
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val data: T) : Load<T>
    data class Error(val message: String) : Load<Nothing>
}

data class WhereToWatch(val title: Title, val options: Load<List<WatchOption>>, val link: String? = null)

sealed interface Screen {
    data object Home : Screen
    data object Games : Screen
    data class SettingsScreen(val section: Int = 0) : Screen
}

@OptIn(FlowPreview::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as LumioApp).container

    val hasTmdbKey = c.hasTmdbKey
    val currentVersion: String = BuildConfig.VERSION_NAME

    val settings: StateFlow<Settings> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val _installed = MutableStateFlow<List<TvApp>>(emptyList())
    val installed: StateFlow<List<TvApp>> = _installed

    /** Apps da tela principal: todos, ou só os escolhidos em Configurações, na ordem escolhida. */
    val homeApps: StateFlow<List<TvApp>> = combine(_installed, settings) { apps, s ->
        if (s.showAllApps) apps
        else s.visibleApps.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val screen = MutableStateFlow<Screen>(Screen.Home)

    /** Aba escolhida no layout Cinema (0 Início, 1 Filmes, 2 Séries); fica guardada ao abrir e fechar um título. */
    val cinemaTab = MutableStateFlow(0)

    private val _highlights = MutableStateFlow<Load<List<Title>>>(Load.Loading)
    val highlights: StateFlow<Load<List<Title>>> = _highlights

    private val _movies = MutableStateFlow<Load<List<Title>>>(Load.Loading)
    val movies: StateFlow<Load<List<Title>>> = _movies
    private val _shows = MutableStateFlow<Load<List<Title>>>(Load.Loading)
    val shows: StateFlow<Load<List<Title>>> = _shows

    /** Busca de filmes e séries (layout Cinema). */
    val titleQuery = MutableStateFlow("")
    private val _titleResults = MutableStateFlow<Load<List<Title>>?>(null)
    val titleResults: StateFlow<Load<List<Title>>?> = _titleResults

    private val _appTitles = MutableStateFlow<Load<List<Title>>?>(null)
    /** Títulos do serviço do app focado (barra lateral). null = app sem catálogo conhecido. */
    val appTitles: StateFlow<Load<List<Title>>?> = _appTitles
    private var appTitlesJob: Job? = null

    private val _detail = MutableStateFlow<WhereToWatch?>(null)
    val detail: StateFlow<WhereToWatch?> = _detail

    /** Jogo aberto na aba Jogos (janela com transmissão e escolha do app). */
    private val _matchDetail = MutableStateFlow<Match?>(null)
    val matchDetail: StateFlow<Match?> = _matchDetail

    private val _matches = MutableStateFlow<Load<List<Match>>>(Load.Loading)
    val matches: StateFlow<Load<List<Match>>> = _matches

    val teamQuery = MutableStateFlow("")
    private val _teamResults = MutableStateFlow<Load<List<Team>>>(Load.Ok(emptyList()))
    val teamResults: StateFlow<Load<List<Team>>> = _teamResults

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update

    val message = MutableStateFlow<String?>(null)

    private val _canAutoOpen = MutableStateFlow(true)
    /** false = falta a permissão "Exibir sobre outros apps" para o app se abrir sozinho. */
    val canAutoOpen: StateFlow<Boolean> = _canAutoOpen

    init {
        refreshApps()
        // Recarrega destaques quando muda "mais assistidos/recentes" ou a região
        viewModelScope.launch {
            settings.map { it.highlight to it.region }.distinctUntilChanged().collect { loadHighlights() }
        }
        // Busca de filmes e séries
        viewModelScope.launch {
            titleQuery.debounce(500).distinctUntilChanged().collect { q -> searchTitles(q) }
        }
        // Busca de times com espera de 400 ms entre as teclas
        viewModelScope.launch {
            teamQuery.debounce(400).distinctUntilChanged().collect { q -> searchTeams(q) }
        }
        // Verificação automática ao abrir
        viewModelScope.launch {
            val s = c.settings.settings.first()
            if (s.autoCheckUpdates) checkUpdates(silent = true)
        }
    }

    fun refreshApps() = viewModelScope.launch { _installed.value = c.apps.load() }

    // ---------- Abrir ao ligar ----------

    /** Chamado ao voltar para o app: revê a permissão e garante o serviço de "sair da espera". */
    fun onResume() {
        refreshApps()
        _canAutoOpen.value = AutoStart.canOpenFromBackground(getApplication<Application>())
        viewModelScope.launch {
            if (c.settings.settings.first().openOnWake) AutoStart.startWakeService(getApplication<Application>())
        }
    }

    fun setOpenOnBoot(on: Boolean) = updateSettings { it.copy(openOnBoot = on) }

    fun setOpenOnWake(on: Boolean) {
        updateSettings { it.copy(openOnWake = on) }
        if (on) AutoStart.startWakeService(getApplication<Application>()) else AutoStart.stopWakeService(getApplication<Application>())
    }

    fun requestAutoOpenPermission() {
        if (!AutoStart.openOverlaySettings(getApplication<Application>())) {
            message.value = "Este aparelho não tem a tela dessa permissão. Use o comando adb mostrado em Configurações › Sistema."
        }
    }

    // ---------- Navegação e apps ----------

    fun open(screen: Screen) { this.screen.value = screen }
    fun back(): Boolean {
        if (_detail.value != null) { _detail.value = null; return true }
        if (_matchDetail.value != null) { _matchDetail.value = null; return true }
        if (screen.value != Screen.Home) { screen.value = Screen.Home; return true }
        return false
    }

    fun launch(app: TvApp) {
        if (!c.apps.launch(app.packageName)) message.value = "Não foi possível abrir ${app.label}."
    }

    /** "Jogos": abre o app escolhido em Configurações ou a aba Jogos do launcher. */
    fun openGames() {
        val s = settings.value
        val pkg = s.gamesAppPackage
        if (s.gamesAction == GamesAction.APP && pkg != null && c.apps.launch(pkg)) return
        screen.value = Screen.Games
        loadMatches()
    }

    fun openSystemSettings() = c.apps.openSystemSettings()
    fun openHomeChooser() = c.apps.openHomeChooser()

    fun updateSettings(change: (Settings) -> Settings) = viewModelScope.launch { c.settings.update(change) }

    fun setAppVisible(pkg: String, visible: Boolean) = updateSettings { s ->
        val base = if (s.showAllApps) _installed.value.map { it.packageName } else s.visibleApps
        val list = if (visible) (base - pkg) + pkg else base - pkg
        s.copy(showAllApps = false, visibleApps = list)
    }

    fun moveApp(pkg: String, delta: Int) = updateSettings { s ->
        val list = s.visibleApps.toMutableList()
        val i = list.indexOf(pkg)
        val j = i + delta
        if (i < 0 || j !in list.indices) return@updateSettings s
        list.removeAt(i); list.add(j, pkg)
        s.copy(visibleApps = list)
    }

    // ---------- Filmes e séries (TMDB) ----------

    fun loadHighlights() = viewModelScope.launch {
        if (!hasTmdbKey) {
            val e = Load.Error("Falta a chave do TMDB (TMDB_API_KEY).")
            _highlights.value = e; _movies.value = e; _shows.value = e
            return@launch
        }
        _highlights.value = Load.Loading
        val s = settings.value
        _highlights.value = runCatching { c.tmdb.highlights(s.highlight, s.region) }
            .fold({ Load.Ok(it) }, { Load.Error("Não foi possível carregar filmes e séries.") })
        _movies.value = runCatching { c.tmdb.byType(com.lumio.tv.data.MediaType.MOVIE, s.highlight, s.region) }
            .fold({ Load.Ok(it) }, { Load.Error("Não foi possível carregar os filmes.") })
        _shows.value = runCatching { c.tmdb.byType(com.lumio.tv.data.MediaType.TV, s.highlight, s.region) }
            .fold({ Load.Ok(it) }, { Load.Error("Não foi possível carregar as séries.") })
    }

    private suspend fun searchTitles(q: String) {
        if (q.trim().length < 2 || !hasTmdbKey) { _titleResults.value = null; return }
        _titleResults.value = Load.Loading
        _titleResults.value = runCatching { c.tmdb.search(q.trim()) }
            .fold({ Load.Ok(it) }, { Load.Error("Erro na busca.") })
    }

    fun focusApp(app: TvApp?) {
        appTitlesJob?.cancel()
        if (app == null || !hasTmdbKey) { _appTitles.value = null; return }
        appTitlesJob = viewModelScope.launch {
            delay(300) // espera o foco parar antes de chamar a API
            _appTitles.value = Load.Loading
            val s = settings.value
            _appTitles.value = runCatching { c.tmdb.forApp(app.packageName, s.highlight, s.region) }
                .fold({ list -> list?.let { Load.Ok(it) } }, { Load.Error("Erro ao carregar") })
        }
    }

    fun showWhereToWatch(title: Title) = viewModelScope.launch {
        _detail.value = WhereToWatch(title, Load.Loading)
        val s = settings.value
        _detail.value = runCatching { c.tmdb.whereToWatch(title, s.region, _installed.value, s.preferredProviderId) }
            .fold(
                { (options, link) -> WhereToWatch(title, Load.Ok(options), link) },
                { WhereToWatch(title, Load.Error("Não foi possível ver onde assistir.")) }
            )
    }

    fun closeDetail() { _detail.value = null }

    fun openOption(option: WatchOption) {
        val pkg = option.packageName
        when {
            pkg != null && option.installed -> c.apps.launch(pkg)
            else -> _detail.value?.link?.let { c.apps.openUrl(it) } ?: run { message.value = "App de ${option.providerName} não encontrado." }
        }
    }

    /** Lojas instaladas no aparelho, para marcar qual está disponível na janela de instalar. */
    fun availableStores(): Set<AppStore> = c.apps.availableStores()

    fun installFrom(option: WatchOption, store: AppStore) {
        option.packageName?.let { c.apps.openStore(it, store) }
    }

    fun setPreferredProvider(option: WatchOption) {
        updateSettings { it.copy(preferredProviderId = option.providerId) }
        message.value = "${option.providerName} será sugerido primeiro."
    }

    fun playTrailer(title: Title) = viewModelScope.launch {
        val url = runCatching { c.tmdb.trailerUrl(title) }.getOrNull()
        if (url == null || !c.apps.openUrl(url)) message.value = "Trailer não disponível."
    }

    fun toggleWatchlist(title: Title) = updateSettings { s ->
        s.copy(watchlist = if (title.key in s.watchlist) s.watchlist - title.key else s.watchlist + title.key)
    }

    fun toggleWatched(title: Title) = updateSettings { s ->
        s.copy(watched = if (title.key in s.watched) s.watched - title.key else s.watched + title.key)
    }

    // ---------- Jogos (ESPN) ----------

    fun loadMatches() = viewModelScope.launch {
        val teams = settings.value.teams
        if (teams.isEmpty()) { _matches.value = Load.Ok(emptyList()); return@launch }
        _matches.value = Load.Loading
        _matches.value = runCatching { c.football.matchesFor(teams) }
            .fold({ Load.Ok(it) }, { Load.Error("Não foi possível carregar os jogos. Verifique a internet.") })
    }

    fun openMatch(match: Match) { _matchDetail.value = match }
    fun closeMatch() { _matchDetail.value = null }

    /** Abre o app escolhido para assistir ao jogo. */
    fun watchMatchIn(app: TvApp) {
        _matchDetail.value = null
        launch(app)
    }

    fun visibleKinds(s: Settings): Set<MatchKind> = buildSet {
        if (s.showLeagues) add(MatchKind.LEAGUE)
        if (s.showCups) add(MatchKind.CUP)
        if (s.showFriendlies) add(MatchKind.FRIENDLY)
    }

    private suspend fun searchTeams(q: String) {
        if (q.trim().length < 2) { _teamResults.value = Load.Ok(emptyList()); return }
        _teamResults.value = Load.Loading
        _teamResults.value = runCatching { c.football.searchTeams(q) }
            .fold({ Load.Ok(it) }, { Load.Error("Erro na busca.") })
    }

    fun toggleTeam(team: Team) = updateSettings { s ->
        s.copy(teams = if (s.teams.any { it.id == team.id }) s.teams.filterNot { it.id == team.id } else s.teams + team)
    }

    // ---------- Atualizações (GitHub Releases) ----------

    private fun repo(): String = settings.value.githubRepo.ifBlank { BuildConfig.GITHUB_REPO }

    fun checkUpdates(silent: Boolean = false) = viewModelScope.launch {
        _update.value = UpdateState.Checking
        val result = c.updates.check(repo())
        _update.value = if (silent && result !is UpdateState.Available) UpdateState.Idle else result
        if (result is UpdateState.Available) message.value = "Atualização ${result.version} disponível em Configurações."
    }

    fun downloadAndInstall() = viewModelScope.launch {
        val available = _update.value as? UpdateState.Available ?: return@launch
        if (!c.updates.canInstall()) {
            _update.value = UpdateState.NeedsInstallPermission
            c.updates.openInstallPermission()
            return@launch
        }
        _update.value = UpdateState.Downloading(available.version, 0f)
        runCatching {
            c.updates.download(available.apkUrl) { p -> _update.value = UpdateState.Downloading(available.version, p) }
        }.onSuccess { file ->
            _update.value = UpdateState.ReadyToInstall(available.version, file)
            c.updates.install(file)
        }.onFailure {
            _update.value = UpdateState.Failed("Falha no download: ${it.message}")
        }
    }

    fun installAgain() {
        (_update.value as? UpdateState.ReadyToInstall)?.let { c.updates.install(it.file) }
    }
}
