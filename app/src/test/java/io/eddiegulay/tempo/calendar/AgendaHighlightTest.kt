package io.eddiegulay.tempo.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaHighlightTest {

    private val min = 60_000L
    private val now = 1_000_000 * min
    private val todayEnd = now + 10 * 60 * min

    private fun event(id: Long, begin: Long, end: Long, allDay: Boolean = false) = CalendarEvent(
        eventId = id,
        title = "e$id",
        begin = begin,
        end = end,
        allDay = allDay,
        location = null,
        calendarId = 1,
        calendarName = "c",
        color = 0,
        recurring = false,
        writable = true,
    )

    @Test
    fun `a running timed event wins over an all-day one and names what follows today`() {
        val holiday = event(1, now - 9 * 60 * min, now + 15 * 60 * min, allDay = true)
        val meeting = event(2, now - 10 * min, now + 20 * min)
        val lunch = event(3, now + 60 * min, now + 120 * min)
        val h = agendaHighlight(listOf(holiday, meeting, lunch), now, todayEnd)
        assertEquals(AgendaHighlight.Now(meeting, then = lunch), h)
    }

    @Test
    fun `the follow-on is dropped when it is not today`() {
        val meeting = event(2, now - 10 * min, now + 20 * min)
        val tomorrow = event(3, todayEnd + 60 * min, todayEnd + 120 * min)
        assertEquals(AgendaHighlight.Now(meeting, then = null), agendaHighlight(listOf(meeting, tomorrow), now, todayEnd))
    }

    @Test
    fun `of two overlapping meetings the later-started one is current`() {
        val long = event(1, now - 60 * min, now + 60 * min)
        val short = event(2, now - 5 * min, now + 25 * min)
        val h = agendaHighlight(listOf(long, short), now, todayEnd) as AgendaHighlight.Now
        assertEquals(short, h.event)
    }

    @Test
    fun `with nothing running the next timed event is offered`() {
        val past = event(1, now - 120 * min, now - 60 * min)
        val holiday = event(2, now - 60 * min, now + 60 * min, allDay = true)
        val next = event(3, now + 30 * min, now + 90 * min)
        assertEquals(AgendaHighlight.Next(next), agendaHighlight(listOf(past, holiday, next), now, todayEnd))
    }

    @Test
    fun `an all-day event is the fallback, and nothing at all is null`() {
        val holiday = event(2, now - 60 * min, now + 60 * min, allDay = true)
        assertEquals(AgendaHighlight.Today(holiday), agendaHighlight(listOf(holiday), now, todayEnd))
        assertNull(agendaHighlight(emptyList(), now, todayEnd))
        assertNull(agendaHighlight(listOf(event(1, now - 90 * min, now - 30 * min)), now, todayEnd))
    }

    @Test
    fun `minutes round up and progress is clamped`() {
        assertEquals(1, minutesUntil(now + 1, now))
        assertEquals(0, minutesUntil(now - 1, now))
        assertEquals(20, minutesUntil(now + 20 * min, now))
        val e = event(1, now - 10 * min, now + 30 * min)
        assertEquals(0.25f, elapsedFraction(e, now), 0.0001f)
        assertTrue(elapsedFraction(e, now + 999 * min) == 1f)
    }
}
