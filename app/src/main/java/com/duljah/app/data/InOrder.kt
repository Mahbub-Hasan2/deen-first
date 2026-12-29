// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Does one thing after the other, in the order they were asked for, and to the end, also when the page that asked is long gone. */
class InOrder(private val scope: CoroutineScope) {
    private val turn = Mutex()

    // It takes its place in the line before this returns; the lock keeps to that order.
    fun run(write: suspend () -> Unit) { scope.launch(start = CoroutineStart.UNDISPATCHED) { turn.withLock { write() } } }

    /** What [read] says once everything asked for before is done. */
    suspend fun <T> after(read: suspend () -> T): T = turn.withLock { read() }
}
