package com.lumio.tv

import android.app.Application
import com.lumio.tv.data.FootballRepository
import com.lumio.tv.data.InstalledAppsRepository
import com.lumio.tv.data.SettingsRepository
import com.lumio.tv.data.TmdbApi
import com.lumio.tv.data.TmdbRepository
import com.lumio.tv.data.UpdateChecker
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class LumioApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Liga todas as peças: configurações, apps instalados, TMDB, ESPN (jogos) e GitHub. */
class AppContainer(app: Application) {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    private val baseClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val hasTmdbKey = BuildConfig.TMDB_API_KEY.isNotBlank()

    private val tmdbClient = baseClient.newBuilder().addInterceptor { chain ->
        val req = chain.request()
        val url = req.url.newBuilder().addQueryParameter("api_key", BuildConfig.TMDB_API_KEY).build()
        chain.proceed(req.newBuilder().url(url).build())
    }.build()

    private val converter = json.asConverterFactory("application/json".toMediaType())

    private val tmdbApi: TmdbApi = Retrofit.Builder()
        .baseUrl("https://api.themoviedb.org/3/")
        .client(tmdbClient)
        .addConverterFactory(converter)
        .build()
        .create(TmdbApi::class.java)

    val settings = SettingsRepository(app, json)
    val apps = InstalledAppsRepository(app)
    val tmdb = TmdbRepository(tmdbApi, apps)
    val football = FootballRepository(baseClient, json) // ESPN, sem chave
    val updates = UpdateChecker(app, baseClient, json, BuildConfig.VERSION_NAME)
}
