plugins {
    alias(libs.plugins.myapps.android.application)
}

android {
    namespace = "com.slowhate.rustoredevconsole"
    defaultConfig {
        applicationId = "com.slowhate.rustoredevconsole"
    }
}

dependencies {
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.androidx.datastore.preferences)
    implementation(project(":core"))
    implementation(project(":sync"))
    implementation(project(":icons"))
}