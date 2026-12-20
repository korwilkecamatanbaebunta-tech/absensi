package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.findActivity
import com.example.auth.signOutTeacher
import com.example.data.AttendanceRepository
import com.example.data.TeacherProfile
import com.example.data.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.AbsenBentennaTheme
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.viewmodel.AppEvent
import com.example.ui.viewmodel.AttendanceViewModel
import com.example.util.rememberSchoolLogoState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Beranda", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    SCAN("Scan QR", Icons.Rounded.QrCodeScanner, Icons.Outlined.QrCodeScanner, "nav_scan"),
    STUDENTS("Murid", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_students"),
    REPORTS("Laporan", Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbsenBentennaTheme(darkTheme = false) {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var schoolLogoVersion by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            schoolLogoVersion = schoolLogoVersion,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedAppShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "",
                email = user.email ?: "",
                schoolLogoVersion = schoolLogoVersion,
                onSchoolLogoChanged = { schoolLogoVersion++ }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    displayName: String,
    email: String,
    schoolLogoVersion: Int,
    onSchoolLogoChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val logoState = rememberSchoolLogoState(context, schoolLogoVersion)

    val viewModel: AttendanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AttendanceViewModel(
                    repository = AttendanceRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val todayAttendanceState by viewModel.todayAttendanceState.collectAsStateWithLifecycle()
    val dailyAttendanceState by viewModel.dailyAttendanceState.collectAsStateWithLifecycle()
    val monthlyAttendanceState by viewModel.monthlyAttendanceState.collectAsStateWithLifecycle()

    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val lastScanOutcome by viewModel.lastScanOutcome.collectAsStateWithLifecycle()
    val scanErrorMessage by viewModel.scanErrorMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: TeacherProfile(
        userId = currentUserId,
        teacherName = displayName.ifBlank { "Guru SDN 029 Bentenna" },
        teacherEmail = email
    )
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val todayRecords = (todayAttendanceState as? UiState.Success)?.data.orEmpty()
    val dailyRecords = (dailyAttendanceState as? UiState.Success)?.data.orEmpty()
    val monthlyRecords = (monthlyAttendanceState as? UiState.Success)?.data.orEmpty()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppDestination.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var openAddStudentPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is AppEvent.ToastMessage) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    if (showSettings) {
        SettingsScreen(
            profile = profile,
            isSaving = isSaving,
            onBack = { showSettings = false },
            onSave = { updated ->
                viewModel.saveProfile(updated) {
                    showSettings = false
                }
            },
            onCloseApp = {
                context.findActivity()?.finishAndRemoveTask()
            },
            onSignOut = {
                signOutTeacher(credentialManager, scope) {
                    showSettings = false
                }
            }
        )
        return
    }

    if (currentTab != AppDestination.HOME) {
        BackHandler { currentTab = AppDestination.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    ModernBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    Surface(
                        color = Color.White,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRail(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1, softWrap = false) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = if (currentTab == AppDestination.SCAN) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    }

                    when (currentTab) {
                        AppDestination.HOME -> HomeScreen(
                            profile = profile,
                            students = students,
                            todayRecords = todayRecords,
                            scanMode = scanMode,
                            customLogoBitmap = logoState.imageBitmap,
                            hasCustomLogo = logoState.hasCustomLogo,
                            onSchoolLogoChanged = onSchoolLogoChanged,
                            errorMessage = (todayAttendanceState as? UiState.Error)?.message
                                ?: (studentsState as? UiState.Error)?.message,
                            onScanModeChange = viewModel::setScanMode,
                            onOpenScanner = { mode ->
                                viewModel.setScanMode(mode)
                                currentTab = AppDestination.SCAN
                            },
                            onOpenAddStudent = {
                                openAddStudentPrompt = true
                                currentTab = AppDestination.STUDENTS
                            },
                            onOpenSettings = { showSettings = true },
                            onCloseApp = {
                                context.findActivity()?.finishAndRemoveTask()
                            },
                            onMarkWaSent = viewModel::markWhatsAppSent,
                            modifier = contentModifier
                        )

                        AppDestination.SCAN -> ScannerScreen(
                            profile = profile,
                            students = students,
                            scanMode = scanMode,
                            lastScanOutcome = lastScanOutcome,
                            scanErrorMessage = scanErrorMessage,
                            isSaving = isSaving,
                            onScanModeChange = viewModel::setScanMode,
                            onToggleAutoWa = { enabled ->
                                viewModel.saveProfile(profile.copy(autoOpenWhatsApp = enabled))
                            },
                            onQrDetected = viewModel::handleQrPayload,
                            onManualStudentPick = { student ->
                                viewModel.recordAttendanceForStudent(student, scanMode)
                            },
                            onManualStatusPick = { student, status ->
                                viewModel.recordManualAbsenceStatus(student, status)
                            },
                            onDismissOutcome = viewModel::dismissScanOutcome,
                            onClearError = viewModel::clearScanError,
                            onMarkWaSent = viewModel::markWhatsAppSent,
                            modifier = contentModifier
                        )

                        AppDestination.STUDENTS -> StudentsScreen(
                            profile = profile,
                            students = students,
                            errorMessage = (studentsState as? UiState.Error)?.message,
                            isSaving = isSaving,
                            openAddImmediately = openAddStudentPrompt,
                            onAddSheetConsumed = { openAddStudentPrompt = false },
                            onSaveStudent = viewModel::saveStudent,
                            onImportStudents = viewModel::importStudents,
                            onDeleteStudent = viewModel::deleteStudent,
                            modifier = contentModifier
                        )

                        AppDestination.REPORTS -> ReportsScreen(
                            profile = profile,
                            students = students,
                            selectedDateKey = selectedDateKey,
                            dailyRecords = dailyRecords,
                            selectedMonthKey = selectedMonthKey,
                            monthlyRecords = monthlyRecords,
                            errorMessage = (dailyAttendanceState as? UiState.Error)?.message
                                ?: (monthlyAttendanceState as? UiState.Error)?.message,
                            onShiftDate = viewModel::shiftSelectedDate,
                            onShiftMonth = viewModel::shiftSelectedMonth,
                            onSaveManualStatus = viewModel::saveManualAttendance,
                            onDeleteAttendance = { record, studentName, onDone ->
                                viewModel.deleteAttendanceRecord(record.id, studentName, onDone)
                            },
                            onMarkWaSent = viewModel::markWhatsAppSent,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernBottomNavBar(
    currentTab: AppDestination,
    onSelectTab: (AppDestination) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 14.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), ambientColor = Color(0x280045B8), spotColor = Color(0x280045B8)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDestination.entries.forEachIndexed { index, dest ->
                val selected = currentTab == dest
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(Color(0xFFDCEBFF))
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(dest) }
                        .testTag(dest.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = if (selected) RoyalBluePrimary else Color(0xFF476389),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = if (selected) RoyalBluePrimary else RoyalBlueDeep,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.72f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(RoyalBluePrimary)
                        )
                    }
                }
            }
        }
    }
}
