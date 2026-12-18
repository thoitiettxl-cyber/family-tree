package com.familytree.app.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY id ASC")
    suspend fun getAll(): List<PersonEntity>

    @Upsert
    suspend fun upsert(person: PersonEntity)

    @Upsert
    suspend fun upsertAll(people: List<PersonEntity>)

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM people")
    suspend fun clear()
}

@Dao
interface ParentLinkDao {
    @Query("SELECT * FROM parent_links ORDER BY childId ASC, parentId ASC")
    suspend fun getAll(): List<ParentLinkEntity>

    @Upsert
    suspend fun upsert(link: ParentLinkEntity)

    @Upsert
    suspend fun upsertAll(links: List<ParentLinkEntity>)

    @Query("DELETE FROM parent_links WHERE childId = :childId AND parentId = :parentId")
    suspend fun delete(childId: String, parentId: String)

    @Query("DELETE FROM parent_links")
    suspend fun clear()
}

@Dao
interface UnionDao {
    @Query("SELECT * FROM unions ORDER BY id ASC")
    suspend fun getAll(): List<UnionEntity>

    @Upsert
    suspend fun upsert(union: UnionEntity)

    @Upsert
    suspend fun upsertAll(unions: List<UnionEntity>)

    @Query("DELETE FROM unions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM unions")
    suspend fun clear()
}
