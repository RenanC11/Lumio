package com.lumio.tv.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lumio.tv.MainActivity
import com.lumio.tv.LumioApp
import com.lumio.tv.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Abre o Lumio quando o Fire Stick / Android TV liga.
 *
 * - Ao ligar na tomada ou reiniciar: BootReceiver (BOOT_COMPLETED).
 * - Ao sair do modo de espera (ligar pelo controle): WakeService escuta SCREEN_ON.
 *
 * A partir do Android 10 (Fire OS 8), um app só pode se abrir sozinho se tiver a permissão
 * "Exibir sobre outros apps" (SYSTEM_ALERT_WINDOW). Sem ela, o Android ignora a abertura.
 */
object AutoStart {

    fun openApp(context: Context) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        runCatching { context.startActivity(intent) }
    }

    fun canOpenFromBackground(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)

    /** Tenta abrir a tela da permissão. Retorna false se o aparelho não tem essa tela (comum no Fire TV). */
    fun openOverlaySettings(context: Context): Boolean = try {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (e: ActivityNotFoundException) {
        false
    }

    fun startWakeService(context: Context) {
        runCatching { ContextCompat.startForegroundService(context, Intent(context, WakeService::class.java)) }
    }

    fun stopWakeService(context: Context) {
        runCatching { context.stopService(Intent(context, WakeService::class.java)) }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val s = (app as LumioApp).container.settings.settings.first()
                if (s.openOnWake) AutoStart.startWakeService(app)
                if (s.openOnBoot) {
                    delay(2500) // deixa a tela inicial da Amazon terminar de carregar antes
                    AutoStart.openApp(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Serviço leve que fica rodando só para perceber quando a TV sai do modo de espera. */
class WakeService : Service() {

    private val handler = Handler(Looper.getMainLooper())

    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) {
                handler.postDelayed({ AutoStart.openApp(applicationContext) }, 1500)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        ContextCompat.registerReceiver(this, screenOn, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOn) }
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAsForeground() {
        val channelId = "abrir_ao_ligar"
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(channelId, "Abrir ao ligar a TV", NotificationManager.IMPORTANCE_MIN))
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Lumio")
            .setContentText("Abre automaticamente quando a TV liga")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }
}
