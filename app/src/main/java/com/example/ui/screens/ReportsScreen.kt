package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.AppCreatorFooter
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.BlueWaveHeader
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.ErrorBanner
import com.example.ui.components.OutlinedWhitePillButton
import com.example.ui.components.PulangBadge
import com.example.ui.components.SoftBlueFilterChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.WaveAppBackground
import com.example.ui.theme.BrightGreenEnd
import com.example.ui.theme.BrightGreenMid
import com.example.ui.theme.BrightGreenStart
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBluePrimary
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

    WaveAppBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            BlueWaveHeader {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Laporan Kehadiran Guru",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6ECFF)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pill Tab Switcher (glossy green active / soft sky inactive)
                item {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFD9ECFF),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportTabPill(
                                label = "Laporan Harian",
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_daily_report")
                            )
                            ReportTabPill(
                                label = "Rekap Bulanan",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_monthly_report")
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    item { ErrorBanner(message = errorMessage) }
                }

                // Rounded White Date / Month Switcher Card
                item {
                    PeriodSwitcherCard(
                        title = if (selectedTab == 0) DateTimeHelper.formatDisplayDate(selectedDateKey)
                        else DateTimeHelper.formatDisplayMonth(selectedMonthKey),
                        subtitle = if (selectedTab == 0) "Tanggal Operasional" else "Bulan Laporan",
                        onPrev = { if (selectedTab == 0) onShiftDate(-1) else onShiftMonth(-1) },
                        onNext = { if (selectedTab == 0) onShiftDate(1) else onShiftMonth(1) }
                    )
                }

                // Horizontal blue pill class filter chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        classOptions.forEach { cls ->
                            SoftBlueFilterChip(
                                label = cls,
                                selected = classFilter == cls,
                                onClick = { classFilter = cls }
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    // 5 Rounded White Stat Tiles (Hadir, Telat, Sakit, Izin, TK)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniCountCard("Hadir", dailySummary.hadirCount, StatusHadirFg, Modifier.weight(1f))
                            MiniCountCard("Telat", dailySummary.terlambatCount, StatusTerlambatFg, Modifier.weight(1f))
                            MiniCountCard("Sakit", dailySummary.sakitCount, StatusSakitFg, Modifier.weight(1f))
                            MiniCountCard("Izin", dailySummary.izinCount, StatusIzinFg, Modifier.weight(1f))
                            MiniCountCard("TK", dailySummary.alpaCount, StatusAlpaFg, Modifier.weight(1f))
                        }
                    }

                    // Action Pills matching Laporan_Kehadiran_Guru_Modern
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoftBluePdfPillButton(
                                text = "Laporan Lengkap PDF",
                                enabled = filteredStudents.isNotEmpty(),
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_daily_pdf_button")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedWhitePillButton(
                                    text = "CSV / Excel",
                                    icon = Icons.Rounded.Download,
                                    enabled = filteredStudents.isNotEmpty(),
                                    height = 48.dp,
                                    onClick = {
                                        CsvReportExporter.exportDailyCsv(
                                            context = context,
                                            schoolName = profile.schoolName,
                                            dateKey = selectedDateKey,
                                            students = filteredStudents,
                                            recordsByStudentId = dailyByStudent
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_daily_csv_button")
                                )
                                OutlinedWhitePillButton(
                                    text = "Bagikan File",
                                    icon = Icons.Rounded.Share,
                                    enabled = filteredStudents.isNotEmpty(),
                                    height = 48.dp,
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
                                    modifier = Modifier.weight(1f)
                                )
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

                item {
                    AppCreatorFooter()
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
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
private fun ReportTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(elevation = if (selected) 4.dp else 0.dp, shape = RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) Brush.verticalGradient(listOf(BrightGreenStart, BrightGreenMid, BrightGreenEnd))
                else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else RoyalBlueDeep,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SoftBluePdfPillButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .shadow(elevation = if (enabled) 2.dp else 0.dp, shape = RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (enabled) Color(0xFFD9ECFF) else Color(0xFFE7EFF8),
        border = BorderStroke(1.dp, if (enabled) Color(0xFF9AC5F8) else Color(0xFFCDE0F7))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = null,
                tint = if (enabled) RoyalBluePrimary else Color(0xFF8AA3C4),
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) RoyalBlueDeep else Color(0xFF8AA3C4),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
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
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x1C0057D8)),
        shape = RoundedCornerShape(999.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFAED0FA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrev) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Sebelumnya",
                    tint = RoyalBluePrimary
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlueDeep
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Berikutnya",
                    tint = RoyalBluePrimary
                )
            }
        }
    }
}

@Composable
private fun MiniCountCard(
    label: String,
    count: Int,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x1A0057D8)),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE0EEFF))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = fg,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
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
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x160057D8)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFDCEBFF))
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
                    color = RoyalBlueDeep,
                    fontWeight = FontWeight.Bold,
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
                        StatusBadge("Belum Absen", MaterialTheme.colorScheme.onSurfaceVariant, Color(0xFFEAF3FF))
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
                    tint = RoyalBluePrimary
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (waDone) WhatsAppContainer else Color(0xFFE5F1FF),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onSendWa)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = "Kirim WA orang tua ${student.fullName}",
                        tint = if (waDone) WhatsAppGreen else RoyalBluePrimary,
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
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x1C0057D8)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFDCEBFF))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        drawArc(Color(0xFFE3EFFF), -90f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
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
                        color = RoyalBlueDeep,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Rata-Rata Kehadiran Bulan Ini",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalBlueDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hadir: $totalH  •  Telat: $totalT",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusHadirFg,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sakit: $totalS  •  Izin: $totalI  •  TK: $totalA",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SoftBluePdfPillButton(
                text = "Unduh Laporan PDF (Format Resmi)",
                enabled = recaps.isNotEmpty(),
                onClick = onExportPdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_monthly_pdf_button")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedWhitePillButton(
                    text = "CSV Bulanan",
                    icon = Icons.Rounded.Download,
                    enabled = recaps.isNotEmpty(),
                    height = 48.dp,
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_monthly_csv_button")
                )
                OutlinedWhitePillButton(
                    text = "Bagikan Rekap",
                    icon = Icons.Rounded.Share,
                    enabled = recaps.isNotEmpty(),
                    height = 48.dp,
                    onClick = onShareText,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MonthlyRecapRow(recap: MonthlyStudentRecap) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x160057D8)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFDCEBFF))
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
                        color = RoyalBlueDeep,
                        fontWeight = FontWeight.Bold,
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
                Text("Atur Kehadiran Manual", style = MaterialTheme.typography.titleLarge, color = RoyalBlueDeep)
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(999.dp),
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
            Button(
                onClick = { onSave(status, notes, false) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBluePrimary)
            ) {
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
