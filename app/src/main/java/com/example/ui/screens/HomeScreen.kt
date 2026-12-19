package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PulangBadge
import com.example.ui.components.SchoolHeroHeaderStrip
import com.example.ui.components.StatTile
import com.example.ui.theme.MonoFontFamily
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
import com.example.util.WhatsAppHelper

@Composable
fun HomeScreen(
    profile: TeacherProfile,
    students: List<Student>,
    todayRecords: List<AttendanceRecord>,
    scanMode: ScanMode,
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
    val todayKey = remember { DateTimeHelper.todayDateKey() }
    var showExitDialog by remember { mutableStateOf(false) }
    val summary = remember(students, todayRecords) {
        CsvReportExporter.computeDailySummary(students, todayRecords)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting + Settings button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${DateTimeHelper.greetingByHour()},",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = profile.teacherName.ifBlank { "Guru SDN 029 Bentenna" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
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
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier.testTag("close_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Tutup aplikasi tanpa keluar akun",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // School Hero Strip
        item {
            SchoolHeroHeaderStrip(
                schoolName = profile.schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME },
                subtitle = DateTimeHelper.formatDisplayDate(todayKey)
            )
        }

        if (errorMessage != null) {
            item { ErrorBanner(message = errorMessage) }
        }

        // Live Attendance Progress & Mode Quick Launch Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val rate = summary.attendanceRate
                        val percent = (rate * 100).toInt()
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val activeColor = MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 10.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = activeColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * rate.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$percent%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hadir",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Presensi Hari Ini",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${summary.hadirTotal} dari ${summary.totalStudents} murid tercatat hadir",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Batas datang ${profile.arrivalCutoff} • Pulang ${profile.departureStart}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Mode Switcher Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModeSegmentButton(
                            label = "Scan Datang",
                            icon = Icons.Rounded.Login,
                            selected = scanMode == ScanMode.CHECK_IN,
                            onClick = { onScanModeChange(ScanMode.CHECK_IN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_check_in_pill")
                        )
                        ModeSegmentButton(
                            label = "Scan Pulang",
                            icon = Icons.Rounded.Logout,
                            selected = scanMode == ScanMode.CHECK_OUT,
                            onClick = { onScanModeChange(ScanMode.CHECK_OUT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_check_out_pill")
                        )
                    }

                    Button(
                        onClick = { onOpenScanner(scanMode) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("home_scan_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (scanMode == ScanMode.CHECK_IN) "Mulai Scan QR Datang" else "Mulai Scan QR Pulang",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // KPI Grid 2x2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        title = "Hadir Tepat",
                        value = summary.hadirCount.toString(),
                        accentColor = StatusHadirFg,
                        bgTint = StatusHadirBg,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "Terlambat",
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

        // Quick Student Registration Prompt when empty
        if (students.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mulai Daftarkan Murid",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Tambahkan data murid & nomor WA orang tua untuk membuat Kartu QR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onOpenAddStudent,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Live Feed Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aktivitas Scan Realtime",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${todayRecords.size} catatan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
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

        item { Spacer(modifier = Modifier.height(12.dp)) }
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
private fun ModeSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = record.studentName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = record.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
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
                    shape = RoundedCornerShape(12.dp),
                    color = if (waSent) WhatsAppContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSendWhatsApp(latestMode) }
                        .testTag("home_wa_button_${record.studentId}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = "Kirim WhatsApp ${record.studentName}",
                            tint = if (waSent) WhatsAppGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
