package com.deckcore.emu

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class FileCheckItem(
    val relativePath: String,
    val status: String, // "OK", "MISSING", "TRUNCATED", "CORRUPT_HEADER"
    val sizeMb: Double,
    val details: String
)

data class IntegrityReport(
    val isHealthy: Boolean,
    val resolvedRootPath: String,
    val totalSizeGb: Double,
    val totalFilesCount: Int,
    val exeSha256Short: String,
    val items: List<FileCheckItem>,
    val summaryMessage: String
)

object GameIntegrityValidator {

    private data class CriticalSpec(
        val fileName: String,
        val minSizeBytes: Long,
        val expectedMagic: String // "MZ" для PE exe/dll, "RPF" для архивов RAGE, "ANY" для прочих
    )

    private val rdr2Specs = listOf(
        CriticalSpec("RDR2.exe", 45L * 1024 * 1024, "MZ"),
        CriticalSpec("vulkan-1.dll", 500L * 1024, "MZ"),
        CriticalSpec("amd_ags_x64.dll", 50L * 1024, "MZ"),
        CriticalSpec("bink2w64.dll", 200L * 1024, "MZ"),
        CriticalSpec("oo2core_5_win64.dll", 500L * 1024, "MZ"),
        CriticalSpec("levels_0.rpf", 500L * 1024 * 1024, "RPF"),
        CriticalSpec("textures.rpf", 200L * 1024 * 1024, "RPF")
    )

    suspend fun verifyGameFolder(baseFolderPath: String): IntegrityReport = withContext(Dispatchers.IO) {
        val baseDir = File(baseFolderPath)
        if (!baseDir.exists() || !baseDir.isDirectory) {
            return@withContext IntegrityReport(
                isHealthy = false,
                resolvedRootPath = baseFolderPath,
                totalSizeGb = 0.0,
                totalFilesCount = 0,
                exeSha256Short = "НЕТ ФАЙЛА",
                items = emptyList(),
                summaryMessage = "Папка игры не найдена: $baseFolderPath"
            )
        }

        // Рекурсивный поиск всех файлов и определение реального корня по RDR2.exe
        val allFiles = mutableListOf<File>()
        var detectedRoot = baseDir
        baseDir.walkTopDown().forEach { f ->
            if (f.isFile) {
                allFiles.add(f)
                if (f.name.equals("RDR2.exe", ignoreCase = true) && f.parentFile != null) {
                    detectedRoot = f.parentFile!!
                }
            }
        }

        val totalBytes = allFiles.sumOf { it.length() }
        val totalGb = totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)

        val checkResults = mutableListOf<FileCheckItem>()
        var allPassed = true
        var exeHash = "НЕ ВЫЧИСЛЕН"

        for (spec in rdr2Specs) {
            val matched = allFiles.firstOrNull { it.name.equals(spec.fileName, ignoreCase = true) }
            if (matched == null) {
                allPassed = false
                checkResults.add(
                    FileCheckItem(
                        relativePath = spec.fileName,
                        status = "MISSING",
                        sizeMb = 0.0,
                        details = "Файл отсутствует в папке"
                    )
                )
                continue
            }

            val sizeBytes = matched.length()
            val sizeMb = sizeBytes.toDouble() / (1024.0 * 1024.0)

            if (sizeBytes < spec.minSizeBytes) {
                allPassed = false
                checkResults.add(
                    FileCheckItem(
                        relativePath = matched.relativeToOrSelf(detectedRoot).path,
                        status = "TRUNCATED",
                        sizeMb = sizeMb,
                        details = "Обрезан при записи (${String.format("%.1f", sizeMb)} МБ)"
                    )
                )
                continue
            }

            val magicValid = checkMagicBytes(matched, spec.expectedMagic)
            if (!magicValid) {
                allPassed = false
                checkResults.add(
                    FileCheckItem(
                        relativePath = matched.relativeToOrSelf(detectedRoot).path,
                        status = "CORRUPT_HEADER",
                        sizeMb = sizeMb,
                        details = "Повреждена сигнатура заголовка (${spec.expectedMagic})"
                    )
                )
                continue
            }

            if (spec.fileName.equals("RDR2.exe", ignoreCase = true)) {
                exeHash = computeSha256Prefix(matched)
            }

            checkResults.add(
                FileCheckItem(
                    relativePath = matched.relativeToOrSelf(detectedRoot).path,
                    status = "OK",
                    sizeMb = sizeMb,
                    details = "Заголовок ${spec.expectedMagic} и размер проверены"
                )
            )
        }

        val summary = if (allPassed) {
            "Все критические файлы проверены (${String.format("%.2f", totalGb)} ГБ). Можно безопасно удалять архив!"
        } else {
            "Обнаружены отсутствующие или повреждённые файлы — не удаляйте исходный архив!"
        }

        IntegrityReport(
            isHealthy = allPassed,
            resolvedRootPath = detectedRoot.absolutePath,
            totalSizeGb = totalGb,
            totalFilesCount = allFiles.size,
            exeSha256Short = exeHash,
            items = checkResults,
            summaryMessage = summary
        )
    }

    private fun checkMagicBytes(file: File, expectedMagic: String): Boolean {
        if (expectedMagic == "ANY") return true
        return try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(4)
                val read = fis.read(header)
                if (read < 2) return false
                when (expectedMagic) {
                    "MZ" -> header[0] == 0x4D.toByte() && header[1] == 0x5A.toByte()
                    "RPF" -> read >= 4 &&
                        header[0] == 0x52.toByte() &&
                        header[1] == 0x50.toByte() &&
                        header[2] == 0x46.toByte() &&
                        (header[3] == 0x37.toByte() || header[3] == 0x38.toByte())
                    else -> true
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun computeSha256Prefix(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buf = ByteArray(1024 * 1024)
                var n: Int
                while (fis.read(buf).also { n = it } != -1) {
                    digest.update(buf, 0, n)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }.take(16).uppercase()
        } catch (_: Exception) {
            "ОШИБКА ЧТЕНИЯ"
        }
    }
}
