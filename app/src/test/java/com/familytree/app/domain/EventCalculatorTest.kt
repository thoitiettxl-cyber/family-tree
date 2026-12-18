package com.familytree.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventCalculatorTest {

    @Test
    fun nextOccurrenceHandlesFeb29AndYearEnd() {
        assertEquals(
            LocalDate.of(2025, 2, 28),
            EventCalculator.nextOccurrence(2, 29, LocalDate.of(2025, 1, 15)),
        )
        assertEquals(
            LocalDate.of(2024, 2, 29),
            EventCalculator.nextOccurrence(2, 29, LocalDate.of(2024, 1, 15)),
        )
        assertEquals(
            LocalDate.of(2024, 2, 29),
            EventCalculator.nextOccurrence(2, 29, LocalDate.of(2024, 2, 29)),
        )
        assertEquals(
            LocalDate.of(2026, 2, 28),
            EventCalculator.nextOccurrence(2, 29, LocalDate.of(2025, 3, 1)),
        )
    }

    @Test
    fun nextOccurrenceRollsOverAfterPassing() {
        assertEquals(
            LocalDate.of(2025, 3, 10),
            EventCalculator.nextOccurrence(3, 10, LocalDate.of(2025, 3, 10)),
        )
        assertEquals(
            LocalDate.of(2026, 3, 10),
            EventCalculator.nextOccurrence(3, 10, LocalDate.of(2025, 3, 11)),
        )
        assertEquals(
            LocalDate.of(2026, 1, 1),
            EventCalculator.nextOccurrence(1, 1, LocalDate.of(2025, 12, 31)),
        )
    }

    @Test
    fun eventsFilterByLivingAndMonthDayAndSortDeterministically() {
        val today = LocalDate.of(2025, 6, 1)
        val graph = FamilyGraph.from(
            listOf(
                Person(
                    id = "b",
                    givenName = "B",
                    isLiving = true,
                    birth = PartialDate(1990, 6, 10),
                ),
                Person(
                    id = "a",
                    givenName = "A",
                    isLiving = true,
                    birth = PartialDate(2000, 6, 10),
                ),
                Person(
                    id = "todayBirthday",
                    givenName = "Today",
                    isLiving = true,
                    birth = PartialDate(1995, 6, 1),
                ),
                Person(
                    id = "yearOnly",
                    givenName = "YearOnly",
                    isLiving = true,
                    birth = PartialDate(1980),
                ),
                Person(
                    id = "noYear",
                    givenName = "NoYear",
                    isLiving = true,
                    birth = PartialDate(null, 6, 15),
                ),
                Person(
                    id = "deceased",
                    givenName = "Deceased",
                    isLiving = false,
                    birth = PartialDate(1950, 1, 1),
                    death = PartialDate(2020, 6, 1),
                ),
                Person(
                    id = "deceasedNoMd",
                    givenName = "NoMD",
                    isLiving = false,
                    death = PartialDate(2020),
                ),
                Person(
                    id = "rollover",
                    givenName = "Rollover",
                    isLiving = true,
                    birth = PartialDate(2000, 1, 1),
                ),
            ),
        )

        val events = EventCalculator.events(graph, today)

        val todayBirthday = events.single {
            it.personId == "todayBirthday" && it.type == EventType.BIRTHDAY
        }
        assertEquals(LocalDate.of(2025, 6, 1), todayBirthday.nextDate)
        assertEquals(30, todayBirthday.years)
        assertEquals(0L, todayBirthday.daysUntil)

        val deceasedMemorial = events.single {
            it.personId == "deceased" && it.type == EventType.MEMORIAL
        }
        assertEquals(LocalDate.of(2025, 6, 1), deceasedMemorial.nextDate)
        assertEquals(5, deceasedMemorial.years)
        assertEquals(0L, deceasedMemorial.daysUntil)
        assertTrue(events.none { it.personId == "deceased" && it.type == EventType.BIRTHDAY })

        val aEvent = events.single { it.personId == "a" }
        assertEquals(LocalDate.of(2025, 6, 10), aEvent.nextDate)
        assertEquals(25, aEvent.years)
        assertEquals(9L, aEvent.daysUntil)

        val bEvent = events.single { it.personId == "b" }
        assertEquals(35, bEvent.years)
        assertEquals(9L, bEvent.daysUntil)

        val noYear = events.single { it.personId == "noYear" }
        assertEquals(EventType.BIRTHDAY, noYear.type)
        assertEquals(LocalDate.of(2025, 6, 15), noYear.nextDate)
        assertNull(noYear.years)
        assertEquals(14L, noYear.daysUntil)

        val rollover = events.single { it.personId == "rollover" }
        assertEquals(LocalDate.of(2026, 1, 1), rollover.nextDate)
        assertEquals(26, rollover.years)

        assertTrue(events.none { it.personId == "yearOnly" })
        assertTrue(events.none { it.personId == "deceasedNoMd" })

        // Sorted by nextDate, then personId, then type.
        val expectedOrder = events.sortedWith(
            compareBy<FamilyEvent>({ it.nextDate }, { it.personId }, { it.type.ordinal }),
        )
        assertEquals(expectedOrder, events)
        val firstTwoSameDate = events.filter { it.nextDate == LocalDate.of(2025, 6, 10) }
        assertEquals(listOf("a", "b"), firstTwoSameDate.map { it.personId })
    }

    @Test
    fun samePersonBirthdayAndMemorialSameDateOrdersBirthdayFirst() {
        val today = LocalDate.of(2025, 1, 1)
        val graph = FamilyGraph.from(
            listOf(
                Person(
                    id = "p",
                    givenName = "P",
                    isLiving = true,
                    birth = PartialDate(1990, 5, 5),
                    death = PartialDate(2020, 5, 5),
                ),
            ),
        )
        val events = EventCalculator.events(graph, today)
        assertEquals(
            listOf(EventType.BIRTHDAY, EventType.MEMORIAL),
            events.map { it.type },
        )
    }

    @Test
    fun emptyGraphProducesNoEvents() {
        assertTrue(EventCalculator.events(FamilyGraph(), LocalDate.of(2025, 1, 1)).isEmpty())
    }
}
