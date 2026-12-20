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
    val items: List<ValidationItem>,
    val passedCount: Int,
    val totalCount: Int,
    val summary: String
)

object GameIntegrityValidator {

    private data class ExpectedRule(
        val fileName: String,
        val minSizeMb: Long,
        val expectedMagicHex: Set<String>
    )

    private val rdr2Rules = listOf(
        ExpectedRule("RDR2.exe", 70, setOf("4d5a")),
        ExpectedRule("amd_ags_x64.dll", 0, setOf("4d5a")),
        ExpectedRule("bink2w64.dll", 0, setOf("4d5a")),
        ExpectedRule("oo2core_5_win64.dll", 0, setOf("4d5a")),
        ExpectedRule("shaders_x64.rpf", 200, setOf("52504638", "38465052", "52504637", "37465052")),
        ExpectedRule("textures_0.rpf", 3000, setOf("52504638", "38465052", "52504637", "37465052")),
        ExpectedRule("textures_1.rpf", 3000, setOf("52504638", "38465052", "52504637", "37465052")),
        ExpectedRule("update_1.rpf", 2000, setOf("52504638", "38465052", "52504637", "37465052")),
        ExpectedRule("update_4.rpf", 1800, setOf("52504638", "38465052", "52504637", "37465052")),
        ExpectedRule("levels_0.rpf", 300, setOf("52504638", "38465052", "52504637", "37465052")),
        ExpectedRule("levels_1.rpf", 8000, setOf("52504638", "38465052", "52504637", "37465052"))
    )

    fun validateGameDirectory(exePath: String): ValidationReport {
        val exeFile = File(exePath)
        val gameDir = exeFile.parentFile ?: File("/storage/emulated/0/Games/RDR2")
        val isRdr2 = exeFile.name.equals("RDR2.exe", ignoreCase = true) ||
            gameDir.name.contains("Red Dead", ignoreCase = true) ||
            gameDir.name.equals("RDR2", ignoreCase = true)

        val rules = if (isRdr2) {
            rdr2Rules
        } else {
            listOf(ExpectedRule(exeFile.name, 1, setOf("4d5a")))
        }

        val results = mutableListOf<ValidationItem>()
        for (rule in rules) {
            val target = File(gameDir, rule.fileName)
            if (!target.exists() || !target.isFile) {
                results.add(
                    ValidationItem(
                        fileName = rule.fileName,
                        isValid = false,
                        detail = "ОТСУТСТВУЕТ",
                        sha256Preview = "----------------"
                    )
                )
                continue
            }

            val sizeMb = target.length() / (1024L * 1024L)
            val headerBytes = ByteArray(4)
            val readCount = runCatching {
                FileInputStream(target).use { it.read(headerBytes) }
            }.getOrDefault(0)

            val magicHex4 = headerBytes.take(readCount).joinToString("") { "%02x".format(it) }
            val magicHex2 = magicHex4.take(4)
            val magicMatches = rule.expectedMagicHex.any { expected ->
                magicHex4.startsWith(expected) || magicHex2 == expected
            }

            val shaPreview = computeFastSha256(target)

            when {
                !magicMatches -> {
                    results.add(
                        ValidationItem(
                            fileName = rule.fileName,
                            isValid = false,
                            detail = "БИТЫЙ ЗАГОЛОВОК ($magicHex4)",
                            sha256Preview = shaPreview
                        )
                    )
                }
                sizeMb < rule.minSizeMb -> {
                    results.add(
                        ValidationItem(
                            fileName = rule.fileName,
                            isValid = false,
                            detail = "ОБРЕЗАН ($sizeMb МБ)",
                            sha256Preview = shaPreview
                        )
                    )
                }
                else -> {
                    val formatLabel = when {
                        magicHex2 == "4d5a" -> "MZ"
                        magicHex4 == "38465052" || magicHex4 == "52504638" -> "RPF8"
                        else -> "RPF7"
                    }
                    results.add(
                        ValidationItem(
                            fileName = rule.fileName,
                            isValid = true,
                            detail = "ОК ($sizeMb МБ • $formatLabel)",
                            sha256Preview = shaPreview
                        )
                    )
                }
            }
        }

        val passed = results.count { it.isValid }
        return ValidationReport(
            items = results,
            passedCount = passed,
            totalCount = results.size,
            summary = "Проверено: $passed из ${results.size} без ошибок"
        )
    }

    private fun computeFastSha256(file: File): String {
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buf = ByteArray(65536)
                val firstRead = fis.read(buf)
                if (firstRead > 0) md.update(buf, 0, firstRead)
            }
            md.digest().take(8).joinToString("") { "%02x".format(it) }
        }.getOrDefault("0000000000000000")
    }
}
