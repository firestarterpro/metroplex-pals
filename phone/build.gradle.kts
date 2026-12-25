import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
val signing = Properties().apply { file(System.getProperty("user.home") + "/.android/metroplex-pals/keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
// The website's address is the owner's business, so it stays out of the repo: `pals.site=https://...` in local.properties. Without it the button is not shown.
val local = Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
android {
    namespace = "com.firestarterpro.metroplexpals"
    compileSdk = 36
    defaultConfig {
        // The same id and signing key as the watch app: Android only lets a phone and watch app talk when both match.
        applicationId = "com.firestarterpro.metroplexpals"
        minSdk = 30
        targetSdk = 36
        versionCode = 7
        versionName = "0.6.1"
        buildConfigField("String", "SITE", "\"${local.getProperty("pals.site", "")}\"")
    }
    if (signing.isNotEmpty()) signingConfigs { create("share") { storeFile = file(signing.getProperty("storeFile")); storePassword = signing.getProperty("password"); keyAlias = "pals"; keyPassword = signing.getProperty("password") } }
    buildTypes { debug { applicationIdSuffix = ".demo"; versionNameSuffix = "-demo" }; release { if (signing.isNotEmpty()) signingConfig = signingConfigs.getByName("share"); isMinifyEnabled = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt")) } }
    buildFeatures { buildConfig = true }
    // Sound, touch and the link are shared with the watch, and so are the pictures.
    sourceSets { getByName("main") { java.srcDir("../shared/src/main/java"); res.srcDir("../app/src/main/res") }; getByName("debug") { res.srcDir("../app/src/debug/res") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core"))
    // Android's own link between a phone and its watch.
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
}
