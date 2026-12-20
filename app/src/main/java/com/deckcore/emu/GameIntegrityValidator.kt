package com.deckcore.emu

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class ValidationItem(
    val fileName: String,
    val isValid: Boolean,
    val detail: String,
    val sha256Preview: String
)

data class ValidationReport(
    val isAllValid: Boolean,
    val summary: String,
    val items: List<ValidationItem>
)

object GameIntegrityValidator {

    private data class ExpectedRule(
        val name: String,
        val minBytes: Long,
        val expectedMagicHex: Set<String>
    )

    private val rdr2Rules = listOf(
        ExpectedRule("RDR2.exe", 70L * 1024 * 1024, setOf("4d5a")), // MZ
        ExpectedRule("amd_ags_x64.dll", 100L * 1024, setOf("4d5a")),
        ExpectedRule("bink2w64.dll", 250L * 1024, setOf("4d5a")),
        ExpectedRule("oo2core_5_win64.dll", 700L * 1024, setOf("4d5a")),
        ExpectedRule("shaders_x64.rpf", 180L * 1024 * 1024, setOf("52504637", "52504638", "38465052")), // RPF7, RPF8, 8FPR
        ExpectedRule("textures_0.rpf", 2500L * 1024 * 1024, setOf("52504637", "52504638", "38465052")),
        ExpectedRule("textures_1.rpf", 2800L * 1024 * 1024, setOf("52504637", "52504638", "38465052")),
        ExpectedRule("update_1.rpf", 2000L * 1024 * 1024, setOf("52504637", "52504638", "38465052")),
        ExpectedRule("update_4.rpf", 1500L * 1024 * 1024, setOf("52504637", "52504638", "38465052")),
        ExpectedRule("levels_0.rpf", 300L * 1024 * 1024, setOf("52504637", "52504638", "38465052")), // 329 MiB (345.49 MB)
        ExpectedRule("levels_1.rpf", 7000L * 1024 * 1024, setOf("52504637", "52504638", "38465052"))
    )

    fun validateGameDirectory(exePath: String): ValidationReport {
        val exeFile = File(exePath)
        if (!exeFile.exists()) {
            return ValidationReport(
                isAllValid = false,
                summary = "Файл запуска не найден: $exePath",
                items = listOf(
                    ValidationItem(
                        fileName = exeFile.name.ifBlank { "RDR2.exe" },
                        isValid = false,
                        detail = "Путь недоступен или файл отсутствует",
                        sha256Preview = "N/A"
                    )
                )
            )
        }

        val gameDir = exeFile.parentFile ?: return ValidationReport(
            isAllValid = false,
            summary = "Не удалось определить папку игры",
            items = emptyList()
        )

        val isRdr2 = exeFile.name.equals("RDR2.exe", ignoreCase = true) ||
            File(gameDir, "RDR2.exe").exists()

        val results = mutableListOf<ValidationItem>()

        if (isRdr2) {
            for (rule in rdr2Rules) {
                val target = File(gameDir, rule.name)
                if (!target.exists()) {
                    results.add(
                        ValidationItem(
                            fileName = rule.name,
                            isValid = false,
                            detail = "ОТСУТСТВУЕТ",
                            sha256Preview = "NONE"
                        )
                    )
                    continue
                }

                val sizeBytes = target.length()
                val sizeMb = sizeBytes / (1024L * 1024L)
                val magicHex = readMagicHex(target, 4)
                val validMagic = rule.expectedMagicHex.any { magicHex.startsWith(it) }
                val validSize = sizeBytes >= rule.minBytes

                val ok = validMagic && validSize
                val tag = when {
                    magicHex.startsWith("4d5a") -> "MZ"
                    magicHex.startsWith("38465052") -> "8FPR/RPF8"
                    magicHex.startsWith("52504638") -> "RPF8"
                    magicHex.startsWith("52504637") -> "RPF7"
                    else -> magicHex.uppercase()
                }

                val detailText = when {
                    !validSize -> "ОБРЕЗАН ($sizeMb МБ)"
                    !validMagic -> "БИТЫЙ ЗАГОЛОВОК ($tag)"
                    else -> "ОК ($sizeMb МБ • $tag)"
                }

                results.add(
                    ValidationItem(
                        fileName = rule.name,
                        isValid = ok,
                        detail = detailText,
                        sha256Preview = computeQuickSha256(target)
                    )
                )
            }
        } else {
            val sizeMb = exeFile.length() / (1024L * 1024L)
            val magicHex = readMagicHex(exeFile, 2)
            val ok = exeFile.length() > 1024L && magicHex == "4d5a"
            results.add(
                ValidationItem(
                    fileName = exeFile.name,
                    isValid = ok,
                    detail = if (ok) "ОК ($sizeMb МБ • MZ)" else "НЕКОРРЕКТНЫЙ PE-ЗАГОЛОВОК",
                    sha256Preview = computeQuickSha256(exeFile)
                )
            )
        }

        val allOk = results.isNotEmpty() && results.all { it.isValid }
        val okCount = results.count { it.isValid }
        return ValidationReport(
            isAllValid = allOk,
            summary = if (allOk) "Все файлы проверены и целы ($okCount/${results.size})"
            else "Найдены проблемы ($okCount/${results.size} целых)",
            items = results
        )
    }

    private fun readMagicHex(file: File, bytesCount: Int): String {
        return try {
            FileInputStream(file).use { fis ->
                val buf = ByteArray(bytesCount)
                val read = fis.read(buf)
                if (read <= 0) return ""
                buf.take(read).joinToString("") { "%02x".format(it) }
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun computeQuickSha256(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buf = ByteArray(65536)
                var total = 0L
                val maxSample = 4L * 1024L * 1024L // быстрый сэмпл первых 4 МБ для гигабайтных RPF
                while (total < maxSample) {
                    val read = fis.read(buf)
                    if (read <= 0) break
                    digest.update(buf, 0, read)
                    total += read
                }
            }
            digest.digest().take(4).joinToString("") { "%02x".format(it) }.uppercase()
        } catch (_: Exception) {
            "ERR"
        }
    }
}
