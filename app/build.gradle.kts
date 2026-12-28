import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

// google-services.json varsa Firebase etkinleşir; yoksa uygulama kurulum ekranı gösterir.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.omeronur.gelisio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.plan.gelisio"
        minSdk = 26
        targetSdk = 35
        versionCode = 20
        versionName = "2.2.1"
    }

    // Yerelde app/gelisio.keystore varsa debug ve release onunla imzalanır (repoya girmez).
    val keystore = file("gelisio.keystore")
    if (keystore.exists()) {
        signingConfigs {
            create("gelisio") {
                storeFile = keystore
                storePassword = System.getenv("GELISIO_STORE_PASSWORD") ?: "premiapp"
                keyAlias = System.getenv("GELISIO_KEY_ALIAS") ?: "premiapp"
                keyPassword = System.getenv("GELISIO_KEY_PASSWORD") ?: "premiapp"
            }
        }
    }

    buildTypes {
        debug {
            if (keystore.exists()) signingConfig = signingConfigs.getByName("gelisio")
        }
        release {
            isMinifyEnabled = false
            if (keystore.exists()) signingConfig = signingConfigs.getByName("gelisio")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.health.connect:connect-client:1.1.0-beta01")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("dev.chrisbanes.haze:haze:1.1.1")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
}
