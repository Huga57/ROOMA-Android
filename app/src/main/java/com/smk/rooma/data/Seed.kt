package com.smk.rooma.data

import com.smk.rooma.util.Formats

import java.security.MessageDigest
import java.time.LocalDate

/**
 * Hash kata sandi (SHA-256) agar tidak tersimpan sebagai teks biasa.
 * Untuk produksi gunakan algoritma dengan salt seperti bcrypt/Argon2.
 */
object Password {
    fun hash(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun matches(raw: String, hashed: String): Boolean = hash(raw) == hashed
}

/**
 * Data contoh — sama dengan data demo pada versi web.
 * Tanggal booking dibuat relatif terhadap hari ini agar dashboard selalu berisi.
 */
object Seed {

    private fun iso(offsetDays: Long): String = Formats.today().plusDays(offsetDays).toString()

    suspend fun populate(db: AppDatabase) {
        val userDao = db.userDao()
        val roomDao = db.roomDao()
        val academicDao = db.academicDao()
        val bookingDao = db.bookingDao()

        if (userDao.count() > 0) return

        // ---------------- Kelas ----------------
        val xRpl1 = userDao.insertClass(SchoolClass(name = "X RPL 1"))
        val xRpl2 = userDao.insertClass(SchoolClass(name = "X RPL 2"))
        val xiRpl1 = userDao.insertClass(SchoolClass(name = "XI RPL 1"))
        val xiRpl2 = userDao.insertClass(SchoolClass(name = "XI RPL 2"))
        userDao.insertClass(SchoolClass(name = "XII RPL 1"))
        userDao.insertClass(SchoolClass(name = "X TKJ 1"))

        // ---------------- Pengguna ----------------
        val admin = userDao.insert(
            User(
                name = "Dewi Lestari",
                email = "admin@admin.smktelkom-pwt.sch.id",
                password = Password.hash("Admin7510"),
                role = "admin",
                identifier = "ADMIN001",
                phone = "0812-1000-0001"
            )
        )
        val budi = userDao.insert(
            User(
                name = "Budi Santoso",
                email = "budi.santoso@smktelkom-pwt.sch.id",
                password = Password.hash("guru123"),
                role = "teacher",
                identifier = "GURU001",
                phone = "0812-1000-0002",
                subjectFocus = "Matematika"
            )
        )
        val siti = userDao.insert(
            User(
                name = "Siti Nurhaliza",
                email = "siti.nurhaliza@smktelkom-pwt.sch.id",
                password = Password.hash("guru123"),
                role = "teacher",
                identifier = "GURU002",
                phone = "0812-1000-0003",
                subjectFocus = "Bahasa Indonesia"
            )
        )
        val rani = userDao.insert(
            User(
                name = "Rani Puspita, S.Pd.",
                email = "rani.puspita@smktelkom-pwt.sch.id",
                password = Password.hash("guru123"),
                role = "teacher",
                identifier = "GURU003",
                phone = "0812-1000-0004",
                subjectFocus = "Pemrograman"
            )
        )
        val ahmad = userDao.insert(
            User(
                name = "Ahmad Rizky",
                email = "ahmad.rizky@smktelkom-pwt.sch.id",
                password = Password.hash("guru123"),
                role = "teacher",
                identifier = "GURU004",
                phone = "0812-1000-0005",
                subjectFocus = "Sejarah Indonesia"
            )
        )

        // Wali kelas sesuai akun sekolah
        userDao.insert(
            User(
                name = "Ibu Peri",
                email = "ibu.peri@smktelkom-pwt.sch.id",
                password = Password.hash("Nadia0mdpl"),
                role = "teacher",
                identifier = "NIP-2024-001",
                phone = "0812-1000-0006",
                subjectFocus = "Wali Kelas"
            )
        )

        val andi = userDao.insert(
            User(
                name = "Andi Saputra",
                email = "andi.saputra@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231001",
                phone = "0813-2000-0001",
                classId = xiRpl2
            )
        )
        val sitiA = userDao.insert(
            User(
                name = "Siti Aminah",
                email = "siti.aminah@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231002",
                phone = "0813-2000-0002",
                classId = xiRpl2
            )
        )
        val rizky = userDao.insert(
            User(
                name = "Rizky Pratama",
                email = "rizky.pratama@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231003",
                phone = "0813-2000-0003",
                classId = xiRpl2
            )
        )
        val nadia = userDao.insert(
            User(
                name = "Nadia Kusuma Putri",
                email = "nadia.kusuma@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231004",
                phone = "0813-2000-0004",
                classId = xiRpl2
            )
        )
        val clara = userDao.insert(
            User(
                name = "Clara Maharani",
                email = "clara.maharani@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231006",
                phone = "0813-2000-0006",
                classId = xiRpl2
            )
        )
        val bagas = userDao.insert(
            User(
                name = "Bagas Wirawan",
                email = "bagas.wirawan@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231005",
                phone = "0813-2000-0005",
                classId = xiRpl1
            )
        )
        userDao.insert(
            User(
                name = "Fajar Nugroho",
                email = "fajar.nugroho@student.smktelkom-pwt.sch.id",
                password = Password.hash("siswa123"),
                role = "student",
                identifier = "NIS.20231007",
                phone = "0813-2000-0007",
                classId = xRpl2
            )
        )

        // Lima akun siswa resmi (password awal: hihuuu123)
        userDao.insert(
            User(
                name = "Siswa 47", email = "47@student.smktelkom-pwt.sch.id",
                password = Password.hash("hihuuu123"), role = "student",
                identifier = "47", phone = "", classId = xiRpl2
            )
        )
        userDao.insert(
            User(
                name = "Siswa 77", email = "77@student.smktelkom-pwt.sch.id",
                password = Password.hash("hihuuu123"), role = "student",
                identifier = "77", phone = "", classId = xiRpl2
            )
        )
        userDao.insert(
            User(
                name = "Siswa 26", email = "26@student.smktelkom-pwt.sch.id",
                password = Password.hash("hihuuu123"), role = "student",
                identifier = "26", phone = "", classId = xiRpl2
            )
        )
        userDao.insert(
            User(
                name = "Siswa 50", email = "50@student.smktelkom-pwt.sch.id",
                password = Password.hash("hihuuu123"), role = "student",
                identifier = "50", phone = "", classId = xiRpl2
            )
        )
        userDao.insert(
            User(
                name = "Siswa 41", email = "41@student.smktelkom-pwt.sch.id",
                password = Password.hash("hihuuu123"), role = "student",
                identifier = "41", phone = "", classId = xiRpl2
            )
        )

        // ---------------- Ruangan ----------------
        val labRpl = roomDao.insert(
            RoomEntity(
                name = "Lab RPL", code = "R-RPL-01", building = "Gedung RPL", floor = "Lantai 1",
                capacity = 40, type = "lab",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC|Komputer|Jaringan internet",
                status = "available",
                description = "Laboratorium rekayasa perangkat lunak dengan 40 unit komputer."
            )
        )
        val labTja = roomDao.insert(
            RoomEntity(
                name = "Lab TJA", code = "R-TJA-01", building = "Gedung TKJ", floor = "Lantai 1",
                capacity = 36, type = "lab",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC|Perangkat jaringan",
                status = "available",
                description = "Laboratorium teknik jaringan komputer."
            )
        )
        val seni = roomDao.insert(
            RoomEntity(
                name = "Ruang Seni Budaya", code = "R-SBD-01", building = "Gedung Utama", floor = "Lantai 2",
                capacity = 32, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Sound system",
                status = "maintenance",
                description = "Ruang praktik seni dan budaya siswa."
            )
        )
        val b15 = roomDao.insert(
            RoomEntity(
                name = "Ruang Kelas B 1.5", code = "R-B15", building = "Gedung B", floor = "Lantai 1",
                capacity = 30, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC",
                status = "available"
            )
        )
        val d11 = roomDao.insert(
            RoomEntity(
                name = "Ruang Kelas D 1.1", code = "R-D11", building = "Gedung D", floor = "Lantai 1",
                capacity = 40, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC|Kipas angin",
                status = "available"
            )
        )
        val a33 = roomDao.insert(
            RoomEntity(
                name = "Ruang Kelas A 3.3", code = "R-A33", building = "Gedung A", floor = "Lantai 3",
                capacity = 40, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC",
                status = "available"
            )
        )
        val a14 = roomDao.insert(
            RoomEntity(
                name = "Ruang Kelas A 1.4", code = "R-A14", building = "Gedung A", floor = "Lantai 1",
                capacity = 36, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC",
                status = "available"
            )
        )
        val a25 = roomDao.insert(
            RoomEntity(
                name = "Ruang Kelas A 2.5", code = "R-A25", building = "Gedung A", floor = "Lantai 2",
                capacity = 36, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Proyektor|AC",
                status = "available"
            )
        )
        val rpsSelatan = roomDao.insert(
            RoomEntity(
                name = "RPS Selatan", code = "R-RPS-S", building = "Gedung RPS", floor = "Lantai 1",
                capacity = 30, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Kipas angin",
                status = "available"
            )
        )
        val rpsUtara = roomDao.insert(
            RoomEntity(
                name = "RPS Utara", code = "R-RPS-U", building = "Gedung RPS", floor = "Lantai 1",
                capacity = 28, type = "classroom",
                facilities = "Meja dan kursi|Papan tulis|Kipas angin",
                status = "available"
            )
        )
        val aula = roomDao.insert(
            RoomEntity(
                name = "Aula Serbaguna", code = "R-AULA", building = "Gedung Utama", floor = "Lantai 1",
                capacity = 200, type = "hall",
                facilities = "Meja dan kursi|Sound system|Proyektor|Panggung|AC",
                status = "available",
                description = "Aula besar untuk kegiatan sekolah dan seminar."
            )
        )
        roomDao.insert(
            RoomEntity(
                name = "Lab Multimedia", code = "R-MUL-01", building = "Gedung RPL", floor = "Lantai 2",
                capacity = 32, type = "lab",
                facilities = "Meja dan kursi|Komputer|Proyektor|AC|Printer",
                status = "available",
                description = "Laboratorium desain dan multimedia."
            )
        )

        // ---------------- Mata pelajaran ----------------
        val mat11 = academicDao.insertSubject(
            Subject(name = "Matematika", code = "MTK-11", teacherId = budi, classId = xiRpl2)
        )
        val bind11 = academicDao.insertSubject(
            Subject(name = "Bahasa Indonesia", code = "BIND-11", teacherId = siti, classId = xiRpl2)
        )
        val pweb11 = academicDao.insertSubject(
            Subject(name = "Pemrograman Web", code = "PWEB-11", teacherId = rani, classId = xiRpl2)
        )
        val sej11 = academicDao.insertSubject(
            Subject(name = "Sejarah Indonesia", code = "SEJ-11", teacherId = ahmad, classId = xiRpl2)
        )
        val mat10 = academicDao.insertSubject(
            Subject(name = "Matematika", code = "MTK-10", teacherId = budi, classId = xRpl1)
        )

        // ---------------- Nilai ----------------
        val subjects = listOf(mat11 to "Matematika", bind11 to "Bahasa Indonesia",
            pweb11 to "Pemrograman Web", sej11 to "Sejarah Indonesia")
        val students = listOf(andi to 84.0, sitiA to 90.0, rizky to 70.0, nadia to 95.0, clara to 81.0)
        val titles = listOf("Tugas 1", "Ujian Tengah Semester", "Tugas 2")
        val types = listOf("assignment", "exam", "assignment")
        val weights = listOf(1.0, 2.0, 1.0)

        for ((studentId, base) in students) {
            subjects.forEachIndexed { index, (subjectId, subjectName) ->
                titles.forEachIndexed { k, title ->
                    val score = (base + listOf(3.0, -4.0, 6.0)[k] + index * 1.5).coerceIn(45.0, 100.0)
                    academicDao.insertScore(
                        Score(
                            subjectId = subjectId,
                            studentId = studentId,
                            type = types[k],
                            title = "$title — $subjectName",
                            score = score,
                            maxScore = 100.0,
                            weight = weights[k],
                            date = iso(-70L + k * 21L + index * 3L)
                        )
                    )
                }
            }
        }
        // nilai siswa kelas lain
        academicDao.insertScore(
            Score(subjectId = mat10, studentId = bagas, type = "assignment", title = "Tugas Fungsi Kuadrat",
                score = 84.0, date = iso(-30))
        )
        academicDao.insertScore(
            Score(subjectId = mat10, studentId = bagas, type = "exam", title = "UTS Matematika",
                score = 80.0, weight = 2.0, date = iso(-25))
        )

        // ---------------- Booking ----------------
        bookingDao.insert(
            Booking(roomId = labTja, userId = andi, date = iso(0), startTime = "08:00", endTime = "10:00",
                purpose = "Praktikum konfigurasi jaringan kelas XI RPL 2", participants = 30,
                status = "approved", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = rpsSelatan, userId = sitiA, date = iso(0), startTime = "10:00", endTime = "12:00",
                purpose = "Latihan presentasi proyek akhir", participants = 25, status = "pending")
        )
        bookingDao.insert(
            Booking(roomId = a14, userId = rizky, date = iso(0), startTime = "13:00", endTime = "15:00",
                purpose = "Rapat persiapan acara OSIS", participants = 25, status = "pending")
        )
        bookingDao.insert(
            Booking(roomId = rpsSelatan, userId = budi, date = iso(0), startTime = "13:00", endTime = "15:00",
                purpose = "Remedial Matematika kelas XI RPL 2", participants = 15,
                status = "approved", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = labRpl, userId = nadia, date = iso(1), startTime = "07:30", endTime = "09:30",
                purpose = "Praktikum Pemrograman Web — kelas tambahan", participants = 36,
                status = "approved", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = aula, userId = rani, date = iso(1), startTime = "09:00", endTime = "12:00",
                purpose = "Sosialisasi program sekolah", participants = 150,
                status = "approved", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = d11, userId = clara, date = iso(2), startTime = "08:00", endTime = "10:00",
                purpose = "Diskusi kelompok proyek PKK", participants = 30, status = "pending")
        )
        bookingDao.insert(
            Booking(roomId = b15, userId = budi, date = iso(2), startTime = "10:00", endTime = "12:00",
                purpose = "Ulangan harian Matematika", participants = 32,
                status = "approved", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = seni, userId = sitiA, date = iso(-1), startTime = "13:00", endTime = "15:00",
                purpose = "Latihan paduan suara", participants = 20, status = "rejected",
                rejectionReason = "Ruangan sedang dalam perbaikan (maintenance).", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = a33, userId = rizky, date = iso(-2), startTime = "14:00", endTime = "16:00",
                purpose = "Kegiatan ekstrakurikuler robotik", participants = 18, status = "cancelled")
        )
        bookingDao.insert(
            Booking(roomId = a25, userId = andi, date = iso(-6), startTime = "08:00", endTime = "10:00",
                purpose = "Belajar kelompok Matematika", participants = 12,
                status = "approved", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = rpsUtara, userId = clara, date = iso(-7), startTime = "13:00", endTime = "15:00",
                purpose = "Rapat pengurus MPK", participants = 20, status = "rejected",
                rejectionReason = "Bentrok dengan jadwal ujian sekolah.", reviewedBy = admin)
        )
        bookingDao.insert(
            Booking(roomId = labRpl, userId = siti, date = iso(4), startTime = "09:00", endTime = "11:00",
                purpose = "Pelatihan literasi digital guru", participants = 28, status = "pending")
        )
        bookingDao.insert(
            Booking(roomId = labRpl, userId = nadia, date = iso(5), startTime = "08:00", endTime = "11:00",
                purpose = "Workshop desain UI/UX untuk siswa", participants = 30, status = "pending")
        )
    }
}
