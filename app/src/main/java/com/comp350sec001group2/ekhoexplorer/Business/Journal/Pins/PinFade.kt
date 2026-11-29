package com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins

object PinFade {
    const val MIN_ALPHA = 0.35f

    fun alphaFor(createdAtMillis: Long, expiresAtMillis: Long, nowMillis: Long): Float {
        val life = expiresAtMillis - createdAtMillis
        if (createdAtMillis <= 0L || expiresAtMillis <= 0L || life <= 0L) return 1f
        val used = ((nowMillis - createdAtMillis).toDouble() / life).coerceIn(0.0, 1.0)
        if (used <= 0.5) return 1f
        val t = (used - 0.5) / 0.5
        return (1.0 - t * (1.0 - MIN_ALPHA)).toFloat()
    }

    fun bucket(alpha: Float): Float {
        val steps = 4
        val index = Math.round(((alpha - MIN_ALPHA) / (1f - MIN_ALPHA)).coerceIn(0f, 1f) * steps)
        return MIN_ALPHA + (1f - MIN_ALPHA) * index / steps
    }

    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR

    fun ageText(createdAtMillis: Long, nowMillis: Long): String {
        if (createdAtMillis <= 0L) return ""
        val days = ((nowMillis - createdAtMillis) / DAY).toInt().coerceAtLeast(0)
        return when (days) {
            0 -> "Seen today"
            1 -> "Seen 1 day ago"
            else -> "Seen $days days ago"
        }
    }

    fun expiresText(expiresAtMillis: Long, nowMillis: Long): String {
        if (expiresAtMillis <= 0L) return ""
        val left = expiresAtMillis - nowMillis
        if (left <= DAY) return "Fades today"
        val days = (left / DAY).toInt()
        return if (days == 1) "Fades in 1 day" else "Fades in $days days"
    }
}
