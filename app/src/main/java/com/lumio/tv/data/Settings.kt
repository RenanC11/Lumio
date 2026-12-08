package com.lumio.tv.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class HomeLayout(val label: String) {
    GRID("Grade de apps"),
    ROWS("Linhas estilo streaming"),
    SIDEBAR("Barra lateral + prévia"),
    DOCK("Ambiente + dock"),
    CINEMA("Cinema (pôsteres)"),
}

enum class HighlightMode(val label: String) { TOP("Mais assistidos"), NEW("Mais recentes") }

enum class GamesAction { TAB, APP }

/** Tons de fundo do app: fundo, painel lateral, cartão, cartão em foco. */
enum class AppTheme(val label: String, val bg: Long, val panel: Long, val card: Long, val cardFocused: Long) {
    NOITE("Azul noite", 0xFF0E1116, 0xFF12161D, 0xFF171C24, 0xFF232B38),
    PRETO("Preto", 0xFF000000, 0xFF0A0A0A, 0xFF151515, 0xFF262626),
    GRAFITE("Grafite", 0xFF1B1D21, 0xFF22252A, 0xFF2A2E34, 0xFF3A3F47),
    ROXO("Roxo escuro", 0xFF120E1A, 0xFF18121F, 0xFF211A2B, 0xFF302640),
}

/** Cores de destaque oferecidas em Configurações › Tela inicial. */
val ACCENT_COLORS: List<Pair<String, Long>> = listOf(
    "Azul" to 0xFF6C8CFF, "Verde-água" to 0xFF2EC4A6, "Âmbar" to 0xFFFFB547, "Laranja" to 0xFFFF8A3D,
    "Rosa" to 0xFFFF5C8A, "Lilás" to 0xFFA78BFA, "Limão" to 0xFFE8F45A, "Branco" to 0xFFF4F1EA,
)

enum class BackgroundKind(val label: String) { ANIMATED("Fundo animado"), COLOR("Cor sólida"), PHOTO("Foto") }

@Serializable
/** Time seguido. id = código do time na ESPN; league = liga onde ele foi encontrado na busca. */
data class Team(val id: String, val name: String, val logo: String? = null, val league: String? = null)

@Serializable
data class Settings(
    val layout: HomeLayout = HomeLayout.GRID,
    val theme: AppTheme = AppTheme.NOITE,
    val accent: Long = 0xFF6C8CFF,
    /** Animação do logo ao abrir o app. */
    val showSplash: Boolean = true,
    /** Apps que aparecem na tela principal, na ordem escolhida. Vazio + showAllApps = todos. */
    val showAllApps: Boolean = true,
    val visibleApps: List<String> = emptyList(),
    val highlight: HighlightMode = HighlightMode.TOP,
    val region: String = "BR",
    val gamesAction: GamesAction = GamesAction.TAB,
    val gamesAppPackage: String? = null,
    val teams: List<Team> = emptyList(),
    val showLeagues: Boolean = true,
    val showCups: Boolean = true,
    val showFriendlies: Boolean = true,
    val background: BackgroundKind = BackgroundKind.ANIMATED,
    val photoUri: String? = null,
    val githubRepo: String = "",
    val autoCheckUpdates: Boolean = true,
    /** Abrir o app quando o aparelho liga (tomada/reinício). */
    val openOnBoot: Boolean = false,
    /** Abrir o app quando a TV sai do modo de espera (ligar pelo controle). */
    val openOnWake: Boolean = false,
    val preferredProviderId: Int? = null,
    val watchlist: List<String> = emptyList(),
    val watched: List<String> = emptyList(),
)

private val Context.dataStore by preferencesDataStore(name = "settings")
private val KEY = stringPreferencesKey("settings_json")

class SettingsRepository(private val context: Context, private val json: Json) {

    val settings: Flow<Settings> = context.dataStore.data.map { prefs ->
        prefs[KEY]?.let { runCatching { json.decodeFromString(Settings.serializer(), it) }.getOrNull() } ?: Settings()
    }

    suspend fun update(change: (Settings) -> Settings) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY]?.let { runCatching { json.decodeFromString(Settings.serializer(), it) }.getOrNull() } ?: Settings()
            prefs[KEY] = json.encodeToString(Settings.serializer(), change(current))
        }
    }
}
