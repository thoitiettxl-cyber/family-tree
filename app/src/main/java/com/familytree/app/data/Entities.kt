package com.familytree.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.familytree.app.domain.LinkKind
import com.familytree.app.domain.ParentLink
import com.familytree.app.domain.PartialDate
import com.familytree.app.domain.Person
import com.familytree.app.domain.Sex
import com.familytree.app.domain.Union
import com.familytree.app.domain.UnionKind

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey val id: String,
    val givenName: String,
    val familyName: String?,
    val nickname: String?,
    val sex: Sex,
    val birthYear: Int?,
    val birthMonth: Int?,
    val birthDay: Int?,
    val birthApprox: Boolean,
    val deathYear: Int?,
    val deathMonth: Int?,
    val deathDay: Int?,
    val deathApprox: Boolean,
    val isLiving: Boolean,
    val photoPath: String?,
    val bio: String,
    val restingPlace: String?,
    val isPlaceholder: Boolean,
)

@Entity(
    tableName = "parent_links",
    primaryKeys = ["childId", "parentId"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["childId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("childId"), Index("parentId")],
)
data class ParentLinkEntity(
    val childId: String,
    val parentId: String,
    val kind: LinkKind,
)

@Entity(
    tableName = "unions",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["aId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["bId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("aId"), Index("bId")],
)
data class UnionEntity(
    @PrimaryKey val id: String,
    val aId: String,
    val bId: String,
    val kind: UnionKind,
    val startYear: Int?,
    val startMonth: Int?,
    val startDay: Int?,
    val startApprox: Boolean,
    val endYear: Int?,
    val endMonth: Int?,
    val endDay: Int?,
    val endApprox: Boolean,
)

class Converters {
    @TypeConverter
    fun fromSex(value: Sex): String = value.name

    @TypeConverter
    fun toSex(value: String): Sex = Sex.entries.firstOrNull { it.name == value } ?: Sex.UNKNOWN

    @TypeConverter
    fun fromLinkKind(value: LinkKind): String = value.name

    @TypeConverter
    fun toLinkKind(value: String): LinkKind =
        LinkKind.entries.firstOrNull { it.name == value } ?: LinkKind.BIOLOGICAL

    @TypeConverter
    fun fromUnionKind(value: UnionKind): String = value.name

    @TypeConverter
    fun toUnionKind(value: String): UnionKind =
        UnionKind.entries.firstOrNull { it.name == value } ?: UnionKind.MARRIED
}

private fun partialDateOrNull(
    year: Int?,
    month: Int?,
    day: Int?,
    approx: Boolean,
): PartialDate? =
    if (year == null && month == null && day == null && !approx) null
    else PartialDate(year = year, month = month, day = day, approx = approx)

fun PersonEntity.toDomain(): Person = Person(
    id = id,
    givenName = givenName,
    familyName = familyName,
    nickname = nickname,
    sex = sex,
    birth = partialDateOrNull(birthYear, birthMonth, birthDay, birthApprox),
    death = partialDateOrNull(deathYear, deathMonth, deathDay, deathApprox),
    isLiving = isLiving,
    photoPath = photoPath,
    bio = bio,
    restingPlace = restingPlace,
    isPlaceholder = isPlaceholder,
)

fun Person.toEntity(): PersonEntity = PersonEntity(
    id = id,
    givenName = givenName,
    familyName = familyName,
    nickname = nickname,
    sex = sex,
    birthYear = birth?.year,
    birthMonth = birth?.month,
    birthDay = birth?.day,
    birthApprox = birth?.approx ?: false,
    deathYear = death?.year,
    deathMonth = death?.month,
    deathDay = death?.day,
    deathApprox = death?.approx ?: false,
    isLiving = isLiving,
    photoPath = photoPath,
    bio = bio,
    restingPlace = restingPlace,
    isPlaceholder = isPlaceholder,
)

fun ParentLinkEntity.toDomain(): ParentLink = ParentLink(
    childId = childId,
    parentId = parentId,
    kind = kind,
)

fun ParentLink.toEntity(): ParentLinkEntity = ParentLinkEntity(
    childId = childId,
    parentId = parentId,
    kind = kind,
)

fun UnionEntity.toDomain(): Union = Union(
    id = id,
    aId = aId,
    bId = bId,
    kind = kind,
    start = partialDateOrNull(startYear, startMonth, startDay, startApprox),
    end = partialDateOrNull(endYear, endMonth, endDay, endApprox),
)

fun Union.toEntity(): UnionEntity = UnionEntity(
    id = id,
    aId = aId,
    bId = bId,
    kind = kind,
    startYear = start?.year,
    startMonth = start?.month,
    startDay = start?.day,
    startApprox = start?.approx ?: false,
    endYear = end?.year,
    endMonth = end?.month,
    endDay = end?.day,
    endApprox = end?.approx ?: false,
)
