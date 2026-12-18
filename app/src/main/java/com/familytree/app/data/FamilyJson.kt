package com.familytree.app.data

import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.LinkKind
import com.familytree.app.domain.ParentLink
import com.familytree.app.domain.PartialDate
import com.familytree.app.domain.Person
import com.familytree.app.domain.Sex
import com.familytree.app.domain.Union
import com.familytree.app.domain.UnionKind
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

sealed interface ImportResult {
    data class Success(val graph: FamilyGraph) : ImportResult
    data class UnsupportedVersion(val version: Int?) : ImportResult
    data class Invalid(val message: String?) : ImportResult
}

object FamilyJson {
    const val SCHEMA_VERSION = 1

    private class JsonParseException(message: String) : Exception(message)

    fun encode(graph: FamilyGraph): String {
        val normalized = graph.normalized()
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)

        val people = JSONArray()
        for (person in normalized.people.values) {
            people.put(encodePerson(person))
        }
        root.put("people", people)

        val parentLinks = JSONArray()
        for (link in normalized.parentLinks) {
            parentLinks.put(encodeParentLink(link))
        }
        root.put("parentLinks", parentLinks)

        val unions = JSONArray()
        for (union in normalized.unions) {
            unions.put(encodeUnion(union))
        }
        root.put("unions", unions)

        return root.toString()
    }

    fun decode(json: String): ImportResult {
        return try {
            val root = try {
                JSONObject(json)
            } catch (e: JSONException) {
                return ImportResult.Invalid(e.message)
            }

            if (!root.has("schemaVersion") || root.isNull("schemaVersion")) {
                return ImportResult.UnsupportedVersion(null)
            }
            val rawVersion = root.opt("schemaVersion")
            val version = (rawVersion as? Int) ?: return ImportResult.Invalid("Invalid schemaVersion")
            if (version != SCHEMA_VERSION) {
                return ImportResult.UnsupportedVersion(version)
            }

            val peopleArray = root.optJSONArray("people")
                ?: return ImportResult.Invalid("Missing people array")
            val parentLinksArray = root.optJSONArray("parentLinks")
                ?: return ImportResult.Invalid("Missing parentLinks array")
            val unionsArray = root.optJSONArray("unions")
                ?: return ImportResult.Invalid("Missing unions array")

            val people = LinkedHashMap<String, Person>()
            for (i in 0 until peopleArray.length()) {
                val obj = peopleArray.optJSONObject(i)
                    ?: throw JsonParseException("Invalid person at index $i")
                val person = decodePerson(obj)
                if (people.containsKey(person.id)) {
                    throw JsonParseException("Duplicate person id: ${person.id}")
                }
                people[person.id] = person
            }

            val parentLinks = ArrayList<ParentLink>()
            val seenLinks = HashSet<Pair<String, String>>()
            for (i in 0 until parentLinksArray.length()) {
                val obj = parentLinksArray.optJSONObject(i)
                    ?: throw JsonParseException("Invalid parent link at index $i")
                val childId = requireString(obj, "childId", "parentLink[$i]")
                val parentId = requireString(obj, "parentId", "parentLink[$i]")
                if (childId !in people) {
                    throw JsonParseException("Parent link references missing child: $childId")
                }
                if (parentId !in people) {
                    throw JsonParseException("Parent link references missing parent: $parentId")
                }
                if (!seenLinks.add(childId to parentId)) {
                    throw JsonParseException("Duplicate parent link: $childId -> $parentId")
                }
                val kind = decodeEnum<LinkKind>(obj, "kind", "parentLink[$i].kind", LinkKind.BIOLOGICAL)
                parentLinks.add(ParentLink(childId = childId, parentId = parentId, kind = kind))
            }

            val unions = ArrayList<Union>()
            val seenUnions = HashSet<String>()
            for (i in 0 until unionsArray.length()) {
                val obj = unionsArray.optJSONObject(i)
                    ?: throw JsonParseException("Invalid union at index $i")
                val id = requireString(obj, "id", "union[$i]")
                val aId = requireString(obj, "aId", "union[$i]")
                val bId = requireString(obj, "bId", "union[$i]")
                if (aId !in people) {
                    throw JsonParseException("Union references missing person: $aId")
                }
                if (bId !in people) {
                    throw JsonParseException("Union references missing person: $bId")
                }
                if (!seenUnions.add(id)) {
                    throw JsonParseException("Duplicate union id: $id")
                }
                val kind = decodeEnum<UnionKind>(obj, "kind", "union[$i].kind", UnionKind.MARRIED)
                val start = decodePartialDate(obj, "start")
                val end = decodePartialDate(obj, "end")
                if (start != null && !start.isValid()) {
                    throw JsonParseException("Invalid union start date: $id")
                }
                if (end != null && !end.isValid()) {
                    throw JsonParseException("Invalid union end date: $id")
                }
                unions.add(
                    Union(
                        id = id,
                        aId = aId,
                        bId = bId,
                        kind = kind,
                        start = start,
                        end = end,
                    ),
                )
            }

            ImportResult.Success(
                FamilyGraph.from(
                    people = people.values,
                    parentLinks = parentLinks,
                    unions = unions,
                ).normalized(),
            )
        } catch (e: JsonParseException) {
            ImportResult.Invalid(e.message)
        } catch (e: JSONException) {
            ImportResult.Invalid(e.message)
        } catch (e: IllegalArgumentException) {
            ImportResult.Invalid(e.message)
        }
    }

    private fun encodePerson(person: Person): JSONObject = JSONObject().apply {
        put("id", person.id)
        put("givenName", person.givenName)
        put("familyName", person.familyName ?: JSONObject.NULL)
        put("nickname", person.nickname ?: JSONObject.NULL)
        put("sex", person.sex.name)
        put("birth", person.birth?.let(::encodePartialDate) ?: JSONObject.NULL)
        put("death", person.death?.let(::encodePartialDate) ?: JSONObject.NULL)
        put("isLiving", person.isLiving)
        put("photoPath", person.photoPath ?: JSONObject.NULL)
        put("bio", person.bio)
        put("restingPlace", person.restingPlace ?: JSONObject.NULL)
        put("isPlaceholder", person.isPlaceholder)
    }

    private fun encodePartialDate(date: PartialDate): JSONObject = JSONObject().apply {
        put("year", date.year ?: JSONObject.NULL)
        put("month", date.month ?: JSONObject.NULL)
        put("day", date.day ?: JSONObject.NULL)
        put("approx", date.approx)
    }

    private fun encodeParentLink(link: ParentLink): JSONObject = JSONObject().apply {
        put("childId", link.childId)
        put("parentId", link.parentId)
        put("kind", link.kind.name)
    }

    private fun encodeUnion(union: Union): JSONObject = JSONObject().apply {
        put("id", union.id)
        put("aId", union.aId)
        put("bId", union.bId)
        put("kind", union.kind.name)
        put("start", union.start?.let(::encodePartialDate) ?: JSONObject.NULL)
        put("end", union.end?.let(::encodePartialDate) ?: JSONObject.NULL)
    }

    private fun decodePerson(obj: JSONObject): Person {
        val id = requireString(obj, "id", "person")
        val givenName = nullableString(obj, "givenName") ?: ""
        val familyName = nullableString(obj, "familyName")
        val nickname = nullableString(obj, "nickname")
        val sex = decodeEnum<Sex>(obj, "sex", "person[$id].sex", Sex.UNKNOWN)
        val birth = decodePartialDate(obj, "birth")
        val death = decodePartialDate(obj, "death")
        if (birth != null && !birth.isValid()) {
            throw JsonParseException("Invalid birth date for person: $id")
        }
        if (death != null && !death.isValid()) {
            throw JsonParseException("Invalid death date for person: $id")
        }
        val isLiving = decodeBoolean(obj, "isLiving", default = true)
        val photoPath = nullableString(obj, "photoPath")
        val bio = nullableString(obj, "bio") ?: ""
        val restingPlace = nullableString(obj, "restingPlace")
        val isPlaceholder = decodeBoolean(obj, "isPlaceholder", default = false)
        return Person(
            id = id,
            givenName = givenName,
            familyName = familyName,
            nickname = nickname,
            sex = sex,
            birth = birth,
            death = death,
            isLiving = isLiving,
            photoPath = photoPath,
            bio = bio,
            restingPlace = restingPlace,
            isPlaceholder = isPlaceholder,
        )
    }

    private fun decodePartialDate(obj: JSONObject, key: String): PartialDate? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val dateObj = obj.optJSONObject(key)
            ?: throw JsonParseException("Invalid $key date")
        val year = nullableInt(dateObj, "year", "$key.year")
        val month = nullableInt(dateObj, "month", "$key.month")
        val day = nullableInt(dateObj, "day", "$key.day")
        val approx = decodeBoolean(dateObj, "approx", default = false)
        return PartialDate(year = year, month = month, day = day, approx = approx)
    }

    private fun nullableInt(obj: JSONObject, key: String, label: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        if (raw !is Number) throw JsonParseException("Invalid $label")
        val asDouble = raw.toDouble()
        val asInt = raw.toInt()
        if (asDouble != asInt.toDouble()) throw JsonParseException("Invalid $label")
        return asInt
    }

    private fun requireString(obj: JSONObject, key: String, label: String): String {
        if (!obj.has(key) || obj.isNull(key)) throw JsonParseException("Missing $label.$key")
        val raw = obj.opt(key)
        if (raw !is String || raw.isBlank()) throw JsonParseException("Invalid $label.$key")
        return raw
    }

    private fun nullableString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        if (raw !is String) throw JsonParseException("Invalid $key")
        return raw
    }

    private fun decodeBoolean(obj: JSONObject, key: String, default: Boolean): Boolean {
        if (!obj.has(key) || obj.isNull(key)) return default
        val raw = obj.opt(key)
        if (raw !is Boolean) throw JsonParseException("Invalid $key")
        return raw
    }

    private inline fun <reified T : Enum<T>> decodeEnum(
        obj: JSONObject,
        key: String,
        label: String,
        default: T,
    ): T {
        if (!obj.has(key) || obj.isNull(key)) return default
        val raw = obj.opt(key)
        if (raw !is String) throw JsonParseException("Invalid $label")
        return enumValues<T>().firstOrNull { it.name == raw }
            ?: throw JsonParseException("Invalid $label: $raw")
    }
}
