package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.TranscriptEntity
import com.example.data.model.SpeechLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val labelFa: String
) {
    TXT("txt", "text/plain", "فایل متنی (TXT)"),
    PDF("pdf", "application/pdf", "فایل PDF"),
    DOCX(
        "docx",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "فایل Word (DOCX)"
    )
}

/**
 * Generates real TXT (UTF-8 BOM), PDF (with Vazirmatn RTL rendering),
 * and valid OpenXML DOCX (pure Kotlin ZIP with w:bidi RTL support).
 */
class DocumentExporter(private val context: Context) {

    suspend fun writeToUri(
        transcript: TranscriptEntity,
        format: ExportFormat,
        targetUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: error("امکان باز کردن مسیر ذخیره‌سازی وجود ندارد")
            out.use { stream ->
                writeFormatted(transcript, format, stream)
            }
        }
    }

    suspend fun exportToCacheFile(
        transcript: TranscriptEntity,
        format: ExportFormat
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = sanitizeFileName(transcript.title)
            val file = File(exportDir, "${safeName}_${transcript.id}.${format.extension}")
            FileOutputStream(file).use { stream ->
                writeFormatted(transcript, format, stream)
            }
            file
        }
    }

    fun buildShareIntent(file: File, format: ExportFormat, title: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun suggestFileName(transcript: TranscriptEntity, format: ExportFormat): String {
        return "${sanitizeFileName(transcript.title)}.${format.extension}"
    }

    private fun writeFormatted(
        transcript: TranscriptEntity,
        format: ExportFormat,
        outputStream: OutputStream
    ) {
        when (format) {
            ExportFormat.TXT -> writeTxt(transcript, outputStream)
            ExportFormat.PDF -> writePdf(transcript, outputStream)
            ExportFormat.DOCX -> writeDocx(transcript, outputStream)
        }
    }

    private fun writeTxt(transcript: TranscriptEntity, out: OutputStream) {
        val lang = SpeechLanguage.fromCode(transcript.languageCode)
        val dateStr = formatDate(transcript.createdAt)
        val content = buildString {
            // UTF-8 BOM for proper Persian rendering in Windows Notepad/editors
            append('\uFEFF')
            appendLine(transcript.title)
            appendLine("زبان: ${lang.displayNameFa} | مدل: ${transcript.modelName}")
            appendLine("تاریخ: $dateStr")
            appendLine("────────────────────────────")
            appendLine()
            appendLine(transcript.processedText.ifBlank { transcript.rawText })
        }
        out.write(content.toByteArray(Charsets.UTF_8))
        out.flush()
    }

    private fun writePdf(transcript: TranscriptEntity, out: OutputStream) {
        val pdf = PdfDocument()
        val pageWidth = 595   // A4 points
        val pageHeight = 842
        val margin = 44
        val contentWidth = pageWidth - margin * 2

        val typeface: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn)
            ?: Typeface.DEFAULT
        val lang = SpeechLanguage.fromCode(transcript.languageCode)
        val isRtl = lang == SpeechLanguage.PERSIAN

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0C1329")
            textSize = 18f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F46E5")
            textSize = 11f
            this.typeface = typeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#182447")
            textSize = 13f
            this.typeface = typeface
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.2f
        }

        val fullBody = transcript.processedText.ifBlank { transcript.rawText }
        val alignment = if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL

        val headerHeight = 104
        val firstPageBodyHeight = pageHeight - margin * 2 - headerHeight
        val nextPageBodyHeight = pageHeight - margin * 2 - 20

        val layout = StaticLayout.Builder
            .obtain(fullBody, 0, fullBody.length, bodyPaint, contentWidth)
            .setAlignment(alignment)
            .setLineSpacing(6f, 1.15f)
            .setIncludePad(true)
            .build()

        var lineStart = 0
        var pageNum = 1
        while (lineStart < layout.lineCount || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            var yOffset = margin.toFloat()
            if (pageNum == 1) {
                val titleLayout = StaticLayout.Builder
                    .obtain(transcript.title, 0, transcript.title.length, titlePaint, contentWidth)
                    .setAlignment(alignment)
                    .build()
                canvas.save()
                canvas.translate(margin.toFloat(), yOffset)
                titleLayout.draw(canvas)
                canvas.restore()
                yOffset += titleLayout.height + 8f

                val metaText = "آوا | زبان: ${lang.displayNameFa} | مدل: ${transcript.modelName} | ${formatDate(transcript.createdAt)}"
                val metaLayout = StaticLayout.Builder
                    .obtain(metaText, 0, metaText.length, metaPaint, contentWidth)
                    .setAlignment(alignment)
                    .build()
                canvas.save()
                canvas.translate(margin.toFloat(), yOffset)
                metaLayout.draw(canvas)
                canvas.restore()
                yOffset += metaLayout.height + 10f

                canvas.drawLine(
                    margin.toFloat(),
                    yOffset,
                    (pageWidth - margin).toFloat(),
                    yOffset,
                    dividerPaint
                )
                yOffset += 16f
            }

            val availableHeight = if (pageNum == 1) firstPageBodyHeight else nextPageBodyHeight
            val startTop = if (lineStart < layout.lineCount) layout.getLineTop(lineStart) else 0
            var lineEnd = lineStart
            while (lineEnd < layout.lineCount &&
                layout.getLineBottom(lineEnd) - startTop <= availableHeight
            ) {
                lineEnd++
            }
            if (lineEnd == lineStart && lineStart < layout.lineCount) {
                lineEnd++
            }

            canvas.save()
            canvas.clipRect(margin.toFloat(), yOffset, (pageWidth - margin).toFloat(), (pageHeight - margin).toFloat())
            canvas.translate(margin.toFloat(), yOffset - startTop)
            layout.draw(canvas)
            canvas.restore()

            pdf.finishPage(page)
            lineStart = lineEnd
            pageNum++
            if (lineStart >= layout.lineCount) break
        }

        pdf.writeTo(out)
        pdf.close()
        out.flush()
    }

    private fun writeDocx(transcript: TranscriptEntity, out: OutputStream) {
        val lang = SpeechLanguage.fromCode(transcript.languageCode)
        val isRtl = lang == SpeechLanguage.PERSIAN
        val bodyText = transcript.processedText.ifBlank { transcript.rawText }
        val metaLine = "زبان: ${lang.displayNameFa} | مدل: ${transcript.modelName} | تاریخ: ${formatDate(transcript.createdAt)}"

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val bidiTag = if (isRtl) "<w:bidi/>" else ""
        val rtlRunTag = if (isRtl) "<w:rtl/>" else ""
        val paragraphsXml = buildString {
            append(
                """<w:p>
  <w:pPr>$bidiTag<w:spacing w:after="160"/></w:pPr>
  <w:r><w:rPr><w:b/><w:sz w:val="34"/><w:color w:val="0C1329"/>$rtlRunTag</w:rPr><w:t xml:space="preserve">${escapeXml(transcript.title)}</w:t></w:r>
</w:p>"""
            )
            append(
                """<w:p>
  <w:pPr>$bidiTag<w:spacing w:after="240"/></w:pPr>
  <w:r><w:rPr><w:sz w:val="20"/><w:color w:val="4F46E5"/>$rtlRunTag</w:rPr><w:t xml:space="preserve">${escapeXml(metaLine)}</w:t></w:r>
</w:p>"""
            )
            bodyText.split("\n").forEach { line ->
                append(
                    """<w:p>
  <w:pPr>$bidiTag<w:spacing w:after="140" w:line="320" w:lineRule="auto"/></w:pPr>
  <w:r><w:rPr><w:sz w:val="24"/><w:color w:val="182447"/>$rtlRunTag</w:rPr><w:t xml:space="preserve">${escapeXml(line)}</w:t></w:r>
</w:p>"""
                )
            }
        }

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $paragraphsXml
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(contentTypesXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(relsXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        out.write(buffer.toByteArray())
        out.flush()
    }

    private fun escapeXml(input: String): String =
        input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("""[\\/:*?"<>|]+"""), "_").trim()
        return cleaned.ifBlank { "ava_transcript" }.take(48)
    }

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(timestamp))
    }
}
