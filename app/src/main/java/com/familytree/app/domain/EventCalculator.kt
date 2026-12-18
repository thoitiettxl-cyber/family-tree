package com.familytree.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class EventType {
    BIRTHDAY,
    MEMORIAL,
}

data class FamilyEvent(
    val personId: String,
    val type: EventType,
    val nextDate: LocalDate,
    val years: Int?,
    val daysUntil: Long,
)

object EventCalculator {

    fun nextOccurrence(month: Int, day: Int, today: LocalDate): LocalDate {
        fun occurrenceIn(year: Int): LocalDate {
            val yearMonth = YearMonth.of(year, month)
            val safeDay = minOf(day, yearMonth.lengthOfMonth())
            return LocalDate.of(year, month, safeDay)
        }

        val thisYear = occurrenceIn(today.year)
        return if (thisYear.isBefore(today)) occurrenceIn(today.year + 1) else thisYear
    }

    fun events(graph: FamilyGraph, today: LocalDate): List<FamilyEvent> {
        val result = mutableListOf<FamilyEvent>()
        for (person in graph.people.values) {
            val birth = person.birth
            if (person.isLiving && birth != null && birth.hasMonthDay) {
                val month = birth.month!!
                val day = birth.day!!
                val nextDate = nextOccurrence(month, day, today)
                result.add(
                    FamilyEvent(
                        personId = person.id,
                        type = EventType.BIRTHDAY,
                        nextDate = nextDate,
                        years = birth.year?.let { nextDate.year - it },
                        daysUntil = ChronoUnit.DAYS.between(today, nextDate),
                    ),
                )
            }

            val death = person.death
            if (death != null && death.hasMonthDay) {
                val month = death.month!!
                val day = death.day!!
                val nextDate = nextOccurrence(month, day, today)
                result.add(
                    FamilyEvent(
                        personId = person.id,
                        type = EventType.MEMORIAL,
                        nextDate = nextDate,
                        years = death.year?.let { nextDate.year - it },
                        daysUntil = ChronoUnit.DAYS.between(today, nextDate),
                    ),
                )
            }
        }
        return result.sortedWith(
            compareBy<FamilyEvent>({ it.nextDate }, { it.personId }, { it.type.ordinal }),
        )
    }
}
