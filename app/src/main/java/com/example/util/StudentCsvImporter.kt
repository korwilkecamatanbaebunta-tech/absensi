package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.AttendanceRepository
import com.example.data.DateTimeHelper
import com.example.data.Student
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

data class CsvImportRowError(
    val lineNumber: Int,
    val reason: String
)

data class CsvImportPreview(
    val validStudents: List<Student>,
    val newCount: Int,
    val updateCount: Int,
    val errors: List<CsvImportRowError>
)

data class CsvImportResult(
    val addedCount: Int,
    val updatedCount: Int,
    val failedCount: Int
)

object StudentCsvImporter {

    private const val TEMPLATE_HEADER =
        "nama_lengkap,nisn,nis,jenis_kelamin,kelas,nama_ortu,no_wa_ortu"

    fun buildTemplateCsvContent(): String {
        return buildString {
            append('\uFEFF') // UTF-8 BOM for Microsoft Excel compatibility
            appendLine(TEMPLATE_HEADER)
            appendLine("Contoh Andi Pratama,0123456789,1001,L,Kelas 4,Bapak Rahman,081234567890")
            appendLine("Contoh Siti Aisyah,0123456790,1002,P,Kelas 4,Ibu Nuraini,085298765432")
        }
    }

    fun shareTemplateCsv(context: Context) {
        try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "Template_Impor_Murid_SDN029.csv")
            file.writeText(buildTemplateCsvContent(), Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Template CSV Impor Data Murid UPT SD Negeri 029 Bentenna. Hapus baris contoh lalu isi data murid asli."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Simpan / Bagikan Template CSV").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal menyiapkan template CSV.", Toast.LENGTH_SHORT).show()
        }
    }

    fun parseFromUri(
        context: Context,
        uri: Uri,
        existingStudents: List<Student>,
        userId: String
    ): Result<CsvImportPreview> {
        return try {
            val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: return Result.failure(IllegalArgumentException("Tidak dapat membaca file yang dipilih."))
            Result.success(parseCsvText(rawText, existingStudents, userId))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("File CSV tidak dapat dibaca: ${e.localizedMessage}"))
        }
    }

    fun parseCsvText(
        rawText: String,
        existingStudents: List<Student>,
        userId: String
    ): CsvImportPreview {
        val cleanedText = rawText.removePrefix("\uFEFF")
        val nonEmptyLines = cleanedText
            .lineSequence()
            .map { it.trimEnd('\r') }
            .withIndex()
            .filter { it.value.isNotBlank() }
            .toList()

        if (nonEmptyLines.isEmpty()) {
            return CsvImportPreview(
                validStudents = emptyList(),
                newCount = 0,
                updateCount = 0,
                errors = listOf(CsvImportRowError(1, "File CSV kosong."))
            )
        }

        // Auto-detect delimiter (Indonesian Excel frequently exports ';')
        val firstLine = nonEmptyLines.first().value
        val delimiter = if (firstLine.count { it == ';' } > firstLine.count { it == ',' }) ';' else ','

        val headerTokens = splitCsvLine(firstLine, delimiter).map { normalizeHeader(it) }
        val hasHeader = headerTokens.any {
            it.contains("nama") || it.contains("nisn") || it.contains("kelas") || it.contains("wa")
        }

        val colIndex = if (hasHeader) buildColumnIndex(headerTokens) else defaultColumnIndex()
        val dataLines = if (hasHeader) nonEmptyLines.drop(1) else nonEmptyLines

        val existingByNisn = existingStudents.associateBy { it.nisn.trim().lowercase() }
        val seenNisnInFile = mutableSetOf<String>()
        val validList = mutableListOf<Student>()
        val errors = mutableListOf<CsvImportRowError>()
        var newCount = 0
        var updateCount = 0

        for ((rawIdx, line) in dataLines) {
            val lineNumber = rawIdx + 1
            val cols = splitCsvLine(line, delimiter)

            val fullName = cols.getOrNull(colIndex.fullName)?.trim().orEmpty().take(100)
            val nisn = cols.getOrNull(colIndex.nisn)?.trim().orEmpty()
                .removePrefix("'")
                .replace(Regex("\\s+"), "")
                .take(30)
            val nis = colIndex.nis?.let { cols.getOrNull(it)?.trim()?.removePrefix("'") }
                .orEmpty().take(30)
            val rawGender = colIndex.gender?.let { cols.getOrNull(it)?.trim() }.orEmpty()
            val rawClass = cols.getOrNull(colIndex.className)?.trim().orEmpty()
            val parentName = cols.getOrNull(colIndex.parentName)?.trim().orEmpty().take(100)
            val rawPhone = cols.getOrNull(colIndex.parentPhone)?.trim().orEmpty().removePrefix("'")
            val phone = AttendanceRepository.normalizePhoneDigits(rawPhone)

            val gender = normalizeGender(rawGender)
            val className = normalizeClassName(rawClass)

            when {
                fullName.isBlank() -> {
                    errors.add(CsvImportRowError(lineNumber, "Nama lengkap kosong"))
                    continue
                }
                nisn.isBlank() -> {
                    errors.add(CsvImportRowError(lineNumber, "$fullName: NISN kosong"))
                    continue
                }
                parentName.isBlank() -> {
                    errors.add(CsvImportRowError(lineNumber, "$fullName: Nama orang tua/wali kosong"))
                    continue
                }
                phone.length !in 8..20 -> {
                    errors.add(CsvImportRowError(lineNumber, "$fullName: Nomor WA tidak valid"))
                    continue
                }
                !seenNisnInFile.add(nisn.lowercase()) -> {
                    errors.add(CsvImportRowError(lineNumber, "$fullName: NISN $nisn ganda di dalam file"))
                    continue
                }
            }

            val existing = existingByNisn[nisn.lowercase()]
            if (existing != null) updateCount++ else newCount++

            validList.add(
                Student(
                    id = existing?.id ?: "",
                    userId = userId,
                    fullName = fullName,
                    nisn = nisn,
                    nis = nis.ifBlank { existing?.nis ?: "" },
                    gender = gender,
                    className = className,
                    parentName = parentName,
                    parentPhone = phone,
                    qrCodeValue = existing?.qrCodeValue?.ifBlank {
                        "BENTENNA-${DateTimeHelper.sanitizeIdPart(nisn)}"
                    } ?: "BENTENNA-${DateTimeHelper.sanitizeIdPart(nisn)}",
                    active = true
                )
            )
        }

        return CsvImportPreview(
            validStudents = validList,
            newCount = newCount,
            updateCount = updateCount,
            errors = errors
        )
    }

    private data class ColumnIndex(
        val fullName: Int,
        val nisn: Int,
        val nis: Int?,
        val gender: Int?,
        val className: Int,
        val parentName: Int,
        val parentPhone: Int
    )

    private fun defaultColumnIndex() = ColumnIndex(
        fullName = 0,
        nisn = 1,
        nis = 2,
        gender = 3,
        className = 4,
        parentName = 5,
        parentPhone = 6
    )

    private fun buildColumnIndex(headers: List<String>): ColumnIndex {
        fun findExactOrContains(
            keys: Array<out String>,
            exclude: (String) -> Boolean = { false },
            fallback: Int? = null
        ): Int? {
            val exact = headers.indexOfFirst { h -> !exclude(h) && keys.any { k -> h == k } }
            if (exact >= 0) return exact
            val partial = headers.indexOfFirst { h -> !exclude(h) && keys.any { k -> h.contains(k) } }
            return if (partial >= 0) partial else fallback
        }
        return ColumnIndex(
            fullName = findExactOrContains(
                arrayOf("nama_lengkap", "nama_murid", "nama_siswa", "nama"),
                exclude = { it.contains("ortu") || it.contains("wali") || it.contains("orang") },
                fallback = 0
            ) ?: 0,
            nisn = findExactOrContains(arrayOf("nisn"), fallback = 1) ?: 1,
            nis = findExactOrContains(
                arrayOf("nis_lokal", "nis_sekolah", "nis"),
                exclude = { it.contains("nisn") },
                fallback = null
            ),
            gender = findExactOrContains(arrayOf("jenis_kelamin", "jk", "gender", "kelamin"), fallback = null),
            className = findExactOrContains(arrayOf("kelas", "rombel", "class"), fallback = 4) ?: 4,
            parentName = findExactOrContains(
                arrayOf("nama_ortu", "nama_wali", "orang_tua", "ortu", "wali"),
                fallback = 5
            ) ?: 5,
            parentPhone = findExactOrContains(
                arrayOf("no_wa_ortu", "no_wa", "wa_ortu", "whatsapp", "nomor_wa", "no_hp", "hp", "telepon", "telp", "phone"),
                fallback = 6
            ) ?: 6
        )
    }

    private fun normalizeHeader(raw: String): String =
        raw.trim().lowercase().replace(Regex("[\\s\\-/]+"), "_")

    private fun normalizeGender(raw: String): String {
        val g = raw.trim().uppercase()
        return when {
            g.startsWith("P") || g == "W" || g == "FEMALE" -> "P"
            else -> "L"
        }
    }

    private fun normalizeClassName(raw: String): String {
        val c = raw.trim()
        if (c.isBlank()) return "Kelas 1"
        if (c.matches(Regex("^[1-6][A-Za-z]?$"))) return "Kelas ${c.uppercase()}"
        return c.take(30)
    }

    internal fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out.add(cur.toString())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString())
        return out
    }
}
