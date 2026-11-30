package com.smk.rooma.ui

import android.widget.TextView
import androidx.core.content.ContextCompat
import com.smk.rooma.R
import com.smk.rooma.data.User
import com.smk.rooma.util.Formats

/** Pewarnaan badge status agar konsisten di seluruh layar. */
fun styleBadge(tv: TextView, status: String) {
    val (background, color) = when (status) {
        "approved", "available" -> R.drawable.bg_badge_green to R.color.rooma_green
        "pending", "occupied" -> R.drawable.bg_badge_amber to R.color.rooma_amber
        "rejected", "maintenance" -> R.drawable.bg_badge_red to R.color.rooma_red
        else -> R.drawable.bg_badge_gray to R.color.rooma_gray_text
    }
    tv.setBackgroundResource(background)
    tv.setTextColor(ContextCompat.getColor(tv.context, color))
    tv.text = Formats.statusLabel(status)
}

fun styleGradeBadge(tv: TextView, average: Double?) {
    val grade = Formats.grade(average)
    val (background, color) = when (grade) {
        "A" -> R.drawable.bg_badge_green to R.color.rooma_green
        "B" -> R.drawable.bg_badge_blue to R.color.rooma_blue_dark
        "C" -> R.drawable.bg_badge_amber to R.color.rooma_amber
        "D", "E" -> R.drawable.bg_badge_red to R.color.rooma_red
        else -> R.drawable.bg_badge_gray to R.color.rooma_gray_text
    }
    tv.setBackgroundResource(background)
    tv.setTextColor(ContextCompat.getColor(tv.context, color))
    tv.text = grade
}

fun User.displayClass(): String = classId?.let { "" } ?: ""

fun toast(context: android.content.Context, message: String) {
    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
}
