package com.d4viddf.hyperbridge.ui.theme

// Android+ original GPU material. It draws a procedural optical surface, not a screen capture.
import android.graphics.Paint
import android.graphics.RuntimeShader
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas

private const val GLASS_AGSL = """
uniform float2 resolution;
uniform float dark;
half4 main(float2 xy) {
    float2 p = xy / max(resolution, float2(1.0));
    float2 q = abs(p - 0.5);
    float edge = pow(clamp(max(q.x,q.y)*2.0, 0.0, 1.0), 7.0);
    float haze = 0.5 + 0.5*sin(p.x*5.0+p.y*3.0);
    float spec = exp(-pow((p.y - 0.11 - 0.06*sin(p.x*5.0))*12.0,2.0));
    float3 base = mix(float3(0.76,0.86,0.94), float3(0.09,0.15,0.23),dark);
    float3 tint = mix(float3(0.20,0.36,0.52),float3(0.40,0.25,0.58),haze);
    float3 rgb = base + tint * 0.25 * haze + float3(0.32,0.42,0.58)*edge*0.30 + spec*0.07;
    return half4(half3(clamp(rgb,0.0,1.0)),1.0);
}
"""

@Composable
fun Modifier.liquidSurface(): Modifier {
    val dark = isSystemInDarkTheme()
    return drawWithCache {
        val paint = runCatching {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RuntimeShader(GLASS_AGSL).apply {
                    setFloatUniform("resolution", size.width, size.height)
                    setFloatUniform("dark", if (dark) 1f else 0f)
                }
            }
        }.getOrNull()
        onDrawBehind {
            if (paint == null) drawRect(if (dark) Color(0xFF26374A) else Color(0xFFDDEAF5))
            else drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
        }
    }
}
