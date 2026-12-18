package com.familytree.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.familytree.app.R
import com.familytree.app.domain.Relation
import com.familytree.app.domain.RelationKind
import com.familytree.app.domain.Sex

/** Resource-backed English (default) label for a relation from the viewer's perspective. */
fun relationLabel(context: Context, relation: Relation?, subjectSex: Sex): String {
    if (relation == null) return context.getString(R.string.relation_not_related)
    return when (relation.kind) {
        RelationKind.SELF -> context.getString(R.string.relation_self)
        RelationKind.ANCESTOR -> when {
            relation.up <= 1 -> sexString(
                context,
                subjectSex,
                R.string.relation_parent,
                R.string.relation_mother,
                R.string.relation_father,
            )
            relation.up == 2 -> sexString(
                context,
                subjectSex,
                R.string.relation_grandparent,
                R.string.relation_grandmother,
                R.string.relation_grandfather,
            )
            else -> greatPrefix(context, relation.up - 2) + sexString(
                context,
                subjectSex,
                R.string.relation_grandparent,
                R.string.relation_grandmother,
                R.string.relation_grandfather,
            )
        }
        RelationKind.DESCENDANT -> when {
            relation.down <= 1 -> sexString(
                context,
                subjectSex,
                R.string.relation_child,
                R.string.relation_daughter,
                R.string.relation_son,
            )
            relation.down == 2 -> sexString(
                context,
                subjectSex,
                R.string.relation_grandchild,
                R.string.relation_granddaughter,
                R.string.relation_grandson,
            )
            else -> greatPrefix(context, relation.down - 2) + sexString(
                context,
                subjectSex,
                R.string.relation_grandchild,
                R.string.relation_granddaughter,
                R.string.relation_grandson,
            )
        }
        RelationKind.SIBLING -> if (relation.half) {
            sexString(
                context,
                subjectSex,
                R.string.relation_half_sibling,
                R.string.relation_half_sister,
                R.string.relation_half_brother,
            )
        } else {
            sexString(
                context,
                subjectSex,
                R.string.relation_sibling,
                R.string.relation_sister,
                R.string.relation_brother,
            )
        }
        RelationKind.NIECE_NEPHEW -> if (relation.down <= 2) {
            sexString(
                context,
                subjectSex,
                R.string.relation_niece_nephew,
                R.string.relation_niece,
                R.string.relation_nephew,
            )
        } else {
            greatPrefix(context, (relation.down - 3).coerceAtLeast(0)) + sexString(
                context,
                subjectSex,
                R.string.relation_grandniece_nephew,
                R.string.relation_grandniece,
                R.string.relation_grandnephew,
            )
        }
        RelationKind.AUNT_UNCLE -> if (relation.up <= 2) {
            sexString(
                context,
                subjectSex,
                R.string.relation_aunt_uncle,
                R.string.relation_aunt,
                R.string.relation_uncle,
            )
        } else {
            greatPrefix(context, relation.up - 2) + sexString(
                context,
                subjectSex,
                R.string.relation_aunt_uncle,
                R.string.relation_aunt,
                R.string.relation_uncle,
            )
        }
        RelationKind.COUSIN -> {
            val degree = (minOf(relation.up, relation.down) - 1).coerceAtLeast(1)
            val ordinal = ordinalText(context, degree)
            val base = context.getString(R.string.relation_cousin, ordinal)
            when (relation.removed) {
                0 -> base
                1 -> context.getString(R.string.relation_cousin_once_removed, base)
                2 -> context.getString(R.string.relation_cousin_twice_removed, base)
                else -> context.resources.getQuantityString(
                    R.plurals.relation_cousin_removed_times,
                    relation.removed,
                    base,
                    relation.removed,
                )
            }
        }
        RelationKind.SPOUSE -> sexString(
            context,
            subjectSex,
            R.string.relation_spouse,
            R.string.relation_wife,
            R.string.relation_husband,
        )
        RelationKind.PARTNER -> context.getString(R.string.relation_partner)
        RelationKind.FORMER_SPOUSE -> sexString(
            context,
            subjectSex,
            R.string.relation_ex_spouse,
            R.string.relation_ex_wife,
            R.string.relation_ex_husband,
        )
        RelationKind.PARENT_IN_LAW -> sexString(
            context,
            subjectSex,
            R.string.relation_parent_in_law,
            R.string.relation_mother_in_law,
            R.string.relation_father_in_law,
        )
        RelationKind.CHILD_IN_LAW -> sexString(
            context,
            subjectSex,
            R.string.relation_child_in_law,
            R.string.relation_daughter_in_law,
            R.string.relation_son_in_law,
        )
        RelationKind.SIBLING_IN_LAW -> sexString(
            context,
            subjectSex,
            R.string.relation_sibling_in_law,
            R.string.relation_sister_in_law,
            R.string.relation_brother_in_law,
        )
        RelationKind.STEP_PARENT -> sexString(
            context,
            subjectSex,
            R.string.relation_step_parent,
            R.string.relation_stepmother,
            R.string.relation_stepfather,
        )
        RelationKind.STEP_CHILD -> sexString(
            context,
            subjectSex,
            R.string.relation_step_child,
            R.string.relation_stepdaughter,
            R.string.relation_stepson,
        )
        RelationKind.RELATED_BY_MARRIAGE -> context.getString(R.string.relation_related_by_marriage)
    }
}

/** Label phrased relative to "you" (the chosen perspective person). */
fun perspectiveRelationLabel(context: Context, relation: Relation?, subjectSex: Sex): String {
    if (relation == null) return context.getString(R.string.relation_perspective_not_related)
    return when (relation.kind) {
        RelationKind.SELF -> context.getString(R.string.relation_you)
        RelationKind.RELATED_BY_MARRIAGE ->
            context.getString(R.string.relation_perspective_related_by_marriage)
        else -> context.getString(
            R.string.relation_perspective_format,
            relationLabel(context, relation, subjectSex),
        )
    }
}

@Composable
fun rememberRelationLabel(relation: Relation?, subjectSex: Sex): String {
    val context = LocalContext.current
    return remember(context, relation, subjectSex) {
        relationLabel(context, relation, subjectSex)
    }
}

@Composable
fun rememberPerspectiveRelationLabel(relation: Relation?, subjectSex: Sex): String {
    val context = LocalContext.current
    return remember(context, relation, subjectSex) {
        perspectiveRelationLabel(context, relation, subjectSex)
    }
}

private fun sexString(
    context: Context,
    sex: Sex,
    neutralRes: Int,
    femaleRes: Int,
    maleRes: Int,
): String = context.getString(
    when (sex) {
        Sex.FEMALE -> femaleRes
        Sex.MALE -> maleRes
        Sex.OTHER, Sex.UNKNOWN -> neutralRes
    },
)

private fun greatPrefix(context: Context, count: Int): String =
    if (count <= 0) "" else context.getString(R.string.relation_great_prefix).repeat(count)

private fun ordinalText(context: Context, number: Int): String {
    val ordinals = context.resources.getStringArray(R.array.relation_ordinals)
    ordinals.getOrNull(number - 1)?.let { return it }
    val mod100 = number % 100
    val suffixRes = when {
        mod100 in 11..13 -> R.string.relation_ordinal_suffix_th
        number % 10 == 1 -> R.string.relation_ordinal_suffix_st
        number % 10 == 2 -> R.string.relation_ordinal_suffix_nd
        number % 10 == 3 -> R.string.relation_ordinal_suffix_rd
        else -> R.string.relation_ordinal_suffix_th
    }
    return context.getString(
        R.string.relation_ordinal_format,
        number,
        context.getString(suffixRes),
    )
}
