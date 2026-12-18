package com.familytree.app.ui

import android.content.Context
import com.familytree.app.R
import com.familytree.app.domain.PartialDate
import com.familytree.app.domain.Person
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Locale-aware rendering of a possibly partial date. Returns "" for null/empty dates. */
fun formatPartialDate(context: Context, date: PartialDate?, approx: Boolean = true): String {
    if (date == null || date.isEmpty) return ""
    val locale = localeOf(context)
    val year = date.year
    val month = date.month
    val day = date.day
    val text = when {
        year != null && month != null && day != null -> {
            val localDate = date.toLocalDateOrNull()
            if (localDate != null) {
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(localDate)
            } else {
                formatMonthYear(context, locale, month, year)
            }
        }
        year != null && month != null -> formatMonthYear(context, locale, month, year)
        year == null && month != null && day != null -> formatMonthDay(context, locale, month, day)
        year != null -> year.toString()
        month != null -> Month.of(month).getDisplayName(TextStyle.SHORT, locale)
        day != null -> day.toString()
        else -> ""
    }
    return if (approx && date.approx) {
        context.getString(R.string.date_approx_format, text)
    } else {
        text
    }
}

/** Compact year span used on cards and tree nodes (e.g. "b. 1900", "1900–1980"). */
fun formatYearSpan(context: Context, person: Person): String {
    val birthYear = person.birth?.year
    val deathYear = person.death?.year
    return when {
        birthYear != null && deathYear != null ->
            context.getString(R.string.date_year_span, birthYear, deathYear)
        deathYear != null -> context.getString(R.string.date_died_year, deathYear)
        birthYear != null -> context.getString(R.string.date_born_year, birthYear)
        else -> ""
    }
}

/** Localized full date for upcoming events. */
fun formatEventDate(context: Context, date: LocalDate): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(localeOf(context))
        .format(date)

private fun localeOf(context: Context): Locale =
    context.resources.configuration.locales[0]

private fun formatMonthYear(context: Context, locale: Locale, month: Int, year: Int): String {
    val monthName = Month.of(month).getDisplayName(TextStyle.SHORT, locale)
    return context.getString(R.string.date_month_year, monthName, year)
}

private fun formatMonthDay(context: Context, locale: Locale, month: Int, day: Int): String {
    val monthName = Month.of(month).getDisplayName(TextStyle.SHORT, locale)
    return context.getString(R.string.date_month_day, monthName, day)
}
