package com.shinobilegacy.rpg.data.backup

import com.shinobilegacy.rpg.domain.model.BackupFileSummary
import com.shinobilegacy.rpg.domain.model.SaveBackupPayload
import com.shinobilegacy.rpg.domain.model.SignedSaveBackup
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class BackupRestoreResult {
    data class Valid(val payload: SaveBackupPayload) : BackupRestoreResult()
    data class Corrupted(val reason: String) : BackupRestoreResult()
}

class SaveBackupManager(
    private val backupDirectory: File,
    private val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }
) {
    init {
        if (!backupDirectory.exists()) {
            backupDirectory.mkdirs()
        }
    }

    fun getBackupDirectoryPath(): String = backupDirectory.absolutePath

    fun writeBackup(payload: SaveBackupPayload): File {
        if (!backupDirectory.exists()) {
            backupDirectory.mkdirs()
        }
        val payloadJson = json.encodeToString(payload)
        val checksum = sha256Hex(payloadJson)
        val signed = SignedSaveBackup(
            checksumSha256 = checksum,
            payloadJson = payloadJson
        )
        val safeName = payload.slotName
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "shinobi" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(payload.exportedAtEpochMs))
        val target = File(backupDirectory, "backup_${safeName}_${stamp}.shinobi.json")
        val tmp = File(backupDirectory, "${target.name}.tmp")
        tmp.writeText(json.encodeToString(signed), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
        return target
    }

    fun listBackups(): List<BackupFileSummary> {
        if (!backupDirectory.exists()) return emptyList()
        return backupDirectory.listFiles { file ->
            file.isFile && file.name.endsWith(".shinobi.json")
        }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { file ->
                when (val result = readAndVerifyBackup(file)) {
                    is BackupRestoreResult.Valid -> BackupFileSummary(
                        fileName = file.name,
                        absolutePath = file.absolutePath,
                        slotName = result.payload.slotName,
                        exportedAtEpochMs = result.payload.exportedAtEpochMs,
                        isIntegrityValid = true
                    )
                    is BackupRestoreResult.Corrupted -> BackupFileSummary(
                        fileName = file.name,
                        absolutePath = file.absolutePath,
                        slotName = "Corrupted Backup",
                        exportedAtEpochMs = file.lastModified(),
                        isIntegrityValid = false
                    )
                }
            }
    }

    fun readAndVerifyBackup(file: File): BackupRestoreResult {
        return try {
            if (!file.exists()) {
                return BackupRestoreResult.Corrupted("Backup file does not exist.")
            }
            val raw = file.readText(Charsets.UTF_8)
            val signed = json.decodeFromString<SignedSaveBackup>(raw)
            val actualChecksum = sha256Hex(signed.payloadJson)
            if (!actualChecksum.equals(signed.checksumSha256, ignoreCase = true)) {
                return BackupRestoreResult.Corrupted(
                    "Checksum mismatch: backup file was modified or corrupted."
                )
            }
            val payload = json.decodeFromString<SaveBackupPayload>(signed.payloadJson)
            BackupRestoreResult.Valid(payload)
        } catch (e: Exception) {
            BackupRestoreResult.Corrupted(e.message ?: "Unable to parse backup file.")
        }
    }

    fun deleteBackup(file: File): Boolean = file.exists() && file.delete()

    companion object {
        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
