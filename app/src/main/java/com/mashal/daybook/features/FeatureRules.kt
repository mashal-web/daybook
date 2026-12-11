package com.mashal.daybook.features

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

enum class RecurrenceFrequency { DAILY, WEEKLY, MONTHLY, YEARLY }

data class RecurrenceRule(
    val frequency: RecurrenceFrequency,
    val interval: Int = 1,
    val weekdays: Set<java.time.DayOfWeek> = emptySet(),
    val endsOn: LocalDate? = null
) {
    init {
        require(interval in 1..365) { "Recurrence interval must be between 1 and 365." }
        require(frequency != RecurrenceFrequency.WEEKLY || weekdays.isNotEmpty()) {
            "Select at least one weekday for a weekly recurrence."
        }
    }
}

/** Pure date rules shared by tasks, events and recurring budget schedules. */
object FeatureRules {
    fun occurrences(anchor: LocalDate, rule: RecurrenceRule, from: LocalDate, through: LocalDate): List<LocalDate> {
        if (through.isBefore(from) || rule.endsOn?.isBefore(from) == true) return emptyList()
        val end = rule.endsOn?.let { minOf(it, through) } ?: through
        if (end.isBefore(anchor)) return emptyList()
        return when (rule.frequency) {
            RecurrenceFrequency.DAILY -> generateSequence(anchor) { it.plusDays(rule.interval.toLong()) }
                .takeWhile { !it.isAfter(end) }.filter { !it.isBefore(from) }.toList()
            RecurrenceFrequency.WEEKLY -> {
                val firstWeek = anchor.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                val dates = mutableListOf<LocalDate>()
                var week = firstWeek
                while (!week.isAfter(end)) {
                    rule.weekdays.sortedBy { it.value }.forEach { day ->
                        val date = week.plusDays((day.value - 1).toLong())
                        val weeks = java.time.temporal.ChronoUnit.WEEKS.between(firstWeek, week)
                        if (weeks % rule.interval == 0L && !date.isBefore(anchor) && !date.isBefore(from) && !date.isAfter(end)) {
                            dates += date
                        }
                    }
                    week = week.plusWeeks(1)
                }
                dates
            }
            RecurrenceFrequency.MONTHLY -> monthlyOccurrences(anchor, rule.interval, from, end)
            RecurrenceFrequency.YEARLY -> generateSequence(0L) { it + rule.interval.toLong() }
                .map { anchor.plusYears(it) }.takeWhile { !it.isAfter(end) }
                .filter { !it.isBefore(from) }.toList()
        }
    }

    private fun monthlyOccurrences(anchor: LocalDate, interval: Int, from: LocalDate, end: LocalDate): List<LocalDate> =
        generateSequence(0L) { it + interval.toLong() }.map { anchor.plusMonths(it) }
            .takeWhile { !it.isAfter(end) }.filter { !it.isBefore(from) }.toList()

    fun currentStreak(completedDates: Set<LocalDate>, today: LocalDate): Int {
        var cursor = when {
            today in completedDates -> today
            today.minusDays(1) in completedDates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in completedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun bestStreak(completedDates: Set<LocalDate>): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        completedDates.sorted().forEach { date ->
            run = if (previous?.plusDays(1) == date) run + 1 else 1
            best = maxOf(best, run)
            previous = date
        }
        return best
    }

    fun weeklyHabitCompletions(completedDates: Set<LocalDate>, weekStart: LocalDate): Int =
        (0L..6L).count { weekStart.plusDays(it) in completedDates }

    fun attendancePercent(attended: Int, total: Int): Int {
        require(attended >= 0 && total >= 0 && attended <= total) { "Attendance counts are invalid." }
        return if (total == 0) 0 else (attended * 100.0 / total).toInt()
    }

    data class GradeBand(val minimumPercent: Double, val gradePoint: Double) {
        init {
            require(minimumPercent in 0.0..100.0 && gradePoint in 0.0..10.0)
        }
    }

    fun calculateGpa(scores: List<Pair<Double, Double>>, scale: List<GradeBand>): Double {
        require(scale.isNotEmpty()) { "A grading scale is required." }
        require(scale.map { it.minimumPercent }.distinct().size == scale.size) { "Grading thresholds must be unique." }
        require(scores.all { (percent, credits) -> percent in 0.0..100.0 && credits > 0.0 }) {
            "Scores must be 0–100 and credits must be positive."
        }
        val ordered = scale.sortedByDescending { it.minimumPercent }
        require(ordered.last().minimumPercent == 0.0) { "The grading scale must include a 0% threshold." }
        val totalCredits = scores.sumOf { it.second }
        if (totalCredits == 0.0) return 0.0
        return scores.sumOf { (percent, credits) ->
            (ordered.firstOrNull { percent >= it.minimumPercent }?.gradePoint ?: 0.0) * credits
        } / totalCredits
    }

    data class FocusSummary(val sessions: Int, val focusSeconds: Long, val averageSeconds: Long)

    fun focusSummary(startTimes: List<Long>, durationsSeconds: List<Long>, from: LocalDate, through: LocalDate, zone: ZoneId): FocusSummary {
        require(startTimes.size == durationsSeconds.size)
        require(durationsSeconds.all { it >= 0L })
        val values = startTimes.zip(durationsSeconds).filter { (startedAt, _) ->
            val date = Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()
            !date.isBefore(from) && !date.isAfter(through)
        }
        val total = values.sumOf { it.second }
        return FocusSummary(values.size, total, if (values.isEmpty()) 0L else total / values.size)
    }

    fun sleepDurationMinutes(start: ZonedDateTime, end: ZonedDateTime): Long {
        val minutes = java.time.Duration.between(start, end).toMinutes()
        require(minutes in 1..(24 * 60L)) { "Sleep duration must be between 1 minute and 24 hours." }
        return minutes
    }

    fun reminderInstant(date: LocalDate, time: LocalTime, zone: ZoneId, leadMinutes: Long): Instant {
        require(leadMinutes >= 0L)
        return date.atTime(time).atZone(zone).minusMinutes(leadMinutes).toInstant()
    }

    fun monthRange(month: YearMonth, zone: ZoneId): Pair<Long, Long> =
        month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() to
            month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
}
