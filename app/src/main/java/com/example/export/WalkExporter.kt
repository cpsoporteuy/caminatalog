package com.example.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.WalkSession
import com.example.util.WalkMotivator
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WalkExporter {
    private val esLocale = Locale.forLanguageTag("es")
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)

    fun suggestedCsvFileName(): String {
        return "caminatalog_${fileStampFormat.format(Date())}.csv"
    }

    fun buildCsv(sessions: List<WalkSession>): String {
        val sb = StringBuilder()
        // UTF-8 BOM for clean accent rendering in Excel and Sheets
        sb.append('\uFEFF')
        sb.appendLine("ID,Fecha,Hora Inicio,Hora Fin,Duracion (min),Pasos,Meta,Porcentaje (%),Meta Lograda,Distancia (km),Calorias (kcal),Nota")
        for (session in sessions.sortedByDescending { it.startedAtMillis }) {
            val dateStr = dateFormat.format(Date(session.startedAtMillis))
            val startStr = timeFormat.format(Date(session.startedAtMillis))
            val endStr = timeFormat.format(Date(session.endedAtMillis))
            val durationMin = String.format(Locale.US, "%.2f", session.durationMinutes)
            val distKm = String.format(Locale.US, "%.3f", session.distanceMeters / 1000.0)
            val kcal = String.format(Locale.US, "%.1f", session.calories)
            val achieved = if (session.goalAchieved) "Si" else "No"
            val escapedNote = escapeCsv(session.note)
            sb.appendLine(
                "${session.id},$dateStr,$startStr,$endStr,$durationMin,${session.steps},${session.goalSteps},${session.progressPercent},$achieved,$distKm,$kcal,$escapedNote"
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    fun writeCsvToUri(context: Context, uri: Uri, sessions: List<WalkSession>): Result<Unit> {
        return runCatching {
            val csv = buildCsv(sessions)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("No se pudo abrir el archivo de destino")
        }
    }

    fun createShareCsvIntent(context: Context, sessions: List<WalkSession>): Result<Intent> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, suggestedCsvFileName())
            file.writeText(buildCsv(sessions), Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Mis registros de CaminataLog")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Adjunto mi historial local de caminatas exportado desde CaminataLog (${sessions.size} registros)."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun createShareSummaryIntent(sessions: List<WalkSession>, streakDays: Int): Intent {
        val totalSteps = sessions.sumOf { it.steps }
        val totalMeters = sessions.sumOf { it.distanceMeters }
        val goalsMet = sessions.count { it.goalAchieved }
        val text = buildString {
            appendLine("Mi progreso en CaminataLog")
            appendLine("• Caminatas registradas: ${sessions.size}")
            appendLine("• Pasos totales: ${WalkMotivator.formatInt(totalSteps)}")
            appendLine("• Distancia acumulada: ${WalkMotivator.formatKm(totalMeters)} km")
            appendLine("• Metas alcanzadas: $goalsMet")
            if (streakDays > 0) {
                appendLine("• Racha actual: $streakDays días seguidos")
            }
            append("¡Cada paso cuenta!")
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Mi resumen de CaminataLog")
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }
}
