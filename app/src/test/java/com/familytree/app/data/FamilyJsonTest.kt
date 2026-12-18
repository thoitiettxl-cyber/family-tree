package com.familytree.app.data

import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.LinkKind
import com.familytree.app.domain.ParentLink
import com.familytree.app.domain.PartialDate
import com.familytree.app.domain.Person
import com.familytree.app.domain.Sex
import com.familytree.app.domain.Union
import com.familytree.app.domain.UnionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyJsonTest {

    private fun sampleGraph(): FamilyGraph = FamilyGraph(
        people = listOf(
            Person(
                id = "p2",
                givenName = "Ada",
                familyName = "Lovelace",
                nickname = "Countess",
                sex = Sex.FEMALE,
                birth = PartialDate(year = 1815, month = 12, day = 10, approx = false),
                death = PartialDate(year = 1852, approx = true),
                isLiving = false,
                photoPath = "/data/photos/ada.webp",
                bio = "Mathematician",
                restingPlace = "Hucknall",
                isPlaceholder = false,
            ),
            Person(
                id = "p1",
                givenName = "",
                sex = Sex.UNKNOWN,
                isLiving = true,
                isPlaceholder = true,
            ),
        ).associateBy { it.id },
        parentLinks = listOf(
            ParentLink(childId = "p2", parentId = "p1", kind = LinkKind.ADOPTIVE),
            ParentLink(childId = "p2", parentId = "p0", kind = LinkKind.BIOLOGICAL),
        ),
        unions = listOf(
            Union(
                id = "u2",
                aId = "p0",
                bId = "p1",
                kind = UnionKind.PARTNER,
                start = PartialDate(year = 1800, month = 5),
                end = PartialDate(day = 4, approx = true),
            ),
        ),
    ).let { graph ->
        graph.copy(
            people = graph.people + mapOf(
                "p0" to Person(
                    id = "p0",
                    givenName = "Byron",
                    sex = Sex.MALE,
                    birth = PartialDate(year = 1788),
                    isLiving = false,
                ),
            ),
        )
    }

    @Test
    fun roundTripNormalizedGraph() {
        val original = sampleGraph()
        val encoded = FamilyJson.encode(original)
        val result = FamilyJson.decode(encoded)
        assertTrue("Expected Success but was $result", result is ImportResult.Success)
        val decoded = (result as ImportResult.Success).graph
        assertEquals(original.normalized(), decoded)
        assertEquals(encoded, FamilyJson.encode(decoded))
    }

    @Test
    fun encodeIsDeterministicForUnnormalizedGraph() {
        val graph = sampleGraph()
        val reversed = graph.copy(
            people = graph.people.entries.reversed().associate { it.key to it.value },
            parentLinks = graph.parentLinks.reversed(),
            unions = graph.unions.reversed(),
        )
        assertEquals(FamilyJson.encode(graph), FamilyJson.encode(reversed))
    }

    @Test
    fun unsupportedSchemaVersion() {
        val result = FamilyJson.decode("""{"schemaVersion":2,"people":[],"parentLinks":[],"unions":[]}""")
        assertEquals(ImportResult.UnsupportedVersion(2), result)
    }

    @Test
    fun missingSchemaVersion() {
        val result = FamilyJson.decode("""{"people":[],"parentLinks":[],"unions":[]}""")
        assertEquals(ImportResult.UnsupportedVersion(null), result)
    }

    @Test
    fun invalidJson() {
        val result = FamilyJson.decode("{not valid json")
        assertTrue("Expected Invalid but was $result", result is ImportResult.Invalid)
    }

    @Test
    fun invalidEnumAndDateAreRejected() {
        val badSex = """
            {"schemaVersion":1,"people":[{"id":"a","givenName":"A","sex":"ROBOT"}],"parentLinks":[],"unions":[]}
        """.trimIndent()
        assertTrue(FamilyJson.decode(badSex) is ImportResult.Invalid)

        val badDate = """
            {"schemaVersion":1,"people":[{"id":"a","givenName":"A","sex":"MALE","birth":{"year":2020,"month":2,"day":30,"approx":false}}],"parentLinks":[],"unions":[]}
        """.trimIndent()
        assertTrue(FamilyJson.decode(badDate) is ImportResult.Invalid)
    }

    @Test
    fun invalidUnionDateIsRejected() {
        val json = """
            {"schemaVersion":1,"people":[{"id":"a","givenName":"A","sex":"MALE"},{"id":"b","givenName":"B","sex":"FEMALE"}],"parentLinks":[],"unions":[{"id":"u","aId":"a","bId":"b","kind":"MARRIED","start":{"year":2020,"month":13,"day":1,"approx":false},"end":null}]}
        """.trimIndent()
        assertTrue(FamilyJson.decode(json) is ImportResult.Invalid)
    }

    @Test
    fun missingReferencedPersonIsRejected() {
        val json = """
            {"schemaVersion":1,"people":[{"id":"a","givenName":"A","sex":"MALE"}],"parentLinks":[{"childId":"a","parentId":"missing","kind":"BIOLOGICAL"}],"unions":[]}
        """.trimIndent()
        assertTrue(FamilyJson.decode(json) is ImportResult.Invalid)
    }
}
