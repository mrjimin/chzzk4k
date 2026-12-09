plugins {
    alias(libs.plugins.mavenPublish)
    id("dokka-convention")
}

dependencies {
    api(project(":core"))
    api(ktorLibs.client.websockets)
    implementation(ktorLibs.client.cio)

    testImplementation(ktorLibs.client.mock)
    testImplementation(libs.coroutines.test)
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates("io.github.mrjimin", "chzzk4k-session", rootProject.version.toString())

    pom {
        name.set("chzzk4k-session")
        description.set("chzzk4k 공식 세션 소켓(Socket.IO): Flow 기반 채팅·후원·구독 이벤트")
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
