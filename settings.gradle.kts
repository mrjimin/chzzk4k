rootProject.name = "chzzk4k"

pluginManagement {
    repositories {
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }

    versionCatalogs {
        create("ktorLibs") {
            from("io.ktor:ktor-version-catalog:3.6.2")
        }
    }
}

include(
    "core",
    "chat",
    "session",
    "async",
    "example",
)
