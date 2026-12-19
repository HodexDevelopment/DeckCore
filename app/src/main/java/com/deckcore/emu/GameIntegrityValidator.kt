package com.deckcore.emu

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

data class ValidationItem(
    val fileName: String,
    val isValid: Boolean,
    val statusText: String,
    val sizeBytes: Long,
    val sha256Short: String = ""
) {
    val ok: Boolean get() = isValid
    val relativePath: String get() = fileName
}

data class ValidationReport(
    val gameTitle: String,
    val rootPath: String,
    val totalSizeGb: Double,
    val passedCount: Int,
    val totalCount: Int,
    val exeSha256: String,
    val files: List<ValidationItem>
) {
    val items: List<ValidationItem> get() = files
    val allOk: Boolean get() = passedCount == totalCount && totalCount > 0
}

object GameIntegrityValidator {

    private data class ExpectedSpec(
        val name: String,
        val minBytes: Long,
        val expectedMagic: String // "MZ" для PE или "RPF" для RAGE архивов
    )

    private val rdr2Specs = listOf(
        ExpectedSpec("RDR2.exe", 50L * 1024 * 1024, "MZ"),
        ExpectedSpec("vulkan-1.dll", 500L * 1024, "MZ"),
        ExpectedSpec("amd_ags_x64.dll", 50L * 1024, "MZ"),
        ExpectedSpec("bink2w64.dll", 100L * 1024, "MZ"),
        ExpectedSpec("oo2core_5_win64.dll", 100L * 1024, "MZ"),
        ExpectedSpec("shaders_x64.rpf", 100L * 1024 * 1024, "RPF"),
        ExpectedSpec("textures_0.rpf", 1024L * 1024 * 1024, "RPF"),
        ExpectedSpec("textures_1.rpf", 1024L * 1024 * 1024, "RPF"),
        ExpectedSpec("update_1.rpf", 500L * 1024 * 1024, "RPF"),
        ExpectedSpec("update_3.rpf", 50L * 1024 * 1024, "RPF"),
        ExpectedSpec("update_4.rpf", 500L * 1024 * 1024, "RPF"),
        ExpectedSpec("levels_0.rpf", 500L * 1024 * 1024, "RPF")
    )

    fun verifyDirectory(pathOrUri: String, gameTitle: String = "Red Dead Redemption 2"): ValidationReport {
        return validateGameDirectory(pathOrUri, gameTitle)
    }

    fun validateGameDirectory(pathOrUri: String, gameTitle: String = "Red Dead Redemption 2"): ValidationReport {
        val rootDir = resolveGameRoot(pathOrUri)
        if (rootDir == null || !rootDir.exists()) {
            return ValidationReport(
                gameTitle = gameTitle,
                rootPath = pathOrUri,
                totalSizeGb = 0.0,
                passedCount = 0,
                totalCount = rdr2Specs.size,
                exeSha256 = "Папка игры не найдена",
                files = rdr2Specs.map {
                    ValidationItem(it.name, false, "ОТСУТСТВУЕТ (папка не найдена)", 0L)
                }
            )
        }

        val allFilesMap = HashMap<String, File>()
        var totalBytes = 0L
        rootDir.walkTopDown().forEach { f ->
            if (f.isFile) {
                totalBytes += f.length()
                allFilesMap[f.name.lowercase(Locale.ROOT)] = f
            }
        }

        val results = ArrayList<ValidationItem>()
        var passed = 0
        var exeHashFull = "Не вычислен"

        val isRdr2 = gameTitle.contains("Red Dead", ignoreCase = true) ||
                allFilesMap.containsKey("rdr2.exe")

        if (isRdr2) {
            for (spec in rdr2Specs) {
                val found = allFilesMap[spec.name.lowercase(Locale.ROOT)]
                if (found == null || !found.exists()) {
                    results.add(ValidationItem(spec.name, false, "ОТСУТСТВУЕТ", 0L))
                    continue
                }
                val size = found.length()
                if (size < spec.minBytes) {
                    val mb = size / (1024 * 1024)
                    results.add(ValidationItem(spec.name, false, "ОБРЕЗАН ($mb МБ)", size))
                    continue
                }
                val magicOk = checkMagicHeader(found, spec.expectedMagic)
                if (!magicOk) {
                    results.add(ValidationItem(spec.name, false, "ПОВРЕЖДЁН ЗАГОЛОВОК (${spec.expectedMagic})", size))
                    continue
                }

                val hash = if (spec.name.equals("RDR2.exe", ignoreCase = true)) {
                    val full = computeSha256(found)
                    exeHashFull = full
                    full.take(16) + "..."
                } else {
                    computeHeaderSha256(found)
                }

                passed++
                val sizeLabel = if (size >= 1024L * 1024 * 1024) {
                    String.format(Locale.US, "%.2f ГБ", size / (1024.0 * 1024.0 * 1024.0))
                } else {
                    "${size / (1024 * 1024)} МБ"
                }
                results.add(ValidationItem(spec.name, true, "OK • $sizeLabel • ${spec.expectedMagic}", size, hash))
            }
        } else {
            val exeFile = allFilesMap.values.firstOrNull { it.name.endsWith(".exe", ignoreCase = true) }
            if (exeFile != null && exeFile.length() > 1024 && checkMagicHeader(exeFile, "MZ")) {
                exeHashFull = computeSha256(exeFile)
                passed = 1
                results.add(ValidationItem(exeFile.name, true, "OK • MZ PE • ${exeFile.length() / 1024} КБ", exeFile.length(), exeHashFull.take(16) + "..."))
            } else {
                results.add(ValidationItem("Исполняемый файл (.exe)", false, "НЕ НАЙДЕН ИЛИ ПОВРЕЖДЁН", 0L))
            }
        }

        return ValidationReport(
            gameTitle = gameTitle,
            rootPath = rootDir.absolutePath,
            totalSizeGb = totalBytes / (1024.0 * 1024.0 * 1024.0),
            passedCount = passed,
            totalCount = results.size,
            exeSha256 = exeHashFull,
            files = results
        )
    }

    private fun resolveGameRoot(rawPath: String): File? {
        val clean = rawPath.removePrefix("file://")
        val direct = File(clean)
        if (direct.isFile) return direct.parentFile
        if (direct.isDirectory) return direct

        val defaultRdr2 = File("/storage/emulated/0/Games/RDR2")
        if (defaultRdr2.exists()) return defaultRdr2
        return null
    }

    private fun checkMagicHeader(file: File, expected: String): Boolean {
        return try {
            FileInputStream(file).use { fis ->
                val buf = ByteArray(8)
                val read = fis.read(buf)
                if (read < 4) return false
                when (expected) {
                    "MZ" -> buf[0] == 0x4D.toByte() && buf[1] == 0x5A.toByte()
                    "RPF" -> buf[0] == 0x52.toByte() && buf[1] == 0x50.toByte() && buf[2] == 0x46.toByte()
                    else -> true
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun computeSha256(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(1024 * 1024)
                var read: Int
                while (fis.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            "Ошибка чтения"
        }
    }

    private fun computeHeaderSha256(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(256 * 1024)
                val read = fis.read(buffer)
                if (read > 0) digest.update(buffer, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }.take(12) + "..."
        } catch (_: Exception) {
            "err"
        }
    }
}
