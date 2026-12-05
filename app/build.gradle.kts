import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// --- Автоверсия ---
val versionPropsFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionPropsFile.exists()) versionPropsFile.inputStream().use { load(it) }
}
var major = (versionProps.getProperty("major") ?: "1").toInt()
var minor = (versionProps.getProperty("minor") ?: "0").toInt()
var patch = (versionProps.getProperty("patch") ?: "0").toInt()

// Увеличиваем версию только при релизной сборке (APK или AAB)
val isReleaseBuild = gradle.startParameter.taskNames.any {
    it.contains("assembleRelease") || it.contains("bundleRelease")
}
if (isReleaseBuild) {
    patch++
    if (patch > 9) { patch = 0; minor++ }
    if (minor > 9) { minor = 0; major++ }
    versionProps.setProperty("major", major.toString())
    versionProps.setProperty("minor", minor.toString())
    versionProps.setProperty("patch", patch.toString())
    versionProps.store(versionPropsFile.outputStream(), null)
}

val appVersionName = "$major.$minor.$patch"
// ---

android {
    namespace = "com.slowhate.rustoredevconsole"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.slowhate.rustoredevconsole"
        minSdk = 29
        targetSdk = 37
        versionCode = major * 1_000_000 + minor * 1_000 + patch
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    //noinspection WrongGradleMethod
    base {
        archivesName = "RuDevConsole-$appVersionName"
    }
    signingConfigs {
        create("release") {
            storeFile = file("../keyApp")
            storePassword = project.findProperty("KEYSTORE_PASS") as? String
            keyAlias = project.findProperty("KEY_ALIAS") as? String
            keyPassword = project.findProperty("KEYSTORE_PASS") as? String
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    // Хранение настроек локально
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    // Compose-навигация между экранами
    implementation("androidx.navigation:navigation-compose:2.8.5")
    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.material:material-icons-core")

}