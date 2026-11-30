package com.smk.rooma.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/* ==============================================================
   Tabel database (Room / SQLite)
   ============================================================== */

@Entity(tableName = "classes")
data class SchoolClass(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val password: String,
    val role: String,            // admin | teacher | student
    val identifier: String = "", // NIP / NIS
    val phone: String = "",
    val classId: Long? = null,
    val subjectFocus: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String,
    val building: String,
    val floor: String,
    val capacity: Int,
    val type: String,          // classroom | lab | hall | office
    val facilities: String,    // dipisah tanda "|"
    val status: String,        // available | maintenance | inactive
    val description: String = ""
)

@Entity(
    tableName = "bookings",
    indices = [Index("roomId"), Index("userId"), Index("date")]
)
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomId: Long,
    val userId: Long,
    val date: String,       // yyyy-MM-dd
    val startTime: String,  // HH:mm
    val endTime: String,    // HH:mm
    val purpose: String,
    val notes: String = "",
    val participants: Int,
    val status: String,     // pending | approved | rejected | cancelled
    val rejectionReason: String = "",
    val reviewedBy: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String,
    val teacherId: Long? = null,
    val classId: Long? = null
)

@Entity(
    tableName = "scores",
    indices = [Index("studentId"), Index("subjectId")]
)
data class Score(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val studentId: Long,
    val type: String,     // assignment | exam
    val title: String,
    val score: Double,
    val maxScore: Double = 100.0,
    val weight: Double = 1.0,
    val date: String
)

/* ==============================================================
   Model tampilan (hasil JOIN)
   ============================================================== */

data class RoomWithUsage(
    @Embedded val room: RoomEntity,
    val occupiedNow: Int = 0
) {
    val facilitiesList: List<String>
        get() = room.facilities.split("|").filter { it.isNotBlank() }

    /** Tersedia / Dipakai / Perbaikan / Nonaktif */
    val liveStatus: String
        get() = when {
            room.status != "available" -> room.status
            occupiedNow > 0 -> "occupied"
            else -> "available"
        }
}

data class BookingRow(
    @Embedded val booking: Booking,
    val roomName: String,
    val roomCode: String,
    val userName: String,
    val userClass: String?
)

data class SubjectProgress(
    val subjectId: Long,
    val subjectName: String,
    val teacherName: String?,
    val average: Double?,
    val totalScores: Int
)

data class ClassProgress(
    val studentId: Long,
    val studentName: String,
    val identifier: String,
    val scoreCount: Int,
    val average: Double?
)

data class ScoreRow(
    @Embedded val score: Score,
    val subjectName: String,
    val studentName: String
)
