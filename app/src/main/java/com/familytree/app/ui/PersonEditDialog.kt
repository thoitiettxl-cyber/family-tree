package com.familytree.app.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.familytree.app.R
import com.familytree.app.data.PhotoStore
import com.familytree.app.domain.LinkBlockReason
import com.familytree.app.domain.LinkKind
import com.familytree.app.domain.PartialDate
import com.familytree.app.domain.Person
import com.familytree.app.domain.RelativeType
import com.familytree.app.domain.Sex
import com.familytree.app.domain.UnionKind
import java.util.UUID
import kotlinx.coroutines.launch

sealed interface PersonEditSaveResult {
    data object Saved : PersonEditSaveResult
    data class Blocked(val reason: LinkBlockReason) : PersonEditSaveResult
    data class Failed(val message: String? = null) : PersonEditSaveResult
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PersonEditDialog(
    initialPerson: Person?,
    relativeType: RelativeType?,
    basePersonName: String?,
    photoStore: PhotoStore,
    onDismiss: () -> Unit,
    onSave: suspend (Person, LinkKind, UnionKind) -> PersonEditSaveResult,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var givenName by remember { mutableStateOf(initialPerson?.givenName.orEmpty()) }
    var familyName by remember { mutableStateOf(initialPerson?.familyName.orEmpty()) }
    var nickname by remember { mutableStateOf(initialPerson?.nickname.orEmpty()) }
    var sex by remember { mutableStateOf(initialPerson?.sex ?: Sex.UNKNOWN) }
    var isLiving by remember { mutableStateOf(initialPerson?.isLiving ?: true) }
    var birthYear by remember { mutableStateOf(initialPerson?.birth?.year?.toString().orEmpty()) }
    var birthMonth by remember { mutableStateOf(initialPerson?.birth?.month?.toString().orEmpty()) }
    var birthDay by remember { mutableStateOf(initialPerson?.birth?.day?.toString().orEmpty()) }
    var birthApprox by remember { mutableStateOf(initialPerson?.birth?.approx ?: false) }
    var deathYear by remember { mutableStateOf(initialPerson?.death?.year?.toString().orEmpty()) }
    var deathMonth by remember { mutableStateOf(initialPerson?.death?.month?.toString().orEmpty()) }
    var deathDay by remember { mutableStateOf(initialPerson?.death?.day?.toString().orEmpty()) }
    var deathApprox by remember { mutableStateOf(initialPerson?.death?.approx ?: false) }
    var restingPlace by remember { mutableStateOf(initialPerson?.restingPlace.orEmpty()) }
    var bio by remember { mutableStateOf(initialPerson?.bio.orEmpty()) }
    var photoPath by remember { mutableStateOf(initialPerson?.photoPath) }
    var linkKind by remember { mutableStateOf(LinkKind.BIOLOGICAL) }
    var unionKind by remember { mutableStateOf(UnionKind.MARRIED) }

    var givenError by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf(false) }
    var photoBusy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            photoError = false
            photoBusy = true
            scope.launch {
                val imported = runCatching { photoStore.importFromUri(uri) }.getOrNull()
                photoBusy = false
                if (imported != null) {
                    photoPath = imported
                } else {
                    photoError = true
                }
            }
        }
    }

    val parsedBirth = parsePartialDate(birthYear, birthMonth, birthDay, birthApprox)
    val birthInvalid = parsedBirth != null && !parsedBirth.isValid()
    val parsedDeath = parsePartialDate(deathYear, deathMonth, deathDay, deathApprox)
    val deathInvalid = !isLiving && parsedDeath != null && !parsedDeath.isValid()

    val titleRes = when {
        initialPerson != null -> R.string.scr_edit_title_edit
        relativeType == RelativeType.PARENT -> R.string.scr_edit_title_add_parent
        relativeType == RelativeType.SPOUSE -> R.string.scr_edit_title_add_spouse
        relativeType == RelativeType.CHILD -> R.string.scr_edit_title_add_child
        relativeType == RelativeType.SIBLING -> R.string.scr_edit_title_add_sibling
        else -> R.string.scr_edit_title_add
    }

    fun submit() {
        saveError = null
        val trimmedGiven = givenName.trim()
        val wasPlaceholder = initialPerson?.isPlaceholder == true
        if (!wasPlaceholder && trimmedGiven.isEmpty()) {
            givenError = true
            return
        }
        if (birthInvalid || deathInvalid) return

        val placeholder = wasPlaceholder && trimmedGiven.isEmpty()
        val person = Person(
            id = initialPerson?.id ?: UUID.randomUUID().toString(),
            givenName = trimmedGiven,
            familyName = familyName.trim().takeIf { it.isNotEmpty() },
            nickname = nickname.trim().takeIf { it.isNotEmpty() },
            sex = sex,
            birth = parsedBirth?.takeIf { !it.isEmpty },
            death = if (isLiving) null else parsedDeath?.takeIf { !it.isEmpty },
            isLiving = isLiving,
            photoPath = photoPath,
            bio = bio.trim(),
            restingPlace = restingPlace.trim().takeIf { it.isNotEmpty() },
            isPlaceholder = placeholder,
        )
        saving = true
        scope.launch {
            val result = try {
                onSave(person, linkKind, unionKind)
            } catch (t: Throwable) {
                PersonEditSaveResult.Failed(context.getString(R.string.scr_error_save_failed))
            }
            saving = false
            when (result) {
                PersonEditSaveResult.Saved -> onDismiss()
                is PersonEditSaveResult.Blocked -> saveError = blockReasonMessage(context, result.reason)
                is PersonEditSaveResult.Failed ->
                    saveError = result.message ?: context.getString(R.string.scr_error_save_failed)
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true }
                .imePadding()
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)),
                tonalElevation = 0.dp,
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier
                        .testTag("edit_dialog")
                        .heightIn(max = 680.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = 30.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(50),
                                ),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            if (relativeType != null && !basePersonName.isNullOrBlank()) {
                                Text(
                                    text = stringResource(R.string.scr_edit_for, basePersonName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    EditSectionHeader(stringResource(R.string.scr_edit_section_identity))

                    HeirloomField(
                        value = givenName,
                        onValueChange = { value ->
                            givenName = value
                            if (givenError && value.isNotBlank()) givenError = false
                        },
                        label = stringResource(R.string.scr_field_given_name),
                        modifier = Modifier.testTag("field_given_name"),
                        isError = givenError,
                    )
                    if (givenError) {
                        Text(
                            text = stringResource(R.string.scr_error_given_name_required),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    HeirloomField(
                        value = familyName,
                        onValueChange = { familyName = it },
                        label = stringResource(R.string.scr_field_family_name),
                        modifier = Modifier.testTag("field_family_name"),
                    )
                    HeirloomField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = stringResource(R.string.scr_field_nickname),
                        modifier = Modifier.testTag("field_nickname"),
                    )

                    Text(
                        text = stringResource(R.string.scr_field_sex),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectorChip(
                            selected = sex == Sex.MALE,
                            onClick = { sex = Sex.MALE },
                            label = stringResource(R.string.scr_sex_male),
                            tag = "sex_male",
                            modifier = Modifier.weight(1f),
                        )
                        SelectorChip(
                            selected = sex == Sex.FEMALE,
                            onClick = { sex = Sex.FEMALE },
                            label = stringResource(R.string.scr_sex_female),
                            tag = "sex_female",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectorChip(
                            selected = sex == Sex.OTHER,
                            onClick = { sex = Sex.OTHER },
                            label = stringResource(R.string.scr_sex_other),
                            tag = "sex_other",
                            modifier = Modifier.weight(1f),
                        )
                        SelectorChip(
                            selected = sex == Sex.UNKNOWN,
                            onClick = { sex = Sex.UNKNOWN },
                            label = stringResource(R.string.scr_sex_unknown),
                            tag = "sex_unknown",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.scr_field_living),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Switch(
                            checked = isLiving,
                            onCheckedChange = { isLiving = it },
                            colors = HeirloomSwitchColors(),
                            modifier = Modifier.testTag("switch_living"),
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    EditSectionHeader(stringResource(R.string.scr_edit_section_life))

                    Text(
                        text = stringResource(R.string.scr_field_birth_date),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DateFieldsRow(
                        year = birthYear,
                        month = birthMonth,
                        day = birthDay,
                        onYearChange = { birthYear = it.filter { c -> c.isDigit() }.take(4) },
                        onMonthChange = { birthMonth = it.filter { c -> c.isDigit() }.take(2) },
                        onDayChange = { birthDay = it.filter { c -> c.isDigit() }.take(2) },
                        tagPrefix = "field_birth",
                    )
                    if (birthInvalid) {
                        Text(
                            text = stringResource(R.string.scr_error_invalid_date),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.scr_field_approx),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Switch(
                            checked = birthApprox,
                            onCheckedChange = { birthApprox = it },
                            colors = HeirloomSwitchColors(),
                            modifier = Modifier.testTag("field_birth_approx"),
                        )
                    }

                    if (!isLiving) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.scr_field_death_date),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DateFieldsRow(
                            year = deathYear,
                            month = deathMonth,
                            day = deathDay,
                            onYearChange = { deathYear = it.filter { c -> c.isDigit() }.take(4) },
                            onMonthChange = { deathMonth = it.filter { c -> c.isDigit() }.take(2) },
                            onDayChange = { deathDay = it.filter { c -> c.isDigit() }.take(2) },
                            tagPrefix = "field_death",
                        )
                        if (deathInvalid) {
                            Text(
                                text = stringResource(R.string.scr_error_invalid_date),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.scr_field_approx),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Switch(
                                checked = deathApprox,
                                onCheckedChange = { deathApprox = it },
                                colors = HeirloomSwitchColors(),
                                modifier = Modifier.testTag("field_death_approx"),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    EditSectionHeader(stringResource(R.string.scr_edit_section_story))

                    HeirloomField(
                        value = restingPlace,
                        onValueChange = { restingPlace = it },
                        label = stringResource(R.string.scr_field_resting_place),
                        modifier = Modifier.testTag("field_resting_place"),
                    )
                    HeirloomField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = stringResource(R.string.scr_field_bio),
                        modifier = Modifier.testTag("field_bio"),
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5,
                    )

                    Text(
                        text = stringResource(R.string.scr_field_photo),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (photoPath != null) {
                            val previewPerson = Person(
                                id = initialPerson?.id.orEmpty(),
                                givenName = givenName,
                                familyName = familyName,
                                photoPath = photoPath,
                            )
                            PersonAvatar(
                                person = previewPerson,
                                size = 64.dp,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ringColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoError = false
                                    pickPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                enabled = !photoBusy && !saving,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("button_pick_photo"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.scr_pick_photo))
                            }
                            if (photoPath != null) {
                                TextButton(
                                    onClick = { photoPath = null },
                                    enabled = !saving,
                                    modifier = Modifier.testTag("button_remove_photo"),
                                ) {
                                    Text(stringResource(R.string.scr_remove_photo))
                                }
                            }
                            if (photoBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }
                    if (photoError) {
                        Text(
                            text = stringResource(R.string.scr_photo_import_failed),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    if (relativeType == RelativeType.PARENT || relativeType == RelativeType.CHILD) {
                        Spacer(Modifier.height(4.dp))
                        EditSectionHeader(stringResource(R.string.scr_edit_section_relationship))
                        Text(
                            text = stringResource(R.string.scr_field_link_kind),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SelectorChip(
                                selected = linkKind == LinkKind.BIOLOGICAL,
                                onClick = { linkKind = LinkKind.BIOLOGICAL },
                                label = stringResource(R.string.scr_link_biological),
                                tag = "link_kind_biological",
                                modifier = Modifier.weight(1f),
                            )
                            SelectorChip(
                                selected = linkKind == LinkKind.ADOPTIVE,
                                onClick = { linkKind = LinkKind.ADOPTIVE },
                                label = stringResource(R.string.scr_link_adoptive),
                                tag = "link_kind_adoptive",
                                modifier = Modifier.weight(1f),
                            )
                            SelectorChip(
                                selected = linkKind == LinkKind.STEP,
                                onClick = { linkKind = LinkKind.STEP },
                                label = stringResource(R.string.scr_link_step),
                                tag = "link_kind_step",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (relativeType == RelativeType.SPOUSE) {
                        Spacer(Modifier.height(4.dp))
                        EditSectionHeader(stringResource(R.string.scr_edit_section_relationship))
                        Text(
                            text = stringResource(R.string.scr_field_union_kind),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SelectorChip(
                                selected = unionKind == UnionKind.MARRIED,
                                onClick = { unionKind = UnionKind.MARRIED },
                                label = stringResource(R.string.scr_union_married),
                                tag = "union_kind_married",
                                modifier = Modifier.weight(1f),
                            )
                            SelectorChip(
                                selected = unionKind == UnionKind.PARTNER,
                                onClick = { unionKind = UnionKind.PARTNER },
                                label = stringResource(R.string.scr_union_partner),
                                tag = "union_kind_partner",
                                modifier = Modifier.weight(1f),
                            )
                            SelectorChip(
                                selected = unionKind == UnionKind.FORMER,
                                onClick = { unionKind = UnionKind.FORMER },
                                label = stringResource(R.string.scr_union_former),
                                tag = "union_kind_former",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (saveError != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            Text(
                                text = saveError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_error")
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !saving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("button_cancel_person"),
                        ) {
                            Text(stringResource(R.string.scr_cancel))
                        }
                        Button(
                            onClick = { submit() },
                            enabled = !saving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("button_save_person"),
                        ) {
                            Text(
                                stringResource(
                                    if (saving) R.string.scr_saving else R.string.scr_save,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSectionHeader(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .background(
                    color = MaterialTheme.colorScheme.secondary,
                    shape = RoundedCornerShape(50),
                ),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun HeirloomSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
)

@Composable
private fun HeirloomField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = isError,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.40f),
            errorBorderColor = MaterialTheme.colorScheme.error,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun SelectorChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val container = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f)
    }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = container,
        contentColor = content,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DateFieldsRow(
    year: String,
    month: String,
    day: String,
    onYearChange: (String) -> Unit,
    onMonthChange: (String) -> Unit,
    onDayChange: (String) -> Unit,
    tagPrefix: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = year,
            onValueChange = onYearChange,
            label = { Text(stringResource(R.string.scr_field_year)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.40f),
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1.3f)
                .testTag("${tagPrefix}_year"),
        )
        OutlinedTextField(
            value = month,
            onValueChange = onMonthChange,
            label = { Text(stringResource(R.string.scr_field_month)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.40f),
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag("${tagPrefix}_month"),
        )
        OutlinedTextField(
            value = day,
            onValueChange = onDayChange,
            label = { Text(stringResource(R.string.scr_field_day)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.40f),
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag("${tagPrefix}_day"),
        )
    }
}

private fun parsePartialDate(
    yearText: String,
    monthText: String,
    dayText: String,
    approx: Boolean,
): PartialDate? {
    if (yearText.isBlank() && monthText.isBlank() && dayText.isBlank()) return null
    return PartialDate(
        year = yearText.toIntOrNull(),
        month = monthText.toIntOrNull(),
        day = dayText.toIntOrNull(),
        approx = approx,
    )
}

private fun blockReasonMessage(context: Context, reason: LinkBlockReason): String = context.getString(
    when (reason) {
        LinkBlockReason.SELF_PARENT -> R.string.scr_error_self_parent
        LinkBlockReason.CYCLE -> R.string.scr_error_cycle
        LinkBlockReason.MAX_BIOLOGICAL_PARENTS -> R.string.scr_error_max_biological_parents
        LinkBlockReason.DUPLICATE_LINK -> R.string.scr_error_duplicate_link
        LinkBlockReason.MISSING_PERSON -> R.string.scr_error_missing_person
    },
)
