import java.time.Year

plugins {
    id("org.jetbrains.dokka")
}

dokka {
    moduleName.set(project.name)
    moduleVersion.set(provider { project.version.toString() })

    pluginsConfiguration.html {
        footerMessage.set("(c) ${Year.now()} mrjimin")

        rootProject.file("docs/static/img/logo-icon.svg")
            .takeIf { it.exists() }
            ?.let { customAssets.from(it) }
    }
}