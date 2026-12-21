package com.thatmre.sol1.ui

import android.animation.ValueAnimator
import android.graphics.Picture
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.thatmre.sol1.art.NumberFace
import com.thatmre.sol1.art.RingKit
import com.thatmre.sol1.art.Rings
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Paints and the number typeface for drawing rings from Compose. Main thread only. */
@Composable
fun rememberRingKit(): RingKit {
    val context = LocalContext.current
    return remember { RingKit(NumberFace.get(context)) }
}

/**
 * A tracker as its rings and its number, and nothing else. Fills its box and breathes very slowly.
 * The breath stays off when system animations are disabled.
 *
 * @param days age in days, may be fractional
 * @param number the count at the heart, or null for bare rings
 * @param dim show the number and bud quietly, for a habit not yet done today
 * @param description what a screen reader says, since the picture has no words
 */
@Composable
fun RingsHero(
    seed: Int,
    color: Int,
    days: Float,
    number: String?,
    dim: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val kit = rememberRingKit()
    val animatorsOn = remember { ValueAnimator.areAnimatorsEnabled() }
    val phase = if (animatorsOn) breathingPhase() else remember { mutableFloatStateOf(0f) }
    val draw = remember(seed, color, days, number, dim) {
        Modifier.drawWithCache {
            val d = density
            val wDp = size.width / d
            val hDp = size.height / d
            val picture = Picture()
            val pc = picture.beginRecording(maxOf(1, size.width.toInt()), maxOf(1, size.height.toInt()))
            pc.scale(d, d)
            Rings.drawRings(pc, kit, wDp / 2f, hDp / 2f, min(wDp, hDp) * 0.5f * 0.92f, seed, color, days, number, dim = dim)
            picture.endRecording()
            onDrawBehind {
                val s = 1f + 0.01f * sin(phase.value * (2.0 * PI).toFloat())
                drawIntoCanvas { cv ->
                    val nc = cv.nativeCanvas
                    nc.save()
                    nc.scale(s, s, size.width / 2f, size.height / 2f)
                    nc.drawPicture(picture)
                    nc.restore()
                }
            }
        }
    }
    Spacer(modifier.semantics { contentDescription = description }.then(draw))
}

/** A slow loop for the tree's breath. Only composed when system animations are on. */
@Composable
private fun breathingPhase(): State<Float> {
    val transition = rememberInfiniteTransition(label = "breathe")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
}
