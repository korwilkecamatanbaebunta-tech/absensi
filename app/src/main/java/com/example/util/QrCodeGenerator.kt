package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Student
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrCodeGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val safeContent = content.ifBlank { "BENTENNA-EMPTY" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val darkColor = Color.parseColor("#0A3B30")
        val lightColor = Color.WHITE
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return bitmap
    }

    fun renderStudentCardBitmap(student: Student, schoolName: String): Bitmap {
        val width = 760
        val height = 1040
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Outer ivory background
        canvas.drawColor(Color.parseColor("#F7F8F5"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardRect = RectF(28f, 28f, width - 28f, height - 28f)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5E0DA")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        // Emerald header band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E6B58") }
        val headerRect = RectF(28f, 28f, width - 28f, 224f)
        canvas.drawRoundRect(headerRect, 40f, 40f, headerPaint)
        canvas.drawRect(28f, 160f, width - 28f, 224f, headerPaint)

        // Gold accent stripe
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D89D24") }
        canvas.drawRect(28f, 224f, width - 28f, 236f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("KARTU PRESENSI QR MURID", width / 2f, 110f, titlePaint)

        val schoolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBEFE5")
            textAlign = Paint.Align.CENTER
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(schoolName.uppercase(), width / 2f, 164f, schoolPaint)

        // QR Code frame
        val qrSize = 440
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 290f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3F5EF")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f),
            28f,
            28f,
            framePaint
        )
        val qrBitmap = generateQrBitmap(student.qrCodeValue, qrSize)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
        qrBitmap.recycle()

        // Student info
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141E1A")
            textAlign = Paint.Align.CENTER
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(student.fullName.take(28), width / 2f, 828f, namePaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E6B58")
            textAlign = Paint.Align.CENTER
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${student.className}  •  NISN: ${student.nisn}", width / 2f, 878f, metaPaint)

        val parentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#52605A")
            textAlign = Paint.Align.CENTER
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("Wali: ${student.parentName}", width / 2f, 924f, parentPaint)

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A8882")
            textAlign = Paint.Align.CENTER
            textSize = 20f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(student.qrCodeValue, width / 2f, 968f, codePaint)

        return bitmap
    }

    fun shareStudentQrCard(context: Context, student: Student, schoolName: String) {
        try {
            val bitmap = renderStudentCardBitmap(student, schoolName)
            val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
            val safeFileName = student.fullName.replace(Regex("[^a-zA-Z0-9]+"), "_").take(32)
            val file = File(dir, "QR_${safeFileName}_${student.nisn}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Kartu Presensi QR $schoolName\nNama: ${student.fullName}\nKelas: ${student.className}\nNISN: ${student.nisn}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Bagikan Kartu QR ${student.fullName}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membuat kartu QR untuk dibagikan.", Toast.LENGTH_SHORT).show()
        }
    }
}
