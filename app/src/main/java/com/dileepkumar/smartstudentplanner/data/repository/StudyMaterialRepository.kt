package com.dileepkumar.smartstudentplanner.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.dileepkumar.smartstudentplanner.data.dao.StudyMaterialDao
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipFile

class StudyMaterialRepository(
    private val studyMaterialDao: StudyMaterialDao
) {

    fun getMaterialsFlow(studentId: String): Flow<List<StudyMaterialEntity>> {
        return studyMaterialDao.getMaterialsFlow(studentId)
    }

    fun searchMaterials(studentId: String, query: String): Flow<List<StudyMaterialEntity>> {
        return studyMaterialDao.searchMaterials(studentId, query)
    }

    suspend fun getMaterialById(id: String): StudyMaterialEntity? = withContext(Dispatchers.IO) {
        studyMaterialDao.getMaterialById(id)
    }

    suspend fun savePdfFromUri(
        context: Context,
        studentId: String,
        uri: Uri,
        assignedSubjectName: String = "General",
        assignedSubjectColor: String = "#4F46E5"
    ): Result<StudyMaterialEntity> = saveDocumentFromUri(
        context = context,
        studentId = studentId,
        uri = uri,
        assignedSubjectName = assignedSubjectName,
        assignedSubjectColor = assignedSubjectColor,
        onProgress = null
    )

    suspend fun saveDocumentFromUri(
        context: Context,
        studentId: String,
        uri: Uri,
        assignedSubjectName: String = "General",
        assignedSubjectColor: String = "#4F46E5",
        onProgress: ((Int) -> Unit)? = null
    ): Result<StudyMaterialEntity> = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver

            // 1. Persist URI permission where supported
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (_: SecurityException) {
                // Not all SAF pickers/providers support persistable permissions
            }

            // 2. Resolve original display name & size
            var originalName = "Document_${System.currentTimeMillis()}"
            var reportedSize = 0L

            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        cursor.getString(nameIndex)?.let { originalName = it }
                    }
                    if (sizeIndex != -1) {
                        reportedSize = cursor.getLong(sizeIndex)
                    }
                }
            }

            // 3. Detect format & MIME type
            val mimeType = contentResolver.getType(uri)?.lowercase().orEmpty()
            val lowerName = originalName.lowercase()
            val isDocx = lowerName.endsWith(".docx") ||
                mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            val isLegacyDoc = lowerName.endsWith(".doc") || mimeType == "application/msword"
            val isPdf = lowerName.endsWith(".pdf") || mimeType == "application/pdf"

            if (isLegacyDoc && !isDocx) {
                return@withContext Result.failure(
                    IllegalArgumentException("Older .doc format is not supported. Please save or convert your document to .docx or .pdf.")
                )
            }

            if (!isPdf && !isDocx) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported file type. Please select a PDF (.pdf) or Word document (.docx).")
                )
            }

            val fileType = if (isDocx) "DOCX" else "PDF"
            val extension = if (isDocx) "docx" else "pdf"

            // Derive clean title
            val title = if (originalName.contains(".")) {
                originalName.substringBeforeLast(".")
            } else {
                originalName
            }

            // 4. Prepare app-private storage directory
            val materialsDir = File(context.filesDir, "study_materials").apply {
                if (!exists()) mkdirs()
            }
            val destinationFile = File(materialsDir, "${UUID.randomUUID()}.$extension")

            // 5. Copy content stream to private storage with progress reporting
            val buffer = ByteArray(8192)
            var bytesCopied = 0L

            contentResolver.openInputStream(uri)?.use { input: InputStream ->
                FileOutputStream(destinationFile).use { output ->
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        bytesCopied += read
                        if (reportedSize > 0) {
                            val progress = ((bytesCopied * 100) / reportedSize).coerceIn(0, 100).toInt()
                            onProgress?.invoke(progress)
                        }
                    }
                    output.flush()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open input stream for the selected file."))

            onProgress?.invoke(100)

            val actualFileSize = destinationFile.length()
            if (actualFileSize == 0L) {
                destinationFile.delete()
                return@withContext Result.failure(IllegalArgumentException("The selected file is empty (0 bytes)."))
            }

            // 6. Validate format & extract page count
            val pageCount = if (isDocx) {
                try {
                    ZipFile(destinationFile).use { zip ->
                        val entry = zip.getEntry("word/document.xml")
                        if (entry == null) {
                            throw IllegalArgumentException("The file is missing word/document.xml")
                        }
                    }
                    1
                } catch (e: Exception) {
                    destinationFile.delete()
                    return@withContext Result.failure(
                        IllegalArgumentException("The file is not a valid or readable DOCX document: ${e.message}", e)
                    )
                }
            } else {
                try {
                    val pfd = ParcelFileDescriptor.open(destinationFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(pfd)
                    val count = renderer.pageCount
                    renderer.close()
                    pfd.close()
                    count
                } catch (e: Exception) {
                    destinationFile.delete()
                    return@withContext Result.failure(
                        IllegalArgumentException("The file is not a valid PDF or is password-protected: ${e.message}", e)
                    )
                }
            }

            // 7. Create Entity & persist to Room
            val material = StudyMaterialEntity(
                studentId = studentId,
                title = title,
                originalFileName = originalName,
                localFilePath = destinationFile.absolutePath,
                fileType = fileType,
                fileSizeBytes = actualFileSize,
                pageCount = pageCount,
                subjectName = assignedSubjectName,
                subjectColor = assignedSubjectColor,
                lastReadPage = 1,
                totalPages = pageCount,
                bookmarks = "",
                lastOpenedTimestamp = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis()
            )

            studyMaterialDao.insertMaterial(material)
            Result.success(material)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTitleAndSubject(
        id: String,
        newTitle: String,
        newSubjectName: String,
        newSubjectColor: String
    ) = withContext(Dispatchers.IO) {
        studyMaterialDao.updateTitleAndSubject(id, newTitle, newSubjectName, newSubjectColor)
    }

    suspend fun updateLastReadPage(id: String, page: Int) = withContext(Dispatchers.IO) {
        studyMaterialDao.updateProgress(id, page, System.currentTimeMillis())
    }

    suspend fun updateBookmarks(id: String, bookmarks: String) = withContext(Dispatchers.IO) {
        studyMaterialDao.updateBookmarks(id, bookmarks)
    }

    suspend fun deleteMaterial(material: StudyMaterialEntity) = withContext(Dispatchers.IO) {
        try {
            val file = File(material.localFilePath)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {}
        studyMaterialDao.deleteById(material.id)
    }

    companion object {
        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
                mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
                kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
                else -> "$bytes B"
            }
        }
    }
}
