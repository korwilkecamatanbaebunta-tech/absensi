package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AttendanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "Guru harus masuk dengan akun Google sebelum mengakses data."
        }
        return uid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun studentsCol(uid: String) = userDocRef(uid).collection("students")
    private fun attendanceCol(uid: String) = userDocRef(uid).collection("attendance")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<TeacherProfile?> = flow {
        require(userId.isNotBlank()) { "UID tidak boleh kosong." }
        val path = "users/$userId"
        emitAll(
            userDocRef(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            TeacherProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeStudents(userId: String): Flow<List<Student>> = flow {
        require(userId.isNotBlank()) { "UID tidak boleh kosong." }
        val path = "users/$userId/students"
        emitAll(
            studentsCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Student::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.className }, { it.fullName.lowercase() }))
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeAttendanceForDate(userId: String, dateKey: String): Flow<List<AttendanceRecord>> = flow {
        require(userId.isNotBlank()) { "UID tidak boleh kosong." }
        val path = "users/$userId/attendance"
        emitAll(
            attendanceCol(userId)
                .whereEqualTo("dateKey", dateKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending {
                        maxOf(it.checkOutTime, it.checkInTime)
                    }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeAttendanceForMonth(userId: String, monthKey: String): Flow<List<AttendanceRecord>> = flow {
        require(userId.isNotBlank()) { "UID tidak boleh kosong." }
        val path = "users/$userId/attendance"
        emitAll(
            attendanceCol(userId)
                .whereEqualTo("monthKey", monthKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun ensureDefaultProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Akun aktif berubah." }
            val ref = userDocRef(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().take(100).ifBlank { "Guru SDN 029 Bentenna" }
                val payload = mapOf(
                    "userId" to uid,
                    "teacherName" to safeName,
                    "teacherEmail" to email.trim().take(150),
                    "schoolName" to TeacherProfile.DEFAULT_SCHOOL_NAME,
                    "principalName" to "",
                    "principalNip" to "",
                    "teacherNip" to "",
                    "schoolCity" to TeacherProfile.DEFAULT_SCHOOL_CITY,
                    "semester" to TeacherProfile.DEFAULT_SEMESTER,
                    "academicYear" to TeacherProfile.DEFAULT_ACADEMIC_YEAR,
                    "homeroomClass" to "Semua Kelas",
                    "arrivalCutoff" to "07:30",
                    "departureStart" to "12:00",
                    "autoOpenWhatsApp" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(profile: TeacherProfile): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Akun aktif tidak sesuai." }
            val cleanName = profile.teacherName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Nama guru wajib diisi." }
            val cleanSchool = profile.schoolName.trim().take(120)
            require(cleanSchool.isNotEmpty()) { "Nama sekolah wajib diisi." }
            require(DateTimeHelper.isValidHHmm(profile.arrivalCutoff)) {
                "Format batas jam datang harus HH:mm (contoh 07:30)."
            }
            require(DateTimeHelper.isValidHHmm(profile.departureStart)) {
                "Format jam mulai pulang harus HH:mm (contoh 12:00)."
            }

            val ref = userDocRef(uid)
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "teacherName" to cleanName,
                        "teacherEmail" to profile.teacherEmail.trim().take(150),
                        "schoolName" to cleanSchool,
                        "principalName" to profile.principalName.trim().take(100),
                        "principalNip" to profile.principalNip.trim().take(40),
                        "teacherNip" to profile.teacherNip.trim().take(40),
                        "schoolCity" to profile.schoolCity.trim().ifBlank { TeacherProfile.DEFAULT_SCHOOL_CITY }.take(60),
                        "semester" to profile.semester.trim().uppercase().ifBlank { TeacherProfile.DEFAULT_SEMESTER }.take(20),
                        "academicYear" to profile.academicYear.trim().ifBlank { TeacherProfile.DEFAULT_ACADEMIC_YEAR }.take(20),
                        "homeroomClass" to profile.homeroomClass.trim().take(30),
                        "arrivalCutoff" to profile.arrivalCutoff,
                        "departureStart" to profile.departureStart,
                        "autoOpenWhatsApp" to profile.autoOpenWhatsApp,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "teacherName" to cleanName,
                        "teacherEmail" to profile.teacherEmail.trim().take(150),
                        "schoolName" to cleanSchool,
                        "principalName" to profile.principalName.trim().take(100),
                        "principalNip" to profile.principalNip.trim().take(40),
                        "teacherNip" to profile.teacherNip.trim().take(40),
                        "schoolCity" to profile.schoolCity.trim().ifBlank { TeacherProfile.DEFAULT_SCHOOL_CITY }.take(60),
                        "semester" to profile.semester.trim().uppercase().ifBlank { TeacherProfile.DEFAULT_SEMESTER }.take(20),
                        "academicYear" to profile.academicYear.trim().ifBlank { TeacherProfile.DEFAULT_ACADEMIC_YEAR }.take(20),
                        "homeroomClass" to profile.homeroomClass.trim().take(30),
                        "arrivalCutoff" to profile.arrivalCutoff,
                        "departureStart" to profile.departureStart,
                        "autoOpenWhatsApp" to profile.autoOpenWhatsApp,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudent(student: Student): Result<Student> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val fullName = student.fullName.trim().take(100)
            val nisn = student.nisn.trim().take(30)
            val nis = student.nis.trim().take(30)
            val gender = if (student.gender == "P") "P" else "L"
            val className = student.className.trim().take(30)
            val parentName = student.parentName.trim().take(100)
            val phone = normalizePhoneDigits(student.parentPhone)

            require(fullName.isNotEmpty()) { "Nama lengkap murid wajib diisi." }
            require(nisn.isNotEmpty()) { "NISN wajib diisi." }
            require(className.isNotEmpty()) { "Kelas wajib dipilih." }
            require(parentName.isNotEmpty()) { "Nama orang tua/wali wajib diisi." }
            require(phone.length in 8..20) { "Nomor WhatsApp orang tua tidak valid (min. 8 digit)." }

            val col = studentsCol(uid)
            val docRef = if (student.id.isBlank()) col.document() else col.document(student.id)
            docPath = docRef.path
            val qrValue = student.qrCodeValue.trim().take(120).ifBlank {
                "BENTENNA-${DateTimeHelper.sanitizeIdPart(nisn)}"
            }

            if (student.id.isBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to fullName,
                    "nisn" to nisn,
                    "nis" to nis,
                    "gender" to gender,
                    "className" to className,
                    "parentName" to parentName,
                    "parentPhone" to phone,
                    "qrCodeValue" to qrValue,
                    "active" to student.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to fullName,
                        "nisn" to nisn,
                        "nis" to nis,
                        "gender" to gender,
                        "className" to className,
                        "parentName" to parentName,
                        "parentPhone" to phone,
                        "qrCodeValue" to qrValue,
                        "active" to student.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                student.copy(
                    id = docRef.id,
                    userId = uid,
                    fullName = fullName,
                    nisn = nisn,
                    nis = nis,
                    gender = gender,
                    className = className,
                    parentName = parentName,
                    parentPhone = phone,
                    qrCodeValue = qrValue
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importStudentsBatch(
        students: List<Student>
    ): Result<com.example.util.CsvImportResult> {
        val basePath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            var added = 0
            var updated = 0
            val col = studentsCol(uid)

            // Commit in chunks of 400 to stay safely below Firestore's 500-op batch limit
            students.chunked(400).forEach { chunk ->
                val batch = db.batch()
                for (student in chunk) {
                    val fullName = student.fullName.trim().take(100)
                    val nisn = student.nisn.trim().take(30)
                    val nis = student.nis.trim().take(30)
                    val gender = if (student.gender == "P") "P" else "L"
                    val className = student.className.trim().take(30)
                    val parentName = student.parentName.trim().take(100)
                    val phone = normalizePhoneDigits(student.parentPhone)
                    if (fullName.isEmpty() || nisn.isEmpty() || parentName.isEmpty() || phone.length !in 8..20) {
                        continue
                    }
                    val qrValue = student.qrCodeValue.trim().take(120).ifBlank {
                        "BENTENNA-${DateTimeHelper.sanitizeIdPart(nisn)}"
                    }
                    if (student.id.isBlank()) {
                        val docRef = col.document()
                        batch.set(
                            docRef,
                            mapOf(
                                "userId" to uid,
                                "fullName" to fullName,
                                "nisn" to nisn,
                                "nis" to nis,
                                "gender" to gender,
                                "className" to className,
                                "parentName" to parentName,
                                "parentPhone" to phone,
                                "qrCodeValue" to qrValue,
                                "active" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        added++
                    } else {
                        val docRef = col.document(student.id)
                        batch.update(
                            docRef,
                            mapOf(
                                "fullName" to fullName,
                                "nisn" to nisn,
                                "nis" to nis,
                                "gender" to gender,
                                "className" to className,
                                "parentName" to parentName,
                                "parentPhone" to phone,
                                "qrCodeValue" to qrValue,
                                "active" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        updated++
                    }
                }
                batch.commit().await()
            }
            Result.success(
                com.example.util.CsvImportResult(
                    addedCount = added,
                    updatedCount = updated,
                    failedCount = (students.size - added - updated).coerceAtLeast(0)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            require(studentId.isNotBlank()) { "ID murid tidak valid." }
            val studentRef = studentsCol(uid).document(studentId)
            docPath = studentRef.path

            // Delete all attendance records belonging to this student so realtime feed & reports stay clean
            val attendanceSnap = attendanceCol(uid)
                .whereEqualTo("studentId", studentId)
                .get()
                .await()

            val refsToDelete = attendanceSnap.documents.map { it.reference } + studentRef
            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAttendanceRecord(attendanceId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance/$attendanceId"
        return try {
            val uid = requireUserId()
            require(attendanceId.isNotBlank()) { "ID presensi tidak valid." }
            val ref = attendanceCol(uid).document(attendanceId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordQrScan(
        student: Student,
        mode: ScanMode,
        profile: TeacherProfile,
        dateKey: String = DateTimeHelper.todayDateKey(),
        timeHHmmss: String = DateTimeHelper.currentTimeHHmmss()
    ): Result<ScanOutcome> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            val safeStudentId = DateTimeHelper.sanitizeIdPart(student.id)
            val attendanceId = "${dateKey}_$safeStudentId"
            val docRef = attendanceCol(uid).document(attendanceId)
            docPath = docRef.path
            val monthKey = dateKey.take(7)

            val snap = docRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(
                    AttendanceRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null

            when (mode) {
                ScanMode.CHECK_IN -> {
                    if (existing != null && existing.hasCheckIn()) {
                        return Result.success(
                            ScanOutcome(
                                student = student,
                                record = existing,
                                mode = mode,
                                alreadyRecorded = true,
                                statusMessage = "${student.fullName} sudah tercatat datang pukul ${DateTimeHelper.formatShortTime(existing.checkInTime)}.",
                                shouldAutoOpenWhatsApp = false
                            )
                        )
                    }
                    val status = if (DateTimeHelper.isLate(timeHHmmss, profile.arrivalCutoff)) {
                        AttendanceStatus.TERLAMBAT
                    } else {
                        AttendanceStatus.HADIR
                    }
                    val record: AttendanceRecord
                    if (existing == null) {
                        val payload = mapOf(
                            "userId" to uid,
                            "studentId" to student.id,
                            "studentName" to student.fullName.take(100),
                            "nisn" to student.nisn.take(30),
                            "className" to student.className.take(30),
                            "parentName" to student.parentName.take(100),
                            "parentPhone" to student.parentPhone.take(20),
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "status" to status.name,
                            "checkInTime" to timeHHmmss,
                            "checkOutTime" to "",
                            "waCheckInSent" to false,
                            "waCheckOutSent" to false,
                            "notes" to "",
                            "recordedMethod" to RecordedMethod.QR.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(payload).await()
                        record = AttendanceRecord(
                            id = attendanceId,
                            userId = uid,
                            studentId = student.id,
                            studentName = student.fullName,
                            nisn = student.nisn,
                            className = student.className,
                            parentName = student.parentName,
                            parentPhone = student.parentPhone,
                            dateKey = dateKey,
                            monthKey = monthKey,
                            status = status.name,
                            checkInTime = timeHHmmss,
                            checkOutTime = "",
                            waCheckInSent = false,
                            waCheckOutSent = false,
                            notes = "",
                            recordedMethod = RecordedMethod.QR.name
                        )
                    } else {
                        docRef.update(
                            mapOf(
                                "studentName" to student.fullName.take(100),
                                "nisn" to student.nisn.take(30),
                                "className" to student.className.take(30),
                                "parentName" to student.parentName.take(100),
                                "parentPhone" to student.parentPhone.take(20),
                                "status" to status.name,
                                "checkInTime" to timeHHmmss,
                                "recordedMethod" to RecordedMethod.QR.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        record = existing.copy(
                            status = status.name,
                            checkInTime = timeHHmmss,
                            recordedMethod = RecordedMethod.QR.name
                        )
                    }
                    val statusText = if (status == AttendanceStatus.TERLAMBAT) "Terlambat" else "Hadir tepat waktu"
                    Result.success(
                        ScanOutcome(
                            student = student,
                            record = record,
                            mode = mode,
                            alreadyRecorded = false,
                            statusMessage = "$statusText pukul ${DateTimeHelper.formatShortTime(timeHHmmss)}.",
                            shouldAutoOpenWhatsApp = profile.autoOpenWhatsApp
                        )
                    )
                }

                ScanMode.CHECK_OUT -> {
                    if (existing != null && existing.hasCheckOut()) {
                        return Result.success(
                            ScanOutcome(
                                student = student,
                                record = existing,
                                mode = mode,
                                alreadyRecorded = true,
                                statusMessage = "${student.fullName} sudah tercatat pulang pukul ${DateTimeHelper.formatShortTime(existing.checkOutTime)}.",
                                shouldAutoOpenWhatsApp = false
                            )
                        )
                    }
                    val record: AttendanceRecord
                    if (existing == null) {
                        val payload = mapOf(
                            "userId" to uid,
                            "studentId" to student.id,
                            "studentName" to student.fullName.take(100),
                            "nisn" to student.nisn.take(30),
                            "className" to student.className.take(30),
                            "parentName" to student.parentName.take(100),
                            "parentPhone" to student.parentPhone.take(20),
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "status" to AttendanceStatus.HADIR.name,
                            "checkInTime" to "",
                            "checkOutTime" to timeHHmmss,
                            "waCheckInSent" to false,
                            "waCheckOutSent" to false,
                            "notes" to "Pulang tanpa catatan datang",
                            "recordedMethod" to RecordedMethod.QR.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(payload).await()
                        record = AttendanceRecord(
                            id = attendanceId,
                            userId = uid,
                            studentId = student.id,
                            studentName = student.fullName,
                            nisn = student.nisn,
                            className = student.className,
                            parentName = student.parentName,
                            parentPhone = student.parentPhone,
                            dateKey = dateKey,
                            monthKey = monthKey,
                            status = AttendanceStatus.HADIR.name,
                            checkInTime = "",
                            checkOutTime = timeHHmmss,
                            waCheckInSent = false,
                            waCheckOutSent = false,
                            notes = "Pulang tanpa catatan datang",
                            recordedMethod = RecordedMethod.QR.name
                        )
                    } else {
                        docRef.update(
                            mapOf(
                                "studentName" to student.fullName.take(100),
                                "nisn" to student.nisn.take(30),
                                "className" to student.className.take(30),
                                "parentName" to student.parentName.take(100),
                                "parentPhone" to student.parentPhone.take(20),
                                "checkOutTime" to timeHHmmss,
                                "recordedMethod" to RecordedMethod.QR.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        record = existing.copy(
                            checkOutTime = timeHHmmss,
                            recordedMethod = RecordedMethod.QR.name
                        )
                    }
                    Result.success(
                        ScanOutcome(
                            student = student,
                            record = record,
                            mode = mode,
                            alreadyRecorded = false,
                            statusMessage = "Tercatat pulang pukul ${DateTimeHelper.formatShortTime(timeHHmmss)}.",
                            shouldAutoOpenWhatsApp = profile.autoOpenWhatsApp
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveManualAttendance(
        student: Student,
        dateKey: String,
        status: AttendanceStatus,
        notes: String
    ): Result<AttendanceRecord> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            val safeStudentId = DateTimeHelper.sanitizeIdPart(student.id)
            val attendanceId = "${dateKey}_$safeStudentId"
            val docRef = attendanceCol(uid).document(attendanceId)
            docPath = docRef.path
            val monthKey = dateKey.take(7)
            val cleanNotes = notes.trim().take(300)

            val snap = docRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(
                    AttendanceRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null

            val checkIn = if (status == AttendanceStatus.HADIR || status == AttendanceStatus.TERLAMBAT) {
                existing?.checkInTime?.ifBlank { DateTimeHelper.currentTimeHHmmss() }
                    ?: DateTimeHelper.currentTimeHHmmss()
            } else ""
            val checkOut = if (status == AttendanceStatus.HADIR || status == AttendanceStatus.TERLAMBAT) {
                existing?.checkOutTime ?: ""
            } else ""

            val resultRecord = if (existing == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentId" to student.id,
                        "studentName" to student.fullName.take(100),
                        "nisn" to student.nisn.take(30),
                        "className" to student.className.take(30),
                        "parentName" to student.parentName.take(100),
                        "parentPhone" to student.parentPhone.take(20),
                        "dateKey" to dateKey,
                        "monthKey" to monthKey,
                        "status" to status.name,
                        "checkInTime" to checkIn,
                        "checkOutTime" to checkOut,
                        "waCheckInSent" to false,
                        "waCheckOutSent" to false,
                        "notes" to cleanNotes,
                        "recordedMethod" to RecordedMethod.MANUAL.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                AttendanceRecord(
                    id = attendanceId,
                    userId = uid,
                    studentId = student.id,
                    studentName = student.fullName,
                    nisn = student.nisn,
                    className = student.className,
                    parentName = student.parentName,
                    parentPhone = student.parentPhone,
                    dateKey = dateKey,
                    monthKey = monthKey,
                    status = status.name,
                    checkInTime = checkIn,
                    checkOutTime = checkOut,
                    waCheckInSent = false,
                    waCheckOutSent = false,
                    notes = cleanNotes,
                    recordedMethod = RecordedMethod.MANUAL.name
                )
            } else {
                docRef.update(
                    mapOf(
                        "studentName" to student.fullName.take(100),
                        "nisn" to student.nisn.take(30),
                        "className" to student.className.take(30),
                        "parentName" to student.parentName.take(100),
                        "parentPhone" to student.parentPhone.take(20),
                        "status" to status.name,
                        "checkInTime" to checkIn,
                        "checkOutTime" to checkOut,
                        "notes" to cleanNotes,
                        "recordedMethod" to RecordedMethod.MANUAL.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                existing.copy(
                    status = status.name,
                    checkInTime = checkIn,
                    checkOutTime = checkOut,
                    notes = cleanNotes,
                    recordedMethod = RecordedMethod.MANUAL.name
                )
            }
            Result.success(resultRecord)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markWhatsAppSent(attendanceId: String, mode: ScanMode): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance/$attendanceId"
        return try {
            val uid = requireUserId()
            require(attendanceId.isNotBlank()) { "ID absensi tidak valid." }
            val ref = attendanceCol(uid).document(attendanceId)
            docPath = ref.path
            val field = if (mode == ScanMode.CHECK_IN) "waCheckInSent" else "waCheckOutSent"
            ref.update(
                mapOf(
                    field to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun normalizePhoneDigits(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.startsWith("62") -> digits
                digits.startsWith("0") -> "62" + digits.drop(1)
                digits.startsWith("8") -> "62$digits"
                else -> digits
            }.take(20)
        }
    }
}
