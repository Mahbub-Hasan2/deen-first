// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.AppInfo
import app.deenfirst.BuildConfigInfo
import app.deenfirst.R
import app.deenfirst.ui.components.AppMark
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.TickLine
import app.deenfirst.ui.share.ShareSheet
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug

@Composable
private fun WebLink(label: String, url: String, @DrawableRes icon: Int = R.drawable.ic_web, text: String? = null) {
    val context = LocalContext.current
    LineItem(label, text = text, icon = icon, onClick = { context.open(Intent(Intent.ACTION_VIEW, Uri.parse(url)), R.string.about_no_browser) })
}

internal fun Context.open(intent: Intent, missing: Int) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) { Toast.makeText(this, getString(missing), Toast.LENGTH_SHORT).show() }
}

/** Opens the app's website, or a [page] of it, in the browser of the phone and in the language of the app. */
internal fun Context.openSite(page: String = "") =
    open(Intent(Intent.ACTION_VIEW, Uri.parse(AppInfo.site(resources.configuration.locales[0].language, page))), R.string.about_no_browser)

private fun mail(subject: String) =
    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AppInfo.CONTACT_EMAIL}")).putExtra(Intent.EXTRA_SUBJECT, subject)

@Composable
fun AboutScreen(onBack: () -> Unit, onPrivacy: () -> Unit, onLicences: () -> Unit) {
    val context = LocalContext.current
    var sharing by rememberSaveable { mutableStateOf(false) }
    CardScreen(stringResource(R.string.settings_about), onBack) {
        if (sharing) ShareSheet { sharing = false }
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AppMark(88.dp)
            Text(stringResource(R.string.app_name), Modifier.padding(top = 14.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp).snug())
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.about_version, BuildConfigInfo.versionName(context)),
                Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Group(stringResource(R.string.about_policy)) {
            Column(Modifier.padding(horizontal = Space.inside)) {
                listOf(R.string.onboarding_promise_free, R.string.about_no_tracking, R.string.about_text_kept).forEach { TickLine(stringResource(it)) }
            }
        }
        Group {
            LineItem(stringResource(R.string.settings_website), text = AppInfo.SITE, icon = R.drawable.ic_line_browser, onClick = { context.openSite() })
            RowLine()
            LineItem(stringResource(R.string.share_friends), text = stringResource(R.string.share_free), icon = R.drawable.ic_line_share, onClick = { sharing = true })
        }
        Group {
            LineItem(
                stringResource(R.string.about_mistake), text = stringResource(R.string.about_mistake_text), icon = R.drawable.ic_mail,
                onClick = { context.open(mail(AppInfo.MISTAKE_SUBJECT), R.string.about_no_email_app) },
            )
            RowLine()
            WebLink(stringResource(R.string.about_contribute), AppInfo.CONTRIBUTE_URL, R.drawable.ic_group, stringResource(R.string.about_contribute_text))
            RowLine()
            LineItem(stringResource(R.string.privacy_title), text = stringResource(R.string.about_privacy), icon = R.drawable.ic_shield, onClick = onPrivacy)
            RowLine()
            LineItem(stringResource(R.string.licences_title), icon = R.drawable.ic_license, onClick = onLicences)
            RowLine()
            WebLink(stringResource(R.string.about_source), AppInfo.SOURCE_URL, R.drawable.ic_code, stringResource(R.string.about_license))
        }
        Group(stringResource(R.string.about_creator_label)) {
            LineItem(AppInfo.CREATOR_NAME)
            RowLine()
            LineItem(
                stringResource(R.string.about_contact), text = AppInfo.CONTACT_EMAIL, icon = R.drawable.ic_mail,
                onClick = { context.open(mail(AppInfo.EMAIL_SUBJECT), R.string.about_no_email_app) },
            )
            RowLine()
            WebLink(stringResource(R.string.about_website), AppInfo.CREATOR_URL, text = AppInfo.CREATOR_URL)
        }
    }
}

/** The whole policy inside the app, so that it can be read without internet. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    CardScreen(stringResource(R.string.privacy_title), onBack) {
        Group { listOf(
            R.string.privacy_1, R.string.privacy_2, R.string.privacy_3, R.string.privacy_4,
            R.string.privacy_5, R.string.privacy_6, R.string.privacy_7, R.string.privacy_8,
        ).forEach { Text(stringResource(it), Modifier.padding(horizontal = Space.inside, vertical = 8.dp), style = MaterialTheme.typography.bodyLarge) } }
    }
}

/** Names of works and licences are proper names and stay as their owners write them. */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    CardScreen(stringResource(R.string.licences_title), onBack) {
        Group {
            Note(stringResource(R.string.about_sources_text), color = MaterialTheme.colorScheme.onSurface)
            RowLine()
            WebLink(stringResource(R.string.about_tanzil_link), "https://tanzil.net")
        }
        Group(stringResource(R.string.licences_software)) {
            AppInfo.LICENCES.forEach { (name, licence) -> LineItem(name, text = licence); RowLine() }
            WebLink("geonames.org", "https://www.geonames.org")
            RowLine()
            WebLink("commons.wikimedia.org", AppInfo.FAJR_ADHAN_URL, text = "Besim Azemi, Islamic Center Malmö")
            RowLine()
            WebLink("creativecommons.org", AppInfo.CC_BY_URL, text = "CC BY 3.0")
        }
    }
}
