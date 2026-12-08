package com.lumio.tv.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TvApp(
    val packageName: String,
    val label: String,
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
)

enum class AppStore(val label: String) {
    PLAY("Play Store"),
    AMAZON("Amazon Appstore");

    fun appUri(pkg: String) = when (this) {
        PLAY -> "market://details?id=$pkg"
        AMAZON -> "amzn://apps/android?p=$pkg"
    }

    fun webUrl(pkg: String) = when (this) {
        PLAY -> "https://play.google.com/store/apps/details?id=$pkg"
        AMAZON -> "https://www.amazon.com.br/gp/mas/dl/android?p=$pkg"
    }
}

/** Lê os apps instalados na TV e abre cada um. */
class InstalledAppsRepository(private val context: Context) {

    suspend fun load(): List<TvApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val leanback = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0
        )
        val phone = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        (leanback + phone)
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val ai = info.activityInfo
                val banner = runCatching {
                    (ai.loadBanner(pm) ?: ai.applicationInfo.loadBanner(pm))?.toBitmap(320, 180)?.asImageBitmap()
                }.getOrNull()
                val icon = runCatching { info.loadIcon(pm).toBitmap(128, 128).asImageBitmap() }.getOrNull()
                TvApp(ai.packageName, info.loadLabel(pm).toString(), banner, icon)
            }
            .sortedBy { it.label.lowercase() }
    }

    fun isInstalled(pkg: String): Boolean =
        context.packageManager.getLeanbackLaunchIntentForPackage(pkg) != null ||
            context.packageManager.getLaunchIntentForPackage(pkg) != null

    fun launch(pkg: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent); true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    /** Lojas instaladas neste aparelho (Fire TV costuma ter só a Amazon; Android TV, só a Play Store). */
    fun availableStores(): Set<AppStore> = AppStore.entries.filter { store ->
        Intent(Intent.ACTION_VIEW, Uri.parse(store.appUri("com.example"))).resolveActivity(context.packageManager) != null
    }.toSet()

    /** Abre a página do app na loja escolhida; se a loja não estiver instalada, abre a página na web. */
    fun openStore(pkg: String, store: AppStore) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(store.appUri(pkg))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            openUrl(store.webUrl(pkg))
        }
    }

    fun openUrl(url: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (e: ActivityNotFoundException) {
        false
    }

    fun openSystemSettings() {
        runCatching {
            context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openHomeChooser() {
        val home = Intent(android.provider.Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(home)
        } catch (e: ActivityNotFoundException) {
            openSystemSettings()
        }
    }
}
