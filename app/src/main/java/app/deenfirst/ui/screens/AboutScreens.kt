// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.deenfirst.AppInfo
import app.deenfirst.BuildConfigInfo
import app.deenfirst.R

@Composable
private fun WebLink(label: String, url: String) {
    val context = LocalContext.current
    TextButton(onClick = { context.open(Intent(Intent.ACTION_VIEW, Uri.parse(url)), R.string.about_no_browser) }) { Text(label) }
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
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.about_version, BuildConfigInfo.versionName(context)))
        Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodyMedium)

        TextButton(onClick = onPrivacy) { Text(stringResource(R.string.privacy_title)) }
        TextButton(onClick = onLicences) { Text(stringResource(R.string.licences_title)) }
        WebLink(stringResource(R.string.about_source), AppInfo.SOURCE_URL)
        TextButton(onClick = { context.open(mail(AppInfo.MISTAKE_SUBJECT), R.string.about_no_email_app) }) { Text(stringResource(R.string.about_mistake)) }
        Text(stringResource(R.string.about_mistake_text), style = MaterialTheme.typography.bodySmall)
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SectionTitle(stringResource(R.string.about_creator_label))
        Text(AppInfo.CREATOR_NAME, style = MaterialTheme.typography.bodyLarge)
        SectionTitle(stringResource(R.string.about_contact))
        TextButton(onClick = { context.open(mail(AppInfo.EMAIL_SUBJECT), R.string.about_no_email_app) }) { Text(AppInfo.CONTACT_EMAIL) }
        SectionTitle(stringResource(R.string.about_website))
        WebLink(AppInfo.WEBSITE_URL, AppInfo.WEBSITE_URL)
    }
}

/** The whole policy inside the app, because the app itself has no internet. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    SubScreen(stringResource(R.string.privacy_title), onBack) {
        listOf(
            R.string.privacy_1, R.string.privacy_2, R.string.privacy_3, R.string.privacy_4,
            R.string.privacy_5, R.string.privacy_6, R.string.privacy_7, R.string.privacy_8,
        ).forEach { Text(stringResource(it), Modifier.padding(vertical = 6.dp), style = MaterialTheme.typography.bodyLarge) }
    }
}

/** Names of works and licences are proper names and stay as their owners write them. */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    SubScreen(stringResource(R.string.licences_title), onBack) {
        Text(stringResource(R.string.about_sources_text), style = MaterialTheme.typography.bodyMedium)
        WebLink(stringResource(R.string.about_tanzil_link), "https://tanzil.net")
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.licences_software), style = MaterialTheme.typography.titleMedium)
        AppInfo.LICENCES.forEach { (name, licence) ->
            Text(name, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
            Text(licence, style = MaterialTheme.typography.bodySmall)
        }
        WebLink("geonames.org", "https://www.geonames.org")
    }
}
