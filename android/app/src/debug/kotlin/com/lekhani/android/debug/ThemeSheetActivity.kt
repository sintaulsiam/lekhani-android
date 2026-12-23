package com.lekhani.android.debug

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.View.MeasureSpec
import com.lekhani.android.canvas.KeyboardCanvasView
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.LayoutRegistry
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeRegistry
import java.io.File
import java.io.FileOutputStream

/**
 * Debug-only utility activity that renders every built-in theme through the REAL
 * [KeyboardCanvasView] / [com.lekhani.android.canvas.KeycapPaintPipeline] into PNG
 * contact sheets for visual QA.
 *
 * Excluded automatically from release builds (lives under `src/debug`).
 */
class ThemeSheetActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val outDir = getExternalFilesDir(null) ?: filesDir
        outDir.mkdirs()

        val density = resources.displayMetrics.density
        val kbW = (360f * density).toInt()
        val kbH = (210f * density).toInt()

        val kbView = KeyboardCanvasView(this)
        val prefs = KeyboardPreferences.get(this)
        kbView.applyPreferences(prefs, null)
        kbView.setLayout(LayoutRegistry.get(LekhaniLayoutType.ENGLISH), LekhaniLayoutType.ENGLISH, shifted = false)
        kbView.measure(
            MeasureSpec.makeMeasureSpec(kbW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(kbH, MeasureSpec.EXACTLY),
        )
        kbView.layout(0, 0, kbW, kbH)

        val themes = ThemeRegistry.PRESET_THEMES
        val perSheet = 24
        val cols = 4
        val cellW = 390
        val cellH = 262
        val pad = 16
        val headerH = 52

        val thumbScaleX = 366f / kbW.toFloat()
        val thumbScaleY = 212f / kbH.toFloat()
        val thumbBmp = Bitmap.createBitmap(kbW, kbH, Bitmap.Config.ARGB_8888)
        val thumbCanvas = Canvas(thumbBmp)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F2229.toInt() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF3A3F4B.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 24f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 14f
        }
        val dstRect = RectF()
        val cardRect = RectF()

        val chunks = themes.chunked(perSheet)
        chunks.forEachIndexed { sheetIdx, sheetThemes ->
            val rows = (sheetThemes.size + cols - 1) / cols
            val sheetW = pad + cols * (cellW + pad)
            val sheetH = headerH + rows * (cellH + pad) + pad
            val sheetBmp = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
            val sc = Canvas(sheetBmp)
            sc.drawColor(0xFF121418.toInt())
            sc.drawText(
                "Lekhani REAL Keyboard Render — Sheet ${sheetIdx + 1}/${chunks.size} (${sheetThemes.size} themes)",
                pad.toFloat(),
                34f,
                titlePaint,
            )

            sheetThemes.forEachIndexed { idx, theme ->
                val r = idx / cols
                val c = idx % cols
                val x0 = (pad + c * (cellW + pad)).toFloat()
                val y0 = (headerH + r * (cellH + pad)).toFloat()
                cardRect.set(x0, y0, x0 + cellW, y0 + cellH)
                sc.drawRoundRect(cardRect, 14f, 14f, cardPaint)
                sc.drawRoundRect(cardRect, 14f, 14f, borderPaint)

                // Render theme through the REAL KeyboardCanvasView
                thumbCanvas.drawColor(Color.TRANSPARENT)
                kbView.applyTheme(theme)
                kbView.draw(thumbCanvas)

                val kbLeft = x0 + 12f
                val kbTop = y0 + 10f
                dstRect.set(kbLeft, kbTop, kbLeft + kbW * thumbScaleX, kbTop + kbH * thumbScaleY)
                sc.drawBitmap(thumbBmp, null, dstRect, null)

                sc.drawText(theme.nameEnglish, x0 + 12f, y0 + 240f, namePaint)
                val tag = buildTag(theme)
                sc.drawText(tag, x0 + 12f, y0 + 256f, subPaint)
            }

            val file = File(outDir, "real_sheet_${sheetIdx + 1}.png")
            FileOutputStream(file).use { out ->
                sheetBmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            sheetBmp.recycle()
            Log.i("ThemeSheetActivity", "Saved ${file.absolutePath} (${sheetW}x${sheetH})")
        }
        thumbBmp.recycle()
        Log.i("ThemeSheetActivity", "DONE_ALL_SHEETS=${chunks.size}")
        finish()
    }

    private fun buildTag(t: KeyboardTheme): String {
        val tone = if (t.isDark) "Dark" else "Light"
        val style = when {
            t.isRgbChroma && t.chromaMode == ChromaMode.REACTIVE_RIPPLE -> t.rippleStyle.name
            t.isRgbChroma -> "${t.chromaMode.name} • ${t.chromaStyle.name}"
            t.hasGradient() -> "GRADIENT"
            else -> t.surfaceStyle.name
        }
        return "$tone • $style"
    }
}
