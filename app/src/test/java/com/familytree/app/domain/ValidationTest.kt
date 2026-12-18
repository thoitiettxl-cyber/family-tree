package com.familytree.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {

    private fun build(
        people: List<Person>,
        links: List<ParentLink> = emptyList(),
        unions: List<Union> = emptyList(),
    ): FamilyGraph = FamilyGraph.from(people, links, unions)

    private fun person(
        id: String,
        birth: PartialDate? = null,
        death: PartialDate? = null,
        isLiving: Boolean = true,
        placeholder: Boolean = false,
    ) = Person(
        id = id,
        givenName = id,
        birth = birth,
        death = death,
        isLiving = isLiving,
        isPlaceholder = placeholder,
    )

    private fun link(child: String, parent: String, kind: LinkKind = LinkKind.BIOLOGICAL) =
        ParentLink(child, parent, kind)

    @Test
    fun selfParentIsBlocked() {
        val graph = build(listOf(person("A")))
        val result = FamilyValidator.validateParentLink(graph, "A", "A", LinkKind.BIOLOGICAL)
        assertEquals(LinkValidation.Blocked(LinkBlockReason.SELF_PARENT), result)
    }

    @Test
    fun cycleIsBlocked() {
        val graph = build(
            people = listOf(person("A"), person("B"), person("C")),
            links = listOf(link("B", "A"), link("C", "B")),
        )
        // A -> C would make A a child of C while C already descends from A.
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.CYCLE),
            FamilyValidator.validateParentLink(graph, "A", "C", LinkKind.BIOLOGICAL),
        )
        // Direct two-node cycle attempt.
        val two = build(
            people = listOf(person("A"), person("B")),
            links = listOf(link("B", "A")),
        )
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.CYCLE),
            FamilyValidator.validateParentLink(two, "A", "B", LinkKind.BIOLOGICAL),
        )
    }

    @Test
    fun thirdBiologicalParentBlockedButTwoAllowed() {
        val base = build(listOf(person("C"), person("P1"), person("P2"), person("P3")))
        assertEquals(
            LinkValidation.Allowed,
            FamilyValidator.validateParentLink(base, "C", "P1", LinkKind.BIOLOGICAL),
        )
        val one = base.copy(parentLinks = listOf(link("C", "P1")))
        assertEquals(
            LinkValidation.Allowed,
            FamilyValidator.validateParentLink(one, "C", "P2", LinkKind.BIOLOGICAL),
        )
        val two = base.copy(parentLinks = listOf(link("C", "P1"), link("C", "P2")))
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.MAX_BIOLOGICAL_PARENTS),
            FamilyValidator.validateParentLink(two, "C", "P3", LinkKind.BIOLOGICAL),
        )
        assertEquals(
            LinkValidation.Allowed,
            FamilyValidator.validateParentLink(two, "C", "P3", LinkKind.ADOPTIVE),
        )
        assertEquals(
            LinkValidation.Allowed,
            FamilyValidator.validateParentLink(two, "C", "P3", LinkKind.STEP),
        )
    }

    @Test
    fun duplicateLinkIsBlocked() {
        val graph = build(
            people = listOf(person("C"), person("A")),
            links = listOf(link("C", "A", LinkKind.BIOLOGICAL)),
        )
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.DUPLICATE_LINK),
            FamilyValidator.validateParentLink(graph, "C", "A", LinkKind.BIOLOGICAL),
        )
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.DUPLICATE_LINK),
            FamilyValidator.validateParentLink(graph, "C", "A", LinkKind.ADOPTIVE),
        )
    }

    @Test
    fun missingPersonIsBlocked() {
        val graph = build(listOf(person("A")))
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.MISSING_PERSON),
            FamilyValidator.validateParentLink(graph, "A", "Missing", LinkKind.BIOLOGICAL),
        )
        assertEquals(
            LinkValidation.Blocked(LinkBlockReason.MISSING_PERSON),
            FamilyValidator.validateParentLink(graph, "Missing", "A", LinkKind.BIOLOGICAL),
        )
    }

    @Test
    fun warningsCoverAllKindsConservatively() {
        val graph = build(
            people = listOf(
                person("bornAfterDeath", birth = PartialDate(1950, 1, 1), death = PartialDate(1940, 1, 1)),
                person("deadParent", death = PartialDate(2000, 6, 1), isLiving = false),
                person("childAfterDeath", birth = PartialDate(2001, 1, 1)),
                person("youngParent", birth = PartialDate(2000, 1, 1)),
                person("youngChild", birth = PartialDate(2010, 1, 1)),
                person("exactParent", birth = PartialDate(2000, 6, 15)),
                person("exactBefore", birth = PartialDate(2012, 6, 14)),
                person("exactOn", birth = PartialDate(2012, 6, 15)),
                person("lateParent", birth = PartialDate(2020, 1, 1)),
                person("earlyChild", birth = PartialDate(2010, 1, 1)),
                person("partialParent", birth = PartialDate(2000)),
                person("partialChild", birth = PartialDate(2012)),
                person("uncertainParent", death = PartialDate(2012)),
                person("uncertainChild", birth = PartialDate(2012)),
            ),
            links = listOf(
                link("childAfterDeath", "deadParent"),
                link("youngChild", "youngParent"),
                link("exactBefore", "exactParent"),
                link("exactOn", "exactParent"),
                link("earlyChild", "lateParent"),
                link("partialChild", "partialParent"),
                link("uncertainChild", "uncertainParent"),
            ),
        )

        val warnings = FamilyValidator.warnings(graph)

        assertTrue(warnings.any {
            it.kind == WarningKind.BORN_AFTER_DEATH && it.personIds == listOf("bornAfterDeath")
        })
        assertTrue(warnings.any {
            it.kind == WarningKind.CHILD_BORN_AFTER_PARENT_DEATH &&
                it.personIds == listOf("childAfterDeath", "deadParent")
        })
        assertTrue(warnings.any {
            it.kind == WarningKind.PARENT_TOO_YOUNG &&
                it.personIds == listOf("youngParent", "youngChild")
        })
        assertTrue(warnings.any {
            it.kind == WarningKind.PARENT_TOO_YOUNG &&
                it.personIds == listOf("exactParent", "exactBefore")
        })
        assertFalse(warnings.any {
            it.kind == WarningKind.PARENT_TOO_YOUNG && "exactOn" in it.personIds
        })
        assertTrue(warnings.any {
            it.kind == WarningKind.PARENT_BORN_AFTER_CHILD &&
                it.personIds == listOf("lateParent", "earlyChild")
        })
        assertFalse(warnings.any {
            it.kind == WarningKind.PARENT_TOO_YOUNG && "lateParent" in it.personIds
        })
        // Partial dates with 12-year gap cannot prove the child came before the 12th birthday.
        assertFalse(warnings.any {
            it.kind == WarningKind.PARENT_TOO_YOUNG && "partialChild" in it.personIds
        })
        // Same death/birth year with only partial dates is uncertain -> no warning.
        assertFalse(warnings.any { "uncertainChild" in it.personIds })

        // Deterministic ordering across repeated calls.
        assertEquals(warnings, FamilyValidator.warnings(graph))

        assertEquals(
            listOf(WarningKind.BORN_AFTER_DEATH),
            FamilyValidator.warningsForPersons(graph, setOf("bornAfterDeath")).map { it.kind },
        )
        val filtered = FamilyValidator.warningsForPersons(graph, setOf("childAfterDeath"))
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { "childAfterDeath" in it.personIds })
        assertTrue(FamilyValidator.warningsForPersons(graph, setOf("nobody")).isEmpty())
        assertTrue(FamilyValidator.warningsForPersons(graph, emptySet()).isEmpty())
    }

    @Test
    fun plannerBaseMissingAndDuplicateId() {
        val graph = build(listOf(person("A")))
        assertEquals(
            AddRelativePlan.BaseMissing,
            RelativePlanner.planAddRelative(graph, "Missing", RelativeType.PARENT, person("P")),
        )
        val duplicate = RelativePlanner.planAddRelative(
            graph,
            "A",
            RelativeType.CHILD,
            person("A"),
        )
        assertEquals(
            AddRelativePlan.Blocked(LinkBlockReason.DUPLICATE_LINK),
            duplicate,
        )
    }

    @Test
    fun plannerParentAndChild() {
        val graph = build(listOf(person("A")))

        val parentPlan = RelativePlanner.planAddRelative(
            graph,
            "A",
            RelativeType.PARENT,
            person("P"),
        )
        assertTrue(parentPlan is AddRelativePlan.Ready)
        val parentReady = parentPlan as AddRelativePlan.Ready
        assertEquals(listOf("P"), parentReady.peopleToInsert.map { it.id })
        assertEquals(listOf(ParentLink("A", "P", LinkKind.BIOLOGICAL)), parentReady.parentLinks)
        assertTrue(parentReady.unions.isEmpty())
        assertTrue(parentReady.warnings.isEmpty())

        val childPlan = RelativePlanner.planAddRelative(
            graph,
            "A",
            RelativeType.CHILD,
            person("C"),
            linkKind = LinkKind.ADOPTIVE,
        )
        assertTrue(childPlan is AddRelativePlan.Ready)
        val childReady = childPlan as AddRelativePlan.Ready
        assertEquals(listOf("C"), childReady.peopleToInsert.map { it.id })
        assertEquals(listOf(ParentLink("C", "A", LinkKind.ADOPTIVE)), childReady.parentLinks)

        val fullGraph = build(
            people = listOf(person("B"), person("P1"), person("P2")),
            links = listOf(link("B", "P1"), link("B", "P2")),
        )
        assertEquals(
            AddRelativePlan.Blocked(LinkBlockReason.MAX_BIOLOGICAL_PARENTS),
            RelativePlanner.planAddRelative(fullGraph, "B", RelativeType.PARENT, person("P3")),
        )
        val adoptivePlan = RelativePlanner.planAddRelative(
            fullGraph,
            "B",
            RelativeType.PARENT,
            person("P3"),
            linkKind = LinkKind.ADOPTIVE,
        )
        assertTrue(adoptivePlan is AddRelativePlan.Ready)
    }

    @Test
    fun plannerSpouse() {
        val graph = build(listOf(person("A")))
        val plan = RelativePlanner.planAddRelative(
            graph,
            "A",
            RelativeType.SPOUSE,
            person("S"),
            unionKind = UnionKind.PARTNER,
        )
        assertTrue(plan is AddRelativePlan.Ready)
        val ready = plan as AddRelativePlan.Ready
        assertEquals(listOf("S"), ready.peopleToInsert.map { it.id })
        assertTrue(ready.parentLinks.isEmpty())
        assertEquals(1, ready.unions.size)
        val union = ready.unions.single()
        assertNotNull(union.id)
        assertTrue(union.id.isNotBlank())
        assertEquals("A", union.aId)
        assertEquals("S", union.bId)
        assertEquals(UnionKind.PARTNER, union.kind)
    }

    @Test
    fun plannerSiblingWithoutParentsCreatesPlaceholder() {
        val graph = build(listOf(person("Base")))
        val plan = RelativePlanner.planAddRelative(
            graph,
            "Base",
            RelativeType.SIBLING,
            person("Sib"),
        )
        assertTrue(plan is AddRelativePlan.Ready)
        val ready = plan as AddRelativePlan.Ready
        assertEquals(2, ready.peopleToInsert.size)
        val placeholder = ready.peopleToInsert.single { it.isPlaceholder }
        assertEquals("", placeholder.givenName)
        assertTrue(ready.peopleToInsert.any { it.id == "Sib" && !it.isPlaceholder })
        assertEquals(2, ready.parentLinks.size)
        assertTrue(
            ready.parentLinks.any {
                it.childId == "Base" && it.parentId == placeholder.id && it.kind == LinkKind.BIOLOGICAL
            },
        )
        assertTrue(
            ready.parentLinks.any {
                it.childId == "Sib" && it.parentId == placeholder.id && it.kind == LinkKind.BIOLOGICAL
            },
        )
        assertTrue(ready.unions.isEmpty())
    }

    @Test
    fun plannerSiblingMirrorsExistingParentsAndCapsBiological() {
        val graph = build(
            people = listOf(
                person("Base"),
                person("A1"),
                person("A2"),
                person("A3", placeholder = true),
            ),
            links = listOf(
                link("Base", "A1", LinkKind.BIOLOGICAL),
                link("Base", "A2", LinkKind.BIOLOGICAL),
                link("Base", "A3", LinkKind.ADOPTIVE),
            ),
        )
        val plan = RelativePlanner.planAddRelative(
            graph,
            "Base",
            RelativeType.SIBLING,
            person("Sib"),
        )
        assertTrue(plan is AddRelativePlan.Ready)
        val ready = plan as AddRelativePlan.Ready
        assertEquals(listOf("Sib"), ready.peopleToInsert.map { it.id })
        assertFalse(ready.peopleToInsert.any { it.isPlaceholder })
        assertEquals(3, ready.parentLinks.size)
        assertTrue(ready.parentLinks.contains(ParentLink("Sib", "A1", LinkKind.BIOLOGICAL)))
        assertTrue(ready.parentLinks.contains(ParentLink("Sib", "A2", LinkKind.BIOLOGICAL)))
        assertTrue(ready.parentLinks.contains(ParentLink("Sib", "A3", LinkKind.ADOPTIVE)))

        // Even if base data somehow carries three biological parents, never mirror more than two.
        val overfull = build(
            people = listOf(person("Base"), person("A1"), person("A2"), person("A3")),
            links = listOf(
                link("Base", "A1", LinkKind.BIOLOGICAL),
                link("Base", "A2", LinkKind.BIOLOGICAL),
                link("Base", "A3", LinkKind.BIOLOGICAL),
            ),
        )
        val capped = RelativePlanner.planAddRelative(
            overfull,
            "Base",
            RelativeType.SIBLING,
            person("Sib"),
        )
        assertTrue(capped is AddRelativePlan.Ready)
        val bioLinks = (capped as AddRelativePlan.Ready).parentLinks.filter {
            it.kind == LinkKind.BIOLOGICAL
        }
        assertEquals(2, bioLinks.size)
    }

    @Test
    fun plannerSiblingBlockedByMissingParentPerson() {
        val graph = build(
            people = listOf(person("Base")),
            links = listOf(link("Base", "Ghost")),
        )
        assertEquals(
            AddRelativePlan.Blocked(LinkBlockReason.MISSING_PERSON),
            RelativePlanner.planAddRelative(graph, "Base", RelativeType.SIBLING, person("Sib")),
        )
    }

    @Test
    fun plannerWarningsFilteredToNewPersonOrBase() {
        val graph = build(
            people = listOf(
                person("Base", birth = PartialDate(2000, 1, 1)),
                person("Parent", birth = PartialDate(1990, 1, 1)),
                person("Other", birth = PartialDate(1950, 1, 1), death = PartialDate(1940, 1, 1)),
            ),
            links = listOf(link("Base", "Parent")),
        )
        // New sibling born 2005 (parent age 15): PARENT_TOO_YOUNG involves Sib and Parent.
        val plan = RelativePlanner.planAddRelative(
            graph,
            "Base",
            RelativeType.SIBLING,
            person("Sib", birth = PartialDate(2005, 1, 1)),
        )
        assertTrue(plan is AddRelativePlan.Ready)
        val ready = plan as AddRelativePlan.Ready
        assertTrue(ready.warnings.any { "Sib" in it.personIds || "Base" in it.personIds })
        assertFalse(ready.warnings.any { "Other" in it.personIds })
    }
}
