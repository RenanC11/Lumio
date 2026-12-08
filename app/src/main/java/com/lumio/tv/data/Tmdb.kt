package com.lumio.tv.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.time.LocalDate

// ---------- API (https://developer.themoviedb.org/reference) ----------

interface TmdbApi {
    @GET("trending/all/week")
    suspend fun trending(@Query("language") language: String = "pt-BR"): TmdbPage

    /** Em alta da semana só de filmes ("movie") ou só de séries ("tv"). */
    @GET("trending/{type}/week")
    suspend fun trendingByType(@Path("type") type: String, @Query("language") language: String = "pt-BR"): TmdbPage

    /** Busca de filmes e séries pelo nome. */
    @GET("search/multi")
    suspend fun search(@Query("query") query: String, @Query("language") language: String = "pt-BR"): TmdbPage

    @GET("movie/now_playing")
    suspend fun nowPlaying(@Query("region") region: String, @Query("language") language: String = "pt-BR"): TmdbPage

    @GET("tv/on_the_air")
    suspend fun onTheAir(@Query("language") language: String = "pt-BR"): TmdbPage

    /** Títulos de um serviço específico (ex.: o app focado na barra lateral). */
    @GET("discover/{type}")
    suspend fun discoverByProvider(
        @Path("type") type: String,
        @Query("with_watch_providers") providerId: Int,
        @Query("watch_region") region: String,
        @Query("sort_by") sortBy: String,
        @Query("language") language: String = "pt-BR",
    ): TmdbPage

    @GET("{type}/{id}/watch/providers")
    suspend fun providers(@Path("type") type: String, @Path("id") id: Int): ProvidersResponse

    @GET("{type}/{id}/videos")
    suspend fun videos(@Path("type") type: String, @Path("id") id: Int, @Query("language") language: String): VideosResponse
}

@Serializable
data class TmdbPage(val results: List<TmdbItem> = emptyList())

@Serializable
data class TmdbItem(
    val id: Int,
    @SerialName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
)

@Serializable
data class ProvidersResponse(val results: Map<String, CountryProviders> = emptyMap())

@Serializable
data class CountryProviders(
    val link: String? = null,
    val flatrate: List<TmdbProvider> = emptyList(),
    val ads: List<TmdbProvider> = emptyList(),
    val free: List<TmdbProvider> = emptyList(),
    val rent: List<TmdbProvider> = emptyList(),
    val buy: List<TmdbProvider> = emptyList(),
)

@Serializable
data class TmdbProvider(
    @SerialName("provider_id") val id: Int,
    @SerialName("provider_name") val name: String,
    @SerialName("logo_path") val logoPath: String? = null,
)

@Serializable
data class VideosResponse(val results: List<TmdbVideo> = emptyList())

@Serializable
data class TmdbVideo(val key: String, val site: String, val type: String)

// ---------- Modelo usado pelas telas ----------

enum class MediaType(val api: String, val label: String) { MOVIE("movie", "Filme"), TV("tv", "Série") }

data class Title(
    val id: Int,
    val type: MediaType,
    val name: String,
    val overview: String,
    val backdropUrl: String?,
    val posterUrl: String?,
    val date: String?,
) {
    val key: String get() = "${type.api}:$id"
}

enum class OfferKind(val label: String) {
    SUBSCRIPTION("Incluso na assinatura"), ADS("Grátis com anúncios"), FREE("Grátis"), RENT("Alugar"), BUY("Comprar")
}

data class WatchOption(
    val providerId: Int,
    val providerName: String,
    val logoUrl: String?,
    val kinds: List<OfferKind>,
    /** Pacote do app Android TV correspondente, se conhecido ou encontrado entre os instalados. */
    val packageName: String?,
    val installed: Boolean,
)

/**
 * IDs de serviço do TMDB -> pacote do app para Android TV.
 * Confira/complete esta lista: os IDs vêm de GET /watch/providers/movie?watch_region=BR.
 * Quando um serviço não está aqui, o app tenta achar pelo nome entre os apps instalados.
 */
val PROVIDER_PACKAGES: Map<Int, String> = mapOf(
    8 to "com.netflix.ninja",                        // Netflix
    119 to "com.amazon.amazonvideo.livingroom",      // Prime Video
    337 to "com.disney.disneyplus",                  // Disney+
    1899 to "com.wbd.stream",                        // Max
    307 to "com.globo.globotv",                      // Globoplay
    350 to "com.apple.atve.androidtv.appletv",       // Apple TV+
    531 to "com.cbs.ott",                            // Paramount+
    283 to "com.crunchyroll.crunchyroid",            // Crunchyroll
    192 to "com.google.android.youtube.tv",          // YouTube
    3 to "com.google.android.videos",                // Google Play Filmes
)

private const val IMG = "https://image.tmdb.org/t/p/"

class TmdbRepository(private val api: TmdbApi, private val apps: InstalledAppsRepository) {

    private fun TmdbItem.toTitle(fallback: MediaType? = null): Title? {
        val type = when (mediaType) {
            "movie" -> MediaType.MOVIE
            "tv" -> MediaType.TV
            null -> fallback ?: return null
            else -> return null // "person" etc.
        }
        return Title(
            id = id,
            type = type,
            name = title ?: name ?: return null,
            overview = overview.orEmpty(),
            backdropUrl = backdropPath?.let { "${IMG}w1280$it" },
            posterUrl = posterPath?.let { "${IMG}w342$it" },
            date = releaseDate ?: firstAirDate,
        )
    }

    suspend fun highlights(mode: HighlightMode, region: String): List<Title> = when (mode) {
        HighlightMode.TOP -> api.trending().results.mapNotNull { it.toTitle() }
        HighlightMode.NEW -> {
            val movies = api.nowPlaying(region).results.mapNotNull { it.toTitle(MediaType.MOVIE) }
            val shows = api.onTheAir().results.mapNotNull { it.toTitle(MediaType.TV) }
            (movies + shows).sortedByDescending { it.date.orEmpty() }
        }
    }

    /** Só filmes ou só séries: em alta da semana, ou lançamentos. */
    suspend fun byType(type: MediaType, mode: HighlightMode, region: String): List<Title> = when (mode) {
        HighlightMode.TOP -> api.trendingByType(type.api).results.mapNotNull { it.toTitle(type) }
        HighlightMode.NEW -> when (type) {
            MediaType.MOVIE -> api.nowPlaying(region).results.mapNotNull { it.toTitle(MediaType.MOVIE) }
            MediaType.TV -> api.onTheAir().results.mapNotNull { it.toTitle(MediaType.TV) }
        }.sortedByDescending { it.date.orEmpty() }
    }

    suspend fun search(query: String): List<Title> =
        api.search(query).results.mapNotNull { it.toTitle() }.filter { it.posterUrl != null || it.backdropUrl != null }

    /** Títulos do serviço ligado a um app (Netflix, Globoplay...), ou null se o app não é de streaming conhecido. */
    suspend fun forApp(pkg: String, mode: HighlightMode, region: String): List<Title>? {
        val providerId = PROVIDER_PACKAGES.entries.firstOrNull { it.value == pkg }?.key ?: return null
        val sort = if (mode == HighlightMode.TOP) "popularity.desc" else "primary_release_date.desc"
        val movies = api.discoverByProvider("movie", providerId, region, sort).results
            .mapNotNull { it.toTitle(MediaType.MOVIE) }
            .filter { mode == HighlightMode.TOP || (it.date ?: "9999") <= LocalDate.now().toString() }
        val shows = api.discoverByProvider("tv", providerId, region, if (mode == HighlightMode.TOP) "popularity.desc" else "first_air_date.desc").results
            .mapNotNull { it.toTitle(MediaType.TV) }
            .filter { mode == HighlightMode.TOP || (it.date ?: "9999") <= LocalDate.now().toString() }
        return (movies.take(10) + shows.take(10)).let { list ->
            if (mode == HighlightMode.NEW) list.sortedByDescending { it.date.orEmpty() } else list
        }
    }

    suspend fun whereToWatch(title: Title, region: String, installed: List<TvApp>, preferredId: Int?): Pair<List<WatchOption>, String?> {
        val country = api.providers(title.type.api, title.id).results[region] ?: return emptyList<WatchOption>() to null
        val byId = linkedMapOf<Int, Pair<TmdbProvider, MutableList<OfferKind>>>()
        fun add(list: List<TmdbProvider>, kind: OfferKind) = list.forEach { p ->
            byId.getOrPut(p.id) { p to mutableListOf() }.second.add(kind)
        }
        add(country.flatrate, OfferKind.SUBSCRIPTION)
        add(country.ads, OfferKind.ADS)
        add(country.free, OfferKind.FREE)
        add(country.rent, OfferKind.RENT)
        add(country.buy, OfferKind.BUY)

        val options = byId.values.map { (p, kinds) ->
            val pkg = PROVIDER_PACKAGES[p.id] ?: installed.firstOrNull { app ->
                val a = app.label.lowercase()
                val n = p.name.lowercase().removeSuffix(" plus").replace("+", "").trim()
                a.contains(n) || n.contains(a)
            }?.packageName
            WatchOption(
                providerId = p.id,
                providerName = p.name,
                logoUrl = p.logoPath?.let { "${IMG}w92$it" },
                kinds = kinds,
                packageName = pkg,
                installed = pkg != null && apps.isInstalled(pkg),
            )
        }.sortedWith(compareByDescending<WatchOption> { it.providerId == preferredId }.thenByDescending { it.installed })
        return options to country.link
    }

    suspend fun trailerUrl(title: Title): String? {
        val pt = runCatching { api.videos(title.type.api, title.id, "pt-BR").results }.getOrDefault(emptyList())
        val en = if (pt.none { it.site == "YouTube" }) runCatching { api.videos(title.type.api, title.id, "en-US").results }.getOrDefault(emptyList()) else emptyList()
        val video = (pt + en).filter { it.site == "YouTube" }.let { list -> list.firstOrNull { it.type == "Trailer" } ?: list.firstOrNull() }
        return video?.let { "https://www.youtube.com/watch?v=${it.key}" }
    }
}
