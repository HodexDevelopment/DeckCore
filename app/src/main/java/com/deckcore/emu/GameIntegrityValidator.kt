package com.deckcore.emu

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

data class ValidationItem(
    val fileName: String,
    val expectedMinBytes: Long,
    val actualBytes: Long,
    val headerMagic: String,
    val isValid: Boolean,
    val statusText: String
) {
    val ok: Boolean get() = isValid
    val relativePath: String get() = fileName
    val status: String get() = statusText
}

data class ValidationReport(
    val rootPath: String,
    val totalSizeGb: Double,
    val exeSha256: String,
    val allCriticalOk: Boolean,
    val files: List<ValidationItem>
) {
    val items: List<ValidationItem> get() = files
    val resolvedRootPath: String get() = rootPath
    val isHealthy: Boolean get() = allCriticalOk
}

object GameIntegrityValidator {

    private data class CriticalRule(
        val relPath: String,
        val minBytes: Long,
        val expectedMagic: String
    )

    private val rdr2Rules = listOf(
        CriticalRule("RDR2.exe", 40L * 1024 * 1024, "MZ"),
        CriticalRule("vulkan-1.dll", 200L * 1024, "MZ"),
        CriticalRule("amd_ags_x64.dll", 50L * 1024, "MZ"),
        CriticalRule("bink2w64.dll", 100L * 1024, "MZ"),
        CriticalRule("oo2core_5_win64.dll", 200L * 1024, "MZ"),
        CriticalRule("shaders_x64.rpf", 50L * 1024 * 1024, "RPF"),
        CriticalRule("textures_0.rpf", 500L * 1024 * 1024, "RPF"),
        CriticalRule("textures_1.rpf", 500L * 1024 * 1024, "RPF"),
        CriticalRule("update_1.rpf", 200L * 1024 * 1024, "RPF"),
        CriticalRule("update_4.rpf", 200L * 1024 * 1024, "RPF"),
        CriticalRule("levels_0.rpf", 500L * 1024 * 1024, "RPF")
    )

    private fun resolveActualRoot(startDir: File): File {
        if (!startDir.exists()) return startDir
        if (File(startDir, "RDR2.exe").exists()) return startDir
        startDir.listFiles()?.forEach { sub ->
            if (sub.isDirectory && File(sub, "RDR2.exe").exists()) {
                return sub
            }
        }
        return startDir
    }

    private fun readMagic(file: File): String {
        if (!file.exists() || !file.isFile || file.length() < 4) return "NONE"
        return try {
            FileInputStream(file).use { fis ->
                val buf = ByteArray(4)
                val read = fis.read(buf)
                if (read < 2) return "SHORT"
                if (buf[0] == 0x4D.toByte() && buf[1] == 0x5A.toByte()) return "MZ"
                val ascii = String(buf, 0, read, Charsets.US_ASCII)
                if (ascii.startsWith("RPF")) return ascii.trim()
                ascii.filter { it.isLetterOrDigit() }.ifEmpty { "BIN" }
            }
        } catch (_: Exception) {
            "ERR"
        }
    }

    private fun computeSha256(file: File): String {
        if (!file.exists() || !file.isFile) return "ФАЙЛ НЕ НАЙДЕН"
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(1024 * 1024 * 4)
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }.uppercase(Locale.US)
        } catch (e: Exception) {
            "ОШИБКА: ${e.message}"
        }
    }

    private fun calcDirBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        return total
    }

    fun validateGameDirectory(dir: File): ValidationReport {
        return validateGameDirectory(dir.absolutePath)
    }

    fun validateGameDirectory(rawPath: String): ValidationReport {
        val baseDir = File(rawPath)
        val root = resolveActualRoot(baseDir)

        if (!root.exists() || !root.isDirectory) {
            return ValidationReport(
                rootPath = root.absolutePath,
                totalSizeGb = 0.0,
                exeSha256 = "ПАПКА НЕ НАЙДЕНА",
                allCriticalOk = false,
                files = listOf(
                    ValidationItem(
                        fileName = root.absolutePath,
                        expectedMinBytes = 1L,
                        actualBytes = 0L,
                        headerMagic = "NONE",
                        isValid = false,
                        statusText = "Папка игры не найдена"
                    )
                )
            )
        }

        val exeFile = File(root, "RDR2.exe")
        val isRdr2 = exeFile.exists() || root.name.contains("rdr", ignoreCase = true)
        val results = mutableListOf<ValidationItem>()

        if (isRdr2) {
            for (rule in rdr2Rules) {
                val f = File(root, rule.relPath)
                if (!f.exists()) {
                    results.add(
                        ValidationItem(
                            fileName = rule.relPath,
                            expectedMinBytes = rule.minBytes,
                            actualBytes = 0L,
                            headerMagic = "NONE",
                            isValid = false,
                            statusText = "ОТСУТСТВУЕТ"
                        )
                    )
                    continue
                }
                val size = f.length()
                val magic = readMagic(f)
                val sizeOk = size >= rule.minBytes
                val magicOk = magic.startsWith(rule.expectedMagic)
                val ok = sizeOk && magicOk
                val sizeMb = size / (1024 * 1024)
                val status = when {
                    !sizeOk -> "ОБРЕЗАН ($sizeMb МБ)"
                    !magicOk -> "БИТЫЙ ЗАГОЛОВОК ($magic)"
                    else -> "OK ($sizeMb МБ • $magic)"
                }
                results.add(
                    ValidationItem(
                        fileName = rule.relPath,
                        expectedMinBytes = rule.minBytes,
                        actualBytes = size,
                        headerMagic = magic,
                        isValid = ok,
                        statusText = status
                    )
                )
            }
        } else {
            root.listFiles()?.take(15)?.forEach { f ->
                if (f.isFile) {
                    val magic = readMagic(f)
                    val ok = f.length() > 0L
                    results.add(
                        ValidationItem(
                            fileName = f.name,
                            expectedMinBytes = 1L,
                            actualBytes = f.length(),
                            headerMagic = magic,
                            isValid = ok,
                            statusText = if (ok) "OK (${f.length() / (1024 * 1024)} МБ)" else "ПУСТОЙ ФАЙЛ"
                        )
                    )
                }
            }
        }

        val targetExe = if (exeFile.exists()) exeFile else root.listFiles()?.firstOrNull { it.extension.equals("exe", true) }
        val sha = if (targetExe != null) computeSha256(targetExe) else "EXE НЕ НАЙДЕН"
        val totalGb = calcDirBytes(root) / (1024.0 * 1024.0 * 1024.0)
        val allOk = results.isNotEmpty() && results.all { it.isValid }

        return ValidationReport(
            rootPath = root.absolutePath,
            totalSizeGb = totalGb,
            exeSha256 = sha,
            allCriticalOk = allOk,
            files = results
        )
    }

    fun verifyDirectory(rawPath: String): ValidationReport = validateGameDirectory(rawPath)
    fun verifyDirectory(dir: File): ValidationReport = validateGameDirectory(dir)
}
