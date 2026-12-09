import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import java.time.Year

plugins {
    id("org.jetbrains.dokka")
    alias(libs.plugins.mavenPublish) apply false
}

version = "0.1.1"

subprojects {
    pluginManager.apply("org.jetbrains.kotlin.jvm")
    pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
    pluginManager.apply("java-library")

    group = "io.github.mrjimin"
    version = rootProject.version

    repositories {
        mavenCentral()
    }

    dependencies {
        "testImplementation"(kotlin("test"))
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(25)

            if (name != "example") {
                compilerOptions.optIn.add(
                    "io.github.mrjimin.chzzk4k.internal.InternalChzzkApi"
                )
            }
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.compilerArgs.add("-Xlint:unchecked")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

dependencies {
    dokka(project(":core"))
    dokka(project(":chat"))
    dokka(project(":session"))
    dokka(project(":async"))
}

dokka {
    moduleName.set("chzzk4k")
    pluginsConfiguration.html {
        footerMessage.set("(c) ${Year.now()} mrjimin")
        customAssets.from(file("docs/logo.svg"))
    }
}
