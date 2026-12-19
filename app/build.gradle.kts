import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val envProperties = Properties().apply {
    val envFile = rootProject.file(".env")
    if (envFile.exists()) {
        envFile.inputStream().use { load(it) }
    } else {
        val localPropFile = rootProject.file("local.properties")
        if (localPropFile.exists()) {
            localPropFile.inputStream().use { load(it) }
        }
    }
}

val spotifyClientId = envProperties.getProperty("SPOTIFY_CLIENT_ID")
    ?: System.getenv("SPOTIFY_CLIENT_ID")
    ?: ""
val spotifyClientSecret = envProperties.getProperty("SPOTIFY_CLIENT_SECRET")
    ?: System.getenv("SPOTIFY_CLIENT_SECRET")
    ?: ""
val spotifyRedirectUri = envProperties.getProperty("SPOTIFY_REDIRECT_URI")
    ?: System.getenv("SPOTIFY_REDIRECT_URI")
    ?: "com.mobiledev.spotifyroulette://callback"

android {
    namespace = "com.mobiledev.spotifyroulette"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.mobiledev.spotifyroulette"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SPOTIFY_CLIENT_ID", "\"$spotifyClientId\"")
        buildConfigField("String", "SPOTIFY_CLIENT_SECRET", "\"$spotifyClientSecret\"")
        buildConfigField("String", "SPOTIFY_REDIRECT_URI", "\"$spotifyRedirectUri\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(files("libs/spotify-app-remote-release-0.8.0.aar"))
    implementation("com.spotify.android:auth:5.0.0")
    implementation("androidx.browser:browser:1.10.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.google.android.gms:play-services-nearby:19.0.0")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    implementation("io.coil-kt:coil:2.6.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}