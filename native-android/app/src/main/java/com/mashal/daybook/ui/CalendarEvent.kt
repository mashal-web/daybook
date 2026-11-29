package com.mashal.daybook.ui

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

internal data class PlannerEvent(
    val id: String,
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val details: String,
    val reminderMinutes: Int? = null,
    val externalUid: String? = null
)

internal object CalendarEventRules {
    fun overlaps(candidate: PlannerEvent, existing: PlannerEvent): Boolean {
        if (candidate.id == existing.id || candidate.date != existing.date) return false
        if (candidate.startTime.isBlank() || existing.startTime.isBlank()) return true
        val candidateStart = runCatching { LocalTime.parse(candidate.startTime) }.getOrNull() ?: return false
        val candidateEnd = runCatching { LocalTime.parse(candidate.endTime) }.getOrNull() ?: return false
        val existingStart = runCatching { LocalTime.parse(existing.startTime) }.getOrNull() ?: return false
        val existingEnd = runCatching { LocalTime.parse(existing.endTime) }.getOrNull() ?: return false
        return candidateStart < existingEnd && existingStart < candidateEnd
    }

    fun conflicts(candidate: PlannerEvent, existing: List<PlannerEvent>): List<PlannerEvent> =
        existing.filter { overlaps(candidate, it) }

    fun reminderEpochMillis(event: PlannerEvent, zone: ZoneId): Long? {
        val minutes = event.reminderMinutes?.takeIf { it > 0 } ?: return null
        val date = runCatching { LocalDate.parse(event.date) }.getOrNull() ?: return null
        val base = if (event.startTime.isBlank()) date.atTime(9, 0)
            else date.atTime(runCatching { LocalTime.parse(event.startTime) }.getOrNull() ?: return null)
        return base.minusMinutes(minutes.toLong()).atZone(zone).toInstant().toEpochMilli()
    }
}
