package com.lumio.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.data.HomeLayout
import com.lumio.tv.ui.detail.TitleDetailScreen
import com.lumio.tv.ui.detail.WhereToWatchDialog
import com.lumio.tv.ui.games.GamesScreen
import com.lumio.tv.ui.home.HomeScreen
import com.lumio.tv.ui.settings.SettingsScreen
import com.lumio.tv.ui.splash.LumioSplash
import com.lumio.tv.ui.theme.LumioTheme
import com.lumio.tv.ui.theme.Palette

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LumioTheme { App(vm) } }
    }

    override fun onResume() {
        super.onResume()
        // Apps podem ter sido instalados/removidos enquanto estávamos fora; revê permissões
        vm.onResume()
    }
}

@Composable
private fun App(vm: MainViewModel) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val detail by vm.detail.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Cores escolhidas em Configurações
    LaunchedEffect(settings.theme, settings.accent) { Palette.apply(settings.theme, settings.accent) }

    // Como tela inicial, "Voltar" na Home não sai do app
    BackHandler { vm.back() }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.message.value = null
        }
    }

    // A animação do logo roda uma vez quando o app é aberto (não a cada volta para a tela)
    var splashDone by rememberSaveable { mutableStateOf(false) }

    // Página do título em tela cheia (layout Cinema): a tela de baixo sai, para o foco não ir parar nela
    val fullDetail = detail != null && settings.layout == HomeLayout.CINEMA

    Box(Modifier.fillMaxSize()) {
        if (!fullDetail) when (val s = screen) {
            Screen.Home -> HomeScreen(vm)
            Screen.Games -> GamesScreen(vm)
            is Screen.SettingsScreen -> SettingsScreen(vm, s.section)
        }

        // No layout Cinema o título abre em tela cheia; nos outros, numa janela
        detail?.let {
            if (settings.layout == HomeLayout.CINEMA) TitleDetailScreen(vm, it) else WhereToWatchDialog(vm, it)
        }

        if (!splashDone && settings.showSplash) {
            LumioSplash(onFinished = { splashDone = true })
        }
    }
}
