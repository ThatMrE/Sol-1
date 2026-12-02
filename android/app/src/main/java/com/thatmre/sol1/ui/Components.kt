package com.thatmre.sol1.ui

import android.graphics.Picture
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thatmre.sol1.art.Organism
import com.thatmre.sol1.art.Pen
import com.thatmre.sol1.art.SolFontCache
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

/** A Pen (paints plus typefaces) for drawing the art from Compose. Main thread only. */
@Composable
fun rememberPen(): Pen {
    val context = LocalContext.current
    return remember { Pen(SolFontCache.get(context)) }
}

/** Records drawing into a Picture sized in px, with the canvas scaled so art coordinates are dp. */
private inline fun record(widthPx: Int, heightPx: Int, density: Float, block: (android.graphics.Canvas) -> Unit): Picture {
    val pic = Picture()
    val c = pic.beginRecording(maxOf(1, widthPx), maxOf(1, heightPx))
    c.scale(density, density)
    block(c)
    pic.endRecording()
    return pic
}

// ---------- backgrounds ----------

/** Soil with a faint mycelium net and grain, behind everything. */
fun Modifier.soilBackground(pen: Pen, seed: Int = 5): Modifier = drawWithCache {
    val d = density
    val pic = record(size.width.toInt(), size.height.toInt(), d) { c ->
        Organism.drawSoil(c, pen, size.width / d, size.height / d, seed)
    }
    onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawPicture(pic) } }
}

/** The living card: hard shadow in the species color, wobbly body, mycelium, bone outline, tape. */
fun Modifier.organicCard(pen: Pen, seed: Int, color: Int, shadow: Dp = 6.dp): Modifier = drawWithCache {
    val d = density
    val wDp = size.width / d
    val hDp = size.height / d
    val pic = record(ceil(size.width + shadow.toPx() + 4f * d).toInt(), ceil(size.height + shadow.toPx() + 4f * d).toInt(), d) { c ->
        Organism.drawCardBg(c, pen, 0f, 0f, wDp, hDp, seed, color, radius = 26f, shadow = shadow.value)
    }
    onDrawBehind {
        drawIntoCanvas { cv ->
            val nc = cv.nativeCanvas
            nc.drawPicture(pic)
            nc.save()
            nc.scale(d, d)
            Organism.drawTape(nc, pen, 22f, 6f, 64f, 20f, -0.6f, seed + 3)
            Organism.drawTape(nc, pen, wDp - 20f, 8f, 64f, 20f, 0.55f, seed + 4)
            nc.restore()
        }
    }
}

/** A strip of torn xerox paper behind typed text. */
fun Modifier.paperBackground(pen: Pen, seed: Int): Modifier = drawWithCache {
    val d = density
    val pic = record(ceil(size.width + 6f * d).toInt(), ceil(size.height + 6f * d).toInt(), d) { c ->
        Organism.drawPaper(c, pen, 0f, 0f, size.width / d, size.height / d, seed)
    }
    onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawPicture(pic) } }
}

/** A hard, offset shadow in the shape of the element. */
fun Modifier.hardShadow(shape: Shape, color: Color, dx: Dp = 4.dp, dy: Dp = 4.dp): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    translate(dx.toPx(), dy.toPx()) { drawOutline(outline, color) }
}

/** A dashed outline, like a cut-here line on a zine. */
fun Modifier.dashedBox(color: Color): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        size = size,
        cornerRadius = CornerRadius(16.dp.toPx()),
        style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)),
    )
}

// ---------- the organism ----------

/** Rings, glow, numeral and spores, breathing very slowly. Fills its box. */
@Composable
fun OrganismHero(
    seed: Int,
    color: Int,
    number: String,
    unit: String,
    rings: Int,
    progress: Float,
    description: String,
    modifier: Modifier = Modifier,
) {
    val pen = rememberPen()
    val transition = rememberInfiniteTransition(label = "breathe")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val draw = remember(seed, color, number, unit, rings, progress) {
        Modifier.drawWithCache {
            val d = density
            val wDp = size.width / d
            val hDp = size.height / d
            val radius = min(wDp, hDp) * 0.5f * 0.9f
            val pic = record(size.width.toInt(), size.height.toInt(), d) { c ->
                Organism.drawHero(
                    c, pen, wDp / 2f, hDp / 2f,
                    Organism.HeroSpec(seed, color, radius, number, unit, rings, progress, detail = 1f),
                )
            }
            onDrawBehind {
                val s = 1f + 0.012f * sin(phase.value * (2.0 * PI).toFloat())
                drawIntoCanvas { cv ->
                    val nc = cv.nativeCanvas
                    nc.save()
                    nc.scale(s, s, size.width / 2f, size.height / 2f)
                    nc.drawPicture(pic)
                    nc.restore()
                }
            }
        }
    }
    Spacer(modifier.semantics { contentDescription = description }.then(draw))
}

/** The last 28 days as spores. */
@Composable
fun SporeGrid(grid: List<Boolean>, seed: Int, color: Int, cell: Dp, modifier: Modifier = Modifier) {
    val pen = rememberPen()
    val filled = grid.count { it }
    Spacer(
        modifier
            .semantics { contentDescription = "$filled of the last ${grid.size} days checked in" }
            .size(width = cell * 14, height = cell * 2)
            .drawBehind {
                drawIntoCanvas { cv ->
                    val nc = cv.nativeCanvas
                    nc.save()
                    nc.scale(density, density)
                    Organism.drawSporeGrid(nc, pen, 0f, 0f, cell.value, grid, color, seed)
                    nc.restore()
                }
            },
    )
}

// ---------- lettering ----------

/** Ransom-note lettering: every letter its own scrap, tilted. Shrinks to fit maxWidth. */
@Composable
fun RansomLabel(
    text: String,
    seed: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    maxWidth: Dp = Dp.Unspecified,
    tilt: Float = -2f,
) {
    val pen = rememberPen()
    val limit = if (maxWidth == Dp.Unspecified) 0f else maxWidth.value
    val fit = remember(text, seed, size, limit) { Organism.ransomFit(pen, text, size.value, seed, limit) }
    val width = remember(text, seed, fit) { Organism.ransomLayout(pen, text, fit, seed).width }
    val height = fit * 1.5f
    Spacer(
        modifier
            .semantics { contentDescription = text }
            .size(width = width.dp, height = height.dp)
            .rotate(tilt)
            .drawBehind {
                drawIntoCanvas { cv ->
                    val nc = cv.nativeCanvas
                    nc.save()
                    nc.scale(density, density)
                    Organism.drawRansom(nc, pen, text, 0f, height / 2f, fit, seed, 0f)
                    nc.restore()
                }
            },
    )
}

/** A cut-corner sticker button with a hard shadow. */
@Composable
fun Sticker(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Sol.Lime,
    foreground: Color = Sol.Soil,
    shadow: Color = Sol.Magenta,
    tilt: Float = -2f,
    fontSize: Int = 16,
    enabled: Boolean = true,
) {
    val shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
    Box(
        modifier = modifier
            .rotate(tilt)
            .hardShadow(shape, if (enabled) shadow else shadow.copy(alpha = 0.3f), 4.dp, 4.dp)
            .clip(shape)
            .background(if (enabled) background else background.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            fontFamily = AntonFamily,
            fontSize = fontSize.sp,
            letterSpacing = 1.sp,
        )
    }
}

/** A small, non-interactive sticker: the growth stage. */
@Composable
fun StageTag(text: String, modifier: Modifier = Modifier) {
    val shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)
    Box(
        modifier = modifier
            .rotate(5f)
            .hardShadow(shape, Sol.Magenta, 3.dp, 3.dp)
            .clip(shape)
            .background(Sol.Bone)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Sol.Soil, fontFamily = MarkerFamily, fontSize = 15.sp)
    }
}

// ---------- paper dialog ----------

/** A dialog on a torn sheet of xerox paper. */
@Composable
fun PaperDialog(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val pen = rememberPen()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .paperBackground(pen, 21)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 30.dp),
            ) {
                Text(title, color = Sol.Soil, fontFamily = AntonFamily, fontSize = 28.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) { actions() }
            }
        }
    }
}

/** Typed body copy, for paper. */
val PaperText = TextStyle(fontFamily = EliteFamily, fontSize = 13.sp, lineHeight = 19.sp, color = Sol.Soil)
