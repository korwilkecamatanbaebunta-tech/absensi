package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DateTimeHelper
import com.example.data.MonthlyStudentRecap
import com.example.data.ScanMode
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PulangBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaFg
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirFg
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinFg
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitFg
import com.example.ui.theme.StatusTerlambatBg
import com.example.ui.theme.StatusTerlambatFg
import com.example.ui.theme.WhatsAppContainer
import com.example.ui.theme.WhatsAppGreen
import com.example.util.CsvReportExporter
import com.example.util.PdfReportExporter
import com.example.util.WhatsAppHelper

@Composable
fun ReportsScreen(
    profile: TeacherProfile,
    students: List<Student>,
    selectedDateKey: String,
    dailyRecords: List<AttendanceRecord>,
    selectedMonthKey: String,
    monthlyRecords: List<AttendanceRecord>,
    errorMessage: String?,
    onShiftDate: (Int) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSaveManualStatus: (Student, String, AttendanceStatus, String, () -> Unit) -> Unit,
    onDeleteAttendance: (AttendanceRecord, String, () -> Unit) -> Unit = { _, _, done -> done() },
    onMarkWaSent: (String, ScanMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var classFilter by remember { mutableStateOf("Semua") }
    var manualEditStudent by remember { mutableStateOf<Student?>(null) }

    val classOptions = remember(students) {
        val fromData = students.map { it.className }.distinct()
        listOf("Semua") + (DateTimeHelper.availableClasses + fromData).distinct()
    }

    val filteredStudents = remember(students, classFilter) {
        if (classFilter == "Semua") students
        else students.filter { it.className == classFilter }
    }

    val dailyByStudent = remember(dailyRecords) { dailyRecords.associateBy { it.studentId } }
    val dailySummary = remember(filteredStudents, dailyRecords) {
        val relevantRecords = dailyRecords.filter { rec ->
            filteredStudents.any { it.id == rec.studentId }
        }
        CsvReportExporter.computeDailySummary(filteredStudents, relevantRecords)
    }
    val monthlyRecaps = remember(filteredStudents, monthlyRecords) {
        CsvReportExporter.computeMonthlyRecap(filteredStudents, monthlyRecords)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Laporan Kehadiran Guru",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Laporan Harian") },
                modifier = Modifier.testTag("tab_daily_report")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Rekap Bulanan") },
                modifier = Modifier.testTag("tab_monthly_report")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorMessage != null) {
                item { ErrorBanner(message = errorMessage) }
            }

            // Date or Month Switcher
            item {
                PeriodSwitcherCard(
                    title = if (selectedTab == 0) DateTimeHelper.formatDisplayDate(selectedDateKey)
                    else DateTimeHelper.formatDisplayMonth(selectedMonthKey),
                    subtitle = if (selectedTab == 0) "Tanggal terpilih" else "Bulan laporan",
                    onPrev = { if (selectedTab == 0) onShiftDate(-1) else onShiftMonth(-1) },
                    onNext = { if (selectedTab == 0) onShiftDate(1) else onShiftMonth(1) }
                )
            }

            // Class filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    classOptions.forEach { cls ->
                        FilterChip(
                            selected = classFilter == cls,
                            onClick = { classFilter = cls },
                            label = { Text(cls, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                // Daily KPI Strip
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MiniCountChip("Hadir", dailySummary.hadirCount, StatusHadirFg, StatusHadirBg)
                                MiniCountChip("Telat", dailySummary.terlambatCount, StatusTerlambatFg, StatusTerlambatBg)
                                MiniCountChip("Izin", dailySummary.izinCount, StatusIzinFg, StatusIzinBg)
                                MiniCountChip("Sakit", dailySummary.sakitCount, StatusSakitFg, StatusSakitBg)
                                MiniCountChip("TK", dailySummary.alpaCount, StatusAlpaFg, StatusAlpaBg)
                            }

                            Button(
                                onClick = {
                                    PdfReportExporter.exportMonthlyAttendancePdf(
                                        context = context,
                                        profile = profile,
                                        monthKey = selectedDateKey.take(7),
                                        classFilter = classFilter,
                                        students = filteredStudents,
                                        monthRecords = monthlyRecords
                                    )
                                },
                                enabled = filteredStudents.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("export_daily_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unduh Laporan PDF", maxLines = 1, softWrap = false)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        CsvReportExporter.exportDailyCsv(
                                            context = context,
                                            schoolName = profile.schoolName,
                                            dateKey = selectedDateKey,
                                            students = filteredStudents,
                                            recordsByStudentId = dailyByStudent
                                        )
                                    },
                                    enabled = filteredStudents.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("export_daily_csv_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("CSV Harian", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val report = CsvReportExporter.buildDailyTextReport(
                                            schoolName = profile.schoolName,
                                            dateKey = selectedDateKey,
                                            classFilter = classFilter,
                                            summary = dailySummary,
                                            students = filteredStudents,
                                            recordsByStudentId = dailyByStudent
                                        )
                                        WhatsAppHelper.shareText(context, report, "Bagikan Laporan Harian")
                                    },
                                    enabled = filteredStudents.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bagikan WA", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                if (filteredStudents.isEmpty()) {
                    item {
                        EmptyStateIllustration(
                            title = "Belum Ada Data Murid",
                            subtitle = "Tambahkan data murid terlebih dahulu untuk melihat laporan harian."
                        )
                    }
                } else {
                    items(filteredStudents, key = { it.id }) { student ->
                        val record = dailyByStudent[student.id]
                        DailyStudentReportRow(
                            student = student,
                            record = record,
                            onEditStatus = { manualEditStudent = student },
                            onSendWa = {
                                if (record != null) {
                                    val mode = if (record.hasCheckOut()) ScanMode.CHECK_OUT else ScanMode.CHECK_IN
                                    val msg = WhatsAppHelper.buildMessageForRecord(
                                        record = record,
                                        mode = mode,
                                        schoolName = profile.schoolName,
                                        teacherName = profile.teacherName
                                    )
                                    if (WhatsAppHelper.openWhatsApp(context, student.parentPhone, msg)) {
                                        onMarkWaSent(record.id, mode)
                                    }
                                } else {
                                    val msg = WhatsAppHelper.buildArrivalMessage(
                                        schoolName = profile.schoolName,
                                        studentName = student.fullName,
                                        nisn = student.nisn,
                                        className = student.className,
                                        parentName = student.parentName,
                                        dateKey = selectedDateKey,
                                        timeHHmmss = "",
                                        status = AttendanceStatus.ALPA,
                                        notes = "Mohon konfirmasi kehadiran ananda hari ini.",
                                        teacherName = profile.teacherName
                                    )
                                    WhatsAppHelper.openWhatsApp(context, student.parentPhone, msg)
                                }
                            }
                        )
                    }
                }
            } else {
                // Monthly Summary Card + Ring Chart
                item {
                    MonthlyOverviewCard(
                        recaps = monthlyRecaps,
                        onExportPdf = {
                            PdfReportExporter.exportMonthlyAttendancePdf(
                                context = context,
                                profile = profile,
                                monthKey = selectedMonthKey,
                                classFilter = classFilter,
                                students = filteredStudents,
                                monthRecords = monthlyRecords
                            )
                        },
                        onExportCsv = {
                            CsvReportExporter.exportMonthlyCsv(
                                context = context,
                                schoolName = profile.schoolName,
                                monthKey = selectedMonthKey,
                                recaps = monthlyRecaps
                            )
                        },
                        onShareText = {
                            val report = CsvReportExporter.buildMonthlyTextReport(
                                schoolName = profile.schoolName,
                                monthKey = selectedMonthKey,
                                classFilter = classFilter,
                                recaps = monthlyRecaps
                            )
                            WhatsAppHelper.shareText(context, report, "Bagikan Rekap Bulanan")
                        }
                    )
                }

                if (monthlyRecaps.isEmpty()) {
                    item {
                        EmptyStateIllustration(
                            title = "Belum Ada Rekap Bulanan",
                            subtitle = "Rekap kehadiran bulanan akan otomatis terhitung dari hasil scan QR dan catatan harian."
                        )
                    }
                } else {
                    items(monthlyRecaps, key = { it.student.id }) { recap ->
                        MonthlyRecapRow(recap = recap)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    val editing = manualEditStudent
    if (editing != null) {
        val existingRecord = dailyByStudent[editing.id]
        ManualStatusDialog(
            student = editing,
            dateKey = selectedDateKey,
            hasExistingRecord = existingRecord != null,
            initialStatus = existingRecord?.statusEnum() ?: AttendanceStatus.HADIR,
            initialNotes = existingRecord?.notes ?: "",
            onDismiss = { manualEditStudent = null },
            onDelete = if (existingRecord != null) {
                {
                    onDeleteAttendance(existingRecord, editing.fullName) {
                        manualEditStudent = null
                    }
                }
            } else null,
            onSave = { status, notes, sendWa ->
                onSaveManualStatus(editing, selectedDateKey, status, notes) {
                    manualEditStudent = null
                    if (sendWa) {
                        val msg = WhatsAppHelper.buildArrivalMessage(
                            schoolName = profile.schoolName,
                            studentName = editing.fullName,
                            nisn = editing.nisn,
                            className = editing.className,
                            parentName = editing.parentName.ifBlank { "Orang Tua/Wali" },
                            dateKey = selectedDateKey,
                            timeHHmmss = if (status == AttendanceStatus.HADIR || status == AttendanceStatus.TERLAMBAT) {
                                existingRecord?.checkInTime?.ifBlank { DateTimeHelper.currentTimeHHmmss() }
                                    ?: DateTimeHelper.currentTimeHHmmss()
                            } else "",
                            status = status,
                            notes = notes,
                            teacherName = profile.teacherName
                        )
                        WhatsAppHelper.openWhatsApp(context, editing.parentPhone, msg)
                    }
                }
            }
        )
    }
}

@Composable
private fun PeriodSwitcherCard(
    title: String,
    subtitle: String,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrev) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Sebelumnya")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Berikutnya")
            }
        }
    }
}

@Composable
private fun MiniCountChip(label: String, count: Int, fg: Color, bg: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
            color = fg,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

@Composable
private fun DailyStudentReportRow(
    student: Student,
    record: AttendanceRecord?,
    onEditStatus: () -> Unit,
    onSendWa: () -> Unit
) {
    val waDone = record != null && (record.waCheckInSent || record.waCheckOutSent)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${student.className} • Datang ${record?.checkInTime?.let { DateTimeHelper.formatShortTime(it) } ?: "--:--"} • Pulang ${record?.checkOutTime?.let { DateTimeHelper.formatShortTime(it) } ?: "--:--"}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (record != null) {
                        AttendanceStatusPill(record.statusEnum())
                        if (record.hasCheckOut()) PulangBadge()
                    } else {
                        StatusBadge("Belum Absen", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
                if (!record?.notes.isNullOrBlank()) {
                    Text(
                        text = "Catatan: ${record?.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onEditStatus) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = "Ubah status ${student.fullName}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (waDone) WhatsAppContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSendWa)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = "Kirim WA orang tua ${student.fullName}",
                        tint = if (waDone) WhatsAppGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyOverviewCard(
    recaps: List<MonthlyStudentRecap>,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onShareText: () -> Unit
) {
    val totalH = recaps.sumOf { it.hadir }
    val totalT = recaps.sumOf { it.terlambat }
    val totalI = recaps.sumOf { it.izin }
    val totalS = recaps.sumOf { it.sakit }
    val totalA = recaps.sumOf { it.alpa }
    val totalDays = totalH + totalT + totalI + totalS + totalA
    val overallRate = if (totalDays <= 0) 0f else (totalH + totalT).toFloat() / totalDays.toFloat()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val track = MaterialTheme.colorScheme.surfaceVariant
                Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        drawArc(track, -90f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        if (totalDays > 0) {
                            val hSweep = 360f * (totalH.toFloat() / totalDays)
                            val tSweep = 360f * (totalT.toFloat() / totalDays)
                            val isSweep = 360f * ((totalI + totalS).toFloat() / totalDays)
                            val aSweep = 360f * (totalA.toFloat() / totalDays)
                            var start = -90f
                            drawArc(StatusHadirFg, start, hSweep, false, style = Stroke(stroke, cap = StrokeCap.Butt))
                            start += hSweep
                            drawArc(StatusTerlambatFg, start, tSweep, false, style = Stroke(stroke, cap = StrokeCap.Butt))
                            start += tSweep
                            drawArc(StatusIzinFg, start, isSweep, false, style = Stroke(stroke, cap = StrokeCap.Butt))
                            start += isSweep
                            drawArc(StatusAlpaFg, start, aSweep, false, style = Stroke(stroke, cap = StrokeCap.Butt))
                        }
                    }
                    Text(
                        text = "${(overallRate * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Rata-Rata Kehadiran Bulan Ini",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hadir: $totalH  •  Telat: $totalT",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusHadirFg
                    )
                    Text(
                        text = "Sakit: $totalS  •  Izin: $totalI  •  TK: $totalA",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onExportPdf,
                enabled = recaps.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("export_monthly_pdf_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Unduh Laporan PDF (Format Resmi)", maxLines = 1, softWrap = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = recaps.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_monthly_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV Bulanan", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onShareText,
                    enabled = recaps.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan Rekap", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun MonthlyRecapRow(recap: MonthlyStudentRecap) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recap.student.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${recap.student.className} • NISN ${recap.student.nisn}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    label = "${recap.percentage}%",
                    fgColor = if (recap.percentage >= 80) StatusHadirFg else StatusTerlambatFg,
                    bgColor = if (recap.percentage >= 80) StatusHadirBg else StatusTerlambatBg
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("H: ${recap.hadir}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = StatusHadirFg)
                Text("T: ${recap.terlambat}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = StatusTerlambatFg)
                Text("S: ${recap.sakit}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = StatusSakitFg)
                Text("I: ${recap.izin}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = StatusIzinFg)
                Text("TK: ${recap.alpa}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = StatusAlpaFg)
            }
        }
    }
}

@Composable
private fun ManualStatusDialog(
    student: Student,
    dateKey: String,
    hasExistingRecord: Boolean,
    initialStatus: AttendanceStatus,
    initialNotes: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (AttendanceStatus, String, Boolean) -> Unit
) {
    var status by remember { mutableStateOf(initialStatus) }
    var notes by remember { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Atur Kehadiran Manual", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${student.fullName} • ${DateTimeHelper.formatShortDate(dateKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AttendanceStatus.entries.forEach { item ->
                        FilterChip(
                            selected = status == item,
                            onClick = { status = item },
                            label = {
                                Text(
                                    if (item == AttendanceStatus.ALPA) "TK (Tanpa Ket.)" else item.label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Mis. Surat izin dari orang tua") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSave(status, notes, true) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_and_send_wa_button")
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan & Kirim WA")
                }
                if (hasExistingRecord && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_attendance_button")
                    ) {
                        Text(
                            "Hapus Laporan Kehadiran Ini",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, notes, false) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
