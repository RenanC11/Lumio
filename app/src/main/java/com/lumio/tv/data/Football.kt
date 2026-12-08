package com.lumio.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/*
 * Jogos de futebol pelos endpoints públicos da ESPN (os mesmos que o site e o app deles usam).
 * Não precisam de chave. Não são uma API oficial/documentada: se a ESPN mudar algo,
 * ajuste os endereços ou os códigos de competição abaixo.
 *
 *   Times de uma liga:     site.api.espn.com/apis/site/v2/sports/soccer/{liga}/teams
 *   Agenda de um time:     .../soccer/{liga}/teams/{id}/schedule?fixture=true
 *   Jogos por data:        .../soccer/{liga}/scoreboard?dates=AAAAMMDD-AAAAMMDD
 */

private const val ESPN = "https://site.api.espn.com/apis/site/v2/sports/soccer"

/** Ligas usadas para montar a lista de times da busca. */
private val SEARCH_LEAGUES = linkedMapOf(
    "bra.1" to "Brasileirão Série A",
    "bra.2" to "Brasileirão Série B",
    "fifa.world" to "Seleções",
    "arg.1" to "Liga Argentina",
    "eng.1" to "Premier League",
    "esp.1" to "LaLiga",
    "ita.1" to "Serie A (Itália)",
    "ger.1" to "Bundesliga",
    "fra.1" to "Ligue 1",
    "por.1" to "Liga Portugal",
    "usa.1" to "MLS",
)

/** Torneios mundiais de clubes (Intercontinental, Mundial de Clubes) */
private val FIFA_CLUBS = listOf("fifa.intercontinental_cup", "fifa.cwc")
private val UEFA = listOf("uefa.champions", "uefa.europa", "uefa.europa.conf", "uefa.super_cup") + FIFA_CLUBS
private val CONMEBOL = listOf("conmebol.libertadores", "conmebol.sudamericana", "conmebol.recopa") + FIFA_CLUBS

/** Competições consultadas para cada time, conforme a liga onde ele foi encontrado. */
private val COMPETITIONS_BY_HOME: Map<String, List<String>> = mapOf(
    "bra.1" to listOf("bra.1", "bra.copa_do_brazil", "bra.camp.paulista", "bra.camp.carioca", "bra.camp.mineiro", "bra.camp.gaucho") + CONMEBOL,
    "bra.2" to listOf("bra.2", "bra.copa_do_brazil", "bra.camp.paulista", "bra.camp.carioca", "bra.camp.mineiro", "bra.camp.gaucho") + CONMEBOL,
    "arg.1" to listOf("arg.1", "arg.copa") + CONMEBOL,
    "eng.1" to listOf("eng.1", "eng.fa", "eng.league_cup") + UEFA,
    "esp.1" to listOf("esp.1", "esp.copa_del_rey") + UEFA,
    "ita.1" to listOf("ita.1", "ita.coppa_italia") + UEFA,
    "ger.1" to listOf("ger.1", "ger.dfb_pokal") + UEFA,
    "fra.1" to listOf("fra.1", "fra.coupe_de_france") + UEFA,
    "por.1" to listOf("por.1", "por.taca.portugal") + UEFA,
    "usa.1" to listOf("usa.1", "usa.open", "concacaf.champions"),
    "fifa.world" to listOf("fifa.world", "fifa.worldq.conmebol", "conmebol.america"),
)

/** Amistosos: buscados pela agenda por data, porque não aparecem na agenda do time. */
private const val CLUB_FRIENDLIES = "club.friendly"
private const val NATIONAL_FRIENDLIES = "fifa.friendly"

/**
 * Competições também buscadas pela agenda por data (próximos 60 dias), filtrando os times seguidos.
 * Torneios curtos às vezes não aparecem na agenda do time, então esta é uma segunda chance de achar o jogo.
 */
private val BY_DATE = listOf(CLUB_FRIENDLIES, NATIONAL_FRIENDLIES, "conmebol.recopa", "uefa.super_cup") + FIFA_CLUBS

/** Pede os dados em português e com as transmissões do Brasil. */
private const val BR = "lang=pt&region=br"

private val COMPETITION_NAMES = mapOf(
    "bra.1" to "Brasileirão Série A", "bra.2" to "Brasileirão Série B", "bra.copa_do_brazil" to "Copa do Brasil",
    "bra.camp.paulista" to "Paulistão", "bra.camp.carioca" to "Carioca", "bra.camp.mineiro" to "Mineiro", "bra.camp.gaucho" to "Gauchão",
    "conmebol.libertadores" to "Libertadores", "conmebol.sudamericana" to "Sul-Americana", "conmebol.america" to "Copa América",
    "arg.1" to "Liga Argentina", "arg.copa" to "Copa Argentina",
    "eng.1" to "Premier League", "eng.fa" to "FA Cup", "eng.league_cup" to "Copa da Liga Inglesa",
    "esp.1" to "LaLiga", "esp.copa_del_rey" to "Copa do Rei", "ita.1" to "Serie A", "ita.coppa_italia" to "Copa da Itália",
    "ger.1" to "Bundesliga", "ger.dfb_pokal" to "Copa da Alemanha", "fra.1" to "Ligue 1", "fra.coupe_de_france" to "Copa da França",
    "por.1" to "Liga Portugal", "por.taca.portugal" to "Taça de Portugal", "usa.1" to "MLS", "usa.open" to "US Open Cup",
    "concacaf.champions" to "Concachampions", "uefa.champions" to "Champions League", "uefa.europa" to "Liga Europa",
    "uefa.europa.conf" to "Conference League", "fifa.world" to "Copa do Mundo", "fifa.worldq.conmebol" to "Eliminatórias",
    CLUB_FRIENDLIES to "Amistoso", NATIONAL_FRIENDLIES to "Amistoso internacional",
    "fifa.intercontinental_cup" to "Copa Intercontinental", "fifa.cwc" to "Mundial de Clubes",
    "conmebol.recopa" to "Recopa Sul-Americana", "uefa.super_cup" to "Supercopa da UEFA",
)

enum class MatchKind(val label: String) { LEAGUE("Campeonato"), CUP("Copa"), FRIENDLY("Amistoso") }

data class Match(
    val id: String,
    val date: OffsetDateTime,
    val home: Team,
    val away: Team,
    val competition: String,
    val kind: MatchKind,
    val venue: String?,
    /** Canais/serviços que transmitem, quando a ESPN informa (ex.: "ESPN", "Disney+"). */
    val broadcasts: List<String> = emptyList(),
)

class FootballRepository(private val client: OkHttpClient, private val json: Json) {

    private var allTeams: List<Team>? = null
    private var cache: Pair<Long, List<Match>>? = null
    private var cacheKey: Set<String> = emptySet()

    // ---------- Busca de times ----------

    /** Procura entre os times das principais ligas (lista baixada uma vez e guardada). */
    suspend fun searchTeams(query: String): List<Team> {
        val q = query.normalized()
        if (q.length < 2) return emptyList()
        val teams = allTeams ?: loadAllTeams().also { allTeams = it }
        return teams.filter { it.name.normalized().contains(q) }
            .sortedBy { if (it.name.normalized().startsWith(q)) 0 else 1 }
            .take(12)
    }

    private suspend fun loadAllTeams(): List<Team> = coroutineScope {
        SEARCH_LEAGUES.keys.map { league ->
            async {
                val root = getJson("$ESPN/$league/teams?$BR") ?: return@async emptyList()
                val teams = root.obj("sports")?.arr()?.firstOrNull()?.obj("leagues")?.arr()?.firstOrNull()?.obj("teams")?.arr().orEmpty()
                teams.mapNotNull { entry ->
                    val t = entry.obj("team") as? JsonObject ?: return@mapNotNull null
                    val id = t.str("id") ?: return@mapNotNull null
                    val name = t.str("displayName") ?: return@mapNotNull null
                    Team(id = id, name = name, logo = t.logo(), league = league)
                }
            }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    // ---------- Jogos ----------

    /** Próximos jogos de todos os times seguidos, em todas as competições, inclusive amistosos. Guarda por 30 min. */
    suspend fun matchesFor(teams: List<Team>): List<Match> {
        val key = teams.map { it.id }.toSet()
        cache?.let { (time, list) ->
            if (key == cacheKey && System.currentTimeMillis() - time < 30 * 60 * 1000) return list
        }
        val result = coroutineScope {
            val perTeam = teams.map { team ->
                async {
                    val comps = COMPETITIONS_BY_HOME[team.league] ?: listOfNotNull(team.league)
                    comps.map { comp -> async { schedule(comp, team.id) } }.awaitAll().flatten()
                }
            }
            val friendlies = BY_DATE.map { comp ->
                async { scoreboard(comp).filter { m -> m.home.id in key || m.away.id in key } }
            }
            (perTeam + friendlies).awaitAll().flatten()
        }
        val now = OffsetDateTime.now().minusHours(3)
        // O mesmo jogo pode vir de duas buscas: junta e soma as transmissões encontradas
        val list = result.filter { it.date.isAfter(now) }
            .groupBy { it.id }
            .map { (_, same) -> same.first().copy(broadcasts = same.flatMap { it.broadcasts }.distinct()) }
            .sortedBy { it.date }
        cache = System.currentTimeMillis() to list
        cacheKey = key
        return list
    }

    private suspend fun schedule(comp: String, teamId: String): List<Match> {
        val root = getJson("$ESPN/$comp/teams/$teamId/schedule?fixture=true&$BR") ?: return emptyList()
        return root.obj("events")?.arr().orEmpty().mapNotNull { it.toMatch(comp) }
    }

    private suspend fun scoreboard(comp: String): List<Match> {
        val fmt = DateTimeFormatter.BASIC_ISO_DATE
        val from = LocalDate.now().format(fmt)
        val to = LocalDate.now().plusDays(60).format(fmt)
        val root = getJson("$ESPN/$comp/scoreboard?dates=$from-$to&limit=500&$BR") ?: return emptyList()
        return root.obj("events")?.arr().orEmpty().mapNotNull { it.toMatch(comp) }
    }

    private fun JsonElement.toMatch(comp: String): Match? {
        val e = this as? JsonObject ?: return null
        val id = e.str("id") ?: return null
        val competition = e.obj("competitions")?.arr()?.firstOrNull() as? JsonObject
        val date = parseDate(e.str("date") ?: competition?.str("date") ?: return null) ?: return null
        val competitors = competition?.obj("competitors")?.arr().orEmpty().mapNotNull { it as? JsonObject }
        fun side(which: String): Team? {
            val c = competitors.firstOrNull { it.str("homeAway") == which } ?: return null
            val t = c.obj("team") as? JsonObject ?: return null
            return Team(id = t.str("id") ?: return null, name = t.str("displayName") ?: t.str("name") ?: return null, logo = t.logo())
        }
        val home = side("home") ?: return null
        val away = side("away") ?: return null
        return Match(
            id = id,
            date = date,
            home = home,
            away = away,
            competition = COMPETITION_NAMES[comp] ?: comp,
            kind = classify(comp),
            venue = (competition?.obj("venue") as? JsonObject)?.str("fullName"),
            broadcasts = competition?.let { broadcastsOf(it) }.orEmpty(),
        )
    }

    /** Lê "broadcasts" (listas de nomes) e "geoBroadcasts" (mídia por região) do jogo. */
    private fun broadcastsOf(competition: JsonObject): List<String> {
        val names = mutableListOf<String>()
        competition.obj("broadcasts")?.arr().orEmpty().forEach { b ->
            (b.obj("names") as? JsonArray)?.forEach { n -> runCatching { n.jsonPrimitive.contentOrNull }.getOrNull()?.let(names::add) }
        }
        competition.obj("geoBroadcasts")?.arr().orEmpty().forEach { g ->
            ((g.obj("media") as? JsonObject)?.str("shortName"))?.let(names::add)
        }
        return names.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun classify(comp: String): MatchKind = when {
        "friendly" in comp -> MatchKind.FRIENDLY
        listOf("copa", "cup", ".fa", "pokal", "coupe", "coppa", "taca", "libertadores", "sudamericana",
            "champions", "europa", "america", "open", "fifa.world", "cwc", "recopa", "intercontinental").any { it in comp } -> MatchKind.CUP
        else -> MatchKind.LEAGUE
    }

    // ---------- Utilidades ----------

    private suspend fun getJson(url: String): JsonObject? = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                json.parseToJsonElement(resp.body!!.string()) as? JsonObject
            }
        }.getOrNull()
    }

    private fun parseDate(s: String): OffsetDateTime? =
        runCatching { OffsetDateTime.parse(s) }.getOrNull()
            ?: runCatching { Instant.parse(s).atOffset(ZoneOffset.UTC) }.getOrNull()
}

private fun JsonElement.obj(key: String): JsonElement? = (this as? JsonObject)?.get(key)
private fun JsonElement.arr(): List<JsonElement>? = (this as? JsonArray)?.toList()
private fun JsonObject.str(key: String): String? = runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()
private fun JsonObject.logo(): String? =
    str("logo") ?: runCatching { this["logos"]?.jsonArray?.firstOrNull()?.jsonObject?.get("href")?.jsonPrimitive?.contentOrNull }.getOrNull()

private fun String.normalized(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().trim()
