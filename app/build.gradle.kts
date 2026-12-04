import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Per-developer settings from local.properties (never committed). To test against the
// local Firebase emulator instead of the deployed function, add this line there:
//     cavcals.useFunctionsEmulator=true
// Optional: cavcals.emulatorHost=192.168.1.20 for a physical phone (default 10.0.2.2, which
// is the laptop as seen from the Android emulator).
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val useFunctionsEmulator = localProps.getProperty("cavcals.useFunctionsEmulator")?.toBoolean() ?: false
val emulatorHost = localProps.getProperty("cavcals.emulatorHost") ?: "10.0.2.2"

// Release signing, also from local.properties so the keystore password never reaches git:
//     cavcals.release.storeFile=C:/keys/cavcals-release.jks
//     cavcals.release.storePassword=...
//     cavcals.release.keyAlias=cavcals
//     cavcals.release.keyPassword=...
// Without these lines, assembleRelease still builds, but the APK is unsigned and won't install.
val releaseStoreFile = localProps.getProperty("cavcals.release.storeFile")?.trim()

android {
    namespace = "com.example.cavcals"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.cavcals"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = localProps.getProperty("cavcals.release.storePassword")?.trim()
                keyAlias = localProps.getProperty("cavcals.release.keyAlias")?.trim() ?: "cavcals"
                keyPassword = localProps.getProperty("cavcals.release.keyPassword")?.trim()
                    ?: localProps.getProperty("cavcals.release.storePassword")?.trim()
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "USE_FUNCTIONS_EMULATOR", useFunctionsEmulator.toString())
            buildConfigField("String", "EMULATOR_HOST", "\"$emulatorHost\"")
        }
        release {
            // Release builds always use the deployed function, whatever local.properties says.
            buildConfigField("boolean", "USE_FUNCTIONS_EMULATOR", "false")
            buildConfigField("String", "EMULATOR_HOST", "\"\"")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    // UI kit: Google Fonts (downloaded at runtime), the full Material icon set, and Lottie animations.
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.lottie.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // Firestore stores saved meals (users/{uid}/meals). Functions calls the analyzeMeal backend.
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.kotlinx.coroutines.play.services)
    // Google sign-in: Credential Manager shows the account picker, googleid reads the ID token.
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    // CameraX: the meal camera runs inside the app (live preview + capture), not in the system camera app.
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // Preferences DataStore keeps app settings (theme) on the phone.
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
