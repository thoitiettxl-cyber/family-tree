package com.familytree.app.domain

import java.time.LocalDate
import java.time.Year

enum class Sex { MALE, FEMALE, OTHER, UNKNOWN }

enum class LinkKind { BIOLOGICAL, ADOPTIVE, STEP }

enum class UnionKind { MARRIED, PARTNER, FORMER }

data class PartialDate(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null,
    val approx: Boolean = false,
) : Comparable<PartialDate> {

    val hasYearMonthDay: Boolean get() = year != null && month != null && day != null
    val hasMonthDay: Boolean get() = month != null && day != null
    val isEmpty: Boolean get() = year == null && month == null && day == null

    fun isValid(): Boolean {
        if (year != null && year !in 1..9999) return false
        if (month != null && month !in 1..12) return false
        if (day != null && day !in 1..31) return false
        if (month != null && day != null) {
            val maxDay = when (month) {
                2 -> when {
                    year != null -> if (Year.isLeap(year.toLong())) 29 else 28
                    else -> 29
                }
                4, 6, 9, 11 -> 30
                else -> 31
            }
            if (day > maxDay) return false
        }
        return true
    }

    fun toLocalDateOrNull(): LocalDate? {
        if (!hasYearMonthDay || !isValid()) return null
        return LocalDate.of(year!!, month!!, day!!)
    }

    /**
     * Display sort order: year, then month, then day; null fields sort last.
     */
    override fun compareTo(other: PartialDate): Int {
        compareNullableLast(year, other.year).let { if (it != 0) return it }
        compareNullableLast(month, other.month).let { if (it != 0) return it }
        compareNullableLast(day, other.day).let { if (it != 0) return it }
        return approx.compareTo(other.approx)
    }

    /**
     * Chronological comparison using only fields known on both sides.
     * Returns null when neither side has a year. Returns 0 when known fields are equal
     * or when the missing fields prevent a definite ordering.
     */
    fun compareChronologically(other: PartialDate): Int? {
        val ya = year ?: return null
        val yb = other.year ?: return null
        if (ya != yb) return ya.compareTo(yb)
        val ma = month
        val mb = other.month
        if (ma != null && mb != null && ma != mb) return ma.compareTo(mb)
        val da = day
        val db = other.day
        if (da != null && db != null && da != db) return da.compareTo(db)
        return 0
    }

    private fun compareNullableLast(a: Int?, b: Int?): Int = when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        else -> a.compareTo(b)
    }
}

data class Person(
    val id: String,
    val givenName: String,
    val familyName: String? = null,
    val nickname: String? = null,
    val sex: Sex = Sex.UNKNOWN,
    val birth: PartialDate? = null,
    val death: PartialDate? = null,
    val isLiving: Boolean = true,
    val photoPath: String? = null,
    val bio: String = "",
    val restingPlace: String? = null,
    val isPlaceholder: Boolean = false,
) {
    fun rawFullName(): String = listOfNotNull(
        givenName.takeIf { it.isNotBlank() },
        familyName?.takeIf { it.isNotBlank() },
    ).joinToString(" ")
}

data class ParentLink(
    val childId: String,
    val parentId: String,
    val kind: LinkKind = LinkKind.BIOLOGICAL,
)

data class Union(
    val id: String,
    val aId: String,
    val bId: String,
    val kind: UnionKind = UnionKind.MARRIED,
    val start: PartialDate? = null,
    val end: PartialDate? = null,
)
