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
        teacherName.trim().ifBlank { "Guru / Operator Presensi" }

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
        val displayTime = if (timeHHmmss.isNotBlank()) "${DateTimeHelper.formatShortTime(timeHHmmss)} WITA" else "-"
        val noteLine = if (notes.isNotBlank()) "\nKet.   : $notes" else ""
        val teacherSign = signatureOf(teacherName)

        val detailLines = when (status) {
            AttendanceStatus.HADIR, AttendanceStatus.TERLAMBAT ->
                "Status : *$statusText*\nJam    : $displayTime$noteLine"
            AttendanceStatus.SAKIT ->
                "Status : *$statusText*$noteLine\n\nSemoga ananda lekas sembuh."
            AttendanceStatus.IZIN ->
                "Status : *$statusText*$noteLine\n\nTerima kasih atas pemberitahuannya."
            AttendanceStatus.ALPA ->
                "Status : *$statusText*$noteLine\n\nMohon konfirmasi kehadiran ananda hari ini."
        }

        return """
            *$schoolName*
            $greeting, Yth. Bapak/Ibu *$parentName*.

            Info kehadiran ananda:
            Nama   : *$studentName* ($className)
            Tgl    : $displayDate
            $detailLines

            Salam hangat,
            *$teacherSign*
        """.trimIndent()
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
        val teacherSign = signatureOf(teacherName)

        return """
            *$schoolName*
            $greeting, Yth. Bapak/Ibu *$parentName*.

            Ananda telah *PULANG*:
            Nama   : *$studentName* ($className)
            Tgl    : $displayDate
            Datang : $inText | Pulang: *$outText*

            Mohon pastikan tiba di rumah dengan selamat.

            Salam hangat,
            *$teacherSign*
        """.trimIndent()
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
        val teacherSign = signatureOf(teacherName)
        return """
            *$schoolName*
            Yth. Bapak/Ibu *${student.parentName}*, kode presensi QR ananda:
            Nama  : *${student.fullName}* (${student.className})
            NISN  : ${student.nisn}
            Kode  : `${student.qrCodeValue}`

            Mohon dibawa setiap hari sekolah.

            Salam hangat,
            *$teacherSign*
        """.trimIndent()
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
