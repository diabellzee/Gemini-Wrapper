buildscript {
    dependencies {
        // AGP 9 built-in Kotlin uses the explicitly pinned compatible KGP.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

plugins {
    // Declare at the root for version alignment; apply only in :app.
    id("com.android.application") version "9.4.1" apply false
}
