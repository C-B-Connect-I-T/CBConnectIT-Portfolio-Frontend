import com.varabyte.kobweb.gradle.application.util.configAsKobwebApplication
import kotlinx.html.link
import kotlinx.html.script

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    id(libs.plugins.kobweb.application.get().pluginId)
    alias(libs.plugins.kobwebx.markdown)
    alias(libs.plugins.detekt)
}

group = "cbconnectit.portfolio.web"
version = "0.1.0-SNAPSHOT"

kobweb {
    app {
        index {
            // Fallback for the exported HTML; every page replaces it with its own (UpdatePageSeo)
            description.set("C.B. Connect I.T. is the freelance business of Christiano Bolla, an Android and mobile developer building native apps, web apps and backends.")
            lang.set("en")
        }

        globals.put("BASE_URL", System.getenv("BASE_URL") ?: "")
        globals.put("ENVIRONMENT", System.getenv("ENVIRONMENT") ?: "development")
    }
}

kotlin {
    // TODO: remove the moduleName override!!
    configAsKobwebApplication("cb-connect-it_portfolio", false)

    @Suppress("UNUSED_VARIABLE") // Suppress spurious warnings about sourceset variables not being used
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.4.1")
            implementation(project(":core"))
            implementation(project(":data"))
            implementation(project(":landing"))
            implementation(project(":backoffice"))
        }

        jsMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.html.core)
            implementation(libs.kobweb.core)
            implementation(libs.kobweb.silk)
            implementation(libs.kobweb.silk.icons.fa)
            implementation(libs.kobwebx.markdown)

            implementation(npm("marked", "4.3.0"))
        }
    }
}
