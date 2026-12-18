package com.familytree.app.domain

enum class RelationKind {
    SELF,
    ANCESTOR,
    DESCENDANT,
    SIBLING,
    NIECE_NEPHEW,
    AUNT_UNCLE,
    COUSIN,
    SPOUSE,
    PARTNER,
    FORMER_SPOUSE,
    PARENT_IN_LAW,
    CHILD_IN_LAW,
    SIBLING_IN_LAW,
    STEP_PARENT,
    STEP_CHILD,
    RELATED_BY_MARRIAGE,
}

data class Relation(
    val kind: RelationKind,
    val up: Int = 0,
    val down: Int = 0,
    val removed: Int = 0,
    val half: Boolean = false,
    val viaUnion: Boolean = false,
)

data class Lca(
    val personId: String,
    val up: Int,
    val down: Int,
)

object RelationshipEngine {

    /**
     * Ancestors reachable through BIOLOGICAL and ADOPTIVE parent links, with the
     * starting person included at distance 0. BFS guarantees the minimum distance.
     */
    fun ancestors(graph: FamilyGraph, startId: String): Map<String, Int> {
        if (startId !in graph.people) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        result[startId] = 0
        val queue = ArrayDeque<String>()
        queue.add(startId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val currentDepth = result.getValue(current)
            val links = graph.bloodParentsOf(current).sortedBy { it.parentId }
            for (link in links) {
                val parentId = link.parentId
                if (parentId !in graph.people) continue
                if (parentId !in result) {
                    result[parentId] = currentDepth + 1
                    queue.add(parentId)
                }
            }
        }
        return result
    }

    /**
     * Lowest common ancestor using the contract tie-break:
     * min up+down, then min |up-down|, then min up, then min id.
     */
    fun lowestCommonAncestor(graph: FamilyGraph, fromId: String, toId: String): Lca? {
        if (fromId !in graph.people || toId !in graph.people) return null
        val fromAnc = ancestors(graph, fromId)
        val toAnc = ancestors(graph, toId)
        var best: Lca? = null
        for ((id, up) in fromAnc) {
            val down = toAnc[id] ?: continue
            val candidate = Lca(id, up, down)
            if (best == null || isBetterLca(candidate, best)) best = candidate
        }
        return best
    }

    private fun isBetterLca(candidate: Lca, best: Lca): Boolean {
        val candSum = candidate.up + candidate.down
        val bestSum = best.up + best.down
        if (candSum != bestSum) return candSum < bestSum
        val candDiff = kotlin.math.abs(candidate.up - candidate.down)
        val bestDiff = kotlin.math.abs(best.up - best.down)
        if (candDiff != bestDiff) return candDiff < bestDiff
        if (candidate.up != best.up) return candidate.up < best.up
        return candidate.personId < best.personId
    }

    fun relate(graph: FamilyGraph, fromId: String, toId: String): Relation? {
        if (fromId !in graph.people || toId !in graph.people) return null
        if (fromId == toId) return Relation(RelationKind.SELF)

        val lca = lowestCommonAncestor(graph, fromId, toId)
        if (lca != null) {
            val a = lca.up
            val b = lca.down
            return when {
                a >= 1 && b == 0 -> Relation(RelationKind.ANCESTOR, up = a, down = 0)
                a == 0 && b >= 1 -> Relation(RelationKind.DESCENDANT, up = 0, down = b)
                a == 1 && b == 1 -> {
                    val fromBio = graph.biologicalParentsOf(fromId).map { it.parentId }.toSet()
                    val toBio = graph.biologicalParentsOf(toId).map { it.parentId }.toSet()
                    val shared = fromBio.intersect(toBio).size
                    Relation(RelationKind.SIBLING, up = 1, down = 1, half = shared < 2)
                }
                a == 1 && b >= 2 -> Relation(RelationKind.NIECE_NEPHEW, up = 1, down = b)
                a >= 2 && b == 1 -> Relation(RelationKind.AUNT_UNCLE, up = a, down = 1)
                a >= 2 && b >= 2 -> Relation(
                    RelationKind.COUSIN,
                    up = a,
                    down = b,
                    removed = kotlin.math.abs(a - b),
                )
                else -> null
            }
        }

        // Direct union partner.
        val directUnions = graph.unionsOf(fromId).filter { u ->
            u.aId == toId || u.bId == toId
        }
        if (directUnions.isNotEmpty()) {
            val union = directUnions.minByOrNull { it.kind.ordinal }!!
            val kind = when (union.kind) {
                UnionKind.MARRIED -> RelationKind.SPOUSE
                UnionKind.PARTNER -> RelationKind.PARTNER
                UnionKind.FORMER -> RelationKind.FORMER_SPOUSE
            }
            return Relation(kind, viaUnion = true)
        }

        val fromPartners = graph.partnerIds(fromId)
            .filter { it in graph.people && it != fromId }
            .distinct()

        // PARENT_IN_LAW: to is a blood parent of from's partner.
        if (fromPartners.any { partner ->
                graph.bloodParentsOf(partner).any { it.parentId == toId }
            }
        ) {
            return Relation(RelationKind.PARENT_IN_LAW, viaUnion = true)
        }

        // CHILD_IN_LAW: to is union partner of one of from's blood children.
        val fromBloodChildren = graph.childLinksOf(fromId)
            .filter { it.kind == LinkKind.BIOLOGICAL || it.kind == LinkKind.ADOPTIVE }
            .map { it.childId }
            .distinct()
        if (fromBloodChildren.any { childId -> toId in graph.partnerIds(childId) }) {
            return Relation(RelationKind.CHILD_IN_LAW, viaUnion = true)
        }

        // SIBLING_IN_LAW: to is blood sibling of from's partner,
        // or union partner of from's blood sibling.
        val fromBloodParentIds = graph.bloodParentsOf(fromId).map { it.parentId }.toSet()
        val toBloodParentIds = graph.bloodParentsOf(toId).map { it.parentId }.toSet()
        val partnerBloodSibling = fromPartners.any { partner ->
            graph.bloodParentsOf(partner).any { it.parentId in toBloodParentIds }
        }
        if (partnerBloodSibling) {
            return Relation(RelationKind.SIBLING_IN_LAW, viaUnion = true)
        }
        val bloodSiblings = fromBloodParentIds
            .flatMap { parentId -> graph.childLinksOf(parentId) }
            .filter { it.kind == LinkKind.BIOLOGICAL || it.kind == LinkKind.ADOPTIVE }
            .map { it.childId }
            .filter { it != fromId }
            .distinct()
        if (bloodSiblings.any { siblingId -> toId in graph.partnerIds(siblingId) }) {
            return Relation(RelationKind.SIBLING_IN_LAW, viaUnion = true)
        }

        // STEP_PARENT: direct STEP parent link, or union partner of from's parent.
        val directStepParent = graph.parentLinksOf(fromId)
            .any { it.parentId == toId && it.kind == LinkKind.STEP }
        if (directStepParent) {
            return Relation(RelationKind.STEP_PARENT, viaUnion = false)
        }
        val fromParentIds = graph.parentLinksOf(fromId).map { it.parentId }.distinct()
        if (fromParentIds.any { parentId -> toId in graph.partnerIds(parentId) } &&
            graph.parentLinksOf(fromId).none { it.parentId == toId }
        ) {
            return Relation(RelationKind.STEP_PARENT, viaUnion = true)
        }

        // STEP_CHILD: direct STEP child link, or child of from's partner not child of from.
        val directStepChild = graph.parentLinksOf(toId)
            .any { it.parentId == fromId && it.kind == LinkKind.STEP }
        if (directStepChild) {
            return Relation(RelationKind.STEP_CHILD, viaUnion = false)
        }
        val partnerChild = fromPartners.any { partner ->
            graph.parentLinksOf(toId).any { it.parentId == partner }
        }
        if (partnerChild && graph.parentLinksOf(toId).none { it.parentId == fromId }) {
            return Relation(RelationKind.STEP_CHILD, viaUnion = true)
        }

        // Remaining: connected in the undirected graph (parent links + unions).
        if (connectedUndirected(graph, fromId, toId)) {
            return Relation(RelationKind.RELATED_BY_MARRIAGE, viaUnion = true)
        }
        return null
    }

    private fun connectedUndirected(graph: FamilyGraph, fromId: String, toId: String): Boolean {
        val adjacency = HashMap<String, MutableList<String>>()
        fun addEdge(a: String, b: String) {
            if (a !in graph.people || b !in graph.people || a == b) return
            adjacency.getOrPut(a) { mutableListOf() }.add(b)
            adjacency.getOrPut(b) { mutableListOf() }.add(a)
        }
        for (link in graph.parentLinks) addEdge(link.childId, link.parentId)
        for (union in graph.unions) addEdge(union.aId, union.bId)

        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(fromId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == toId) return true
            if (!visited.add(current)) continue
            for (next in adjacency[current].orEmpty()) {
                if (next !in visited) queue.add(next)
            }
        }
        return false
    }
}
