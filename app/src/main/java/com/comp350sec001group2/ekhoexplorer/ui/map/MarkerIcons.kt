package com.comp350sec001group2.ekhoexplorer.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.ContextCompat
import org.maplibre.android.annotations.Icon
import org.maplibre.android.annotations.IconFactory
import com.comp350sec001group2.ekhoexplorer.R

private val iconCache = HashMap<String, Icon>()

fun createObservationIcon(
    context: Context,
    category: ObservationCategory,
    alpha: Float = 1f,
    isPrivate: Boolean = false
): Icon {
    val key = "${category.name}|${"%.2f".format(alpha)}|$isPrivate"
    return iconCache.getOrPut(key) { drawObservationIcon(context, category, alpha, isPrivate) }
}

// Creates a colored map marker with a white icon
private fun drawObservationIcon(
    context: Context,
    category: ObservationCategory,
    alpha: Float,
    isPrivate: Boolean
): Icon {
    val density = context.resources.displayMetrics.density
    val size = (48 * density).toInt()
    val iconSize = (26 * density).toInt()
    val bitmap = Bitmap.createBitmap(
        size,
        size,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)

    // Choose the marker color and drawable
    val backgroundColor: Int
    val drawableId: Int

    when (category) {
        ObservationCategory.PLANT -> {
            backgroundColor = Color.rgb(46, 158, 79)
            drawableId = R.drawable.ic_plant_marker
        }

        ObservationCategory.ANIMAL -> {
            backgroundColor = Color.rgb(50, 121, 200)
            drawableId = R.drawable.ic_animal_marker
        }

        ObservationCategory.INSECT -> {
            backgroundColor = Color.rgb(180, 124, 50)
            drawableId = R.drawable.ic_insect_marker
        }

        ObservationCategory.FUNGI -> {
            backgroundColor = Color.rgb(139, 99, 173)
            drawableId = R.drawable.ic_fungi_marker
        }
    }
    // Draw the colored circle
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = backgroundColor
        style = Paint.Style.FILL
        this.alpha = (alpha * 255).toInt().coerceIn(0, 255)
    }
    canvas.drawCircle(
        size / 2f,
        size / 2f,
        size / 2f,
        paint
    )
    // Draw the white leaf or paw in the center
    val drawable = ContextCompat.getDrawable(context, drawableId)
    drawable?.setBounds(
        (size - iconSize) / 2,
        (size - iconSize) / 2,
        (size + iconSize) / 2,
        (size + iconSize) / 2
    )

    drawable?.alpha = (alpha * 255).toInt().coerceIn(0, 255)
    drawable?.draw(canvas)
    if (isPrivate) {
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f * density
            this.alpha = (alpha * 255).toInt().coerceIn(0, 255)
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 1.5f * density, ring)
        val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
        val bx = size * 0.80f
        val by = size * 0.80f
        canvas.drawCircle(bx, by, 9f * density, badge)
        badge.color = Color.rgb(60, 60, 60)
        canvas.drawCircle(bx, by, 5f * density, badge)
    }
    // Convert the bitmap into a MapLibre marker icon
    return IconFactory.getInstance(context).fromBitmap(bitmap)
}
