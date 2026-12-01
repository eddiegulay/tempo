package io.eddiegulay.tempo.calendar

/**
 * The one event 予定's top card is about: what to be doing **now**, or what to get ready for.
 *
 * Home's corner uses a simpler rule ("first event not yet ended"), and that rule lets an all-day
 * holiday own the slot from midnight to midnight, hiding the meeting at ten. A card whose whole job
 * is "what now" has to rank by how much the event asks of the next hour:
 *
 * 1. a timed event running right now ([Now]);
 * 2. else the next timed event that has not started ([Next]);
 * 3. else an all-day event covering today ([Today]).
 *
 * Nothing qualifies → null, and the page draws no card rather than an empty one.
 */
sealed interface AgendaHighlight {
    val event: CalendarEvent

    /** Running now. [then] is the next timed event *today* after this one, if any. */
    data class Now(override val event: CalendarEvent, val then: CalendarEvent?) : AgendaHighlight

    data class Next(override val event: CalendarEvent) : AgendaHighlight

    data class Today(override val event: CalendarEvent) : AgendaHighlight
}

/**
 * @param events the agenda as the provider returned it, sorted by start.
 * @param todayEndMillis local midnight at the end of today, which bounds [AgendaHighlight.Now.then].
 */
fun agendaHighlight(events: List<CalendarEvent>, nowMillis: Long, todayEndMillis: Long): AgendaHighlight? {
    val timed = events.filter { !it.allDay }.sortedBy { it.begin }

    // Of two overlapping meetings, the one that started last is the one you just walked into.
    val ongoing = timed.filter { it.isOngoing(nowMillis) }.maxByOrNull { it.begin }
    if (ongoing != null) {
        val then = timed.firstOrNull { it.key != ongoing.key && it.begin > nowMillis }
            ?.takeIf { it.begin < todayEndMillis }
        return AgendaHighlight.Now(ongoing, then)
    }

    timed.firstOrNull { it.begin > nowMillis }?.let { return AgendaHighlight.Next(it) }

    events.firstOrNull { it.allDay && it.isOngoing(nowMillis) }?.let { return AgendaHighlight.Today(it) }
    return null
}

/** 0..1 through a running event — the hero's progress line. */
fun elapsedFraction(event: CalendarEvent, nowMillis: Long): Float {
    val span = event.end - event.begin
    if (span <= 0) return 1f
    return ((nowMillis - event.begin).toFloat() / span).coerceIn(0f, 1f)
}

/** Whole minutes from [nowMillis] to [atMillis], rounded **up**: "in 0 minutes" is never true until it is. */
fun minutesUntil(atMillis: Long, nowMillis: Long): Int {
    val ms = atMillis - nowMillis
    if (ms <= 0) return 0
    return ((ms + 59_999) / 60_000).toInt()
}
