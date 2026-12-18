package com.familytree.app.domain

data class TreeNodePosition(
    val personId: String,
    val x: Float,
    val y: Float,
    val generation: Int,
)

enum class TreeEdgeKind {
    PARENT_CHILD,
    UNION,
}

data class TreeEdge(
    val fromId: String,
    val toId: String,
    val kind: TreeEdgeKind,
)

data class TreeLayoutResult(
    val nodes: List<TreeNodePosition>,
    val edges: List<TreeEdge>,
    val width: Float,
    val height: Float,
) {
    companion object {
        val Empty = TreeLayoutResult(emptyList(), emptyList(), 0f, 0f)
    }
}

object TreeLayoutEngine {
    const val NODE_WIDTH = 180f
    const val NODE_HEIGHT = 128f
    const val H_GAP = 24f
    const val V_GAP = 72f
    const val MARGIN = 32f
    const val MEMBER_GAP = 12f
    const val SIBLING_GAP = 32f
    const val ROOT_GAP = 64f

    private data class LayoutUnit(
        val key: String,
        val members: List<String>,
        val generation: Int,
        val width: Float,
    )

    fun layout(
        graph: FamilyGraph,
        focusId: String?,
        upDepth: Int = 2,
        downDepth: Int = 2,
    ): TreeLayoutResult {
        if (graph.people.isEmpty()) return TreeLayoutResult.Empty
        val focus = resolveFocus(graph, focusId)
        val visible = computeVisible(graph, focus, upDepth.coerceAtLeast(0), downDepth.coerceAtLeast(0))
        if (visible.isEmpty()) return TreeLayoutResult.Empty

        val generationMap = Generation.compute(graph)
        val units = buildUnits(graph, visible, generationMap)
        val sortedUnits = units.values.sortedBy { it.key }
        val unitOf = HashMap<String, String>()
        for (unit in sortedUnits) {
            for (member in unit.members) unitOf[member] = unit.key
        }

        val parentOf = mutableMapOf<String, String>()
        val childrenOf = mutableMapOf<String, MutableList<String>>()
        val kindRank = mapOf(
            LinkKind.BIOLOGICAL to 0,
            LinkKind.ADOPTIVE to 1,
            LinkKind.STEP to 2,
        )

        for (unit in sortedUnits) {
            val candidates = mutableMapOf<String, Int>()
            for (member in unit.members) {
                for (link in graph.parentLinksOf(member)) {
                    if (link.parentId !in visible) continue
                    val parentUnitKey = unitOf[link.parentId] ?: continue
                    if (parentUnitKey == unit.key) continue
                    val rank = kindRank[link.kind] ?: 2
                    val previous = candidates[parentUnitKey]
                    if (previous == null || rank < previous) candidates[parentUnitKey] = rank
                }
            }
            if (candidates.isEmpty()) continue
            val orderedCandidates = candidates.entries.sortedWith(
                compareBy<Map.Entry<String, Int>>(
                    { it.value },
                    { -(units[it.key]?.generation ?: 0) },
                    { it.key },
                ),
            )
            for ((candidateKey, _) in orderedCandidates) {
                if (createsCycle(unit.key, candidateKey, parentOf)) continue
                parentOf[unit.key] = candidateKey
                childrenOf.getOrPut(candidateKey) { mutableListOf() }.add(unit.key)
                break
            }
        }
        for (children in childrenOf.values) children.sort()

        val siblingGap = maxOf(SIBLING_GAP, H_GAP)
        val rootGap = maxOf(ROOT_GAP, H_GAP)

        val widthMemo = HashMap<String, Float>()
        fun subtreeWidth(key: String): Float {
            widthMemo[key]?.let { return it }
            val unit = units.getValue(key)
            val children = childrenOf[key].orEmpty()
            val width = if (children.isEmpty()) {
                unit.width
            } else {
                val childrenTotal = children.sumOf { subtreeWidth(it).toDouble() }.toFloat() +
                    siblingGap * (children.size - 1)
                maxOf(unit.width, childrenTotal)
            }
            widthMemo[key] = width
            return width
        }

        val generations = sortedUnits.map { it.generation }.distinct().sorted()
        val rowIndexByGeneration = generations.withIndex().associate { it.value to it.index }
        val yByGeneration = rowIndexByGeneration.mapValues { (_, row) ->
            MARGIN + row * (NODE_HEIGHT + V_GAP)
        }

        val unitLeft = HashMap<String, Float>()
        fun place(key: String, left: Float) {
            val unit = units.getValue(key)
            val children = childrenOf[key].orEmpty()
            if (children.isEmpty()) {
                unitLeft[key] = left
                return
            }
            val childWidths = children.map { subtreeWidth(it) }
            val childrenTotal = childWidths.sum() + siblingGap * (children.size - 1)
            val ownLeft: Float
            val childrenStart: Float
            if (childrenTotal >= unit.width) {
                ownLeft = left + (childrenTotal - unit.width) / 2f
                childrenStart = left
            } else {
                ownLeft = left
                childrenStart = left + (unit.width - childrenTotal) / 2f
            }
            unitLeft[key] = ownLeft
            var cursor = childrenStart
            for (i in children.indices) {
                place(children[i], cursor)
                cursor += childWidths[i] + siblingGap
            }
        }

        val roots = sortedUnits
            .map { it.key }
            .filter { it !in parentOf }
            .sortedWith(compareBy<String>({ units.getValue(it).generation }, { it }))
        var rootCursor = MARGIN
        for (root in roots) {
            place(root, rootCursor)
            rootCursor += subtreeWidth(root) + rootGap
        }

        val nodes = mutableListOf<TreeNodePosition>()
        for (unit in sortedUnits) {
            val left = unitLeft[unit.key] ?: continue
            val y = yByGeneration[unit.generation] ?: MARGIN
            unit.members.forEachIndexed { index, personId ->
                val x = left + index * (NODE_WIDTH + MEMBER_GAP)
                nodes.add(TreeNodePosition(personId, x, y, unit.generation))
            }
        }
        val sortedNodes = nodes.sortedWith(
            compareBy<TreeNodePosition>({ it.generation }, { it.x }, { it.personId }),
        )

        var maxRight = 0f
        var maxBottom = 0f
        for (node in sortedNodes) {
            maxRight = maxOf(maxRight, node.x + NODE_WIDTH)
            maxBottom = maxOf(maxBottom, node.y + NODE_HEIGHT)
        }
        val width = maxRight + MARGIN
        val height = maxBottom + MARGIN

        val edgeSet = LinkedHashSet<TreeEdge>()
        for (link in graph.parentLinks) {
            if (link.parentId != link.childId &&
                link.parentId in visible && link.childId in visible
            ) {
                edgeSet.add(TreeEdge(link.parentId, link.childId, TreeEdgeKind.PARENT_CHILD))
            }
        }
        for (union in graph.unions) {
            if (union.aId != union.bId && union.aId in visible && union.bId in visible) {
                edgeSet.add(TreeEdge(union.aId, union.bId, TreeEdgeKind.UNION))
            }
        }
        val edges = edgeSet.sortedWith(
            compareBy<TreeEdge>({ it.fromId }, { it.toId }, { it.kind.ordinal }),
        )

        return TreeLayoutResult(sortedNodes, edges, width, height)
    }

    private fun resolveFocus(graph: FamilyGraph, focusId: String?): String {
        if (focusId != null && graph.person(focusId) != null) return focusId
        val rootNonPlaceholder = graph.people.values
            .filter { !it.isPlaceholder && graph.parentLinksOf(it.id).isEmpty() }
            .sortedWith(compareBy<Person>({ it.givenName }, { it.id }))
        if (rootNonPlaceholder.isNotEmpty()) return rootNonPlaceholder.first().id
        return graph.people.keys.minOrNull()!!
    }

    private fun computeVisible(
        graph: FamilyGraph,
        focus: String,
        upDepth: Int,
        downDepth: Int,
    ): Set<String> {
        val visible = LinkedHashSet<String>()
        visible.add(focus)

        if (upDepth > 0) {
            val best = HashMap<String, Int>()
            best[focus] = 0
            val queue = ArrayDeque<Pair<String, Int>>()
            queue.add(focus to 0)
            while (queue.isNotEmpty()) {
                val (current, depth) = queue.removeFirst()
                if (depth >= upDepth) continue
                for (link in graph.parentLinksOf(current).sortedBy { it.parentId }) {
                    val parentId = link.parentId
                    if (parentId !in graph.people) continue
                    val previous = best[parentId]
                    if (previous == null || depth + 1 < previous) {
                        best[parentId] = depth + 1
                        visible.add(parentId)
                        queue.add(parentId to (depth + 1))
                    }
                }
            }
        }

        if (downDepth > 0) {
            val best = HashMap<String, Int>()
            val queue = ArrayDeque<Pair<String, Int>>()
            val familyRoots = (listOf(focus) + graph.partnerIds(focus))
                .filter { it in graph.people }
                .distinct()
            for (rootId in familyRoots) {
                best[rootId] = 0
                visible.add(rootId)
                queue.add(rootId to 0)
            }
            while (queue.isNotEmpty()) {
                val (current, depth) = queue.removeFirst()
                if (depth >= downDepth) continue
                for (link in graph.childLinksOf(current).sortedBy { it.childId }) {
                    val childId = link.childId
                    if (childId !in graph.people) continue
                    val previous = best[childId]
                    if (previous == null || depth + 1 < previous) {
                        best[childId] = depth + 1
                        visible.add(childId)
                        queue.add(childId to (depth + 1))
                    }
                }
            }
        }

        // Siblings of focus: people sharing at least one parent link with focus.
        val parentIds = graph.parentLinksOf(focus).map { it.parentId }.toSet()
        for (parentId in parentIds.sorted()) {
            for (link in graph.childLinksOf(parentId)) {
                if (link.childId != focus && link.childId in graph.people) {
                    visible.add(link.childId)
                }
            }
        }

        // Union partners of every included person (transitive, to a fixed point).
        var partnersAdded = true
        while (partnersAdded) {
            partnersAdded = false
            for (personId in visible.toList()) {
                for (partnerId in graph.partnerIds(personId)) {
                    if (partnerId != personId && partnerId in graph.people && visible.add(partnerId)) {
                        partnersAdded = true
                    }
                }
            }
        }

        return visible
    }

    private fun buildUnits(
        graph: FamilyGraph,
        visible: Set<String>,
        generationMap: Map<String, Int>,
    ): Map<String, LayoutUnit> {
        val dsuParent = HashMap<String, String>()
        for (id in visible) dsuParent[id] = id

        fun find(x: String): String {
            var root = x
            while (dsuParent.getValue(root) != root) root = dsuParent.getValue(root)
            var current = x
            while (dsuParent.getValue(current) != current) {
                val next = dsuParent.getValue(current)
                dsuParent[current] = root
                current = next
            }
            return root
        }

        fun unite(a: String, b: String) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) {
                if (ra < rb) dsuParent[rb] = ra else dsuParent[ra] = rb
            }
        }

        for (union in graph.unions) {
            if (union.aId != union.bId && union.aId in visible && union.bId in visible) {
                unite(union.aId, union.bId)
            }
        }

        val components = LinkedHashMap<String, MutableList<String>>()
        for (id in visible.sorted()) {
            components.getOrPut(find(id)) { mutableListOf() }.add(id)
        }

        val result = LinkedHashMap<String, LayoutUnit>()
        for (members in components.values) {
            val sortedMembers = members.sorted()
            val key = sortedMembers.joinToString("|")
            val generation = sortedMembers.maxOf { generationMap[it] ?: 0 }
            val width = sortedMembers.size * NODE_WIDTH + (sortedMembers.size - 1) * MEMBER_GAP
            result[key] = LayoutUnit(key, sortedMembers, generation, width)
        }
        return result
    }

    private fun createsCycle(
        childKey: String,
        parentKey: String,
        parentOf: Map<String, String>,
    ): Boolean {
        var current: String? = parentKey
        val seen = HashSet<String>()
        while (current != null) {
            if (current == childKey) return true
            if (!seen.add(current)) return true
            current = parentOf[current]
        }
        return false
    }
}
