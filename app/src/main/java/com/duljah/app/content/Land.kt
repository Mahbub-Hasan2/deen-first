// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.content

import android.content.Context
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Outlines of the land (Natural Earth, public domain), made by content/map/build_coast.py. Longitude and latitude by turns. */
class Land(val rings: List<DoubleArray>) {
    /** Whether a place lies on land, by counting how often a line to the north crosses an outline. */
    fun has(latitude: Double, longitude: Double): Boolean {
        var inside = false
        for (ring in rings) for (i in ring.indices step 2) {
            val j = (i + 2) % ring.size
            val (x1, y1) = ring[i] to ring[i + 1]
            val (x2, y2) = ring[j] to ring[j + 1]
            if ((x1 > longitude) != (x2 > longitude) && latitude < (y2 - y1) * (longitude - x1) / (x2 - x1) + y1) inside = !inside
        }
        return inside
    }

    companion object {
        const val ASSET = "map/land.bin"

        suspend fun load(context: Context): Land = withContext(Dispatchers.IO) { context.assets.open(ASSET).use(::read) }

        fun read(stream: InputStream): Land {
            val data = DataInputStream(stream.buffered())
            val rings = mutableListOf<DoubleArray>()
            while (true) {
                val points = try { data.readUnsignedShort() } catch (_: EOFException) { break }
                rings += DoubleArray(points * 2) { data.readShort() / 100.0 }
            }
            return Land(rings)
        }
    }
}
