package com.lumio.tv.ui.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.lumio.tv.data.BackgroundKind
import com.lumio.tv.ui.MainViewModel
import com.lumio.tv.ui.Screen
import com.lumio.tv.ui.theme.FocusCard
import com.lumio.tv.ui.theme.GamesArt
import com.lumio.tv.ui.theme.Muted
import com.lumio.tv.ui.theme.Palette
import com.lumio.tv.ui.theme.PrimaryButton
import com.lumio.tv.ui.theme.SectionTitle
import com.lumio.tv.ui.theme.SettingsButton
import com.lumio.tv.ui.theme.clock
import com.lumio.tv.ui.theme.longDate
import com.lumio.tv.ui.theme.rememberNow

/** Layout 4: relógio grande sobre um fundo personalizável e dock de apps embaixo. */
@Composable
fun DockHome(vm: MainViewModel) {
    val apps by vm.homeApps.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by rememberNow()
    var label by remember { mutableStateOf("Jogos") }
    var picker by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        HomeBackground(settings.background, settings.photoUri)

        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(now.longDate(), fontSize = 16.sp, color = Color(0xFFDFE4EC), modifier = Modifier.weight(1f))
                PrimaryButton("Personalizar fundo", onClick = { picker = true }, light = false)
                SettingsButton(onClick = { vm.open(Screen.SettingsScreen()) }, size = 44.dp, translucent = true)
            }
            Spacer(Modifier.weight(1f))
            Text(now.clock(), fontSize = 120.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.weight(1f))
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(26.dp))
                    .background(Color(0xD9181E28)).padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "jogos") {
                        FocusCard(
                            onClick = { vm.openGames() },
                            onFocused = { label = "Jogos" },
                            modifier = Modifier.size(64.dp).focusRequester(first),
                            shape = RoundedCornerShape(18.dp),
                            focusedScale = 1.3f,
                        ) { GamesArt(Modifier.fillMaxSize(), compact = true) }
                    }
                    items(apps, key = { it.packageName }) { app ->
                        FocusCard(
                            onClick = { vm.launch(app) },
                            onFocused = { label = app.label },
                            modifier = Modifier.size(64.dp),
                            shape = RoundedCornerShape(18.dp),
                            focusedScale = 1.3f,
                        ) {
                            val icon = app.icon
                            if (icon != null) Image(icon, contentDescription = app.label, modifier = Modifier.fillMaxSize().padding(8.dp))
                            else Text(app.label.take(1), fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }

    if (picker) {
        Dialog(onDismissRequest = { picker = false }) {
            Column(
                Modifier.width(380.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF161B23)).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionTitle("Fundo da tela inicial")
                BackgroundOptions(vm)
                PrimaryButton("Concluir", onClick = { picker = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Opções de fundo (usadas no dock e em Configurações > Tela inicial). */
@Composable
fun BackgroundOptions(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            vm.updateSettings { it.copy(background = BackgroundKind.PHOTO, photoUri = uri.toString()) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BackgroundKind.entries.forEach { kind ->
            val selected = settings.background == kind
            FocusCard(
                onClick = {
                    if (kind == BackgroundKind.PHOTO) {
                        try {
                            pickPhoto.launch(arrayOf("image/*"))
                        } catch (e: ActivityNotFoundException) {
                            vm.message.value = "Esta TV não tem seletor de arquivos. Instale um gerenciador de arquivos para escolher a foto."
                        }
                    } else {
                        vm.updateSettings { it.copy(background = kind) }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) Color(0xFF2A3445) else Color(0xFF1F2630),
                focusedScale = 1.03f,
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (kind == BackgroundKind.PHOTO) "Escolher foto…" else kind.label,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) Text("✓", color = Palette.Accent, fontSize = 18.sp)
                }
            }
        }
        Muted("A foto pode vir de um pen drive, da memória da TV ou de um app de nuvem com seletor de arquivos.", size = 13)
    }
}

@Composable
fun HomeBackground(kind: BackgroundKind, photoUri: String?) {
    when {
        kind == BackgroundKind.PHOTO && photoUri != null -> {
            AsyncImage(model = photoUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color(0x66000000)))
        }
        kind == BackgroundKind.COLOR -> Box(Modifier.fillMaxSize().background(Color(0xFF1A2230)))
        else -> AnimatedBlobs()
    }
}

@Composable
private fun AnimatedBlobs() {
    val t = rememberInfiniteTransition(label = "fundo")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(23000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF10141B))
        drawCircle(
            color = Palette.Accent.copy(alpha = 0.22f),
            radius = size.minDimension * 0.75f,
            center = Offset(size.width * (0.05f + 0.3f * a), size.height * (1.1f - 0.35f * a)),
        )
        drawCircle(
            color = Palette.Teal.copy(alpha = 0.16f),
            radius = size.minDimension * 0.65f,
            center = Offset(size.width * (1.0f - 0.25f * b), size.height * (-0.1f + 0.4f * b)),
        )
    }
}
