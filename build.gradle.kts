// Android Gradle Plugin 9.x has Kotlin built in; the Compose compiler plugin version
// also pins the Kotlin Gradle Plugin version used by the build.
plugins {
    id("com.android.application") version "9.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}
