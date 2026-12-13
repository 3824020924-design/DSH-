package com.chengji.rootsuite.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb

/**
 * 背景快照。
 *
 * 液态玻璃要"真"，卡片就必须看得见自己身后的东西。
 * Compose 不给你读下层已绘制的像素，所以这里换条路：
 * 背景本来就是我们自己按固定参数画的渐变，于是把同一套参数
 * 额外渲染一张位图（降采样一半），交给卡片的 AGSL 着色器采样。
 *
 * 结果不是假的：卡片边缘看到的确实是它背后那圈背景，
 * 并且按圆角矩形的距离场做了位移，像一块有厚度的凸透镜。
 */
object BackdropSnapshot {

    /** 位图相对屏幕的缩放。0.5 足够，省一半内存。 */
    const val SCALE = 0.5f

    @Volatile
    var bitmap: Bitmap? = null
        private set

    /** 变更计数，Compose 靠它感知"背景换了，卡片要重画"。 */
    var revision by mutableIntStateOf(0)
        private set

    fun publish(bmp: Bitmap) {
        val old = bitmap
        bitmap = bmp
        revision++
        if (old != null && old !== bmp && !old.isRecycled) old.recycle()
    }

    /** 按当前主题与背景设置，渲染一张屏幕尺寸的背景位图。 */
    fun render(
        pal: ThemePalette,
        width: Int,
        height: Int,
        bgType: String,
        bgImagePath: String,
        bgDim: Float,
    ): Bitmap? {
        if (width <= 0 || height <= 0) return null
        val w = (width * SCALE).toInt().coerceAtLeast(1)
        val h = (height * SCALE).toInt().coerceAtLeast(1)
        return try {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val full = RectF(0f, 0f, w.toFloat(), h.toFloat())
            c.drawColor(pal.background.toArgb())

            if (bgType == "image" && bgImagePath.isNotEmpty()) {
                drawImageBackdrop(c, bgImagePath, w, h, bgDim)
            } else {
                val dark = pal.isDark
                val p = Paint(Paint.ANTI_ALIAS_FLAG)

                // 左上柔光
                p.shader = RadialGradient(
                    330f * SCALE, 130f * SCALE, 1200f * SCALE,
                    pal.accent.copy(alpha = if (dark) 0.16f else 0.13f).toArgb(),
                    pal.accent.copy(alpha = 0f).toArgb(),
                    Shader.TileMode.CLAMP,
                )
                c.drawRect(full, p)

                // 右下副色
                p.shader = RadialGradient(
                    980f * SCALE, 2200f * SCALE, 1150f * SCALE,
                    pal.accentAlt.copy(alpha = if (dark) 0.09f else 0.11f).toArgb(),
                    pal.accentAlt.copy(alpha = 0f).toArgb(),
                    Shader.TileMode.CLAMP,
                )
                c.drawRect(full, p)

                // 底部压暗
                p.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        android.graphics.Color.TRANSPARENT,
                        (if (dark) android.graphics.Color.BLACK else pal.accent.toArgb())
                            .let { if (dark) it else it },
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
                val shade = if (dark) {
                    android.graphics.Color.argb((0.38f * 255).toInt(), 0, 0, 0)
                } else {
                    pal.accent.copy(alpha = 0.07f).toArgb()
                }
                p.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    android.graphics.Color.TRANSPARENT,
                    shade,
                    Shader.TileMode.CLAMP,
                )
                c.drawRect(full, p)
            }
            bmp
        } catch (t: Throwable) {
            null
        }
    }

    private fun drawImageBackdrop(c: Canvas, path: String, w: Int, h: Int, dim: Float) {
        val src = try {
            BitmapFactory.decodeFile(path)
        } catch (t: Throwable) {
            null
        } ?: return
        // 按 Crop 规则铺满
        val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
        val dw = (src.width * scale).toInt()
        val dh = (src.height * scale).toInt()
        val left = (w - dw) / 2
        val top = (h - dh) / 2
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        c.drawBitmap(src, Rect(0, 0, src.width, src.height), Rect(left, top, left + dw, top + dh), p)
        if (dim > 0f) {
            p.shader = null
            p.color = android.graphics.Color.argb((dim.coerceIn(0f, 1f) * 255).toInt(), 0, 0, 0)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        }
    }
}
