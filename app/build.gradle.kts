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
        versionCode = 2
        versionName = "0.2.0"
    }
    if (signing.isNotEmpty()) signingConfigs { create("share") { storeFile = file(signing.getProperty("storeFile")); storePassword = signing.getProperty("password"); keyAlias = "pals"; keyPassword = signing.getProperty("password") } }
    // The test build installs beside the real app, so trying things out never touches a real pet.
    buildTypes { debug { applicationIdSuffix = ".demo"; versionNameSuffix = "-demo" }; release { if (signing.isNotEmpty()) signingConfig = signingConfigs.getByName("share"); isMinifyEnabled = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt")) } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    testOptions { unitTests.all { it.maxParallelForks = 3 } }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { testImplementation("junit:junit:4.13.2") }
