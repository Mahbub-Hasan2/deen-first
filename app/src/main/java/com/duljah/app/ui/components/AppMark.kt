// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.duljah.app.R

/**
 * The app's own icon, as the phone shows it: a D whose first stroke is lit. The name always stands beside it, so it is not read aloud.
 * It says which app this is. The door says how far today's list is; the two never replace each other.
 */
@Composable
fun AppMark(size: Dp, modifier: Modifier = Modifier, corner: Dp = size * 0.22f, ground: Color? = null) {
    // An adaptive icon is drawn on 108 units, of which a phone shows the middle 72.
    val whole = size * 1.5f
    Box(modifier.size(size).clip(RoundedCornerShape(corner)).background(ground ?: Color.Transparent), Alignment.Center) {
        if (ground == null) Image(painterResource(R.drawable.ic_launcher_ground), null, Modifier.requiredSize(whole))
        Image(painterResource(R.drawable.ic_launcher_mark), null, Modifier.requiredSize(whole))
    }
}
