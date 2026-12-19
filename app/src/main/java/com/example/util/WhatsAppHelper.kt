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

    fun buildArrivalMessage(
        schoolName: String,
        studentName: String,
        nisn: String,
        className: String,
        parentName: String,
        dateKey: String,
        timeHHmmss: String,
        status: AttendanceStatus,
        notes: String = ""
    ): String {
        val statusText = when (status) {
            AttendanceStatus.HADIR -> "HADIR (Tepat Waktu)"
            AttendanceStatus.TERLAMBAT -> "HADIR (Terlambat)"
            AttendanceStatus.IZIN -> "IZIN"
            AttendanceStatus.SAKIT -> "SAKIT"
            AttendanceStatus.ALPA -> "BELUM HADIR / ALPA"
        }
        val greeting = DateTimeHelper.greetingByHour()
        val displayDate = DateTimeHelper.formatDisplayDate(dateKey)
        val displayTime = if (timeHHmmss.isNotBlank()) "${DateTimeHelper.formatShortTime(timeHHmmss)} WITA" else "-"
        val noteLine = if (notes.isNotBlank()) "\nCatatan       : $notes" else ""

        return """
            Assalamu'alaikum Wr. Wb. / $greeting,
            Yth. Bapak/Ibu *$parentName*,

            Berikut laporan kehadiran putra/putri Anda di *$schoolName*:

            Nama Murid : *$studentName*
            NISN              : $nisn
            Kelas             : $className
            Hari/Tanggal : $displayDate
            Status            : *$statusText*
            Jam Datang   : $displayTime$noteLine

            Terima kasih atas kerja sama dan perhatian Bapak/Ibu dalam mendukung kedisiplinan siswa.

            Salam hangat,
            *Guru / Operator Presensi*
            $schoolName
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
        checkOutTime: String
    ): String {
        val greeting = DateTimeHelper.greetingByHour()
        val displayDate = DateTimeHelper.formatDisplayDate(dateKey)
        val inText = if (checkInTime.isNotBlank()) "${DateTimeHelper.formatShortTime(checkInTime)} WITA" else "-"
        val outText = if (checkOutTime.isNotBlank()) "${DateTimeHelper.formatShortTime(checkOutTime)} WITA" else "-"

        return """
            Assalamu'alaikum Wr. Wb. / $greeting,
            Yth. Bapak/Ibu *$parentName*,

            Kami informasikan bahwa putra/putri Anda telah *PULANG* dari *$schoolName*:

            Nama Murid : *$studentName*
            NISN              : $nisn
            Kelas             : $className
            Hari/Tanggal : $displayDate
            Jam Datang   : $inText
            Jam Pulang   : *$outText*

            Mohon memastikan ananda tiba di rumah dengan selamat. Terima kasih.

            Salam hangat,
            *Guru / Operator Presensi*
            $schoolName
        """.trimIndent()
    }

    fun buildMessageForRecord(
        record: AttendanceRecord,
        mode: ScanMode,
        schoolName: String = TeacherProfile.DEFAULT_SCHOOL_NAME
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
                checkOutTime = record.checkOutTime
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
                notes = record.notes
            )
        }
    }

    fun buildStudentQrIntroMessage(student: Student, schoolName: String): String {
        return """
            Assalamu'alaikum Wr. Wb.,
            Yth. Bapak/Ibu *${student.parentName}*,

            Berikut informasi kode presensi QR *$schoolName* untuk ananda:
            Nama  : *${student.fullName}*
            NISN  : ${student.nisn}
            Kelas : ${student.className}
            Kode  : `${student.qrCodeValue}`

            Mohon kartu QR disimpan dan dibawa setiap hari sekolah untuk pemindaian datang & pulang. Terima kasih.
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
