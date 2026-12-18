package com.familytree.app.ui

import android.content.Context
import com.familytree.app.domain.Relation
import com.familytree.app.domain.RelationKind
import com.familytree.app.domain.Sex
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RelationStringsTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
    }

    private fun cousin(up: Int, down: Int, removed: Int = kotlin.math.abs(up - down)) =
        Relation(kind = RelationKind.COUSIN, up = up, down = down, removed = removed)

    @Test
    fun firstCousin() {
        assertEquals("1st cousin", relationLabel(context, cousin(2, 2), Sex.UNKNOWN))
    }

    @Test
    fun secondCousin() {
        assertEquals("2nd cousin", relationLabel(context, cousin(3, 3), Sex.UNKNOWN))
    }

    @Test
    fun firstCousinOnceRemoved() {
        assertEquals("1st cousin once removed", relationLabel(context, cousin(2, 3), Sex.UNKNOWN))
    }

    @Test
    fun greatUncleAndAunt() {
        val rel = Relation(kind = RelationKind.AUNT_UNCLE, up = 3, down = 1)
        assertEquals("great-uncle", relationLabel(context, rel, Sex.MALE))
        assertEquals("great-aunt", relationLabel(context, rel, Sex.FEMALE))
        assertEquals("great-aunt/uncle", relationLabel(context, rel, Sex.UNKNOWN))
    }

    @Test
    fun halfSibling() {
        val rel = Relation(kind = RelationKind.SIBLING, up = 1, down = 1, half = true)
        assertEquals("half-sibling", relationLabel(context, rel, Sex.UNKNOWN))
        assertEquals("half-sister", relationLabel(context, rel, Sex.FEMALE))
    }

    @Test
    fun ancestorsAndDescendants() {
        assertEquals(
            "great-grandfather",
            relationLabel(context, Relation(kind = RelationKind.ANCESTOR, up = 3), Sex.MALE),
        )
        assertEquals(
            "great-great-grandchild",
            relationLabel(context, Relation(kind = RelationKind.DESCENDANT, down = 4), Sex.UNKNOWN),
        )
    }

    @Test
    fun perspectiveLabels() {
        assertEquals(
            "You",
            perspectiveRelationLabel(context, Relation(kind = RelationKind.SELF), Sex.FEMALE),
        )
        assertEquals(
            "Your granddaughter",
            perspectiveRelationLabel(
                context,
                Relation(kind = RelationKind.DESCENDANT, down = 2),
                Sex.FEMALE,
            ),
        )
    }

    @Test
    fun highCousinOrdinalsUseCorrectSuffix() {
        assertEquals(
            "21st cousin",
            relationLabel(context, Relation(RelationKind.COUSIN, up = 22, down = 22), Sex.UNKNOWN),
        )
        assertEquals(
            "22nd cousin",
            relationLabel(context, Relation(RelationKind.COUSIN, up = 23, down = 23), Sex.UNKNOWN),
        )
        assertEquals(
            "23rd cousin",
            relationLabel(context, Relation(RelationKind.COUSIN, up = 24, down = 24), Sex.UNKNOWN),
        )
        assertEquals(
            "11th cousin",
            relationLabel(context, Relation(RelationKind.COUSIN, up = 12, down = 12), Sex.UNKNOWN),
        )
    }

    @Test
    fun relatedByMarriage() {
        assertEquals(
            "Related by marriage",
            perspectiveRelationLabel(
                context,
                Relation(kind = RelationKind.RELATED_BY_MARRIAGE, viaUnion = true),
                Sex.UNKNOWN,
            ),
        )
    }
}
