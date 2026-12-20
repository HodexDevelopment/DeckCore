package com.deckcore.emu

import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

data class ValidationItem(
    val fileName: String,
    val status: String,
    val isHealthy: Boolean,
    val sha256Short: String
)

data class ValidationReport(
    val resolvedRootPath: String,
    val isHealthy: Boolean,
    val summary: String,
    val files: List<ValidationItem>
) {
    val items: List<ValidationItem> get() = files
}

object GameIntegrityValidator {

    private data class ExpectedRule(
        val name: String,
        val minSizeMb: Long,
        val expectedHeader: String,
        val required: Boolean = true
    )

    private val rdr2Rules = listOf(
        ExpectedRule("RDR2.exe", 70L, "MZ"),
        ExpectedRule("amd_ags_x64.dll", 0L, "MZ"),
        ExpectedRule("bink2w64.dll", 0L, "MZ"),
        ExpectedRule("oo2core_5_win64.dll", 0L, "MZ"),
        ExpectedRule("shaders_x64.rpf", 200L, "RPF8"),
        ExpectedRule("textures_0.rpf", 3000L, "RPF8"),
        ExpectedRule("textures_1.rpf", 3400L, "RPF8"),
        ExpectedRule("update_1.rpf", 2500L, "RPF8"),
        ExpectedRule("update_4.rpf", 1800L, "RPF8"),
        ExpectedRule("levels_0.rpf", 300L, "RPF8"),
        ExpectedRule("levels_1.rpf", 8000L, "RPF8")
    )

    fun validateGameDirectory(dir: File): ValidationReport {
        return validateGameDirectory(dir.absolutePath)
    }

    fun validateGameDirectory(inputPath: String): ValidationReport {
        val raw = File(inputPath)
        val rootDir = when {
            raw.isFile -> raw.parentFile ?: File("/storage/emulated/0/Games/RDR2")
            raw.exists() -> raw
            else -> File("/storage/emulated/0/Games/RDR2")
        }

        if (!rootDir.exists() || !rootDir.isDirectory) {
            return ValidationReport(
                resolvedRootPath = rootDir.absolutePath,
                isHealthy = false,
                summary = "Папка игры не найдена: ${rootDir.absolutePath}",
                files = emptyList()
            )
        }

        val results = mutableListOf<ValidationItem>()
        var allOk = true

        for (rule in rdr2Rules) {
            val file = File(rootDir, rule.name)
            if (!file.exists()) {
                if (rule.required) {
                    allOk = false
                    results.add(
                        ValidationItem(
                            fileName = rule.name,
                            status = "ОТСУТСТВУЕТ",
                            isHealthy = false,
                            sha256Short = "—"
                        )
                    )
                }
                continue
            }

            val sizeMb = file.length() / (1024L * 1024L)
            val header = readMagicHeader(file)
            val headerOk = when (rule.expectedHeader) {
                "MZ" -> header.startsWith("MZ")
                "RPF8" -> header == "8FPR" || header == "RPF8" || header == "7FPR" || header == "RPF7"
                else -> true
            }

            val sizeOk = sizeMb >= rule.minSizeMb
            val ok = headerOk && sizeOk
            if (!ok) allOk = false

            val statusText = when {
                !headerOk -> "БИТЫЙ ЗАГОЛОВОК ($header)"
                !sizeOk -> "ОБРЕЗАН ($sizeMb МБ, нужно >= ${rule.minSizeMb} МБ)"
                else -> "OK ($sizeMb МБ • ${if (header == "8FPR") "RPF8" else header})"
            }

            results.add(
                ValidationItem(
                    fileName = rule.name,
                    status = statusText,
                    isHealthy = ok,
                    sha256Short = computeQuickFingerprint(file)
                )
            )
        }

        val okCount = results.count { it.isHealthy }
        val summary = if (allOk) {
            "Все $okCount/${results.size} ключевых файлов RDR2 прошли проверку целостности!"
        } else {
            "Проверено: $okCount/${results.size} OK. Обнаружены проблемы в ${results.size - okCount} файлах."
        }

        return ValidationReport(
            resolvedRootPath = rootDir.absolutePath,
            isHealthy = allOk,
            summary = summary,
            files = results
        )
    }

    private fun readMagicHeader(file: File): String {
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val buf = ByteArray(4)
                val read = raf.read(buf)
                if (read <= 0) return "EMPTY"
                buf.copyOf(read).map { b ->
                    val c = b.toInt() and 0xFF
                    if (c in 32..126) c.toChar() else '?'
                }.joinToString("")
            }
        } catch (e: Exception) {
            "ERR"
        }
    }

    private fun computeQuickFingerprint(file: File): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            RandomAccessFile(file, "r").use { raf ->
                val chunk = ByteArray(65536)
                val headRead = raf.read(chunk)
                if (headRead > 0) md.update(chunk, 0, headRead)
                if (file.length() > 131072L) {
                    raf.seek(file.length() - 65536L)
                    val tailRead = raf.read(chunk)
                    if (tailRead > 0) md.update(chunk, 0, tailRead)
                }
            }
            md.digest().take(4).joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            "00000000"
        }
    }
}
