package com.familytree.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.familytree.app.R
import com.familytree.app.domain.EventCalculator
import com.familytree.app.domain.EventType
import com.familytree.app.domain.FamilyEvent
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.ui.theme.HeirloomCard
import com.familytree.app.ui.theme.HeirloomColors
import com.familytree.app.ui.theme.HeirloomPill
import com.familytree.app.ui.theme.HeirloomScreenHeader
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Composable
fun EventsScreen(
    graph: FamilyGraph,
    listState: LazyListState,
    bottomReserved: Dp,
    onPersonClick: (String) -> Unit,
) {
    val events = remember(graph) {
        EventCalculator.events(graph, LocalDate.now())
            .filter { graph.people.containsKey(it.personId) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        HeirloomScreenHeader(
            eyebrow = stringResource(R.string.scr_events_eyebrow),
            title = stringResource(R.string.scr_events_title),
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 18.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("events_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomReserved + 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (events.isEmpty()) {
                item {
                    HeirloomCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scr_events_empty),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = events,
                    key = { _, event -> "${event.personId}_${event.type.name}" },
                ) { index, event ->
                    EventCard(
                        event = event,
                        personName = graph.person(event.personId)?.let { personDisplayName(it) }
                            ?: stringResource(R.string.scr_unknown_person),
                        isNext = index == 0,
                        onClick = { onPersonClick(event.personId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    event: FamilyEvent,
    personName: String,
    isNext: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    val isBirthday = event.type == EventType.BIRTHDAY
    val typeLabel = stringResource(
        if (isBirthday) R.string.scr_event_birthday else R.string.scr_event_memorial,
    )
    val dateText = formatEventDate(context, event.nextDate)
    val countdownText = when {
        event.daysUntil <= 0L -> stringResource(R.string.scr_event_today)
        event.daysUntil == 1L -> stringResource(R.string.scr_event_tomorrow)
        else -> {
            val days = event.daysUntil.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            pluralStringResource(R.plurals.scr_days_until, days, days)
        }
    }
    val yearsText = event.years?.let { years ->
        if (isBirthday) {
            stringResource(R.string.scr_turns_years, years)
        } else {
            pluralStringResource(R.plurals.scr_years_since, years, years)
        }
    }
    val accentContainer = if (isBirthday) colors.secondaryContainer else colors.tertiaryContainer
    val accentContent = if (isBirthday) colors.onSecondaryContainer else colors.onTertiaryContainer
    val accentColor = if (isBirthday) colors.secondary else colors.tertiary
    val locale = Locale.getDefault()
    val monthLabel = event.nextDate.month.getDisplayName(JavaTextStyle.SHORT, locale).uppercase(locale)
    val dayLabel = event.nextDate.dayOfMonth.toString()

    HeirloomCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.personId}_${event.type.name.lowercase()}")
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        containerColor = if (isNext) colors.surface.copy(alpha = 0.94f) else colors.surface.copy(alpha = 0.86f),
        borderColor = if (isNext) HeirloomColors.Amber.copy(alpha = 0.85f) else colors.outlineVariant.copy(alpha = 0.55f),
        borderWidth = if (isNext) 1.5.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accentContainer),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentContent,
                    maxLines = 1,
                )
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = accentContent,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isBirthday) Icons.Filled.Cake else Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = personName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (yearsText != null) {
                    Text(
                        text = yearsText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            HeirloomPill(
                text = countdownText,
                containerColor = if (isNext) HeirloomColors.Amber else colors.surfaceVariant,
                contentColor = if (isNext) HeirloomColors.Ink else colors.onSurfaceVariant,
            )
        }
    }
}
