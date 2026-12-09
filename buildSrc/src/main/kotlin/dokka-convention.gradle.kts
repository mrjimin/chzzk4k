import java.time.Year

plugins {
    id("org.jetbrains.dokka")
}

dokka {
    dokkaPublications.html {
        moduleName.set(project.name)
        moduleVersion.set(project.version.toString())

        pluginsConfiguration.html {
            footerMessage.set("(c) ${Year.now()} mrjimin")
            customAssets.from(
                rootProject.file("docs/logo.svg")
            )
        }

    }
}
