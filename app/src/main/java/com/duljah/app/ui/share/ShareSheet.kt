// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.share

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.AppInfo
import com.duljah.app.R
import com.duljah.app.ui.components.AppMark
import com.duljah.app.ui.components.ButtonPair
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.SideButton
import com.duljah.app.ui.screens.open
import com.duljah.app.ui.screens.openSite
import com.duljah.app.ui.theme.LockGreen
import com.duljah.app.ui.theme.pageTones
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.shareGround
import com.duljah.app.ui.theme.sheetButton
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The picture and the words that go out, and the ways to pass them on (design/settings-share/04-share.html). */
@Composable
internal fun ShareSheet(onDismiss: () -> Unit) = DetailSheet(onDismiss) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val large = LocalDensity.current.fontScale > 1.3f
    fun send(intent: Intent) = context.open(intent, R.string.share_no_app)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
        Text(stringResource(R.string.share_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold).snug())
        val picture: @Composable () -> Unit = {
            Image(painterResource(R.drawable.share_poster), stringResource(R.string.share_picture), Modifier.size(148.dp, 185.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
        }
        val words: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Text(stringResource(R.string.share_words), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.5.sp))
                Text(AppInfo.SITE, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, textDirection = TextDirection.Ltr).snug(), color = MaterialTheme.colorScheme.primary)
            }
        }
        val room = Modifier.padding(top = 14.dp, bottom = 16.dp)
        if (large) Column(room, Arrangement.spacedBy(12.dp)) { picture(); words(Modifier) }
        else Row(room, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { picture(); words(Modifier.weight(1f)) }

        Button({ scope.launch { send(context.shareIntent(withContext(Dispatchers.IO) { context.sharePicture() })) } }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Icon(painterResource(R.drawable.ic_line_picture), null, Modifier.padding(end = 8.dp).size(22.dp))
            Text(stringResource(R.string.share_with_picture), textAlign = TextAlign.Center)
        }
        ButtonPair(
            Modifier.padding(top = 9.dp),
            { SideButton(stringResource(R.string.share_link), { send(context.shareIntent()) }, it, icon = R.drawable.ic_line_share, ground = sheetButton(), padding = PaddingValues(12.dp)) },
            { SideButton(stringResource(R.string.share_copy), { context.copy(AppInfo.SITE, context.shareText()) }, it, icon = R.drawable.ic_line_link, ground = sheetButton(), padding = PaddingValues(12.dp)) },
        )
        Row(
            Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).clickable(role = Role.Button) { context.openSite("share") }.heightIn(min = 48.dp).padding(horizontal = 16.dp),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.share_more), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug(), color = MaterialTheme.colorScheme.primary)
            Icon(painterResource(R.drawable.ic_line_chevron), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** The way to the sheet, in a field of its own at the end of the settings. */
@Composable
internal fun ShareField(onShare: () -> Unit) = Row(
    Modifier.fillMaxWidth().background(shareGround(), RoundedCornerShape(24.dp)).padding(start = 14.dp, top = 13.dp, end = 13.dp, bottom = 13.dp),
    Arrangement.spacedBy(13.dp), Alignment.CenterVertically,
) {
    AppMark(46.dp, corner = 14.dp, ground = LockGreen.SIGN)
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.share_friends), style = MaterialTheme.typography.rowName.copy(fontWeight = FontWeight.SemiBold).snug())
        Text(stringResource(R.string.share_free), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp).snug(), color = pageTones().value)
    }
    Button(onShare, Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 18.dp)) { Text(stringResource(R.string.share_button), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)) }
}
