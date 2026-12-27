// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

/**
 * Creator and contact details shown on the About screen (decisions C56, C57).
 * Kept in one place so the website link can be changed when the Deen First site exists.
 */
object AppInfo {
    const val CREATOR_NAME = "Munir Uddin Mahbub"
    const val CONTACT_EMAIL = "mahbubdev1@gmail.com"
    const val WEBSITE_URL = "https://mahbubdev1.vercel.app/"
    const val EMAIL_SUBJECT = "Deen First"
    const val MISTAKE_SUBJECT = "Deen First: a mistake in the content"
    const val SOURCE_URL = "https://github.com/Mahbub-Hasan2/deen-first"
    /** The two addresses the app itself reads, about once a day. The first is the same for everybody. See content/README.md. */
    const val UPDATES_URL = "https://raw.githubusercontent.com/Mahbub-Hasan2/deen-first/main/content/assets/updates/v1.json"
    /** The public holiday calendar of one country; NAME comes from `HolidayCalendar`. */
    const val HOLIDAYS_URL = "https://calendar.google.com/calendar/ical/en.NAME%23holiday%40group.v.calendar.google.com/public/basic.ics"
    const val CONTRIBUTE_URL = "$SOURCE_URL/blob/main/CONTRIBUTING.md"

    /** The recording of the adhan of Fajr as its source calls it, its page there and its licence. */
    private const val FAJR_ADHAN = "Eid al-Fitr Fajr azan at Malmö Mosque - 19 August 2012"
    const val FAJR_ADHAN_URL = "https://commons.wikimedia.org/wiki/File:Eid_al-Fitr_Fajr_azan_at_Malm%C3%B6_Mosque_-_19_August_2012.webm"
    const val CC_BY_URL = "https://creativecommons.org/licenses/by/3.0/"

    /** Bundled works other than the Quran content, with their licences (see CONTENT_LICENSES.md). */
    val LICENCES = listOf(
        "Adhan (Batoul Apps)" to "MIT",
        "AndroidX, Jetpack Compose, Material 3, Room, DataStore (The Android Open Source Project)" to "Apache-2.0",
        "Kotlin, kotlinx.coroutines, kotlinx-datetime (JetBrains)" to "Apache-2.0",
        "Old Madina Quran font (DigitalKhatt)" to "SIL OFL 1.1",
        "Anek Bangla (The Anek Project Authors)" to "SIL OFL 1.1",
        "Material Symbols (Google)" to "Apache-2.0",
        "Natural Earth (map outlines)" to "Public domain",
        "Wikidata (Bengali sura names)" to "CC0 1.0",
        "The Adhan, called by Aaqib Azeez (Wikimedia Commons)" to "CC0 1.0",
        "$FAJR_ADHAN, called by Besim Azemi, by Islamic Center Malmö (Wikimedia Commons); sound only, cut to the adhan, mono, loudness changed" to "CC BY 3.0",
        "Hadiths and their translations (HadeethEnc.com)" to "Republished unchanged under the publisher's terms",
        "GeoNames, all-the-cities" to "CC BY 4.0, MIT",
    )
}
