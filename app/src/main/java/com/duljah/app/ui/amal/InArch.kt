// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.amal

import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind

/** What stands in the arch of beads. */
internal sealed interface InArch {
    /** This one is counted there. */
    data class Counter(val amal: AmalEntity) : InArch
    data object AllDone : InArch
    /** Nothing to count, but so many are open in the list. */
    data class Left(val open: Int) : InArch
    /** Every Amal is paused. */
    data object Resting : InArch
    /** There is no Amal yet. */
    data object None : InArch
}

/** The first counter that is not finished and not paused. */
internal fun firstOpen(amal: List<AmalEntity>, paused: Set<Long>, counts: Map<Long, Int>): Long? =
    amal.firstOrNull { it.kind == AmalKind.COUNTER && it.id !in paused && it.isOpen(counts) }?.id

/**
 * Only the [picked] counter is ever counted. When it is gone or paused no other takes its place by itself,
 * so that a finger that goes on touching never counts for another Amal.
 */
internal fun inArch(amal: List<AmalEntity>, paused: Set<Long>, counts: Map<Long, Int>, picked: Long?): InArch {
    if (amal.isEmpty()) return InArch.None
    val asked = amal.filter { it.id !in paused }
    asked.find { it.id == picked && it.kind == AmalKind.COUNTER }?.let { return InArch.Counter(it) }
    if (asked.isEmpty()) return InArch.Resting
    val open = asked.count { it.isOpen(counts) }
    return if (open == 0) InArch.AllDone else InArch.Left(open)
}

/** What is picked when the page is opened: the [last] chosen counter of today, unless all is done, otherwise the first open one. */
internal fun pickAtOpening(amal: List<AmalEntity>, paused: Set<Long>, counts: Map<Long, Int>, last: Long?): Long? {
    val asked = amal.filter { it.id !in paused }
    return if (asked.none { it.isOpen(counts) }) null
    else asked.find { it.id == last && it.kind == AmalKind.COUNTER }?.id ?: firstOpen(amal, paused, counts)
}

internal fun AmalEntity.isOpen(counts: Map<Long, Int>) = (counts[id] ?: 0) < dailyTarget
