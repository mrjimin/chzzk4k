plugins {
    alias(libs.plugins.mavenPublish)
    id("dokka-convention")
}

dependencies {

    api(project(":core"))

    testImplementation(ktorLibs.client.mock)
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates("io.github.mrjimin", "chzzk4k-async", rootProject.version.toString())

    pom {
        name.set("chzzk4k-async")
        description.set("chzzk4k Java용 CompletableFuture 브릿지")
        inceptionYear.set("2026")
        url.set("https://github.com/mrjimin/chzzk4k")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
            }
        }
        developers {
            developer {
                id.set("mrjimin")
                name.set("mrjimin")
                url.set("https://github.com/mrjimin")
            }
        }
        scm {
            url.set("https://github.com/mrjimin/chzzk4k")
            connection.set("scm:git:git://github.com/mrjimin/chzzk4k.git")
            developerConnection.set("scm:git:ssh://git@github.com/mrjimin/chzzk4k.git")
        }
    }
}
