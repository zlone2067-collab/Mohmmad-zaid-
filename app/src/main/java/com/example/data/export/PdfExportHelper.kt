package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.ExamResultEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.SportAthleteEntity
import com.example.data.local.SportMedalEntity
import com.example.data.local.StudentEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfExportHelper(private val context: Context) {

    private val exportDir: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    private fun writeSinglePagePdf(
        fileName: String,
        fallbackTitle: String,
        fallbackLines: List<String>,
        drawBlock: (Canvas, Paint, Paint, Paint) -> Unit
    ): File {
        val outFile = File(exportDir, fileName)
        val doc = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.rgb(11, 30, 64) // Navy900
                style = Paint.Style.FILL
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 12f
                isAntiAlias = true
            }
            drawBlock(canvas, headerPaint, titlePaint, bodyPaint)
            doc.finishPage(page)
            FileOutputStream(outFile).use { doc.writeTo(it) }
            if (outFile.length() > 0L) return outFile
        } catch (_: Throwable) {
            // Headless JVM/Robolectric builds lack native Skia PDF JNI; write a valid minimal PDF-1.4 document below.
        } finally {
            runCatching { doc.close() }
        }
        writeMinimalPdf14(outFile, fallbackTitle, fallbackLines)
        return outFile
    }

    private fun writeMinimalPdf14(outFile: File, title: String, lines: List<String>) {
        fun esc(s: String): String = s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
        val contentLines = buildString {
            append("BT\n/F1 14 Tf\n50 780 Td\n(${esc(title)}) Tj\n/F1 10 Tf\n")
            lines.forEach { line ->
                append("0 -18 Td\n(${esc(line)}) Tj\n")
            }
            append("ET\n")
        }
        val obj1 = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n"
        val obj2 = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n"
        val obj3 = "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n"
        val obj4 = "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        val obj5 = "5 0 obj\n<< /Length ${contentLines.toByteArray().size} >>\nstream\n$contentLines\nendstream\nendobj\n"

        val header = "%PDF-1.4\n"
        val offsets = mutableListOf<Int>()
        val body = StringBuilder(header)
        listOf(obj1, obj2, obj3, obj4, obj5).forEach { obj ->
            offsets += body.length
            body.append(obj)
        }
        val xrefPos = body.length
        body.append("xref\n0 6\n0000000000 65535 f \n")
        offsets.forEach { off -> body.append(String.format(Locale.US, "%010d 00000 n \n", off)) }
        body.append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        outFile.writeText(body.toString())
    }

    fun generateFeeReceiptPdf(invoice: FeeInvoiceEntity, school: SchoolEntity?): File {
        val safeId = invoice.receiptNumber.ifBlank { invoice.id }.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val lines = listOf(
            "Receipt Number: ${invoice.receiptNumber.ifBlank { "PENDING" }}",
            "Payment Status: ${invoice.status.label}",
            "Student Name: ${invoice.studentName}",
            "Class: ${invoice.className}",
            "Fee Title: ${invoice.title}",
            "Category: ${invoice.category} (${invoice.billingCycle.label})",
            "Total Billed: INR ${invoice.totalAmount.toInt()}",
            "Amount Paid: INR ${invoice.paidAmount.toInt()}",
            "Balance Due: INR ${(invoice.totalAmount - invoice.paidAmount).coerceAtLeast(0.0).toInt()}",
            "Payment Method: ${invoice.paymentMethod?.label ?: "—"}",
            "Collected By: ${invoice.collectedBy.ifBlank { "Online Portal" }}",
            "Timestamp: ${formatDate(invoice.paidAt ?: System.currentTimeMillis())}"
        )
        return writeSinglePagePdf(
            "receipt_$safeId.pdf",
            "${school?.name ?: "EduSphere Pro School"} - Official Fee Receipt",
            lines
        ) { canvas, headerPaint, titlePaint, bodyPaint ->
            canvas.drawRect(0f, 0f, 595f, 115f, headerPaint)
            canvas.drawText(school?.name ?: "EduSphere Pro School", 36f, 45f, titlePaint)
            titlePaint.textSize = 13f
            canvas.drawText("OFFICIAL FEE PAYMENT RECEIPT • School ID: ${school?.schoolCode ?: "—"}", 36f, 72f, titlePaint)
            canvas.drawText("One Platform. Every School. • EduSphere Pro", 36f, 94f, titlePaint)

            var y = 160f
            lines.forEach { line ->
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 28f
            }
            bodyPaint.color = Color.rgb(108, 71, 255)
            canvas.drawText("Verified Digital Receipt • Developed by Mohammad Zaid", 40f, 780f, bodyPaint)
        }
    }

    fun generateStudentIdCardPdf(student: StudentEntity, school: SchoolEntity?): File {
        val safeAdm = student.admissionNo.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val lines = listOf(
            "Student Name: ${student.fullName}",
            "Admission No: ${student.admissionNo}",
            "Class & Section: ${student.className} (Section ${student.section})",
            "Roll Number: #${student.rollNo}",
            "Academic Session: ${student.academicSession}",
            "Guardian: ${student.guardianName} (${student.guardianPhone})",
            "Status: ${student.status}"
        )
        return writeSinglePagePdf(
            "id_card_$safeAdm.pdf",
            "${school?.name ?: "EduSphere Pro School"} - Student ID Card",
            lines
        ) { canvas, headerPaint, titlePaint, bodyPaint ->
            canvas.drawRect(40f, 40f, 555f, 150f, headerPaint)
            canvas.drawText(school?.name ?: "EduSphere Pro School", 60f, 82f, titlePaint)
            titlePaint.textSize = 13f
            canvas.drawText("STUDENT IDENTITY CARD • ${school?.schoolCode ?: ""}", 60f, 112f, titlePaint)

            var y = 195f
            lines.forEach {
                canvas.drawText(it, 60f, y, bodyPaint)
                y += 28f
            }
        }
    }

    fun generateTransferCertificatePdf(student: StudentEntity, school: SchoolEntity?): File {
        val safeAdm = student.admissionNo.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val lines = listOf(
            "Certificate No: ${student.tcNumber.ifBlank { "TC-2026-ISSUED" }}",
            "Student Full Name: ${student.fullName}",
            "Admission Number: ${student.admissionNo}",
            "Last Class Attended: ${student.className}",
            "Academic Session: ${student.academicSession}",
            "Guardian Name: ${student.guardianName}",
            "Previous School: ${student.previousSchool.ifBlank { "N/A" }} (${student.previousPercentage}%)",
            "Date of Issue: ${formatDate(if (student.tcIssuedAt > 0) student.tcIssuedAt else System.currentTimeMillis())}",
            "Conduct & Character: Good",
            "Remarks: Eligible for admission to next higher class."
        )
        return writeSinglePagePdf(
            "transfer_certificate_$safeAdm.pdf",
            "${school?.name ?: "EduSphere School"} - Transfer Certificate",
            lines
        ) { canvas, headerPaint, titlePaint, bodyPaint ->
            canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)
            canvas.drawText("TRANSFER CERTIFICATE", 36f, 48f, titlePaint)
            titlePaint.textSize = 13f
            canvas.drawText("${school?.name ?: "EduSphere School"} (${school?.schoolCode ?: ""})", 36f, 78f, titlePaint)

            var y = 160f
            lines.forEach {
                canvas.drawText(it, 40f, y, bodyPaint)
                y += 30f
            }
            canvas.drawText("Authorized Signatory: ${school?.principalName ?: "Principal"}", 40f, 700f, bodyPaint)
        }
    }

    fun generateMarksheetPdf(student: StudentEntity, results: List<ExamResultEntity>, school: SchoolEntity?): File {
        val safeAdm = student.admissionNo.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val totalObt = results.sumOf { it.marksObtained }
        val totalMax = results.sumOf { it.maxMarks }
        val pct = if (totalMax > 0) (totalObt * 100) / totalMax else 0
        val lines = listOf("Admission No: ${student.admissionNo} | Roll No: ${student.rollNo}") +
            results.map { "${it.examName} - ${it.subject}: ${it.marksObtained}/${it.maxMarks} (Grade ${it.grade})" } +
            listOf("Aggregate Total: $totalObt / $totalMax ($pct%)")
        return writeSinglePagePdf(
            "marksheet_$safeAdm.pdf",
            "${school?.name ?: "EduSphere School"} - Official Marksheet (${student.fullName})",
            lines
        ) { canvas, headerPaint, titlePaint, bodyPaint ->
            canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)
            canvas.drawText("OFFICIAL ACADEMIC MARKSHEET", 36f, 48f, titlePaint)
            titlePaint.textSize = 13f
            canvas.drawText("${school?.name ?: ""} • ${student.fullName} (Class ${student.className})", 36f, 78f, titlePaint)

            var y = 155f
            canvas.drawText("Admission No: ${student.admissionNo}   |   Roll No: ${student.rollNo}", 40f, y, bodyPaint)
            y += 32f
            results.forEach { r ->
                canvas.drawText("${r.examName} • ${r.subject}: ${r.marksObtained}/${r.maxMarks} (Grade ${r.grade})", 40f, y, bodyPaint)
                y += 24f
            }
            y += 16f
            bodyPaint.isFakeBoldText = true
            canvas.drawText("Aggregate Total: $totalObt / $totalMax ($pct%)", 40f, y, bodyPaint)
        }
    }

    fun generateSportsCertificatePdf(athlete: SportAthleteEntity, medal: SportMedalEntity?, school: SchoolEntity?): File {
        val safeName = athlete.athleteName.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val lines = listOf(
            "This certifies that ${athlete.athleteName}",
            "of ${school?.name ?: "EduSphere School"} (${athlete.teamName})",
            "competed in ${athlete.sport.label} (${athlete.ageCategory}, ${athlete.weightCategory}, ${athlete.gender})",
            "and earned: ${medal?.medalType?.label?.uppercase() ?: "PARTICIPATION"} MEDAL",
            "Competition: ${medal?.competitionTitle ?: "School Sports Championship"}",
            "Coach: ${athlete.coachName}"
        )
        return writeSinglePagePdf(
            "sports_cert_$safeName.pdf",
            "${school?.name ?: "EduSphere Sports"} - Athletic Achievement Certificate",
            lines
        ) { canvas, headerPaint, titlePaint, bodyPaint ->
            canvas.drawRect(0f, 0f, 595f, 120f, headerPaint)
            canvas.drawText("ATHLETIC ACHIEVEMENT CERTIFICATE", 36f, 50f, titlePaint)
            titlePaint.textSize = 13f
            canvas.drawText("${school?.name ?: "EduSphere Sports"} • ${athlete.sport.label}", 36f, 82f, titlePaint)

            var y = 175f
            lines.forEach {
                canvas.drawText(it, 40f, y, bodyPaint)
                y += 32f
            }
        }
    }

    fun exportSchoolReportCsv(
        school: SchoolEntity?,
        students: List<StudentEntity>,
        invoices: List<FeeInvoiceEntity>,
        results: List<ExamResultEntity>
    ): File {
        val code = school?.schoolCode ?: "PLATFORM"
        val outFile = File(exportDir, "edusphere_report_${code}_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("EduSphere Pro Report,${school?.name ?: "Platform"},$code")
        sb.appendLine()
        sb.appendLine("STUDENTS")
        sb.appendLine("AdmissionNo,Name,Class,Roll,Guardian,Phone,Status")
        students.forEach {
            sb.appendLine("\"${it.admissionNo}\",\"${it.fullName}\",\"${it.className}\",${it.rollNo},\"${it.guardianName}\",\"${it.guardianPhone}\",\"${it.status}\"")
        }
        sb.appendLine()
        sb.appendLine("FEES & RECEIPTS")
        sb.appendLine("Student,Class,Title,Total,Paid,Status,ReceiptNo")
        invoices.forEach {
            sb.appendLine("\"${it.studentName}\",\"${it.className}\",\"${it.title}\",${it.totalAmount},${it.paidAmount},\"${it.status.label}\",\"${it.receiptNumber}\"")
        }
        sb.appendLine()
        sb.appendLine("EXAMS")
        sb.appendLine("Exam,Student,Subject,Obtained,Max,Grade")
        results.forEach {
            sb.appendLine("\"${it.examName}\",\"${it.studentName}\",\"${it.subject}\",${it.marksObtained},${it.maxMarks},\"${it.grade}\"")
        }
        outFile.writeText(sb.toString())
        return outFile
    }

    fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun formatDate(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy hh:mm a", Locale.getDefault()).format(Date(millis))
}
