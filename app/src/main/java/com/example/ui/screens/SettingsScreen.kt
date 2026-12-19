package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceStatus
import com.example.data.DateTimeHelper
import com.example.data.TeacherProfile
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: TeacherProfile,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (TeacherProfile) -> Unit,
    onCloseApp: () -> Unit = {},
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }

    var teacherName by remember(profile) { mutableStateOf(profile.teacherName) }
    var schoolName by remember(profile) { mutableStateOf(profile.schoolName) }
    var homeroomClass by remember(profile) { mutableStateOf(profile.homeroomClass) }
    var principalName by remember(profile) { mutableStateOf(profile.principalName) }
    var principalNip by remember(profile) { mutableStateOf(profile.principalNip) }
    var teacherNip by remember(profile) { mutableStateOf(profile.teacherNip) }
    var schoolCity by remember(profile) { mutableStateOf(profile.schoolCity.ifBlank { TeacherProfile.DEFAULT_SCHOOL_CITY }) }
    var semester by remember(profile) { mutableStateOf(profile.semester.ifBlank { TeacherProfile.DEFAULT_SEMESTER }.uppercase()) }
    var academicYear by remember(profile) { mutableStateOf(profile.academicYear.ifBlank { TeacherProfile.DEFAULT_ACADEMIC_YEAR }) }
    var arrivalCutoff by remember(profile) { mutableStateOf(profile.arrivalCutoff) }
    var departureStart by remember(profile) { mutableStateOf(profile.departureStart) }
    var autoOpenWhatsApp by remember(profile) { mutableStateOf(profile.autoOpenWhatsApp) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showCloseAppDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan Sekolah & Guru", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (errorMessage != null) {
                ErrorBanner(message = errorMessage!!)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Identitas Sekolah & Guru", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text("Nama Sekolah *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("Nama Guru / Operator *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = homeroomClass,
                        onValueChange = { homeroomClass = it },
                        label = { Text("Kelas Binaan / Tugas") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = teacherNip,
                        onValueChange = { teacherNip = it },
                        label = { Text("NIP Guru / Wali Kelas (Opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_teacher_nip_input")
                    )
                    Text(
                        text = "Semester Berjalan (untuk Laporan PDF)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("GANJIL", "GENAP").forEach { option ->
                            FilterChip(
                                selected = semester == option,
                                onClick = { semester = option },
                                label = { Text("Semester $option") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_semester_${option.lowercase()}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it.take(20) },
                        label = { Text("Tahun Pelajaran") },
                        placeholder = { Text("Contoh: 2026/2027") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_academic_year_input")
                    )
                    OutlinedTextField(
                        value = schoolCity,
                        onValueChange = { schoolCity = it.take(60) },
                        label = { Text("Kota / Kecamatan (Tanda Tangan PDF)") },
                        placeholder = { Text("Contoh: Baebunta") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_school_city_input")
                    )
                    OutlinedTextField(
                        value = principalName,
                        onValueChange = { principalName = it },
                        label = { Text("Nama Kepala Sekolah (Opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = principalNip,
                        onValueChange = { principalNip = it },
                        label = { Text("NIP Kepala Sekolah (Opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Jam Operasional Presensi", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = arrivalCutoff,
                            onValueChange = { arrivalCutoff = it.take(5) },
                            label = { Text("Batas Datang (HH:mm)") },
                            supportingText = { Text("Lewat jam ini = Terlambat") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = departureStart,
                            onValueChange = { departureStart = it.take(5) },
                            label = { Text("Jam Pulang (HH:mm)") },
                            supportingText = { Text("Acuan waktu pulang") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, tint = WhatsAppGreen)
                        Text("Notifikasi WhatsApp Orang Tua", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Buka WhatsApp Otomatis", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Otomatis siapkan pesan ke wali murid setiap selesai scan QR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoOpenWhatsApp,
                            onCheckedChange = { autoOpenWhatsApp = it }
                        )
                    }

                    Text(
                        text = "Pratinjau Pesan Datang:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = WhatsAppHelper.buildArrivalMessage(
                            schoolName = schoolName.ifBlank { TeacherProfile.DEFAULT_SCHOOL_NAME },
                            studentName = "Contoh Nama Murid",
                            nisn = "0123456789",
                            className = "Kelas 4",
                            parentName = "Nama Wali",
                            dateKey = DateTimeHelper.todayDateKey(),
                            timeHHmmss = "07:12:00",
                            status = AttendanceStatus.HADIR,
                            teacherName = teacherName
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    when {
                        schoolName.isBlank() -> errorMessage = "Nama sekolah wajib diisi."
                        teacherName.isBlank() -> errorMessage = "Nama guru wajib diisi."
                        !DateTimeHelper.isValidHHmm(arrivalCutoff) -> errorMessage = "Batas datang harus format HH:mm (misal 07:30)."
                        !DateTimeHelper.isValidHHmm(departureStart) -> errorMessage = "Jam pulang harus format HH:mm (misal 12:00)."
                        else -> {
                            errorMessage = null
                            onSave(
                                profile.copy(
                                    schoolName = schoolName.trim(),
                                    teacherName = teacherName.trim(),
                                    homeroomClass = homeroomClass.trim(),
                                    principalName = principalName.trim(),
                                    principalNip = principalNip.trim(),
                                    teacherNip = teacherNip.trim(),
                                    schoolCity = schoolCity.trim().ifBlank { TeacherProfile.DEFAULT_SCHOOL_CITY },
                                    semester = semester.trim().uppercase().ifBlank { TeacherProfile.DEFAULT_SEMESTER },
                                    academicYear = academicYear.trim().ifBlank { TeacherProfile.DEFAULT_ACADEMIC_YEAR },
                                    arrivalCutoff = arrivalCutoff.trim(),
                                    departureStart = departureStart.trim(),
                                    autoOpenWhatsApp = autoOpenWhatsApp
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isSaving) "Menyimpan..." else "Simpan Pengaturan")
            }

            OutlinedButton(
                onClick = { showCloseAppDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_close_app_button")
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tutup Aplikasi (Tetap Login)")
            }

            OutlinedButton(
                onClick = { showSignOutDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Keluar Akun Google (${profile.teacherEmail.ifBlank { "Google" }})")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCloseAppDialog) {
        ConfirmActionDialog(
            title = "Tutup Aplikasi?",
            message = "Aplikasi akan ditutup tanpa keluar dari akun Google Anda.",
            confirmText = "Tutup Aplikasi",
            isDestructive = false,
            onConfirm = {
                showCloseAppDialog = false
                onCloseApp()
            },
            onDismiss = { showCloseAppDialog = false }
        )
    }

    if (showSignOutDialog) {
        ConfirmActionDialog(
            title = "Keluar dari Akun?",
            message = "Anda perlu masuk kembali dengan akun Google untuk mengakses data kehadiran.",
            confirmText = "Keluar",
            isDestructive = true,
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }
}
