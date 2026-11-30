package com.smk.rooma.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/* ==============================================================
   DAO — semua query memakai parameter terikat (aman dari SQL injection)
   ============================================================== */

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observe(id: Long): Flow<User?>

    @Query("SELECT * FROM users ORDER BY CASE role WHEN 'admin' THEN 0 WHEN 'teacher' THEN 1 ELSE 2 END, name")
    fun observeAll(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE role = 'student' AND isActive = 1 AND classId = :classId ORDER BY name")
    fun observeStudents(classId: Long): Flow<List<User>>

    @Query("SELECT * FROM users WHERE role = 'teacher' AND isActive = 1 ORDER BY name")
    suspend fun teachers(): List<User>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Insert
    suspend fun insert(user: User): Long

    @Update
    suspend fun update(user: User)

    @Query("UPDATE users SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Delete
    suspend fun delete(user: User)

    @Query("SELECT * FROM classes ORDER BY name")
    fun observeClasses(): Flow<List<SchoolClass>>

    @Query("SELECT * FROM classes ORDER BY name")
    suspend fun classes(): List<SchoolClass>

    @Insert
    suspend fun insertClass(item: SchoolClass): Long
}

@Dao
interface RoomDao {

    @Query(
        """
        SELECT r.*,
          (SELECT COUNT(*) FROM bookings b
             WHERE b.roomId = r.id AND b.date = :today AND b.status = 'approved'
               AND b.startTime <= :nowTime AND b.endTime > :nowTime) AS occupiedNow
        FROM rooms r
        ORDER BY r.name
        """
    )
    fun observeRooms(today: String, nowTime: String): Flow<List<RoomWithUsage>>

    @Query("SELECT * FROM rooms WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): RoomEntity?

    @Query("SELECT COUNT(*) FROM rooms")
    suspend fun count(): Int

    @Insert
    suspend fun insert(room: RoomEntity): Long

    @Update
    suspend fun update(room: RoomEntity)

    @Delete
    suspend fun delete(room: RoomEntity)

    @Query("SELECT COUNT(*) FROM rooms WHERE code = :code AND id <> :exceptId")
    suspend fun countByCode(code: String, exceptId: Long): Int
}

@Dao
interface BookingDao {

    @Query(
        """
        SELECT b.*, r.name AS roomName, r.code AS roomCode,
               u.name AS userName, c.name AS userClass
        FROM bookings b
        JOIN rooms r ON r.id = b.roomId
        JOIN users u ON u.id = b.userId
        LEFT JOIN classes c ON c.id = u.classId
        ORDER BY b.date DESC, b.startTime DESC
        """
    )
    fun observeAll(): Flow<List<BookingRow>>

    @Query(
        """
        SELECT b.*, r.name AS roomName, r.code AS roomCode,
               u.name AS userName, c.name AS userClass
        FROM bookings b
        JOIN rooms r ON r.id = b.roomId
        JOIN users u ON u.id = b.userId
        LEFT JOIN classes c ON c.id = u.classId
        WHERE b.userId = :userId
        ORDER BY b.date DESC, b.startTime DESC
        """
    )
    fun observeByUser(userId: Long): Flow<List<BookingRow>>

    @Query(
        """
        SELECT b.*, r.name AS roomName, r.code AS roomCode,
               u.name AS userName, c.name AS userClass
        FROM bookings b
        JOIN rooms r ON r.id = b.roomId
        JOIN users u ON u.id = b.userId
        LEFT JOIN classes c ON c.id = u.classId
        WHERE b.date = :date AND b.status IN ('approved','pending')
        ORDER BY b.startTime
        """
    )
    fun observeOnDate(date: String): Flow<List<BookingRow>>

    @Query(
        """
        SELECT b.*, r.name AS roomName, r.code AS roomCode,
               u.name AS userName, c.name AS userClass
        FROM bookings b
        JOIN rooms r ON r.id = b.roomId
        JOIN users u ON u.id = b.userId
        LEFT JOIN classes c ON c.id = u.classId
        WHERE b.id = :id LIMIT 1
        """
    )
    suspend fun getRow(id: Long): BookingRow?

    /** Cek bentrok: hanya booking disetujui yang dihitung (sama seperti versi web). */
    @Query(
        """
        SELECT COUNT(*) FROM bookings
        WHERE roomId = :roomId AND date = :date AND status = 'approved'
          AND id <> :exceptId
          AND startTime < :endTime AND endTime > :startTime
        """
    )
    suspend fun countApprovedConflict(
        roomId: Long, date: String, startTime: String, endTime: String, exceptId: Long = 0
    ): Int

    /** Cek bentrok terhadap booking yang masih menunggu (agar tidak dobel pengajuan). */
    @Query(
        """
        SELECT COUNT(*) FROM bookings
        WHERE roomId = :roomId AND date = :date AND status IN ('approved','pending')
          AND id <> :exceptId
          AND startTime < :endTime AND endTime > :startTime
        """
    )
    suspend fun countActiveConflict(
        roomId: Long, date: String, startTime: String, endTime: String, exceptId: Long = 0
    ): Int

    @Query(
        """
        SELECT * FROM bookings
        WHERE roomId = :roomId AND date = :date AND status IN ('approved','pending')
          AND startTime < :endTime AND endTime > :startTime
        ORDER BY startTime LIMIT 1
        """
    )
    suspend fun findConflict(
        roomId: Long, date: String, startTime: String, endTime: String
    ): Booking?

    @Insert
    suspend fun insert(booking: Booking): Long

    @Query("UPDATE bookings SET status = :status, rejectionReason = :reason, reviewedBy = :reviewer WHERE id = :id")
    suspend fun review(id: Long, status: String, reason: String, reviewer: Long?)

    @Query("UPDATE bookings SET status = 'cancelled' WHERE id = :id")
    suspend fun cancel(id: Long)

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): Booking?
}

@Dao
interface AcademicDao {

    @Query("SELECT * FROM subjects ORDER BY name")
    fun observeSubjects(): Flow<List<Subject>>

    @Query("SELECT * FROM subjects WHERE teacherId = :teacherId ORDER BY name")
    fun observeSubjectsByTeacher(teacherId: Long): Flow<List<Subject>>

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    suspend fun getSubject(id: Long): Subject?

    @Query(
        """
        SELECT s.id AS subjectId, s.name AS subjectName, t.name AS teacherName,
               AVG(sc.score * 100.0 / sc.maxScore) AS average,
               COUNT(sc.id) AS totalScores
        FROM subjects s
        LEFT JOIN users t ON t.id = s.teacherId
        JOIN scores sc ON sc.subjectId = s.id AND sc.studentId = :studentId
        GROUP BY s.id
        ORDER BY s.name
        """
    )
    fun observeSubjectProgress(studentId: Long): Flow<List<SubjectProgress>>

    @Query(
        """
        SELECT u.id AS studentId, u.name AS studentName, u.identifier AS identifier,
               COUNT(sc.id) AS scoreCount,
               AVG(sc.score * 100.0 / sc.maxScore) AS average
        FROM users u
        LEFT JOIN scores sc ON sc.studentId = u.id
        WHERE u.role = 'student' AND u.isActive = 1 AND u.classId = :classId
        GROUP BY u.id
        ORDER BY average DESC, u.name
        """
    )
    fun observeClassProgress(classId: Long): Flow<List<ClassProgress>>

    @Query(
        """
        SELECT sc.*, s.name AS subjectName, u.name AS studentName
        FROM scores sc
        JOIN subjects s ON s.id = sc.subjectId
        JOIN users u ON u.id = sc.studentId
        WHERE sc.studentId = :studentId
        ORDER BY sc.date DESC
        """
    )
    fun observeScores(studentId: Long): Flow<List<ScoreRow>>

    @Query("SELECT * FROM scores WHERE id = :id LIMIT 1")
    suspend fun getScore(id: Long): Score?

    @Query("SELECT AVG(score * 100.0 / maxScore) FROM scores WHERE studentId = :studentId")
    suspend fun overallAverage(studentId: Long): Double?

    @Insert
    suspend fun insertSubject(subject: Subject): Long

    @Insert
    suspend fun insertScore(score: Score): Long

    @Update
    suspend fun updateScore(score: Score)

    @Delete
    suspend fun deleteScore(score: Score)

    @Query("SELECT COUNT(*) FROM scores")
    suspend fun countScores(): Int
}
