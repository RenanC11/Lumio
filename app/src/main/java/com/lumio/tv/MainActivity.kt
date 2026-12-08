package com.lumio.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.detail.WhereToWatchDialog
import com.lumio.tv.ui.games.GamesScreen
import com.lumio.tv.ui.home.HomeScreen
import com.lumio.tv.ui.settings.SettingsScreen
import com.lumio.tv.ui.theme.LumioTheme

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
    val context = LocalContext.current

    // Como tela inicial, "Voltar" na Home não sai do app
    BackHandler { vm.back() }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.message.value = null
        }
    }

    when (val s = screen) {
        Screen.Home -> HomeScreen(vm)
        Screen.Games -> GamesScreen(vm)
        is Screen.SettingsScreen -> SettingsScreen(vm, s.section)
    }

    detail?.let { WhereToWatchDialog(vm, it) }
}
