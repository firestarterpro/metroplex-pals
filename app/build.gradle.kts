import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
// The signing key lives outside the repo. Without it, release builds are simply left unsigned.
val signing = Properties().apply { file(System.getProperty("user.home") + "/.android/metroplex-pals/keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
android {
    namespace = "com.firestarterpro.metroplexpals"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.firestarterpro.metroplexpals"
        minSdk = 30
        targetSdk = 36
        versionCode = 7
        versionName = "0.6.1"
    }
    if (signing.isNotEmpty()) signingConfigs { create("share") { storeFile = file(signing.getProperty("storeFile")); storePassword = signing.getProperty("password"); keyAlias = "pals"; keyPassword = signing.getProperty("password") } }
    // The test build installs beside the real app, so trying things out never touches a real pet.
    buildTypes { debug { applicationIdSuffix = ".demo"; versionNameSuffix = "-demo" }; release { if (signing.isNotEmpty()) signingConfig = signingConfigs.getByName("share"); isMinifyEnabled = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt")) } }
    // Sound, touch and the link are shared with the phone.
    sourceSets { getByName("main") { java.srcDir("../shared/src/main/java") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core"))
    // Android's own link between a watch and its phone.
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    // Tells the app when the watch thinks a workout is going on. Works offline.
    implementation("androidx.health:health-services-client:1.1.0")
    compileOnly("com.google.guava:guava:32.0.1-android") // Already inside the line above; the compiler only needs to see it.
}
