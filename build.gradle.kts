// Top-level build file — plugin declarations only; no allprojects block needed with
// version catalog + convention plugins pattern.

plugins {
    alias(libs.plugins.android.application)  apply false
    alias(libs.plugins.android.library)      apply false
    alias(libs.plugins.kotlin.android)       apply false
    alias(libs.plugins.kotlin.jvm)           apply false
    alias(libs.plugins.ksp)                  apply false
    alias(libs.plugins.hilt.android)         apply false
    alias(libs.plugins.detekt)               apply false
    alias(libs.plugins.ktlint)               apply false
}

// Project-wide clean task
tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
