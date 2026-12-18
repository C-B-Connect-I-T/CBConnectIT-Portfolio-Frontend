pluginManagement {
    repositories {
        gradlePluginPortal()
        maven(url = "https://jitpack.io")
        mavenCentral()
        google()
        maven("https://us-central1-maven.pkg.dev/varabyte-repos/public")
    }
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        maven(url = "https://jitpack.io")
        mavenCentral()
        google()
        maven("https://us-central1-maven.pkg.dev/varabyte-repos/public")
    }
}

rootProject.name = "C.B._Connect_I.T._Portfolio_FrontEnd"

include(":core")
include(":data")
include(":models")
include(":backoffice")
include(":landing")
include(":site")
