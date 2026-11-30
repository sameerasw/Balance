package com.sameerasw.balance.ui.modifiers

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.PowerManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import org.intellij.lang.annotations.Language

enum class BlurDirection {
    TOP,
    BOTTOM,
}

@Language("AGSL")
private val PROGRESSIVE_BLUR_SKSL =
    """
    uniform shader content;
    uniform float blurRadius;
    uniform float height;
    uniform float contentHeight;
    uniform int isTop;

    half4 main(float2 fragCoord) {
        float progress;
        if (isTop == 1) {
            progress = 1.0 - clamp(fragCoord.y / height, 0.0, 1.0);
        } else {
            progress = 1.0 - clamp((contentHeight - fragCoord.y) / height, 0.0, 1.0);
        }
        
        progress = pow(progress, 1.5);
        float radius = progress * blurRadius;
        
        // Under half a pixel of blur is invisible; skip the sampling loop entirely.
        if (radius < 0.5) {
            return content.eval(fragCoord);
        }

        half4 accum = half4(0.0);
        float weightSum = 0.0;
        
        float dither = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
        float2 jitter = float2(dither - 0.5, fract(dither * 1.618) - 0.5);
        
        // 7x7 taps: noticeably cheaper than 9x9 per blurred pixel, and the jitter hides the difference.
        const int SAMPLES = 3;
        float offsetScale = radius / float(SAMPLES);
        float radiusSq = radius * radius;

        for (int x = -SAMPLES; x <= SAMPLES; x++) {
            for (int y = -SAMPLES; y <= SAMPLES; y++) {
                float2 offset = (float2(float(x), float(y)) + jitter) * offsetScale;
                float distSq = dot(offset, offset);

                if (distSq <= radiusSq) {
                    float weight = exp(-3.0 * distSq / radiusSq);
                    accum += content.eval(fragCoord + offset) * weight;
                    weightSum += weight;
                }
            }
        }
        
        return accum / weightSum;
    }
    """.trimIndent()

fun Modifier.progressiveBlur(
    blurRadius: Float,
    height: Float,
    direction: BlurDirection = BlurDirection.TOP,
    showGradientOverlay: Boolean = true,
): Modifier =
    composed {
        val overlayColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
        val context = LocalContext.current
        val isPowerSave = remember(context) {
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }

        // Compiled once per use site rather than every time the layer's properties update.
        val shader =
            remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(PROGRESSIVE_BLUR_SKSL) else null
            }

        val blurModifier =
            if (shader != null && blurRadius > 0f && !isPowerSave) {
                Modifier.graphicsLayer {
                    shader.setFloatUniform("blurRadius", blurRadius)
                    shader.setFloatUniform("height", height)
                    shader.setFloatUniform("contentHeight", size.height)
                    shader.setIntUniform("isTop", if (direction == BlurDirection.TOP) 1 else 0)

                    renderEffect =
                        RenderEffect
                            .createRuntimeShaderEffect(shader, "content")
                            .asComposeRenderEffect()
                }
            } else {
                Modifier
            }

        val gradientModifier =
            if (showGradientOverlay) {
                // Gradient built once per size instead of every frame.
                Modifier.drawWithCache {
                    val brush =
                        when (direction) {
                            BlurDirection.TOP ->
                                Brush.verticalGradient(
                                    colors = listOf(overlayColor, Color.Transparent),
                                    endY = height,
                                )

                            BlurDirection.BOTTOM ->
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, overlayColor),
                                    startY = size.height - height,
                                )
                        }
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = brush)
                    }
                }
            } else {
                Modifier
            }

        this
            .then(blurModifier)
            .then(gradientModifier)
    }
