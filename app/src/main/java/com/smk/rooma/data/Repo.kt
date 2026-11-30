package com.smk.rooma.data

import android.content.Context
import com.smk.rooma.util.Formats
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lapisan akses data + aturan bisnis.
 * Semua aturan penting (bentrok jadwal, hak akses) ditegakkan di sini,
 * bukan hanya di tampilan.
 */
object Repo {

    data class OpResult(val ok: Boolean, val message: String)

    fun db(context: Context): AppDatabase = AppDatabase.get(context)

    private val seedMutex = Mutex()

    /** Isi data contoh saat aplikasi pertama kali dijalankan (aman dari pemanggilan ganda). */
    suspend fun ensureSeeded(context: Context) {
        seedMutex.withLock {
            val database = db(context)
            if (database.userDao().count() == 0) {
                Seed.populate(database)
            }
        }
    }

    /* ----------------------------- Autentikasi ----------------------------- */

    suspend fun login(context: Context, email: String, password: String): User? {
        val user = db(context).userDao().findByEmail(email.trim()) ?: return null
        if (!user.isActive) return null
        return if (Password.matches(password, user.password)) user else null
    }

    suspend fun user(context: Context, id: Long): User? = db(context).userDao().get(id)

    suspend fun updateProfile(context: Context, user: User): OpResult {
        db(context).userDao().update(user)
        return OpResult(true, "Profil berhasil diperbarui.")
    }

    /* ----------------------------- Booking ----------------------------- */

    suspend fun createBooking(
        context: Context,
        roomId: Long,
        userId: Long,
        date: String,
        startTime: String,
        endTime: String,
        purpose: String,
        notes: String,
        participants: Int
    ): OpResult {
        val database = db(context)
        val room = database.roomDao().get(roomId)
            ?: return OpResult(false, "Ruangan tidak ditemukan.")
        if (room.status != "available") {
            return OpResult(false, "Ruangan sedang ${Formats.statusLabel(room.status).lowercase()} dan tidak dapat dipinjam.")
        }
        // Tanggal lampau ditolak; tanggal mendatang bebas tanpa batas (bukan hanya besok).
        if (date < Formats.todayIso()) {
            return OpResult(false, "Tanggal peminjaman tidak boleh di masa lalu. Pilih hari ini atau tanggal mendatang.")
        }
        if (endTime <= startTime) {
            return OpResult(false, "Jam selesai harus lebih besar dari jam mulai.")
        }
        if (purpose.trim().length < 5) {
            return OpResult(false, "Tujuan peminjaman minimal 5 karakter.")
        }
        if (participants < 1) {
            return OpResult(false, "Jumlah peserta minimal 1 orang.")
        }
        if (participants > room.capacity) {
            return OpResult(false, "Jumlah peserta (${participants}) melebihi kapasitas ruangan (${room.capacity} orang).")
        }

        val conflict = database.bookingDao().findConflict(roomId, date, startTime, endTime)
        if (conflict != null) {
            return OpResult(
                false,
                "Jadwal bentrok dengan peminjaman ${conflict.startTime}–${conflict.endTime} (${conflict.purpose})."
            )
        }

        database.bookingDao().insert(
            Booking(
                roomId = roomId,
                userId = userId,
                date = date,
                startTime = startTime,
                endTime = endTime,
                purpose = purpose.trim(),
                notes = notes.trim(),
                participants = participants,
                status = "pending"
            )
        )
        return OpResult(true, "Pengajuan peminjaman berhasil dikirim dan menunggu persetujuan admin.")
    }

    suspend fun approve(context: Context, bookingId: Long, adminId: Long): OpResult {
        val database = db(context)
        val booking = database.bookingDao().get(bookingId)
            ?: return OpResult(false, "Booking tidak ditemukan.")
        if (booking.status != "pending") {
            return OpResult(false, "Hanya booking berstatus menunggu yang dapat disetujui.")
        }

        val conflict = database.bookingDao().countApprovedConflict(
            booking.roomId, booking.date, booking.startTime, booking.endTime, bookingId
        )
        if (conflict > 0) {
            return OpResult(false, "Tidak bisa disetujui: sudah ada booking disetujui pada jam tersebut.")
        }

        database.bookingDao().review(bookingId, "approved", "", adminId)
        return OpResult(true, "Booking disetujui.")
    }

    suspend fun reject(context: Context, bookingId: Long, adminId: Long, reason: String): OpResult {
        val database = db(context)
        val booking = database.bookingDao().get(bookingId)
            ?: return OpResult(false, "Booking tidak ditemukan.")
        if (booking.status != "pending") {
            return OpResult(false, "Hanya booking berstatus menunggu yang dapat ditolak.")
        }
        if (reason.trim().length < 5) {
            return OpResult(false, "Alasan penolakan minimal 5 karakter.")
        }

        database.bookingDao().review(bookingId, "rejected", reason.trim(), adminId)
        return OpResult(true, "Booking ditolak.")
    }

    suspend fun cancel(context: Context, bookingId: Long, actorId: Long, actorRole: String): OpResult {
        val database = db(context)
        val booking = database.bookingDao().get(bookingId)
            ?: return OpResult(false, "Booking tidak ditemukan.")

        val isOwner = booking.userId == actorId
        val isAdmin = actorRole == "admin"
        if (!isOwner && !isAdmin) {
            return OpResult(false, "Anda hanya dapat membatalkan peminjaman milik sendiri.")
        }
        if (booking.status != "pending" && booking.status != "approved") {
            return OpResult(false, "Booking dengan status ini tidak dapat dibatalkan.")
        }

        database.bookingDao().cancel(bookingId)
        return OpResult(true, "Booking dibatalkan.")
    }

    /* ----------------------------- Ruangan ----------------------------- */

    suspend fun saveRoom(context: Context, room: RoomEntity, isNew: Boolean): OpResult {
        val database = db(context)
        val duplicate = database.roomDao().countByCode(room.code, if (isNew) -1L else room.id)
        if (duplicate > 0) {
            return OpResult(false, "Kode ruangan sudah dipakai ruangan lain.")
        }
        if (room.name.isBlank()) return OpResult(false, "Nama ruangan wajib diisi.")
        if (room.capacity < 1) return OpResult(false, "Kapasitas minimal 1 orang.")

        if (isNew) {
            database.roomDao().insert(room)
            return OpResult(true, "Ruangan berhasil ditambahkan.")
        }
        database.roomDao().update(room)
        return OpResult(true, "Ruangan berhasil diperbarui.")
    }

    suspend fun deleteRoom(context: Context, room: RoomEntity): OpResult {
        db(context).roomDao().delete(room)
        return OpResult(true, "Ruangan ${room.name} berhasil dihapus.")
    }

    /* ----------------------------- Pengguna ----------------------------- */

    suspend fun saveUser(
        context: Context,
        user: User,
        rawPassword: String?,
        isNew: Boolean
    ): OpResult {
        val database = db(context)
        val existing = database.userDao().findByEmail(user.email)
        if (existing != null && existing.id != user.id) {
            return OpResult(false, "Email sudah dipakai pengguna lain.")
        }
        if (user.name.trim().length < 3) return OpResult(false, "Nama minimal 3 karakter.")
        if (user.role == "student" && user.classId == null) {
            return OpResult(false, "Siswa wajib memiliki kelas.")
        }

        val finalUser = if (!rawPassword.isNullOrBlank()) {
            user.copy(password = Password.hash(rawPassword))
        } else {
            user
        }

        if (isNew) {
            if (rawPassword.isNullOrBlank()) return OpResult(false, "Kata sandi wajib diisi untuk pengguna baru.")
            if (rawPassword.length < 6) return OpResult(false, "Kata sandi minimal 6 karakter.")
            database.userDao().insert(finalUser.copy(id = 0))
            return OpResult(true, "Pengguna berhasil ditambahkan.")
        }

        database.userDao().update(finalUser)
        return OpResult(true, "Data pengguna berhasil diperbarui.")
    }

    suspend fun toggleUser(context: Context, user: User): OpResult {
        val active = !user.isActive
        db(context).userDao().setActive(user.id, active)
        return OpResult(true, "Akun ${user.name} ${if (active) "diaktifkan" else "dinonaktifkan"}.")
    }

    suspend fun deleteUser(context: Context, user: User): OpResult {
        db(context).userDao().delete(user)
        return OpResult(true, "Pengguna ${user.name} berhasil dihapus.")
    }

    /* ----------------------------- Akademik ----------------------------- */

    suspend fun saveScore(context: Context, score: Score, isNew: Boolean, actor: User): OpResult {
        val database = db(context)
        val subject = database.academicDao().getSubject(score.subjectId)
            ?: return OpResult(false, "Mata pelajaran tidak ditemukan.")

        if (actor.role == "teacher" && subject.teacherId != actor.id) {
            return OpResult(false, "Anda hanya dapat mengelola nilai mata pelajaran yang Anda ampu.")
        }
        if (score.score < 0 || score.score > score.maxScore) {
            return OpResult(false, "Nilai harus berada di antara 0 dan ${score.maxScore.toInt()}.")
        }
        if (score.title.trim().length < 3) {
            return OpResult(false, "Judul penilaian minimal 3 karakter.")
        }

        if (isNew) {
            database.academicDao().insertScore(score.copy(id = 0))
            return OpResult(true, "Nilai berhasil disimpan.")
        }
        database.academicDao().updateScore(score)
        return OpResult(true, "Nilai berhasil diperbarui.")
    }

    suspend fun deleteScore(context: Context, score: Score): OpResult {
        db(context).academicDao().deleteScore(score)
        return OpResult(true, "Nilai berhasil dihapus.")
    }
}
