package com.familytree.app.domain

/**
 * Generation numbers: root ancestors have generation 0; a child's generation is
 * max(parent generation) + 1; union partners share the same generation.
 */
object Generation {
    fun compute(graph: FamilyGraph): Map<String, Int> {
        if (graph.people.isEmpty()) return emptyMap()
        val gen = graph.people.keys.associateWith { 0 }.toMutableMap()

        // Longest path over parent -> child edges (Kahn's algorithm; cycles tolerated defensively).
        val distinctParents = graph.people.keys.associateWith { mutableSetOf<String>() }
        for (link in graph.parentLinks) {
            if (link.parentId in graph.people && link.childId in graph.people) {
                distinctParents.getValue(link.childId).add(link.parentId)
            }
        }
        val children = graph.people.keys.associateWith { mutableListOf<String>() }
        for ((child, parents) in distinctParents) {
            for (p in parents) children.getValue(p).add(child)
        }
        val indegree = distinctParents.mapValues { it.value.size }.toMutableMap()
        val queue = ArrayDeque<String>()
        for ((id, deg) in indegree) if (deg == 0) queue.add(id)
        var processed = 0
        while (queue.isNotEmpty()) {
            val p = queue.removeFirst()
            processed++
            val pGen = gen.getValue(p)
            for (c in children.getValue(p)) {
                if (pGen + 1 > gen.getValue(c)) gen[c] = pGen + 1
                val d = indegree.getValue(c) - 1
                indegree[c] = d
                if (d == 0) queue.add(c)
            }
        }
        if (processed < graph.people.size) {
            // Defensive: cyclic data should never pass validation; keep remaining nodes at 0.
            processed = processed
        }

        // Align union partners to the same generation and propagate to descendants.
        val maxIterations = graph.people.size * 4 + 16
        repeat(maxIterations) {
            var changed = false
            for (u in graph.unions) {
                if (u.aId !in graph.people || u.bId !in graph.people || u.aId == u.bId) continue
                val ga = gen.getValue(u.aId)
                val gb = gen.getValue(u.bId)
                if (ga != gb) {
                    val max = maxOf(ga, gb)
                    gen[u.aId] = max
                    gen[u.bId] = max
                    changed = true
                }
            }
            for ((child, parents) in distinctParents) {
                if (parents.isEmpty()) continue
                val maxParent = parents.maxOf { gen.getValue(it) }
                if (gen.getValue(child) < maxParent + 1) {
                    gen[child] = maxParent + 1
                    changed = true
                }
            }
            if (!changed) return gen
        }
        return gen
    }
}
