package com.deckcore.emu

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class ValidationItem(
    val fileName: String,
    val status: String,
    val isValid: Boolean,
    val sizeGb: Double,
    val sha256Short: String
)

object GameIntegrityValidator {

    private data class ExpectedAsset(
        val name: String,
        val minBytes: Long,
        val expectedMagic: String
    )

    private val coreRdr2Assets = listOf(
        ExpectedAsset("RDR2.exe", 50L * 1024 * 1024, "MZ"),
        ExpectedAsset("vulkan-1.dll", 512L * 1024, "MZ"),
        ExpectedAsset("amd_ags_x64.dll", 50L * 1024, "MZ"),
        ExpectedAsset("bink2w64.dll", 100L * 1024, "MZ"),
        ExpectedAsset("oo2core_5_win64.dll", 200L * 1024, "MZ"),
        ExpectedAsset("shaders_x64.rpf", 100L * 1024 * 1024, "RPF"),
        ExpectedAsset("textures_0.rpf", 1024L * 1024 * 1024, "RPF"),
        ExpectedAsset("textures_1.rpf", 1024L * 1024 * 1024, "RPF"),
        ExpectedAsset("update_1.rpf", 1024L * 1024 * 1024, "RPF"),
        ExpectedAsset("update_3.rpf", 50L * 1024 * 1024, "RPF"),
        ExpectedAsset("update_4.rpf", 500L * 1024 * 1024, "RPF")
    )

    fun validateGameDirectory(rawPath: String): List<ValidationItem> {
        val cleanPath = if (rawPath.startsWith("content://")) {
            "/storage/emulated/0/Games/RDR2"
        } else {
            rawPath
        }
        val inputFile = File(cleanPath)
        val baseDir = when {
            inputFile.isFile -> inputFile.parentFile ?: File("/storage/emulated/0/Games/RDR2")
            inputFile.exists() -> inputFile
            else -> File("/storage/emulated/0/Games/RDR2")
        }

        val rootDir = findGameRoot(baseDir) ?: baseDir
        val results = mutableListOf<ValidationItem>()

        if (!rootDir.exists()) {
            results.add(
                ValidationItem(
                    fileName = rootDir.absolutePath,
                    status = "ПАПКА НЕ НАЙДЕНА",
                    isValid = false,
                    sizeGb = 0.0,
                    sha256Short = "—"
                )
            )
            return results
        }

        val allFilesMap = rootDir.walkTopDown()
            .filter { it.isFile }
            .associateBy { it.name.lowercase() }

        for (asset in coreRdr2Assets) {
            val found = allFilesMap[asset.name.lowercase()]
            if (found == null || !found.exists()) {
                results.add(
                    ValidationItem(
                        fileName = asset.name,
                        status = "ОТСУТСТВУЕТ",
                        isValid = false,
                        sizeGb = 0.0,
                        sha256Short = "—"
                    )
                )
                continue
            }

            val sizeBytes = found.length()
            val sizeGb = sizeBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            if (sizeBytes < asset.minBytes) {
                results.add(
                    ValidationItem(
                        fileName = found.name,
                        status = "ОБРЕЗАН (${sizeBytes / (1024 * 1024)} МБ)",
                        isValid = false,
                        sizeGb = sizeGb,
                        sha256Short = "—"
                    )
                )
                continue
            }

            val magicOk = checkHeaderMagic(found, asset.expectedMagic)
            if (!magicOk) {
                results.add(
                    ValidationItem(
                        fileName = found.name,
                        status = "ПОВРЕЖДЁН ЗАГОЛОВОК",
                        isValid = false,
                        sizeGb = sizeGb,
                        sha256Short = "BAD_HDR"
                    )
                )
                continue
            }

            val hash = if (found.name.equals("RDR2.exe", ignoreCase = true) || sizeBytes < 300L * 1024 * 1024) {
                computeSha256Short(found)
            } else {
                "RPF_OK"
            }

            results.add(
                ValidationItem(
                    fileName = found.name,
                    status = "OK",
                    isValid = true,
                    sizeGb = sizeGb,
                    sha256Short = hash
                )
            )
        }

        return results
    }

    fun verifyDirectory(rawPath: String): List<ValidationItem> = validateGameDirectory(rawPath)

    private fun findGameRoot(start: File): File? {
        if (!start.exists()) return null
        if (File(start, "RDR2.exe").exists()) return start
        start.listFiles()?.forEach { child ->
            if (child.isDirectory && File(child, "RDR2.exe").exists()) {
                return child
            }
        }
        return start
    }

    private fun checkHeaderMagic(file: File, expected: String): Boolean {
        return try {
            FileInputStream(file).use { fis ->
                val buf = ByteArray(4)
                val read = fis.read(buf)
                if (read < 2) return false
                when (expected) {
                    "MZ" -> buf[0] == 0x4D.toByte() && buf[1] == 0x5A.toByte()
                    "RPF" -> read >= 4 && buf[0] == 0x52.toByte() && buf[1] == 0x50.toByte() && buf[2] == 0x46.toByte()
                    else -> true
                }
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
            digest.digest().take(6).joinToString("") { "%02x".format(it) }.uppercase()
        } catch (_: Exception) {
            "ERR"
        }
    }
}
