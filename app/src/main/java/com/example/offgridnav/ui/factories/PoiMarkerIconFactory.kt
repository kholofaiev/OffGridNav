package com.example.offgridnav.ui.factories

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.example.offgridnav.R
import androidx.core.graphics.toColorInt

object PoiMarkerIconFactory {

    private val cache = mutableMapOf<String, Drawable>()

    fun getMarkerIcon(
        context: Context,
        category: String?,
        subcategory: String?
    ): Drawable {
        val catKey = category?.trim()?.lowercase().orEmpty()
        val subKey = subcategory?.trim()?.lowercase().orEmpty()
        val cacheKey = "$catKey|$subKey"

        cache[cacheKey]?.let { return it }

        val natureGreen = "#2E7D32".toColorInt()

        // 1. Check specific subcategory overrides first
        val (iconRes, bgColor) = when (subKey) {
            "cave" -> R.drawable.cave to "#8D6E63".toColorInt()
            "cliffs" -> R.drawable.cliffs to "#8D6E63".toColorInt()
            "waterfall" -> R.drawable.waterfalls to "#1565C0".toColorInt()
            "visitor centre" -> R.drawable.visitor_cntre to "#818181".toColorInt()
            "beach" -> R.drawable.beach to "#EF6C00".toColorInt()
            else -> {
                // 2. Fall back to general category marker
                when (catKey) {
                    "culture" -> R.drawable.culture to "#FFC219".toColorInt()       // Yellow
                    "food & drink" -> R.drawable.food to "#EF6C00".toColorInt()     // Warm orange // Earth brown
                    "history" -> R.drawable.history to "#818181".toColorInt()       // Stone Gray
                    "landmark" -> R.drawable.landmark to "#1565C0".toColorInt()     // Atlantic blue
                    "nature" -> R.drawable.nature to natureGreen                                     // Forest green
                    "shopping" -> R.drawable.shopping to "#C2185B".toColorInt()     // Berry pink
                    else -> R.drawable.landmark to "#455A64".toColorInt()           // Slate fallback
                }
            }
        }

        val drawable = createPinDrawable(context, iconRes, bgColor)
        cache[cacheKey] = drawable
        return drawable
    }

    private fun createPinDrawable(
        context: Context,
        @DrawableRes iconRes: Int,
        @ColorInt backgroundColor: Int
    ): Drawable {
        val density = context.resources.displayMetrics.density
        val sizePx = (36 * density).toInt()
        val radius = sizePx / 2f
        val strokeWidth = 2.5f * density

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(radius, radius, radius - strokeWidth, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
        canvas.drawCircle(radius, radius, radius - strokeWidth, borderPaint)

        val rawIcon = ContextCompat.getDrawable(context, iconRes)?.mutate()
        if (rawIcon != null) {
            DrawableCompat.setTint(rawIcon, Color.WHITE)
            val iconSize = (18 * density).toInt()
            val offset = (sizePx - iconSize) / 2
            rawIcon.setBounds(offset, offset, offset + iconSize, offset + iconSize)
            rawIcon.draw(canvas)
        }

        return BitmapDrawable(context.resources, bitmap)
    }
}