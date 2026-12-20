package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.DateTimeHelper
import com.example.data.ScanMode
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.ui.components.AppCreatorFooter
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.BlueWaveHeader
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlossyBluePillButton
import com.example.ui.components.GlossyGreenPillButton
import com.example.ui.components.OutlinedWhitePillButton
import com.example.ui.components.PulangBadge
import com.example.ui.components.SchoolHeroHeaderStrip
import com.example.ui.components.StatTile
import com.example.ui.components.WaveAppBackground
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SkyCyanAccent
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirFg
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinFg
import com.example.ui.theme.StatusPulangBg
import com.example.ui.theme.StatusPulangFg
import com.example.ui.theme.StatusTerlambatBg
import com.example.ui.theme.StatusTerlambatFg
import com.example.ui.theme.WhatsAppContainer
import com.example.ui.theme.WhatsAppGreen
import com.example.util.CsvReportExporter
import com.example.util.SchoolLogoStorage
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    profile: TeacherProfile,
    students: List<Student>,
    todayRecords: List<AttendanceRecord>,
    scanMode: ScanMode,
    customLogoBitmap: ImageBitmap? = null,
    hasCustomLogo: Boolean = false,
    onSchoolLogoChanged: () -> Unit = {},
    errorMessage: String?,
    onScanModeChange: (ScanMode) -> Unit,
    onOpenScanner: (ScanMode) -> Unit,
    onOpenAddStudent: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseApp: () -> Unit = {},
    onMarkWaSent: (String, ScanMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayKey = remember { DateTimeHelper.todayDateKey() }
    var showExitDialog by remember { mutableStateOf(false) }
    var showLogoOptionsDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = SchoolLogoStorage.saveLogoFromUri(context, uri)
                if (ok) {
                    onSchoolLogoChanged()
                    Toast.makeText(context, "Logo sekolah berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal memuat gambar logo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val summary = remember(students, todayRecords) {
        CsvReportExporter.computeDailySummary(students, todayRecords)
    }

    WaveAppBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Curved royal-blue wave header
            BlueWaveHeader {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateTimeHelper.greetingByHour()},",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD6ECFF)
                        )
                        Text(
                            text = profile.teacherName.ifBlank { profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME } },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(Color(0x55FFFFFF))
                        )
                        IconButton(
                            onClick = { showExitDialog = true },
                            modifier = Modifier.testTag("close_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Tutup aplikasi tanpa keluar akun",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // School Hero Banner with tappable changeable logo
                item {
                    SchoolHeroHeaderStrip(
                        schoolName = profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME },
                        subtitle = DateTimeHelper.formatDisplayDate(todayKey),
                        customLogoBitmap = customLogoBitmap,
                        onLogoClick = { showLogoOptionsDialog = true }
                    )
                }

                if (errorMessage != null) {
                    item { ErrorBanner(message = errorMessage) }
                }

                // Deep Royal Blue Attendance Progress Card (matches Dasbor_Presensi_Sekolah_Modern)
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(26.dp),
                                ambientColor = Color(0x400057D8),
                                spotColor = Color(0x400057D8)
                            )
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(RoyalBlueDeep, RoyalBluePrimary, RoyalBlueBright)
                                )
                            )
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val wave = Path().apply {
                                moveTo(0f, h * 0.68f)
                                cubicTo(w * 0.34f, h * 0.42f, w * 0.68f, h * 0.92f, w, h * 0.56f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(wave, color = Color(0x2834C3FF))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val rate = summary.attendanceRate
                            val percent = (rate * 100).toInt()
                            Box(
                                modifier = Modifier.size(92.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 11.dp.toPx()
                                    drawArc(
                                        color = Color(0x44FFFFFF),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = SkyCyanAccent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * rate.coerceIn(0f, 1f),
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$percent%",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Hadir",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFD8EEFF)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Presensi Hari Ini",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = Color(0xFFCDE7FF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${summary.hadirTotal} dari ${summary.totalStudents} murid hadir",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFEAF5FF),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFFCDE7FF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Masuk ${profile.arrivalCutoff} • Pulang ${profile.departureStart}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = Color(0xFFCDE7FF)
                                    )
                                }
                            }
                        }
                    }
                }

                // Dual blue quick action pill buttons: Scan Datang | Scan Pulang
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlossyBluePillButton(
                            text = "Scan Datang",
                            icon = Icons.Rounded.Login,
                            height = 48.dp,
                            onClick = {
                                onScanModeChange(ScanMode.CHECK_IN)
                                onOpenScanner(ScanMode.CHECK_IN)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_check_in_pill")
                        )
                        GlossyBluePillButton(
                            text = "Scan Pulang",
                            icon = Icons.Rounded.Logout,
                            height = 48.dp,
                            onClick = {
                                onScanModeChange(ScanMode.CHECK_OUT)
                                onOpenScanner(ScanMode.CHECK_OUT)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_check_out_pill")
                        )
                    }
                }

                // Glossy full-width green scan CTA bar
                item {
                    val lastRecordTime = todayRecords.firstOrNull()?.let { rec ->
                        val t = if (rec.hasCheckOut()) rec.checkOutTime else rec.checkInTime
                        DateTimeHelper.formatShortTime(t)
                    }
                    GlossyGreenPillButton(
                        text = if (lastRecordTime != null) {
                            "Scan QR • Terakhir $lastRecordTime WITA"
                        } else {
                            if (scanMode == ScanMode.CHECK_IN) "Mulai Scan QR Datang" else "Mulai Scan QR Pulang"
                        },
                        icon = if (lastRecordTime != null) Icons.Rounded.CheckCircle else Icons.Rounded.QrCodeScanner,
                        height = 52.dp,
                        onClick = { onOpenScanner(scanMode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_scan_qr_button")
                    )
                }

                // 2x2 KPI Grid with circular pastel badges
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                title = "Masuk Tepat",
                                value = summary.hadirCount.toString(),
                                accentColor = StatusHadirFg,
                                bgTint = StatusHadirBg,
                                icon = Icons.Rounded.CheckCircle,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                title = "Telat Masuk",
                                value = summary.terlambatCount.toString(),
                                accentColor = StatusTerlambatFg,
                                bgTint = StatusTerlambatBg,
                                icon = Icons.Rounded.Schedule,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                title = "Sudah Pulang",
                                value = summary.pulangCount.toString(),
                                accentColor = StatusPulangFg,
                                bgTint = StatusPulangBg,
                                icon = Icons.Rounded.Logout,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                title = "Izin / Sakit",
                                value = (summary.izinCount + summary.sakitCount).toString(),
                                accentColor = StatusIzinFg,
                                bgTint = StatusIzinBg,
                                icon = Icons.Rounded.MedicalServices,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Informasi Banner Card (matches mockup)
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = Color(0x220057D8),
                                spotColor = Color(0x220057D8)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFE4F2FF), Color(0xFFCCE6FF))
                                )
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = RoyalBluePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Informasi",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RoyalBlueDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (students.isEmpty()) {
                                        "Tambahkan data murid untuk mulai membuat Kartu QR."
                                    } else {
                                        "Disiplin hadir, wujudkan sekolah lebih baik & berprestasi."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1E4478),
                                    maxLines = 2
                                )
                            }
                            OutlinedWhitePillButton(
                                text = if (students.isEmpty()) "Tambah" else "Detail",
                                icon = if (students.isEmpty()) Icons.Rounded.PersonAdd else Icons.Rounded.Info,
                                height = 48.dp,
                                onClick = {
                                    if (students.isEmpty()) onOpenAddStudent()
                                    else showInfoDialog = true
                                }
                            )
                        }
                    }
                }

                // Realtime scan feed header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Aktivitas Scan Realtime",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalBlueDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFD8EBFF)
                        ) {
                            Text(
                                text = "${todayRecords.size} catatan",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalBluePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (todayRecords.isEmpty()) {
                    item {
                        EmptyStateIllustration(
                            title = "Belum Ada Presensi Hari Ini",
                            subtitle = "Tekan tombol Scan QR untuk mulai mencatat kehadiran datang atau pulang murid secara otomatis.",
                            actionLabel = "Scan QR Sekarang",
                            onAction = { onOpenScanner(scanMode) }
                        )
                    }
                } else {
                    items(todayRecords.take(20), key = { it.id }) { record ->
                        RealtimeAttendanceRow(
                            record = record,
                            onSendWhatsApp = { mode ->
                                val msg = WhatsAppHelper.buildMessageForRecord(
                                    record = record,
                                    mode = mode,
                                    schoolName = profile.schoolName,
                                    teacherName = profile.teacherName
                                )
                                if (WhatsAppHelper.openWhatsApp(context, record.parentPhone, msg)) {
                                    onMarkWaSent(record.id, mode)
                                }
                            }
                        )
                    }
                }

                item {
                    AppCreatorFooter()
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    if (showLogoOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showLogoOptionsDialog = false },
            title = {
                Text("Ganti Logo Sekolah", color = RoyalBlueDeep, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pilih gambar logo baru dari galeri ponsel untuk ditampilkan pada beranda dan halaman masuk.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            showLogoOptionsDialog = false
                            logoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBluePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_school_logo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pilih dari Galeri")
                    }
                    if (hasCustomLogo) {
                        OutlinedButton(
                            onClick = {
                                showLogoOptionsDialog = false
                                scope.launch {
                                    SchoolLogoStorage.resetToDefault(context)
                                    onSchoolLogoChanged()
                                    Toast.makeText(context, "Logo dikembalikan ke logo awal.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kembalikan Logo Bawaan")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLogoOptionsDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = {
                Text("Tentang Aplikasi", color = RoyalBlueDeep, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Semester ${profile.semester.ifBlank { TeacherProfile.DEFAULT_SEMESTER }} • Tahun Pelajaran ${profile.academicYear.ifBlank { TeacherProfile.DEFAULT_ACADEMIC_YEAR }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Total murid terdaftar: ${students.size}\nPresensi hari ini: ${summary.hadirTotal} hadir, ${summary.izinCount} izin, ${summary.sakitCount} sakit, ${summary.alpaCount} TK.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.app_creator_credit),
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBluePrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (showExitDialog) {
        ConfirmActionDialog(
            title = "Tutup Aplikasi?",
            message = "Aplikasi akan ditutup tanpa keluar dari akun Google Anda.",
            confirmText = "Tutup Aplikasi",
            isDestructive = false,
            onConfirm = {
                showExitDialog = false
                onCloseApp()
            },
            onDismiss = { showExitDialog = false }
        )
    }
}

@Composable
private fun RealtimeAttendanceRow(
    record: AttendanceRecord,
    onSendWhatsApp: (ScanMode) -> Unit
) {
    val latestMode = if (record.hasCheckOut()) ScanMode.CHECK_OUT else ScanMode.CHECK_IN
    val waSent = if (latestMode == ScanMode.CHECK_OUT) record.waCheckOutSent else record.waCheckInSent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 3.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color(0x180057D8),
                spotColor = Color(0x180057D8)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE0EEFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD8EBFF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = record.studentName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalBluePrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = record.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalBlueDeep,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.className} • Datang ${DateTimeHelper.formatShortTime(record.checkInTime)}" +
                        if (record.hasCheckOut()) " • Pulang ${DateTimeHelper.formatShortTime(record.checkOutTime)}" else "",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AttendanceStatusPill(record.statusEnum())
                    if (record.hasCheckOut()) PulangBadge()
                }
            }

            if (record.parentPhone.length >= 8) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (waSent) WhatsAppContainer else Color(0xFFE5F1FF),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSendWhatsApp(latestMode) }
                        .testTag("home_wa_button_${record.studentId}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = "Kirim WhatsApp ${record.studentName}",
                            tint = if (waSent) WhatsAppGreen else RoyalBluePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
