package com.familytree.app.data

import androidx.room.withTransaction
import com.familytree.app.domain.AddRelativePlan
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.FamilyWarning
import com.familytree.app.domain.LinkBlockReason
import com.familytree.app.domain.LinkKind
import com.familytree.app.domain.ParentLink
import com.familytree.app.domain.Person
import com.familytree.app.domain.RelativePlanner
import com.familytree.app.domain.RelativeType
import com.familytree.app.domain.Union
import com.familytree.app.domain.UnionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DeletedSnapshot(
    val person: Person,
    val parentLinks: List<ParentLink>,
    val unions: List<Union>,
)

sealed interface AddRelativeOutcome {
    data class Success(
        val person: Person,
        val warnings: List<FamilyWarning>,
    ) : AddRelativeOutcome

    data class Blocked(val reason: LinkBlockReason) : AddRelativeOutcome

    data object BaseMissing : AddRelativeOutcome
}

class FamilyRepository(private val db: AppDatabase) {
    private val mutex = Mutex()
    private var versionCounter = 0L

    private val _graph = MutableStateFlow(FamilyGraph())
    val graph: StateFlow<FamilyGraph> = _graph.asStateFlow()

    private val _graphVersion = MutableStateFlow(0L)
    val graphVersion: StateFlow<Long> = _graphVersion.asStateFlow()

    private suspend fun loadGraph(): FamilyGraph {
        val people = db.personDao().getAll().map { it.toDomain() }
        val parentLinks = db.parentLinkDao().getAll().map { it.toDomain() }
        val unions = db.unionDao().getAll().map { it.toDomain() }
        return FamilyGraph.from(people, parentLinks, unions).normalized()
    }

    private fun publish(graph: FamilyGraph) {
        _graph.value = graph.normalized()
        versionCounter += 1
        _graphVersion.value = versionCounter
    }

    suspend fun refresh() {
        mutex.withLock {
            publish(loadGraph())
        }
    }

    suspend fun insertPerson(person: Person) {
        mutex.withLock {
            db.personDao().upsert(person.toEntity())
            publish(loadGraph())
        }
    }

    suspend fun updatePerson(person: Person) {
        mutex.withLock {
            db.personDao().upsert(person.toEntity())
            publish(loadGraph())
        }
    }

    suspend fun deletePerson(id: String): DeletedSnapshot {
        return mutex.withLock {
            val current = loadGraph()
            val person = current.person(id)
                ?: throw IllegalArgumentException("Unknown person id: $id")
            val snapshot = DeletedSnapshot(
                person = person,
                parentLinks = current.parentLinks.filter { it.childId == id || it.parentId == id },
                unions = current.unions.filter { it.aId == id || it.bId == id },
            )
            db.withTransaction {
                db.personDao().delete(id)
            }
            publish(loadGraph())
            snapshot
        }
    }

    suspend fun restore(snapshot: DeletedSnapshot) {
        mutex.withLock {
            db.withTransaction {
                db.personDao().upsert(snapshot.person.toEntity())
                if (snapshot.parentLinks.isNotEmpty()) {
                    db.parentLinkDao().upsertAll(snapshot.parentLinks.map { it.toEntity() })
                }
                if (snapshot.unions.isNotEmpty()) {
                    db.unionDao().upsertAll(snapshot.unions.map { it.toEntity() })
                }
            }
            publish(loadGraph())
        }
    }

    suspend fun addRelative(
        baseId: String,
        type: RelativeType,
        newPerson: Person,
        linkKind: LinkKind = LinkKind.BIOLOGICAL,
        unionKind: UnionKind = UnionKind.MARRIED,
    ): AddRelativeOutcome {
        return mutex.withLock {
            val current = loadGraph()
            val plan = RelativePlanner.planAddRelative(
                graph = current,
                baseId = baseId,
                type = type,
                newPerson = newPerson,
                linkKind = linkKind,
                unionKind = unionKind,
            )
            when (plan) {
                AddRelativePlan.BaseMissing -> AddRelativeOutcome.BaseMissing
                is AddRelativePlan.Blocked -> AddRelativeOutcome.Blocked(plan.reason)
                is AddRelativePlan.Ready -> {
                    db.withTransaction {
                        if (plan.peopleToInsert.isNotEmpty()) {
                            db.personDao().upsertAll(plan.peopleToInsert.map { it.toEntity() })
                        }
                        if (plan.parentLinks.isNotEmpty()) {
                            db.parentLinkDao().upsertAll(plan.parentLinks.map { it.toEntity() })
                        }
                        if (plan.unions.isNotEmpty()) {
                            db.unionDao().upsertAll(plan.unions.map { it.toEntity() })
                        }
                    }
                    publish(loadGraph())
                    AddRelativeOutcome.Success(person = newPerson, warnings = plan.warnings)
                }
            }
        }
    }

    suspend fun replaceAll(graph: FamilyGraph) {
        val normalized = graph.normalized()
        mutex.withLock {
            db.withTransaction {
                db.parentLinkDao().clear()
                db.unionDao().clear()
                db.personDao().clear()
                if (normalized.people.isNotEmpty()) {
                    db.personDao().upsertAll(normalized.people.values.map { it.toEntity() })
                }
                if (normalized.parentLinks.isNotEmpty()) {
                    db.parentLinkDao().upsertAll(normalized.parentLinks.map { it.toEntity() })
                }
                if (normalized.unions.isNotEmpty()) {
                    db.unionDao().upsertAll(normalized.unions.map { it.toEntity() })
                }
            }
            publish(loadGraph())
        }
    }
}
