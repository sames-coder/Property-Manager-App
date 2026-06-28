// Top-level build file
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false // Buni ham qo'shib qo'ying
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false // Room generatori uchun
    alias(libs.plugins.hilt.android) apply false
}