import com.varabyte.kobweb.gradle.library.util.configAsKobwebLibrary

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kobweb.library)
    alias(libs.plugins.detekt)
}

group = "cbconnectit.portfolio.web"
version = "1.0-SNAPSHOT"

kotlin {
    // DTOs mirroring the backend and the domain models mapped from them. No HTTP, no UI: both `:data` and `:core`
    // depend on this module, and never on each other.
    configAsKobwebLibrary(includeServer = false)

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.kotlinx.serialization.json)
            api("org.jetbrains.kotlinx:kotlinx-datetime:0.4.1")
        }
    }
}
