pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        kotlin("jvm") version "2.2.20"
        kotlin("android") version "2.2.20"
        kotlin("plugin.serialization") version "2.2.20"
        kotlin("plugin.compose") version "2.2.20"
        id("com.android.application") version "8.13.0"
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "nubia"
include(":core")
// `gradle -PcoreOnly :core:test` runs the image engine tests without an Android SDK.
if (!providers.gradleProperty("coreOnly").isPresent) include(":app")
