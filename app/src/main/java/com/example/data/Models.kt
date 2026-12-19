package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AttendanceStatus(val label: String, val shortLabel: String) {
    HADIR("Hadir", "H"),
    TERLAMBAT("Terlambat", "T"),
    IZIN("Izin", "I"),
    SAKIT("Sakit", "S"),
    ALPA("Tanpa Keterangan", "TK");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: HADIR
    }
}

enum class ScanMode(val label: String, val shortLabel: String) {
    CHECK_IN("Datang (Masuk)", "Datang"),
    CHECK_OUT("Pulang", "Pulang")
}

enum class RecordedMethod {
    QR,
    MANUAL;

    companion object {
        fun fromRaw(raw: String?): RecordedMethod =
            entries.firstOrNull { it.name == raw } ?: QR
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class TeacherProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teacherName: String = "",
    val teacherEmail: String = "",
    val schoolName: String = DEFAULT_SCHOOL_NAME,
    val principalName: String = "",
    val principalNip: String = "",
    val teacherNip: String = "",
    val schoolCity: String = DEFAULT_SCHOOL_CITY,
    val semester: String = DEFAULT_SEMESTER,
    val academicYear: String = DEFAULT_ACADEMIC_YEAR,
    val homeroomClass: String = "Semua Kelas",
    val arrivalCutoff: String = "07:30",
    val departureStart: String = "12:00",
    val autoOpenWhatsApp: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_SCHOOL_NAME = "UPT SD Negeri 029 Bentenna"
        const val DEFAULT_SCHOOL_CITY = "Baebunta"
        const val DEFAULT_SEMESTER = "GANJIL"
        const val DEFAULT_ACADEMIC_YEAR = "2026/2027"
    }
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val nisn: String = "",
    val nis: String = "",
    val gender: String = "L",
    val className: String = "Kelas 1",
    val parentName: String = "",
    val parentPhone: String = "",
    val qrCodeValue: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val nisn: String = "",
    val className: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val dateKey: String = "",
    val monthKey: String = "",
    val status: String = AttendanceStatus.HADIR.name,
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val waCheckInSent: Boolean = false,
    val waCheckOutSent: Boolean = false,
    val notes: String = "",
    val recordedMethod: String = RecordedMethod.QR.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): AttendanceStatus = AttendanceStatus.fromRaw(status)
    fun hasCheckIn(): Boolean = checkInTime.isNotBlank()
    fun hasCheckOut(): Boolean = checkOutTime.isNotBlank()
}

data class ScanOutcome(
    val student: Student,
    val record: AttendanceRecord,
    val mode: ScanMode,
    val alreadyRecorded: Boolean,
    val statusMessage: String,
    val shouldAutoOpenWhatsApp: Boolean
)

data class DailySummary(
    val totalStudents: Int = 0,
    val hadirCount: Int = 0,
    val terlambatCount: Int = 0,
    val pulangCount: Int = 0,
    val izinCount: Int = 0,
    val sakitCount: Int = 0,
    val alpaCount: Int = 0,
    val belumAbsenCount: Int = 0
) {
    val hadirTotal: Int get() = hadirCount + terlambatCount
    val attendanceRate: Float
        get() = if (totalStudents <= 0) 0f else hadirTotal.toFloat() / totalStudents.toFloat()
}

data class MonthlyStudentRecap(
    val student: Student,
    val hadir: Int = 0,
    val terlambat: Int = 0,
    val izin: Int = 0,
    val sakit: Int = 0,
    val alpa: Int = 0,
    val totalDaysRecorded: Int = 0
) {
    val presentTotal: Int get() = hadir + terlambat
    val percentage: Int
        get() = if (totalDaysRecorded <= 0) 0 else ((presentTotal * 100f) / totalDaysRecorded).toInt()
}
