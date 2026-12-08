package com.lumio.tv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.theme.AppArt
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.GamesArt
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.SettingsButton
import com.lumio.tv.ui.theme.clock
import com.lumio.tv.ui.theme.greeting
import com.lumio.tv.ui.theme.longDate
import com.lumio.tv.ui.theme.rememberNow

/** Layout 1: grade de apps grandes. */
@Composable
fun GridHome(vm: MainViewModel) {
    val apps by vm.homeApps.collectAsStateWithLifecycle()
    val now by rememberNow()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    Column(
        Modifier.fillMaxSize().background(Palette.Bg).padding(horizontal = 56.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Muted(now.longDate(), size = 16)
                Text(now.greeting(), fontSize = 36.sp, fontWeight = FontWeight.Bold)
            }
            Text(now.clock(), fontSize = 36.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.padding(horizontal = 12.dp))
            SettingsButton(onClick = { vm.open(Screen.SettingsScreen()) })
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            item(key = "jogos") {
                FocusCard(
                    onClick = { vm.openGames() },
                    modifier = Modifier.aspectRatio(16f / 9f).focusRequester(first),
                    shape = RoundedCornerShape(18.dp),
                    focusedScale = 1.08f,
                ) { GamesArt(Modifier.fillMaxSize()) }
            }
            items(apps, key = { it.packageName }) { app ->
                FocusCard(
                    onClick = { vm.launch(app) },
                    modifier = Modifier.aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(18.dp),
                    focusedScale = 1.08f,
                ) { AppArt(app, Modifier.fillMaxSize()) }
            }
        }
    }
}
