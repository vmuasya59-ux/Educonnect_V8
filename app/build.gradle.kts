import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}

val localConfig = Properties().apply {
    val configFile = rootProject.file("local.properties")
    if (configFile.exists()) configFile.inputStream().use { load(it) }
}
val geminiProxyUrl = (project.findProperty("GEMINI_PROXY_URL") as String?) ?: localConfig.getProperty("GEMINI_PROXY_URL", "")
val cloudSyncUrl = (project.findProperty("CLOUD_SYNC_URL") as String?) ?: localConfig.getProperty("CLOUD_SYNC_URL", "")

android {
    namespace = "com.educonnect.v8"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.educonnect.v8"
        minSdk = 24
        targetSdk = 35
        versionCode = 801
        versionName = "8.0-rc1"
        buildConfigField("String", "GEMINI_PROXY_URL", "\"" + geminiProxyUrl + "\"")
        buildConfigField("String", "CLOUD_SYNC_URL", "\"" + cloudSyncUrl + "\"")
    }
    buildFeatures { compose = true; buildConfig = true }
}
dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
