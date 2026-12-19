package com.deckcore.emu

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class ValidationItem(
    val fileName: String,
    val status: String,
    val isValid: Boolean,
    val sizeMb: Double = 0.0,
    val sha256: String = ""
) {
    val ok: Boolean get() = isValid
    val relativePath: String get() = fileName
}

data class GameValidationReport(
    val rootPath: String,
    val totalSizeGb: Double,
    val allPassed: Boolean,
    val summary: String,
    val items: List<ValidationItem>
)

object GameIntegrityValidator {

    private data class ExpectedCoreFile(
        val name: String,
        val minBytes: Long,
        val expectedMagic: ByteArray?,
        val computeHash: Boolean = false
    )

    private val rdr2CoreManifest = listOf(
        ExpectedCoreFile("RDR2.exe", 50L * 1024 * 1024, byteArrayOf(0x4D, 0x5A), computeHash = true),
        ExpectedCoreFile("vulkan-1.dll", 500L * 1024, byteArrayOf(0x4D, 0x5A)),
        ExpectedCoreFile("amd_ags_x64.dll", 50L * 1024, byteArrayOf(0x4D, 0x5A)),
        ExpectedCoreFile("bink2w64.dll", 200L * 1024, byteArrayOf(0x4D, 0x5A)),
        ExpectedCoreFile("oo2core_5_win64.dll", 500L * 1024, byteArrayOf(0x4D, 0x5A)),
        ExpectedCoreFile("shaders_x64.rpf", 100L * 1024 * 1024, byteArrayOf(0x52, 0x50, 0x46)),
        ExpectedCoreFile("levels_0.rpf", 1024L * 1024 * 1024, byteArrayOf(0x52, 0x50, 0x46)),
        ExpectedCoreFile("textures_0.rpf", 1024L * 1024 * 1024, byteArrayOf(0x52, 0x50, 0x46)),
        ExpectedCoreFile("textures_1.rpf", 1024L * 1024 * 1024, byteArrayOf(0x52, 0x50, 0x46)),
        ExpectedCoreFile("update_1.rpf", 500L * 1024 * 1024, byteArrayOf(0x52, 0x50, 0x46)),
        ExpectedCoreFile("update_4.rpf", 500L * 1024 * 1024, byteArrayOf(0x52, 0x50, 0x46))
    )

    fun validateGameDirectory(exeOrDirPath: String): List<ValidationItem> {
        return verifyDirectory(exeOrDirPath).items
    }

    fun verifyDirectory(exeOrDirPath: String): GameValidationReport {
        val initialFile = File(exeOrDirPath)
        val baseDir = when {
            !initialFile.exists() -> File("/storage/emulated/0/Games/RDR2")
            initialFile.isDirectory -> initialFile
            else -> initialFile.parentFile ?: File("/storage/emulated/0/Games/RDR2")
        }

        val gameRoot = findExeRoot(baseDir, "RDR2.exe") ?: baseDir
        if (!gameRoot.exists() || !gameRoot.isDirectory) {
            return GameValidationReport(
                rootPath = gameRoot.absolutePath,
                totalSizeGb = 0.0,
                allPassed = false,
                summary = "Папка игры не найдена: ${gameRoot.absolutePath}",
                items = listOf(
                    ValidationItem(
                        fileName = gameRoot.name,
                        status = "ОТСУТСТВУЕТ ПАПКА",
                        isValid = false
                    )
                )
            )
        }

        val allFiles = gameRoot.walkTopDown().filter { it.isFile }.toList()
        val totalBytes = allFiles.sumOf { it.length() }
        val totalGb = totalBytes / (1024.0 * 1024.0 * 1024.0)

        val results = mutableListOf<ValidationItem>()
        var allValid = true

        for (spec in rdr2CoreManifest) {
            val found = allFiles.firstOrNull { it.name.equals(spec.name, ignoreCase = true) }
            if (found == null) {
                allValid = false
                results.add(
                    ValidationItem(
                        fileName = spec.name,
                        status = "ОТСУТСТВУЕТ",
                        isValid = false
                    )
                )
                continue
            }

            val sizeBytes = found.length()
            val sizeMb = sizeBytes / (1024.0 * 1024.0)
            if (sizeBytes < spec.minBytes) {
                allValid = false
                results.add(
                    ValidationItem(
                        fileName = spec.name,
                        status = "ОБРЕЗАН (${String.format("%.1f", sizeMb)} МБ)",
                        isValid = false,
                        sizeMb = sizeMb
                    )
                )
                continue
            }

            if (spec.expectedMagic != null && !checkMagicHeader(found, spec.expectedMagic)) {
                allValid = false
                results.add(
                    ValidationItem(
                        fileName = spec.name,
                        status = "БИТЫЙ ЗАГОЛОВОК",
                        isValid = false,
                        sizeMb = sizeMb
                    )
                )
                continue
            }

            val hashHex = if (spec.computeHash) computeSha256Short(found) else ""
            val statusLabel = if (hashHex.isNotEmpty()) {
                "OK (${String.format("%.1f", sizeMb)} МБ • SHA256: $hashHex)"
            } else {
                "OK (${String.format("%.1f", sizeMb)} МБ)"
            }

            results.add(
                ValidationItem(
                    fileName = spec.name,
                    status = statusLabel,
                    isValid = true,
                    sizeMb = sizeMb,
                    sha256 = hashHex
                )
            )
        }

        val summary = if (allValid) {
            "Все ${results.size} ключевых файлов проверены (${String.format("%.2f", totalGb)} ГБ)"
        } else {
            val badCount = results.count { !it.isValid }
            "Найдены проблемы в $badCount из ${results.size} файлов (${String.format("%.2f", totalGb)} ГБ)"
        }

        return GameValidationReport(
            rootPath = gameRoot.absolutePath,
            totalSizeGb = totalGb,
            allPassed = allValid,
            summary = summary,
            items = results
        )
    }

    private fun findExeRoot(dir: File, targetExe: String): File? {
        if (!dir.exists() || !dir.isDirectory) return null
        val direct = File(dir, targetExe)
        if (direct.exists() && direct.isFile) return dir
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                val sub = findExeRoot(child, targetExe)
                if (sub != null) return sub
            }
        }
        return null
    }

    private fun checkMagicHeader(file: File, expected: ByteArray): Boolean {
        return try {
            FileInputStream(file).use { fis ->
                val buf = ByteArray(expected.size)
                val read = fis.read(buf)
                if (read < expected.size) return false
                for (i in expected.indices) {
                    if (buf[i] != expected[i]) return false
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun computeSha256Short(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(1024 * 1024)
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }
            digest.digest().take(6).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            "err"
        }
    }
}
