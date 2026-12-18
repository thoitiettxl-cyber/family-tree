package com.familytree.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationshipEngineTest {

    private fun build(
        people: List<String>,
        links: List<Triple<String, String, LinkKind>> = emptyList(),
        unions: List<Triple<String, String, UnionKind>> = emptyList(),
    ): FamilyGraph {
        val persons = people.map { Person(id = it, givenName = it) }
        val parentLinks = links.map { ParentLink(it.first, it.second, it.third) }
        val unionList = unions.mapIndexed { index, u -> Union("u$index", u.first, u.second, u.third) }
        return FamilyGraph.from(persons, parentLinks, unionList)
    }

    private fun bio(child: String, parent: String) = Triple(child, parent, LinkKind.BIOLOGICAL)

    @Test
    fun lcaTieBreaksBySmallestId() {
        val graph = build(
            people = listOf("A", "B", "C", "D"),
            links = listOf(bio("C", "B"), bio("C", "A"), bio("D", "B"), bio("D", "A")),
        )
        val lca = RelationshipEngine.lowestCommonAncestor(graph, "C", "D")
        assertEquals(Lca("A", 1, 1), lca)

        val relation = RelationshipEngine.relate(graph, "C", "D")
        assertEquals(Relation(RelationKind.SIBLING, up = 1, down = 1, half = false), relation)
    }

    @Test
    fun lcaTiePrefersSmallerUpWhenSumAndDifferenceTie() {
        // Y -> X -> F; Y -> T; X -> M -> T. Common ancestors of F and T:
        // X at (1,2) and Y at (2,1): same sum=3, same diff=1, smaller up wins.
        val graph = build(
            people = listOf("Y", "X", "M", "T", "F"),
            links = listOf(
                bio("X", "Y"),
                bio("T", "Y"),
                bio("T", "M"),
                bio("M", "X"),
                bio("F", "X"),
            ),
        )
        assertEquals(Lca("X", 1, 2), RelationshipEngine.lowestCommonAncestor(graph, "F", "T"))
        assertEquals(
            Relation(RelationKind.NIECE_NEPHEW, up = 1, down = 2),
            RelationshipEngine.relate(graph, "F", "T"),
        )
    }

    @Test
    fun siblingFullOnlyWhenSharingTwoBiologicalParents() {
        val full = build(
            people = listOf("A", "B", "C", "D"),
            links = listOf(bio("C", "A"), bio("C", "B"), bio("D", "A"), bio("D", "B")),
        )
        val fullRelation = RelationshipEngine.relate(full, "C", "D")
        assertEquals(RelationKind.SIBLING, fullRelation?.kind)
        assertFalse(fullRelation!!.half)
        assertEquals(1, fullRelation.up)
        assertEquals(1, fullRelation.down)

        val half = build(
            people = listOf("A", "B", "C", "D"),
            links = listOf(bio("C", "A"), bio("D", "A"), bio("D", "B")),
        )
        val halfRelation = RelationshipEngine.relate(half, "C", "D")
        assertEquals(RelationKind.SIBLING, halfRelation?.kind)
        assertTrue(halfRelation!!.half)

        // Two shared parents, but one link is adoptive: only one shared BIOLOGICAL parent.
        val adopted = build(
            people = listOf("A", "B", "C", "D"),
            links = listOf(
                bio("C", "A"),
                bio("C", "B"),
                bio("D", "A"),
                Triple("D", "B", LinkKind.ADOPTIVE),
            ),
        )
        val adoptedRelation = RelationshipEngine.relate(adopted, "C", "D")
        assertEquals(RelationKind.SIBLING, adoptedRelation?.kind)
        assertTrue(adoptedRelation!!.half)
    }

    @Test
    fun ancestorsIncludeBiologicalAndAdoptiveOnly() {
        val graph = build(
            people = listOf("C", "Bio", "Adopt", "Step"),
            links = listOf(
                bio("C", "Bio"),
                Triple("C", "Adopt", LinkKind.ADOPTIVE),
                Triple("C", "Step", LinkKind.STEP),
            ),
        )
        val ancestors = RelationshipEngine.ancestors(graph, "C")
        assertEquals(mapOf("C" to 0, "Bio" to 1, "Adopt" to 1), ancestors)
        assertEquals(1, ancestors["Bio"])
        assertEquals(1, ancestors["Adopt"])
        assertFalse(ancestors.containsKey("Step"))
    }

    @Test
    fun parentChildAndSelfRelations() {
        val graph = build(
            people = listOf("A", "C"),
            links = listOf(bio("C", "A")),
        )
        assertEquals(Relation(RelationKind.SELF), RelationshipEngine.relate(graph, "A", "A"))
        assertEquals(
            Relation(RelationKind.ANCESTOR, up = 1),
            RelationshipEngine.relate(graph, "C", "A"),
        )
        assertEquals(
            Relation(RelationKind.DESCENDANT, down = 1),
            RelationshipEngine.relate(graph, "A", "C"),
        )
        assertNull(RelationshipEngine.relate(graph, "A", "missing"))
        assertNull(RelationshipEngine.relate(graph, "missing", "A"))
    }

    @Test
    fun cousinDegreesAndRemoved() {
        // (2,2) first cousins.
        val cousins1 = build(
            people = listOf("R", "A1", "A2", "F", "G"),
            links = listOf(bio("A1", "R"), bio("A2", "R"), bio("F", "A1"), bio("G", "A2")),
        )
        assertEquals(
            Relation(RelationKind.COUSIN, up = 2, down = 2, removed = 0),
            RelationshipEngine.relate(cousins1, "F", "G"),
        )

        // (3,3) second cousins.
        val cousins2 = build(
            people = listOf("R", "A1", "A2", "P1", "P2", "F", "G"),
            links = listOf(
                bio("A1", "R"), bio("A2", "R"),
                bio("P1", "A1"), bio("P2", "A2"),
                bio("F", "P1"), bio("G", "P2"),
            ),
        )
        assertEquals(
            Relation(RelationKind.COUSIN, up = 3, down = 3, removed = 0),
            RelationshipEngine.relate(cousins2, "F", "G"),
        )

        // (2,3) first cousin once removed.
        val onceRemoved = build(
            people = listOf("R", "A1", "A2", "P2", "F", "G"),
            links = listOf(
                bio("A1", "R"), bio("A2", "R"),
                bio("F", "A1"), bio("P2", "A2"), bio("G", "P2"),
            ),
        )
        assertEquals(
            Relation(RelationKind.COUSIN, up = 2, down = 3, removed = 1),
            RelationshipEngine.relate(onceRemoved, "F", "G"),
        )
        assertEquals(
            Relation(RelationKind.COUSIN, up = 3, down = 2, removed = 1),
            RelationshipEngine.relate(onceRemoved, "G", "F"),
        )
    }

    @Test
    fun auntUncleAndNieceNephew() {
        val graph = build(
            people = listOf("R", "A1", "A2", "P1", "F", "S"),
            links = listOf(
                bio("A1", "R"), bio("A2", "R"),
                bio("P1", "A1"), bio("F", "P1"),
            ),
        )
        // F is 3 below R, A2 is 1 below R.
        assertEquals(
            Relation(RelationKind.AUNT_UNCLE, up = 3, down = 1),
            RelationshipEngine.relate(graph, "F", "A2"),
        )
        assertEquals(
            Relation(RelationKind.NIECE_NEPHEW, up = 1, down = 3),
            RelationshipEngine.relate(graph, "A2", "F"),
        )

        val nieceGraph = build(
            people = listOf("R", "A", "B", "C"),
            links = listOf(bio("A", "R"), bio("B", "R"), bio("C", "A")),
        )
        assertEquals(
            Relation(RelationKind.NIECE_NEPHEW, up = 1, down = 2),
            RelationshipEngine.relate(nieceGraph, "B", "C"),
        )
    }

    @Test
    fun directUnionPartnerRelations() {
        val married = build(
            people = listOf("A", "B"),
            unions = listOf(Triple("A", "B", UnionKind.MARRIED)),
        )
        val spouse = RelationshipEngine.relate(married, "A", "B")
        assertEquals(RelationKind.SPOUSE, spouse?.kind)
        assertTrue(spouse!!.viaUnion)
        assertEquals(RelationKind.SPOUSE, RelationshipEngine.relate(married, "B", "A")?.kind)

        val partner = build(
            people = listOf("A", "B"),
            unions = listOf(Triple("A", "B", UnionKind.PARTNER)),
        )
        val partnerRelation = RelationshipEngine.relate(partner, "A", "B")
        assertEquals(RelationKind.PARTNER, partnerRelation?.kind)
        assertTrue(partnerRelation!!.viaUnion)

        val former = build(
            people = listOf("A", "B"),
            unions = listOf(Triple("A", "B", UnionKind.FORMER)),
        )
        val formerRelation = RelationshipEngine.relate(former, "A", "B")
        assertEquals(RelationKind.FORMER_SPOUSE, formerRelation?.kind)
        assertTrue(formerRelation!!.viaUnion)
    }

    @Test
    fun inLawAndStepRelations() {
        val graph = build(
            people = listOf(
                "F", "P", "BP", "C", "CP", "PS", "FP", "FS", "FSP",
                "SP", "SP2", "SC", "PC", "PSP", "U",
            ),
            links = listOf(
                bio("C", "F"), // C is F's blood child
                bio("PS", "BP"), // PS and P are siblings through BP
                bio("P", "BP"), // P's blood parent is BP
                bio("F", "FP"), // FP is F's parent
                bio("FS", "FP"), // FS is F's blood sibling
                Triple("F", "SP", LinkKind.STEP), // SP is F's direct step-parent
                Triple("SC", "F", LinkKind.STEP), // SC is F's direct step-child
                bio("PC", "P"), // PC is P's child, not F's
            ),
            unions = listOf(
                Triple("F", "P", UnionKind.MARRIED),
                Triple("C", "CP", UnionKind.MARRIED),
                Triple("FS", "FSP", UnionKind.MARRIED),
                Triple("PS", "PSP", UnionKind.MARRIED),
                Triple("FP", "SP2", UnionKind.MARRIED),
            ),
        )

        val parentInLaw = RelationshipEngine.relate(graph, "F", "BP")
        assertEquals(RelationKind.PARENT_IN_LAW, parentInLaw?.kind)
        assertTrue(parentInLaw!!.viaUnion)

        val childInLaw = RelationshipEngine.relate(graph, "F", "CP")
        assertEquals(RelationKind.CHILD_IN_LAW, childInLaw?.kind)
        assertTrue(childInLaw!!.viaUnion)

        val siblingInLawByPartnerSibling = RelationshipEngine.relate(graph, "F", "PS")
        assertEquals(RelationKind.SIBLING_IN_LAW, siblingInLawByPartnerSibling?.kind)
        assertTrue(siblingInLawByPartnerSibling!!.viaUnion)

        val siblingInLawBySiblingPartner = RelationshipEngine.relate(graph, "F", "FSP")
        assertEquals(RelationKind.SIBLING_IN_LAW, siblingInLawBySiblingPartner?.kind)
        assertTrue(siblingInLawBySiblingPartner!!.viaUnion)

        val directStepParent = RelationshipEngine.relate(graph, "F", "SP")
        assertEquals(RelationKind.STEP_PARENT, directStepParent?.kind)
        assertFalse(directStepParent!!.viaUnion)

        val unionStepParent = RelationshipEngine.relate(graph, "F", "SP2")
        assertEquals(RelationKind.STEP_PARENT, unionStepParent?.kind)
        assertTrue(unionStepParent!!.viaUnion)

        val directStepChild = RelationshipEngine.relate(graph, "F", "SC")
        assertEquals(RelationKind.STEP_CHILD, directStepChild?.kind)
        assertFalse(directStepChild!!.viaUnion)

        val unionStepChild = RelationshipEngine.relate(graph, "F", "PC")
        assertEquals(RelationKind.STEP_CHILD, unionStepChild?.kind)
        assertTrue(unionStepChild!!.viaUnion)

        // Two union hops away: partner's sibling's partner.
        val byMarriage = RelationshipEngine.relate(graph, "F", "PSP")
        assertEquals(RelationKind.RELATED_BY_MARRIAGE, byMarriage?.kind)
        assertTrue(byMarriage!!.viaUnion)

        // Unrelated person.
        assertNull(RelationshipEngine.relate(graph, "F", "U"))
    }

    @Test
    fun stepParentLinkDoesNotCountAsAncestor() {
        val graph = build(
            people = listOf("F", "SP"),
            links = listOf(Triple("F", "SP", LinkKind.STEP)),
        )
        assertNull(RelationshipEngine.lowestCommonAncestor(graph, "F", "SP"))
        assertEquals(
            Relation(RelationKind.STEP_PARENT, viaUnion = false),
            RelationshipEngine.relate(graph, "F", "SP"),
        )
        assertEquals(
            Relation(RelationKind.STEP_CHILD, viaUnion = false),
            RelationshipEngine.relate(graph, "SP", "F"),
        )
    }

    @Test
    fun unrelatedUnknownIdsReturnNull() {
        val graph = build(people = listOf("A", "B"))
        assertNull(RelationshipEngine.relate(graph, "A", "B"))
        assertNull(RelationshipEngine.relate(graph, "A", "Z"))
        assertNull(RelationshipEngine.lowestCommonAncestor(graph, "A", "B"))
        assertTrue(RelationshipEngine.ancestors(graph, "Z").isEmpty())
        assertNotNull(RelationshipEngine.ancestors(graph, "A")["A"])
    }
}
