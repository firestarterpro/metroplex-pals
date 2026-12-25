plugins { id("org.jetbrains.kotlin.jvm") }
// Rules, games, words, drawing and the link's messages. No Android here, so all of it runs and is tested on a PC.
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
tasks.test { maxParallelForks = 3 }
dependencies { testImplementation("junit:junit:4.13.2") }
