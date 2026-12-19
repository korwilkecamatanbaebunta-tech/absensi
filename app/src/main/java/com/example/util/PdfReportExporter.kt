package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DateTimeHelper
import com.example.data.Student
import com.example.data.TeacherProfile
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

object PdfReportExporter {

    // Standard A4 Landscape in PDF points (1/72 inch)
    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595
    private const val MARGIN_X = 24f
    private const val MARGIN_TOP = 26f
    private const val MAX_ROWS_PER_PAGE = 30

    private const val TABLE_WIDTH = PAGE_WIDTH - MARGIN_X * 2f // 794f
    private const val COL_URUT = 22f
    private const val COL_NISN = 94f
    private const val COL_NAME = 148f
    private const val COL_GENDER = 20f
    private const val COL_SUMMARY_EACH = 18f // 4 cols: H, S, I, TK = 72f
    private const val COL_DAYS_TOTAL =
        TABLE_WIDTH - COL_URUT - COL_NISN - COL_NAME - COL_GENDER - (COL_SUMMARY_EACH * 4f) // 438f

    fun exportMonthlyAttendancePdf(
        context: Context,
        profile: TeacherProfile,
        monthKey: String,
        classFilter: String,
        students: List<Student>,
        monthRecords: List<AttendanceRecord>
    ) {
        if (students.isEmpty()) {
            Toast.makeText(context, "Belum ada data murid untuk diekspor.", Toast.LENGTH_SHORT).show()
            return
        }

        val groupedByClass: List<Pair<String, List<Student>>> = if (classFilter == "Semua") {
            students
                .groupBy { it.className.ifBlank { "Tanpa Kelas" } }
                .toSortedMap()
                .map { (cls, list) ->
                    cls to list.sortedBy { it.fullName.lowercase() }
                }
        } else {
            listOf(classFilter to students.sortedBy { it.fullName.lowercase() })
        }

        val recordsByStudentDay = mutableMapOf<String, Map<Int, AttendanceStatus>>()
        val countsByStudent = mutableMapOf<String, IntArray>() // [H, S, I, TK]

        for ((studentId, recs) in monthRecords.groupBy { it.studentId }) {
            val dayMap = mutableMapOf<Int, AttendanceStatus>()
            var h = 0
            var s = 0
            var i = 0
            var tk = 0
            for (r in recs) {
                val dayNum = r.dateKey.takeLast(2).toIntOrNull() ?: continue
                val st = r.statusEnum()
                dayMap[dayNum] = st
                when (st) {
                    AttendanceStatus.HADIR, AttendanceStatus.TERLAMBAT -> h++
                    AttendanceStatus.SAKIT -> s++
                    AttendanceStatus.IZIN -> i++
                    AttendanceStatus.ALPA -> tk++
                }
            }
            recordsByStudentDay[studentId] = dayMap
            countsByStudent[studentId] = intArrayOf(h, s, i, tk)
        }

        val daysInMonth = DateTimeHelper.daysInMonth(monthKey)
        val sundayDays = sundayDaysInMonth(monthKey, daysInMonth)
        val monthLabel = DateTimeHelper.formatDisplayMonth(monthKey)
        val schoolName = profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME }.uppercase()
        val semester = profile.semester.ifBlank { TeacherProfile.DEFAULT_SEMESTER }.uppercase()
        val academicYear = profile.academicYear.ifBlank { TeacherProfile.DEFAULT_ACADEMIC_YEAR }
        val schoolCity = profile.schoolCity.ifBlank { TeacherProfile.DEFAULT_SCHOOL_CITY }

        val sigDateKey = if (monthKey == DateTimeHelper.currentMonthKey()) {
            DateTimeHelper.todayDateKey()
        } else {
            DateTimeHelper.lastDayDateKeyOfMonth(monthKey)
        }
        val sigDateLabel = "$schoolCity, ${DateTimeHelper.formatIndonesianLongDate(sigDateKey)}"

        val doc = PdfDocument()
        try {
            var pageNumber = 1
            for ((className, classStudents) in groupedByClass) {
                val chunks = classStudents.chunked(MAX_ROWS_PER_PAGE)
                chunks.forEachIndexed { chunkIdx, chunk ->
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber++).create()
                    val page = doc.startPage(pageInfo)
                    drawAttendancePage(
                        canvas = page.canvas,
                        schoolName = schoolName,
                        semester = semester,
                        academicYear = academicYear,
                        className = className.replaceFirst("Kelas ", "", ignoreCase = true).trim().ifBlank { className },
                        monthLabel = monthLabel,
                        daysInMonth = daysInMonth,
                        sundayDays = sundayDays,
                        students = chunk,
                        startNumber = chunkIdx * MAX_ROWS_PER_PAGE + 1,
                        recordsByStudentDay = recordsByStudentDay,
                        countsByStudent = countsByStudent,
                        sigDateLabel = sigDateLabel,
                        profile = profile
                    )
                    doc.finishPage(page)
                }
            }

            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeClass = DateTimeHelper.sanitizeIdPart(
                if (classFilter == "Semua") "Semua_Kelas" else classFilter
            )
            val fileName = "Presensi_${safeClass}_$monthKey.pdf"
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                doc.writeTo(out)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Unduh / Bagikan Laporan PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membuat file PDF laporan.", Toast.LENGTH_SHORT).show()
        } finally {
            doc.close()
        }
    }

    private fun drawAttendancePage(
        canvas: Canvas,
        schoolName: String,
        semester: String,
        academicYear: String,
        className: String,
        monthLabel: String,
        daysInMonth: Int,
        sundayDays: Set<Int>,
        students: List<Student>,
        startNumber: Int,
        recordsByStudentDay: Map<String, Map<Int, AttendanceStatus>>,
        countsByStudent: Map<String, IntArray>,
        sigDateLabel: String,
        profile: TeacherProfile
    ) {
        val whiteBg = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), whiteBg)

        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dottedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(1.5f, 1.5f), 0f)
        }

        // --- Header Titles ---
        val centerX = PAGE_WIDTH / 2f
        var y = MARGIN_TOP + 12f
        boldPaint.textSize = 11f
        canvas.drawText("PRESENSI MURID", centerX, y, boldPaint)
        y += 14f
        canvas.drawText(schoolName, centerX, y, boldPaint)
        y += 14f
        boldPaint.textSize = 10f
        canvas.drawText("SEMESTER $semester TAHUN PELAJARAN $academicYear", centerX, y, boldPaint)

        // Class label left-aligned
        y += 18f
        boldPaint.textAlign = Paint.Align.LEFT
        boldPaint.textSize = 9.5f
        canvas.drawText("KELAS : $className", MARGIN_X, y, boldPaint)

        // --- Table geometry ---
        val tableTop = y + 10f
        val x0 = MARGIN_X
        val xUrutEnd = x0 + COL_URUT
        val xNisnEnd = xUrutEnd + COL_NISN
        val xNameEnd = xNisnEnd + COL_NAME
        val xGenderEnd = xNameEnd + COL_GENDER
        val dayWidth = COL_DAYS_TOTAL / daysInMonth.toFloat()
        val xDaysEnd = xGenderEnd + COL_DAYS_TOTAL
        val xKetH = xDaysEnd + COL_SUMMARY_EACH
        val xKetS = xKetH + COL_SUMMARY_EACH
        val xKetI = xKetS + COL_SUMMARY_EACH
        val xEnd = xKetI + COL_SUMMARY_EACH

        val hdrRow1 = 18f
        val hdrRow2 = 14f
        val hdrRow3 = 14f
        val hdrTotalH = hdrRow1 + hdrRow2 + hdrRow3
        val yHdr1 = tableTop + hdrRow1
        val yHdr2 = yHdr1 + hdrRow2
        val yBodyStart = tableTop + hdrTotalH

        // Choose row height so table + footer fit cleanly on one landscape page
        val availableBodyHeight = PAGE_HEIGHT - yBodyStart - 102f
        val rowCount = students.size.coerceAtLeast(1)
        val rowHeight = (availableBodyHeight / rowCount).coerceIn(12f, 15.5f)
        val tableBottom = yBodyStart + rowHeight * rowCount

        // Sunday red column shading (drawn before gridlines & text)
        val sundayHeaderPaint = Paint().apply {
            color = Color.rgb(229, 57, 53) // #E53935
            style = Paint.Style.FILL
        }
        val sundayColumnPaint = Paint().apply {
            color = Color.rgb(254, 202, 202) // #FECACA
            style = Paint.Style.FILL
        }
        for (d in sundayDays) {
            val colLeft = xGenderEnd + dayWidth * (d - 1)
            val colRight = xGenderEnd + dayWidth * d
            canvas.drawRect(colLeft, yHdr2, colRight, yBodyStart, sundayHeaderPaint)
            canvas.drawRect(colLeft, yBodyStart, colRight, tableBottom, sundayColumnPaint)
        }

        // Horizontal header lines
        canvas.drawLine(x0, yHdr1, xUrutEnd, yHdr1, linePaint)
        canvas.drawLine(xUrutEnd, yHdr1, xNisnEnd, yHdr1, linePaint)
        canvas.drawLine(xGenderEnd, yHdr1, xEnd, yHdr1, linePaint)
        canvas.drawLine(xGenderEnd, yHdr2, xDaysEnd, yHdr2, linePaint)
        canvas.drawLine(x0, yBodyStart, xEnd, yBodyStart, outerBorderPaint)

        // Vertical header/body lines
        val verticalXs = listOf(xUrutEnd, xNisnEnd, xNameEnd, xGenderEnd, xDaysEnd)
        for (vx in verticalXs) {
            val startY = if (vx == xUrutEnd) yHdr1 else tableTop
            canvas.drawLine(vx, startY, vx, tableBottom, linePaint)
        }
        for (d in 1 until daysInMonth) {
            val vx = xGenderEnd + dayWidth * d
            canvas.drawLine(vx, yHdr2, vx, tableBottom, linePaint)
        }
        for (vx in listOf(xKetH, xKetS, xKetI)) {
            canvas.drawLine(vx, yHdr1, vx, tableBottom, linePaint)
        }

        // Body row lines
        for (r in 1..rowCount) {
            val ry = yBodyStart + rowHeight * r
            canvas.drawLine(x0, ry, xEnd, ry, linePaint)
        }

        // Outer border
        canvas.drawRect(x0, tableTop, xEnd, tableBottom, outerBorderPaint)

        // --- Header labels ---
        boldPaint.textAlign = Paint.Align.CENTER
        boldPaint.textSize = 7.8f
        drawCenteredText(canvas, "NOMOR", (x0 + xNisnEnd) / 2f, tableTop, yHdr1, boldPaint)
        drawCenteredText(canvas, "URUT", (x0 + xUrutEnd) / 2f, yHdr1, yBodyStart, boldPaint, 6.5f)
        drawCenteredText(canvas, "NISN / NIS", (xUrutEnd + xNisnEnd) / 2f, yHdr1, yBodyStart, boldPaint, 7.2f)
        drawCenteredText(canvas, "NAMA SISWA", (xNisnEnd + xNameEnd) / 2f, tableTop, yBodyStart, boldPaint, 7.8f)
        drawCenteredText(canvas, "L/P", (xNameEnd + xGenderEnd) / 2f, tableTop, yBodyStart, boldPaint, 7.5f)
        drawCenteredText(canvas, "Bulan $monthLabel", (xGenderEnd + xDaysEnd) / 2f, tableTop, yHdr1, boldPaint, 8.0f)
        drawCenteredText(canvas, "Tanggal", (xGenderEnd + xDaysEnd) / 2f, yHdr1, yHdr2, boldPaint, 7.2f)
        drawCenteredText(canvas, "Keterangan", (xDaysEnd + xEnd) / 2f, tableTop, yHdr1, boldPaint, 7.8f)

        for (d in 1..daysInMonth) {
            val cx = xGenderEnd + dayWidth * (d - 0.5f)
            val prevColor = boldPaint.color
            if (d in sundayDays) boldPaint.color = Color.WHITE
            drawCenteredText(canvas, d.toString(), cx, yHdr2, yBodyStart, boldPaint, 6.4f)
            boldPaint.color = prevColor
        }
        drawCenteredText(canvas, "H", (xDaysEnd + xKetH) / 2f, yHdr1, yBodyStart, boldPaint, 7.2f)
        drawCenteredText(canvas, "S", (xKetH + xKetS) / 2f, yHdr1, yBodyStart, boldPaint, 7.2f)
        drawCenteredText(canvas, "I", (xKetS + xKetI) / 2f, yHdr1, yBodyStart, boldPaint, 7.2f)
        drawCenteredText(canvas, "TK", (xKetI + xEnd) / 2f, yHdr1, yBodyStart, boldPaint, 7.0f)

        // --- Body rows ---
        students.forEachIndexed { idx, student ->
            val topY = yBodyStart + rowHeight * idx
            val botY = topY + rowHeight

            // URUT
            textPaint.textAlign = Paint.Align.CENTER
            drawCenteredText(canvas, (startNumber + idx).toString(), (x0 + xUrutEnd) / 2f, topY, botY, textPaint, 6.8f)

            // NISN / NIS
            val nisnNis = if (student.nis.isNotBlank()) "${student.nisn} / ${student.nis}" else "${student.nisn} / "
            drawFitLeftText(canvas, nisnNis, xUrutEnd + 2.5f, COL_NISN - 5f, topY, botY, textPaint, 6.5f)

            // NAMA SISWA
            drawFitLeftText(canvas, student.fullName.uppercase(), xNisnEnd + 3f, COL_NAME - 6f, topY, botY, textPaint, 6.8f)

            // L/P
            val g = if (student.gender.equals("P", ignoreCase = true)) "P" else "L"
            drawCenteredText(canvas, g, (xNameEnd + xGenderEnd) / 2f, topY, botY, textPaint, 6.8f)

            // Day cells
            val dayMap = recordsByStudentDay[student.id].orEmpty()
            for (d in 1..daysInMonth) {
                val st = dayMap[d] ?: continue
                val cellLeft = xGenderEnd + dayWidth * (d - 1)
                val cx = cellLeft + dayWidth / 2f
                val cy = (topY + botY) / 2f
                when (st) {
                    AttendanceStatus.HADIR, AttendanceStatus.TERLAMBAT -> {
                        val size = minOf(dayWidth, rowHeight) * 0.28f
                        canvas.drawLine(cx - size, cy, cx - size * 0.15f, cy + size * 0.85f, checkPaint)
                        canvas.drawLine(cx - size * 0.15f, cy + size * 0.85f, cx + size * 1.05f, cy - size * 0.8f, checkPaint)
                    }
                    AttendanceStatus.SAKIT -> {
                        drawCenteredText(canvas, "S", cx, topY, botY, boldPaint, 6.4f)
                    }
                    AttendanceStatus.IZIN -> {
                        drawCenteredText(canvas, "I", cx, topY, botY, boldPaint, 6.4f)
                    }
                    AttendanceStatus.ALPA -> {
                        drawCenteredText(canvas, "TK", cx, topY, botY, boldPaint, 5.4f)
                    }
                }
            }

            // Keterangan totals (H, S, I, TK)
            val counts = countsByStudent[student.id] ?: intArrayOf(0, 0, 0, 0)
            drawCenteredText(canvas, counts[0].toString(), (xDaysEnd + xKetH) / 2f, topY, botY, textPaint, 6.7f)
            drawCenteredText(canvas, counts[1].toString(), (xKetH + xKetS) / 2f, topY, botY, textPaint, 6.7f)
            drawCenteredText(canvas, counts[2].toString(), (xKetS + xKetI) / 2f, topY, botY, textPaint, 6.7f)
            drawCenteredText(canvas, counts[3].toString(), (xKetI + xEnd) / 2f, topY, botY, textPaint, 6.7f)
        }

        // --- Footer signature block ---
        val sigTop = tableBottom + 18f
        val leftSigX = xNisnEnd + 16f
        val rightSigX = xDaysEnd - 95f
        val lineW = 148f

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 8.2f
        canvas.drawText("Mengetahui,", leftSigX, sigTop, textPaint)
        canvas.drawText("Kepala Sekolah,", leftSigX, sigTop + 11f, textPaint)

        canvas.drawText(sigDateLabel, rightSigX, sigTop - 4f, textPaint)
        canvas.drawText("Guru / Wali Kelas,", rightSigX, sigTop + 11f, textPaint)

        val nameY = sigTop + 50f
        if (profile.principalName.isNotBlank()) {
            boldPaint.textAlign = Paint.Align.LEFT
            boldPaint.textSize = 8.2f
            canvas.drawText(profile.principalName, leftSigX, nameY - 2f, boldPaint)
        }
        canvas.drawLine(leftSigX, nameY, leftSigX + lineW, nameY, dottedLinePaint)
        canvas.drawText(
            if (profile.principalNip.isNotBlank()) "NIP. ${profile.principalNip}" else "NIP.",
            leftSigX,
            nameY + 11f,
            textPaint
        )

        if (profile.teacherName.isNotBlank()) {
            boldPaint.textAlign = Paint.Align.LEFT
            boldPaint.textSize = 8.2f
            canvas.drawText(profile.teacherName, rightSigX, nameY - 2f, boldPaint)
        }
        canvas.drawLine(rightSigX, nameY, rightSigX + lineW, nameY, dottedLinePaint)
        canvas.drawText(
            if (profile.teacherNip.isNotBlank()) "NIP. ${profile.teacherNip}" else "NIP.",
            rightSigX,
            nameY + 11f,
            textPaint
        )
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        cx: Float,
        topY: Float,
        botY: Float,
        paint: Paint,
        size: Float? = null
    ) {
        val oldSize = paint.textSize
        val oldAlign = paint.textAlign
        if (size != null) paint.textSize = size
        paint.textAlign = Paint.Align.CENTER
        val fm = paint.fontMetrics
        val baseline = (topY + botY) / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, cx, baseline, paint)
        paint.textSize = oldSize
        paint.textAlign = oldAlign
    }

    private fun drawFitLeftText(
        canvas: Canvas,
        text: String,
        startX: Float,
        maxWidth: Float,
        topY: Float,
        botY: Float,
        paint: Paint,
        baseSize: Float
    ) {
        val oldSize = paint.textSize
        val oldAlign = paint.textAlign
        paint.textAlign = Paint.Align.LEFT
        var size = baseSize
        paint.textSize = size
        while (paint.measureText(text) > maxWidth && size > 4.8f) {
            size -= 0.3f
            paint.textSize = size
        }
        var shown = text
        while (paint.measureText(shown) > maxWidth && shown.length > 3) {
            shown = shown.dropLast(2) + "…"
        }
        val fm = paint.fontMetrics
        val baseline = (topY + botY) / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(shown, startX, baseline, paint)
        paint.textSize = oldSize
        paint.textAlign = oldAlign
    }

    private fun sundayDaysInMonth(monthKey: String, daysInMonth: Int): Set<Int> {
        val parts = monthKey.split("-")
        if (parts.size != 2) return emptySet()
        val year = parts[0].toIntOrNull() ?: return emptySet()
        val monthZeroBased = (parts[1].toIntOrNull() ?: return emptySet()) - 1
        if (monthZeroBased !in 0..11) return emptySet()
        val cal = Calendar.getInstance()
        val result = mutableSetOf<Int>()
        for (d in 1..daysInMonth) {
            cal.clear()
            cal.set(year, monthZeroBased, d)
            if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                result.add(d)
            }
        }
        return result
    }
}
