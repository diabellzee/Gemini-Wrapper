buildscript {
    dependencies {
        // Pin the Kotlin Gradle Plugin used by AGP's built-in Kotlin support.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

plugins {
    id("com.android.application") version "9.4.1"
}
