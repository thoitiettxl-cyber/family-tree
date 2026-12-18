package com.familytree.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familytree.app.R
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.Person
import com.familytree.app.domain.Relation
import com.familytree.app.domain.TreeEdgeKind
import com.familytree.app.domain.TreeLayoutEngine
import com.familytree.app.domain.TreeLayoutResult
import com.familytree.app.ui.theme.HeirloomCard
import com.familytree.app.ui.theme.HeirloomColors
import com.familytree.app.ui.theme.HeirloomIconBadge
import com.familytree.app.ui.theme.HeirloomScreenHeader

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun TreeScreen(
    graph: FamilyGraph,
    layout: TreeLayoutResult,
    perspectiveId: String?,
    focusId: String?,
    upDepth: Int,
    downDepth: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    bottomReserved: Dp,
    editorUnlocked: Boolean,
    onAddFirstPerson: () -> Unit,
    onOpenSettings: () -> Unit,
    onSetPerspective: (String) -> Unit,
    onUpDepthChange: (Int) -> Unit,
    onDownDepthChange: (Int) -> Unit,
    onScaleChange: (Float) -> Unit,
    onOffsetChange: (Float, Float) -> Unit,
    onResetView: () -> Unit,
    onViewportChanged: (IntSize) -> Unit,
    onTreeInteractionChanged: (Boolean) -> Unit,
    onNodeClick: (String) -> Unit,
) {
    var showPerspectivePicker by remember { mutableStateOf(false) }

    val perspectiveName = perspectiveId?.let { graph.person(it) }?.let { personDisplayName(it) }
        ?: stringResource(R.string.scr_tree_no_perspective)

    val currentScale by rememberUpdatedState(scale)
    val currentOffsetX by rememberUpdatedState(offsetX)
    val currentOffsetY by rememberUpdatedState(offsetY)
    val currentOnScaleChange by rememberUpdatedState(onScaleChange)
    val currentOnOffsetChange by rememberUpdatedState(onOffsetChange)
    val currentOnInteractionChanged by rememberUpdatedState(onTreeInteractionChanged)

    Column(modifier = Modifier.fillMaxSize()) {
        HeirloomScreenHeader(
            eyebrow = stringResource(R.string.scr_tree_eyebrow),
            title = stringResource(R.string.scr_tree_title),
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 2.dp),
            trailing = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                ) {
                    IconButton(
                        onClick = onResetView,
                        modifier = Modifier.testTag("tree_reset_view"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.scr_tree_reset_view),
                        )
                    }
                }
            },
        )

        val canPickPerspective = graph.people.isNotEmpty()
        val perspectiveShape = RoundedCornerShape(18.dp)
        HeirloomCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("tree_perspective_chip")
                .clip(perspectiveShape)
                .semantics { role = Role.Button }
                .clickable(enabled = canPickPerspective) {
                    if (canPickPerspective) showPerspectivePicker = true
                },
            shape = perspectiveShape,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
            borderColor = if (canPickPerspective) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeirloomIconBadge(
                    icon = Icons.Filled.AccountTree,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 34.dp,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scr_tree_perspective_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = perspectiveName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DepthStepper(
                label = stringResource(R.string.scr_tree_up),
                value = upDepth,
                onDecrement = { onUpDepthChange(upDepth - 1) },
                onIncrement = { onUpDepthChange(upDepth + 1) },
                canDecrement = upDepth > 1,
                canIncrement = upDepth < 5,
                minusTag = "tree_up_minus",
                plusTag = "tree_up_plus",
                minusDescription = stringResource(R.string.scr_tree_decrease_up),
                plusDescription = stringResource(R.string.scr_tree_increase_up),
                modifier = Modifier.weight(1f),
            )
            DepthStepper(
                label = stringResource(R.string.scr_tree_down),
                value = downDepth,
                onDecrement = { onDownDepthChange(downDepth - 1) },
                onIncrement = { onDownDepthChange(downDepth + 1) },
                canDecrement = downDepth > 1,
                canIncrement = downDepth < 5,
                minusTag = "tree_down_minus",
                plusTag = "tree_down_plus",
                minusDescription = stringResource(R.string.scr_tree_decrease_down),
                plusDescription = stringResource(R.string.scr_tree_increase_down),
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("tree_canvas")
                .clipToBounds()
                .onSizeChanged { onViewportChanged(it) }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        currentOnInteractionChanged(true)
                        try {
                            while (true) {
                                val event: PointerEvent = awaitPointerEvent()
                                if (event.changes.none { it.pressed }) break
                            }
                        } finally {
                            currentOnInteractionChanged(false)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = currentScale
                        val oldOx = currentOffsetX
                        val oldOy = currentOffsetY
                        val newScale = (oldScale * zoom).coerceIn(0.5f, 2.5f)
                        val contentX = (centroid.x - oldOx) / oldScale
                        val contentY = (centroid.y - oldOy) / oldScale
                        val newOx = centroid.x - contentX * newScale + pan.x
                        val newOy = centroid.y - contentY * newScale + pan.y
                        if (newScale != oldScale || newOx != oldOx || newOy != oldOy) {
                            currentOnScaleChange(newScale)
                            currentOnOffsetChange(newOx, newOy)
                        }
                    }
                },
        ) {
            val pxDensity = LocalDensity.current.density
            val positions = remember(layout, pxDensity) {
                layout.nodes.associate { node ->
                    node.personId to Offset(node.x * pxDensity, node.y * pxDensity)
                }
            }
            val unionColor = MaterialTheme.colorScheme.secondary
            val branchColor = MaterialTheme.colorScheme.primary
            val knotHoleColor = MaterialTheme.colorScheme.background
            val activeFocus = focusId ?: perspectiveId

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetX
                        translationY = offsetY
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    .width(layout.width.coerceAtLeast(1f).dp)
                    .height(layout.height.coerceAtLeast(1f).dp),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val nodeW = TreeLayoutEngine.NODE_WIDTH * pxDensity
                    val nodeH = TreeLayoutEngine.NODE_HEIGHT * pxDensity
                    val unionStroke = 3.2.dp.toPx()
                    val branchStroke = 2.4.dp.toPx()

                    val unionPairs = HashSet<Pair<String, String>>()
                    layout.edges.forEach { edge ->
                        if (edge.kind == TreeEdgeKind.UNION) {
                            val pair = if (edge.fromId <= edge.toId) {
                                edge.fromId to edge.toId
                            } else {
                                edge.toId to edge.fromId
                            }
                            unionPairs.add(pair)
                        }
                    }

                    // Group children sharing the same visible parent set so branches emerge
                    // from one botanical fork at the union midpoint instead of crossing loops.
                    val parentSetsByChild = LinkedHashMap<String, MutableSet<String>>()
                    layout.edges.forEach { edge ->
                        if (edge.kind == TreeEdgeKind.PARENT_CHILD && edge.fromId != edge.toId) {
                            parentSetsByChild.getOrPut(edge.toId) { linkedSetOf() }.add(edge.fromId)
                        }
                    }
                    val childrenByParentKey = LinkedHashMap<String, MutableList<String>>()
                    val parentsByKey = HashMap<String, List<String>>()
                    for ((childId, parentSet) in parentSetsByChild) {
                        val sortedParents = parentSet.sorted()
                        val key = sortedParents.joinToString("|")
                        childrenByParentKey.getOrPut(key) { mutableListOf() }.add(childId)
                        parentsByKey[key] = sortedParents
                    }

                    for ((key, childIds) in childrenByParentKey) {
                        val parentNodes = parentsByKey[key].orEmpty().mapNotNull { id ->
                            positions[id]?.let { it to id }
                        }
                        val childNodes = childIds.mapNotNull { positions[it] }
                        if (parentNodes.isEmpty() || childNodes.isEmpty()) continue
                        val isUnionPair = parentNodes.size == 2 && run {
                            val ids = parentNodes.map { it.second }.sorted()
                            (ids[0] to ids[1]) in unionPairs
                        }
                        val anchorX: Float
                        val anchorY: Float
                        if (parentNodes.size >= 2) {
                            val left = parentNodes.minOf { it.first.x }
                            val right = parentNodes.maxOf { it.first.x + nodeW }
                            anchorX = (left + right) / 2f
                            anchorY = if (isUnionPair) {
                                parentNodes.first().first.y + nodeH / 2f
                            } else {
                                parentNodes.maxOf { it.first.y + nodeH }
                            }
                        } else {
                            val parent = parentNodes.first().first
                            anchorX = parent.x + nodeW / 2f
                            anchorY = parent.y + nodeH
                        }
                        val minChildTop = childNodes.minOf { it.y }
                        if (minChildTop <= anchorY + 1f) {
                            for (child in childNodes) {
                                val childX = child.x + nodeW / 2f
                                drawLine(
                                    color = branchColor.copy(alpha = 0.55f),
                                    start = Offset(anchorX, anchorY),
                                    end = Offset(childX, child.y),
                                    strokeWidth = branchStroke,
                                    cap = StrokeCap.Round,
                                )
                            }
                            continue
                        }
                        val branchY = anchorY + (minChildTop - anchorY) * 0.52f
                        drawLine(
                            color = branchColor.copy(alpha = 0.55f),
                            start = Offset(anchorX, anchorY),
                            end = Offset(anchorX, branchY),
                            strokeWidth = branchStroke,
                            cap = StrokeCap.Round,
                        )
                        for (child in childNodes) {
                            val childX = child.x + nodeW / 2f
                            val span = child.y - branchY
                            val path = Path().apply {
                                moveTo(anchorX, branchY)
                                cubicTo(
                                    anchorX,
                                    branchY + span * 0.58f,
                                    childX,
                                    branchY + span * 0.22f,
                                    childX,
                                    child.y,
                                )
                            }
                            drawPath(
                                path = path,
                                color = branchColor.copy(alpha = 0.55f),
                                style = Stroke(width = branchStroke, cap = StrokeCap.Round),
                            )
                        }
                    }

                    layout.edges.forEach { edge ->
                        if (edge.kind != TreeEdgeKind.UNION) return@forEach
                        val from = positions[edge.fromId] ?: return@forEach
                        val to = positions[edge.toId] ?: return@forEach
                        if (kotlin.math.abs(from.y - to.y) > 1f) return@forEach
                        val leftX = minOf(from.x, to.x)
                        val rightX = maxOf(from.x, to.x)
                        val startX = leftX + nodeW
                        val endX = rightX
                        val y = from.y + nodeH / 2f
                        if (endX > startX) {
                            drawLine(
                                color = unionColor,
                                start = Offset(startX, y),
                                end = Offset(endX, y),
                                strokeWidth = unionStroke,
                                cap = StrokeCap.Round,
                            )
                        }
                        val centerX = (startX + endX) / 2f
                        drawCircle(
                            color = unionColor,
                            radius = 5.dp.toPx(),
                            center = Offset(centerX, y),
                        )
                        drawCircle(
                            color = knotHoleColor,
                            radius = 2.dp.toPx(),
                            center = Offset(centerX, y),
                        )
                    }
                }

                layout.nodes.forEach { node ->
                    val person = graph.person(node.personId)
                    if (person != null) {
                        key(person.id) {
                            val relation = relationToPerspective(graph, perspectiveId, person.id)
                            TreePersonNode(
                                person = person,
                                relation = relation,
                                focused = person.id == activeFocus,
                                modifier = Modifier
                                    .offset(node.x.dp, node.y.dp)
                                    .size(TreeLayoutEngine.NODE_WIDTH.dp, TreeLayoutEngine.NODE_HEIGHT.dp)
                                    .testTag("tree_node_${person.id}")
                                    .clickable { onNodeClick(person.id) },
                            )
                        }
                    }
                }
            }

            if (layout.nodes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = bottomReserved),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyTreeLens(Modifier.size(148.dp))
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.scr_tree_empty),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            if (editorUnlocked) {
                                R.string.scr_tree_empty_editor_hint
                            } else {
                                R.string.scr_tree_empty_viewer_hint
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    if (editorUnlocked) {
                        Button(
                            onClick = onAddFirstPerson,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("tree_add_first_person"),
                        ) {
                            Text(stringResource(R.string.scr_tree_add_first_person))
                        }
                    } else {
                        Button(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("tree_open_settings"),
                        ) {
                            Text(stringResource(R.string.scr_tree_open_settings))
                        }
                    }
                }
            }
        }
    }

    if (showPerspectivePicker) {
        val people = remember(graph.people) {
            graph.people.values.sortedWith(
                compareBy<Person> { it.isPlaceholder }
                    .thenBy { it.rawFullName().lowercase() }
                    .thenBy { it.id },
            )
        }
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { showPerspectivePicker = false },
            title = { Text(stringResource(R.string.scr_perspective_picker_title)) },
            text = {
                if (people.isEmpty()) {
                    Text(stringResource(R.string.scr_perspective_picker_empty))
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        people.forEach { person ->
                            val selected = person.id == perspectiveId
                            TextButton(
                                onClick = {
                                    onSetPerspective(person.id)
                                    showPerspectivePicker = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("perspective_option_${person.id}"),
                            ) {
                                PersonAvatar(
                                    person = person,
                                    size = 30.dp,
                                    initialStyle = MaterialTheme.typography.labelLarge,
                                    containerColor = if (selected) {
                                        HeirloomColors.Amber
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (selected) {
                                        HeirloomColors.Ink
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = personDisplayName(person),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Start,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPerspectivePicker = false }) {
                    Text(stringResource(R.string.scr_cancel))
                }
            },
        )
    }
}

@Composable
private fun DepthStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    minusTag: String,
    plusTag: String,
    minusDescription: String,
    plusDescription: String,
    modifier: Modifier = Modifier,
) {
    HeirloomCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier.testTag(minusTag),
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = minusDescription,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier.testTag(plusTag),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = plusDescription,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TreePersonNode(
    person: Person,
    relation: Relation?,
    focused: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val displayName = personDisplayName(person)
    val yearSpan = formatYearSpan(context, person)
    val relationText = rememberPerspectiveRelationLabel(relation, person.sex)
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (focused) {
        HeirloomColors.Amber
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
    }
    val contentColor = if (focused) HeirloomColors.Cream else MaterialTheme.colorScheme.onSurface
    val secondaryColor = if (focused) {
        HeirloomColors.Cream.copy(alpha = 0.82f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val relationColor = if (focused) HeirloomColors.Amber else MaterialTheme.colorScheme.primary
    val backgroundBrush = if (focused) {
        Brush.linearGradient(
            colors = listOf(HeirloomColors.Pine, HeirloomColors.DeepPine),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
            ),
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (focused) 6.dp else 2.dp,
                shape = shape,
                clip = false,
            )
            .clip(shape)
            .background(backgroundBrush)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = borderColor,
                shape = shape,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PersonAvatar(
                    person = person,
                    size = 28.dp,
                    initialStyle = MaterialTheme.typography.labelLarge,
                    containerColor = if (focused) {
                        HeirloomColors.Amber
                    } else {
                        HeirloomColors.Mint.copy(alpha = 0.92f)
                    },
                    contentColor = HeirloomColors.Ink,
                    ringColor = if (focused) {
                        HeirloomColors.Cream.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    },
                )
                Spacer(Modifier.width(5.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (yearSpan.isNotBlank()) {
                        Text(
                            text = yearSpan,
                            fontSize = 16.sp,
                            lineHeight = 19.sp,
                            color = secondaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = relationText,
                fontSize = 16.sp,
                lineHeight = 19.sp,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                color = relationColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyTreeLens(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HeirloomColors.Pine, HeirloomColors.Abyss),
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(size.width * 0.32f, size.height * 0.24f),
                radius = r * 0.95f,
            ),
            radius = r,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = r - 2.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )

        val cx = center.x
        val rootY = center.y + r * 0.36f
        val midY = center.y + r * 0.04f
        val topY = center.y - r * 0.30f
        val stroke = 2.6.dp.toPx()
        val branch = Path().apply {
            moveTo(cx, rootY)
            lineTo(cx, midY)
            cubicTo(cx, midY - r * 0.08f, cx - r * 0.34f, midY + r * 0.02f, cx - r * 0.34f, topY)
            cubicTo(cx, midY - r * 0.08f, cx + r * 0.34f, midY + r * 0.02f, cx + r * 0.34f, topY)
            moveTo(cx - r * 0.34f, midY + (topY - midY) * 0.25f)
            cubicTo(
                cx - r * 0.34f,
                midY - r * 0.20f,
                cx - r * 0.14f,
                midY - r * 0.12f,
                cx - r * 0.14f,
                topY + r * 0.04f,
            )
            moveTo(cx + r * 0.34f, midY + (topY - midY) * 0.25f)
            cubicTo(
                cx + r * 0.34f,
                midY - r * 0.20f,
                cx + r * 0.14f,
                midY - r * 0.12f,
                cx + r * 0.14f,
                topY + r * 0.04f,
            )
        }
        drawPath(
            path = branch,
            color = HeirloomColors.Cream,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val nodeR = r * 0.07f
        for (x in listOf(cx - r * 0.34f, cx - r * 0.14f, cx + r * 0.14f, cx + r * 0.34f)) {
            drawCircle(
                color = HeirloomColors.Mint,
                radius = nodeR,
                center = Offset(x, if (kotlin.math.abs(x - cx) > r * 0.2f) topY else topY + r * 0.04f),
            )
        }
        drawCircle(
            color = HeirloomColors.Cream,
            radius = nodeR * 1.25f,
            center = Offset(cx - r * 0.34f, midY + (topY - midY) * 0.25f),
        )
        drawCircle(
            color = HeirloomColors.Cream,
            radius = nodeR * 1.25f,
            center = Offset(cx + r * 0.34f, midY + (topY - midY) * 0.25f),
        )
        drawCircle(
            color = HeirloomColors.Amber,
            radius = nodeR * 1.55f,
            center = Offset(cx, rootY),
        )
    }
}
