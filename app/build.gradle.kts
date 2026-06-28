plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp) // Room uchun shart
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "dev.samandar.propertymanager"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.samandar.propertymanager"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }


    signingConfigs {
        create("release") {
            storeFile = file("app/keystore.jks")  // yoki
            storePassword = System.getenv("STORE_PASSWORD") ?: "Firdavs2026"
            keyAlias = System.getenv("KEY_ALIAS") ?: "key0"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "Firdavs2026"
        }
    }

    buildTypes {
        getByName("debug") {
            // Debug uchun maxsus sozlamalar
        }
        getByName("release") {
            isMinifyEnabled = true // Proguard yoqildi
            isShrinkResources = true // Resurslar qisqartirildi
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }


    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            merges += "META-INF/DEPENDENCIES"
            merges += "META-INF/LICENSE"
            merges += "META-INF/NOTICE"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))

    // UI
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)

    // Room - libs.versions.toml dan foydalanamiz (barchasini shu yerdan chaqiring)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Hilt - barchasini libs.versions.toml dan chaqiring
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation("androidx.compose.material:material-icons-extended:1.6.0") // yoki sizdagi versiya
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0") // Yoki eng so'nggi versiya

    implementation("androidx.datastore:datastore-preferences:1.1.1")



    val camerax_version = "1.3.4"
    implementation("androidx.camera:camera-core:${camerax_version}")
    implementation("androidx.camera:camera-camera2:${camerax_version}")
    implementation("androidx.camera:camera-lifecycle:${camerax_version}")
    implementation("androidx.camera:camera-view:${camerax_version}")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.0")

    implementation("com.google.accompanist:accompanist-permissions:0.34.0")

    implementation("com.google.mlkit:face-detection:16.1.7") // versiyani build.gradle'da tekshiring
    implementation("io.coil-kt:coil-compose:2.7.0")


// 1. Google Auth (Login uchun)
    implementation("com.google.android.gms:play-services-auth:21.0.0")

// 2. Google API Client (Asosiy bazaviy kutubxonalar)
    implementation("com.google.api-client:google-api-client:2.2.0")
    implementation("com.google.api-client:google-api-client-android:2.2.0")
    implementation("com.google.api-client:google-api-client-gson:2.2.0") // GsonFactory shu yerda

// 3. Drive API (Maxsus xizmat kutubxonasi)
    implementation("com.google.apis:google-api-services-drive:v3-rev20230822-2.0.0")

    implementation("androidx.appcompat:appcompat:1.6.1")


    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.hilt:hilt-work:1.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    // Debug
    debugImplementation(libs.androidx.compose.ui.tooling)
}