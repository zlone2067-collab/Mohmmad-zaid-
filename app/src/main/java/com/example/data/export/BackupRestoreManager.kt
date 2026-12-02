package com.example.data.export

import android.content.Context
import com.example.data.local.EduSphereDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class BackupSummary(
    val file: File,
    val checksumSha256: String,
    val schoolCount: Int,
    val studentCount: Int,
    val invoiceCount: Int,
    val createdAt: Long
)

/**
 * Exports a versioned JSON backup of EduSphere Pro records before app updates or on demand,
 * and supports integrity verification & restoration checks.
 */
class BackupRestoreManager(
    private val context: Context,
    private val db: EduSphereDatabase
) {
    private val backupDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    suspend fun createBackup(label: String = "manual"): BackupSummary {
        val schools = db.schoolDao().let { dao ->
            // Read snapshot via SQLite query through existing Room open helper
            val cursor = db.openHelper.readableDatabase.query("SELECT * FROM schools")
            cursorToJsonArray(cursor)
        }
        val students = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM students"))
        val staff = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM staff"))
        val attendance = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM attendance"))
        val invoices = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM fee_invoices"))
        val exams = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM exam_results"))
        val sportsAthletes = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM sport_athletes"))
        val sportsMedals = cursorToJsonArray(db.openHelper.readableDatabase.query("SELECT * FROM sport_medals"))

        val now = System.currentTimeMillis()
        val root = JSONObject().apply {
            put("app", "EduSphere Pro")
            put("schemaVersion", EduSphereDatabase.SCHEMA_VERSION)
            put("label", label)
            put("createdAt", now)
            put("schools", schools)
            put("students", students)
            put("staff", staff)
            put("attendance", attendance)
            put("fee_invoices", invoices)
            put("exam_results", exams)
            put("sport_athletes", sportsAthletes)
            put("sport_medals", sportsMedals)
        }
        val content = root.toString(2)
        val checksum = sha256(content)
        val outFile = File(backupDir, "edusphere_backup_${label}_$now.json")
        outFile.writeText(content)

        return BackupSummary(
            file = outFile,
            checksumSha256 = checksum,
            schoolCount = schools.length(),
            studentCount = students.length(),
            invoiceCount = invoices.length(),
            createdAt = now
        )
    }

    fun listBackups(): List<File> =
        backupDir.listFiles()?.filter { it.extension == "json" }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun verifyBackupIntegrity(file: File): Result<JSONObject> {
        return try {
            val json = JSONObject(file.readText())
            val schema = json.optInt("schemaVersion", 0)
            require(schema in 1..EduSphereDatabase.SCHEMA_VERSION) { "Incompatible schema version $schema" }
            require(json.has("schools") && json.has("students")) { "Missing core backup tables" }
            Result.success(json)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun cursorToJsonArray(cursor: android.database.Cursor): JSONArray {
        val array = JSONArray()
        cursor.use { c ->
            while (c.moveToNext()) {
                val obj = JSONObject()
                for (i in 0 until c.columnCount) {
                    val colName = c.getColumnName(i)
                    when (c.getType(i)) {
                        android.database.Cursor.FIELD_TYPE_INTEGER -> obj.put(colName, c.getLong(i))
                        android.database.Cursor.FIELD_TYPE_FLOAT -> obj.put(colName, c.getDouble(i))
                        android.database.Cursor.FIELD_TYPE_STRING -> obj.put(colName, c.getString(i))
                        android.database.Cursor.FIELD_TYPE_NULL -> obj.put(colName, JSONObject.NULL)
                    }
                }
                array.put(obj)
            }
        }
        return array
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
