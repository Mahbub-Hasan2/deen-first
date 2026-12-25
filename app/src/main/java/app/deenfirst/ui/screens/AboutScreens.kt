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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.deenfirst.AppInfo
import app.deenfirst.BuildConfigInfo
import app.deenfirst.R
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space

@Composable
private fun WebLink(label: String, url: String, @DrawableRes icon: Int = R.drawable.ic_web, text: String? = null) {
    val context = LocalContext.current
    LineItem(label, text = text, icon = icon, onClick = { context.open(Intent(Intent.ACTION_VIEW, Uri.parse(url)), R.string.about_no_browser) })
}

private fun Context.open(intent: Intent, missing: Int) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) { Toast.makeText(this, getString(missing), Toast.LENGTH_SHORT).show() }
}

private fun mail(subject: String) =
    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AppInfo.CONTACT_EMAIL}")).putExtra(Intent.EXTRA_SUBJECT, subject)

@Composable
fun AboutScreen(onBack: () -> Unit, onPrivacy: () -> Unit, onLicences: () -> Unit) {
    val context = LocalContext.current
    SubScreen(stringResource(R.string.settings_about), onBack) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Door(0.45f, Modifier.size(64.dp, 88.dp), light = Palette.Gold)
            Text(stringResource(R.string.app_name), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.about_version, BuildConfigInfo.versionName(context)),
                Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Group(stringResource(R.string.about_stands_for)) {
            listOf(R.string.onboarding_promise_order, R.string.onboarding_promise_free, R.string.onboarding_promise_private, R.string.onboarding_promise_kind).forEach {
                LineItem(stringResource(it))
            }
            RowLine()
            LineItem(stringResource(R.string.privacy_title), text = stringResource(R.string.about_privacy), icon = R.drawable.ic_shield, onClick = onPrivacy)
        }
        Group(stringResource(R.string.about_open)) {
            Note(stringResource(R.string.about_license))
            WebLink(stringResource(R.string.about_source), AppInfo.SOURCE_URL, R.drawable.ic_code)
            RowLine()
            WebLink(stringResource(R.string.about_contribute), AppInfo.CONTRIBUTE_URL, R.drawable.ic_group, stringResource(R.string.about_contribute_text))
            RowLine()
            LineItem(stringResource(R.string.licences_title), icon = R.drawable.ic_license, onClick = onLicences)
        }
        Group {
            LineItem(
                stringResource(R.string.about_mistake), text = stringResource(R.string.about_mistake_text), icon = R.drawable.ic_flag,
                onClick = { context.open(mail(AppInfo.MISTAKE_SUBJECT), R.string.about_no_email_app) },
            )
        }
        Group(stringResource(R.string.about_creator_label)) {
            LineItem(AppInfo.CREATOR_NAME)
            LineItem(
                stringResource(R.string.about_contact), text = AppInfo.CONTACT_EMAIL, icon = R.drawable.ic_mail,
                onClick = { context.open(mail(AppInfo.EMAIL_SUBJECT), R.string.about_no_email_app) },
            )
            RowLine()
            WebLink(stringResource(R.string.about_website), AppInfo.WEBSITE_URL, text = AppInfo.WEBSITE_URL)
        }
    }
}

/** The whole policy inside the app, so that it can be read without internet. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    SubScreen(stringResource(R.string.privacy_title), onBack) {
        Group { listOf(
            R.string.privacy_1, R.string.privacy_2, R.string.privacy_3, R.string.privacy_4,
            R.string.privacy_5, R.string.privacy_6, R.string.privacy_7, R.string.privacy_8,
        ).forEach { Text(stringResource(it), Modifier.padding(horizontal = Space.inside, vertical = 8.dp), style = MaterialTheme.typography.bodyLarge) } }
    }
}

/** Names of works and licences are proper names and stay as their owners write them. */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    SubScreen(stringResource(R.string.licences_title), onBack) {
        Group {
            Note(stringResource(R.string.about_sources_text))
            WebLink(stringResource(R.string.about_tanzil_link), "https://tanzil.net")
        }
        Group(stringResource(R.string.licences_software)) {
            AppInfo.LICENCES.forEach { (name, licence) -> LineItem(name, text = licence) }
            WebLink("geonames.org", "https://www.geonames.org")
        }
    }
}
