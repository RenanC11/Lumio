package com.lumio.tv.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import com.lumio.tv.data.AppTheme
import com.lumio.tv.data.TvApp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Cores do app. Fundo e destaque mudam conforme Configurações › Tela inicial › Cores. */
object Palette {
    var Bg by mutableStateOf(Color(0xFF0E1116)); private set
    var Panel by mutableStateOf(Color(0xFF12161D)); private set
    var Card by mutableStateOf(Color(0xFF171C24)); private set
    var CardFocused by mutableStateOf(Color(0xFF232B38)); private set
    var Accent by mutableStateOf(Color(0xFF6C8CFF)); private set
    val Text = Color(0xFFEEF1F6)
    val Muted = Color(0xFFA3ABB8)

    fun apply(theme: AppTheme, accent: Long) {
        Bg = Color(theme.bg)
        Panel = Color(theme.panel)
        Card = Color(theme.card)
        CardFocused = Color(theme.cardFocused)
        Accent = Color(accent)
    }

    val Teal = Color(0xFF2EC4A6)
    val League = Color(0xFF2471A3)
    val Cup = Color(0xFF8E44AD)
    val Friendly = Color(0xFFD35400)
}

@Composable
fun LumioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Accent,
            background = Palette.Bg,
            surface = Palette.Card,
            onSurface = Palette.Text,
            onBackground = Palette.Text,
        ),
    ) {
        // Texto claro por padrão em todo o app. Sem isso, a biblioteca de TV deixa preto
        // todo texto que não está dentro de um cartão, e ele some no fundo escuro.
        CompositionLocalProvider(LocalContentColor provides Palette.Text) {
            content()
        }
    }
}

/** Cartão que reage ao foco do controle remoto: cresce, clareia e ganha borda azul. */
@Composable
fun FocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    color: Color = Palette.Card,
    focusedColor: Color = Palette.CardFocused,
    focusedScale: Float = 1.05f,
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocused?.invoke() },
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = color,
            contentColor = Palette.Text,
            focusedContainerColor = focusedColor,
            focusedContentColor = Palette.Text,
            pressedContainerColor = focusedColor,
            pressedContentColor = Palette.Text,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = focusedScale),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(3.dp, Palette.Accent), shape = shape)
        ),
        content = content,
    )
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FocusCard(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Palette.Text else Color(0x1FFFFFFF),
        focusedColor = if (selected) Palette.Text else Palette.CardFocused,
    ) {
        Text(
            text,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 18.dp),
            color = if (selected) Palette.Bg else Palette.Text,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, light: Boolean = true) {
    FocusCard(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = if (light) Palette.Text else Color(0x24FFFFFF),
        focusedColor = if (light) Color.White else Palette.CardFocused,
    ) {
        Text(
            text,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
            color = if (light) Palette.Bg else Palette.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, detail: String? = null) {
    FocusCard(onClick = onToggle, modifier = modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(14.dp), focusedScale = 1.02f) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail != null) Text(detail, fontSize = 13.sp, color = Palette.Muted, maxLines = 1)
            }
            Switch(checked)
        }
    }
}

@Composable
fun Switch(checked: Boolean) {
    Box(
        Modifier.width(48.dp).height(28.dp).clip(RoundedCornerShape(14.dp))
            .background(if (checked) Palette.Accent else Color(0xFF3A4352)).padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
fun SettingsButton(onClick: () -> Unit, size: Dp = 52.dp, translucent: Boolean = false) {
    FocusCard(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = if (translucent) Color(0xBF181E28) else Palette.CardFocused,
        focusedScale = 1.1f,
    ) {
        Icon(Icons.Filled.Settings, contentDescription = "Configurações", modifier = Modifier.align(Alignment.Center).size(26.dp))
    }
}

/** Ícone do app: banner da TV quando existe, senão ícone + nome. */
@Composable
fun AppArt(app: TvApp, modifier: Modifier = Modifier, preferBanner: Boolean = true, compact: Boolean = false) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val banner = app.banner
        val icon = app.icon
        when {
            preferBanner && banner != null ->
                Image(banner, contentDescription = app.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            compact && icon != null ->
                Image(icon, contentDescription = app.label, modifier = Modifier.fillMaxSize(0.62f))
            compact -> Text(app.label.take(1), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            icon != null -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(icon, contentDescription = null, modifier = Modifier.size(64.dp))
                Text(app.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp))
            }
            else -> Text(app.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Atalho fixo "Jogos" que aparece junto com os apps em todos os layouts. */
@Composable
fun GamesArt(modifier: Modifier = Modifier, compact: Boolean = false) {
    Box(modifier.background(Color(0xFF27AE60)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⚽", fontSize = if (compact) 28.sp else 40.sp)
            if (!compact) Text("Jogos", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

// ---------- Relógio ----------

val PtBr: Locale = Locale("pt", "BR")

@Composable
fun rememberNow(): State<LocalDateTime> {
    val now = remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now.value = LocalDateTime.now()
            delay((60 - now.value.second) * 1000L)
        }
    }
    return now
}

fun LocalDateTime.clock(): String = format(DateTimeFormatter.ofPattern("HH:mm"))
fun LocalDateTime.longDate(): String =
    format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)).replaceFirstChar { it.titlecase(PtBr) }
fun LocalDateTime.greeting(): String = when (hour) {
    in 5..11 -> "Bom dia"
    in 12..17 -> "Boa tarde"
    else -> "Boa noite"
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Palette.Text)
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, size: Int = 14) {
    Text(text, modifier = modifier, fontSize = size.sp, color = Palette.Muted)
}
