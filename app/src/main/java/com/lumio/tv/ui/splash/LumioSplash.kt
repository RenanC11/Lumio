package com.lumio.tv.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private val SPLASH_BG = Color(0xFF111827)
private val LOGO_FG = Color(0xFFF4F1EA)
private val LOGO_SUN = Color(0xFF6C8CFF)

/** Duração total em milissegundos (desenho ~1,6 s, pausa, e 0,35 s sumindo). */
private const val TOTAL = 2350f

/** Traços do nome "lumio" (mesmo desenho do banner da TV), um por letra/parte, desenhados em sequência. */
private val LETTER_STROKES = listOf(
    "M124,60 V112",
    "M142,76 V98 A14,14 0 0 0 170,98 V76",
    "M170,98 V112",
    "M186,76 V112",
    "M186,88 A12,12 0 0 1 210,88 V112",
    "M210,88 A12,12 0 0 1 234,88 V112",
    "M250,80 V112",
    "M262,94 A18,18 0 1 0 298,94 A18,18 0 1 0 262,94",
)

/**
 * Animação do logo ao abrir o Lumio:
 * contorno da TV se desenha → sol nasce dentro da tela → pé da TV → "lumio" se escreve → tudo some.
 */
@Composable
fun LumioSplash(onFinished: () -> Unit) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(TOTAL, tween(TOTAL.toInt(), easing = LinearEasing))
        onFinished()
    }
    val t = time.value
    fun phase(start: Float, end: Float) = FastOutSlowInEasing.transform(((t - start) / (end - start)).coerceIn(0f, 1f))

    val outline = phase(0f, 600f)
    val stand = phase(450f, 750f)
    val sun = phase(500f, 1000f)
    val glow = when {
        t < 800f -> 0f
        t < 1050f -> (t - 800f) / 250f
        t < 1300f -> 1f - 0.45f * ((t - 1050f) / 250f)
        else -> 0.55f
    }
    val dot = phase(1450f, 1600f)
    val fadeOut = phase(2000f, TOTAL)

    val screenPath = remember {
        Path().apply { addRoundRect(RoundRect(14f, 22f, 86f, 72f, CornerRadius(11f, 11f))) }
    }
    val letterPaths = remember { LETTER_STROKES.map { PathParser().parsePathString(it).toPath() } }
    val measure = remember { PathMeasure() }

    fun trimmed(src: Path, fraction: Float): Path {
        val dst = Path()
        if (fraction <= 0f) return dst
        measure.setPath(src, false)
        measure.getSegment(0f, measure.length * fraction, dst, true)
        return dst
    }

    val thick = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val letterStroke = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    Box(
        Modifier.fillMaxSize().alpha(1f - fadeOut).background(SPLASH_BG),
        contentAlignment = Alignment.Center,
    ) {
        // Área de desenho de 320 x 270 unidades: logo em cima, nome embaixo
        Canvas(Modifier.size(width = 320.dp, height = 270.dp)) {
            val unit = size.width / 320f
            scale(unit, pivot = Offset.Zero) {
                // Logo (desenhado em 100 x 100, ampliado 1,6x e centralizado)
                translate(left = 80f, top = 0f) {
                    scale(1.6f, pivot = Offset.Zero) {
                        clipRect(17.5f, 25.5f, 82.5f, 68.5f) {
                            if (glow > 0f) drawCircle(LOGO_SUN.copy(alpha = 0.28f * glow), radius = 24f, center = Offset(50f, 60f))
                            if (sun > 0f) {
                                drawArc(
                                    color = LOGO_SUN,
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(34f, 48f + (1f - sun) * 22f),
                                    size = Size(32f, 32f),
                                )
                            }
                        }
                        drawPath(trimmed(screenPath, outline), LOGO_FG, style = thick)
                        if (stand > 0f) {
                            drawLine(LOGO_FG, Offset(50f - 10f * stand, 84f), Offset(50f + 10f * stand, 84f), strokeWidth = 7f, cap = StrokeCap.Round)
                        }
                    }
                }
                // Nome "lumio", letra por letra
                translate(left = -53.5f, top = 145f) {
                    letterPaths.forEachIndexed { i, path ->
                        val start = 900f + i * 60f
                        val p = phase(start, start + 320f)
                        if (p > 0f) drawPath(trimmed(path, p), LOGO_FG, style = letterStroke)
                    }
                    if (dot > 0f) drawCircle(LOGO_FG, radius = 5.5f * dot, center = Offset(250f, 63f))
                }
            }
        }
    }
}
