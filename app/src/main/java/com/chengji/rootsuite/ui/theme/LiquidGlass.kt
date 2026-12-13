package com.chengji.rootsuite.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush

/**
 * 真液态玻璃着色器。
 *
 * 不画"半透明圆角块"，而是把卡片当一块有厚度的凸透镜：
 *
 *   1. 算当前像素到圆角矩形边缘的距离场 d（内侧为正）
 *   2. 边缘处 d 小，把采样点朝卡片中心推，位移按平滑曲线衰减
 *      这就是折射——光穿过变厚的玻璃，边缘被压缩
 *   3. 采样的是 BackdropSnapshot 里的真实背景像素，不是凭空画的亮边
 *   4. 采样后混染色 + 边缘高光 + 底部内阴影
 *
 * AGSL 逐像素跑，"看到的确实是身后那圈背景"这句话成立。
 * minSdk 33，RuntimeShader 从 API 33 起可用，正好全覆盖。
 */
object LiquidGlass {

    val available: Boolean by lazy {
        try {
            RuntimeShader(REFRACT)
            true
        } catch (t: Throwable) {
            false
        }
    }

    /**
     * uniform 顺序必须与下方 AGSL 声明一致。
     * uBackdrop 背景位图 / uSize 卡片尺寸(px) / uRadius 圆角(px)
     * uTint 染色 / uTintAmt 染色量 / uEdge 边缘高光 / uDepth 底部内阴影
     * uPress 按下进度 0..1 / uBitmapW 位图宽度
     */
    const val REFRACT = """
        uniform shader uBackdrop;
        uniform float2 uSize;
        uniform float  uRadius;
        uniform half4  uTint;
        uniform float  uTintAmt;
        uniform float  uEdge;
        uniform float  uDepth;
        uniform float  uPress;
        uniform float  uScale;

        float sdRoundRect(float2 p, float2 halfSize, float r) {
            float2 q = abs(p) - halfSize + r;
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        half4 main(float2 coord) {
            float2 h2 = uSize * 0.5;
            float2 p = coord - h2;
            float rad = min(uRadius, min(h2.x, h2.y));
            float d = sdRoundRect(p, h2, rad);

            float band = max(7.0, min(h2.x, h2.y) * 0.45);
            float t = clamp(1.0 - d / band, 0.0, 1.0);
            float bend = t * t * (3.0 - 2.0 * t);

            float2 dir = -normalize(p + float2(0.0001));

            float2 offset = dir * bend * band * 0.12;
            float2 zoomed = p * (1.0 - bend * 0.025);

            float2 sampleAt = (h2 + zoomed + offset) * uScale;
            sampleAt = clamp(sampleAt, float2(0.5), float2(uSize.x * uScale, uSize.y * uScale));

            half4 bg = uBackdrop.eval(sampleAt);

            half3 tinted = mix(bg.rgb, uTint.rgb, clamp(uTintAmt + bend * 0.14, 0.0, 0.96));

            float rimW = max(1.8, band * 0.15);
            float rim = smoothstep(0.0, rimW, -d) * (1.0 - smoothstep(rimW, rimW * 2.2, -d));
            tinted += uEdge * rim;

            float bottom = smoothstep(0.30, 1.0, coord.y / max(uSize.y, 1.0));
            tinted *= 1.0 - uDepth * bottom * (0.5 + 0.4 * uPress);

            tinted *= 1.0 - uPress * 0.06;

            return half4(tinted, 1.0);
        }
    """

    /**
     * 构建卡片着色器。返回 null 表示降级到纯渐变。
     *
     * @param sizePx 卡片实测尺寸(px)
     */
    fun shader(
        backdrop: Bitmap?,
        sizePx: FloatArray,
        radiusPx: Float,
        tint: Color,
        tintAmt: Float,
        edge: Float,
        depth: Float,
        press: Float,
    ): ShaderBrush? {
        if (backdrop == null || backdrop.isRecycled) return null
        if (sizePx.size < 2 || sizePx[0] <= 0f || sizePx[1] <= 0f) return null
        return try {
            val s = RuntimeShader(REFRACT)
            s.setInputShader(
                "uBackdrop",
                BitmapShader(backdrop, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP),
            )
            s.setFloatUniform("uSize", sizePx[0], sizePx[1])
            s.setFloatUniform("uRadius", radiusPx)
            s.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
            s.setFloatUniform("uTintAmt", tintAmt.coerceIn(0f, 0.96f))
            s.setFloatUniform("uEdge", edge)
            s.setFloatUniform("uDepth", depth)
            s.setFloatUniform("uPress", press)
            s.setFloatUniform("uScale", 1f / BackdropSnapshot.SCALE)
            val holder = s
            object : ShaderBrush() {
                override fun createShader(size: Size): android.graphics.Shader = holder
            }
        } catch (t: Throwable) {
            null
        }
    }

}
