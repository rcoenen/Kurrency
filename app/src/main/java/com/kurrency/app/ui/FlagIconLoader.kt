package com.kurrency.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.LruCache
import android.widget.ImageView
import com.kurrency.app.model.CurrencyCatalog

object FlagIconLoader {

    private val cache = LruCache<String, Bitmap>(160)

    private val cryptoColors = mapOf(
        "BTC" to Color.parseColor("#F7931A"),
        "ETH" to Color.parseColor("#627EEA"),
        "USDT" to Color.parseColor("#26A17B"),
        "USDC" to Color.parseColor("#2775CA"),
        "SOL" to Color.parseColor("#9945FF"),
        "XRP" to Color.parseColor("#23292F"),
        "ADA" to Color.parseColor("#0033AD"),
        "DOGE" to Color.parseColor("#C2A633"),
        "LTC" to Color.parseColor("#345D9D"),
        "AVAX" to Color.parseColor("#E84142"),
        "DOT" to Color.parseColor("#E6007A"),
        "LINK" to Color.parseColor("#2A5ADA"),
        "UNI" to Color.parseColor("#FF007A"),
        "BCH" to Color.parseColor("#8DC351"),
        "XLM" to Color.parseColor("#14B6E7")
    )

    fun bind(imageView: ImageView, code: String) {
        val upper = code.uppercase()
        val cached = cache.get(upper)
        if (cached != null) {
            imageView.setImageBitmap(cached)
            return
        }
        val bmp = loadFromAssets(imageView.context, upper) ?: createFallbackBadge(upper)
        cache.put(upper, bmp)
        imageView.setImageBitmap(bmp)
    }

    private fun loadFromAssets(context: Context, code: String): Bitmap? {
        return try {
            context.assets.open("flags/$code.webp").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun createFallbackBadge(code: String): Bitmap {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val info = CurrencyCatalog.get(code)
        val bgColor = cryptoColors[code] ?: Color.parseColor("#4B5563")

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)

        val label = if (info.isCrypto && info.flag.length <= 2) info.flag else code.take(3)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = if (label.length == 1) 46f else 28f
        }
        val fm = textPaint.fontMetrics
        val y = (size / 2f) - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, size / 2f, y, textPaint)
        return bmp
    }
}
