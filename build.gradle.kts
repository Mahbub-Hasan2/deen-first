// SPDX-License-Identifier: GPL-3.0-or-later
// AGP 9 has built-in Kotlin; the Compose compiler plugin pins the Kotlin version.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
