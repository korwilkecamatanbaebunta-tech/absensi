package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.example.data.AttendanceRecord
import com.example.data.AttendanceRepository
import com.example.data.AttendanceStatus
import com.example.data.DateTimeHelper
import com.example.data.ScanMode
import com.example.data.Student
import com.example.data.TeacherProfile

object WhatsAppHelper {

    private fun signatureOf(teacherName: String): String =
        teacherName.trim().ifBlank { "Guru / Wali Kelas" }

    private fun cleanText(value: String): String =
        value.trim().replace(Regex("\\s+"), " ")

    fun buildArrivalMessage(
        schoolName: String,
        studentName: String,
        nisn: String,
        className: String,
        parentName: String,
        dateKey: String,
        timeHHmmss: String,
        status: AttendanceStatus,
        notes: String = "",
        teacherName: String = ""
    ): String {
        val statusText = when (status) {
            AttendanceStatus.HADIR -> "Hadir (Tepat Waktu)"
            AttendanceStatus.TERLAMBAT -> "Hadir (Terlambat)"
            AttendanceStatus.IZIN -> "Izin (I)"
            AttendanceStatus.SAKIT -> "Sakit (S)"
            AttendanceStatus.ALPA -> "Tanpa Keterangan (TK)"
        }
        val greeting = DateTimeHelper.greetingByHour()
        val displayDate = DateTimeHelper.formatDisplayDate(dateKey)
        val displayTime = if (timeHHmmss.isNotBlank()) {
            "${DateTimeHelper.formatShortTime(timeHHmmss)} WITA"
        } else {
            "-"
        }
        val safeSchool = cleanText(schoolName).ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME }
        val safeStudent = cleanText(studentName)
        val safeClass = cleanText(className)
        val safeParent = cleanText(parentName).ifBlank { "Orang Tua/Wali" }
        val safeNotes = cleanText(notes)
        val teacherSign = signatureOf(teacherName)

        val lines = mutableListOf(
            "*$safeSchool*",
            "Laporan Kehadiran Murid",
            "",
            "$greeting, Bapak/Ibu *$safeParent*.",
            "Berikut informasi kehadiran ananda hari ini:",
            "",
            "• *Nama:* $safeStudent",
            "• *Kelas:* $safeClass",
            "• *Tanggal:* $displayDate",
            "• *Status:* $statusText"
        )

        if (status == AttendanceStatus.HADIR || status == AttendanceStatus.TERLAMBAT) {
            lines.add("• *Jam Masuk:* $displayTime")
        }
        if (safeNotes.isNotBlank()) {
            lines.add("• *Catatan:* $safeNotes")
        }

        val closing = when (status) {
            AttendanceStatus.SAKIT -> "Semoga ananda lekas sembuh dan dapat kembali belajar."
            AttendanceStatus.IZIN -> "Terima kasih atas pemberitahuannya."
            AttendanceStatus.ALPA -> "Mohon konfirmasi kehadiran ananda hari ini."
            AttendanceStatus.HADIR, AttendanceStatus.TERLAMBAT -> "Terima kasih atas perhatian dan kerja samanya."
        }

        lines.add("")
        lines.add(closing)
        lines.add("")
        lines.add("Salam hangat,")
        lines.add("*$teacherSign*")

        return lines.joinToString("\n")
    }

    fun buildDepartureMessage(
        schoolName: String,
        studentName: String,
        nisn: String,
        className: String,
        parentName: String,
        dateKey: String,
        checkInTime: String,
        checkOutTime: String,
        teacherName: String = ""
    ): String {
        val greeting = DateTimeHelper.greetingByHour()
        val displayDate = DateTimeHelper.formatDisplayDate(dateKey)
        val inText = if (checkInTime.isNotBlank()) "${DateTimeHelper.formatShortTime(checkInTime)} WITA" else "-"
        val outText = if (checkOutTime.isNotBlank()) "${DateTimeHelper.formatShortTime(checkOutTime)} WITA" else "-"
        val safeSchool = cleanText(schoolName).ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME }
        val safeStudent = cleanText(studentName)
        val safeClass = cleanText(className)
        val safeParent = cleanText(parentName).ifBlank { "Orang Tua/Wali" }
        val teacherSign = signatureOf(teacherName)

        return listOf(
            "*$safeSchool*",
            "Laporan Kepulangan Murid",
            "",
            "$greeting, Bapak/Ibu *$safeParent*.",
            "Kami informasikan bahwa ananda telah pulang sekolah:",
            "",
            "• *Nama:* $safeStudent",
            "• *Kelas:* $safeClass",
            "• *Tanggal:* $displayDate",
            "• *Jam Datang:* $inText",
            "• *Jam Pulang:* $outText",
            "",
            "Mohon pastikan ananda tiba di rumah dengan selamat.",
            "",
            "Salam hangat,",
            "*$teacherSign*"
        ).joinToString("\n")
    }

    fun buildMessageForRecord(
        record: AttendanceRecord,
        mode: ScanMode,
        schoolName: String = TeacherProfile.DEFAULT_SCHOOL_NAME,
        teacherName: String = ""
    ): String {
        return if (mode == ScanMode.CHECK_OUT && record.hasCheckOut()) {
            buildDepartureMessage(
                schoolName = schoolName,
                studentName = record.studentName,
                nisn = record.nisn,
                className = record.className,
                parentName = record.parentName.ifBlank { "Orang Tua/Wali" },
                dateKey = record.dateKey,
                checkInTime = record.checkInTime,
                checkOutTime = record.checkOutTime,
                teacherName = teacherName
            )
        } else {
            buildArrivalMessage(
                schoolName = schoolName,
                studentName = record.studentName,
                nisn = record.nisn,
                className = record.className,
                parentName = record.parentName.ifBlank { "Orang Tua/Wali" },
                dateKey = record.dateKey,
                timeHHmmss = record.checkInTime,
                status = record.statusEnum(),
                notes = record.notes,
                teacherName = teacherName
            )
        }
    }

    fun buildStudentQrIntroMessage(
        student: Student,
        schoolName: String,
        teacherName: String = ""
    ): String {
        val safeSchool = cleanText(schoolName).ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME }
        val safeParent = cleanText(student.parentName).ifBlank { "Orang Tua/Wali" }
        val teacherSign = signatureOf(teacherName)
        return listOf(
            "*$safeSchool*",
            "Kartu Presensi QR Murid",
            "",
            "Yth. Bapak/Ibu *$safeParent*,",
            "Berikut data kartu presensi QR ananda:",
            "",
            "• *Nama:* ${cleanText(student.fullName)}",
            "• *Kelas:* ${cleanText(student.className)}",
            "• *NISN:* ${cleanText(student.nisn)}",
            "• *Kode QR:* ${cleanText(student.qrCodeValue)}",
            "",
            "Mohon dibawa setiap hari sekolah untuk absensi.",
            "",
            "Salam hangat,",
            "*$teacherSign*"
        ).joinToString("\n")
    }

    fun openWhatsApp(context: Context, rawPhone: String, message: String): Boolean {
        val phone = AttendanceRepository.normalizePhoneDigits(rawPhone)
        if (phone.length < 8) {
            Toast.makeText(context, "Nomor WhatsApp orang tua belum valid.", Toast.LENGTH_SHORT).show()
            return false
        }
        val encoded = Uri.encode(message)
        val waUri = Uri.parse("https://wa.me/$phone?text=$encoded")

        val installedPackage = findWhatsAppPackage(context)
        val targetedIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (installedPackage != null) {
                setPackage(installedPackage)
            }
        }

        return try {
            context.startActivity(targetedIntent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                true
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "WhatsApp atau browser tidak ditemukan di perangkat ini.",
                    Toast.LENGTH_LONG
                ).show()
                false
            }
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Tidak dapat membuka WhatsApp saat ini.",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Bagikan Laporan") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak ada aplikasi untuk membagikan laporan.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun findWhatsAppPackage(context: Context): String? {
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        val pm = context.packageManager
        return candidates.firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }
}
