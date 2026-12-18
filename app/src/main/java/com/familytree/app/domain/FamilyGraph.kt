package com.familytree.app.domain

/**
 * In-memory snapshot of the family graph. Derived adjacency maps are rebuilt on every
 * construction; equality only compares the three primary collections.
 */
data class FamilyGraph(
    val people: Map<String, Person> = emptyMap(),
    val parentLinks: List<ParentLink> = emptyList(),
    val unions: List<Union> = emptyList(),
) {
    private val parentsByChild: Map<String, List<ParentLink>> = parentLinks.groupBy { it.childId }
    private val childrenByParent: Map<String, List<ParentLink>> = parentLinks.groupBy { it.parentId }
    private val unionsByPerson: Map<String, List<Union>> = buildMap<String, MutableList<Union>> {
        for (u in unions) {
            getOrPut(u.aId) { mutableListOf() }.add(u)
            if (u.bId != u.aId) getOrPut(u.bId) { mutableListOf() }.add(u)
        }
    }

    fun person(id: String): Person? = people[id]

    fun parentLinksOf(childId: String): List<ParentLink> = parentsByChild[childId].orEmpty()

    fun childLinksOf(parentId: String): List<ParentLink> = childrenByParent[parentId].orEmpty()

    fun parentsOf(childId: String): List<Person> =
        parentLinksOf(childId).mapNotNull { people[it.parentId] }

    fun childrenOf(parentId: String): List<Person> =
        childLinksOf(parentId).mapNotNull { people[it.childId] }

    fun unionsOf(personId: String): List<Union> = unionsByPerson[personId].orEmpty()

    fun partnerIds(personId: String): List<String> =
        unionsOf(personId).map { if (it.aId == personId) it.bId else it.aId }

    fun biologicalParentsOf(childId: String): List<ParentLink> =
        parentLinksOf(childId).filter { it.kind == LinkKind.BIOLOGICAL }

    fun bloodParentsOf(childId: String): List<ParentLink> =
        parentLinksOf(childId).filter { it.kind == LinkKind.BIOLOGICAL || it.kind == LinkKind.ADOPTIVE }

    fun normalized(): FamilyGraph = copy(
        people = people.toSortedMap(),
        parentLinks = parentLinks.sortedWith(
            compareBy<ParentLink>({ it.childId }, { it.parentId }, { it.kind.name }),
        ),
        unions = unions.sortedWith(compareBy<Union>({ it.id }, { it.aId }, { it.bId })),
    )

    companion object {
        fun from(
            people: Collection<Person>,
            parentLinks: Collection<ParentLink> = emptyList(),
            unions: Collection<Union> = emptyList(),
        ): FamilyGraph = FamilyGraph(
            people = people.associateBy { it.id },
            parentLinks = parentLinks.toList(),
            unions = unions.toList(),
        )
    }
}
