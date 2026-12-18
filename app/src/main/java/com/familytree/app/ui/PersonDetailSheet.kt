package com.familytree.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familytree.app.R
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.FamilyValidator
import com.familytree.app.domain.Person
import com.familytree.app.domain.RelativeType
import com.familytree.app.ui.theme.HeirloomCard
import com.familytree.app.ui.theme.HeirloomColors
import com.familytree.app.ui.theme.HeirloomPill
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PersonDetailSheet(
    graph: FamilyGraph,
    person: Person,
    perspectiveId: String?,
    editorUnlocked: Boolean,
    onClose: () -> Unit,
    onSelectPerson: (String) -> Unit,
    onViewInTree: (String) -> Unit,
    onSetPerspective: (String) -> Unit,
    onEdit: (Person) -> Unit,
    onAddRelative: (Person, RelativeType) -> Unit,
    onDelete: (Person) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val relation = remember(graph, perspectiveId, person.id) {
        relationToPerspective(graph, perspectiveId, person.id)
    }
    val relationText = rememberPerspectiveRelationLabel(relation, person.sex)
    val displayName = personDisplayName(person)
    val birthText = person.birth?.let { formatPartialDate(context, it) }
    val deathText = person.death?.let { formatPartialDate(context, it) }
    val age = person.birth?.year?.let { birthYear ->
        if (person.isLiving) {
            LocalDate.now().year - birthYear
        } else {
            person.death?.year?.let { deathYear -> deathYear - birthYear }
        }
    }?.takeIf { it in 0..150 }
    val warningKinds = remember(graph, person.id) {
        FamilyValidator.warningsForPersons(graph, setOf(person.id)).map { it.kind }.distinct()
    }
    val parents = remember(graph, person.id) { graph.parentsOf(person.id).distinctBy { it.id } }
    val partners = remember(graph, person.id) {
        graph.partnerIds(person.id).mapNotNull { graph.person(it) }.distinctBy { it.id }
    }
    val children = remember(graph, person.id) { graph.childrenOf(person.id).distinctBy { it.id } }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_sheet")
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val heroShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = heroShape,
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    PersonAvatar(
                        person = person,
                        size = 68.dp,
                        initialStyle = MaterialTheme.typography.headlineMedium,
                        containerColor = if (person.isLiving) {
                            HeirloomColors.Amber
                        } else {
                            HeirloomColors.Mint.copy(alpha = 0.92f)
                        },
                        contentColor = HeirloomColors.Ink,
                        ringColor = HeirloomColors.Cream.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!person.nickname.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.scr_detail_nickname, person.nickname),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        HeirloomPill(
                            text = relationText,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("detail_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.scr_close),
                        )
                    }
                }
            }

            HeirloomCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InfoTile(
                            label = stringResource(R.string.scr_detail_sex),
                            value = sexLabel(person.sex),
                            modifier = Modifier.weight(1f),
                        )
                        InfoTile(
                            label = stringResource(R.string.scr_detail_status),
                            value = stringResource(
                                if (person.isLiving) R.string.scr_detail_living else R.string.scr_detail_deceased,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (birthText != null || deathText != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (birthText != null) {
                                InfoTile(
                                    label = stringResource(R.string.scr_detail_born),
                                    value = birthText,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (deathText != null) {
                                InfoTile(
                                    label = stringResource(R.string.scr_detail_died),
                                    value = deathText,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    if (age != null) {
                        Text(
                            text = stringResource(R.string.scr_detail_age, age),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (!person.restingPlace.isNullOrBlank()) {
                        InfoTile(
                            label = stringResource(R.string.scr_detail_resting_place),
                            value = person.restingPlace,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (person.bio.isNotBlank()) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.scr_detail_bio),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = person.bio,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            if (warningKinds.isNotEmpty()) {
                HeirloomCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.90f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.scr_detail_warnings_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            warningKinds.forEach { kind ->
                                Text(
                                    text = warningLabel(kind),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }

            FamilySection(
                title = stringResource(R.string.scr_detail_parents),
                people = parents,
                onSelectPerson = onSelectPerson,
            )
            FamilySection(
                title = stringResource(R.string.scr_detail_partners),
                people = partners,
                onSelectPerson = onSelectPerson,
            )
            FamilySection(
                title = stringResource(R.string.scr_detail_children),
                people = children,
                onSelectPerson = onSelectPerson,
            )

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = { onViewInTree(person.id) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("detail_view_in_tree"),
            ) {
                Text(stringResource(R.string.scr_detail_view_in_tree))
            }
            OutlinedButton(
                onClick = { onSetPerspective(person.id) },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("detail_set_perspective"),
            ) {
                Text(stringResource(R.string.scr_detail_set_perspective))
            }

            if (editorUnlocked) {
                Button(
                    onClick = { onEdit(person) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("detail_edit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scr_detail_edit))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onAddRelative(person, RelativeType.PARENT) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_add_parent"),
                    ) {
                        Text(
                            text = stringResource(R.string.scr_detail_add_parent),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp,
                        )
                    }
                    OutlinedButton(
                        onClick = { onAddRelative(person, RelativeType.SPOUSE) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_add_spouse"),
                    ) {
                        Text(
                            text = stringResource(R.string.scr_detail_add_spouse),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onAddRelative(person, RelativeType.CHILD) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_add_child"),
                    ) {
                        Text(
                            text = stringResource(R.string.scr_detail_add_child),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp,
                        )
                    }
                    OutlinedButton(
                        onClick = { onAddRelative(person, RelativeType.SIBLING) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_add_sibling"),
                    ) {
                        Text(
                            text = stringResource(R.string.scr_detail_add_sibling),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp,
                        )
                    }
                }
                Button(
                    onClick = { onDelete(person) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("detail_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scr_detail_delete))
                }
            }
        }
    }
}

@Composable
private fun InfoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun FamilySection(
    title: String,
    people: List<Person>,
    onSelectPerson: (String) -> Unit,
) {
    if (people.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            HeirloomCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                Column {
                    people.forEachIndexed { index, other ->
                        if (index > 0) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectPerson(other.id) }
                                .padding(vertical = 9.dp, horizontal = 12.dp)
                                .testTag("detail_family_${other.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PersonAvatar(
                                person = other,
                                size = 32.dp,
                                initialStyle = MaterialTheme.typography.labelLarge,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = personDisplayName(other),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
