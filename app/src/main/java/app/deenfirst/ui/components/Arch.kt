// SPDX-License-Identifier: GPL-3.0-or-later
// What the tops of Today and of the Quran have in common.
package app.deenfirst.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path

/** The rounded beginning of the sheet of a page that lies over its sky or its green, in dp. */
internal const val SHEET_CORNER = 26f

/** The sheet at the lower end of a ground of [size], [corner] high. */
internal fun sheetPath(size: Size, corner: Float) = Path().apply {
    addRoundRect(RoundRect(0f, size.height - corner, size.width, size.height + 1f, topLeftCornerRadius = CornerRadius(corner), topRightCornerRadius = CornerRadius(corner)))
}
