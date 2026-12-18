package com.familytree.app.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familytree.app.FamilyTreeApplication
import com.familytree.app.R
import com.familytree.app.data.AddRelativeOutcome
import com.familytree.app.data.AppSettings
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.FamilyWarning
import com.familytree.app.domain.LinkKind
import com.familytree.app.domain.Person
import com.familytree.app.domain.Relation
import com.familytree.app.domain.RelationKind
import com.familytree.app.domain.RelativeType
import com.familytree.app.domain.RelationshipEngine
import com.familytree.app.domain.TreeLayoutEngine
import com.familytree.app.domain.TreeEdgeKind
import com.familytree.app.domain.TreeLayoutResult
import com.familytree.app.domain.UnionKind
import com.familytree.app.domain.WarningKind
import com.familytree.app.notify.ReminderScheduler
import com.familytree.app.ui.glass.LiquidGlassNavBar
import com.familytree.app.ui.glass.NavItem
import com.familytree.app.ui.glass.SimpleNavBar
import com.familytree.app.ui.glass.rememberNavBarBottomPadding
import com.familytree.app.ui.theme.AppBackground
import com.familytree.app.ui.theme.FamilyTreeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

private data class TreeLayoutKey(
    val graphVersion: Long,
    val focusId: String?,
    val upDepth: Int,
    val downDepth: Int,
)

private sealed interface EditTarget {
    data object AddPerson : EditTarget
    data class Edit(val person: Person) : EditTarget
    data class AddRelative(val baseId: String, val type: RelativeType) : EditTarget
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FamilyTreeRoot(app: FamilyTreeApplication) {
    val graph by app.repository.graph.collectAsStateWithLifecycle()
    val graphVersion by app.repository.graphVersion.collectAsStateWithLifecycle()
    val settings by app.settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())

    FamilyTreeTheme {
        val context = LocalContext.current
        val density = LocalDensity.current
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        val backdrop = rememberLayerBackdrop()
        val bottomReserved = rememberNavBarBottomPadding()

        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val peopleListState = rememberLazyListState()
        val eventsListState = rememberLazyListState()
        val settingsScrollState = rememberScrollState()
        var treeFocusId by rememberSaveable { mutableStateOf<String?>(null) }
        var upDepth by rememberSaveable { mutableIntStateOf(2) }
        var downDepth by rememberSaveable { mutableIntStateOf(2) }
        var treeScale by rememberSaveable { mutableFloatStateOf(1f) }
        var treeOffsetX by rememberSaveable { mutableFloatStateOf(0f) }
        var treeOffsetY by rememberSaveable { mutableFloatStateOf(0f) }
        var detailPersonId by rememberSaveable { mutableStateOf<String?>(null) }
        var editTarget by remember { mutableStateOf<EditTarget?>(null) }
        var pendingDeleteId by remember { mutableStateOf<String?>(null) }
        var glassSuppressed by remember { mutableStateOf(false) }
        var treeLayout by remember { mutableStateOf(TreeLayoutResult.Empty) }
        var treeLayoutKey by remember { mutableStateOf<TreeLayoutKey?>(null) }
        var treeViewportSize by remember { mutableStateOf(IntSize.Zero) }
        var treeFitToken by rememberSaveable { mutableIntStateOf(0) }
        var lastFitFocusId by rememberSaveable { mutableStateOf<String?>(null) }
        var lastFitUpDepth by rememberSaveable { mutableIntStateOf(-1) }
        var lastFitDownDepth by rememberSaveable { mutableIntStateOf(-1) }
        var lastFitToken by rememberSaveable { mutableIntStateOf(0) }
        val layoutCache = remember { LinkedHashMap<TreeLayoutKey, TreeLayoutResult>() }

        val deletedMessage = stringResource(R.string.scr_deleted_snackbar)
        val undoLabel = stringResource(R.string.scr_undo)

        val perspectiveId = remember(graph, settings.perspectiveId) {
            resolvePerspective(graph, settings.perspectiveId)
        }

        LaunchedEffect(graph, graphVersion) {
            if (graphVersion == 0L) return@LaunchedEffect
            val detail = detailPersonId
            if (detail != null && graph.person(detail) == null) detailPersonId = null
            val focus = treeFocusId
            if (focus != null && graph.person(focus) == null) treeFocusId = null
            val del = pendingDeleteId
            if (del != null && graph.person(del) == null) pendingDeleteId = null
        }

        LaunchedEffect(selectedTab) {
            glassSuppressed = false
        }

        val effectiveFocus = treeFocusId?.takeIf { graph.people.containsKey(it) } ?: perspectiveId
        LaunchedEffect(graphVersion, effectiveFocus, upDepth, downDepth) {
            val key = TreeLayoutKey(graphVersion, effectiveFocus, upDepth, downDepth)
            val cached = layoutCache[key]
            if (cached != null) {
                treeLayout = cached
                treeLayoutKey = key
            } else {
                val computed = withContext(Dispatchers.Default) {
                    TreeLayoutEngine.layout(graph, effectiveFocus, upDepth, downDepth)
                }
                if (layoutCache.size >= 16) {
                    layoutCache.keys.firstOrNull()?.let { layoutCache.remove(it) }
                }
                layoutCache[key] = computed
                treeLayout = computed
                treeLayoutKey = key
            }
        }

        LaunchedEffect(treeLayoutKey, treeLayout, treeViewportSize, treeFitToken) {
            val key = treeLayoutKey ?: return@LaunchedEffect
            val viewport = treeViewportSize
            if (viewport.width <= 0 || viewport.height <= 0 || treeLayout.nodes.isEmpty()) {
                return@LaunchedEffect
            }
            if (key.focusId == lastFitFocusId &&
                upDepth == lastFitUpDepth &&
                downDepth == lastFitDownDepth &&
                treeFitToken == lastFitToken
            ) {
                return@LaunchedEffect
            }
            val focusNode = treeLayout.nodes.firstOrNull { it.personId == key.focusId }
                ?: treeLayout.nodes.firstOrNull()
                ?: return@LaunchedEffect
            val pxDensity = density.density
            val focusId = focusNode.personId
            val nodesById = treeLayout.nodes.associateBy { it.personId }
            val unitIds = buildSet {
                add(focusId)
                for (edge in treeLayout.edges) {
                    if (edge.kind == TreeEdgeKind.UNION) {
                        if (edge.fromId == focusId) add(edge.toId)
                        if (edge.toId == focusId) add(edge.fromId)
                    }
                }
            }
            val unitNodes = unitIds.mapNotNull { nodesById[it] }
            val unitLeft = (unitNodes.minOfOrNull { it.x } ?: focusNode.x)
            val unitRight = (unitNodes.maxOfOrNull { it.x } ?: focusNode.x) + TreeLayoutEngine.NODE_WIDTH
            val focusCenterX = ((unitLeft + unitRight) / 2f) * pxDensity
            val focusCenterY = (focusNode.y + TreeLayoutEngine.NODE_HEIGHT / 2f) * pxDensity
            val reservedPx = with(density) { bottomReserved.toPx() }
            val availableHeight = (viewport.height - reservedPx).coerceAtLeast(1f)
            val contentLeft = treeLayout.nodes.minOf { it.x } * pxDensity
            val contentRight = (treeLayout.nodes.maxOf { it.x } + TreeLayoutEngine.NODE_WIDTH) * pxDensity
            val contentTop = treeLayout.nodes.minOf { it.y } * pxDensity
            val contentBottom = (treeLayout.nodes.maxOf { it.y } + TreeLayoutEngine.NODE_HEIGHT) * pxDensity
            val contentWidth = (contentRight - contentLeft).coerceAtLeast(1f)
            val contentHeight = (contentBottom - contentTop).coerceAtLeast(1f)
            val edgeGap = with(density) { 10.dp.toPx() }
            val usableWidth = (viewport.width - edgeGap * 2f).coerceAtLeast(1f)
            val usableHeight = (availableHeight - edgeGap * 2f).coerceAtLeast(1f)
            // Fit the whole focus view on first show so edge nodes are never clipped;
            // the user can still zoom to 100%+ where node text stays >=16sp.
            val fitScale = minOf(
                1f,
                usableWidth / contentWidth,
                usableHeight / contentHeight,
            ).coerceAtLeast(0.55f)
            val scaledWidth = contentWidth * fitScale
            val scaledHeight = contentHeight * fitScale
            treeScale = fitScale
            treeOffsetX = if (scaledWidth <= usableWidth) {
                edgeGap + (usableWidth - scaledWidth) / 2f - contentLeft * fitScale
            } else {
                viewport.width / 2f - focusCenterX * fitScale
            }
            treeOffsetY = if (scaledHeight <= usableHeight) {
                edgeGap + (usableHeight - scaledHeight) / 2f - contentTop * fitScale
            } else {
                availableHeight / 2f - focusCenterY * fitScale
            }
            lastFitFocusId = key.focusId
            lastFitUpDepth = upDepth
            lastFitDownDepth = downDepth
            lastFitToken = treeFitToken
        }

        val navItems = listOf(
            NavItem(stringResource(R.string.scr_tab_tree), Icons.Filled.AccountTree, "tab_tree"),
            NavItem(stringResource(R.string.scr_tab_people), Icons.Filled.People, "tab_people"),
            NavItem(stringResource(R.string.scr_tab_events), Icons.Filled.Event, "tab_events"),
            NavItem(stringResource(R.string.scr_tab_settings), Icons.Filled.Settings, "tab_settings"),
        )

        val setPerspective: (String) -> Unit = { id ->
            treeFocusId = null
            app.appScope.launch { app.settingsStore.setPerspectiveId(id) }
        }

        val handleSave: suspend (EditTarget, Person, LinkKind, UnionKind) -> PersonEditSaveResult =
            { target, person, linkKind, unionKind ->
                try {
                    when (target) {
                        EditTarget.AddPerson -> {
                            app.repository.insertPerson(person)
                            PersonEditSaveResult.Saved
                        }

                        is EditTarget.Edit -> {
                            val oldPhoto = target.person.photoPath
                            app.repository.updatePerson(person)
                            if (!oldPhoto.isNullOrBlank() && oldPhoto != person.photoPath) {
                                app.photoStore.delete(oldPhoto)
                            }
                            PersonEditSaveResult.Saved
                        }

                        is EditTarget.AddRelative -> {
                            val outcome = app.repository.addRelative(
                                baseId = target.baseId,
                                type = target.type,
                                newPerson = person,
                                linkKind = linkKind,
                                unionKind = unionKind,
                            )
                            when (outcome) {
                                is AddRelativeOutcome.Success -> {
                                    detailPersonId = outcome.person.id
                                    if (outcome.warnings.isNotEmpty()) {
                                        val message = warningsMessage(context, outcome.warnings)
                                        scope.launch { snackbarHostState.showSnackbar(message) }
                                    }
                                    PersonEditSaveResult.Saved
                                }

                                is AddRelativeOutcome.Blocked ->
                                    PersonEditSaveResult.Blocked(outcome.reason)

                                AddRelativeOutcome.BaseMissing ->
                                    PersonEditSaveResult.Failed(context.getString(R.string.scr_error_base_missing))
                            }
                        }
                    }
                } catch (t: Throwable) {
                    PersonEditSaveResult.Failed(context.getString(R.string.scr_error_save_failed))
                }
            }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("root")
                .semantics { testTagsAsResourceId = true },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            ) {
                AppBackground(Modifier.fillMaxSize())
                when (selectedTab) {
                    0 -> TreeScreen(
                        graph = graph,
                        layout = treeLayout,
                        perspectiveId = perspectiveId,
                        focusId = treeFocusId,
                        upDepth = upDepth,
                        downDepth = downDepth,
                        scale = treeScale,
                        offsetX = treeOffsetX,
                        offsetY = treeOffsetY,
                        bottomReserved = bottomReserved,
                        editorUnlocked = settings.editorUnlocked,
                        onAddFirstPerson = { editTarget = EditTarget.AddPerson },
                        onOpenSettings = { selectedTab = 3 },
                        onSetPerspective = setPerspective,
                        onUpDepthChange = { upDepth = it.coerceIn(1, 5) },
                        onDownDepthChange = { downDepth = it.coerceIn(1, 5) },
                        onScaleChange = { treeScale = it },
                        onOffsetChange = { x, y ->
                            treeOffsetX = x
                            treeOffsetY = y
                        },
                        onResetView = {
                            treeScale = 1f
                            treeFitToken += 1
                        },
                        onViewportChanged = { treeViewportSize = it },
                        onTreeInteractionChanged = { glassSuppressed = it },
                        onNodeClick = { id ->
                            treeFocusId = id
                            detailPersonId = id
                        },
                    )

                    1 -> PeopleScreen(
                        graph = graph,
                        perspectiveId = perspectiveId,
                        editorUnlocked = settings.editorUnlocked,
                        listState = peopleListState,
                        bottomReserved = bottomReserved,
                        onPersonClick = { detailPersonId = it },
                        onAddPerson = { editTarget = EditTarget.AddPerson },
                    )

                    2 -> EventsScreen(
                        graph = graph,
                        listState = eventsListState,
                        bottomReserved = bottomReserved,
                        onPersonClick = { detailPersonId = it },
                    )

                    else -> SettingsScreen(
                        settings = settings,
                        graph = graph,
                        perspectiveId = perspectiveId,
                        focusId = treeFocusId,
                        upDepth = upDepth,
                        downDepth = downDepth,
                        scrollState = settingsScrollState,
                        bottomReserved = bottomReserved,
                        onSetEditorUnlocked = { unlocked ->
                            app.appScope.launch { app.settingsStore.setEditorUnlocked(unlocked) }
                        },
                        onSetSimpleNavBar = { simple ->
                            app.appScope.launch { app.settingsStore.setSimpleNavBar(simple) }
                        },
                        onEnableReminders = {
                            app.appScope.launch {
                                app.settingsStore.setRemindersEnabled(true)
                                ReminderScheduler.schedule(context)
                            }
                        },
                        onDisableReminders = {
                            app.appScope.launch {
                                app.settingsStore.setRemindersEnabled(false)
                                ReminderScheduler.cancel(context)
                            }
                        },
                        onShowSnackbar = { message ->
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        },
                        onReplaceAll = { newGraph -> app.repository.replaceAll(newGraph) },
                    )
                }
            }

            val navModifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)

            if (settings.simpleNavBar || glassSuppressed) {
                SimpleNavBar(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = navModifier,
                )
            } else {
                LiquidGlassNavBar(
                    backdrop = backdrop,
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = navModifier,
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = bottomReserved + 8.dp),
            )

            val detailPerson = detailPersonId?.let { graph.person(it) }
            if (detailPerson != null) {
                key(detailPerson.id) {
                    PersonDetailSheet(
                        graph = graph,
                        person = detailPerson,
                        perspectiveId = perspectiveId,
                        editorUnlocked = settings.editorUnlocked,
                        onClose = { detailPersonId = null },
                        onSelectPerson = { detailPersonId = it },
                        onViewInTree = { personId ->
                            treeFocusId = personId
                            selectedTab = 0
                            detailPersonId = null
                        },
                        onSetPerspective = { personId -> setPerspective(personId) },
                        onEdit = { person -> editTarget = EditTarget.Edit(person) },
                        onAddRelative = { person, type ->
                            editTarget = EditTarget.AddRelative(person.id, type)
                        },
                        onDelete = { person -> pendingDeleteId = person.id },
                    )
                }
            }

            val deletePerson = pendingDeleteId?.let { graph.person(it) }
            if (deletePerson != null) {
                AlertDialog(
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                    onDismissRequest = { pendingDeleteId = null },
                    title = { Text(stringResource(R.string.scr_delete_dialog_title)) },
                    text = {
                        Text(
                            stringResource(
                                R.string.scr_delete_dialog_body,
                                personDisplayName(deletePerson),
                            ),
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val id = deletePerson.id
                                pendingDeleteId = null
                                scope.launch {
                                    val snapshot = runCatching { app.repository.deletePerson(id) }.getOrNull()
                                        ?: return@launch
                                    if (detailPersonId == id) detailPersonId = null
                                    if (treeFocusId == id) treeFocusId = null
                                    val result = snackbarHostState.showSnackbar(
                                        message = deletedMessage,
                                        actionLabel = undoLabel,
                                        duration = SnackbarDuration.Long,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        app.appScope.launch { app.repository.restore(snapshot) }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("confirm_delete_button"),
                        ) {
                            Text(stringResource(R.string.scr_delete))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { pendingDeleteId = null },
                            modifier = Modifier.testTag("cancel_delete_button"),
                        ) {
                            Text(stringResource(R.string.scr_cancel))
                        }
                    },
                )
            }

            editTarget?.let { target ->
                val initialPerson = when (target) {
                    is EditTarget.Edit -> target.person
                    else -> null
                }
                val relativeType = when (target) {
                    is EditTarget.AddRelative -> target.type
                    else -> null
                }
                val baseName = when (target) {
                    is EditTarget.AddRelative -> graph.person(target.baseId)?.let { personDisplayName(it) }
                    else -> null
                }
                key(target) {
                    PersonEditDialog(
                        initialPerson = initialPerson,
                        relativeType = relativeType,
                        basePersonName = baseName,
                        photoStore = app.photoStore,
                        onDismiss = { if (editTarget == target) editTarget = null },
                        onSave = { person, linkKind, unionKind ->
                            handleSave(target, person, linkKind, unionKind)
                        },
                    )
                }
            }
        }
    }
}

internal fun resolvePerspective(graph: FamilyGraph, storedPerspectiveId: String?): String? {
    if (storedPerspectiveId != null && graph.people.containsKey(storedPerspectiveId)) {
        return storedPerspectiveId
    }
    if (graph.people.isEmpty()) return null
    val roots = graph.people.values.filter { !it.isPlaceholder && graph.parentLinksOf(it.id).isEmpty() }
    val rootsWithDescendants = roots.filter { person ->
        graph.childLinksOf(person.id).isNotEmpty() ||
            graph.partnerIds(person.id).any { partnerId -> graph.childLinksOf(partnerId).isNotEmpty() }
    }
    val pool = rootsWithDescendants.ifEmpty { roots }
    val root = pool.minWithOrNull(
        compareBy<Person>(
            { it.birth?.year ?: Int.MAX_VALUE },
            { it.givenName },
            { it.id },
        ),
    )
    return root?.id ?: graph.people.keys.minOrNull()
}

internal fun relationToPerspective(
    graph: FamilyGraph,
    perspectiveId: String?,
    personId: String,
): Relation? {
    if (perspectiveId == null) return null
    if (perspectiveId == personId) return Relation(RelationKind.SELF)
    return RelationshipEngine.relate(graph, perspectiveId, personId)
}

@Composable
internal fun personDisplayName(person: Person): String {
    val raw = person.rawFullName()
    return if (person.isPlaceholder || raw.isBlank()) {
        stringResource(R.string.scr_unknown_person)
    } else {
        raw
    }
}

@Composable
internal fun sexLabel(sex: com.familytree.app.domain.Sex): String = stringResource(
    when (sex) {
        com.familytree.app.domain.Sex.MALE -> R.string.scr_sex_male
        com.familytree.app.domain.Sex.FEMALE -> R.string.scr_sex_female
        com.familytree.app.domain.Sex.OTHER -> R.string.scr_sex_other
        com.familytree.app.domain.Sex.UNKNOWN -> R.string.scr_sex_unknown
    },
)

@Composable
internal fun warningLabel(kind: WarningKind): String = stringResource(
    when (kind) {
        WarningKind.BORN_AFTER_DEATH -> R.string.scr_warning_born_after_death
        WarningKind.CHILD_BORN_AFTER_PARENT_DEATH -> R.string.scr_warning_child_after_parent_death
        WarningKind.PARENT_TOO_YOUNG -> R.string.scr_warning_parent_too_young
        WarningKind.PARENT_BORN_AFTER_CHILD -> R.string.scr_warning_parent_born_after_child
    },
)

internal fun warningsMessage(context: Context, warnings: List<FamilyWarning>): String =
    warnings.map { warning ->
        context.getString(
            when (warning.kind) {
                WarningKind.BORN_AFTER_DEATH -> R.string.scr_warning_born_after_death
                WarningKind.CHILD_BORN_AFTER_PARENT_DEATH -> R.string.scr_warning_child_after_parent_death
                WarningKind.PARENT_TOO_YOUNG -> R.string.scr_warning_parent_too_young
                WarningKind.PARENT_BORN_AFTER_CHILD -> R.string.scr_warning_parent_born_after_child
            },
        )
    }.distinct().joinToString("\n")

@Composable
internal fun PersonAvatar(
    person: Person,
    size: Dp,
    modifier: Modifier = Modifier,
    initialStyle: TextStyle = MaterialTheme.typography.titleMedium,
    containerColor: Color? = null,
    contentColor: Color? = null,
    ringColor: Color? = null,
) {
    val bitmap = remember(person.photoPath) {
        person.photoPath
            ?.takeIf { it.isNotBlank() }
            ?.let { path -> runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
    }
    val initial = remember(person.givenName, person.familyName, person.isPlaceholder) {
        if (person.isPlaceholder) {
            "?"
        } else {
            person.rawFullName().trim().take(1).uppercase().ifBlank { "?" }
        }
    }
    val resolvedContainer = containerColor ?: MaterialTheme.colorScheme.secondaryContainer
    val resolvedContent = contentColor ?: MaterialTheme.colorScheme.onSecondaryContainer
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(resolvedContainer)
            .then(
                if (ringColor != null) {
                    Modifier.border(1.5.dp, ringColor, CircleShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Text(
                text = initial,
                style = initialStyle,
                color = resolvedContent,
            )
        }
    }
}
