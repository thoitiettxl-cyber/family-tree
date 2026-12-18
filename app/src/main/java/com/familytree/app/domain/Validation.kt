package com.familytree.app.domain

import java.time.LocalDate
import java.util.UUID

enum class LinkBlockReason {
    SELF_PARENT,
    CYCLE,
    MAX_BIOLOGICAL_PARENTS,
    DUPLICATE_LINK,
    MISSING_PERSON,
}

sealed interface LinkValidation {
    data object Allowed : LinkValidation
    data class Blocked(val reason: LinkBlockReason) : LinkValidation
}

enum class WarningKind {
    BORN_AFTER_DEATH,
    CHILD_BORN_AFTER_PARENT_DEATH,
    PARENT_TOO_YOUNG,
    PARENT_BORN_AFTER_CHILD,
}

data class FamilyWarning(
    val kind: WarningKind,
    val personIds: List<String>,
)

enum class RelativeType {
    PARENT,
    SPOUSE,
    CHILD,
    SIBLING,
}

sealed interface AddRelativePlan {
    data class Ready(
        val peopleToInsert: List<Person>,
        val parentLinks: List<ParentLink>,
        val unions: List<Union>,
        val warnings: List<FamilyWarning>,
    ) : AddRelativePlan

    data class Blocked(val reason: LinkBlockReason) : AddRelativePlan

    data object BaseMissing : AddRelativePlan
}

object FamilyValidator {

    fun validateParentLink(
        graph: FamilyGraph,
        childId: String,
        parentId: String,
        kind: LinkKind,
    ): LinkValidation {
        if (childId !in graph.people || parentId !in graph.people) {
            return LinkValidation.Blocked(LinkBlockReason.MISSING_PERSON)
        }
        if (childId == parentId) {
            return LinkValidation.Blocked(LinkBlockReason.SELF_PARENT)
        }
        if (graph.parentLinksOf(childId).any { it.parentId == parentId }) {
            return LinkValidation.Blocked(LinkBlockReason.DUPLICATE_LINK)
        }
        if (isReachableUpward(graph, fromId = parentId, targetId = childId)) {
            return LinkValidation.Blocked(LinkBlockReason.CYCLE)
        }
        if (kind == LinkKind.BIOLOGICAL &&
            graph.biologicalParentsOf(childId).map { it.parentId }.distinct().size >= 2
        ) {
            return LinkValidation.Blocked(LinkBlockReason.MAX_BIOLOGICAL_PARENTS)
        }
        return LinkValidation.Allowed
    }

    private fun isReachableUpward(graph: FamilyGraph, fromId: String, targetId: String): Boolean {
        val visited = HashSet<String>()
        val stack = ArrayDeque<String>()
        stack.add(fromId)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            if (!visited.add(current)) continue
            if (current == targetId) return true
            for (link in graph.parentLinksOf(current)) {
                if (link.parentId !in visited) stack.add(link.parentId)
            }
        }
        return false
    }

    fun warnings(graph: FamilyGraph): List<FamilyWarning> {
        val result = mutableListOf<FamilyWarning>()
        val personIds = graph.people.keys.sorted()

        // BORN_AFTER_DEATH
        for (id in personIds) {
            val person = graph.people.getValue(id)
            val birth = person.birth
            val death = person.death
            if (birth != null && death != null) {
                val cmp = birth.compareChronologically(death)
                if (cmp != null && cmp > 0) {
                    result.add(FamilyWarning(WarningKind.BORN_AFTER_DEATH, listOf(id)))
                }
            }
        }

        val links = graph.parentLinks.sortedWith(
            compareBy<ParentLink>({ it.childId }, { it.parentId }, { it.kind.name }),
        )

        // CHILD_BORN_AFTER_PARENT_DEATH
        for (link in links) {
            val child = graph.person(link.childId) ?: continue
            val parent = graph.person(link.parentId) ?: continue
            val childBirth = child.birth ?: continue
            val parentDeath = parent.death ?: continue
            val cmp = childBirth.compareChronologically(parentDeath)
            if (cmp != null && cmp > 0) {
                result.add(
                    FamilyWarning(
                        WarningKind.CHILD_BORN_AFTER_PARENT_DEATH,
                        listOf(link.childId, link.parentId),
                    ),
                )
            }
        }

        // PARENT_TOO_YOUNG
        for (link in links) {
            val child = graph.person(link.childId) ?: continue
            val parent = graph.person(link.parentId) ?: continue
            val parentBirth = parent.birth ?: continue
            val childBirth = child.birth ?: continue
            val parentYear = parentBirth.year ?: continue
            val childYear = childBirth.year ?: continue
            val parentCmp = parentBirth.compareChronologically(childBirth) ?: 0
            if (parentCmp > 0) continue // parent born after child: reported separately
            val yearDiff = childYear - parentYear
            var tooYoung = yearDiff <= 11
            if (!tooYoung && yearDiff == 12 &&
                parentBirth.hasYearMonthDay && childBirth.hasYearMonthDay
            ) {
                val parentDate: LocalDate? = parentBirth.toLocalDateOrNull()
                val childDate: LocalDate? = childBirth.toLocalDateOrNull()
                if (parentDate != null && childDate != null) {
                    tooYoung = childDate.isBefore(parentDate.plusYears(12))
                }
            }
            if (tooYoung) {
                result.add(
                    FamilyWarning(
                        WarningKind.PARENT_TOO_YOUNG,
                        listOf(link.parentId, link.childId),
                    ),
                )
            }
        }

        // PARENT_BORN_AFTER_CHILD
        for (link in links) {
            val child = graph.person(link.childId) ?: continue
            val parent = graph.person(link.parentId) ?: continue
            val parentBirth = parent.birth ?: continue
            val childBirth = child.birth ?: continue
            val cmp = parentBirth.compareChronologically(childBirth)
            if (cmp != null && cmp > 0) {
                result.add(
                    FamilyWarning(
                        WarningKind.PARENT_BORN_AFTER_CHILD,
                        listOf(link.parentId, link.childId),
                    ),
                )
            }
        }

        return result
    }

    fun warningsForPersons(graph: FamilyGraph, personIds: Set<String>): List<FamilyWarning> {
        if (personIds.isEmpty()) return emptyList()
        return warnings(graph).filter { warning ->
            warning.personIds.any { it in personIds }
        }
    }
}

object RelativePlanner {

    fun planAddRelative(
        graph: FamilyGraph,
        baseId: String,
        type: RelativeType,
        newPerson: Person,
        linkKind: LinkKind = LinkKind.BIOLOGICAL,
        unionKind: UnionKind = UnionKind.MARRIED,
    ): AddRelativePlan {
        if (graph.person(baseId) == null) return AddRelativePlan.BaseMissing
        if (graph.person(newPerson.id) != null) {
            return AddRelativePlan.Blocked(LinkBlockReason.DUPLICATE_LINK)
        }

        val peopleToInsert = mutableListOf<Person>()
        val plannedLinks = mutableListOf<ParentLink>()
        val plannedUnions = mutableListOf<Union>()

        fun candidateGraph(): FamilyGraph = FamilyGraph(
            people = graph.people + peopleToInsert.associateBy { it.id },
            parentLinks = graph.parentLinks + plannedLinks,
            unions = graph.unions + plannedUnions,
        )

        fun finish(): AddRelativePlan.Ready {
            val finalGraph = candidateGraph()
            val relevantIds = setOf(newPerson.id, baseId)
            val warnings = FamilyValidator.warningsForPersons(finalGraph, relevantIds)
            return AddRelativePlan.Ready(
                peopleToInsert = peopleToInsert.toList(),
                parentLinks = plannedLinks.toList(),
                unions = plannedUnions.toList(),
                warnings = warnings,
            )
        }

        fun validate(childId: String, parentId: String, kind: LinkKind): AddRelativePlan? {
            return when (val v = FamilyValidator.validateParentLink(candidateGraph(), childId, parentId, kind)) {
                is LinkValidation.Blocked -> AddRelativePlan.Blocked(v.reason)
                LinkValidation.Allowed -> null
            }
        }

        when (type) {
            RelativeType.PARENT -> {
                peopleToInsert.add(newPerson)
                val link = ParentLink(childId = baseId, parentId = newPerson.id, kind = linkKind)
                validate(baseId, newPerson.id, linkKind)?.let { return it }
                plannedLinks.add(link)
                return finish()
            }

            RelativeType.CHILD -> {
                peopleToInsert.add(newPerson)
                val link = ParentLink(childId = newPerson.id, parentId = baseId, kind = linkKind)
                validate(newPerson.id, baseId, linkKind)?.let { return it }
                plannedLinks.add(link)
                return finish()
            }

            RelativeType.SPOUSE -> {
                peopleToInsert.add(newPerson)
                val union = Union(
                    id = UUID.randomUUID().toString(),
                    aId = baseId,
                    bId = newPerson.id,
                    kind = unionKind,
                )
                plannedUnions.add(union)
                return finish()
            }

            RelativeType.SIBLING -> {
                peopleToInsert.add(newPerson)
                val baseLinks = graph.parentLinksOf(baseId).toMutableList()

                if (baseLinks.isEmpty()) {
                    val placeholder = Person(
                        id = UUID.randomUUID().toString(),
                        givenName = "",
                        isPlaceholder = true,
                    )
                    peopleToInsert.add(placeholder)
                    val placeholderLink = ParentLink(
                        childId = baseId,
                        parentId = placeholder.id,
                        kind = LinkKind.BIOLOGICAL,
                    )
                    validate(baseId, placeholder.id, LinkKind.BIOLOGICAL)?.let { return it }
                    plannedLinks.add(placeholderLink)
                    baseLinks.add(placeholderLink)
                }

                val sortedBaseLinks = baseLinks.sortedWith(
                    compareBy<ParentLink>({ it.parentId }, { it.kind.name }),
                )
                var biologicalMirrored = 0
                for (baseLink in sortedBaseLinks) {
                    if (baseLink.kind == LinkKind.BIOLOGICAL) {
                        if (biologicalMirrored >= 2) continue
                    }
                    validate(newPerson.id, baseLink.parentId, baseLink.kind)?.let { return it }
                    plannedLinks.add(
                        ParentLink(
                            childId = newPerson.id,
                            parentId = baseLink.parentId,
                            kind = baseLink.kind,
                        ),
                    )
                    if (baseLink.kind == LinkKind.BIOLOGICAL) biologicalMirrored++
                }
                return finish()
            }
        }
    }
}
