package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceRepository
import com.example.data.DateTimeHelper
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.ui.components.AppCreatorFooter
import com.example.ui.components.BlueWaveHeader
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlossyGreenPillButton
import com.example.ui.components.OutlinedWhitePillButton
import com.example.ui.components.SoftBlueFilterChip
import com.example.ui.components.WaveAppBackground
import com.example.ui.theme.GoldTertiary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.CsvImportPreview
import com.example.util.QrCodeGenerator
import com.example.util.StudentCsvImporter
import com.example.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    profile: TeacherProfile,
    students: List<Student>,
    errorMessage: String?,
    isSaving: Boolean,
    openAddImmediately: Boolean,
    onAddSheetConsumed: () -> Unit,
    onSaveStudent: (Student, onSuccess: (Student) -> Unit) -> Unit,
    onImportStudents: (List<Student>, onDone: () -> Unit) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("Semua") }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var showFormSheet by remember { mutableStateOf(false) }
    var qrPreviewStudent by remember { mutableStateOf<Student?>(null) }
    var pendingDeleteStudent by remember { mutableStateOf<Student?>(null) }
    var importPreview by remember { mutableStateOf<CsvImportPreview?>(null) }
    var importReadError by remember { mutableStateOf<String?>(null) }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            StudentCsvImporter.parseFromUri(
                context = context,
                uri = uri,
                existingStudents = students,
                userId = profile.userId
            ).onSuccess { preview ->
                importReadError = null
                importPreview = preview
            }.onFailure { err ->
                importReadError = err.message ?: "Gagal membaca file CSV."
            }
        }
    }

    LaunchedEffect(openAddImmediately) {
        if (openAddImmediately) {
            editingStudent = null
            showFormSheet = true
            onAddSheetConsumed()
        }
    }

    val classOptions = remember(students) {
        val fromData = students.map { it.className }.distinct()
        (listOf("Semua") + (DateTimeHelper.availableClasses + fromData).distinct())
    }

    val filteredStudents = remember(students, searchQuery, selectedClass) {
        val q = searchQuery.trim().lowercase()
        students.filter { student ->
            val matchClass = selectedClass == "Semua" || student.className == selectedClass
            val matchQuery = q.isEmpty() ||
                student.fullName.lowercase().contains(q) ||
                student.nisn.lowercase().contains(q) ||
                student.parentName.lowercase().contains(q)
            matchClass && matchQuery
        }
    }

    WaveAppBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BlueWaveHeader {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Data Murid & Kartu QR",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${students.size} murid terdaftar • ${profile.schoolName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6ECFF)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorMessage != null) {
                        item { ErrorBanner(message = errorMessage) }
                    }

                    if (importReadError != null) {
                        item { ErrorBanner(message = importReadError!!) }
                    }

                    // Green Import CSV | White Template CSV pills
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlossyGreenPillButton(
                                text = "Import CSV",
                                icon = Icons.Rounded.UploadFile,
                                enabled = !isSaving,
                                height = 48.dp,
                                onClick = {
                                    importReadError = null
                                    csvPickerLauncher.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "application/csv",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_csv_button")
                            )
                            OutlinedWhitePillButton(
                                text = "Template CSV",
                                icon = Icons.Rounded.Download,
                                height = 48.dp,
                                onClick = { StudentCsvImporter.shareTemplateCsv(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_template_csv_button")
                            )
                        }
                    }

                    // White pill search bar
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari nama murid, NISN, atau wali...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = RoyalBlueDeep
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = RoyalBluePrimary,
                                unfocusedBorderColor = Color(0xFF9EC5F4)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x140057D8))
                                .testTag("student_search_input")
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
                                    selected = selectedClass == cls,
                                    onClick = { selectedClass = cls }
                                )
                            }
                        }
                    }

                    if (filteredStudents.isEmpty()) {
                        item {
                            EmptyStateIllustration(
                                title = if (students.isEmpty()) "Belum Ada Data Murid" else "Murid Tidak Ditemukan",
                                subtitle = if (students.isEmpty()) {
                                    "Tambahkan data murid beserta nomor WhatsApp orang tua untuk otomatis membuat Kartu QR Code."
                                } else {
                                    "Coba ubah kata kunci pencarian atau pilih filter kelas lain."
                                },
                                actionLabel = if (students.isEmpty()) "Tambah Murid Pertama" else null,
                                onAction = if (students.isEmpty()) {
                                    {
                                        editingStudent = null
                                        showFormSheet = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(filteredStudents, key = { it.id }) { student ->
                            StudentListCard(
                                student = student,
                                onShowQr = { qrPreviewStudent = student },
                                onEdit = {
                                    editingStudent = student
                                    showFormSheet = true
                                },
                                onDelete = { pendingDeleteStudent = student }
                            )
                        }
                    }

                    item {
                        AppCreatorFooter()
                    }
                }
            }

            // Circular Royal Blue FAB matching Tampilan_Aplikasi_Data_Murid_Modern
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    showFormSheet = true
                },
                containerColor = RoyalBlueBright,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0x440057D8))
                    .testTag("add_student_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_add_student)
                )
            }
        }
    }

    if (showFormSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFormSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            StudentFormSheetContent(
                initial = editingStudent,
                isSaving = isSaving,
                onCancel = { showFormSheet = false },
                onSave = { student ->
                    onSaveStudent(student) { saved ->
                        showFormSheet = false
                        if (editingStudent == null) {
                            qrPreviewStudent = saved
                        }
                    }
                }
            )
        }
    }

    val preview = qrPreviewStudent
    if (preview != null) {
        ModalBottomSheet(
            onDismissRequest = { qrPreviewStudent = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            StudentQrCardSheetContent(
                student = preview,
                schoolName = profile.schoolName,
                onShareCard = {
                    QrCodeGenerator.shareStudentQrCard(context, preview, profile.schoolName)
                },
                onSendWaIntro = {
                    val msg = WhatsAppHelper.buildStudentQrIntroMessage(
                        student = preview,
                        schoolName = profile.schoolName,
                        teacherName = profile.teacherName
                    )
                    WhatsAppHelper.openWhatsApp(context, preview.parentPhone, msg)
                },
                onClose = { qrPreviewStudent = null }
            )
        }
    }

    val deleting = pendingDeleteStudent
    if (deleting != null) {
        ConfirmActionDialog(
            title = "Hapus Data Murid?",
            message = "Data ${deleting.fullName} (${deleting.className}) akan dihapus dari daftar murid aktif.",
            confirmText = "Hapus",
            isDestructive = true,
            onConfirm = {
                onDeleteStudent(deleting)
                pendingDeleteStudent = null
            },
            onDismiss = { pendingDeleteStudent = null }
        )
    }

    val previewImport = importPreview
    if (previewImport != null) {
        AlertDialog(
            onDismissRequest = { importPreview = null },
            title = {
                Text("Konfirmasi Impor Murid", style = MaterialTheme.typography.titleLarge, color = RoyalBlueDeep)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ditemukan ${previewImport.validStudents.size} data valid (${previewImport.newCount} murid baru, ${previewImport.updateCount} pembaruan NISN sama).",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (previewImport.validStudents.isNotEmpty()) {
                        Text(
                            text = previewImport.validStudents.take(5)
                                .joinToString("\n") { "• ${it.fullName} (${it.className}, NISN ${it.nisn})" } +
                                if (previewImport.validStudents.size > 5) "\n...dan ${previewImport.validStudents.size - 5} murid lainnya" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (previewImport.errors.isNotEmpty()) {
                        ErrorBanner(
                            message = "${previewImport.errors.size} baris dilewati:\n" +
                                previewImport.errors.take(4)
                                    .joinToString("\n") { "Baris ${it.lineNumber}: ${it.reason}" }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val list = previewImport.validStudents
                        importPreview = null
                        onImportStudents(list) {}
                    },
                    enabled = previewImport.validStudents.isNotEmpty() && !isSaving,
                    modifier = Modifier.testTag("confirm_import_csv_button")
                ) {
                    Text("Impor ${previewImport.validStudents.size} Murid")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { importPreview = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun StudentListCard(
    student: Student,
    onShowQr: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x180057D8))
            .clickable(onClick = onShowQr),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFDCEBFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (student.gender == "P") Color(0xFFFFE6EE)
                        else Color(0xFFD8EBFF)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = student.fullName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (student.gender == "P") Color(0xFFB52D5D)
                    else RoyalBluePrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                    text = "${student.className} • NISN ${student.nisn}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = RoyalBluePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Wali: ${student.parentName} (+${student.parentPhone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onShowQr,
                    modifier = Modifier.testTag("student_qr_button_${student.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = "Lihat QR ${student.fullName}",
                        tint = RoyalBluePrimary
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah ${student.fullName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus ${student.fullName}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentFormSheetContent(
    initial: Student?,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onSave: (Student) -> Unit
) {
    var fullName by remember(initial) { mutableStateOf(initial?.fullName ?: "") }
    var nisn by remember(initial) { mutableStateOf(initial?.nisn ?: "") }
    var nis by remember(initial) { mutableStateOf(initial?.nis ?: "") }
    var gender by remember(initial) { mutableStateOf(initial?.gender ?: "L") }
    var className by remember(initial) { mutableStateOf(initial?.className ?: "Kelas 1") }
    var parentName by remember(initial) { mutableStateOf(initial?.parentName ?: "") }
    var parentPhone by remember(initial) { mutableStateOf(initial?.parentPhone ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (initial == null) "Tambah Murid Baru" else "Ubah Data Murid",
            style = MaterialTheme.typography.titleLarge,
            color = RoyalBlueDeep,
            fontWeight = FontWeight.Bold
        )

        if (validationError != null) {
            ErrorBanner(message = validationError!!)
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Nama Lengkap Murid *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_name_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = nisn,
                onValueChange = { nisn = it.filter { c -> c.isDigit() || c == '-' }.take(25) },
                label = { Text("NISN *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("student_nisn_input")
            )
            OutlinedTextField(
                value = nis,
                onValueChange = { nis = it.take(25) },
                label = { Text("NIS (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Text("Jenis Kelamin", style = MaterialTheme.typography.labelLarge, color = RoyalBlueDeep)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = gender == "L",
                onClick = { gender = "L" },
                label = { Text("Laki-laki") }
            )
            FilterChip(
                selected = gender == "P",
                onClick = { gender = "P" },
                label = { Text("Perempuan") }
            )
        }

        Text("Pilih Kelas", style = MaterialTheme.typography.labelLarge, color = RoyalBlueDeep)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateTimeHelper.availableClasses.forEach { cls ->
                FilterChip(
                    selected = className == cls,
                    onClick = { className = cls },
                    label = { Text(cls, maxLines = 1, softWrap = false) }
                )
            }
        }

        OutlinedTextField(
            value = parentName,
            onValueChange = { parentName = it },
            label = { Text("Nama Orang Tua / Wali *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_parent_name_input")
        )

        OutlinedTextField(
            value = parentPhone,
            onValueChange = { parentPhone = it.filter { c -> c.isDigit() || c == '+' }.take(18) },
            label = { Text("Nomor WhatsApp Orang Tua *") },
            placeholder = { Text("Contoh: 081234567890") },
            supportingText = { Text("Otomatis diubah ke format internasional 628...") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_parent_phone_input")
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Batal")
            }
            Button(
                onClick = {
                    val normalizedPhone = AttendanceRepository.normalizePhoneDigits(parentPhone)
                    when {
                        fullName.isBlank() -> validationError = "Nama lengkap murid wajib diisi."
                        nisn.isBlank() -> validationError = "NISN wajib diisi."
                        parentName.isBlank() -> validationError = "Nama orang tua/wali wajib diisi."
                        normalizedPhone.length < 8 -> validationError = "Nomor WhatsApp minimal 8 digit."
                        else -> {
                            validationError = null
                            onSave(
                                Student(
                                    id = initial?.id ?: "",
                                    userId = initial?.userId ?: "",
                                    fullName = fullName.trim(),
                                    nisn = nisn.trim(),
                                    nis = nis.trim(),
                                    gender = gender,
                                    className = className,
                                    parentName = parentName.trim(),
                                    parentPhone = normalizedPhone,
                                    qrCodeValue = initial?.qrCodeValue?.ifBlank {
                                        "BENTENNA-${DateTimeHelper.sanitizeIdPart(nisn.trim())}"
                                    } ?: "BENTENNA-${DateTimeHelper.sanitizeIdPart(nisn.trim())}",
                                    active = true
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBluePrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_student_button")
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun StudentQrCardSheetContent(
    student: Student,
    schoolName: String,
    onShareCard: () -> Unit,
    onSendWaIntro: () -> Unit,
    onClose: () -> Unit
) {
    val qrBitmap = remember(student.qrCodeValue) {
        QrCodeGenerator.generateQrBitmap(student.qrCodeValue, 480)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFD6E6FA))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RoyalBluePrimary)
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "KARTU PRESENSI QR MURID",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = schoolName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6ECFF)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(GoldTertiary)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFEAF4FF),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_qr_card),
                        modifier = Modifier
                            .size(200.dp)
                            .padding(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalBlueDeep,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Text(
                    text = "${student.className} • NISN ${student.nisn}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    color = RoyalBluePrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Wali: ${student.parentName} (+${student.parentPhone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4B658A)
                )
                Text(
                    text = student.qrCodeValue,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = Color(0xFF6B85A9)
                )

                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        Button(
            onClick = onShareCard,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalBluePrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("share_qr_card_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Bagikan / Cetak Kartu QR (PNG)")
        }

        Button(
            onClick = onSendWaIntro,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WhatsAppGreen,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Kirim Info Kartu ke WA Orang Tua")
        }

        OutlinedButton(
            onClick = onClose,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Tutup")
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
