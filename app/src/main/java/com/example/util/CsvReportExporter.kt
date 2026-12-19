package com.example.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DailySummary
import com.example.data.DateTimeHelper
import com.example.data.MonthlyStudentRecap
import com.example.data.Student
import java.io.File

object CsvReportExporter {

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildDailyTextReport(
        schoolName: String,
        dateKey: String,
        classFilter: String,
        summary: DailySummary,
        students: List<Student>,
        recordsByStudentId: Map<String, AttendanceRecord>
    ): String {
        val headerClass = if (classFilter == "Semua") "Semua Kelas" else classFilter
        val lines = mutableListOf<String>()
        lines.add("*LAPORAN KEHADIRAN HARIAN*")
        lines.add(schoolName)
        lines.add("Tanggal : ${DateTimeHelper.formatDisplayDate(dateKey)}")
        lines.add("Kelas   : $headerClass")
        lines.add("────────────────────")
        lines.add("Total Murid : ${summary.totalStudents}")
        lines.add("Hadir       : ${summary.hadirCount} | Terlambat: ${summary.terlambatCount}")
        lines.add("Pulang      : ${summary.pulangCount}")
        lines.add("Sakit       : ${summary.sakitCount} | Izin: ${summary.izinCount} | TK: ${summary.alpaCount}")
        lines.add("Belum Absen : ${summary.belumAbsenCount}")
        lines.add("────────────────────")
        students.forEachIndexed { idx, student ->
            val rec = recordsByStudentId[student.id]
            val statusText = rec?.statusEnum()?.label ?: "Belum Absen"
            val inTime = rec?.checkInTime?.let { if (it.isNotBlank()) DateTimeHelper.formatShortTime(it) else "-" } ?: "-"
            val outTime = rec?.checkOutTime?.let { if (it.isNotBlank()) DateTimeHelper.formatShortTime(it) else "-" } ?: "-"
            lines.add("${idx + 1}. ${student.fullName} (${student.className}) — $statusText [$inTime / $outTime]")
        }
        return lines.joinToString("\n")
    }

    fun buildMonthlyTextReport(
        schoolName: String,
        monthKey: String,
        classFilter: String,
        recaps: List<MonthlyStudentRecap>
    ): String {
        val headerClass = if (classFilter == "Semua") "Semua Kelas" else classFilter
        val lines = mutableListOf<String>()
        lines.add("*REKAP KEHADIRAN BULANAN*")
        lines.add(schoolName)
        lines.add("Bulan : ${DateTimeHelper.formatDisplayMonth(monthKey)}")
        lines.add("Kelas : $headerClass")
        lines.add("────────────────────")
        recaps.forEachIndexed { idx, recap ->
            lines.add(
                "${idx + 1}. ${recap.student.fullName} (${recap.student.className}) — " +
                    "H:${recap.hadir} T:${recap.terlambat} S:${recap.sakit} I:${recap.izin} TK:${recap.alpa} (${recap.percentage}%)"
            )
        }
        return lines.joinToString("\n")
    }

    fun exportDailyCsv(
        context: Context,
        schoolName: String,
        dateKey: String,
        students: List<Student>,
        recordsByStudentId: Map<String, AttendanceRecord>
    ) {
        val sb = StringBuilder()
        sb.appendLine("Laporan Kehadiran Harian - $schoolName")
        sb.appendLine("Tanggal,${escapeCsv(DateTimeHelper.formatDisplayDate(dateKey))}")
        sb.appendLine()
        sb.appendLine("No,NISN,Nama Murid,Kelas,Status,Jam Datang,Jam Pulang,Metode,WA Datang,WA Pulang,Nama Wali,No WA Wali,Catatan")
        students.forEachIndexed { idx, student ->
            val rec = recordsByStudentId[student.id]
            val status = rec?.statusEnum()?.label ?: "Belum Absen"
            val inTime = rec?.checkInTime?.let { if (it.isNotBlank()) it else "-" } ?: "-"
            val outTime = rec?.checkOutTime?.let { if (it.isNotBlank()) it else "-" } ?: "-"
            val method = rec?.recordedMethod ?: "-"
            val waIn = if (rec?.waCheckInSent == true) "Terkirim" else "-"
            val waOut = if (rec?.waCheckOutSent == true) "Terkirim" else "-"
            val notes = rec?.notes ?: ""
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    escapeCsv(student.nisn),
                    escapeCsv(student.fullName),
                    escapeCsv(student.className),
                    escapeCsv(status),
                    escapeCsv(inTime),
                    escapeCsv(outTime),
                    escapeCsv(method),
                    escapeCsv(waIn),
                    escapeCsv(waOut),
                    escapeCsv(student.parentName),
                    escapeCsv(student.parentPhone),
                    escapeCsv(notes)
                ).joinToString(",")
            )
        }
        shareCsvFile(context, "Laporan_Harian_${dateKey}.csv", sb.toString(), "Ekspor Laporan Harian CSV")
    }

    fun exportMonthlyCsv(
        context: Context,
        schoolName: String,
        monthKey: String,
        recaps: List<MonthlyStudentRecap>
    ) {
        val sb = StringBuilder()
        sb.appendLine("Rekap Kehadiran Bulanan - $schoolName")
        sb.appendLine("Bulan,${escapeCsv(DateTimeHelper.formatDisplayMonth(monthKey))}")
        sb.appendLine()
        sb.appendLine("No,NISN,Nama Murid,Kelas,Hadir (H),Terlambat (T),Sakit (S),Izin (I),Tanpa Keterangan (TK),Total Hari Tercatat,Persentase Kehadiran")
        recaps.forEachIndexed { idx, r ->
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    escapeCsv(r.student.nisn),
                    escapeCsv(r.student.fullName),
                    escapeCsv(r.student.className),
                    r.hadir.toString(),
                    r.terlambat.toString(),
                    r.sakit.toString(),
                    r.izin.toString(),
                    r.alpa.toString(),
                    r.totalDaysRecorded.toString(),
                    "${r.percentage}%"
                ).joinToString(",")
            )
        }
        shareCsvFile(context, "Rekap_Bulanan_${monthKey}.csv", sb.toString(), "Ekspor Rekap Bulanan CSV")
    }

    private fun shareCsvFile(context: Context, fileName: String, content: String, chooserTitle: String) {
        try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText("\uFEFF$content", Charsets.UTF_8) // UTF-8 BOM for clean Excel opening
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal mengekspor file CSV.", Toast.LENGTH_SHORT).show()
        }
    }

    fun computeDailySummary(
        students: List<Student>,
        records: List<AttendanceRecord>
    ): DailySummary {
        val byStudent = records.associateBy { it.studentId }
        var hadir = 0
        var terlambat = 0
        var pulang = 0
        var izin = 0
        var sakit = 0
        var alpa = 0
        var belum = 0

        for (student in students) {
            val rec = byStudent[student.id]
            if (rec == null) {
                belum++
                continue
            }
            when (rec.statusEnum()) {
                AttendanceStatus.HADIR -> hadir++
                AttendanceStatus.TERLAMBAT -> terlambat++
                AttendanceStatus.IZIN -> izin++
                AttendanceStatus.SAKIT -> sakit++
                AttendanceStatus.ALPA -> alpa++
            }
            if (rec.hasCheckOut()) pulang++
        }

        return DailySummary(
            totalStudents = students.size,
            hadirCount = hadir,
            terlambatCount = terlambat,
            pulangCount = pulang,
            izinCount = izin,
            sakitCount = sakit,
            alpaCount = alpa,
            belumAbsenCount = belum
        )
    }

    fun computeMonthlyRecap(
        students: List<Student>,
        monthRecords: List<AttendanceRecord>
    ): List<MonthlyStudentRecap> {
        val grouped = monthRecords.groupBy { it.studentId }
        return students.map { student ->
            val recs = grouped[student.id].orEmpty()
            var h = 0
            var t = 0
            var i = 0
            var s = 0
            var a = 0
            for (r in recs) {
                when (r.statusEnum()) {
                    AttendanceStatus.HADIR -> h++
                    AttendanceStatus.TERLAMBAT -> t++
                    AttendanceStatus.IZIN -> i++
                    AttendanceStatus.SAKIT -> s++
                    AttendanceStatus.ALPA -> a++
                }
            }
            MonthlyStudentRecap(
                student = student,
                hadir = h,
                terlambat = t,
                izin = i,
                sakit = s,
                alpa = a,
                totalDaysRecorded = recs.size
            )
        }
    }
}
