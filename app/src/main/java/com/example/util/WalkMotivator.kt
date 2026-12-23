package com.example.util

import com.example.data.local.WalkSession
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AchievementBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class DayStepPoint(
    val dayStartMillis: Long,
    val label: String,
    val fullDateLabel: String,
    val steps: Int,
    val sessionsCount: Int,
    val distanceMeters: Double,
    val goalMet: Boolean
)

object WalkMotivator {
    private val esLocale = Locale.forLanguageTag("es")
    private val numberFormat = NumberFormat.getIntegerInstance(esLocale)

    fun formatInt(value: Int): String = numberFormat.format(value)

    fun formatKm(meters: Double): String {
        val km = meters / 1000.0
        return String.format(esLocale, "%.2f", km)
    }

    fun formatCalories(calories: Double): String {
        return String.format(esLocale, "%.0f", calories)
    }

    fun formatDurationClock(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationReadable(millis: Long): String {
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(millis)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            totalMinutes > 0 -> "${minutes} min ${seconds} s"
            else -> "$seconds s"
        }
    }

    fun milestoneMessage(milestonePercent: Int): Pair<String, String> = when (milestonePercent) {
        25 -> "¡Primer cuarto listo!" to "Ya tienes el 25% de tu meta. Excelente arranque."
        50 -> "¡Mitad del camino!" to "Llevas el 50% completado. Mantén ese gran ritmo."
        75 -> "¡Ya casi lo logras!" to "Solo falta el 25% para cumplir tu meta. ¡Tú puedes!"
        100 -> "¡Meta cumplida!" to "¡Felicidades! Lograste el 100% de tu caminata."
        125 -> "¡Más allá de la meta!" to "Ya superas el 125%. ¡Qué energía increíble!"
        150 -> "¡Imparable hoy!" to "¡150% de tu objetivo! Eres un verdadero ejemplo."
        else -> "¡Sigue así!" to "Cada paso suma para tu bienestar."
    }

    fun liveCoachMessage(isTracking: Boolean, steps: Int, goal: Int): String {
        if (!isTracking) {
            return if (steps == 0) {
                "Cada gran caminata empieza con un primer paso. ¿Salimos?"
            } else {
                "Listo para registrar tu próxima caminata y seguir sumando."
            }
        }
        val pct = if (goal > 0) (steps * 100) / goal else 0
        return when {
            steps == 0 -> "¡En marcha! Tus pasos se contarán incluso con la pantalla apagada."
            pct < 25 -> "¡Buen comienzo! Ya estás activando tu día."
            pct < 50 -> "¡Gran ritmo! Vas directo a la mitad de tu objetivo."
            pct < 75 -> "¡Pasaste la mitad! Tu constancia se nota en cada paso."
            pct < 100 -> "¡ Recta final! Un último impulso y logras tu meta."
            pct < 150 -> "¡Meta superada! ¡Disfruta este logro, eres imparable!"
            else -> "¡Nivel campeón! Superaste con creces tu meta personal."
        }.replace("¡ Recta", "¡Recta")
    }

    fun startOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            this.timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun computeTodaySteps(sessions: List<WalkSession>, nowMillis: Long = System.currentTimeMillis()): Int {
        val todayStart = startOfDayMillis(nowMillis)
        return sessions.filter { it.startedAtMillis >= todayStart }.sumOf { it.steps }
    }

    fun computeCurrentStreakDays(
        sessions: List<WalkSession>,
        dailyGoalSteps: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (sessions.isEmpty()) return 0
        val stepsByDay = sessions.groupBy { startOfDayMillis(it.startedAtMillis) }
            .mapValues { entry -> entry.value.sumOf { it.steps } }

        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMillis)
        }
        var streak = 0
        val todayKey = cal.timeInMillis
        val todayMet = (stepsByDay[todayKey] ?: 0) >= dailyGoalSteps || sessions.any {
            startOfDayMillis(it.startedAtMillis) == todayKey && it.goalAchieved
        }
        if (!todayMet) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val dayKey = cal.timeInMillis
            val daySteps = stepsByDay[dayKey] ?: 0
            val anyGoalMet = sessions.any {
                startOfDayMillis(it.startedAtMillis) == dayKey && it.goalAchieved
            }
            if (daySteps >= dailyGoalSteps || anyGoalMet) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    fun buildDailySeries(
        sessions: List<WalkSession>,
        days: Int,
        dailyGoalSteps: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DayStepPoint> {
        val grouped = sessions.groupBy { startOfDayMillis(it.startedAtMillis) }
        val dayLetters = arrayOf("D", "L", "M", "X", "J", "V", "S")
        val monthsShort = arrayOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

        val points = mutableListOf<DayStepPoint>()
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMillis)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        for (i in 0 until days) {
            val dayStart = cal.timeInMillis
            val daySessions = grouped[dayStart].orEmpty()
            val totalSteps = daySessions.sumOf { it.steps }
            val totalDist = daySessions.sumOf { it.distanceMeters }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            val monthName = monthsShort[cal.get(Calendar.MONTH)]
            val label = when {
                days <= 7 -> dayLetters[dayOfWeek]
                days <= 14 -> "$dayOfMonth"
                i % 5 == 0 || i == days - 1 -> "$dayOfMonth"
                else -> ""
            }
            val fullLabel = "$dayOfMonth $monthName"
            points.add(
                DayStepPoint(
                    dayStartMillis = dayStart,
                    label = label,
                    fullDateLabel = fullLabel,
                    steps = totalSteps,
                    sessionsCount = daySessions.size,
                    distanceMeters = totalDist,
                    goalMet = totalSteps >= dailyGoalSteps && totalSteps > 0
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return points
    }

    fun computeBadges(
        sessions: List<WalkSession>,
        streakDays: Int,
        dailyGoalSteps: Int
    ): List<AchievementBadge> {
        val totalWalks = sessions.size
        val goalsMetCount = sessions.count { it.goalAchieved }
        val totalSteps = sessions.sumOf { it.steps }
        val maxDaySteps = sessions.groupBy { startOfDayMillis(it.startedAtMillis) }
            .values.maxOfOrNull { list -> list.sumOf { it.steps } } ?: 0

        return listOf(
            AchievementBadge(
                id = "first_walk",
                title = "Primer paso",
                subtitle = "Guarda tu primera caminata",
                unlocked = totalWalks >= 1,
                progressLabel = "${totalWalks.coerceAtMost(1)}/1"
            ),
            AchievementBadge(
                id = "first_goal",
                title = "Meta lograda",
                subtitle = "Completa el 100% de una meta",
                unlocked = goalsMetCount >= 1,
                progressLabel = "${goalsMetCount.coerceAtMost(1)}/1"
            ),
            AchievementBadge(
                id = "streak_3",
                title = "Racha de 3 días",
                subtitle = "Cumple metas 3 días seguidos",
                unlocked = streakDays >= 3,
                progressLabel = "${streakDays.coerceAtMost(3)}/3"
            ),
            AchievementBadge(
                id = "walks_7",
                title = "Constancia",
                subtitle = "Registra 7 caminatas",
                unlocked = totalWalks >= 7,
                progressLabel = "${totalWalks.coerceAtMost(7)}/7"
            ),
            AchievementBadge(
                id = "day_10k",
                title = "Día 10K",
                subtitle = "Alcanza 10.000 pasos en un día",
                unlocked = maxDaySteps >= 10_000,
                progressLabel = "${formatInt(maxDaySteps.coerceAtMost(10_000))}/10.000"
            ),
            AchievementBadge(
                id = "total_50k",
                title = "Explorador 50K",
                subtitle = "Suma 50.000 pasos en total",
                unlocked = totalSteps >= 50_000,
                progressLabel = "${formatInt(totalSteps.coerceAtMost(50_000))}/50.000"
            )
        )
    }
}
