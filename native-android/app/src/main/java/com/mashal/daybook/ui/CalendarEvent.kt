package com.mashal.daybook.ui

import java.time.LocalDate
import java.time.LocalTime

internal data class PlannerEvent(
    val id: String,
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val details: String,
    val reminderMinutes: Int? = null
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
}
