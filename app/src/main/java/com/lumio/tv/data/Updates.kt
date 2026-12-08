package com.lumio.tv.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

@Serializable
data class GhRelease(
    @SerialName("tag_name") val tag: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    val assets: List<GhAsset> = emptyList(),
)

@Serializable
data class GhAsset(
    val name: String,
    @SerialName("browser_download_url") val url: String,
    val size: Long = 0,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object NotConfigured : UpdateState
    data class UpToDate(val current: String) : UpdateState
    data class Available(val version: String, val notes: String, val apkUrl: String, val size: Long) : UpdateState
    data class Downloading(val version: String, val progress: Float) : UpdateState
    data class ReadyToInstall(val version: String, val file: File) : UpdateState
    data object NeedsInstallPermission : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** Verifica a última Release do repositório no GitHub, baixa o APK e chama o instalador do Android. */
class UpdateChecker(
    private val context: Context,
    private val client: OkHttpClient,
    private val json: Json,
    private val currentVersion: String,
) {

    suspend fun check(repo: String): UpdateState = withContext(Dispatchers.IO) {
        if (!Regex("^[\\w.-]+/[\\w.-]+$").matches(repo)) return@withContext UpdateState.NotConfigured
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                when {
                    resp.code == 404 -> UpdateState.Failed("Nenhuma Release publicada em $repo (ou o repositório é privado).")
                    !resp.isSuccessful -> UpdateState.Failed("GitHub respondeu ${resp.code}.")
                    else -> {
                        val release = json.decodeFromString(GhRelease.serializer(), resp.body!!.string())
                        val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                        when {
                            !isNewer(release.tag, currentVersion) -> UpdateState.UpToDate(currentVersion)
                            apk == null -> UpdateState.Failed("A Release ${release.tag} não tem um arquivo .apk anexado.")
                            else -> UpdateState.Available(release.tag, release.body.orEmpty(), apk.url, apk.size)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            UpdateState.Failed("Sem conexão com o GitHub: ${e.message}")
        }
    }

    suspend fun download(url: String, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "update.apk")
        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) error("Download falhou (${resp.code})")
            val body = resp.body ?: error("Download vazio")
            val total = body.contentLength().coerceAtLeast(1)
            body.byteStream().use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    var read: Int
                    var done = 0L
                    while (input.read(buf).also { read = it } >= 0) {
                        output.write(buf, 0, read)
                        done += read
                        onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        }
        out
    }

    fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    /** Abre a tela do Android onde o usuário permite este app instalar atualizações. */
    fun openInstallPermission() {
        runCatching {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun install(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    companion object {
        /** Compara "v1.10.0" com "1.9.2" número a número. */
        fun isNewer(remote: String, local: String): Boolean {
            fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V").split('.', '-', '+')
                .map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
            val r = parts(remote)
            val l = parts(local)
            for (i in 0 until maxOf(r.size, l.size)) {
                val a = r.getOrElse(i) { 0 }
                val b = l.getOrElse(i) { 0 }
                if (a != b) return a > b
            }
            return false
        }
    }
}
