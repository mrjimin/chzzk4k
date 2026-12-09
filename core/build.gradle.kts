plugins {
    alias(libs.plugins.mavenPublish)
    id("dokka-convention")
}

dependencies {
    api(ktorLibs.client.core)
    api(libs.coroutines.core)
    api(libs.serialization.json)
    implementation(ktorLibs.client.cio)

    testImplementation(ktorLibs.client.mock)
    testImplementation(libs.coroutines.test)
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates("io.github.mrjimin", "chzzk4k-core", rootProject.version.toString())

    pom {
        name.set("chzzk4k-core")
        description.set("치지직(CHZZK) Kotlin 클라이언트: 채널, 방송, 채팅, 세션, OAuth")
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
