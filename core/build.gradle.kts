import com.varabyte.kobweb.gradle.library.util.configAsKobwebLibrary

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kobweb.library)
    alias(libs.plugins.kobwebx.markdown)
    alias(libs.plugins.detekt)
}

group = "cbconnectit.portfolio.web"
version = "1.0-SNAPSHOT"

kotlin {
    // Even though this module doesn't actually define any server routes itself, 'includeServer = true' allows us to
    // depened on ":core" as a commonMain dependency from other modules, instead of a JS-only dependency.
    configAsKobwebLibrary(includeServer = false)

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            // api: PageSeoConfig.structuredData exposes JsonObject to the pages
            api(libs.kotlinx.serialization.json)
            api(project(":models"))
            api(libs.material.kobweb)
        }
        jsMain.dependencies {
            implementation(libs.compose.html.core)
            implementation(libs.kobweb.core)
            implementation(libs.kobweb.silk)
            implementation(libs.kobweb.silk.icons.fa)
        }
        jsTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}