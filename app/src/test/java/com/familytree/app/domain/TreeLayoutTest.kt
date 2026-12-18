package com.familytree.app.domain

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TreeLayoutTest {

    private fun build(
        people: List<Person>,
        links: List<ParentLink> = emptyList(),
        unions: List<Union> = emptyList(),
    ): FamilyGraph = FamilyGraph.from(people, links, unions)

    private fun person(id: String, givenName: String = id, placeholder: Boolean = false) =
        Person(id = id, givenName = givenName, isPlaceholder = placeholder)

    private fun bio(child: String, parent: String) =
        ParentLink(child, parent, LinkKind.BIOLOGICAL)

    @Test
    fun emptyGraphReturnsEmpty() {
        assertEquals(TreeLayoutResult.Empty, TreeLayoutEngine.layout(FamilyGraph(), null))
        val empty = TreeLayoutEngine.layout(FamilyGraph(), null)
        assertTrue(empty.nodes.isEmpty())
        assertTrue(empty.edges.isEmpty())
        assertEquals(0f, empty.width, 0f)
        assertEquals(0f, empty.height, 0f)
    }

    @Test
    fun singleNodeUsesMarginsAndDimensions() {
        val graph = build(listOf(person("A")))
        val result = TreeLayoutEngine.layout(graph, "A")
        assertEquals(1, result.nodes.size)
        val node = result.nodes.single()
        assertEquals("A", node.personId)
        assertEquals(TreeLayoutEngine.MARGIN, node.x, 0.001f)
        assertEquals(TreeLayoutEngine.MARGIN, node.y, 0.001f)
        assertEquals(0, node.generation)
        assertEquals(
            TreeLayoutEngine.MARGIN + TreeLayoutEngine.NODE_WIDTH + TreeLayoutEngine.MARGIN,
            result.width,
            0.001f,
        )
        assertEquals(
            TreeLayoutEngine.MARGIN + TreeLayoutEngine.NODE_HEIGHT + TreeLayoutEngine.MARGIN,
            result.height,
            0.001f,
        )
        assertTrue(result.edges.isEmpty())
    }

    @Test
    fun focusFallbackChoosesNonPlaceholderRootThenSmallestId() {
        val graph = build(
            listOf(
                person("rootPlaceholder", givenName = "A", placeholder = true),
                person("rootBeta", givenName = "Beta"),
                person("rootAlpha", givenName = "Alpha"),
            ),
        )
        val byName = TreeLayoutEngine.layout(graph, null, upDepth = 0, downDepth = 0)
        assertEquals(listOf("rootAlpha"), byName.nodes.map { it.personId })
        val missingFocus = TreeLayoutEngine.layout(graph, "doesNotExist", upDepth = 0, downDepth = 0)
        assertEquals(listOf("rootAlpha"), missingFocus.nodes.map { it.personId })

        val onlyPlaceholders = build(
            listOf(
                person("zPlaceholder", placeholder = true),
                person("aPlaceholder", placeholder = true),
            ),
        )
        val fallbackId = TreeLayoutEngine.layout(onlyPlaceholders, null, upDepth = 0, downDepth = 0)
        assertEquals(listOf("aPlaceholder"), fallbackId.nodes.map { it.personId })

        // Non-placeholder child has a parent, so no non-placeholder root exists; smallest id wins.
        val noRealRoot = build(
            listOf(
                person("ZPlaceholderRoot", placeholder = true),
                person("AChild"),
            ),
            links = listOf(bio("AChild", "ZPlaceholderRoot")),
        )
        val childFallback = TreeLayoutEngine.layout(noRealRoot, null, upDepth = 0, downDepth = 0)
        assertEquals(listOf("AChild"), childFallback.nodes.map { it.personId })
    }

    @Test
    fun depthLimitsControlVisibleAncestorsAndDescendants() {
        val graph = build(
            listOf(person("G"), person("P"), person("F"), person("C"), person("GC")),
            links = listOf(
                bio("P", "G"),
                bio("F", "P"),
                bio("C", "F"),
                bio("GC", "C"),
            ),
        )

        val oneEach = TreeLayoutEngine.layout(graph, "F", upDepth = 1, downDepth = 1)
        assertEquals(setOf("P", "F", "C"), oneEach.nodes.map { it.personId }.toSet())

        val zero = TreeLayoutEngine.layout(graph, "F", upDepth = 0, downDepth = 0)
        assertEquals(listOf("F"), zero.nodes.map { it.personId })

        val all = TreeLayoutEngine.layout(graph, "F", upDepth = 2, downDepth = 2)
        assertEquals(setOf("G", "P", "F", "C", "GC"), all.nodes.map { it.personId }.toSet())

        val onlyUp = TreeLayoutEngine.layout(graph, "F", upDepth = 5, downDepth = 0)
        assertEquals(setOf("G", "P", "F"), onlyUp.nodes.map { it.personId }.toSet())
    }

    @Test
    fun parentsAreAboveChildrenAcrossGenerations() {
        val graph = build(
            listOf(person("G"), person("P"), person("F"), person("C"), person("GC")),
            links = listOf(
                bio("P", "G"),
                bio("F", "P"),
                bio("C", "F"),
                bio("GC", "C"),
            ),
        )
        val result = TreeLayoutEngine.layout(graph, "F", upDepth = 2, downDepth = 2)
        val byId = result.nodes.associateBy { it.personId }
        assertEquals(0, byId.getValue("G").generation)
        assertEquals(1, byId.getValue("P").generation)
        assertEquals(2, byId.getValue("F").generation)
        assertEquals(3, byId.getValue("C").generation)
        assertEquals(4, byId.getValue("GC").generation)

        val chain = listOf("G", "P", "F", "C", "GC").map { byId.getValue(it) }
        for (i in 0 until chain.size - 1) {
            val parent = chain[i]
            val child = chain[i + 1]
            assertTrue(parent.y + TreeLayoutEngine.NODE_HEIGHT <= child.y)
        }
        assertEquals(
            TreeLayoutEngine.NODE_HEIGHT + TreeLayoutEngine.V_GAP,
            chain[1].y - chain[0].y,
            0.01f,
        )
        // All nodes share the same column for a single-child chain.
        assertEquals(1, chain.map { it.x }.distinct().size)
    }

    @Test
    fun siblingsAndPartnersAreIncludedWithSpousesOnSameRow() {
        val graph = build(
            people = listOf(
                person("F"), person("S"), person("P1"), person("P2"),
                person("FS"), person("SS"), person("FC"),
            ),
            links = listOf(
                bio("F", "P1"), bio("F", "P2"),
                bio("S", "P1"), bio("S", "P2"),
                bio("FC", "F"),
            ),
            unions = listOf(
                Union("u0", "P1", "P2", UnionKind.MARRIED),
                Union("u1", "F", "FS", UnionKind.MARRIED),
                Union("u2", "S", "SS", UnionKind.MARRIED),
            ),
        )
        val result = TreeLayoutEngine.layout(graph, "F", upDepth = 1, downDepth = 0)

        val visibleIds = result.nodes.map { it.personId }.toSet()
        assertEquals(setOf("F", "S", "P1", "P2", "FS", "SS"), visibleIds)
        assertFalse(visibleIds.contains("FC"))

        val byId = result.nodes.associateBy { it.personId }
        // Spouses share a row and are side by side.
        assertEquals(byId.getValue("F").y, byId.getValue("FS").y, 0.001f)
        assertEquals(byId.getValue("S").y, byId.getValue("SS").y, 0.001f)
        assertEquals(byId.getValue("P1").y, byId.getValue("P2").y, 0.001f)
        assertEquals(byId.getValue("F").generation, byId.getValue("FS").generation)

        fun assertSpousePair(leftId: String, rightId: String) {
            val left = byId.getValue(leftId)
            val right = byId.getValue(rightId)
            val ordered = listOf(left, right).sortedBy { it.x }
            assertEquals(
                TreeLayoutEngine.NODE_WIDTH + TreeLayoutEngine.MEMBER_GAP,
                ordered[1].x - ordered[0].x,
                0.01f,
            )
        }
        assertSpousePair("F", "FS")
        assertSpousePair("S", "SS")
        assertSpousePair("P1", "P2")

        // Parents are above their children.
        val parentY = byId.getValue("P1").y
        assertTrue(parentY + TreeLayoutEngine.NODE_HEIGHT <= byId.getValue("F").y)
        assertTrue(parentY + TreeLayoutEngine.NODE_HEIGHT <= byId.getValue("S").y)

        // No overlapping nodes on the same row.
        for ((_, row) in result.nodes.groupBy { it.y }) {
            val sorted = row.sortedBy { it.x }
            for (i in 0 until sorted.size - 1) {
                assertTrue(sorted[i].x + TreeLayoutEngine.NODE_WIDTH <= sorted[i + 1].x + 0.01f)
            }
        }

        // Coordinates and bounds.
        for (node in result.nodes) {
            assertTrue(node.x >= TreeLayoutEngine.MARGIN)
            assertTrue(node.y >= TreeLayoutEngine.MARGIN)
            assertTrue(node.x + TreeLayoutEngine.NODE_WIDTH <= result.width)
            assertTrue(node.y + TreeLayoutEngine.NODE_HEIGHT <= result.height)
        }
        assertTrue(result.width >= result.nodes.maxOf { it.x + TreeLayoutEngine.NODE_WIDTH })
        assertTrue(result.height >= result.nodes.maxOf { it.y + TreeLayoutEngine.NODE_HEIGHT })

        // Edges only connect visible people, with parent -> child and union a -> b.
        assertTrue(result.edges.contains(TreeEdge("P1", "F", TreeEdgeKind.PARENT_CHILD)))
        assertTrue(result.edges.contains(TreeEdge("P2", "S", TreeEdgeKind.PARENT_CHILD)))
        assertTrue(result.edges.contains(TreeEdge("F", "FS", TreeEdgeKind.UNION)))
        assertTrue(result.edges.contains(TreeEdge("S", "SS", TreeEdgeKind.UNION)))
        assertTrue(result.edges.contains(TreeEdge("P1", "P2", TreeEdgeKind.UNION)))
        assertTrue(result.edges.none { it.fromId == "FC" || it.toId == "FC" })

        // Deterministic output.
        assertEquals(result, TreeLayoutEngine.layout(graph, "F", upDepth = 1, downDepth = 0))
    }

    @Test
    fun nodesAndEdgesAreSortedDeterministically() {
        val graph = build(
            people = listOf(person("F"), person("S"), person("P1"), person("P2"), person("FS")),
            links = listOf(
                bio("F", "P1"), bio("F", "P2"),
                bio("S", "P1"), bio("S", "P2"),
            ),
            unions = listOf(
                Union("u0", "P1", "P2"),
                Union("u1", "F", "FS"),
            ),
        )
        val result = TreeLayoutEngine.layout(graph, "F", upDepth = 2, downDepth = 2)
        val expectedNodesOrder = result.nodes.sortedWith(
            compareBy<TreeNodePosition>({ it.generation }, { it.x }, { it.personId }),
        )
        assertEquals(expectedNodesOrder, result.nodes)
        val expectedEdgesOrder = result.edges.sortedWith(
            compareBy<TreeEdge>({ it.fromId }, { it.toId }, { it.kind.ordinal }),
        )
        assertEquals(expectedEdgesOrder, result.edges)
        assertTrue(result.edges.size >= 5)
    }

    @Test
    fun siblingVisibleEvenWhenUpDepthIsZero() {
        val graph = build(
            people = listOf(person("F"), person("S"), person("P")),
            links = listOf(bio("F", "P"), bio("S", "P")),
        )
        val result = TreeLayoutEngine.layout(graph, "F", upDepth = 0, downDepth = 0)
        assertEquals(setOf("F", "S"), result.nodes.map { it.personId }.toSet())
        val byId = result.nodes.associateBy { it.personId }
        assertEquals(byId.getValue("F").y, byId.getValue("S").y, 0.001f)
        assertTrue(abs(byId.getValue("F").x - byId.getValue("S").x) > TreeLayoutEngine.NODE_WIDTH)
    }

    @Test
    fun descendantsBeyondDepthExcludedButTheirParentsIncluded() {
        val graph = build(
            people = listOf(person("F"), person("C"), person("GC")),
            links = listOf(bio("C", "F"), bio("GC", "C")),
        )
        val result = TreeLayoutEngine.layout(graph, "F", upDepth = 0, downDepth = 1)
        assertEquals(setOf("F", "C"), result.nodes.map { it.personId }.toSet())
        assertTrue(result.edges.contains(TreeEdge("F", "C", TreeEdgeKind.PARENT_CHILD)))
        assertTrue(result.edges.none { it.fromId == "GC" || it.toId == "GC" })
    }
}
