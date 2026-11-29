package com.mashal.daybook.ui

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

internal data class CalendarIcsImport(
    val events: List<PlannerEvent>,
    val skippedUnsupported: Int
)

internal data class CalendarMergeResult(
    val events: List<PlannerEvent>,
    val added: Int,
    val updated: Int
)

internal object CalendarIcsCodec {
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_EVENTS = 5000
    private val dateFormat = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val dateTimeFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val utcFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

    fun export(events: List<PlannerEvent>, zone: ZoneId, now: LocalDateTime = LocalDateTime.now(zone)): String {
        require(events.size <= MAX_EVENTS) { "Calendar export is limited to $MAX_EVENTS events at a time." }
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Daybook//Calendar 1.0//EN", "CALSCALE:GREGORIAN")
        events.forEach { event ->
            val date = LocalDate.parse(event.date)
            val uid = event.externalUid?.takeIf { it.isNotBlank() } ?: "${event.id}@daybook.local"
            lines += "BEGIN:VEVENT"
            lines += "UID:${escape(uid)}"
            lines += "DTSTAMP:${utcFormat.format(now.atZone(zone).withZoneSameInstant(ZoneOffset.UTC))}"
            if (event.startTime.isBlank()) {
                lines += "DTSTART;VALUE=DATE:${dateFormat.format(date)}"
                lines += "DTEND;VALUE=DATE:${dateFormat.format(date.plusDays(1))}"
            } else {
                val start = date.atTime(java.time.LocalTime.parse(event.startTime)).atZone(zone).withZoneSameInstant(ZoneOffset.UTC)
                val endTime = event.endTime.takeIf { it.isNotBlank() }?.let(java.time.LocalTime::parse)
                    ?: java.time.LocalTime.parse(event.startTime).plusHours(1)
                val end = date.atTime(endTime).atZone(zone).withZoneSameInstant(ZoneOffset.UTC)
                require(end.isAfter(start)) { "Event '${event.title}' has an invalid time range." }
                lines += "DTSTART:${utcFormat.format(start)}"
                lines += "DTEND:${utcFormat.format(end)}"
            }
            lines += "SUMMARY:${escape(event.title)}"
            if (event.details.isNotBlank()) lines += "DESCRIPTION:${escape(event.details)}"
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n") { fold(it) } + "\r\n"
    }

    fun import(text: String, zone: ZoneId): CalendarIcsImport {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "Calendar file is larger than 2 MB." }
        val unfolded = mutableListOf<String>()
        text.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { line ->
            if ((line.startsWith(" ") || line.startsWith("\t")) && unfolded.isNotEmpty()) {
                unfolded[unfolded.lastIndex] += line.drop(1)
            } else if (line.isNotEmpty()) unfolded += line
        }
        require(unfolded.any { it.equals("BEGIN:VCALENDAR", true) } &&
            unfolded.any { it.equals("END:VCALENDAR", true) }) { "This is not a valid iCalendar file." }

        val imported = mutableListOf<PlannerEvent>()
        var skipped = 0
        var current = linkedMapOf<String, Property>()
        var inEvent = false
        unfolded.forEach { line ->
            when {
                line.equals("BEGIN:VEVENT", true) -> {
                    if (inEvent) throw IllegalArgumentException("Nested calendar events are invalid.")
                    inEvent = true
                    current = linkedMapOf()
                }
                line.equals("END:VEVENT", true) && inEvent -> {
                    val event = runCatching { parseEvent(current, zone) }.getOrNull()
                    if (event == null) skipped++ else imported += event
                    if (imported.size + skipped > MAX_EVENTS) throw IllegalArgumentException("Calendar import is limited to $MAX_EVENTS events.")
                    inEvent = false
                }
                inEvent -> parseProperty(line)?.let { current[it.name] = it }
            }
        }
        require(!inEvent) { "The calendar file contains an unfinished event." }
        require(imported.isNotEmpty() || skipped > 0) { "No calendar events were found in this file." }
        return CalendarIcsImport(imported, skipped)
    }

    fun merge(existing: List<PlannerEvent>, incoming: List<PlannerEvent>): CalendarMergeResult {
        val merged = existing.toMutableList()
        var added = 0
        var updated = 0
        incoming.forEach { candidate ->
            val match = candidate.externalUid?.let { uid -> merged.indexOfFirst { it.externalUid == uid } } ?: -1
            if (match >= 0) {
                val previous = merged[match]
                merged[match] = previous.copy(
                    title = candidate.title, date = candidate.date, startTime = candidate.startTime,
                    endTime = candidate.endTime, details = candidate.details
                )
                updated++
            } else if (merged.none { it.id == candidate.id }) {
                merged += candidate
                added++
            }
        }
        return CalendarMergeResult(merged, added, updated)
    }

    private data class Property(val name: String, val parameters: Map<String, String>, val value: String)

    private fun parseProperty(line: String): Property? {
        val separator = line.indexOf(':')
        if (separator <= 0) return null
        val parts = line.substring(0, separator).split(';')
        val parameters = parts.drop(1).mapNotNull { part ->
            val equals = part.indexOf('=')
            if (equals <= 0) null else part.substring(0, equals).uppercase() to part.substring(equals + 1).trim('"')
        }.toMap()
        return Property(parts.first().uppercase(), parameters, line.substring(separator + 1))
    }

    private data class Temporal(val date: LocalDate, val time: java.time.LocalTime?, val allDay: Boolean)

    private fun parseTemporal(property: Property, zone: ZoneId): Temporal {
        val value = property.value
        val allDay = property.parameters["VALUE"].equals("DATE", true) || value.length == 8
        if (allDay) return Temporal(LocalDate.parse(value, dateFormat), null, true)
        val utc = value.endsWith("Z", true)
        val local = LocalDateTime.parse(value.removeSuffix("Z").removeSuffix("z"), dateTimeFormat)
        val sourceZone = when {
            utc -> ZoneOffset.UTC
            property.parameters["TZID"] != null -> ZoneId.of(property.parameters.getValue("TZID"))
            else -> zone
        }
        val localAtZone = local.atZone(sourceZone).withZoneSameInstant(zone)
        return Temporal(localAtZone.toLocalDate(), localAtZone.toLocalTime().withSecond(0).withNano(0), false)
    }

    private fun parseEvent(properties: Map<String, Property>, zone: ZoneId): PlannerEvent? {
        if ("RRULE" in properties || "RECURRENCE-ID" in properties) return null
        val startProperty = properties["DTSTART"] ?: return null
        val start = runCatching { parseTemporal(startProperty, zone) }.getOrNull() ?: return null
        val end = if ("DTEND" in properties) {
            runCatching { parseTemporal(properties.getValue("DTEND"), zone) }.getOrNull() ?: return null
        } else null
        val allDay = start.allDay
        if (end != null && end.allDay != allDay) return null
        val endDate = end?.date ?: if (allDay) start.date.plusDays(1) else start.date
        if (allDay) {
            if (endDate != start.date.plusDays(1)) return null
        } else if (endDate != start.date) return null

        val title = properties["SUMMARY"]?.value?.let(::unescape)?.trim().orEmpty()
        if (title.isBlank()) return null
        val startTime = start.time?.format(DateTimeFormatter.ofPattern("HH:mm")).orEmpty()
        val endTime = if (allDay) "" else end?.time?.format(DateTimeFormatter.ofPattern("HH:mm"))
            ?: start.time?.plusHours(1)?.format(DateTimeFormatter.ofPattern("HH:mm")).orEmpty()
        if (!allDay && (startTime.isBlank() || endTime.isBlank() || endTime <= startTime)) return null

        val description = properties["DESCRIPTION"]?.value?.let(::unescape).orEmpty()
        val uid = properties["UID"]?.value?.let(::unescape)?.takeIf { it.isNotBlank() }
            ?: "daybook-import:" + listOf(title, start.date, startTime, endTime, description).joinToString("|")
        val id = UUID.nameUUIDFromBytes(("daybook-ics:" + uid).toByteArray(Charsets.UTF_8)).toString()
        return PlannerEvent(id, title, start.date.toString(), startTime, endTime, description, null, uid)
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "\\n")
        .replace(";", "\\;").replace(",", "\\,")

    private fun unescape(value: String): String {
        val result = StringBuilder()
        var index = 0
        while (index < value.length) {
            if (value[index] == '\\' && index + 1 < value.length) {
                index++
                result.append(when (value[index]) { 'n', 'N' -> '\n'; else -> value[index] })
            } else result.append(value[index])
            index++
        }
        return result.toString()
    }

    private fun fold(line: String): String {
        if (line.length <= 73) return line
        return line.chunked(73).mapIndexed { index, part -> if (index == 0) part else " $part" }.joinToString("\r\n")
    }
}
