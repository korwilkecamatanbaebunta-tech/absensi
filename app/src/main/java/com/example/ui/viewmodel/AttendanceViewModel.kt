package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AttendanceRecord
import com.example.data.AttendanceRepository
import com.example.data.AttendanceStatus
import com.example.data.DateTimeHelper
import com.example.data.ScanMode
import com.example.data.ScanOutcome
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppEvent {
    data class ToastMessage(val text: String) : AppEvent
    data class ScanCompleted(val outcome: ScanOutcome) : AppEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModel(
    private val repository: AttendanceRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private val _events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<AppEvent> = _events.asSharedFlow()

    private val _scanMode = MutableStateFlow(ScanMode.CHECK_IN)
    val scanMode: StateFlow<ScanMode> = _scanMode.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(DateTimeHelper.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(DateTimeHelper.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _lastScanOutcome = MutableStateFlow<ScanOutcome?>(null)
    val lastScanOutcome: StateFlow<ScanOutcome?> = _lastScanOutcome.asStateFlow()

    private val _scanErrorMessage = MutableStateFlow<String?>(null)
    val scanErrorMessage: StateFlow<String?> = _scanErrorMessage.asStateFlow()

    val profileState: StateFlow<UiState<TeacherProfile>> = repository.observeProfile(currentUserId)
        .map<TeacherProfile?, UiState<TeacherProfile>> { profile ->
            UiState.Success(
                profile ?: TeacherProfile(
                    userId = currentUserId,
                    teacherName = initialDisplayName.ifBlank { "Guru SDN 029 Bentenna" },
                    teacherEmail = initialEmail
                )
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat profil sekolah."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val studentsState: StateFlow<UiState<List<Student>>> = repository.observeStudents(currentUserId)
        .map<List<Student>, UiState<List<Student>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing students", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat data murid."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val todayAttendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        combine(
            repository.observeAttendanceForDate(currentUserId, DateTimeHelper.todayDateKey()),
            studentsState
        ) { records, stuState ->
            val filtered = if (stuState is UiState.Success) {
                val validIds = stuState.data.map { it.id }.toSet()
                records.filter { it.studentId in validIds }
            } else {
                records
            }
            UiState.Success(filtered) as UiState<List<AttendanceRecord>>
        }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing today attendance", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat kehadiran hari ini."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val dailyAttendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        _selectedDateKey.flatMapLatest { dateKey ->
            repository.observeAttendanceForDate(currentUserId, dateKey)
        }
            .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing daily attendance", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat laporan harian."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val monthlyAttendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        _selectedMonthKey.flatMapLatest { monthKey ->
            repository.observeAttendanceForMonth(currentUserId, monthKey)
        }
            .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing monthly attendance", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat laporan bulanan."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile(currentUserId, initialDisplayName, initialEmail)
        }
    }

    fun currentProfile(): TeacherProfile =
        (profileState.value as? UiState.Success)?.data ?: TeacherProfile(
            userId = currentUserId,
            teacherName = "Guru SDN 029 Bentenna"
        )

    fun setScanMode(mode: ScanMode) {
        _scanMode.value = mode
    }

    fun setSelectedDateKey(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftSelectedDate(deltaDays: Int) {
        val nextDate = DateTimeHelper.shiftDateKey(_selectedDateKey.value, deltaDays)
        _selectedDateKey.value = nextDate
        _selectedMonthKey.value = nextDate.take(7)
    }

    fun shiftSelectedMonth(deltaMonths: Int) {
        _selectedMonthKey.value = DateTimeHelper.shiftMonthKey(_selectedMonthKey.value, deltaMonths)
    }

    fun dismissScanOutcome() {
        _lastScanOutcome.value = null
    }

    fun clearScanError() {
        _scanErrorMessage.value = null
    }

    fun handleQrPayload(rawPayload: String) {
        val cleaned = rawPayload.trim()
        if (cleaned.isEmpty()) return

        val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
        if (students.isEmpty()) {
            _scanErrorMessage.value = "Belum ada data murid terdaftar. Tambahkan murid terlebih dahulu di tab Murid."
            return
        }

        val matched = students.firstOrNull { student ->
            student.qrCodeValue.equals(cleaned, ignoreCase = true) ||
                student.nisn.equals(cleaned, ignoreCase = true) ||
                student.id == cleaned ||
                (student.nis.isNotBlank() && student.nis.equals(cleaned, ignoreCase = true))
        }

        if (matched == null) {
            _scanErrorMessage.value = "QR Code \"$cleaned\" tidak cocok dengan data murid mana pun."
            return
        }

        recordAttendanceForStudent(matched, _scanMode.value)
    }

    fun recordAttendanceForStudent(student: Student, mode: ScanMode) {
        if (_isSaving.value) return
        _isSaving.value = true
        _scanErrorMessage.value = null
        viewModelScope.launch {
            val result = repository.recordQrScan(
                student = student,
                mode = mode,
                profile = currentProfile()
            )
            _isSaving.value = false
            result.onSuccess { outcome ->
                _lastScanOutcome.value = outcome
                _events.emit(AppEvent.ScanCompleted(outcome))
            }.onFailure { err ->
                _scanErrorMessage.value = err.message ?: "Gagal menyimpan kehadiran ke cloud."
            }
        }
    }

    fun recordManualAbsenceStatus(student: Student, status: AttendanceStatus) {
        if (_isSaving.value) return
        _isSaving.value = true
        _scanErrorMessage.value = null
        val today = DateTimeHelper.todayDateKey()
        viewModelScope.launch {
            val result = repository.saveManualAttendance(
                student = student,
                dateKey = today,
                status = status,
                notes = ""
            )
            _isSaving.value = false
            result.onSuccess { record ->
                val statusMsg = when (status) {
                    AttendanceStatus.SAKIT -> "Tercatat Sakit (S) hari ini."
                    AttendanceStatus.IZIN -> "Tercatat Izin (I) hari ini."
                    AttendanceStatus.ALPA -> "Tercatat Tanpa Keterangan (TK) hari ini."
                    else -> "Status tercatat: ${status.label}."
                }
                val outcome = ScanOutcome(
                    student = student,
                    record = record,
                    mode = ScanMode.CHECK_IN,
                    alreadyRecorded = false,
                    statusMessage = statusMsg,
                    shouldAutoOpenWhatsApp = true
                )
                _lastScanOutcome.value = outcome
                _events.emit(AppEvent.ScanCompleted(outcome))
            }.onFailure { err ->
                _scanErrorMessage.value = err.message ?: "Gagal menyimpan status ${status.label}."
            }
        }
    }

    fun saveStudent(student: Student, onSuccess: (Student) -> Unit = {}) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            val result = repository.saveStudent(student)
            _isSaving.value = false
            result.onSuccess { saved ->
                _events.emit(AppEvent.ToastMessage("Data ${saved.fullName} berhasil disimpan."))
                onSuccess(saved)
            }.onFailure { err ->
                _events.emit(AppEvent.ToastMessage(err.message ?: "Gagal menyimpan data murid."))
            }
        }
    }

    fun importStudents(students: List<Student>, onDone: () -> Unit = {}) {
        if (_isSaving.value || students.isEmpty()) return
        _isSaving.value = true
        viewModelScope.launch {
            val result = repository.importStudentsBatch(students)
            _isSaving.value = false
            result.onSuccess { summary ->
                _events.emit(
                    AppEvent.ToastMessage(
                        "Impor selesai: ${summary.addedCount} baru, ${summary.updatedCount} diperbarui."
                    )
                )
                onDone()
            }.onFailure { err ->
                _events.emit(
                    AppEvent.ToastMessage(err.message ?: "Gagal mengimpor data murid dari CSV.")
                )
            }
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            val result = repository.deleteStudent(student.id)
            result.onSuccess {
                if (_lastScanOutcome.value?.student?.id == student.id) {
                    _lastScanOutcome.value = null
                }
                _events.emit(
                    AppEvent.ToastMessage("${student.fullName} & riwayat kehadirannya telah dihapus.")
                )
            }.onFailure { err ->
                _events.emit(AppEvent.ToastMessage(err.message ?: "Gagal menghapus data murid."))
            }
        }
    }

    fun deleteAttendanceRecord(
        attendanceId: String,
        studentName: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.deleteAttendanceRecord(attendanceId)
            result.onSuccess {
                if (_lastScanOutcome.value?.record?.id == attendanceId) {
                    _lastScanOutcome.value = null
                }
                _events.emit(
                    AppEvent.ToastMessage("Catatan kehadiran $studentName telah dihapus.")
                )
                onDone()
            }.onFailure { err ->
                _events.emit(AppEvent.ToastMessage(err.message ?: "Gagal menghapus catatan kehadiran."))
            }
        }
    }

    fun saveManualAttendance(
        student: Student,
        dateKey: String,
        status: AttendanceStatus,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.saveManualAttendance(student, dateKey, status, notes)
            result.onSuccess {
                _events.emit(
                    AppEvent.ToastMessage("Status ${student.fullName} diubah ke ${status.label}.")
                )
                onDone()
            }.onFailure { err ->
                _events.emit(AppEvent.ToastMessage(err.message ?: "Gagal memperbarui status."))
            }
        }
    }

    fun markWhatsAppSent(attendanceId: String, mode: ScanMode) {
        viewModelScope.launch {
            repository.markWhatsAppSent(attendanceId, mode)
        }
    }

    fun saveProfile(profile: TeacherProfile, onSaved: () -> Unit = {}) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            val result = repository.updateProfile(profile.copy(userId = currentUserId))
            _isSaving.value = false
            result.onSuccess {
                _events.emit(AppEvent.ToastMessage("Pengaturan sekolah berhasil disimpan."))
                onSaved()
            }.onFailure { err ->
                _events.emit(AppEvent.ToastMessage(err.message ?: "Gagal menyimpan pengaturan."))
            }
        }
    }

    private companion object {
        const val TAG = "AttendanceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
