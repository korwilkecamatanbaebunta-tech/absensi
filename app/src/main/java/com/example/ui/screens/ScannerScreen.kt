package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AttendanceStatus
import com.example.data.DateTimeHelper
import com.example.data.ScanMode
import com.example.data.ScanOutcome
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.ui.components.AppCreatorFooter
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.BlueWaveHeader
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlossyGreenPillButton
import com.example.ui.components.OutlinedWhitePillButton
import com.example.ui.components.WaveAppBackground
import com.example.ui.theme.BrightGreenEnd
import com.example.ui.theme.BrightGreenMid
import com.example.ui.theme.BrightGreenStart
import com.example.ui.theme.EmeraldDarkPrimary
import com.example.ui.theme.GoldTertiary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SkyCyanAccent
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaFg
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinFg
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitFg
import com.example.ui.theme.WhatsAppGreen
import com.example.util.SoundHapticHelper
import com.example.util.WhatsAppHelper
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    profile: TeacherProfile,
    students: List<Student>,
    scanMode: ScanMode,
    lastScanOutcome: ScanOutcome?,
    scanErrorMessage: String?,
    isSaving: Boolean,
    onScanModeChange: (ScanMode) -> Unit,
    onToggleAutoWa: (Boolean) -> Unit,
    onQrDetected: (String) -> Unit,
    onManualStudentPick: (Student) -> Unit,
    onManualStatusPick: (Student, AttendanceStatus) -> Unit = { _, _ -> },
    onDismissOutcome: () -> Unit,
    onClearError: () -> Unit,
    onMarkWaSent: (String, ScanMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var showManualSheet by remember { mutableStateOf(false) }
    var lastDecodedText by remember { mutableStateOf("") }
    var lastDecodedAt by remember { mutableStateOf(0L) }

    LaunchedEffect(lastScanOutcome) {
        val outcome = lastScanOutcome ?: return@LaunchedEffect
        if (outcome.alreadyRecorded) {
            SoundHapticHelper.playWarningFeedback(context)
        } else {
            SoundHapticHelper.playSuccessFeedback(context)
            if (outcome.shouldAutoOpenWhatsApp && outcome.student.parentPhone.length >= 8) {
                val msg = WhatsAppHelper.buildMessageForRecord(
                    record = outcome.record,
                    mode = outcome.mode,
                    schoolName = profile.schoolName,
                    teacherName = profile.teacherName
                )
                if (WhatsAppHelper.openWhatsApp(context, outcome.student.parentPhone, msg)) {
                    onMarkWaSent(outcome.record.id, outcome.mode)
                }
            }
        }
    }

    if (hasCameraPermission) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF061630))
        ) {
            QrCameraPreview(
                torchEnabled = torchEnabled,
                scanningPaused = lastScanOutcome != null || showManualSheet || isSaving,
                onQrDetected = { raw ->
                    val now = System.currentTimeMillis()
                    if (raw != lastDecodedText || now - lastDecodedAt > 3500L) {
                        lastDecodedText = raw
                        lastDecodedAt = now
                        onQrDetected(raw)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            ScanReticleOverlay(
                scanMode = scanMode,
                modifier = Modifier.fillMaxSize()
            )

            // Curved royal-blue header overlay over live camera
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BlueWaveHeader {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pemindai QR Kehadiran",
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
                            Surface(
                                shape = CircleShape,
                                color = Color(0x33FFFFFF)
                            ) {
                                IconButton(
                                    onClick = { torchEnabled = !torchEnabled },
                                    modifier = Modifier.testTag("torch_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                        contentDescription = stringResource(R.string.cd_torch_toggle),
                                        tint = if (torchEnabled) GoldTertiary else Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScanModePillButton(
                                label = "DATANG",
                                icon = Icons.Rounded.Login,
                                selected = scanMode == ScanMode.CHECK_IN,
                                onClick = { onScanModeChange(ScanMode.CHECK_IN) },
                                modifier = Modifier.weight(1f)
                            )
                            ScanModePillButton(
                                label = "PULANG",
                                icon = Icons.Rounded.Logout,
                                selected = scanMode == ScanMode.CHECK_OUT,
                                onClick = { onScanModeChange(ScanMode.CHECK_OUT) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (scanErrorMessage != null) {
                    Surface(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = scanErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearError) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Tutup pesan error",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Deep blue WA auto-send control card at bottom
            ScannerAutoWaCard(
                autoOpenWhatsApp = profile.autoOpenWhatsApp,
                onToggleAutoWa = onToggleAutoWa,
                onManualLookup = { showManualSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }
    } else {
        // Styled sky-blue wave layout matching Pemindai_QR_Kehadiran_Modern_94b0a524.png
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
                            text = "Pemindai QR Kehadiran",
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

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // DATANG | PULANG pill toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScanModePillButton(
                            label = "DATANG",
                            icon = Icons.Rounded.Login,
                            selected = scanMode == ScanMode.CHECK_IN,
                            onClick = { onScanModeChange(ScanMode.CHECK_IN) },
                            modifier = Modifier.weight(1f)
                        )
                        ScanModePillButton(
                            label = "PULANG",
                            icon = Icons.Rounded.Logout,
                            selected = scanMode == ScanMode.CHECK_OUT,
                            onClick = { onScanModeChange(ScanMode.CHECK_OUT) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Glowing concentric blue camera emblem
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .clip(CircleShape)
                            .background(Color(0x3363C5FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .clip(CircleShape)
                                .background(Color(0x5547B6FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .shadow(8.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(RoyalBlueBright, RoyalBluePrimary, RoyalBlueDeep)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Izin Kamera Diperlukan",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalBlueDeep,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Aktifkan akses kamera agar guru dapat memindai QR Code kartu murid secara realtime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    GlossyGreenPillButton(
                        text = "Izinkan Kamera",
                        height = 52.dp,
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_camera_button")
                    )

                    OutlinedWhitePillButton(
                        text = "Cari NISN / Pilih Manual",
                        height = 50.dp,
                        onClick = { showManualSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (scanErrorMessage != null) {
                        ErrorBanner(message = scanErrorMessage)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    ScannerAutoWaCard(
                        autoOpenWhatsApp = profile.autoOpenWhatsApp,
                        onToggleAutoWa = onToggleAutoWa,
                        onManualLookup = { showManualSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    AppCreatorFooter()
                }
            }
        }
    }

    // Scan Outcome Sheet
    val outcome = lastScanOutcome
    if (outcome != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissOutcome,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ScanOutcomeSheetContent(
                outcome = outcome,
                schoolName = profile.schoolName,
                onSendWhatsApp = {
                    val msg = WhatsAppHelper.buildMessageForRecord(
                        record = outcome.record,
                        mode = outcome.mode,
                        schoolName = profile.schoolName,
                        teacherName = profile.teacherName
                    )
                    if (WhatsAppHelper.openWhatsApp(context, outcome.student.parentPhone, msg)) {
                        onMarkWaSent(outcome.record.id, outcome.mode)
                    }
                },
                onClose = onDismissOutcome
            )
        }
    }

    // Manual Student Lookup Sheet
    if (showManualSheet) {
        ModalBottomSheet(
            onDismissRequest = { showManualSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ManualLookupSheetContent(
                students = students,
                scanMode = scanMode,
                onPickStudent = { student ->
                    showManualSheet = false
                    onManualStudentPick(student)
                },
                onPickStatus = { student, status ->
                    showManualSheet = false
                    onManualStatusPick(student, status)
                },
                onClose = { showManualSheet = false }
            )
        }
    }
}

@Composable
private fun ScannerAutoWaCard(
    autoOpenWhatsApp: Boolean,
    onToggleAutoWa: (Boolean) -> Unit,
    onManualLookup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0x400045B8),
                spotColor = Color(0x400045B8)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RoyalBluePrimary, RoyalBlueDeep)
                )
            )
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kirim WA Otomatis",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Langsung buka WhatsApp orang tua usai scan",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD2E8FF)
                    )
                }
                Switch(
                    checked = autoOpenWhatsApp,
                    onCheckedChange = onToggleAutoWa,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrightGreenMid,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0x55FFFFFF)
                    ),
                    modifier = Modifier.testTag("auto_wa_switch")
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onManualLookup)
                    .testTag("manual_lookup_button"),
                shape = RoundedCornerShape(999.dp),
                color = Color(0x30FFFFFF),
                border = BorderStroke(1.dp, Color(0x44FFFFFF))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cari Murid / Input NISN Manual",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanModePillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.verticalGradient(listOf(BrightGreenStart, BrightGreenMid, BrightGreenEnd))
    } else {
        Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF6FF)))
    }
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(elevation = if (selected) 5.dp else 1.dp, shape = RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(
                width = 1.2.dp,
                color = if (selected) Color(0x55FFFFFF) else Color(0xFF9AC5F8),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else RoyalBlueDeep,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else RoyalBlueDeep,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun ScanReticleOverlay(
    scanMode: ScanMode,
    modifier: Modifier = Modifier
) {
    val accent = if (scanMode == ScanMode.CHECK_IN) EmeraldDarkPrimary else SkyCyanAccent
    val transition = rememberInfiniteTransition(label = "scan_line")
    val lineFraction by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line_pos"
    )

    Canvas(modifier = modifier) {
        val frameSize = minOf(size.width, size.height) * 0.64f
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f
        val cornerRadius = 26.dp.toPx()

        with(drawContext.canvas.nativeCanvas) {
            val checkPoint = saveLayer(null, null)
            drawRect(color = Color(0x6E04142E))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(frameSize, frameSize),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                blendMode = BlendMode.Clear
            )
            restoreToCount(checkPoint)
        }

        val bracketLen = 36.dp.toPx()
        val stroke = 5.dp.toPx()
        drawLine(accent, Offset(left, top + bracketLen), Offset(left, top), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left, top), Offset(left + bracketLen, top), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left + frameSize - bracketLen, top), Offset(left + frameSize, top), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left + frameSize, top), Offset(left + frameSize, top + bracketLen), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left, top + frameSize - bracketLen), Offset(left, top + frameSize), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left, top + frameSize), Offset(left + bracketLen, top + frameSize), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left + frameSize - bracketLen, top + frameSize), Offset(left + frameSize, top + frameSize), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left + frameSize, top + frameSize - bracketLen), Offset(left + frameSize, top + frameSize), stroke, StrokeCap.Round)

        val y = top + frameSize * lineFraction
        drawLine(
            color = accent.copy(alpha = 0.9f),
            start = Offset(left + 16.dp.toPx(), y),
            end = Offset(left + frameSize - 16.dp.toPx(), y),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun QrCameraPreview(
    torchEnabled: Boolean,
    scanningPaused: Boolean,
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(torchEnabled, cameraRef) {
        cameraRef?.cameraControl?.enableTorch(torchEnabled)
    }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = try {
                    cameraProviderFuture.get()
                } catch (_: Exception) {
                    return@addListener
                }
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imgAnalysis ->
                        imgAnalysis.setAnalyzer(executor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null && !scanningPaused) {
                                val input = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )
                                barcodeScanner.process(input)
                                    .addOnSuccessListener { barcodes ->
                                        val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                        if (value != null) {
                                            previewView.post { onQrDetected(value) }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                try {
                    cameraProvider.unbindAll()
                    cameraRef = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                } catch (_: Exception) {
                    // Camera bind unavailable on emulator without camera hardware
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@Composable
private fun ScanOutcomeSheetContent(
    outcome: ScanOutcome,
    schoolName: String,
    onSendWhatsApp: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    if (outcome.alreadyRecorded) MaterialTheme.colorScheme.tertiaryContainer
                    else Color(0xFFD8EBFF)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (outcome.alreadyRecorded) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (outcome.alreadyRecorded) MaterialTheme.colorScheme.tertiary else RoyalBluePrimary,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = if (outcome.alreadyRecorded) "Sudah Tercatat Sebelumnya" else "Presensi Berhasil Dicatat!",
            style = MaterialTheme.typography.titleLarge,
            color = RoyalBlueDeep,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            text = outcome.student.fullName,
            style = MaterialTheme.typography.headlineSmall,
            color = RoyalBluePrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AttendanceStatusPill(outcome.record.statusEnum())
            Text(
                text = "${outcome.student.className} • NISN ${outcome.student.nisn}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF4FF))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = outcome.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = RoyalBlueDeep
                )
                Text(
                    text = "Wali: ${outcome.student.parentName} (+${outcome.student.parentPhone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = schoolName,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalBluePrimary
                )
            }
        }

        Button(
            onClick = onSendWhatsApp,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WhatsAppGreen,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("sheet_send_wa_button")
        ) {
            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    outcome.record.statusEnum() == AttendanceStatus.SAKIT -> "Kirim Info Sakit via WA"
                    outcome.record.statusEnum() == AttendanceStatus.IZIN -> "Kirim Info Izin via WA"
                    outcome.record.statusEnum() == AttendanceStatus.ALPA -> "Kirim Info TK via WA"
                    outcome.mode == ScanMode.CHECK_OUT -> "Kirim Laporan Pulang via WA"
                    else -> "Kirim Laporan Datang via WA"
                },
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = onClose,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Lanjut Scan Murid Berikutnya")
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ManualLookupSheetContent(
    students: List<Student>,
    scanMode: ScanMode,
    onPickStudent: (Student) -> Unit,
    onPickStatus: (Student, AttendanceStatus) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(students, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) students
        else students.filter {
            it.fullName.lowercase().contains(q) ||
                it.nisn.lowercase().contains(q) ||
                it.className.lowercase().contains(q) ||
                it.qrCodeValue.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Catat ${scanMode.shortLabel} Manual",
                style = MaterialTheme.typography.titleLarge,
                color = RoyalBlueDeep,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup")
            }
        }

        Text(
            text = "Ketuk nama murid untuk catat ${scanMode.shortLabel}, atau pilih Sakit / Izin / TK (langsung kirim WA).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari nama murid, NISN, atau kelas...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("manual_lookup_search_input")
        )

        if (filtered.isEmpty()) {
            ErrorBanner(message = "Tidak ada murid yang cocok. Tambahkan data murid di tab Murid terlebih dahulu.")
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                items(filtered, key = { it.id }) { student ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F7FF)),
                        border = BorderStroke(1.dp, Color(0xFFD6E6FA))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPickStudent(student) }
                                    .padding(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(RoyalBluePrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        student.fullName.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        student.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = RoyalBlueDeep,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${student.className} • NISN ${student.nisn}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = DateTimeHelper.currentTimeHHmm(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = RoyalBluePrimary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickStatusActionButton(
                                    label = "Sakit (S)",
                                    fgColor = StatusSakitFg,
                                    bgColor = StatusSakitBg,
                                    onClick = { onPickStatus(student, AttendanceStatus.SAKIT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_sakit_${student.id}")
                                )
                                QuickStatusActionButton(
                                    label = "Izin (I)",
                                    fgColor = StatusIzinFg,
                                    bgColor = StatusIzinBg,
                                    onClick = { onPickStatus(student, AttendanceStatus.IZIN) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_izin_${student.id}")
                                )
                                QuickStatusActionButton(
                                    label = "TK",
                                    fgColor = StatusAlpaFg,
                                    bgColor = StatusAlpaBg,
                                    onClick = { onPickStatus(student, AttendanceStatus.ALPA) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_tk_${student.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatusActionButton(
    label: String,
    fgColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.3f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
