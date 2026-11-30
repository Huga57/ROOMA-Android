package com.smk.rooma.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.smk.rooma.R
import com.smk.rooma.data.RoomEntity
import com.smk.rooma.data.RoomWithUsage
import com.smk.rooma.data.SchoolClass
import com.smk.rooma.data.Score
import com.smk.rooma.data.Subject
import com.smk.rooma.data.User
import com.smk.rooma.databinding.DialogBookingFormBinding
import com.smk.rooma.databinding.DialogRejectBinding
import com.smk.rooma.databinding.DialogRoomFormBinding
import com.smk.rooma.databinding.DialogScoreFormBinding
import com.smk.rooma.databinding.DialogUserFormBinding
import com.smk.rooma.util.Formats
import java.time.LocalDate

/**
 * Kumpulan dialog form. Semua validasi ringan dilakukan di sini,
 * sedangkan aturan bisnis (bentrok jadwal, hak akses) ada di Repo.
 */
object Dialogs {

    private fun builder(context: Context, title: String, view: android.view.View, positive: String): AlertDialog {
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(view)
            .setPositiveButton(positive, null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.show()
        return dialog
    }

    /* ----------------------------- Ruangan ----------------------------- */

    fun roomForm(context: Context, existing: RoomEntity?, onSave: (RoomEntity) -> Unit) {
        val binding = DialogRoomFormBinding.inflate(LayoutInflater.from(context))
        val types = listOf("classroom" to "Ruang Kelas", "lab" to "Laboratorium", "hall" to "Aula", "office" to "Ruang Kantor")
        val statuses = listOf("available" to "Tersedia", "maintenance" to "Perbaikan", "inactive" to "Nonaktif")

        binding.roomTypeInput.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, types.map { it.second }))
        binding.roomStatusInput.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, statuses.map { it.second }))

        var typeValue = existing?.type ?: "classroom"
        var statusValue = existing?.status ?: "available"
        binding.roomTypeInput.setText(types.firstOrNull { it.first == typeValue }?.second ?: "Ruang Kelas", false)
        binding.roomStatusInput.setText(statuses.firstOrNull { it.first == statusValue }?.second ?: "Tersedia", false)
        binding.roomTypeInput.setOnItemClickListener { _, _, position, _ -> typeValue = types[position].first }
        binding.roomStatusInput.setOnItemClickListener { _, _, position, _ -> statusValue = statuses[position].first }

        existing?.let {
            binding.roomNameInput.setText(it.name)
            binding.roomCodeInput.setText(it.code)
            binding.roomBuildingInput.setText(it.building)
            binding.roomFloorInput.setText(it.floor)
            binding.roomCapacityInput.setText(it.capacity.toString())
            binding.roomFacilitiesInput.setText(it.facilities.split("|").joinToString(", "))
            binding.roomDescriptionInput.setText(it.description)
        } ?: run {
            binding.roomBuildingInput.setText("Gedung Utama")
            binding.roomFloorInput.setText("Lantai 1")
            binding.roomCapacityInput.setText("30")
        }

        val dialog = builder(context, if (existing == null) "Tambah Ruangan" else "Edit Ruangan", binding.root, "Simpan")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = binding.roomNameInput.text?.toString()?.trim().orEmpty()
            val code = binding.roomCodeInput.text?.toString()?.trim().orEmpty().uppercase()
            val capacity = binding.roomCapacityInput.text?.toString()?.toIntOrNull() ?: 0

            when {
                name.length < 2 -> toast(context, "Nama ruangan minimal 2 karakter.")
                code.isEmpty() -> toast(context, "Kode ruangan wajib diisi.")
                capacity < 1 -> toast(context, "Kapasitas minimal 1 orang.")
                else -> {
                    val room = RoomEntity(
                        id = existing?.id ?: 0,
                        name = name,
                        code = code,
                        building = binding.roomBuildingInput.text?.toString()?.trim().orEmpty(),
                        floor = binding.roomFloorInput.text?.toString()?.trim().orEmpty(),
                        capacity = capacity,
                        type = typeValue,
                        facilities = binding.roomFacilitiesInput.text?.toString().orEmpty()
                            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString("|"),
                        status = statusValue,
                        description = binding.roomDescriptionInput.text?.toString().orEmpty()
                    )
                    onSave(room)
                    dialog.dismiss()
                }
            }
        }
    }

    /* ----------------------------- Booking ----------------------------- */

    fun bookingForm(
        context: Context,
        rooms: List<RoomWithUsage>,
        preselectedRoomId: Long?,
        onSave: (roomId: Long, date: String, start: String, end: String, purpose: String, notes: String, participants: Int) -> Unit
    ) {
        val binding = DialogBookingFormBinding.inflate(LayoutInflater.from(context))
        val labels = rooms.map { "${it.room.name} — ${it.room.capacity} orang" }
        binding.roomDropdown.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, labels))

        var roomId = preselectedRoomId ?: rooms.firstOrNull()?.room?.id ?: 0L
        var date = Formats.todayIso()
        var start = "08:00"
        var end = "10:00"

        rooms.firstOrNull { it.room.id == roomId }?.let {
            binding.roomDropdown.setText("${it.room.name} — ${it.room.capacity} orang", false)
        }
        binding.roomDropdown.setOnItemClickListener { _, _, position, _ -> roomId = rooms[position].room.id }

        binding.dateButton.text = Formats.dateLong(date)
        binding.startButton.text = "Mulai ${start.replace(":", ".")}"
        binding.endButton.text = "Selesai ${end.replace(":", ".")}"
        binding.participantsInput.setText("20")

        binding.dateButton.setOnClickListener {
            val current = Formats.parse(date) ?: Formats.today()
            val dialog = DatePickerDialog(context, { _, year, month, day ->
                date = LocalDate.of(year, month + 1, day).toString()
                binding.dateButton.text = Formats.dateLong(date)
            }, current.year, current.monthValue - 1, current.dayOfMonth)

            // Tanggal lampau tidak bisa dipilih; tanggal mendatang bebas (tanpa maxDate).
            val todayMillis = Formats.today()
                .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            dialog.datePicker.minDate = todayMillis
            dialog.show()
        }

        binding.startButton.setOnClickListener {
            val h = start.substring(0, 2).toInt()
            val m = start.substring(3, 5).toInt()
            TimePickerDialog(context, { _, hour, minute ->
                start = String.format("%02d:%02d", hour, minute)
                binding.startButton.text = "Mulai ${start.replace(":", ".")}"
            }, h, m, true).show()
        }

        binding.endButton.setOnClickListener {
            val h = end.substring(0, 2).toInt()
            val m = end.substring(3, 5).toInt()
            TimePickerDialog(context, { _, hour, minute ->
                end = String.format("%02d:%02d", hour, minute)
                binding.endButton.text = "Selesai ${end.replace(":", ".")}"
            }, h, m, true).show()
        }

        val dialog = builder(context, "Ajukan Peminjaman", binding.root, "Kirim")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val purpose = binding.purposeInput.text?.toString()?.trim().orEmpty()
            val notes = binding.notesInput.text?.toString()?.trim().orEmpty()
            val participants = binding.participantsInput.text?.toString()?.toIntOrNull() ?: 0
            when {
                roomId == 0L -> toast(context, "Pilih ruangan terlebih dahulu.")
                date < Formats.todayIso() -> toast(context, "Tanggal tidak boleh di masa lalu.")
                purpose.length < 5 -> toast(context, "Tujuan peminjaman minimal 5 karakter.")
                participants < 1 -> toast(context, "Jumlah peserta minimal 1 orang.")
                end <= start -> toast(context, "Jam selesai harus lebih besar dari jam mulai.")
                else -> {
                    onSave(roomId, date, start, end, purpose, notes, participants)
                    dialog.dismiss()
                }
            }
        }
    }

    /* ----------------------------- Nilai ----------------------------- */

    fun scoreForm(
        context: Context,
        subjects: List<Subject>,
        students: List<User>,
        existing: Score?,
        onSave: (Score) -> Unit
    ) {
        val binding = DialogScoreFormBinding.inflate(LayoutInflater.from(context))
        val typeLabels = listOf("assignment" to "Tugas", "exam" to "Ujian")

        binding.subjectDropdown.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, subjects.map { it.name }))
        binding.studentDropdown.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, students.map { it.name }))
        binding.typeDropdown.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, typeLabels.map { it.second }))

        var subjectId = existing?.subjectId ?: subjects.firstOrNull()?.id ?: 0L
        var studentId = existing?.studentId ?: students.firstOrNull()?.id ?: 0L
        var type = existing?.type ?: "assignment"
        var date = existing?.date ?: Formats.todayIso()

        subjects.firstOrNull { it.id == subjectId }?.let { binding.subjectDropdown.setText(it.name, false) }
        students.firstOrNull { it.id == studentId }?.let { binding.studentDropdown.setText(it.name, false) }
        binding.typeDropdown.setText(typeLabels.first { it.first == type }.second, false)
        binding.scoreDateButton.text = Formats.dateLong(date)
        binding.maxScoreInput.setText("100")

        existing?.let {
            binding.titleInput.setText(it.title)
            binding.scoreInput.setText(it.score.toString())
            binding.maxScoreInput.setText(it.maxScore.toString())
        }

        binding.subjectDropdown.setOnItemClickListener { _, _, position, _ -> subjectId = subjects[position].id }
        binding.studentDropdown.setOnItemClickListener { _, _, position, _ -> studentId = students[position].id }
        binding.typeDropdown.setOnItemClickListener { _, _, position, _ -> type = typeLabels[position].first }

        binding.scoreDateButton.setOnClickListener {
            val current = Formats.parse(date) ?: LocalDate.now()
            DatePickerDialog(context, { _, year, month, day ->
                date = LocalDate.of(year, month + 1, day).toString()
                binding.scoreDateButton.text = Formats.dateLong(date)
            }, current.year, current.monthValue - 1, current.dayOfMonth).show()
        }

        val dialog = builder(context, if (existing == null) "Input Nilai" else "Edit Nilai", binding.root, "Simpan")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val title = binding.titleInput.text?.toString()?.trim().orEmpty()
            val score = binding.scoreInput.text?.toString()?.toDoubleOrNull() ?: -1.0
            val max = binding.maxScoreInput.text?.toString()?.toDoubleOrNull() ?: 100.0

            when {
                subjectId == 0L -> toast(context, "Pilih mata pelajaran.")
                studentId == 0L -> toast(context, "Pilih siswa.")
                title.length < 3 -> toast(context, "Judul penilaian minimal 3 karakter.")
                score < 0 || score > max -> toast(context, "Nilai harus antara 0 dan ${max.toInt()}.")
                else -> {
                    onSave(
                        Score(
                            id = existing?.id ?: 0,
                            subjectId = subjectId,
                            studentId = studentId,
                            type = type,
                            title = title,
                            score = score,
                            maxScore = max,
                            weight = existing?.weight ?: if (type == "exam") 2.0 else 1.0,
                            date = date
                        )
                    )
                    dialog.dismiss()
                }
            }
        }
    }

    /* ----------------------------- Pengguna ----------------------------- */

    fun userForm(
        context: Context,
        classes: List<SchoolClass>,
        existing: User?,
        onSave: (User, String?) -> Unit
    ) {
        val binding = DialogUserFormBinding.inflate(LayoutInflater.from(context))
        val roles = listOf("student" to "Siswa", "teacher" to "Guru / Wali Kelas", "admin" to "Admin")

        binding.userRoleInput.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, roles.map { it.second }))
        binding.userClassInput.setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, classes.map { it.name }))

        var role = existing?.role ?: "student"
        var classId = existing?.classId ?: classes.firstOrNull()?.id

        binding.userRoleInput.setText(roles.first { it.first == role }.second, false)
        classes.firstOrNull { it.id == classId }?.let { binding.userClassInput.setText(it.name, false) }

        existing?.let {
            binding.userNameInput.setText(it.name)
            binding.userEmailInput.setText(it.email)
            binding.userIdentifierInput.setText(it.identifier)
            binding.userPhoneInput.setText(it.phone)
        }
        binding.userClassLayout.visibility = if (role == "student") android.view.View.VISIBLE else android.view.View.GONE

        binding.userRoleInput.setOnItemClickListener { _, _, position, _ ->
            role = roles[position].first
            binding.userClassLayout.visibility = if (role == "student") android.view.View.VISIBLE else android.view.View.GONE
        }
        binding.userClassInput.setOnItemClickListener { _, _, position, _ -> classId = classes[position].id }

        val dialog = builder(context, if (existing == null) "Tambah Pengguna" else "Edit Pengguna", binding.root, "Simpan")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = binding.userNameInput.text?.toString()?.trim().orEmpty()
            val email = binding.userEmailInput.text?.toString()?.trim().orEmpty()
            val password = binding.userPasswordInput.text?.toString().orEmpty()

            when {
                name.length < 3 -> toast(context, "Nama minimal 3 karakter.")
                !email.contains("@") -> toast(context, "Email tidak valid.")
                existing == null && password.length < 6 -> toast(context, "Kata sandi minimal 6 karakter.")
                role == "student" && classId == null -> toast(context, "Pilih kelas untuk siswa.")
                else -> {
                    val user = User(
                        id = existing?.id ?: 0,
                        name = name,
                        email = email,
                        password = existing?.password ?: "",
                        role = role,
                        identifier = binding.userIdentifierInput.text?.toString().orEmpty(),
                        phone = binding.userPhoneInput.text?.toString().orEmpty(),
                        classId = if (role == "student") classId else null,
                        subjectFocus = existing?.subjectFocus ?: "",
                        isActive = existing?.isActive ?: true
                    )
                    onSave(user, password.ifBlank { null })
                    dialog.dismiss()
                }
            }
        }
    }

    /* ----------------------------- Tolak booking ----------------------------- */

    fun rejectForm(context: Context, onConfirm: (String) -> Unit) {
        val binding = DialogRejectBinding.inflate(LayoutInflater.from(context))
        val dialog = builder(context, "Tolak Pengajuan", binding.root, "Tolak")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val reason = binding.reasonInput.text?.toString()?.trim().orEmpty()
            if (reason.length < 5) {
                toast(context, "Alasan minimal 5 karakter.")
            } else {
                onConfirm(reason)
                dialog.dismiss()
            }
        }
    }
}
