package com.familytree.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.familytree.app.R
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.Person
import com.familytree.app.domain.Relation
import com.familytree.app.ui.theme.HeirloomCard
import com.familytree.app.ui.theme.HeirloomScreenHeader

@Composable
fun PeopleScreen(
    graph: FamilyGraph,
    perspectiveId: String?,
    editorUnlocked: Boolean,
    listState: LazyListState,
    bottomReserved: Dp,
    onPersonClick: (String) -> Unit,
    onAddPerson: () -> Unit,
) {
    val people = remember(graph.people) {
        graph.people.values.sortedWith(
            compareBy<Person> { if (it.isPlaceholder) 1 else 0 }
                .thenBy { it.rawFullName().lowercase() }
                .thenBy { it.id },
        )
    }
    val count = people.size

    Column(modifier = Modifier.fillMaxSize()) {
        HeirloomScreenHeader(
            eyebrow = stringResource(R.string.scr_people_eyebrow),
            title = stringResource(R.string.scr_people_title),
            subtitle = pluralStringResource(R.plurals.scr_people_count, count, count),
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 18.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            trailing = {
                if (editorUnlocked) {
                    Button(
                        onClick = onAddPerson,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_person_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.scr_add_person))
                    }
                }
            },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("people_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomReserved + 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (people.isEmpty()) {
                item {
                    HeirloomCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scr_people_empty),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(items = people, key = { it.id }) { person ->
                    PersonRow(
                        person = person,
                        relation = relationToPerspective(graph, perspectiveId, person.id),
                        onClick = { onPersonClick(person.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonRow(
    person: Person,
    relation: Relation?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val yearSpan = formatYearSpan(context, person)
    val relationText = rememberPerspectiveRelationLabel(relation, person.sex)
    val shape = RoundedCornerShape(20.dp)
    val colors = MaterialTheme.colorScheme
    val isPlaceholder = person.isPlaceholder
    val accentColor = if (isPlaceholder) colors.outlineVariant else colors.secondary
    val nameColor = if (isPlaceholder) colors.onSurfaceVariant else colors.onSurface

    HeirloomCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .testTag("person_row_${person.id}")
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        containerColor = if (isPlaceholder) {
            colors.surfaceVariant.copy(alpha = 0.58f)
        } else {
            colors.surface.copy(alpha = 0.86f)
        },
        borderColor = colors.outlineVariant.copy(alpha = if (isPlaceholder) 0.40f else 0.55f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(40.dp)
                    .background(accentColor.copy(alpha = 0.85f), RoundedCornerShape(50)),
            )
            Spacer(Modifier.width(10.dp))
            PersonAvatar(
                person = person,
                size = 44.dp,
                initialStyle = MaterialTheme.typography.titleMedium,
                containerColor = if (isPlaceholder) colors.surfaceVariant else colors.primaryContainer,
                contentColor = if (isPlaceholder) colors.onSurfaceVariant else colors.onPrimaryContainer,
                ringColor = colors.outlineVariant.copy(alpha = 0.55f),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = personDisplayName(person),
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = if (isPlaceholder) FontStyle.Italic else FontStyle.Normal,
                    color = nameColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (yearSpan.isNotBlank()) {
                        Text(
                            text = yearSpan,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = relationText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPlaceholder) colors.onSurfaceVariant else colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
