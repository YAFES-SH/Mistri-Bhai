package com.example.ui.theme

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

object MistriMotion {
    val TabSpring = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 440f
    )
    val ScreenEnterSpring = spring<IntOffset>(
        dampingRatio = 0.92f,
        stiffness = 420f
    )
    val ScreenExitSpring = spring<IntOffset>(
        dampingRatio = 0.95f,
        stiffness = 460f
    )
    val PressSpring = spring<Float>(
        dampingRatio = 0.7f,
        stiffness = 900f
    )
    val SwipeSnapBackSpring = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = 500f
    )

    const val SCREEN_FADE_IN_MS = 150
    const val SCREEN_FADE_OUT_MS = 140
}

/**
 * Pure GPU-layer press scale feedback driven by an existing interaction source.
 * Leaves layout, semantics, and Material ripple untouched.
 */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = MistriMotion.PressSpring,
        label = "press_scale"
    )
    return graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Subtle tactile click feedback that respects the device's haptic settings.
 */
fun View.performLightTap() {
    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
}
