package com.smk.rooma.util

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Format tanggal, jam, dan label status dalam bahasa Indonesia.
 */
object Formats {

    private val MONTHS = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val MONTHS_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val DAYS = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")

    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    /** Zona waktu Indonesia Barat — acuan "hari ini" agar tidak bergeser. */
    val WIB: ZoneId = ZoneId.of("Asia/Jakarta")

    fun todayIso(): String = LocalDate.now(WIB).format(isoFormatter)

    fun today(): LocalDate = LocalDate.now(WIB)

    fun nowTime(): String = LocalTime.now(WIB).format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

    fun iso(date: LocalDate): String = date.format(isoFormatter)

    fun parse(isoDate: String): LocalDate? = try {
        LocalDate.parse(isoDate, isoFormatter)
    } catch (e: Exception) {
        null
    }

    /** 26 Nov 2026 */
    fun dateShort(isoDate: String): String {
        val d = parse(isoDate) ?: return isoDate
        return "${d.dayOfMonth} ${MONTHS_SHORT[d.monthValue - 1]} ${d.year}"
    }

    /** Kamis, 26 November 2026 */
    fun dateLong(isoDate: String): String {
        val d = parse(isoDate) ?: return isoDate
        return "${DAYS[d.dayOfWeek.value % 7]}, ${d.dayOfMonth} ${MONTHS[d.monthValue - 1]} ${d.year}"
    }

    /** 26 November 2026 */
    fun dateMedium(isoDate: String): String {
        val d = parse(isoDate) ?: return isoDate
        return "${d.dayOfMonth} ${MONTHS[d.monthValue - 1]} ${d.year}"
    }

    fun timeAgo(millis: Long): String {
        val diff = (System.currentTimeMillis() - millis) / 1000
        return when {
            diff < 60 -> "baru saja"
            diff < 3600 -> "${diff / 60} menit lalu"
            diff < 86_400 -> "${diff / 3600} jam lalu"
            else -> "${diff / 86_400} hari lalu"
        }
    }

    fun statusLabel(status: String): String = when (status) {
        "pending" -> "Menunggu"
        "approved" -> "Disetujui"
        "rejected" -> "Ditolak"
        "cancelled" -> "Dibatalkan"
        "available" -> "Tersedia"
        "occupied" -> "Dipakai"
        "maintenance" -> "Perbaikan"
        "inactive" -> "Nonaktif"
        else -> status
    }

    fun roleLabel(role: String): String = when (role) {
        "admin" -> "Admin"
        "teacher" -> "Wali Kelas"
        "student" -> "Siswa"
        else -> role
    }

    fun roomTypeLabel(type: String): String = when (type) {
        "classroom" -> "Ruang Kelas"
        "lab" -> "Laboratorium"
        "hall" -> "Aula"
        "office" -> "Ruang Kantor"
        else -> type
    }

    /** A / B / C / D / E dari rata-rata 0–100. */
    fun grade(average: Double?): String = when {
        average == null -> "-"
        average >= 90 -> "A"
        average >= 80 -> "B"
        average >= 70 -> "C"
        average >= 60 -> "D"
        else -> "E"
    }

    fun number(value: Double?): String =
        if (value == null) "-" else String.format(Locale.US, "%.1f", value).replace(".", ",")

    fun round(value: Double?): String =
        if (value == null) "-" else Math.round(value).toString()

    fun initials(name: String): String = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    @Suppress("unused")
    fun formatMillis(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(millis)
}
